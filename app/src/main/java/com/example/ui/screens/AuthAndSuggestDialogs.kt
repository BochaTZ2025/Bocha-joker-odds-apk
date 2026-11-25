package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.TipTabId
import com.example.ui.theme.BochaGreen
import com.example.ui.theme.BochaGreenBright
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.EmeraldNeon
import com.example.ui.theme.LostRed
import com.example.ui.theme.LostRedSoft
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AuthMode

@Composable
fun bochaFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedTextColor = Color.White,
  unfocusedTextColor = Color.White,
  focusedBorderColor = EmeraldNeon,
  unfocusedBorderColor = BorderSubtle,
  focusedContainerColor = Color.Black.copy(alpha = 0.5f),
  unfocusedContainerColor = Color.Black.copy(alpha = 0.5f),
  focusedLabelColor = EmeraldNeon,
  unfocusedLabelColor = TextMuted,
  cursorColor = EmeraldNeon
)

@Composable
fun AuthDialog(
  mode: AuthMode,
  isBusy: Boolean,
  errorMessage: String?,
  infoMessage: String?,
  onSwitchMode: (AuthMode) -> Unit,
  onSubmit: (fullName: String, email: String, password: String, confirm: String) -> Unit,
  onDismiss: () -> Unit
) {
  var fullName by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  val isReg = mode == AuthMode.REGISTER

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
        .padding(vertical = 16.dp)
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 36.dp)
          ) {
            Text(
              text = if (isReg) "User Registration" else "Member Sign In",
              style = MaterialTheme.typography.titleLarge,
              color = EmeraldNeon
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (isReg) {
                "Sign up with your email and password to create your member account."
              } else {
                "Sign in with your registered email and password."
              },
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted,
              textAlign = TextAlign.Center
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .minimumInteractiveComponentSize()
          ) {
            Icon(
              Icons.Default.Close,
              contentDescription = stringResource(R.string.cd_close_dialog),
              tint = TextSecondary
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(4.dp)
        ) {
          Button(
            onClick = { onSwitchMode(AuthMode.REGISTER) },
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isReg) BochaGreen else Color.Transparent,
              contentColor = if (isReg) Color.White else TextSecondary
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("auth_mode_register_button")
          ) {
            Text("Register", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
          Button(
            onClick = { onSwitchMode(AuthMode.LOGIN) },
            colors = ButtonDefaults.buttonColors(
              containerColor = if (!isReg) BochaGreen else Color.Transparent,
              contentColor = if (!isReg) Color.White else TextSecondary
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
              .weight(1f)
              .testTag("auth_mode_login_button")
          ) {
            Text("Sign In", fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }

        if (isReg) {
          OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name (Optional)") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auth_fullname_input")
          )
        }

        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email Address") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          colors = bochaFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_email_input")
        )

        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("Password (min 6 chars)") },
          singleLine = true,
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(
                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = stringResource(R.string.cd_toggle_password),
                tint = TextMuted
              )
            }
          },
          colors = bochaFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_password_input")
        )

        if (isReg) {
          OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            colors = bochaFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("auth_confirm_password_input")
          )
        }

        if (!errorMessage.isNullOrBlank()) {
          Surface(
            color = LostRed.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, LostRed.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = errorMessage,
              color = LostRedSoft,
              fontSize = 12.sp,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        if (!infoMessage.isNullOrBlank()) {
          Surface(
            color = EmeraldNeon.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, BorderEmerald),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = infoMessage,
              color = EmeraldNeon,
              fontSize = 12.sp,
              modifier = Modifier.padding(10.dp)
            )
          }
        }

        Button(
          onClick = { onSubmit(fullName, email, password, confirmPassword) },
          enabled = !isBusy,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("auth_submit_button")
        ) {
          if (isBusy) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
          } else {
            Text(
              text = if (isReg) "Create Account" else "Sign In",
              fontWeight = FontWeight.ExtraBold
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestMatchDialog(
  isBusy: Boolean,
  errorMessage: String?,
  successMessage: String?,
  onSubmit: (TipTabId, String, String, String, String, String) -> Unit,
  onDismiss: () -> Unit
) {
  var selectedSection by remember { mutableStateOf(TipTabId.FIVE_ODDS) }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var league by remember { mutableStateOf("") }
  var matchTeams by remember { mutableStateOf("") }
  var pick by remember { mutableStateOf("") }
  var odds by remember { mutableStateOf("") }
  var note by remember { mutableStateOf("") }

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
        .padding(vertical = 16.dp)
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 36.dp)
          ) {
            Text(
              text = "Suggest a Match to Add",
              style = MaterialTheme.typography.titleLarge,
              color = EmeraldNeon
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Send a match tip suggestion for the admin to review and publish.",
              style = MaterialTheme.typography.bodySmall,
              color = TextMuted,
              textAlign = TextAlign.Center
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .minimumInteractiveComponentSize()
          ) {
            Icon(
              Icons.Default.Close,
              contentDescription = stringResource(R.string.cd_close_dialog),
              tint = TextSecondary
            )
          }
        }

        ExposedDropdownMenuBox(
          expanded = dropdownExpanded,
          onExpandedChange = { dropdownExpanded = !dropdownExpanded }
        ) {
          OutlinedTextField(
            value = selectedSection.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Target Section") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
            colors = bochaFieldColors(),
            modifier = Modifier
              .fillMaxWidth()
              .menuAnchor(MenuAnchorType.PrimaryNotEditable)
          )
          ExposedDropdownMenu(
            expanded = dropdownExpanded,
            onDismissRequest = { dropdownExpanded = false }
          ) {
            TipTabId.editableSections.forEach { tab ->
              DropdownMenuItem(
                text = { Text(tab.label) },
                onClick = {
                  selectedSection = tab
                  dropdownExpanded = false
                }
              )
            }
          }
        }

        OutlinedTextField(
          value = league,
          onValueChange = { league = it },
          label = { Text("League (e.g. Premier League)") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = matchTeams,
          onValueChange = { matchTeams = it },
          label = { Text("Match Teams (e.g. Arsenal vs Chelsea)") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("suggest_match_input")
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = pick,
            onValueChange = { pick = it },
            label = { Text("Pick (e.g. Over 1.5)") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier
              .weight(1f)
              .testTag("suggest_pick_input")
          )
          OutlinedTextField(
            value = odds,
            onValueChange = { odds = it },
            label = { Text("Odds (e.g. 1.45)") },
            singleLine = true,
            colors = bochaFieldColors(),
            modifier = Modifier.weight(0.8f)
          )
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Reason / Note (Optional)") },
          singleLine = true,
          colors = bochaFieldColors(),
          modifier = Modifier.fillMaxWidth()
        )

        if (!errorMessage.isNullOrBlank()) {
          Text(errorMessage, color = LostRedSoft, fontSize = 12.sp)
        }
        if (!successMessage.isNullOrBlank()) {
          Text(successMessage, color = EmeraldNeon, fontSize = 12.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize()
          ) {
            Text("Close", color = TextSecondary)
          }
          Button(
            onClick = {
              onSubmit(selectedSection, league, matchTeams, pick, odds, note)
              if (matchTeams.isNotBlank() && pick.isNotBlank()) {
                league = ""
                matchTeams = ""
                pick = ""
                odds = ""
                note = ""
              }
            },
            enabled = !isBusy,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BochaGreen, contentColor = Color.White),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("suggest_submit_button")
          ) {
            if (isBusy) {
              CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            } else {
              Text("Submit Suggestion", fontWeight = FontWeight.ExtraBold)
            }
          }
        }
      }
    }
  }
}
