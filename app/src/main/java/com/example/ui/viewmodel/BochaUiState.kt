package com.example.ui.viewmodel

import android.net.Uri
import com.example.data.model.BookmakerLogo
import com.example.data.model.ExtractedMatchDraft
import com.example.data.model.SureCodeDto
import com.example.data.model.TabMetadataDto
import com.example.data.model.TipDto
import com.example.data.model.TipTabId
import com.example.data.repository.GlobalConfigs

enum class AuthMode { REGISTER, LOGIN }

enum class AdminTab(val label: String) {
  ADD("AI Photo & Add"),
  MANAGE("Manage Sections"),
  CODES("Sure Codes"),
  LOGOS("Bookmaker Logos"),
  NOTIFY("Send Alert"),
  SETTINGS("Banners & Links")
}

sealed interface TabLoadState {
  data object Loading : TabLoadState
  data class Success(
    val metadata: TabMetadataDto?,
    val tips: List<TipDto>,
    val sureCodes: List<SureCodeDto>
  ) : TabLoadState
  data class Error(val message: String) : TabLoadState
}

sealed interface SlipAiState {
  data object Idle : SlipAiState
  data object Analyzing : SlipAiState
  data class Ready(val statusMessage: String) : SlipAiState
  data class Error(val message: String) : SlipAiState
}

data class AdminUiState(
  val activeAdminTab: AdminTab = AdminTab.ADD,
  val targetAddSection: TipTabId = TipTabId.FIVE_ODDS,
  val selectedSlipUri: Uri? = null,
  val slipAiState: SlipAiState = SlipAiState.Idle,
  val extractedDrafts: List<ExtractedMatchDraft> = emptyList(),
  val detectedTotalOdds: String = "",
  val detectedBookingCode: String = "",
  val replaceExistingOnSave: Boolean = false,
  val manageSection: TipTabId = TipTabId.FIVE_ODDS,
  val manageMeta: TabMetadataDto? = null,
  val manageTips: List<TipDto> = emptyList(),
  val sureCodesMeta: TabMetadataDto? = null,
  val adminSureCodes: List<SureCodeDto> = emptyList(),
  val isBusy: Boolean = false
)

data class BochaUiState(
  val activeTab: TipTabId = TipTabId.FIVE_ODDS,
  val tabLoadState: TabLoadState = TabLoadState.Loading,
  val isRefreshing: Boolean = false,
  val currentUserEmail: String? = null,
  val isAdmin: Boolean = false,
  val globalConfigs: GlobalConfigs = GlobalConfigs(),
  val promoDismissed: Boolean = false,
  val notificationsEnabled: Boolean = false,
  val settingsOpen: Boolean = false,
  val authModalOpen: Boolean = false,
  val authMode: AuthMode = AuthMode.REGISTER,
  val authBusy: Boolean = false,
  val authError: String? = null,
  val authInfo: String? = null,
  val adminOpen: Boolean = false,
  val adminState: AdminUiState = AdminUiState()
) {
  val allSections: List<TipTabId>
    get() {
      val overrides = globalConfigs.sectionsConfig.labelOverrides
      val builtIn = TipTabId.entries.map { base ->
        val customLabel = overrides[base.id]?.takeIf { it.isNotBlank() }
        if (customLabel != null) base.copy(label = customLabel) else base
      }
      val custom = globalConfigs.sectionsConfig.customSections
        .filter { c -> builtIn.none { it.id == c.id } }
        .map { it.copy(isCustom = true) }
      return builtIn + custom
    }

  val editableSections: List<TipTabId>
    get() = allSections.filter { it.id != TipTabId.SURE_CODES.id }

  fun resolveSection(id: String): TipTabId = TipTabId.fromId(id, allSections)

  fun resolveBookmaker(name: String?): BookmakerLogo? {
    if (name.isNullOrBlank()) return null
    val lower = name.trim().lowercase()
    val logos = globalConfigs.bookmakerLogos
    logos.firstOrNull { it.name.trim().lowercase() == lower }?.let { return it }
    val norm = lower.replace(Regex("[^a-z0-9]"), "")
    return logos.firstOrNull { it.name.trim().lowercase().replace(Regex("[^a-z0-9]"), "") == norm }
  }

  fun primaryBookmaker(): BookmakerLogo? {
    val logos = globalConfigs.bookmakerLogos
    return logos.firstOrNull { it.isPrimary }
      ?: resolveBookmaker("ColdBet")
      ?: logos.firstOrNull()
  }
}

data class ToastEvent(
  val message: String,
  val isError: Boolean = false
)
