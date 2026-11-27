package com.example.data.repository

import com.example.data.local.SessionStore
import com.example.data.model.AdminNotificationConfig
import com.example.data.model.AuthSession
import com.example.data.model.BookmakerLogo
import com.example.data.model.CommunityConfig
import com.example.data.model.SectionsConfig
import com.example.data.model.ShareLinksConfig
import com.example.data.model.SponsoredBannerConfig
import com.example.data.model.SupabaseRefreshRequest
import com.example.data.model.SupabaseSignInRequest
import com.example.data.model.SupabaseSignUpRequest
import com.example.data.model.SureCodeDto
import com.example.data.model.SureCodeInsertPayload
import com.example.data.model.TabMetadataDto
import com.example.data.model.TipDto
import com.example.data.model.TipInsertPayload
import com.example.data.model.TipStatusUpdatePayload
import com.example.data.model.TipUpdatePayload
import com.example.data.network.SupabaseApi
import com.example.data.network.SupabaseConfig
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import retrofit2.Response

data class GlobalConfigs(
  val bookmakerLogos: List<BookmakerLogo> = emptyList(),
  val bannerConfig: SponsoredBannerConfig = SponsoredBannerConfig(),
  val shareLinks: ShareLinksConfig = ShareLinksConfig(),
  val community: CommunityConfig = CommunityConfig(),
  val sectionsConfig: SectionsConfig = SectionsConfig(),
  val adminNotification: AdminNotificationConfig? = null
)

data class TabContentData(
  val metadata: TabMetadataDto?,
  val tips: List<TipDto>,
  val sureCodes: List<SureCodeDto>
)

sealed interface SignUpOutcome {
  data class SignedIn(val session: AuthSession) : SignUpOutcome
  data object ConfirmationRequired : SignUpOutcome
}

data class NewTipsCheckResult(
  val newTips: List<TipDto> = emptyList(),
  val newSureCodes: List<SureCodeDto> = emptyList(),
  val adminBroadcast: AdminNotificationConfig? = null
) {
  val hasNewContent: Boolean
    get() = newTips.isNotEmpty() || newSureCodes.isNotEmpty() || adminBroadcast != null
}

