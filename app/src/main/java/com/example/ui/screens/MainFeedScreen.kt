package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.TipTabId
import com.example.data.model.isSafeHttpUrl
import com.example.data.network.SupabaseConfig
import com.example.ui.components.BochaDrawerSheet
import com.example.ui.components.BookingCodesBox
import com.example.ui.components.GradientStadiumScrim
import com.example.ui.components.SponsoredBannerCard
import com.example.ui.components.StickyPromoBar
import com.example.ui.components.SureCodesCompactTable
import com.example.ui.components.TableTextShadow
import com.example.ui.components.TipsCompactTable
import com.example.ui.components.copyToClipboard
import com.example.ui.components.openExternalUrl
import com.example.ui.components.shareTextViaIntent
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BochaGreenBright
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.LostRedSoft
import com.example.ui.theme.MonoTabularStyle
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.BochaUiState
import com.example.ui.viewmodel.BochaViewModel
import com.example.ui.viewmodel.TabLoadState
import kotlinx.coroutines.launch

@Composable
fun MainFeedScreen(
  initialTabId: String? = null,
  viewModel: BochaViewModel = viewModel()
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(initialTabId) {
    if (!initialTabId.isNullOrBlank()) {
      viewModel.selectTab(TipTabId.fromId(initialTabId))
    }
  }

  LaunchedEffect(Unit) {
    viewModel.toasts.collect { toast ->
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(toast.message)
    }
  }

  val remoteBgUrl = remember(uiState.tabLoadState) {
    val metaBg = (uiState.tabLoadState as? TabLoadState.Success)?.metadata?.bgClass
    if (isSafeHttpUrl(metaBg) &&
      !metaBg!!.contains(".avif", ignoreCase = true) &&
      !metaBg.contains(".heic", ignoreCase = true)
    ) {
      metaBg
    } else {
      null
    }
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    drawerContent = {
      BochaDrawerSheet(
        activeTab = uiState.activeTab,
        community = uiState.globalConfigs.community,
        currentUserEmail = uiState.currentUserEmail,
        isAdmin = uiState.isAdmin,
        onSelectTab = viewModel::selectTab,
        onOpenLink = { url -> openExternalUrl(context, url) },
        onOpenAuth = { viewModel.openAuthModal() },
        onOpenSuggest = viewModel::openSuggestModal,
        onOpenAdmin = viewModel::openAdminConsole,
        onOpenSettings = viewModel::openSettings,
        onSignOut = viewModel::signOut,
        onClose = { scope.launch { drawerState.close() } }
      )
    }
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(ObsidianBg)
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_stadium_bg_1795763415269),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
      )
      if (remoteBgUrl != null) {
        AsyncImage(
          model = remoteBgUrl,
          contentDescription = null,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize()
        )
      }
      GradientStadiumScrim(modifier = Modifier.fillMaxSize())

      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
          SnackbarHost(hostState = snackbarHostState) { data ->
            Snackbar(
              snackbarData = data,
              containerColor = BochaGreen,
              contentColor = Color.White
            )
          }
        },
        bottomBar = {
          AnimatedVisibility(visible = !uiState.promoDismissed) {
            StickyPromoBar(
              onClaimClick = { openExternalUrl(context, uiState.globalConfigs.shareLinks.register1) },
              onDismiss = viewModel::dismissPromoBar
            )
          }
        }
      ) { innerPadding ->
        BoxWithConstraints(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
        ) {
          val isWide = maxWidth >= 700.dp

          Row(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
              NavigationRail(
                containerColor = ObsidianSurface.copy(alpha = 0.72f),
                contentColor = Color.White,
                modifier = Modifier
                  .fillMaxHeight()
                  .statusBarsPadding()
              ) {
                Spacer(modifier = Modifier.height(12.dp))
                TipTabId.entries.forEach { tab ->
                  val selected = tab == uiState.activeTab
                  NavigationRailItem(
                    selected = selected,
                    onClick = { viewModel.selectTab(tab) },
                    icon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = tab.label) },
                    label = {
                      Text(
                        text = tab.label.replace("Today's ", ""),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    },
                    colors = NavigationRailItemDefaults.colors(
                      selectedIconColor = Color.White,
                      selectedTextColor = EmeraldNeon,
                      indicatorColor = BochaGreen,
                      unselectedIconColor = TextSecondary,
                      unselectedTextColor = TextMuted
                    )
                  )
                }
                Spacer(modifier = Modifier.weight(1f))
                NavigationRailItem(
                  selected = uiState.settingsOpen,
                  onClick = viewModel::openSettings,
                  icon = {
                    Icon(
                      Icons.Default.Settings,
                      contentDescription = stringResource(R.string.cd_open_settings)
                    )
                  },
                  label = { Text(stringResource(R.string.settings_title), fontSize = 10.sp) },
                  colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = EmeraldNeon,
                    indicatorColor = BochaGreen,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextMuted
                  ),
                  modifier = Modifier.padding(bottom = 8.dp)
                )
              }
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .statusBarsPadding()
            ) {
              BochaTopBar(
                uiState = uiState,
                onOpenMenu = { scope.launch { drawerState.open() } },
                onHome = { viewModel.selectTab(TipTabId.FIVE_ODDS) },
                onRefresh = viewModel::refreshCurrentTab,
                onOpenSettings = viewModel::openSettings,
                onSuggest = viewModel::openSuggestModal,
                onAdmin = viewModel::openAdminConsole,
                onSignOut = viewModel::signOut,
                onAuth = { viewModel.openAuthModal() },
                modifier = Modifier
                  .widthIn(max = 640.dp)
                  .fillMaxWidth()
              )

              if (!isWide) {
                SectionTabsRow(
                  activeTab = uiState.activeTab,
                  onSelect = viewModel::selectTab,
                  modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                )
              }

              FeedContentBody(
                uiState = uiState,
                onCopyCode = { code ->
                  copyToClipboard(context, "Booking Code", code) { ok ->
                    viewModel.showToast(
                      if (ok) "Copied to clipboard!" else "Copy failed.",
                      isError = !ok
                    )
                  }
                },
                onShareCode = { code, bm ->
                  shareTextViaIntent(context, viewModel.buildShareText(code, bm))
                },
                onOpenLink = { url -> openExternalUrl(context, url) },
                onRetry = viewModel::refreshCurrentTab,
                onOpenSuggest = viewModel::openSuggestModal,
                modifier = Modifier
                  .weight(1f)
                  .widthIn(max = 640.dp)
                  .fillMaxWidth()
              )
            }
          }
        }
      }
    }
  }

  if (uiState.authModalOpen) {
    AuthDialog(
      mode = uiState.authMode,
      isBusy = uiState.authBusy,
      errorMessage = uiState.authError,
      infoMessage = uiState.authInfo,
      onSwitchMode = viewModel::switchAuthMode,
      onSubmit = viewModel::submitAuth,
      onDismiss = viewModel::closeAuthModal
    )
  }

  if (uiState.suggestModalOpen) {
    SuggestMatchDialog(
      isBusy = uiState.suggestBusy,
      errorMessage = uiState.suggestError,
      successMessage = uiState.suggestSuccess,
      onSubmit = viewModel::submitSuggestion,
      onDismiss = viewModel::closeSuggestModal
    )
  }

  if (uiState.adminOpen && uiState.isAdmin) {
    AdminConsoleSheet(uiState = uiState, viewModel = viewModel)
  }

  if (uiState.settingsOpen) {
    SettingsScreen(
      notificationsEnabled = uiState.notificationsEnabled,
      promoBarVisible = !uiState.promoDismissed,
      onToggleNotifications = viewModel::setNotificationsEnabled,
      onTogglePromoBar = viewModel::setPromoBarVisible,
      onPermissionDenied = {
        viewModel.showToast(
          "Notification permission is required to alert you when new tips are posted.",
          isError = true
        )
      },
      onClose = viewModel::closeSettings
    )
  }
}

