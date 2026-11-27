package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class TipTabId(val id: String, val label: String) {
  FIVE_ODDS("5-odds", "Today's 5 Odds"),
  SURE_CODES("sure-codes", "Best Sure Codes"),
  SURE_SINGLE("sure-single", "Today's Sure Single Game"),
  TEN_ODDS("10-odds", "Today's 10 Odds"),
  ROLLOVER("rollover", "Today's Rollover Tip");

  companion object {
    val editableSections = listOf(FIVE_ODDS, SURE_SINGLE, TEN_ODDS, ROLLOVER)

    fun fromId(id: String): TipTabId = entries.find { it.id == id } ?: FIVE_ODDS
  }
}

@JsonClass(generateAdapter = true)
data class TabMetadataDto(
  @Json(name = "tab_id") val tabId: String = "",
  @Json(name = "display_title") val displayTitle: String? = null,
  @Json(name = "current_date_badge") val currentDateBadge: String? = null,
  @Json(name = "total_odds") val totalOdds: String? = null,
  @Json(name = "booking_code") val bookingCode: String? = null,
  @Json(name = "bg_class") val bgClass: String? = null
)

@JsonClass(generateAdapter = true)
data class BookingCodeEntry(
  @Json(name = "company") val company: String? = null,
  @Json(name = "code") val code: String? = null,
  @Json(name = "logo_url") val logoUrl: String? = null,
  @Json(name = "link_url") val linkUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class TipDto(
  @Json(name = "id") val id: Long? = null,
  @Json(name = "tab_id") val tabId: String = "",
  @Json(name = "league_tag") val leagueTag: String? = null,
  @Json(name = "match_teams") val matchTeams: String? = null,
  @Json(name = "pick") val pick: String? = null,
  @Json(name = "odds") val odds: String? = null,
  @Json(name = "status") val status: String? = "pending",
  @Json(name = "is_divider") val isDivider: Boolean? = false,
  @Json(name = "divider_text") val dividerText: String? = null,
  @Json(name = "booking_codes") val bookingCodes: List<BookingCodeEntry>? = null
)

@JsonClass(generateAdapter = true)
data class TipInsertPayload(
  @Json(name = "tab_id") val tabId: String,
  @Json(name = "league_tag") val leagueTag: String? = null,
  @Json(name = "match_teams") val matchTeams: String,
  @Json(name = "pick") val pick: String,
  @Json(name = "odds") val odds: String,
  @Json(name = "status") val status: String = "pending",
  @Json(name = "is_divider") val isDivider: Boolean = false,
  @Json(name = "divider_text") val dividerText: String? = null,
  @Json(name = "booking_codes") val bookingCodes: List<BookingCodeEntry>? = null
)

@JsonClass(generateAdapter = true)
data class TipStatusUpdatePayload(
  @Json(name = "status") val status: String
)

@JsonClass(generateAdapter = true)
data class TipUpdatePayload(
  @Json(name = "league_tag") val leagueTag: String? = null,
  @Json(name = "match_teams") val matchTeams: String,
  @Json(name = "pick") val pick: String,
  @Json(name = "odds") val odds: String,
  @Json(name = "status") val status: String = "pending",
  @Json(name = "is_divider") val isDivider: Boolean = false,
  @Json(name = "divider_text") val dividerText: String? = null,
  @Json(name = "booking_codes") val bookingCodes: List<BookingCodeEntry>? = null
)

@JsonClass(generateAdapter = true)
data class SureCodeDto(
  @Json(name = "id") val id: Long? = null,
  @Json(name = "bookmaker_name") val bookmakerName: String? = null,
  @Json(name = "booking_code") val bookingCode: String? = null,
  @Json(name = "slip_type") val slipType: String? = null,
  @Json(name = "odds") val odds: String? = null,
  @Json(name = "logo_url") val logoUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class SureCodeInsertPayload(
  @Json(name = "bookmaker_name") val bookmakerName: String,
  @Json(name = "booking_code") val bookingCode: String,
  @Json(name = "slip_type") val slipType: String,
  @Json(name = "odds") val odds: String,
  @Json(name = "logo_url") val logoUrl: String
)

@JsonClass(generateAdapter = true)
data class BookmakerLogo(
  val id: String = "",
  val name: String = "",
  val logoUrl: String = "",
  val linkUrl: String? = null,
  val isPrimary: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SponsoredBannerConfig(
  val enabled: Boolean = false,
  val imgUrl: String = "",
  val targetUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class ShareLinksConfig(
  val channel: String = "https://whatsapp.com/channel/0029VbDPygIDOQIXJpaulM01",
  val register1: String = "https://coldb10.com/nppkJVfx",
  val register2: String = "https://coldb10.com/wHhwJyQK"
)

@JsonClass(generateAdapter = true)
data class CommunityConfig(
  val brand: String = "BOCHA COMMUNITY",
  val waChannel: String = "https://whatsapp.com/channel/0029VbDPygIDOQIXJpaulM01",
  val waGroup1: String = "",
  val waGroup2: String = "",
  val telegram: String = ""
)

@JsonClass(generateAdapter = true)
data class UserSuggestion(
  val id: String = "",
  @Json(name = "target_tab") val targetTab: String = "5-odds",
  @Json(name = "league_tag") val leagueTag: String = "Football",
  @Json(name = "match_teams") val matchTeams: String = "",
  val pick: String = "",
  val odds: String = "",
  val note: String = "",
  @Json(name = "submitted_by") val submittedBy: String = "",
  @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class ExtractedMatchDraft(
  val id: String = "",
  val leagueTag: String = "",
  val matchTeams: String = "",
  val pick: String = "",
  val odds: String = ""
)

data class SlipAnalysisResult(
  val totalOdds: String,
  val bookingCode: String,
  val matches: List<ExtractedMatchDraft>
)

@JsonClass(generateAdapter = true)
data class SupabaseSignUpRequest(
  val email: String,
  val password: String,
  val data: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SupabaseSignInRequest(
  val email: String,
  val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseRefreshRequest(
  @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
  val id: String? = null,
  val email: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
  @Json(name = "access_token") val accessToken: String? = null,
  @Json(name = "refresh_token") val refreshToken: String? = null,
  val user: SupabaseUserDto? = null,
  val id: String? = null,
  val email: String? = null,
  val msg: String? = null,
  @Json(name = "error_description") val errorDescription: String? = null
)

data class AuthSession(
  val email: String,
  val accessToken: String,
  val refreshToken: String
)

fun isSafeHttpUrl(url: String?): Boolean {
  if (url.isNullOrBlank()) return false
  val trimmed = url.trim()
  return trimmed.startsWith("https://", ignoreCase = true) ||
    trimmed.startsWith("http://", ignoreCase = true)
}
