package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.firebase.configureAppCheck
import com.example.notifications.TipNotificationHelper
import com.example.ui.screens.MainFeedScreen
import com.example.ui.theme.BochaOddsTheme

class MainActivity : ComponentActivity() {
  private var targetTabExtra by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check with launch intent before UI or ViewModels
    configureAppCheck(this, intent)
    targetTabExtra = intent?.getStringExtra(TipNotificationHelper.EXTRA_TARGET_TAB)

    enableEdgeToEdge()
    setContent {
      BochaOddsTheme {
        MainFeedScreen(initialTabId = targetTabExtra)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    targetTabExtra = intent.getStringExtra(TipNotificationHelper.EXTRA_TARGET_TAB)
  }
}
