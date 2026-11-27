package com.example.ui.screens

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BookingCodeEntry
import com.example.data.model.TipTabId
import com.example.data.model.UserSuggestion
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.LostRed
import com.example.ui.theme.LostRedSoft
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminUiState
import com.example.ui.viewmodel.BochaViewModel
import com.example.ui.viewmodel.SlipAiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAddPane(
  adminState: AdminUiState,
  suggestions: List<UserSuggestion>,
  viewModel: BochaViewModel
) {
  var targetExpanded by remember { mutableStateOf(false) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    viewModel.onSlipImageSelected(uri)
  }

  val fallbackPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri ->
    viewModel.onSlipImageSelected(uri)
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    AdminSectionCard {
      ExposedDropdownMenuBox(
        expanded = targetExpanded,
        onExpandedChange = { targetExpanded = !targetExpanded }
      ) {
        OutlinedTextField(
          value = "${adminState.targetAddSection.label} (${adminState.targetAddSection.id})",
          onValueChange = {},
          readOnly = true,
          label = { Text("Target Section") },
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
          TipTabId.editableSections.forEach { tab ->
            DropdownMenuItem(
              text = { Text("${tab.label} (${tab.id})") },
              onClick = {
                viewModel.setTargetAddSection(tab)
                targetExpanded = false
              }
            )
          }
        }
      }
    }

    // AI Betting Slip Photo Analyzer (Firebase AI Logic)
    AdminSectionCard {
      Text(
        text = "AI Betting Slip Photo Analyzer",
        style = MaterialTheme.typography.titleSmall,
        color = EmeraldNeon
      )
      Text(
        text = "Pick a betting slip screenshot and Gemini Vision extracts all matches, odds, and booking code.",
        style = MaterialTheme.typography.bodySmall,
        color = TextMuted
      )

      OutlinedButton(
        onClick = {
          try {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          } catch (_: ActivityNotFoundException) {
            try {
              fallbackPickerLauncher.launch("image/*")
            } catch (_: ActivityNotFoundException) {
              viewModel.showToast("No photo picker app found on this device.", isError = true)
            }
          }
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.5.dp, BorderEmerald),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("admin_pick_slip_photo_button")
      ) {
        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = EmeraldNeon)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (adminState.selectedSlipUri == null) "Select Slip Photo" else "Change Slip Photo",
          color = Color.White,
          fontWeight = FontWeight.Bold
        )
      }

      if (adminState.selectedSlipUri != null) {
        AsyncImage(
          model = adminState.selectedSlipUri,
          contentDescription = stringResource(R.string.cd_slip_preview),
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(10.dp))
        )
      }

      Button(
        onClick = { viewModel.analyzeSlipWithGemini() },
        enabled = adminState.selectedSlipUri != null && adminState.slipAiState !is SlipAiState.Analyzing,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("admin_analyze_slip_button")
      ) {
        if (adminState.slipAiState is SlipAiState.Analyzing) {
          CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Analyzing with Gemini AI…", fontWeight = FontWeight.Bold)
        } else {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Analyze Photo & Extract Matches", fontWeight = FontWeight.ExtraBold)
        }
      }

      when (val ai = adminState.slipAiState) {
        is SlipAiState.Ready -> Text(ai.statusMessage, color = EmeraldNeon, fontSize = 12.sp)
        is SlipAiState.Error -> Surface(
          shape = RoundedCornerShape(8.dp),
          color = LostRed.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, LostRed.copy(alpha = 0.55f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Text(
            text = ai.message,
            color = LostRedSoft,
            fontSize = 12.sp,
            modifier = Modifier.padding(10.dp)
          )
        }
        else -> Unit
      }

      if (adminState.extractedDrafts.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = adminState.detectedTotalOdds,
            onValueChange = viewModel::setDetectedTotalOdds,
            label = { Text("Total Odds") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier.weight(1f)
          )
          OutlinedTextField(
            value = adminState.detectedBookingCode,
            onValueChange = viewModel::setDetectedBookingCode,
            label = { Text("Booking Code") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier.weight(1f)
          )
        }

        adminState.extractedDrafts.forEach { draft ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.padding(10.dp)
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                OutlinedTextField(
                  value = draft.leagueTag,
                  onValueChange = { v -> viewModel.updateDraft(draft.id) { it.copy(leagueTag = v) } },
                  label = { Text("League") },
                  singleLine = true,
                  colors = bochaFieldColors(),
                  modifier = Modifier.weight(1f)
                )
                IconButton(
                  onClick = { viewModel.removeDraft(draft.id) },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(Icons.Default.Delete, contentDescription = "Remove match row", tint = LostRedSoft)
                }
              }
              OutlinedTextField(
                value = draft.matchTeams,
                onValueChange = { v -> viewModel.updateDraft(draft.id) { it.copy(matchTeams = v) } },
                label = { Text("Home vs Away") },
                singleLine = true,
                colors = bochaFieldColors(),
                modifier = Modifier.fillMaxWidth()
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = draft.pick,
                  onValueChange = { v -> viewModel.updateDraft(draft.id) { it.copy(pick = v) } },
                  label = { Text("Pick") },
                  singleLine = true,
                  colors = bochaFieldColors(),
                  modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                  value = draft.odds,
                  onValueChange = { v -> viewModel.updateDraft(draft.id) { it.copy(odds = v) } },
                  label = { Text("Odds") },
                  singleLine = true,
                  colors = bochaFieldColors(),
                  modifier = Modifier.weight(0.7f)
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
              checked = adminState.replaceExistingOnSave,
              onCheckedChange = viewModel::setReplaceExistingOnSave,
              colors = CheckboxDefaults.colors(checkedColor = BochaGreen)
            )
            Text("Replace existing", color = TextSecondary, fontSize = 12.sp)
          }
          OutlinedButton(onClick = viewModel::addEmptyDraftRow) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Row", fontSize = 12.sp)
          }
        }

        Button(
          onClick = viewModel::saveExtractedDrafts,
          enabled = !adminState.isBusy,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("admin_save_extracted_button")
        ) {
          Text("Save Extracted Matches", fontWeight = FontWeight.ExtraBold)
        }
      }
    }

    // Manual Match / Divider Add
    ManualMatchFormCard(adminState.isBusy, viewModel)

    // Member Suggestions Queue
    AdminSectionCard {
      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
      ) {
        Text("Member Suggestions Queue", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
        Text("${suggestions.size} pending", color = TextMuted, fontSize = 11.sp)
      }
      if (suggestions.isEmpty()) {
        Text("No pending member suggestions.", color = TextMuted, fontSize = 12.sp)
      } else {
        suggestions.forEach { sug ->
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = ObsidianElevated,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(
              verticalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.padding(10.dp)
            ) {
              Text("${sug.matchTeams} (${sug.targetTab})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
              Text(
                "${sug.leagueTag} · ${sug.pick} @ ${sug.odds} · by ${sug.submittedBy}",
                color = TextMuted,
                fontSize = 11.sp
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { viewModel.approveSuggestion(sug) },
                  colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Text("Approve", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                  onClick = { viewModel.dismissSuggestion(sug.id) },
                  border = BorderStroke(1.dp, LostRed.copy(alpha = 0.5f)),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Text("Dismiss", color = LostRedSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualMatchFormCard(isBusy: Boolean, viewModel: BochaViewModel) {
  var isDivider by remember { mutableStateOf(false) }
  var dividerText by remember { mutableStateOf("") }
  var league by remember { mutableStateOf("") }
  var matchTeams by remember { mutableStateOf("") }
  var pick by remember { mutableStateOf("") }
  var odds by remember { mutableStateOf("") }
  var status by remember { mutableStateOf("pending") }
  var statusExpanded by remember { mutableStateOf(false) }
  val multiCodes = remember { mutableStateListOf<Pair<String, String>>() }

  AdminSectionCard {
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth()
    ) {
      Text("Add Match Manually", style = MaterialTheme.typography.titleSmall, color = EmeraldNeon)
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Divider Row", color = TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Switch(
          checked = isDivider,
          onCheckedChange = { isDivider = it },
          colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = BochaGreen)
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
        modifier = Modifier.fillMaxWidth()
      )
    } else {
      OutlinedTextField(
        value = league,
        onValueChange = { league = it },
        label = { Text("League") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      OutlinedTextField(
        value = matchTeams,
        onValueChange = { matchTeams = it },
        label = { Text("Match Teams") },
        singleLine = true,
        colors = bochaFieldColors(),
        modifier = Modifier.fillMaxWidth()
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = pick,
          onValueChange = { pick = it },
          label = { Text("Pick") },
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
          modifier = Modifier.weight(0.7f)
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
        OutlinedButton(onClick = { multiCodes.add("" to "") }) {
          Text("+ Add Code", fontSize = 11.sp)
        }
      }

      multiCodes.forEachIndexed { idx, pair ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
        }
      }
    }

    Button(
      onClick = {
        val entries = multiCodes.map { BookingCodeEntry(company = it.first.trim(), code = it.second.trim()) }
        viewModel.addManualTip(
          isDivider = isDivider,
          dividerText = dividerText,
          league = league,
          matchTeams = matchTeams,
          pick = pick,
          odds = odds,
          status = status,
          multiCodes = entries
        ) {
          dividerText = ""
          league = ""
          matchTeams = ""
          pick = ""
          odds = ""
          status = "pending"
          multiCodes.clear()
        }
      },
      enabled = !isBusy,
      shape = RoundedCornerShape(10.dp),
      colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("admin_manual_add_button")
    ) {
      Text("Add to Selected Section", fontWeight = FontWeight.ExtraBold)
    }
  }
}
