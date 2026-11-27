package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AdminNotificationConfig
import com.example.data.model.BookingCodeEntry
import com.example.data.model.TipDto
import com.example.data.model.TipTabId
import com.example.data.repository.GlobalConfigs
import com.example.notifications.TipNotificationHelper
import com.example.ui.components.BookmakerLogoBadge
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BochaGreenBright
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.LostRed
import com.example.ui.theme.LostRedSoft
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminUiState
import com.example.ui.viewmodel.BochaViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminManagePane(
  adminState: AdminUiState,
  editableSections: List<TipTabId> = TipTabId.editableSections,
  viewModel: BochaViewModel
) {
  var sectionExpanded by remember { mutableStateOf(false) }
  var showCreateSectionDialog by remember { mutableStateOf(false) }
  var sectionLabel by remember(adminState.manageSection) {
    mutableStateOf(adminState.manageSection.label)
  }
  var title by remember(adminState.manageMeta, adminState.manageSection) {
    mutableStateOf(adminState.manageMeta?.displayTitle.orEmpty())
  }
  var dateBadge by remember(adminState.manageMeta, adminState.manageSection) {
    mutableStateOf(adminState.manageMeta?.currentDateBadge.orEmpty())
  }
  var totalOdds by remember(adminState.manageMeta, adminState.manageSection) {
    mutableStateOf(adminState.manageMeta?.totalOdds.orEmpty())
  }
  var bookingCode by remember(adminState.manageMeta, adminState.manageSection) {
    mutableStateOf(adminState.manageMeta?.bookingCode.orEmpty())
  }
  var bgUrl by remember(adminState.manageMeta, adminState.manageSection) {
    mutableStateOf(adminState.manageMeta?.bgClass.orEmpty())
  }
  var editingTip by remember { mutableStateOf<TipDto?>(null) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    AdminSectionCard {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
      ) {
        ExposedDropdownMenuBox(
          expanded = sectionExpanded,
          onExpandedChange = { sectionExpanded = !sectionExpanded },
          modifier = Modifier.weight(1f)
        ) {
          OutlinedTextField(
            value = "${adminState.manageSection.label} (${adminState.manageSection.id})",
            onValueChange = {},
            readOnly = true,
            label = { Text("Select Section") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionExpanded) },
            colors = bochaFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .menuAnchor(MenuAnchorType.PrimaryNotEditable)
          )
          ExposedDropdownMenu(
            expanded = sectionExpanded,
            onDismissRequest = { sectionExpanded = false }
          ) {
            editableSections.forEach { tab ->
              DropdownMenuItem(
                text = { Text("${tab.label} (${tab.id})") },
                onClick = {
                  sectionExpanded = false
                  viewModel.selectManageSection(tab)
                }
              )
            }
          }
        }

        OutlinedButton(
          onClick = { showCreateSectionDialog = true },
          border = BorderStroke(1.dp, BorderEmerald),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("admin_new_section_button")
        ) {
          Icon(Icons.Default.Add, contentDescription = null, tint = EmeraldNeon, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("New", color = EmeraldNeon, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      }

      OutlinedTextField(
        value = sectionLabel,
        onValueChange = { sectionLabel = it },
        label = { Text("Section Tab Name (Menu & Tabs)") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_section_label_input")
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Display Title") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
          value = dateBadge,
          onValueChange = { dateBadge = it },
          label = { Text("Date Badge") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = totalOdds,
          onValueChange = { totalOdds = it },
          label = { Text("Total Odds") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
          value = bookingCode,
          onValueChange = { bookingCode = it },
          label = { Text("Booking Code") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
      }
      OutlinedTextField(
        value = bgUrl,
        onValueChange = { bgUrl = it },
        label = { Text("Background Image URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            viewModel.saveSectionMetadata(
              tabId = adminState.manageSection,
              sectionLabel = sectionLabel,
              title = title,
              dateBadge = dateBadge,
              totalOdds = totalOdds,
              bookingCode = bookingCode,
              bgUrl = bgUrl
            )
          },
          enabled = !adminState.isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
          modifier = Modifier
            .weight(1f)
            .testTag("admin_save_section_button")
        ) {
          Text("Save Section", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = { viewModel.clearSectionMatches(adminState.manageSection) },
          enabled = !adminState.isBusy,
          border = BorderStroke(1.dp, LostRed.copy(alpha = 0.5f))
        ) {
          Text("Clear Matches", color = LostRedSoft, fontWeight = FontWeight.Bold)
        }
      }

      if (!TipTabId.isBuiltIn(adminState.manageSection.id)) {
        OutlinedButton(
          onClick = { viewModel.deleteCustomSection(adminState.manageSection.id) },
          enabled = !adminState.isBusy,
          border = BorderStroke(1.dp, LostRed.copy(alpha = 0.65f)),
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("admin_delete_section_button")
        ) {
          Icon(Icons.Default.Delete, contentDescription = null, tint = LostRedSoft, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Delete Custom Section", color = LostRedSoft, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
      }
    }

    if (adminState.manageTips.isEmpty()) {
      Text("No tips in this section.", color = TextMuted, fontSize = 12.sp)
    } else {
      adminState.manageTips.forEach { tip ->
        AdminSectionCard {
          val label = if (tip.isDivider == true) {
            "[DIVIDER] ${tip.dividerText.orEmpty()}"
          } else {
            tip.matchTeams.orEmpty()
          }
          Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
          Text(
            "${tip.leagueTag.orEmpty()} · ${tip.pick.orEmpty()} · ${tip.odds.orEmpty()} (${tip.status.orEmpty()})",
            color = TextMuted,
            fontSize = 11.sp
          )
          val id = tip.id
          if (id != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Button(
                onClick = { viewModel.updateTipStatus(id, "won") },
                colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
              ) { Text("Won", fontSize = 11.sp) }
              OutlinedButton(
                onClick = { viewModel.updateTipStatus(id, "lost") },
                border = BorderStroke(1.dp, LostRed.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
              ) { Text("Lost", color = LostRedSoft, fontSize = 11.sp) }
              OutlinedButton(
                onClick = { viewModel.updateTipStatus(id, "pending") },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.minimumInteractiveComponentSize()
              ) { Text("Pending", color = TextSecondary, fontSize = 11.sp) }
              Spacer(modifier = Modifier.weight(1f))
              IconButton(
                onClick = { editingTip = tip },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("edit_tip_button_$id")
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit match", tint = EmeraldNeon)
              }
              IconButton(
                onClick = { viewModel.deleteTip(id) },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("delete_tip_button_$id")
              ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete tip", tint = LostRedSoft)
              }
            }
          }
        }
      }
    }
  }

  editingTip?.let { tipToEdit ->
    val tipId = tipToEdit.id
    if (tipId != null) {
      EditTipDialog(
        tip = tipToEdit,
        isBusy = adminState.isBusy,
        onDismiss = { if (!adminState.isBusy) editingTip = null },
        onSave = { isDivider, dividerText, league, matchTeams, pick, odds, status, multiCodes ->
          viewModel.updateTip(
            tipId = tipId,
            isDivider = isDivider,
            dividerText = dividerText,
            league = league,
            matchTeams = matchTeams,
            pick = pick,
            odds = odds,
            status = status,
            multiCodes = multiCodes,
            onSuccess = { editingTip = null }
          )
        }
      )
    }
  }

  if (showCreateSectionDialog) {
    CreateSectionDialog(
      isBusy = adminState.isBusy,
      onDismiss = { if (!adminState.isBusy) showCreateSectionDialog = false },
      onCreate = { label, dTitle, dBadge, tOdds, bCode, bUrl ->
        viewModel.createSection(
          label = label,
          displayTitle = dTitle,
          dateBadge = dBadge,
          totalOdds = tOdds,
          bookingCode = bCode,
          bgUrl = bUrl,
          onSuccess = { showCreateSectionDialog = false }
        )
      }
    )
  }
}

@Composable
private fun CreateSectionDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onCreate: (
    label: String,
    displayTitle: String,
    dateBadge: String,
    totalOdds: String,
    bookingCode: String,
    bgUrl: String
  ) -> Unit
) {
  var label by remember { mutableStateOf("") }
  var displayTitle by remember { mutableStateOf("") }
  var dateBadge by remember { mutableStateOf("") }
  var totalOdds by remember { mutableStateOf("") }
  var bookingCode by remember { mutableStateOf("") }
  var bgUrl by remember { mutableStateOf("") }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = ObsidianSurface,
      border = BorderStroke(2.dp, BochaGreenBright),
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .widthIn(max = 540.dp)
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Text(
          text = "Create New Section",
          style = MaterialTheme.typography.titleMedium,
          color = EmeraldNeon,
          fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Section Name (e.g. Weekend VIP)") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("create_section_label_input")
        )
        OutlinedTextField(
          value = displayTitle,
          onValueChange = { displayTitle = it },
          label = { Text("Card Display Title (Optional)") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = dateBadge,
            onValueChange = { dateBadge = it },
            label = { Text("Date Badge (Optional)") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = totalOdds,
            onValueChange = { totalOdds = it },
            label = { Text("Total Odds (Optional)") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier.weight(1f)
          )
        }
        OutlinedTextField(
          value = bookingCode,
          onValueChange = { bookingCode = it },
          label = { Text("Booking Code (Optional)") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = bgUrl,
          onValueChange = { bgUrl = it },
          label = { Text("Background Image URL (Optional)") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        Row(
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          TextButton(
            onClick = onDismiss,
            enabled = !isBusy,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Text("Cancel", color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = { onCreate(label, displayTitle, dateBadge, totalOdds, bookingCode, bgUrl) },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("create_section_confirm_button")
          ) {
            Text(if (isBusy) "Creating..." else "Create Section", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTipDialog(
  tip: TipDto,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    isDivider: Boolean,
    dividerText: String,
    league: String,
    matchTeams: String,
    pick: String,
    odds: String,
    status: String,
    multiCodes: List<BookingCodeEntry>
  ) -> Unit
) {
  var isDivider by remember(tip.id) { mutableStateOf(tip.isDivider == true) }
  var dividerText by remember(tip.id) { mutableStateOf(tip.dividerText.orEmpty()) }
  var league by remember(tip.id) { mutableStateOf(tip.leagueTag.orEmpty()) }
  var matchTeams by remember(tip.id) { mutableStateOf(tip.matchTeams.orEmpty()) }
  var pick by remember(tip.id) { mutableStateOf(tip.pick.orEmpty()) }
  var odds by remember(tip.id) { mutableStateOf(tip.odds.orEmpty()) }
  var status by remember(tip.id) {
    mutableStateOf(
      tip.status?.lowercase()?.takeIf { it in listOf("pending", "won", "lost") } ?: "pending"
    )
  }
  var statusExpanded by remember { mutableStateOf(false) }
  val multiCodes = remember(tip.id) {
    mutableStateListOf<Pair<String, String>>().apply {
      tip.bookingCodes.orEmpty().forEach { entry ->
        add(entry.company.orEmpty() to entry.code.orEmpty())
      }
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = ObsidianSurface,
      border = BorderStroke(2.dp, BochaGreenBright),
      modifier = Modifier
        .fillMaxWidth(0.92f)
        .widthIn(max = 560.dp)
    ) {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .padding(16.dp)
          .verticalScroll(rememberScrollState())
      ) {
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = if (isDivider) "Edit Divider" else "Edit Match",
            style = MaterialTheme.typography.titleMedium,
            color = EmeraldNeon,
            fontWeight = FontWeight.Bold
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Divider Row", color = TextSecondary, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Switch(
              checked = isDivider,
              onCheckedChange = { isDivider = it },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BochaGreen),
              modifier = Modifier.testTag("edit_tip_divider_switch")
            )
          }
        }

        if (isDivider) {
          OutlinedTextField(
            value = dividerText,
            onValueChange = { dividerText = it },
            label = { Text("Divider Label (e.g. TICKET 2)") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_tip_divider_input")
          )
        } else {
          OutlinedTextField(
            value = league,
            onValueChange = { league = it },
            label = { Text("League") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_tip_league_input")
          )
          OutlinedTextField(
            value = matchTeams,
            onValueChange = { matchTeams = it },
            label = { Text("Match Teams") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("edit_tip_teams_input")
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = pick,
              onValueChange = { pick = it },
              label = { Text("Pick") },
              singleLine = true,
              colors = bochaFieldColors(),
              modifier = Modifier
                .weight(1f)
                .testTag("edit_tip_pick_input")
            )
            OutlinedTextField(
              value = odds,
              onValueChange = { odds = it },
              label = { Text("Odds") },
              singleLine = true,
              colors = bochaFieldColors(),
              modifier = Modifier
                .weight(0.7f)
                .testTag("edit_tip_odds_input")
            )
          }
          ExposedDropdownMenuBox(
            expanded = statusExpanded,
            onExpandedChange = { statusExpanded = !statusExpanded }
          ) {
            OutlinedTextField(
              value = status.replaceFirstChar { it.uppercase() },
              onValueChange = {},
              readOnly = true,
              label = { Text("Status") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
              colors = bochaFieldColors(),
              modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag("edit_tip_status_input")
            )
            ExposedDropdownMenu(
              expanded = statusExpanded,
              onDismissRequest = { statusExpanded = false }
            ) {
              listOf("pending", "won", "lost").forEach { opt ->
                DropdownMenuItem(
                  text = { Text(opt.replaceFirstChar { it.uppercase() }) },
                  onClick = {
                    status = opt
                    statusExpanded = false
                  }
                )
              }
            }
          }

          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Multi-Company Booking Codes", color = TextSecondary, fontSize = 11.sp)
            OutlinedButton(
              onClick = { multiCodes.add("" to "") },
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("edit_tip_add_code_button")
            ) {
              Text("+ Add Code", fontSize = 11.sp)
            }
          }

          multiCodes.forEachIndexed { idx, pair ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              OutlinedTextField(
                value = pair.first,
                onValueChange = { multiCodes[idx] = it to pair.second },
                label = { Text("Bookmaker") },
                singleLine = true,
                colors = bochaFieldColors(),
                modifier = Modifier.weight(1f)
              )
              OutlinedTextField(
                value = pair.second,
                onValueChange = { multiCodes[idx] = pair.first to it },
                label = { Text("Code") },
                singleLine = true,
                colors = bochaFieldColors(),
                modifier = Modifier.weight(1f)
              )
              IconButton(
                onClick = { multiCodes.removeAt(idx) },
                modifier = Modifier.minimumInteractiveComponentSize()
              ) {
                Icon(Icons.Default.Delete, contentDescription = "Remove booking code", tint = LostRedSoft)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          TextButton(
            onClick = onDismiss,
            enabled = !isBusy,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("edit_tip_cancel_button")
          ) {
            Text("Cancel", color = TextSecondary)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val entries = multiCodes.map {
                BookingCodeEntry(company = it.first.trim(), code = it.second.trim())
              }
              onSave(isDivider, dividerText, league, matchTeams, pick, odds, status, entries)
            },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("edit_tip_save_button")
          ) {
            Text(if (isBusy) "Saving..." else "Save Changes", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
fun AdminSureCodesPane(
  adminState: AdminUiState,
  configs: GlobalConfigs,
  viewModel: BochaViewModel
) {
  var scTitle by remember(adminState.sureCodesMeta) {
    mutableStateOf(adminState.sureCodesMeta?.displayTitle ?: "Best Sure Codes")
  }
  var scDate by remember(adminState.sureCodesMeta) {
    mutableStateOf(adminState.sureCodesMeta?.currentDateBadge.orEmpty())
  }
  var scBg by remember(adminState.sureCodesMeta) {
    mutableStateOf(adminState.sureCodesMeta?.bgClass.orEmpty())
  }

  var bookmaker by remember { mutableStateOf("") }
  var code by remember { mutableStateOf("") }
  var slipType by remember { mutableStateOf("") }
  var odds by remember { mutableStateOf("") }
  var logoUrl by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    AdminSectionCard {
      Text("Sure Codes Header", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      OutlinedTextField(
        value = scTitle,
        onValueChange = { scTitle = it },
        label = { Text("Title") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = scDate,
          onValueChange = { scDate = it },
          label = { Text("Date Badge") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
          value = scBg,
          onValueChange = { scBg = it },
          label = { Text("Background URL") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
      }
      Button(
        onClick = { viewModel.saveSureCodesHeader(scTitle, scDate, scBg) },
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
      ) { Text("Save Header", fontWeight = FontWeight.Bold) }
    }

    AdminSectionCard {
      Text("Add Sure Code", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = bookmaker,
          onValueChange = { bookmaker = it },
          label = { Text("Bookmaker") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("Booking Code") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = slipType,
          onValueChange = { slipType = it },
          label = { Text("Slip Type") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
          value = odds,
          onValueChange = { odds = it },
          label = { Text("Odds") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.weight(1f)
        )
      }
      OutlinedTextField(
        value = logoUrl,
        onValueChange = { logoUrl = it },
        label = { Text("Logo URL (Optional)") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      Button(
        onClick = {
          viewModel.addSureCode(bookmaker, code, slipType, odds, logoUrl) {
            bookmaker = ""
            code = ""
            slipType = ""
            odds = ""
            logoUrl = ""
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
      ) { Text("Add Sure Code", fontWeight = FontWeight.Bold) }
    }

    adminState.adminSureCodes.forEach { item ->
      val resolved = configs.bookmakerLogos.firstOrNull {
        it.name.equals(item.bookmakerName?.trim(), ignoreCase = true)
      }
      AdminSectionCard {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
          ) {
            BookmakerLogoBadge(item.bookmakerName, item.logoUrl, resolved, size = 26.dp)
            Column {
              Text("${item.bookmakerName.orEmpty()} · ${item.bookingCode.orEmpty()}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
              Text("${item.slipType.orEmpty()} · Odds: ${item.odds ?: "-"}", color = TextMuted, fontSize = 11.sp)
            }
          }
          item.id?.let { id ->
            IconButton(onClick = { viewModel.deleteSureCode(id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Delete sure code", tint = LostRedSoft)
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminBookmakerLogosPane(configs: GlobalConfigs, viewModel: BochaViewModel) {
  var name by remember { mutableStateOf("") }
  var logoUrl by remember { mutableStateOf("") }
  var linkUrl by remember { mutableStateOf("") }
  var isPrimary by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    AdminSectionCard {
      Text("Manage Bookmaker Logos", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Bookmaker Name") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = logoUrl,
        onValueChange = { logoUrl = it },
        label = { Text("Logo URL (https://...)") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = linkUrl,
        onValueChange = { linkUrl = it },
        label = { Text("Register / Open Link (Optional)") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
          checked = isPrimary,
          onCheckedChange = { isPrimary = it },
          colors = CheckboxDefaults.colors(checkedColor = BochaGreen)
        )
        Text("Set as Primary Booking Code Bookmaker", color = TextSecondary, fontSize = 12.sp)
      }
      Button(
        onClick = {
          viewModel.saveBookmakerLogo(name, logoUrl, linkUrl, isPrimary) {
            name = ""
            logoUrl = ""
            linkUrl = ""
            isPrimary = false
          }
        },
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
      ) { Text("Save Bookmaker Logo", fontWeight = FontWeight.Bold) }
    }

    if (configs.bookmakerLogos.isEmpty()) {
      Text("No custom bookmaker logos saved yet.", color = TextMuted, fontSize = 12.sp)
    } else {
      configs.bookmakerLogos.forEach { bm ->
        AdminSectionCard {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f)
            ) {
              BookmakerLogoBadge(bm.name, bm.logoUrl, bm, size = 28.dp)
              Column {
                Text(
                  text = if (bm.isPrimary) "${bm.name} (Primary)" else bm.name,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp
                )
                Text(
                  text = bm.logoUrl,
                  color = TextMuted,
                  fontSize = 11.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Row {
              OutlinedButton(
                onClick = { viewModel.setPrimaryBookmaker(bm.id) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
              ) { Text("Primary", fontSize = 10.sp) }
              IconButton(onClick = { viewModel.deleteBookmakerLogo(bm.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete logo", tint = LostRedSoft)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminBannersAndLinksPane(configs: GlobalConfigs, viewModel: BochaViewModel) {
  var bannerEnabled by remember(configs.bannerConfig) { mutableStateOf(configs.bannerConfig.enabled) }
  var bannerImg by remember(configs.bannerConfig) { mutableStateOf(configs.bannerConfig.imgUrl) }
  var bannerTarget by remember(configs.bannerConfig) { mutableStateOf(configs.bannerConfig.targetUrl) }

  var channelUrl by remember(configs.shareLinks) { mutableStateOf(configs.shareLinks.channel) }
  var reg1 by remember(configs.shareLinks) { mutableStateOf(configs.shareLinks.register1) }
  var reg2 by remember(configs.shareLinks) { mutableStateOf(configs.shareLinks.register2) }

  var commBrand by remember(configs.community) { mutableStateOf(configs.community.brand) }
  var waChannel by remember(configs.community) { mutableStateOf(configs.community.waChannel) }
  var waGroup1 by remember(configs.community) { mutableStateOf(configs.community.waGroup1) }
  var waGroup2 by remember(configs.community) { mutableStateOf(configs.community.waGroup2) }
  var telegram by remember(configs.community) { mutableStateOf(configs.community.telegram) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    AdminSectionCard {
      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text("Sponsored Banner", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
        Switch(
          checked = bannerEnabled,
          onCheckedChange = { bannerEnabled = it },
          colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BochaGreen)
        )
      }
      OutlinedTextField(
        value = bannerImg,
        onValueChange = { bannerImg = it },
        label = { Text("Banner Image URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = bannerTarget,
        onValueChange = { bannerTarget = it },
        label = { Text("Target URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      Button(
        onClick = { viewModel.saveBannerConfig(bannerEnabled, bannerImg, bannerTarget) },
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
      ) { Text("Save Banner", fontWeight = FontWeight.Bold) }
    }

    AdminSectionCard {
      Text("Share & Registration Links", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      OutlinedTextField(
        value = channelUrl,
        onValueChange = { channelUrl = it },
        label = { Text("Channel URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = reg1,
        onValueChange = { reg1 = it },
        label = { Text("Primary Register Link") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = reg2,
        onValueChange = { reg2 = it },
        label = { Text("Secondary Register Link") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      Button(
        onClick = { viewModel.saveShareLinksConfig(channelUrl, reg1, reg2) },
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
      ) { Text("Save Share Links", fontWeight = FontWeight.Bold) }
    }

    AdminSectionCard {
      Text("Community Links", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      OutlinedTextField(
        value = commBrand,
        onValueChange = { commBrand = it },
        label = { Text("Brand Title") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = waChannel,
        onValueChange = { waChannel = it },
        label = { Text("WhatsApp Channel URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = waGroup1,
        onValueChange = { waGroup1 = it },
        label = { Text("VIP Group 1 URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = waGroup2,
        onValueChange = { waGroup2 = it },
        label = { Text("VIP Group 2 URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = telegram,
        onValueChange = { telegram = it },
        label = { Text("Telegram URL") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      Button(
        onClick = { viewModel.saveCommunityConfig(commBrand, waChannel, waGroup1, waGroup2, telegram) },
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth()
      ) { Text("Save Community Links", fontWeight = FontWeight.Bold) }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminNotificationsPane(
  adminState: AdminUiState,
  lastNotification: AdminNotificationConfig?,
  allSections: List<TipTabId> = TipTabId.entries,
  viewModel: BochaViewModel
) {
  val context = LocalContext.current
  var hasPermission by remember {
    mutableStateOf(TipNotificationHelper.hasNotificationPermission(context))
  }
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    hasPermission = granted
  }

  var title by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  var targetSection by remember(allSections) {
    mutableStateOf(allSections.firstOrNull() ?: TipTabId.FIVE_ODDS)
  }
  var targetExpanded by remember { mutableStateOf(false) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    AdminSectionCard {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = EmeraldNeon)
        Text("Send Notification to Users", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      }
      Text(
        text = "Broadcast an alert to all users who have notifications enabled. Tapping the alert opens the selected section.",
        color = TextMuted,
        fontSize = 11.sp
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        listOf(
          "VIP 5 Odds Ready!" to "Today's 5 Odds ticket has just been posted. Check it now before kickoff!",
          "Sure Codes Updated" to "Fresh booking codes are live in Best Sure Codes. Copy yours now!",
          "Rollover Alert" to "Today's Rollover Tip is now live. Good luck!"
        ).forEach { (presetTitle, presetMsg) ->
          OutlinedButton(
            onClick = {
              title = presetTitle
              message = presetMsg
            },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            border = BorderStroke(1.dp, BorderEmerald),
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Text(presetTitle, fontSize = 11.sp, color = EmeraldNeon)
          }
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Notification Title") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_notify_title_input")
      )

      OutlinedTextField(
        value = message,
        onValueChange = { message = it },
        label = { Text("Notification Message") },
        minLines = 2,
        maxLines = 4,
        colors = bochaFieldColors(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("admin_notify_message_input")
      )

      ExposedDropdownMenuBox(
        expanded = targetExpanded,
        onExpandedChange = { targetExpanded = !targetExpanded }
      ) {
        OutlinedTextField(
          value = "${targetSection.label} (${targetSection.id})",
          onValueChange = {},
          readOnly = true,
          label = { Text("Open Section When Tapped") },
          trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetExpanded) },
          colors = bochaFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
          expanded = targetExpanded,
          onDismissRequest = { targetExpanded = false }
        ) {
          allSections.forEach { tab ->
            DropdownMenuItem(
              text = { Text("${tab.label} (${tab.id})") },
              onClick = {
                targetSection = tab
                targetExpanded = false
              }
            )
          }
        }
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
        OutlinedButton(
          onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
          border = BorderStroke(1.dp, BorderEmerald),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text("Allow Device Notification Preview", color = EmeraldNeon, fontSize = 12.sp)
        }
      }

      Button(
        onClick = {
          viewModel.sendAdminNotification(title, message, targetSection) {
            title = ""
            message = ""
          }
        },
        enabled = !adminState.isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("admin_send_notification_button")
      ) {
        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (adminState.isBusy) "Sending..." else "Send Notification",
          fontWeight = FontWeight.ExtraBold
        )
      }
    }

    AdminSectionCard {
      Text("Last Sent Broadcast", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      if (lastNotification == null) {
        Text("No admin broadcast sent yet.", color = TextMuted, fontSize = 12.sp)
      } else {
        Text(lastNotification.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(lastNotification.message, color = TextSecondary, fontSize = 12.sp)
        Text(
          text = "Target: ${lastNotification.targetTab} · Sent: ${lastNotification.sentAt}",
          color = TextMuted,
          fontSize = 11.sp
        )
      }
    }
  }
}

@Composable
fun AdminSectionCard(content: @Composable () -> Unit) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color.Black.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, BorderSubtle),
    modifier = Modifier.fillMaxWidth()
  ) {
    Column(
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.padding(12.dp)
    ) {
      content()
    }
  }
}