class BochaRepository(
  private val api: SupabaseApi,
  private val sessionStore: SessionStore
) {
  private val moshi = SupabaseApi.moshi

  private val bookmakerListAdapter = moshi.adapter<List<BookmakerLogo>>(
    Types.newParameterizedType(List::class.java, BookmakerLogo::class.java)
  )
  private val bannerAdapter = moshi.adapter(SponsoredBannerConfig::class.java)
  private val shareAdapter = moshi.adapter(ShareLinksConfig::class.java)
  private val communityAdapter = moshi.adapter(CommunityConfig::class.java)
  private val sectionsAdapter = moshi.adapter(SectionsConfig::class.java)
  private val adminNotificationAdapter = moshi.adapter(AdminNotificationConfig::class.java)

  val sessionFlow: Flow<AuthSession?> = sessionStore.sessionFlow
  val promoDismissedFlow: Flow<Boolean> = sessionStore.promoDismissedFlow
  val notificationsEnabledFlow: Flow<Boolean> = sessionStore.notificationsEnabledFlow

  suspend fun setPromoDismissed(dismissed: Boolean) = sessionStore.setPromoDismissed(dismissed)
  suspend fun setNotificationsEnabled(enabled: Boolean) = sessionStore.setNotificationsEnabled(enabled)
  suspend fun isNotificationsEnabled(): Boolean = sessionStore.isNotificationsEnabled()

  private suspend fun bearerHeader(): String {
    val session = sessionStore.currentSession()
    val token = session?.accessToken?.takeIf { it.isNotBlank() } ?: SupabaseConfig.ANON_KEY
    return "Bearer $token"
  }

  private suspend fun <T> executeWithTokenRefresh(
    call: suspend (bearer: String) -> Response<T>
  ): Response<T> {
    val first = call(bearerHeader())
    if (first.code() == 401) {
      val session = sessionStore.currentSession()
      val refresh = session?.refreshToken
      if (!refresh.isNullOrBlank()) {
        val refreshResp = api.refreshToken(SupabaseRefreshRequest(refresh))
        val body = refreshResp.body()
        if (refreshResp.isSuccessful && !body?.accessToken.isNullOrBlank()) {
          val updated = AuthSession(
            email = body?.user?.email ?: session.email,
            accessToken = body!!.accessToken!!,
            refreshToken = body.refreshToken ?: refresh
          )
          sessionStore.saveSession(updated)
          return call("Bearer ${updated.accessToken}")
        }
      }
    }
    return first
  }

  private fun parseError(response: Response<*>): String {
    val raw = try {
      response.errorBody()?.string().orEmpty()
    } catch (_: Exception) {
      ""
    }
    if (raw.isNotBlank()) {
      try {
        val obj = JSONObject(raw)
        val msg = obj.optString("msg")
          .ifBlank { obj.optString("error_description") }
          .ifBlank { obj.optString("message") }
          .ifBlank { obj.optString("error") }
        if (msg.isNotBlank()) return msg
      } catch (_: Exception) {
        return raw.take(180)
      }
    }
    return "Request failed (HTTP ${response.code()})"
  }

  suspend fun signIn(email: String, password: String): AuthSession {
    val cleanEmail = email.trim().lowercase()
    val resp = api.signInWithPassword(SupabaseSignInRequest(cleanEmail, password))
    if (!resp.isSuccessful) {
      throw IllegalStateException(parseError(resp))
    }
    val body = resp.body() ?: throw IllegalStateException("Empty auth response.")
    val token = body.accessToken ?: throw IllegalStateException("Missing access token.")
    val session = AuthSession(
      email = body.user?.email ?: cleanEmail,
      accessToken = token,
      refreshToken = body.refreshToken.orEmpty()
    )
    sessionStore.saveSession(session)
    return session
  }

  suspend fun signUp(email: String, password: String, fullName: String): SignUpOutcome {
    val cleanEmail = email.trim().lowercase()
    val displayName = fullName.trim().ifBlank { cleanEmail.substringBefore("@") }
    val resp = api.signUp(
      SupabaseSignUpRequest(
        email = cleanEmail,
        password = password,
        data = mapOf("full_name" to displayName)
      )
    )
    if (!resp.isSuccessful) {
      throw IllegalStateException(parseError(resp))
    }
    val body = resp.body() ?: throw IllegalStateException("Empty registration response.")
    val token = body.accessToken
    return if (!token.isNullOrBlank()) {
      val session = AuthSession(
        email = body.user?.email ?: body.email ?: cleanEmail,
        accessToken = token,
        refreshToken = body.refreshToken.orEmpty()
      )
      sessionStore.saveSession(session)
      SignUpOutcome.SignedIn(session)
    } else {
      SignUpOutcome.ConfirmationRequired
    }
  }

  suspend fun signOut() {
    try {
      val session = sessionStore.currentSession()
      if (session != null) {
        api.signOut("Bearer ${session.accessToken}")
      }
    } catch (_: Exception) {
      // Clear local session regardless
    } finally {
      sessionStore.clearSession()
    }
  }

  suspend fun fetchGlobalConfigs(): GlobalConfigs {
    val filter = "in.(sponsored_banner_config,share_links_config,community_config,bookmaker_logos_config,custom_sections_config,admin_notification_config)"
    val resp = executeWithTokenRefresh { bearer ->
      api.getTabMetadataIn(bearer = bearer, tabIdFilter = filter)
    }
    if (!resp.isSuccessful) {
      throw IllegalStateException(parseError(resp))
    }
    val map = (resp.body() ?: emptyList()).associateBy { it.tabId }

    val logos = runCatching {
      map["bookmaker_logos_config"]?.bgClass?.let { bookmakerListAdapter.fromJson(it) }
    }.getOrNull() ?: emptyList()

    val banner = runCatching {
      map["sponsored_banner_config"]?.bgClass?.let { bannerAdapter.fromJson(it) }
    }.getOrNull()?.let { b ->
      b.copy(enabled = b.enabled && b.imgUrl.isNotBlank())
    } ?: SponsoredBannerConfig()

    val share = runCatching {
      map["share_links_config"]?.bgClass?.let { shareAdapter.fromJson(it) }
    }.getOrNull() ?: ShareLinksConfig()

    val community = runCatching {
      map["community_config"]?.bgClass?.let { communityAdapter.fromJson(it) }
    }.getOrNull() ?: CommunityConfig()

    val sections = runCatching {
      map["custom_sections_config"]?.bgClass?.let { sectionsAdapter.fromJson(it) }
    }.getOrNull() ?: SectionsConfig()

    val adminNotification = runCatching {
      map["admin_notification_config"]?.bgClass?.let { adminNotificationAdapter.fromJson(it) }
    }.getOrNull()?.takeIf { it.id.isNotBlank() && it.title.isNotBlank() }

    return GlobalConfigs(
      bookmakerLogos = logos,
      bannerConfig = banner,
      shareLinks = share,
      community = community,
      sectionsConfig = sections,
      adminNotification = adminNotification
    )
  }

  suspend fun fetchTabData(tabId: String): TabContentData {
    val metaResp = executeWithTokenRefresh { bearer ->
      api.getTabMetadataSingle(bearer = bearer, tabIdEq = "eq.$tabId")
    }
    if (!metaResp.isSuccessful) {
      throw IllegalStateException(parseError(metaResp))
    }
    val meta = metaResp.body()?.firstOrNull()

    return if (tabId == "sure-codes") {
      val codesResp = executeWithTokenRefresh { bearer ->
        api.getSureCodes(bearer = bearer)
      }
      if (!codesResp.isSuccessful) {
        throw IllegalStateException(parseError(codesResp))
      }
      TabContentData(
        metadata = meta,
        tips = emptyList(),
        sureCodes = codesResp.body() ?: emptyList()
      )
    } else {
      val tipsResp = executeWithTokenRefresh { bearer ->
        api.getTipsByTab(bearer = bearer, tabIdEq = "eq.$tabId")
      }
      if (!tipsResp.isSuccessful) {
        throw IllegalStateException(parseError(tipsResp))
      }
      TabContentData(
        metadata = meta,
        tips = tipsResp.body() ?: emptyList(),
        sureCodes = emptyList()
      )
    }
  }

  suspend fun upsertTabMetadata(payload: TabMetadataDto) {
    val resp = executeWithTokenRefresh { bearer ->
      api.upsertTabMetadata(bearer = bearer, payload = payload)
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun insertTips(payloads: List<TipInsertPayload>) {
    if (payloads.isEmpty()) return
    val resp = executeWithTokenRefresh { bearer ->
      api.insertTips(bearer = bearer, tips = payloads)
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun updateTipStatus(tipId: Long, status: String) {
    val resp = executeWithTokenRefresh { bearer ->
      api.updateTipStatus(
        bearer = bearer,
        idEq = "eq.$tipId",
        payload = TipStatusUpdatePayload(status = status)
      )
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun updateTip(tipId: Long, payload: TipUpdatePayload) {
    val resp = executeWithTokenRefresh { bearer ->
      api.updateTip(
        bearer = bearer,
        idEq = "eq.$tipId",
        payload = payload
      )
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun deleteTip(tipId: Long) {
    val resp = executeWithTokenRefresh { bearer ->
      api.deleteTips(bearer = bearer, idEq = "eq.$tipId")
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun clearTipsInTab(tabId: String) {
    val resp = executeWithTokenRefresh { bearer ->
      api.deleteTips(bearer = bearer, tabIdEq = "eq.$tabId")
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun insertSureCode(payload: SureCodeInsertPayload) {
    val resp = executeWithTokenRefresh { bearer ->
      api.insertSureCodes(bearer = bearer, codes = listOf(payload))
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun deleteSureCode(id: Long) {
    val resp = executeWithTokenRefresh { bearer ->
      api.deleteSureCode(bearer = bearer, idEq = "eq.$id")
    }
    if (!resp.isSuccessful) throw IllegalStateException(parseError(resp))
  }

  suspend fun saveBookmakerLogos(list: List<BookmakerLogo>) {
    upsertTabMetadata(
      TabMetadataDto(
        tabId = "bookmaker_logos_config",
        displayTitle = "Bookmaker Logos Config",
        bgClass = bookmakerListAdapter.toJson(list)
      )
    )
  }

  suspend fun saveBannerConfig(config: SponsoredBannerConfig) {
    upsertTabMetadata(
      TabMetadataDto(
        tabId = "sponsored_banner_config",
        displayTitle = "Sponsored Banner",
        bgClass = bannerAdapter.toJson(config)
      )
    )
  }

  suspend fun saveShareLinksConfig(config: ShareLinksConfig) {
    upsertTabMetadata(
      TabMetadataDto(
        tabId = "share_links_config",
        displayTitle = "Share Links",
        bgClass = shareAdapter.toJson(config)
      )
    )
  }

  suspend fun saveCommunityConfig(config: CommunityConfig) {
    upsertTabMetadata(
      TabMetadataDto(
        tabId = "community_config",
        displayTitle = "Community Links",
        bgClass = communityAdapter.toJson(config)
      )
    )
  }

  suspend fun saveSectionsConfig(config: SectionsConfig) {
    upsertTabMetadata(
      TabMetadataDto(
        tabId = "custom_sections_config",
        displayTitle = "Custom Sections Config",
        bgClass = sectionsAdapter.toJson(config)
      )
    )
  }

  suspend fun saveAdminNotification(config: AdminNotificationConfig) {
    upsertTabMetadata(
      TabMetadataDto(
        tabId = "admin_notification_config",
        displayTitle = "Admin Broadcast Notification",
        bgClass = adminNotificationAdapter.toJson(config)
      )
    )
  }

  suspend fun markBroadcastSeen(id: String) {
    if (id.isNotBlank()) {
      sessionStore.setLastSeenBroadcastId(id)
    }
  }

  private suspend fun fetchLatestAdminBroadcast(): AdminNotificationConfig? {
    val resp = executeWithTokenRefresh { bearer ->
      api.getTabMetadataSingle(bearer = bearer, tabIdEq = "eq.admin_notification_config")
    }
    if (!resp.isSuccessful) return null
    val raw = resp.body()?.firstOrNull()?.bgClass ?: return null
    return runCatching { adminNotificationAdapter.fromJson(raw) }
      .getOrNull()
      ?.takeIf { it.id.isNotBlank() && it.title.isNotBlank() }
  }

  suspend fun snapshotLatestTipIds() {
    val tipsResp = executeWithTokenRefresh { bearer ->
      api.getLatestTips(bearer = bearer, limit = 1)
    }
    val codesResp = executeWithTokenRefresh { bearer ->
      api.getLatestSureCodes(bearer = bearer, limit = 1)
    }
    val (prevTipId, prevCodeId) = sessionStore.getLastSeenIds()
    val maxTipId = if (tipsResp.isSuccessful) {
      tipsResp.body()?.firstOrNull()?.id ?: prevTipId
    } else {
      prevTipId
    }
    val maxCodeId = if (codesResp.isSuccessful) {
      codesResp.body()?.firstOrNull()?.id ?: prevCodeId
    } else {
      prevCodeId
    }
    sessionStore.setLastSeenIds(maxTipId, maxCodeId)

    val currentBroadcast = runCatching { fetchLatestAdminBroadcast() }.getOrNull()
    if (currentBroadcast != null) {
      sessionStore.setLastSeenBroadcastId(currentBroadcast.id)
    }
  }

  suspend fun checkForNewAdminTips(): NewTipsCheckResult {
    val (lastTipId, lastCodeId) = sessionStore.getLastSeenIds()
    val lastBroadcastId = sessionStore.getLastSeenBroadcastId()
    val tipsResp = executeWithTokenRefresh { bearer ->
      api.getLatestTips(bearer = bearer, limit = 5)
    }
    val codesResp = executeWithTokenRefresh { bearer ->
      api.getLatestSureCodes(bearer = bearer, limit = 3)
    }
    val latestTips = if (tipsResp.isSuccessful) tipsResp.body().orEmpty() else emptyList()
    val latestCodes = if (codesResp.isSuccessful) codesResp.body().orEmpty() else emptyList()
    val latestBroadcast = runCatching { fetchLatestAdminBroadcast() }.getOrNull()

    val maxTipId = latestTips.mapNotNull { it.id }.maxOrNull() ?: lastTipId
    val maxCodeId = latestCodes.mapNotNull { it.id }.maxOrNull() ?: lastCodeId

    // First baseline check: record current IDs without firing a false notification
    if (lastTipId == 0L && lastCodeId == 0L && lastBroadcastId.isBlank()) {
      sessionStore.setLastSeenIds(maxTipId, maxCodeId)
      if (latestBroadcast != null) {
        sessionStore.setLastSeenBroadcastId(latestBroadcast.id)
      }
      return NewTipsCheckResult()
    }

    val newTips = latestTips.filter { (it.id ?: 0L) > lastTipId && it.isDivider != true }
    val newCodes = latestCodes.filter { (it.id ?: 0L) > lastCodeId }
    val newBroadcast = latestBroadcast?.takeIf { it.id != lastBroadcastId }

    if (maxTipId > lastTipId || maxCodeId > lastCodeId) {
      sessionStore.setLastSeenIds(maxOf(lastTipId, maxTipId), maxOf(lastCodeId, maxCodeId))
    }
    if (newBroadcast != null) {
      sessionStore.setLastSeenBroadcastId(newBroadcast.id)
    }

    return NewTipsCheckResult(
      newTips = newTips,
      newSureCodes = newCodes,
      adminBroadcast = newBroadcast
    )
  }
}
