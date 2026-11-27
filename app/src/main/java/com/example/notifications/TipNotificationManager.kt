package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.SessionStore
import com.example.data.model.AdminNotificationConfig
import com.example.data.model.TipTabId
import com.example.data.network.SupabaseApi
import com.example.data.repository.BochaRepository
import com.example.data.repository.NewTipsCheckResult
import java.util.concurrent.TimeUnit

private const val TAG = "TipNotificationManager"
private const val CHANNEL_ID = "bocha_new_tips_channel"
private const val UNIQUE_WORK_NAME = "bocha_new_tips_poll"
private const val NOTIFICATION_ID = 20261
private const val BROADCAST_NOTIFICATION_ID = 20262

object TipNotificationHelper {
  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          context.getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = context.getString(R.string.notification_channel_desc)
          enableVibration(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun showAdminBroadcastNotification(context: Context, broadcast: AdminNotificationConfig) {
    if (broadcast.title.isBlank()) return
    if (!hasNotificationPermission(context)) return

    ensureNotificationChannel(context)

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(EXTRA_TARGET_TAB, broadcast.targetTab.ifBlank { TipTabId.FIVE_ODDS.id })
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      1,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val bodyText = broadcast.message.ifBlank { "Tap to view today's latest VIP tips." }
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_tips)
      .setContentTitle(broadcast.title)
      .setContentText(bodyText)
      .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    try {
      NotificationManagerCompat.from(context).notify(BROADCAST_NOTIFICATION_ID, notification)
    } catch (se: SecurityException) {
      Log.w(TAG, "Missing notification permission when posting broadcast", se)
    }
  }

  fun showNewTipsNotification(context: Context, result: NewTipsCheckResult) {
    if (!result.hasNewContent) return
    if (!hasNotificationPermission(context)) return

    ensureNotificationChannel(context)

    result.adminBroadcast?.let { broadcast ->
      showAdminBroadcastNotification(context, broadcast)
    }

    val firstTip = result.newTips.firstOrNull()
    val firstCode = result.newSureCodes.firstOrNull()

    val title: String
    val body: String
    val targetTabId: String

    when {
      firstTip != null -> {
        val tabLabel = TipTabId.fromId(firstTip.tabId).label
        title = if (result.newTips.size == 1) {
          "New Tip in $tabLabel"
        } else {
          "${result.newTips.size} New Betting Tips Posted"
        }
        val match = firstTip.matchTeams.orEmpty().ifBlank { "New Match" }
        val pick = firstTip.pick.orEmpty()
        val odds = firstTip.odds.orEmpty()
        body = buildString {
          append(match)
          if (pick.isNotBlank()) append(" • $pick")
          if (odds.isNotBlank()) append(" ($odds)")
        }
        targetTabId = firstTip.tabId
      }
      firstCode != null -> {
        title = "New Sure Booking Code Posted"
        val bm = firstCode.bookmakerName.orEmpty().ifBlank { "Bookmaker" }
        val code = firstCode.bookingCode.orEmpty()
        body = "$bm code: $code"
        targetTabId = TipTabId.SURE_CODES.id
      }
      else -> return
    }

    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(EXTRA_TARGET_TAB, targetTabId)
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      0,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_tips)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    try {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    } catch (se: SecurityException) {
      Log.w(TAG, "Missing notification permission when posting alert", se)
    }
  }

  const val EXTRA_TARGET_TAB = "extra_target_tab"
}

object TipNotificationScheduler {
  fun schedule(context: Context) {
    TipNotificationHelper.ensureNotificationChannel(context)
    val constraints = Constraints.Builder()
      .setRequiredNetworkType(NetworkType.CONNECTED)
      .build()

    val request = PeriodicWorkRequestBuilder<NewTipsCheckWorker>(
      15,
      TimeUnit.MINUTES
    )
      .setConstraints(constraints)
      .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
      UNIQUE_WORK_NAME,
      ExistingPeriodicWorkPolicy.UPDATE,
      request
    )
  }

  fun cancel(context: Context) {
    WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
  }
}

class NewTipsCheckWorker(
  appContext: Context,
  workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val sessionStore = SessionStore(applicationContext)
    if (!sessionStore.isNotificationsEnabled()) {
      return Result.success()
    }
    if (!TipNotificationHelper.hasNotificationPermission(applicationContext)) {
      return Result.success()
    }

    return try {
      val repository = BochaRepository(
        api = SupabaseApi.create(),
        sessionStore = sessionStore
      )
      val result = repository.checkForNewAdminTips()
      if (result.hasNewContent) {
        TipNotificationHelper.showNewTipsNotification(applicationContext, result)
      }
      Result.success()
    } catch (e: Exception) {
      Log.w(TAG, "Background tip check failed", e)
      Result.retry()
    }
  }
}
