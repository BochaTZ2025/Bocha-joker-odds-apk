package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.network.SupabaseConfig
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BochaGreenBright
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminTab
import com.example.ui.viewmodel.BochaUiState
import com.example.ui.viewmodel.BochaViewModel

@Composable
fun AdminConsoleSheet(
  uiState: BochaUiState,
  viewModel: BochaViewModel
) {
  BackHandler(onBack = viewModel::closeAdminConsole)

  Dialog(
    onDismissRequest = viewModel::closeAdminConsole,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true
    )
  ) {
    Surface(
      color = ObsidianSurface,
      border = BorderStroke(2.dp, BochaGreenBright),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .systemBarsPadding()
        .padding(10.dp)
        .widthIn(max = 820.dp)
        .fillMaxSize()
        .testTag("admin_console_sheet")
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "BOCHA ADMIN CONSOLE",
              style = MaterialTheme.typography.titleMedium,
              color = EmeraldNeon,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = uiState.currentUserEmail ?: SupabaseConfig.ADMIN_EMAIL,
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
              onClick = viewModel::refreshAdminPanels,
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
              modifier = Modifier.minimumInteractiveComponentSize()
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null, tint = EmeraldNeon, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Sync", color = Color.White, fontSize = 12.sp)
            }
            IconButton(
              onClick = viewModel::closeAdminConsole,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("admin_close_button")
            ) {
              Icon(
                Icons.Default.Close,
                contentDescription = stringResource(R.string.cd_close_dialog),
                tint = TextSecondary
              )
            }
          }
        }

        HorizontalDivider(color = BorderSubtle)

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          items(AdminTab.entries) { tab ->
            val selected = tab == uiState.adminState.activeAdminTab
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (selected) BochaGreen else Color.White.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, if (selected) EmeraldNeon else BorderSubtle),
              onClick = { viewModel.selectAdminTab(tab) },
              modifier = Modifier
                .height(40.dp)
                .testTag("admin_tab_${tab.name.lowercase()}")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp)
              ) {
                Text(
                  text = tab.label,
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
          when (uiState.adminState.activeAdminTab) {
            AdminTab.ADD -> AdminAddPane(
              adminState = uiState.adminState,
              editableSections = uiState.editableSections,
              viewModel = viewModel
            )
            AdminTab.MANAGE -> AdminManagePane(
              adminState = uiState.adminState,
              editableSections = uiState.editableSections,
              viewModel = viewModel
            )
            AdminTab.CODES -> AdminSureCodesPane(
              adminState = uiState.adminState,
              configs = uiState.globalConfigs,
              viewModel = viewModel
            )
            AdminTab.LOGOS -> AdminBookmakerLogosPane(
              configs = uiState.globalConfigs,
              viewModel = viewModel
            )
            AdminTab.NOTIFY -> AdminNotificationsPane(
              adminState = uiState.adminState,
              lastNotification = uiState.globalConfigs.adminNotification,
              allSections = uiState.allSections,
              viewModel = viewModel
            )
            AdminTab.SETTINGS -> AdminBannersAndLinksPane(
              configs = uiState.globalConfigs,
              viewModel = viewModel
            )
          }
          Spacer(modifier = Modifier.height(18.dp))
        }
      }
    }
  }
}
