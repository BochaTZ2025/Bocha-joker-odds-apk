package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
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
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "SlipAnalyzerService"

class SlipAnalyzerService(private val context: Context) {

  private val slipSchema = Schema.obj(
    properties = mapOf(
      "total_odds" to Schema.string(
        description = "Total combined odds shown on the betting slip, or empty string if absent."
      ),
      "booking_code" to Schema.string(
        description = "Booking or share code shown on the slip, or empty string if absent."
      ),
      "matches" to Schema.array(
        items = Schema.obj(
          properties = mapOf(
            "league_tag" to Schema.string(description = "League or tournament name"),
            "match_teams" to Schema.string(description = "Teams in 'Home vs Away' format"),
            "pick" to Schema.string(description = "Betting market/selection pick"),
            "odds" to Schema.string(description = "Decimal odds for this match")
          ),
          optionalProperties = listOf("league_tag", "odds")
        ),
        description = "All football matches extracted from the betting slip image."
      )
    ),
    optionalProperties = listOf("total_odds", "booking_code")
  )

  private val model by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = slipSchema
      }
    )
  }

  suspend fun analyzeSlipImage(imageUri: Uri): SlipAnalysisResult {
    ensureFirebaseInitialized(context)
      ?: throw IllegalStateException(
        "Firebase is not initialized in this build. Make sure app/google-services.json is included when building the APK."
      )

    val bitmap = withContext(Dispatchers.IO) {
      decodeScaledBitmap(imageUri)
    } ?: throw IllegalStateException("Could not decode the selected betting slip image. Please choose a JPG or PNG photo.")

    return try {
      val response = withTimeout(60_000L) {
        model.generateContent(
          content {
            image(bitmap)
            text(
              "Extract all football matches, picks, individual odds, total odds, and any booking/share code from this betting slip image."
            )
          }
        )
      }
      val jsonText = response.text?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("AI returned an empty response.")

      parseStructuredResult(jsonText)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Slip analysis failed", e)
      throw e
    } finally {
      if (!bitmap.isRecycled) {
        bitmap.recycle()
      }
    }
  }

  private fun parseStructuredResult(jsonString: String): SlipAnalysisResult {
    val root = JSONObject(jsonString)
    val totalOdds = root.optString("total_odds", "").trim()
    val bookingCode = root.optString("booking_code", "").trim()
    val matchesArray = root.optJSONArray("matches")

    val drafts = mutableListOf<ExtractedMatchDraft>()
    if (matchesArray != null) {
      for (i in 0 until matchesArray.length()) {
        val obj = matchesArray.optJSONObject(i) ?: continue
        drafts.add(
          ExtractedMatchDraft(
            id = UUID.randomUUID().toString(),
            leagueTag = obj.optString("league_tag", "").trim(),
            matchTeams = obj.optString("match_teams", "").trim(),
            pick = obj.optString("pick", "").trim(),
            odds = obj.optString("odds", "").trim()
          )
        )
      }
    }

    if (drafts.isEmpty()) {
      drafts.add(ExtractedMatchDraft(id = UUID.randomUUID().toString()))
    }

    return SlipAnalysisResult(
      totalOdds = totalOdds,
      bookingCode = bookingCode,
      matches = drafts
    )
  }

  private fun decodeScaledBitmap(uri: Uri): Bitmap? {
    val maxDim = 1600
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      try {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
          val w = info.size.width
          val h = info.size.height
          val largest = max(w, h)
          if (w > 0 && h > 0 && largest > maxDim) {
            val scale = maxDim.toFloat() / largest.toFloat()
            decoder.setTargetSize(
              max(1, (w * scale).roundToInt()),
              max(1, (h * scale).roundToInt())
            )
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "ImageDecoder failed, falling back to BitmapFactory", e)
      }
    }

    // Try seekable file descriptor first (avoids HeifDecoderImpl getSize stream issues)
    try {
      context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
        val fd = pfd.fileDescriptor
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFileDescriptor(fd, null, boundsOpts)
        if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
          var sampleSize = 1
          val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
          while (largest / sampleSize > maxDim * 2) {
            sampleSize *= 2
          }
          val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
          val raw = BitmapFactory.decodeFileDescriptor(fd, null, decodeOpts)
          if (raw != null) {
            return scaleDownIfNeeded(raw, maxDim)
          }
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "FileDescriptor decode failed, trying InputStream", e)
    }

    return try {
      val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, boundsOpts)
      }
      if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

      var sampleSize = 1
      val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
      while (largest / sampleSize > maxDim * 2) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return null

      scaleDownIfNeeded(rawBitmap, maxDim)
    } catch (e: Exception) {
      Log.e(TAG, "BitmapFactory failed to decode $uri", e)
      null
    }
  }

  private fun scaleDownIfNeeded(rawBitmap: Bitmap, maxDim: Int): Bitmap {
    val w = rawBitmap.width
    val h = rawBitmap.height
    val currentMax = max(w, h)
    if (currentMax <= maxDim) return rawBitmap

    val scale = maxDim.toFloat() / currentMax.toFloat()
    val scaled = Bitmap.createScaledBitmap(
      rawBitmap,
      max(1, (w * scale).roundToInt()),
      max(1, (h * scale).roundToInt()),
      true
    )
    if (scaled !== rawBitmap) {
      rawBitmap.recycle()
    }
    return scaled
  }
}
