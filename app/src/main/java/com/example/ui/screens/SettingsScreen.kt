package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.notifications.TipNotificationHelper
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BochaGreenBright
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
  notificationsEnabled: Boolean,
  promoBarVisible: Boolean,
  onToggleNotifications: (Boolean) -> Unit,
  onTogglePromoBar: (Boolean) -> Unit,
  onPermissionDenied: () -> Unit,
  onClose: () -> Unit
) {
  BackHandler(onBack = onClose)

  val context = LocalContext.current
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      onToggleNotifications(true)
    } else {
      onToggleNotifications(false)
      onPermissionDenied()
    }
  }

  val handleNotificationToggle: (Boolean) -> Unit = { targetEnabled ->
    if (targetEnabled) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !TipNotificationHelper.hasNotificationPermission(context)
      ) {
        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      } else {
        onToggleNotifications(true)
      }
    } else {
      onToggleNotifications(false)
    }
  }

  Dialog(
    onDismissRequest = onClose,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      dismissOnBackPress = true
    )
  ) {
    Surface(
      color = ObsidianSurface,
      border = BorderStroke(1.5.dp, BochaGreenBright),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .systemBarsPadding()
        .padding(12.dp)
        .widthIn(max = 600.dp)
        .fillMaxSize()
        .testTag("settings_screen")
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
          IconButton(
            onClick = onClose,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("settings_back_button")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.cd_navigate_back),
              tint = EmeraldNeon
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_title),
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
              fontWeight = FontWeight.ExtraBold
            )
            Text(
              text = stringResource(R.string.settings_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted
            )
          }
        }

        HorizontalDivider(color = BorderSubtle)

        Column(
          verticalArrangement = Arrangement.spacedBy(16.dp),
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
        ) {
          Text(
            text = stringResource(R.string.settings_notifications_header),
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldNeon,
            fontWeight = FontWeight.Bold
          )

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianElevated,
            border = BorderStroke(
              width = 1.dp,
              color = if (notificationsEnabled) BorderEmerald else BorderSubtle
            ),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { handleNotificationToggle(!notificationsEnabled) }
                .padding(14.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      if (notificationsEnabled) BochaGreen.copy(alpha = 0.25f)
                      else Color.White.copy(alpha = 0.06f)
                    )
                ) {
                  Icon(
                    imageVector = if (notificationsEnabled) {
                      Icons.Default.NotificationsActive
                    } else {
                      Icons.Default.NotificationsOff
                    },
                    contentDescription = null,
                    tint = if (notificationsEnabled) EmeraldNeon else TextSecondary,
                    modifier = Modifier.size(22.dp)
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.settings_notifications_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(modifier = Modifier.height(2.dp))
                  Text(
                    text = stringResource(R.string.settings_notifications_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    lineHeight = 16.sp
                  )
                }

                Switch(
                  checked = notificationsEnabled,
                  onCheckedChange = handleNotificationToggle,
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = BochaGreen,
                    checkedBorderColor = EmeraldNeon,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = ObsidianSurface,
                    uncheckedBorderColor = BorderSubtle
                  ),
                  modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("notifications_toggle_switch")
                )
              }

              Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (notificationsEnabled) {
                  EmeraldNeon.copy(alpha = 0.12f)
                } else {
                  Color.White.copy(alpha = 0.04f)
                },
                modifier = Modifier.fillMaxWidth()
              ) {
                Text(
                  text = stringResource(
                    if (notificationsEnabled) {
                      R.string.settings_notifications_enabled_status
                    } else {
                      R.string.settings_notifications_disabled_status
                    }
                  ),
                  style = MaterialTheme.typography.labelSmall,
                  color = if (notificationsEnabled) EmeraldNeon else TextMuted,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
              }
            }
          }

          Text(
            text = stringResource(R.string.settings_display_header),
            style = MaterialTheme.typography.labelSmall,
            color = EmeraldNeon,
            fontWeight = FontWeight.Bold
          )

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onTogglePromoBar(!promoBarVisible) }
                .padding(14.dp)
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(40.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(Color.White.copy(alpha = 0.06f))
              ) {
                Icon(
                  imageVector = Icons.Default.CardGiftcard,
                  contentDescription = null,
                  tint = EmeraldNeon,
                  modifier = Modifier.size(22.dp)
                )
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.settings_promo_bar_title),
                  style = MaterialTheme.typography.titleSmall,
                  color = Color.White,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = stringResource(R.string.settings_promo_bar_desc),
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                  lineHeight = 16.sp
                )
              }

              Switch(
                checked = promoBarVisible,
                onCheckedChange = onTogglePromoBar,
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = BochaGreen,
                  checkedBorderColor = EmeraldNeon,
                  uncheckedThumbColor = TextSecondary,
                  uncheckedTrackColor = ObsidianSurface,
                  uncheckedBorderColor = BorderSubtle
                ),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("promo_bar_toggle_switch")
              )
            }
          }
        }

        HorizontalDivider(color = BorderSubtle)
        Text(
          text = "Bocha Odds • Daily Betting Tips",
          style = MaterialTheme.typography.bodySmall,
          color = TextMuted,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
      }
    }
  }
}