@Composable
private fun BochaTopBar(
  uiState: BochaUiState,
  onOpenMenu: () -> Unit,
  onHome: () -> Unit,
  onRefresh: () -> Unit,
  onOpenSettings: () -> Unit,
  onSuggest: () -> Unit,
  onAdmin: () -> Unit,
  onSignOut: () -> Unit,
  onAuth: () -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
    modifier = modifier.padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      modifier = Modifier.weight(1f)
    ) {
      IconButton(
        onClick = onOpenMenu,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .clip(RoundedCornerShape(8.dp))
          .background(Color(0x99121212))
          .testTag("top_menu_button")
      ) {
        Icon(
          Icons.Default.Menu,
          contentDescription = stringResource(R.string.cd_open_menu),
          tint = EmeraldNeon
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onHome)
          .padding(horizontal = 4.dp, vertical = 4.dp)
          .testTag("brand_home_button")
      ) {
        Icon(
          imageVector = Icons.Default.WorkspacePremium,
          contentDescription = null,
          tint = EmeraldNeon,
          modifier = Modifier.size(16.dp)
        )
        Text(
          text = stringResource(R.string.brand_banner_title),
          style = MaterialTheme.typography.titleSmall.copy(
            fontSize = 12.5.sp,
            shadow = TableTextShadow
          ),
          color = EmeraldNeon,
          fontWeight = FontWeight.ExtraBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0x99121212),
        border = BorderStroke(1.dp, BorderEmerald),
        onClick = onRefresh,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("top_refresh_button")
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
          if (uiState.isRefreshing) {
            CircularProgressIndicator(color = EmeraldNeon, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
          } else {
            Icon(
              Icons.Default.Refresh,
              contentDescription = stringResource(R.string.cd_refresh_tips),
              tint = EmeraldNeon,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0x99121212),
        border = BorderStroke(1.dp, if (uiState.notificationsEnabled) BorderEmerald else BorderSubtle),
        onClick = onOpenSettings,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("top_settings_button")
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
          Icon(
            Icons.Default.Settings,
            contentDescription = stringResource(R.string.cd_open_settings),
            tint = if (uiState.notificationsEnabled) EmeraldNeon else TextSecondary,
            modifier = Modifier.size(16.dp)
          )
        }
      }

      if (uiState.currentUserEmail != null) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0x99121212),
          border = BorderStroke(1.dp, BorderEmerald),
          onClick = onSuggest,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("top_suggest_button")
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
            Icon(
              Icons.Default.Lightbulb,
              contentDescription = "Suggest Match",
              tint = EmeraldNeon,
              modifier = Modifier.size(16.dp)
            )
          }
        }

        if (uiState.isAdmin) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = BochaGreen,
            border = BorderStroke(1.dp, BorderEmerald),
            onClick = onAdmin,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("top_admin_button")
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
              Icon(
                Icons.Default.AdminPanelSettings,
                contentDescription = "Admin Console",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
              )
              Text("Admin", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0x99121212),
          border = BorderStroke(1.dp, BorderSubtle),
          onClick = onSignOut,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("top_sign_out_button")
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
            Icon(
              Icons.AutoMirrored.Filled.ExitToApp,
              contentDescription = "Sign Out",
              tint = LostRedSoft,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = BochaGreen,
          border = BorderStroke(1.dp, BorderEmerald),
          onClick = onAuth,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("top_sign_in_button")
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
          ) {
            Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
            Text("Sign In", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
          }
        }
      }
    }
  }
}

