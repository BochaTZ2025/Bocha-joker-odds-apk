package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CommunityConfig
import com.example.data.model.TipTabId
import com.example.data.model.isSafeHttpUrl
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BochaGreenDeep
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.GoldAmber
import com.example.ui.theme.LostRed
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhatsAppGreen

@Composable
fun BochaDrawerSheet(
  activeTab: TipTabId,
  community: CommunityConfig,
  currentUserEmail: String?,
  isAdmin: Boolean,
  onSelectTab: (TipTabId) -> Unit,
  onOpenLink: (String) -> Unit,
  onOpenAuth: () -> Unit,
  onOpenSuggest: () -> Unit,
  onOpenAdmin: () -> Unit,
  onOpenSettings: () -> Unit,
  onSignOut: () -> Unit,
  onClose: () -> Unit
) {
  ModalDrawerSheet(
    drawerContainerColor = ObsidianBg,
    drawerContentColor = Color.White,
    modifier = Modifier.width(300.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxHeight()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF121619), Color(0xFF080A0B))
          )
        )
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
          .fillMaxWidth()
          .background(Color.Black.copy(alpha = 0.45f))
          .padding(horizontal = 16.dp, vertical = 14.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            imageVector = Icons.Default.WorkspacePremium,
            contentDescription = null,
            tint = EmeraldNeon
          )
          Text(
            text = community.brand.ifBlank { stringResource(R.string.community_brand_default) },
            style = MaterialTheme.typography.titleSmall,
            color = EmeraldNeon,
            fontWeight = FontWeight.ExtraBold
          )
        }
        IconButton(onClick = onClose, modifier = Modifier.minimumInteractiveComponentSize()) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.cd_close_dialog),
            tint = TextSecondary
          )
        }
      }

      HorizontalDivider(color = BorderSubtle)

      Column(
        modifier = Modifier
          .weight(1f)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        DrawerSectionLabel("VIP Ticket Menu")
        TipTabId.entries.forEach { tab ->
          val selected = tab == activeTab
          NavigationDrawerItem(
            selected = selected,
            onClick = {
              onSelectTab(tab)
              onClose()
            },
            icon = {
              Icon(
                imageVector = Icons.Default.ConfirmationNumber,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
            },
            label = {
              Text(
                text = tab.label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
              )
            },
            colors = NavigationDrawerItemDefaults.colors(
              selectedContainerColor = BochaGreen,
              selectedIconColor = Color.White,
              selectedTextColor = Color.White,
              unselectedContainerColor = Color.Transparent,
              unselectedIconColor = TextSecondary,
              unselectedTextColor = TextSecondary
            ),
            modifier = Modifier
              .height(48.dp)
              .testTag("drawer_tab_${tab.id}")
          )
        }

        Spacer(modifier = Modifier.height(6.dp))
        DrawerSectionLabel("Community Links")
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color.White.copy(alpha = 0.03f),
          border = BorderStroke(1.dp, BorderEmerald.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(8.dp)
          ) {
            CommunityLinkButton(
              label = "WhatsApp Channel",
              icon = Icons.Default.Forum,
              accent = WhatsAppGreen,
              enabled = isSafeHttpUrl(community.waChannel),
              onClick = { onOpenLink(community.waChannel) }
            )
            CommunityLinkButton(
              label = "VIP Group 1",
              icon = Icons.Default.Groups,
              accent = EmeraldNeon,
              enabled = isSafeHttpUrl(community.waGroup1),
              onClick = { onOpenLink(community.waGroup1) }
            )
            CommunityLinkButton(
              label = "VIP Group 2",
              icon = Icons.Default.Groups,
              accent = EmeraldNeon,
              enabled = isSafeHttpUrl(community.waGroup2),
              onClick = { onOpenLink(community.waGroup2) }
            )
            CommunityLinkButton(
              label = "Telegram Channel",
              icon = Icons.Default.Send,
              accent = TelegramBlue,
              enabled = isSafeHttpUrl(community.telegram),
              onClick = { onOpenLink(community.telegram) }
            )
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        DrawerSectionLabel("Account & Actions")

        if (!currentUserEmail.isNullOrBlank()) {
          Text(
            text = "Signed in: $currentUserEmail",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
          )

          DrawerActionRow(
            label = "Suggest Match to Add",
            icon = Icons.Default.Lightbulb,
            tint = EmeraldNeon,
            testTag = "drawer_suggest_button",
            onClick = {
              onClose()
              onOpenSuggest()
            }
          )

          if (isAdmin) {
            DrawerActionRow(
              label = "Admin Panel",
              icon = Icons.Default.AdminPanelSettings,
              tint = GoldAmber,
              testTag = "drawer_admin_button",
              onClick = {
                onClose()
                onOpenAdmin()
              }
            )
          }

          DrawerActionRow(
            label = "Sign Out",
            icon = Icons.AutoMirrored.Filled.ExitToApp,
            tint = LostRed,
            testTag = "drawer_sign_out_button",
            onClick = {
              onClose()
              onSignOut()
            }
          )
        } else {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = BochaGreenDeep,
            border = BorderStroke(1.dp, BorderEmerald),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable {
                onClose()
                onOpenAuth()
              }
              .testTag("drawer_auth_button")
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
              Icon(Icons.Default.PersonAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              Text("Register / Sign In", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        DrawerActionRow(
          label = stringResource(R.string.settings_title),
          icon = Icons.Default.Settings,
          tint = EmeraldNeon,
          testTag = "drawer_settings_button",
          onClick = {
            onClose()
            onOpenSettings()
          }
        )
      }

      HorizontalDivider(color = BorderSubtle)
      Text(
        text = "© 2026 Big Bocha Joker Tips",
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted,
        modifier = Modifier
          .fillMaxWidth()
          .padding(12.dp)
      )
    }
  }
}

@Composable
private fun DrawerSectionLabel(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = TextMuted,
    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
  )
}

@Composable
private fun CommunityLinkButton(
  label: String,
  icon: ImageVector,
  accent: Color,
  enabled: Boolean,
  onClick: () -> Unit
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = accent.copy(alpha = if (enabled) 0.15f else 0.06f),
    border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.35f else 0.14f)),
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(8.dp))
      .clickable(enabled = enabled, onClick = onClick)
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
      Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
      Text(
        text = label,
        color = if (enabled) accent else TextMuted,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold
      )
    }
  }
}

@Composable
private fun DrawerActionRow(
  label: String,
  icon: ImageVector,
  tint: Color,
  testTag: String,
  onClick: () -> Unit
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(8.dp))
      .background(ObsidianSurface.copy(alpha = 0.6f))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 12.dp)
      .testTag(testTag)
  ) {
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
  }
}
