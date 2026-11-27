package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.data.model.ExtractedMatchDraft
import com.example.data.model.SlipAnalysisResult
import com.example.firebase.ensureFirebaseInitialized
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val TAG = "SlipAnalyzerService"

class SlipAnalyzerService(private val context: Context) {

  private val slipSchema = Schema.obj(
    properties = mapOf(
      "total_odds" to Schema.string(
        description = "Total combined odds shown on the betting slip, or empty string if absent."
      ),
      "booking_code" to Schema.string(
        description = "Booking, bet, or share code shown on the slip, or empty string if absent."
      ),
      "matches" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "league_tag" to Schema.string(description = "League, country, or competition name if visible"),
            "match_teams" to Schema.string(description = "Home vs Away team names"),
            "pick" to Schema.string(description = "Betting market and selection pick"),
            "odds" to Schema.string(description = "Decimal odds for this selection")
          ),
          optionalProperties = listOf("league_tag", "pick", "odds")
        ),
        description = "Every football or sports match row visible on the betting slip."
      )
    ),
    optionalProperties = listOf("total_odds", "booking_code")
  )

  private val structuredModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        temperature = 0.1f
        responseMimeType = "application/json"
        responseSchema = slipSchema
      }
    )
  }

  private val fallbackJsonModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        temperature = 0.1f
        responseMimeType = "application/json"
      }
    )
  }

  suspend fun cacheSelectedPhoto(sourceUri: Uri): Uri? = withContext(Dispatchers.IO) {
    try {
      if (sourceUri.scheme == "file") {
        val f = sourceUri.path?.let { File(it) }
        if (f != null && f.exists() && f.length() > 0L) return@withContext sourceUri
      }

      val dir = File(context.cacheDir, "slip_uploads").apply { mkdirs() }
      dir.listFiles()?.forEach { old ->
        runCatching { old.delete() }
      }
      val target = File(dir, "slip_${System.currentTimeMillis()}.img")
      context.contentResolver.openInputStream(sourceUri)?.use { input ->
        FileOutputStream(target).use { output ->
          input.copyTo(output)
        }
      } ?: return@withContext null

      if (!target.exists() || target.length() == 0L) return@withContext null
      Uri.fromFile(target)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Failed caching selected slip URI $sourceUri", e)
      null
    }
  }

  suspend fun analyzeSlipImage(imageUri: Uri): SlipAnalysisResult {
    ensureFirebaseInitialized(context)
      ?: throw IllegalStateException(
        "Firebase is not initialized in this build. Make sure app/google-services.json is included when building the APK."
      )

    val bitmap = withContext(Dispatchers.IO) {
      decodeReadableBitmap(imageUri)
    } ?: throw IllegalStateException(
      "Could not decode the selected betting slip image. Please choose a clear JPG or PNG screenshot."
    )

    return try {
      val primaryResult = try {
        val response = withTimeout(60_000L) {
          structuredModel.generateContent(
            content {
              image(bitmap)
              text(SLIP_EXTRACTION_PROMPT)
            }
          )
        }
        val raw = response.text.orEmpty().trim()
        Log.d(TAG, "Primary Gemini response length=${raw.length}")
        if (raw.isNotBlank()) parseStructuredResult(raw) else null
      } catch (e: TimeoutCancellationException) {
        throw e
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        if (isFatalAuthOrNetworkError(e)) throw e
        Log.w(TAG, "Primary structured extraction failed, trying fallback JSON pass", e)
        null
      }

      if (primaryResult != null && primaryResult.matches.isNotEmpty()) {
        return primaryResult
      }

      // Fallback pass without strict responseSchema for complex or unusual slip layouts
      val fallbackResponse = withTimeout(60_000L) {
        fallbackJsonModel.generateContent(
          content {
            image(bitmap)
            text(FALLBACK_SLIP_PROMPT)
          }
        )
      }
      val fallbackText = fallbackResponse.text?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("AI returned an empty response for this photo.")

      val fallbackResult = parseStructuredResult(fallbackText)
      if (fallbackResult.matches.isEmpty()) {
        throw IllegalStateException(
          "No matches could be read from this photo. Try cropping closer to the match list or picking a sharper screenshot."
        )
      }
      fallbackResult
    } catch (e: TimeoutCancellationException) {
      throw e
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Slip analysis failed", e)
      throw IllegalStateException(mapFriendlyAiError(e), e)
    } finally {
      if (!bitmap.isRecycled) {
        bitmap.recycle()
      }
    }
  }

  private fun isFatalAuthOrNetworkError(e: Exception): Boolean {
    val msg = e.message.orEmpty().lowercase()
    return msg.contains("403") ||
      msg.contains("app check") ||
      msg.contains("appcheck") ||
      msg.contains("attestation") ||
      msg.contains("permission_denied") ||
      msg.contains("api key")
  }

  private fun mapFriendlyAiError(e: Exception): String {
    val raw = e.localizedMessage ?: e.message.orEmpty()
    val lower = raw.lowercase()
    return when {
      lower.contains("403") || lower.contains("app check") || lower.contains("appcheck") || lower.contains("attestation") ->
        "AI verification failed (App Check / HTTP 403). Ensure this build uses a registered App Check token or Play Integrity."
      lower.contains("unable to resolve host") || lower.contains("network") || lower.contains("timeout") ->
        "Network issue while scanning photo. Check your internet connection and retry."
      raw.isNotBlank() -> raw
      else -> "AI could not read matches from this photo."
    }
  }

  private fun parseStructuredResult(rawText: String): SlipAnalysisResult {
    val cleanedJson = extractJsonPayload(rawText)
    val root = if (cleanedJson.startsWith("[")) {
      JSONObject().put("matches", JSONArray(cleanedJson))
    } else {
      JSONObject(cleanedJson)
    }

    val totalOdds = root.optFirstNonBlank("total_odds", "totalOdds", "combined_odds", "odds_total")
    val bookingCode = root.optFirstNonBlank("booking_code", "bookingCode", "share_code", "code", "bet_code")
    val matchesArray = root.optJSONArray("matches")
      ?: root.optJSONArray("selections")
      ?: root.optJSONArray("games")
      ?: root.optJSONArray("tips")

    val drafts = mutableListOf<ExtractedMatchDraft>()
    if (matchesArray != null) {
      for (i in 0 until matchesArray.length()) {
        val obj = matchesArray.optJSONObject(i) ?: continue
        val teams = obj.optFirstNonBlank("match_teams", "matchTeams", "teams", "match", "fixture", "event")
        val pick = obj.optFirstNonBlank("pick", "selection", "market", "bet", "prediction", "tip")
        val league = obj.optFirstNonBlank("league_tag", "leagueTag", "league", "competition", "tournament")
        val odds = obj.optFirstNonBlank("odds", "odd", "price")
        if (teams.isBlank() && pick.isBlank()) continue
        drafts.add(
          ExtractedMatchDraft(
            id = UUID.randomUUID().toString(),
            leagueTag = league,
            matchTeams = teams.ifBlank { "Match ${drafts.size + 1}" },
            pick = pick,
            odds = odds
          )
        )
      }
    }

    return SlipAnalysisResult(
      totalOdds = totalOdds,
      bookingCode = bookingCode,
      matches = drafts
    )
  }

  private fun extractJsonPayload(raw: String): String {
    var trimmed = raw.trim()
    if (trimmed.startsWith("```")) {
      trimmed = trimmed
        .removePrefix("```json")
        .removePrefix("```JSON")
        .removePrefix("```")
        .trim()
      if (trimmed.endsWith("```")) {
        trimmed = trimmed.removeSuffix("```").trim()
      }
    }
    if (trimmed.startsWith("{") || trimmed.startsWith("[")) return trimmed
    val objStart = trimmed.indexOf('{')
    val objEnd = trimmed.lastIndexOf('}')
    if (objStart >= 0 && objEnd > objStart) {
      return trimmed.substring(objStart, objEnd + 1)
    }
    val arrStart = trimmed.indexOf('[')
    val arrEnd = trimmed.lastIndexOf(']')
    if (arrStart >= 0 && arrEnd > arrStart) {
      return trimmed.substring(arrStart, arrEnd + 1)
    }
    return trimmed
  }

  private fun JSONObject.optFirstNonBlank(vararg keys: String): String {
    for (k in keys) {
      if (has(k) && !isNull(k)) {
        val value = optString(k, "").trim()
        if (value.isNotBlank() && !value.equals("null", ignoreCase = true)) {
          return value
        }
      }
    }
    return ""
  }

  private fun decodeReadableBitmap(uri: Uri): Bitmap? {
    val localFile = ensureLocalFile(uri)

    val decoded = if (localFile != null) {
      decodeFromFile(localFile)
    } else {
      decodeFromUriStreams(uri)
    } ?: return null

    return ensureSoftwareArgb8888(scaleDownToReadableBudget(decoded))
  }

  private fun ensureLocalFile(uri: Uri): File? {
    if (uri.scheme == "file") {
      val file = uri.path?.let { File(it) }
      if (file != null && file.exists() && file.length() > 0L) return file
    }
    return try {
      val temp = File(context.cacheDir, "slip_decode_tmp.img")
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(temp).use { output ->
          input.copyTo(output)
        }
      } ?: return null
      temp.takeIf { it.exists() && it.length() > 0L }
    } catch (e: Exception) {
      Log.w(TAG, "Could not copy URI to temp file: $uri", e)
      null
    }
  }

  private fun decodeFromFile(file: File): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      try {
        val source = ImageDecoder.createSource(file)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          val (targetW, targetH) = computeTargetDimensions(info.size.width, info.size.height)
          if (targetW > 0 && targetH > 0 && (targetW < info.size.width || targetH < info.size.height)) {
            decoder.setTargetSize(targetW, targetH)
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "ImageDecoder on file failed, falling back to BitmapFactory", e)
      }
    }

    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

    val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight)
    val decodeOpts = BitmapFactory.Options().apply {
      inSampleSize = sampleSize
      inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val raw = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return null
    return applyExifRotation(raw, file)
  }

  private fun decodeFromUriStreams(uri: Uri): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          val (targetW, targetH) = computeTargetDimensions(info.size.width, info.size.height)
          if (targetW > 0 && targetH > 0 && (targetW < info.size.width || targetH < info.size.height)) {
            decoder.setTargetSize(targetW, targetH)
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "ImageDecoder on URI failed, falling back to streams", e)
      }
    }

    return try {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

      val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight)
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      }
    } catch (e: Exception) {
      Log.e(TAG, "Stream decode failed for $uri", e)
      null
    }
  }

  private fun computeTargetDimensions(w: Int, h: Int): Pair<Int, Int> {
    if (w <= 0 || h <= 0) return 0 to 0
    val maxWidth = 1600f
    val maxHeight = 4096f
    val maxPixels = 4_800_000.0
    var scale = 1.0
    if (w > maxWidth) scale = min(scale, (maxWidth / w).toDouble())
    if (h > maxHeight) scale = min(scale, (maxHeight / h).toDouble())
    val pixels = w.toDouble() * h.toDouble()
    if (pixels * scale * scale > maxPixels) {
      scale = min(scale, sqrt(maxPixels / pixels))
    }
    if (scale >= 1.0) return w to h
    return max(1, (w * scale).roundToInt()) to max(1, (h * scale).roundToInt())
  }

  private fun computeInSampleSize(w: Int, h: Int): Int {
    val (targetW, targetH) = computeTargetDimensions(w, h)
    if (targetW <= 0 || targetH <= 0) return 1
    var sample = 1
    while ((w / (sample * 2)) >= targetW && (h / (sample * 2)) >= targetH) {
      sample *= 2
    }
    return sample
  }

  private fun scaleDownToReadableBudget(bitmap: Bitmap): Bitmap {
    val (targetW, targetH) = computeTargetDimensions(bitmap.width, bitmap.height)
    if (targetW <= 0 || targetH <= 0) return bitmap
    if (targetW >= bitmap.width && targetH >= bitmap.height) return bitmap
    val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    if (scaled !== bitmap) bitmap.recycle()
    return scaled
  }

  private fun applyExifRotation(bitmap: Bitmap, file: File): Bitmap {
    return try {
      val exif = ExifInterface(file.absolutePath)
      val orientation = exif.getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL
      )
      val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
      }
      if (degrees == 0f) return bitmap
      val matrix = Matrix().apply { postRotate(degrees) }
      val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
      if (rotated !== bitmap) bitmap.recycle()
      rotated
    } catch (_: Exception) {
      bitmap
    }
  }

  private fun ensureSoftwareArgb8888(bitmap: Bitmap): Bitmap {
    val needsCopy = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      bitmap.config != Bitmap.Config.ARGB_8888
    } else {
      bitmap.config != Bitmap.Config.ARGB_8888
    }
    if (!needsCopy) return bitmap
    val converted = bitmap.copy(Bitmap.Config.ARGB_8888, false)
    return if (converted != null) {
      if (converted !== bitmap) bitmap.recycle()
      converted
    } else {
      bitmap
    }
  }

  companion object {
    private const val SLIP_EXTRACTION_PROMPT =
      "You are analyzing a sports betting slip screenshot or photo (for example SportyBet, Bet9ja, 1xBet, ColdBet, Betway, MSport, BetPawa, Betika, Livescore, or a printed ticket). " +
        "Read EVERY match/fixture listed in the image carefully from top to bottom. " +
        "For each match, extract: " +
        "1) league_tag (league or tournament if shown, otherwise empty string), " +
        "2) match_teams formatted cleanly as 'Home Team vs Away Team' (even if the two team names are stacked on separate lines or separated by '-', 'v', or '·'), " +
        "3) pick (the exact betting market/selection such as 'Over 1.5', '1', 'Home Win', 'GG / BTTS', '1X', 'Away +0.5', etc.), and " +
        "4) odds (the decimal odds for that match if shown, otherwise empty string). " +
        "Also extract total_odds and any booking_code / share code if visible anywhere on the slip. Return valid JSON."

    private const val FALLBACK_SLIP_PROMPT =
      "Transcribe all football/sports matches visible in this betting slip image into a JSON object with keys: " +
        "\"total_odds\" (string), \"booking_code\" (string), and \"matches\" (array of objects with keys \"league_tag\", \"match_teams\", \"pick\", \"odds\"). " +
        "Do not skip any visible fixture."
  }
}
