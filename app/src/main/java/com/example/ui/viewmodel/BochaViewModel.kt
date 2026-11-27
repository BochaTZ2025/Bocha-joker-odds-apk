package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.SlipAnalyzerService
import com.example.data.local.SessionStore
import com.example.data.model.BookingCodeEntry
import com.example.data.model.BookmakerLogo
import com.example.data.model.CommunityConfig
import com.example.data.model.ExtractedMatchDraft
import com.example.data.model.ShareLinksConfig
import com.example.data.model.SponsoredBannerConfig
import com.example.data.model.SureCodeInsertPayload
import com.example.data.model.TabMetadataDto
import com.example.data.model.TipInsertPayload
import com.example.data.model.TipTabId
import com.example.data.model.TipUpdatePayload
import com.example.data.model.UserSuggestion
import com.example.data.model.isSafeHttpUrl
import com.example.data.network.SupabaseApi
import com.example.data.network.SupabaseConfig
import com.example.data.repository.BochaRepository
import com.example.data.repository.SignUpOutcome
import com.example.notifications.TipNotificationHelper
import com.example.notifications.TipNotificationScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "BochaViewModel"

class BochaViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = BochaRepository(
    api = SupabaseApi.create(),
    sessionStore = SessionStore(application.applicationContext)
  )
  private val slipAnalyzer = SlipAnalyzerService(application.applicationContext)

  private val _uiState = MutableStateFlow(BochaUiState())
  val uiState: StateFlow<BochaUiState> = _uiState.asStateFlow()

  private val _toasts = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 8)
  val toasts: SharedFlow<ToastEvent> = _toasts.asSharedFlow()

  init {
    observeSessionAndPrefs()
    initialLoad()
  }

  private fun observeSessionAndPrefs() {
    viewModelScope.launch {
      repository.sessionFlow.collect { session ->
        val email = session?.email
        val isAdmin = email?.equals(SupabaseConfig.ADMIN_EMAIL, ignoreCase = true) == true
        _uiState.update { state ->
          state.copy(
            currentUserEmail = email,
            isAdmin = isAdmin,
            adminOpen = if (isAdmin) state.adminOpen else false
          )
        }
      }
    }
    viewModelScope.launch {
      repository.promoDismissedFlow.collect { dismissed ->
        _uiState.update { it.copy(promoDismissed = dismissed) }
      }
    }
    viewModelScope.launch {
      repository.notificationsEnabledFlow.collect { enabled ->
        _uiState.update { it.copy(notificationsEnabled = enabled) }
        val appContext = getApplication<Application>().applicationContext
        if (enabled && TipNotificationHelper.hasNotificationPermission(appContext)) {
          TipNotificationScheduler.schedule(appContext)
        } else if (!enabled) {
          TipNotificationScheduler.cancel(appContext)
        }
      }
    }
  }

  private fun initialLoad() {
    viewModelScope.launch {
      refreshGlobalConfigsQuietly()
      loadTabData(_uiState.value.activeTab)
      checkNewTipsQuietly()
    }
  }

  private suspend fun refreshGlobalConfigsQuietly() {
    try {
      val configs = repository.fetchGlobalConfigs()
      _uiState.update { it.copy(globalConfigs = configs) }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Failed loading global configs", e)
    }
  }

  fun selectTab(tab: TipTabId) {
    _uiState.update { it.copy(activeTab = tab) }
    viewModelScope.launch {
      loadTabData(tab)
    }
  }

  fun refreshCurrentTab() {
    viewModelScope.launch {
      refreshGlobalConfigsQuietly()
      loadTabData(_uiState.value.activeTab, showRefreshIndicator = true)
      checkNewTipsQuietly()
    }
  }

  private suspend fun checkNewTipsQuietly() {
    try {
      val appContext = getApplication<Application>().applicationContext
      if (!repository.isNotificationsEnabled()) return
      if (!TipNotificationHelper.hasNotificationPermission(appContext)) return
      val result = repository.checkForNewAdminTips()
      if (result.hasNewContent) {
        TipNotificationHelper.showNewTipsNotification(appContext, result)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Quiet new-tips check failed", e)
    }
  }

  private suspend fun loadTabData(tab: TipTabId, showRefreshIndicator: Boolean = false) {
    _uiState.update {
      it.copy(
        isRefreshing = showRefreshIndicator,
        tabLoadState = if (it.tabLoadState is TabLoadState.Success && showRefreshIndicator) {
          it.tabLoadState
        } else {
          TabLoadState.Loading
        }
      )
    }
    try {
      val data = repository.fetchTabData(tab.id)
      _uiState.update {
        it.copy(
          isRefreshing = false,
          tabLoadState = TabLoadState.Success(
            metadata = data.metadata,
            tips = data.tips,
            sureCodes = data.sureCodes
          )
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Error loading tab ${tab.id}", e)
      _uiState.update {
        it.copy(
          isRefreshing = false,
          tabLoadState = TabLoadState.Error(e.localizedMessage ?: "Failed to load tips.")
        )
      }
    }
  }

  fun dismissPromoBar() {
    viewModelScope.launch { repository.setPromoDismissed(true) }
  }

  fun setPromoBarVisible(visible: Boolean) {
    viewModelScope.launch { repository.setPromoDismissed(!visible) }
  }

  fun openSettings() {
    _uiState.update { it.copy(settingsOpen = true) }
  }

  fun closeSettings() {
    _uiState.update { it.copy(settingsOpen = false) }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val appContext = getApplication<Application>().applicationContext
      if (enabled) {
        try {
          repository.snapshotLatestTipIds()
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          Log.w(TAG, "Could not snapshot latest tip IDs", e)
        }
        repository.setNotificationsEnabled(true)
        TipNotificationScheduler.schedule(appContext)
        showToast("Push notifications enabled for new betting tips.")
      } else {
        repository.setNotificationsEnabled(false)
        TipNotificationScheduler.cancel(appContext)
        showToast("Push notifications disabled.")
      }
    }
  }

  fun showToast(message: String, isError: Boolean = false) {
    _toasts.tryEmit(ToastEvent(message, isError))
  }

  fun buildShareText(code: String, bookmakerName: String?): String {
    val links = _uiState.value.globalConfigs.shareLinks
    return buildString {
      appendLine("BIG BOCHA JOKER TIPS")
      appendLine("${bookmakerName?.ifBlank { "Coldbet" } ?: "Coldbet"} Booking Code: $code")
      appendLine("View all daily tickets here: ${links.channel}")
      appendLine("Register now: ${links.register1}")
      append(links.register2)
    }
  }

  // Auth
  fun openAuthModal(mode: AuthMode = AuthMode.REGISTER) {
    _uiState.update {
      it.copy(
        authModalOpen = true,
        authMode = mode,
        authError = null,
        authInfo = null
      )
    }
  }

  fun closeAuthModal() {
    _uiState.update { it.copy(authModalOpen = false, authError = null, authInfo = null) }
  }

  fun switchAuthMode(mode: AuthMode) {
    _uiState.update { it.copy(authMode = mode, authError = null, authInfo = null) }
  }

  fun submitAuth(fullName: String, email: String, password: String, confirmPassword: String) {
    val mode = _uiState.value.authMode
    val cleanEmail = email.trim().lowercase()
    if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
      _uiState.update { it.copy(authError = "Please enter a valid email address.") }
      return
    }
    if (password.length < 6) {
      _uiState.update { it.copy(authError = "Password must be at least 6 characters.") }
      return
    }
    if (mode == AuthMode.REGISTER && password != confirmPassword) {
      _uiState.update { it.copy(authError = "Passwords do not match.") }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(authBusy = true, authError = null, authInfo = null) }
      try {
        if (mode == AuthMode.REGISTER) {
          when (val outcome = repository.signUp(cleanEmail, password, fullName)) {
            is SignUpOutcome.SignedIn -> {
              val isAdmin = outcome.session.email.equals(SupabaseConfig.ADMIN_EMAIL, true)
              _uiState.update {
                it.copy(
                  authBusy = false,
                  authModalOpen = false,
                  adminOpen = isAdmin
                )
              }
              showToast("Welcome, ${outcome.session.email}!")
              if (isAdmin) refreshAdminPanels()
            }
            SignUpOutcome.ConfirmationRequired -> {
              _uiState.update {
                it.copy(
                  authBusy = false,
                  authMode = AuthMode.LOGIN,
                  authInfo = "Registration complete! Check your email to confirm, then sign in."
                )
              }
            }
          }
        } else {
          val session = repository.signIn(cleanEmail, password)
          val isAdmin = session.email.equals(SupabaseConfig.ADMIN_EMAIL, true)
          _uiState.update {
            it.copy(
              authBusy = false,
              authModalOpen = false,
              adminOpen = isAdmin
            )
          }
          showToast("Signed in as ${session.email}")
          if (isAdmin) refreshAdminPanels()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update {
          it.copy(authBusy = false, authError = e.localizedMessage ?: "Authentication failed.")
        }
      }
    }
  }

  fun signOut() {
    viewModelScope.launch {
      repository.signOut()
      showToast("Signed out.")
    }
  }

  // Member Suggestions
  fun openSuggestModal() {
    if (_uiState.value.currentUserEmail == null) {
      openAuthModal(AuthMode.REGISTER)
      return
    }
    _uiState.update {
      it.copy(suggestModalOpen = true, suggestError = null, suggestSuccess = null)
    }
  }

  fun closeSuggestModal() {
    _uiState.update { it.copy(suggestModalOpen = false) }
  }

  fun submitSuggestion(
    targetTab: TipTabId,
    league: String,
    matchTeams: String,
    pick: String,
    odds: String,
    note: String
  ) {
    val email = _uiState.value.currentUserEmail
    if (email.isNullOrBlank()) {
      openAuthModal(AuthMode.REGISTER)
      return
    }
    if (matchTeams.isBlank() || pick.isBlank()) {
      _uiState.update { it.copy(suggestError = "Match teams and pick are required.") }
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(suggestBusy = true, suggestError = null, suggestSuccess = null) }
      try {
        val entry = UserSuggestion(
          id = System.currentTimeMillis().toString(),
          targetTab = targetTab.id,
          leagueTag = league.trim().ifBlank { "Football" },
          matchTeams = matchTeams.trim(),
          pick = pick.trim(),
          odds = odds.trim().ifBlank { "1.50" },
          note = note.trim(),
          submittedBy = email,
          createdAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        )
        val updated = (listOf(entry) + _uiState.value.globalConfigs.userSuggestions).take(50)
        repository.saveUserSuggestions(updated)
        _uiState.update {
          it.copy(
            suggestBusy = false,
            suggestSuccess = "Suggestion sent to admin queue!",
            globalConfigs = it.globalConfigs.copy(userSuggestions = updated)
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update {
          it.copy(suggestBusy = false, suggestError = e.localizedMessage ?: "Failed to send suggestion.")
        }
      }
    }
  }

  // Admin Console
  fun openAdminConsole() {
    if (!_uiState.value.isAdmin) return
    _uiState.update { it.copy(adminOpen = true) }
    refreshAdminPanels()
  }

  fun closeAdminConsole() {
    _uiState.update { it.copy(adminOpen = false) }
  }

  fun selectAdminTab(tab: AdminTab) {
    _uiState.update { it.copy(adminState = it.adminState.copy(activeAdminTab = tab)) }
  }

  fun setTargetAddSection(tab: TipTabId) {
    _uiState.update { it.copy(adminState = it.adminState.copy(targetAddSection = tab)) }
  }

  fun refreshAdminPanels() {
    if (!_uiState.value.isAdmin) return
    viewModelScope.launch {
      _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = true)) }
      try {
        refreshGlobalConfigsQuietly()
        val manageSec = _uiState.value.adminState.manageSection
        val manageData = repository.fetchTabData(manageSec.id)
        val sureCodesData = repository.fetchTabData(TipTabId.SURE_CODES.id)
        _uiState.update {
          it.copy(
            adminState = it.adminState.copy(
              isBusy = false,
              manageMeta = manageData.metadata,
              manageTips = manageData.tips,
              sureCodesMeta = sureCodesData.metadata,
              adminSureCodes = sureCodesData.sureCodes
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = false)) }
        showToast(e.localizedMessage ?: "Sync failed.", true)
      }
    }
  }

  fun selectManageSection(tab: TipTabId) {
    _uiState.update { it.copy(adminState = it.adminState.copy(manageSection = tab, isBusy = true)) }
    viewModelScope.launch {
      try {
        val data = repository.fetchTabData(tab.id)
        _uiState.update {
          it.copy(
            adminState = it.adminState.copy(
              isBusy = false,
              manageMeta = data.metadata,
              manageTips = data.tips
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = false)) }
        showToast(e.localizedMessage ?: "Failed loading section.", true)
      }
    }
  }

  // AI Betting Slip Analyzer (Firebase AI Logic)
  fun onSlipImageSelected(uri: Uri?) {
    if (uri == null) return
    _uiState.update {
      it.copy(
        adminState = it.adminState.copy(
          selectedSlipUri = uri,
          slipAiState = SlipAiState.Idle
        )
      )
    }
  }

  fun analyzeSlipWithGemini() {
    val uri = _uiState.value.adminState.selectedSlipUri
    if (uri == null) {
      showToast("Select a betting slip photo first.", true)
      return
    }
    viewModelScope.launch {
      _uiState.update {
        it.copy(adminState = it.adminState.copy(slipAiState = SlipAiState.Analyzing))
      }
      try {
        val result = slipAnalyzer.analyzeSlipImage(uri)
        _uiState.update {
          it.copy(
            adminState = it.adminState.copy(
              slipAiState = SlipAiState.Ready("Extracted ${result.matches.size} match(es)."),
              extractedDrafts = result.matches,
              detectedTotalOdds = result.totalOdds,
              detectedBookingCode = result.bookingCode
            )
          )
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Gemini slip analysis timed out", e)
        _uiState.update {
          it.copy(
            adminState = it.adminState.copy(
              slipAiState = SlipAiState.Error("Analysis timed out after 60 seconds. Please try again.")
            )
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Gemini slip analysis failed", e)
        _uiState.update {
          it.copy(
            adminState = it.adminState.copy(
              slipAiState = SlipAiState.Error(e.localizedMessage ?: "AI analysis failed.")
            )
          )
        }
      }
    }
  }

  fun updateDraft(id: String, transform: (ExtractedMatchDraft) -> ExtractedMatchDraft) {
    _uiState.update { state ->
      val updated = state.adminState.extractedDrafts.map { if (it.id == id) transform(it) else it }
      state.copy(adminState = state.adminState.copy(extractedDrafts = updated))
    }
  }

  fun removeDraft(id: String) {
    _uiState.update { state ->
      val updated = state.adminState.extractedDrafts.filterNot { it.id == id }
      state.copy(adminState = state.adminState.copy(extractedDrafts = updated))
    }
  }

  fun addEmptyDraftRow() {
    _uiState.update { state ->
      val updated = state.adminState.extractedDrafts + ExtractedMatchDraft(id = UUID.randomUUID().toString())
      state.copy(adminState = state.adminState.copy(extractedDrafts = updated))
    }
  }

  fun setDetectedTotalOdds(value: String) {
    _uiState.update { it.copy(adminState = it.adminState.copy(detectedTotalOdds = value)) }
  }

  fun setDetectedBookingCode(value: String) {
    _uiState.update { it.copy(adminState = it.adminState.copy(detectedBookingCode = value)) }
  }

  fun setReplaceExistingOnSave(replace: Boolean) {
    _uiState.update { it.copy(adminState = it.adminState.copy(replaceExistingOnSave = replace)) }
  }

  fun saveExtractedDrafts() {
    val admin = _uiState.value.adminState
    val target = admin.targetAddSection.id
    val valid = admin.extractedDrafts.filter { it.matchTeams.isNotBlank() }
    if (valid.isEmpty()) {
      showToast("Add at least one match with teams.", true)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = true)) }
      try {
        if (admin.replaceExistingOnSave) {
          repository.clearTipsInTab(target)
        }
        val payloads = valid.map { m ->
          TipInsertPayload(
            tabId = target,
            leagueTag = m.leagueTag.trim(),
            matchTeams = m.matchTeams.trim(),
            pick = m.pick.trim(),
            odds = m.odds.trim(),
            status = "pending",
            isDivider = false
          )
        }
        repository.insertTips(payloads)

        val tot = admin.detectedTotalOdds.trim()
        val bcode = admin.detectedBookingCode.trim()
        if (tot.isNotBlank() || bcode.isNotBlank()) {
          val existing = repository.fetchTabData(target).metadata
          val defaultDate = SimpleDateFormat("dd MMMM yyyy", Locale.UK).format(Date()).uppercase(Locale.UK)
          repository.upsertTabMetadata(
            TabMetadataDto(
              tabId = target,
              displayTitle = existing?.displayTitle ?: target.uppercase(),
              currentDateBadge = existing?.currentDateBadge ?: defaultDate,
              totalOdds = tot.ifBlank { existing?.totalOdds.orEmpty() },
              bookingCode = bcode.ifBlank { existing?.bookingCode.orEmpty() },
              bgClass = existing?.bgClass.orEmpty()
            )
          )
        }
        _uiState.update {
          it.copy(
            adminState = it.adminState.copy(
              isBusy = false,
              extractedDrafts = emptyList(),
              slipAiState = SlipAiState.Idle
            )
          )
        }
        showToast("Saved ${valid.size} match(es) to $target.")
        refreshAdminPanels()
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = false)) }
        showToast(e.localizedMessage ?: "Failed saving extracted matches.", true)
      }
    }
  }

  fun addManualTip(
    isDivider: Boolean,
    dividerText: String,
    league: String,
    matchTeams: String,
    pick: String,
    odds: String,
    status: String,
    multiCodes: List<BookingCodeEntry>,
    onSuccess: () -> Unit
  ) {
    val target = _uiState.value.adminState.targetAddSection.id
    if (isDivider && dividerText.isBlank()) {
      showToast("Enter divider label.", true)
      return
    }
    if (!isDivider && matchTeams.isBlank()) {
      showToast("Enter match teams.", true)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = true)) }
      try {
        val cleanedCodes = multiCodes.filter { !it.company.isNullOrBlank() && !it.code.isNullOrBlank() }
        val payload = if (isDivider) {
          TipInsertPayload(
            tabId = target,
            matchTeams = "",
            pick = "",
            odds = "",
            status = "pending",
            isDivider = true,
            dividerText = dividerText.trim()
          )
        } else {
          TipInsertPayload(
            tabId = target,
            leagueTag = league.trim(),
            matchTeams = matchTeams.trim(),
            pick = pick.trim(),
            odds = odds.trim(),
            status = status,
            isDivider = false,
            bookingCodes = cleanedCodes.ifEmpty { null }
          )
        }
        repository.insertTips(listOf(payload))
        showToast("Match added!")
        onSuccess()
        refreshAdminPanels()
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = false)) }
        showToast(e.localizedMessage ?: "Failed adding match.", true)
      }
    }
  }

  fun approveSuggestion(item: UserSuggestion) {
    viewModelScope.launch {
      try {
        repository.insertTips(
          listOf(
            TipInsertPayload(
              tabId = item.targetTab,
              leagueTag = item.leagueTag,
              matchTeams = item.matchTeams,
              pick = item.pick,
              odds = item.odds,
              status = "pending",
              isDivider = false
            )
          )
        )
        dismissSuggestion(item.id, showMsg = false)
        showToast("Published suggested match.")
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Approve failed.", true)
      }
    }
  }

  fun dismissSuggestion(id: String, showMsg: Boolean = true) {
    viewModelScope.launch {
      try {
        val updated = _uiState.value.globalConfigs.userSuggestions.filterNot { it.id == id }
        repository.saveUserSuggestions(updated)
        _uiState.update {
          it.copy(globalConfigs = it.globalConfigs.copy(userSuggestions = updated))
        }
        if (showMsg) showToast("Suggestion dismissed.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Failed dismissing suggestion.", true)
      }
    }
  }

  // Manage Sections
  fun saveSectionMetadata(
    tabId: TipTabId,
    title: String,
    dateBadge: String,
    totalOdds: String,
    bookingCode: String,
    bgUrl: String
  ) {
    viewModelScope.launch {
      try {
        repository.upsertTabMetadata(
          TabMetadataDto(
            tabId = tabId.id,
            displayTitle = title.trim(),
            currentDateBadge = dateBadge.trim(),
            totalOdds = totalOdds.trim(),
            bookingCode = bookingCode.trim(),
            bgClass = bgUrl.trim()
          )
        )
        showToast("Section details saved.")
        refreshAdminPanels()
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Save failed.", true)
      }
    }
  }

  fun clearSectionMatches(tabId: TipTabId) {
    viewModelScope.launch {
      try {
        repository.clearTipsInTab(tabId.id)
        showToast("Cleared section matches.")
        selectManageSection(tabId)
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Clear failed.", true)
      }
    }
  }

  fun updateTipStatus(tipId: Long, status: String) {
    viewModelScope.launch {
      try {
        repository.updateTipStatus(tipId, status)
        showToast("Status updated.")
        selectManageSection(_uiState.value.adminState.manageSection)
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Update failed.", true)
      }
    }
  }

  fun updateTip(
    tipId: Long,
    isDivider: Boolean,
    dividerText: String,
    league: String,
    matchTeams: String,
    pick: String,
    odds: String,
    status: String,
    multiCodes: List<BookingCodeEntry>,
    onSuccess: () -> Unit
  ) {
    if (isDivider && dividerText.isBlank()) {
      showToast("Enter divider label.", true)
      return
    }
    if (!isDivider && matchTeams.isBlank()) {
      showToast("Enter match teams.", true)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = true)) }
      try {
        val cleanedCodes = multiCodes.filter { !it.company.isNullOrBlank() && !it.code.isNullOrBlank() }
        val payload = if (isDivider) {
          TipUpdatePayload(
            leagueTag = "",
            matchTeams = "",
            pick = "",
            odds = "",
            status = "pending",
            isDivider = true,
            dividerText = dividerText.trim(),
            bookingCodes = null
          )
        } else {
          TipUpdatePayload(
            leagueTag = league.trim(),
            matchTeams = matchTeams.trim(),
            pick = pick.trim(),
            odds = odds.trim(),
            status = status,
            isDivider = false,
            dividerText = null,
            bookingCodes = cleanedCodes.ifEmpty { null }
          )
        }
        repository.updateTip(tipId, payload)
        showToast("Match updated.")
        onSuccess()
        selectManageSection(_uiState.value.adminState.manageSection)
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update { it.copy(adminState = it.adminState.copy(isBusy = false)) }
        showToast(e.localizedMessage ?: "Failed updating match.", true)
      }
    }
  }

  fun deleteTip(tipId: Long) {
    viewModelScope.launch {
      try {
        repository.deleteTip(tipId)
        showToast("Match deleted.")
        selectManageSection(_uiState.value.adminState.manageSection)
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Delete failed.", true)
      }
    }
  }

  // Sure Codes
  fun saveSureCodesHeader(title: String, dateBadge: String, bgUrl: String) {
    viewModelScope.launch {
      try {
        repository.upsertTabMetadata(
          TabMetadataDto(
            tabId = TipTabId.SURE_CODES.id,
            displayTitle = title.trim(),
            currentDateBadge = dateBadge.trim(),
            bgClass = bgUrl.trim()
          )
        )
        showToast("Sure Codes header saved.")
        refreshAdminPanels()
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Save failed.", true)
      }
    }
  }

  fun addSureCode(
    bookmaker: String,
    code: String,
    slipType: String,
    odds: String,
    logoUrl: String,
    onSuccess: () -> Unit
  ) {
    if (bookmaker.isBlank() || code.isBlank()) {
      showToast("Bookmaker and booking code are required.", true)
      return
    }
    viewModelScope.launch {
      try {
        repository.insertSureCode(
          SureCodeInsertPayload(
            bookmakerName = bookmaker.trim(),
            bookingCode = code.trim(),
            slipType = slipType.trim(),
            odds = odds.trim(),
            logoUrl = logoUrl.trim()
          )
        )
        showToast("Sure code added.")
        onSuccess()
        refreshAdminPanels()
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Add failed.", true)
      }
    }
  }

  fun deleteSureCode(id: Long) {
    viewModelScope.launch {
      try {
        repository.deleteSureCode(id)
        showToast("Sure code deleted.")
        refreshAdminPanels()
        loadTabData(_uiState.value.activeTab)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Delete failed.", true)
      }
    }
  }

  // Bookmaker Logos
  fun saveBookmakerLogo(
    name: String,
    logoUrl: String,
    linkUrl: String,
    isPrimary: Boolean,
    onSuccess: () -> Unit
  ) {
    if (name.isBlank() || !isSafeHttpUrl(logoUrl)) {
      showToast("Valid bookmaker name and http(s) logo URL required.", true)
      return
    }
    viewModelScope.launch {
      try {
        val current = _uiState.value.globalConfigs.bookmakerLogos
          .map { if (isPrimary) it.copy(isPrimary = false) else it }
          .toMutableList()
        val idx = current.indexOfFirst { it.name.equals(name.trim(), ignoreCase = true) }
        val cleanLink = linkUrl.trim().takeIf { it.isNotBlank() }
        if (idx >= 0) {
          current[idx] = current[idx].copy(
            name = name.trim(),
            logoUrl = logoUrl.trim(),
            linkUrl = cleanLink,
            isPrimary = isPrimary
          )
        } else {
          val slug = name.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
          current.add(
            BookmakerLogo(
              id = "$slug-${System.currentTimeMillis()}",
              name = name.trim(),
              logoUrl = logoUrl.trim(),
              linkUrl = cleanLink,
              isPrimary = isPrimary
            )
          )
        }
        repository.saveBookmakerLogos(current)
        _uiState.update { it.copy(globalConfigs = it.globalConfigs.copy(bookmakerLogos = current)) }
        onSuccess()
        showToast("Bookmaker logo saved.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Save failed.", true)
      }
    }
  }

  fun setPrimaryBookmaker(id: String) {
    viewModelScope.launch {
      try {
        val updated = _uiState.value.globalConfigs.bookmakerLogos.map { it.copy(isPrimary = it.id == id) }
        repository.saveBookmakerLogos(updated)
        _uiState.update { it.copy(globalConfigs = it.globalConfigs.copy(bookmakerLogos = updated)) }
        showToast("Primary bookmaker updated.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Update failed.", true)
      }
    }
  }

  fun deleteBookmakerLogo(id: String) {
    viewModelScope.launch {
      try {
        val updated = _uiState.value.globalConfigs.bookmakerLogos.filterNot { it.id == id }
        repository.saveBookmakerLogos(updated)
        _uiState.update { it.copy(globalConfigs = it.globalConfigs.copy(bookmakerLogos = updated)) }
        showToast("Logo removed.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Delete failed.", true)
      }
    }
  }

  // Banners & Links
  fun saveBannerConfig(enabled: Boolean, imgUrl: String, targetUrl: String) {
    viewModelScope.launch {
      try {
        val cfg = SponsoredBannerConfig(
          enabled = enabled && imgUrl.isNotBlank(),
          imgUrl = imgUrl.trim(),
          targetUrl = targetUrl.trim()
        )
        repository.saveBannerConfig(cfg)
        _uiState.update { it.copy(globalConfigs = it.globalConfigs.copy(bannerConfig = cfg)) }
        showToast("Banner saved.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Banner save failed.", true)
      }
    }
  }

  fun saveShareLinksConfig(channel: String, reg1: String, reg2: String) {
    viewModelScope.launch {
      try {
        val cfg = ShareLinksConfig(
          channel = channel.trim(),
          register1 = reg1.trim(),
          register2 = reg2.trim()
        )
        repository.saveShareLinksConfig(cfg)
        _uiState.update { it.copy(globalConfigs = it.globalConfigs.copy(shareLinks = cfg)) }
        showToast("Share links saved.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Share links save failed.", true)
      }
    }
  }

  fun saveCommunityConfig(
    brand: String,
    waChannel: String,
    waGroup1: String,
    waGroup2: String,
    telegram: String
  ) {
    viewModelScope.launch {
      try {
        val cfg = CommunityConfig(
          brand = brand.trim().ifBlank { "BOCHA COMMUNITY" },
          waChannel = waChannel.trim(),
          waGroup1 = waGroup1.trim(),
          waGroup2 = waGroup2.trim(),
          telegram = telegram.trim()
        )
        repository.saveCommunityConfig(cfg)
        _uiState.update { it.copy(globalConfigs = it.globalConfigs.copy(community = cfg)) }
        showToast("Community links saved.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        showToast(e.localizedMessage ?: "Community links save failed.", true)
      }
    }
  }
}
