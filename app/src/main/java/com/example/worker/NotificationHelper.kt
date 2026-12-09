package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
  const val CHANNEL_CI = "ci_alerts"
  const val CHANNEL_REPO = "repo_updates"
  const val CHANNEL_SCHEDULER = "scheduler_reminders"
  const val CHANNEL_CONNECTION = "connection_alerts"

  const val EXTRA_HANDOFF_PROJECT_ID = "extra_handoff_project_id"
  const val EXTRA_HANDOFF_MESSAGE_ID = "extra_handoff_message_id"
  const val EXTRA_HANDOFF_SCHEDULE_ID = "extra_handoff_schedule_id"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val channels =
      listOf(
        NotificationChannel(
            CHANNEL_CI,
            context.getString(R.string.notif_channel_ci_name),
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply { description = context.getString(R.string.notif_channel_ci_desc) },
        NotificationChannel(
            CHANNEL_REPO,
            context.getString(R.string.notif_channel_repo_name),
            NotificationManager.IMPORTANCE_DEFAULT,
          )
          .apply { description = context.getString(R.string.notif_channel_repo_desc) },
        NotificationChannel(
            CHANNEL_SCHEDULER,
            context.getString(R.string.notif_channel_scheduler_name),
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply { description = context.getString(R.string.notif_channel_scheduler_desc) },
        NotificationChannel(
            CHANNEL_CONNECTION,
            context.getString(R.string.notif_channel_connection_name),
            NotificationManager.IMPORTANCE_DEFAULT,
          )
          .apply { description = context.getString(R.string.notif_channel_connection_desc) },
      )
    channels.forEach { manager.createNotificationChannel(it) }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showNotification(
    context: Context,
    channelId: String,
    notificationId: Int,
    title: String,
    body: String,
    projectId: Long? = null,
    messageId: Long? = null,
    scheduleId: Long? = null,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannels(context)

    val tapIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (projectId != null) putExtra(EXTRA_HANDOFF_PROJECT_ID, projectId)
        if (messageId != null) putExtra(EXTRA_HANDOFF_MESSAGE_ID, messageId)
        if (scheduleId != null) putExtra(EXTRA_HANDOFF_SCHEDULE_ID, scheduleId)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        tapIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, channelId)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(notificationId, notification)
    } catch (_: SecurityException) {
      // Permission revoked at runtime
    }
  }
}