@Composable
private fun SectionTabsRow(
  activeTab: TipTabId,
  onSelect: (TipTabId) -> Unit,
  modifier: Modifier = Modifier
) {
  LazyRow(
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
    modifier = modifier
  ) {
    items(TipTabId.entries) { tab ->
      val selected = tab == activeTab
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) BochaGreen else Color.Black.copy(alpha = 0.40f),
        border = BorderStroke(1.dp, if (selected) EmeraldNeon else BorderSubtle),
        onClick = { onSelect(tab) },
        modifier = Modifier
          .height(32.dp)
          .testTag("tab_chip_${tab.id}")
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
          Text(
            text = tab.label,
            style = MaterialTheme.typography.labelMedium.copy(shadow = TableTextShadow),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedContentBody(
  uiState: BochaUiState,
  onCopyCode: (String) -> Unit,
  onShareCode: (String, String?) -> Unit,
  onOpenLink: (String) -> Unit,
  onRetry: () -> Unit,
  onOpenSuggest: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    verticalArrangement = Arrangement.spacedBy(6.dp),
    modifier = modifier
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 8.dp, vertical = 4.dp)
  ) {
    if (uiState.globalConfigs.bannerConfig.enabled && isSafeHttpUrl(uiState.globalConfigs.bannerConfig.imgUrl)) {
      SponsoredBannerCard(
        banner = uiState.globalConfigs.bannerConfig,
        onClick = { onOpenLink(uiState.globalConfigs.bannerConfig.targetUrl) }
      )
    }

    val successState = uiState.tabLoadState as? TabLoadState.Success
    val meta = successState?.metadata
    val cardTitle = (meta?.displayTitle?.takeIf { it.isNotBlank() } ?: uiState.activeTab.label).uppercase()
    val dateBadge = meta?.currentDateBadge?.takeIf { it.isNotBlank() } ?: "TODAY"
    val totalOdds = meta?.totalOdds?.takeIf { it.isNotBlank() }

    Surface(
      shape = RoundedCornerShape(12.dp),
      color = Color.Black.copy(alpha = 0.26f),
      border = BorderStroke(1.dp, BorderSubtle),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("main_odds_card")
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
      ) {
        Text(
          text = cardTitle,
          style = MaterialTheme.typography.titleMedium.copy(
            fontSize = 17.sp,
            shadow = TableTextShadow
          ),
          color = EmeraldNeon,
          fontWeight = FontWeight.ExtraBold,
          textAlign = TextAlign.Center
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Surface(shape = RoundedCornerShape(20.dp), color = BochaGreen) {
            Text(
              text = dateBadge,
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
          }
          if (totalOdds != null) {
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = BochaGreen.copy(alpha = 0.88f),
              border = BorderStroke(1.dp, BorderEmerald)
            ) {
              Text(
                text = "Today's Total Odds: $totalOdds",
                style = MonoTabularStyle.copy(fontSize = 11.sp),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
              )
            }
          }
        }

        val allSureStr = successState?.sureCodes
          ?.filter { !it.bookingCode.isNullOrBlank() }
          ?.joinToString(" | ") { "${it.bookmakerName.orEmpty()}: ${it.bookingCode.orEmpty()}" }
          .orEmpty()

        if ((uiState.activeTab == TipTabId.SURE_CODES && allSureStr.isNotBlank()) || uiState.currentUserEmail != null) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            if (uiState.activeTab == TipTabId.SURE_CODES && allSureStr.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = BochaGreenBright,
                onClick = { onCopyCode(allSureStr) },
                modifier = Modifier.testTag("copy_all_sure_codes_button")
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                  Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(5.dp))
                  Text("Copy All Sure Codes", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                }
              }
            }

            if (uiState.currentUserEmail != null) {
              Surface(
                shape = RoundedCornerShape(18.dp),
                color = BochaGreen,
                onClick = onOpenSuggest,
                modifier = Modifier.testTag("bulk_suggest_match_button")
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                  Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                  Spacer(modifier = Modifier.width(5.dp))
                  Text("Suggest Match", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                }
              }
            }
          }
        }

        when (val state = uiState.tabLoadState) {
          TabLoadState.Loading -> {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(vertical = 24.dp)
            ) {
              CircularProgressIndicator(color = EmeraldNeon)
              Text(
                text = stringResource(R.string.loading_odds),
                style = MaterialTheme.typography.bodySmall.copy(shadow = TableTextShadow),
                color = TextSecondary
              )
            }
          }

          is TabLoadState.Error -> {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(vertical = 20.dp)
            ) {
              Text(
                text = state.message,
                color = LostRedSoft,
                style = MaterialTheme.typography.bodySmall.copy(shadow = TableTextShadow),
                textAlign = TextAlign.Center
              )
              Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
                modifier = Modifier.testTag("retry_load_button")
              ) {
                Text("Retry", fontWeight = FontWeight.Bold)
              }
            }
          }

          is TabLoadState.Success -> {
            if (uiState.activeTab == TipTabId.SURE_CODES) {
              if (state.sureCodes.isEmpty()) {
                EmptyTipsPlaceholder(stringResource(R.string.empty_sure_codes))
              } else {
                SureCodesCompactTable(
                  sureCodes = state.sureCodes,
                  resolveBookmaker = uiState::resolveBookmaker,
                  onCopy = onCopyCode,
                  onShare = onShareCode,
                  onOpenLink = onOpenLink
                )
              }
            } else {
              if (state.tips.isEmpty()) {
                EmptyTipsPlaceholder(stringResource(R.string.empty_tips))
              } else {
                TipsCompactTable(
                  tips = state.tips,
                  showInFeedPromo = uiState.activeTab == TipTabId.FIVE_ODDS,
                  onClaimPromoClick = { onOpenLink(uiState.globalConfigs.shareLinks.register1) }
                )
              }

              val multiCodes = remember(state.tips) {
                state.tips.flatMap { it.bookingCodes.orEmpty() }
                  .filter { !it.company.isNullOrBlank() && !it.code.isNullOrBlank() }
              }

              BookingCodesBox(
                mainCode = state.metadata?.bookingCode,
                primaryBookmaker = uiState.primaryBookmaker(),
                multiCodes = multiCodes,
                resolveBookmaker = uiState::resolveBookmaker,
                onCopy = onCopyCode,
                onShare = onShareCode,
                onOpenLink = onOpenLink
              )
            }
          }
        }

        Text(
          text = if (uiState.activeTab == TipTabId.SURE_CODES) {
            stringResource(R.string.footer_sure_codes)
          } else {
            stringResource(R.string.footer_good_luck)
          },
          style = MaterialTheme.typography.bodySmall.copy(
            fontSize = 10.5.sp,
            shadow = TableTextShadow
          ),
          color = Color.White,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}

@Composable
private fun EmptyTipsPlaceholder(message: String) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 22.dp)
  ) {
    Icon(
      imageVector = Icons.Default.SportsSoccer,
      contentDescription = null,
      tint = EmeraldNeon.copy(alpha = 0.8f),
      modifier = Modifier.size(30.dp)
    )
    Text(
      text = message,
      style = MaterialTheme.typography.bodySmall.copy(shadow = TableTextShadow),
      color = TextSecondary,
      textAlign = TextAlign.Center
    )
  }
}
