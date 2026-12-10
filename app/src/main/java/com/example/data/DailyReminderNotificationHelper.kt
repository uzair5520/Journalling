package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object DailyReminderNotificationHelper {
  const val CHANNEL_ID = "daily_journal_reminder"
  const val NOTIFICATION_ID = 1101
  private const val CONTENT_REQUEST_CODE = 1102

  fun canPostNotifications(context: Context): Boolean {
    val appContext = context.applicationContext
    val permissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    return permissionGranted && NotificationManagerCompat.from(appContext).areNotificationsEnabled()
  }

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val appContext = context.applicationContext
    val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
    if (manager.getNotificationChannel(CHANNEL_ID) != null) return

    val channel = NotificationChannel(
      CHANNEL_ID,
      appContext.getString(R.string.reminder_channel_name),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = appContext.getString(R.string.reminder_channel_description)
    }
    manager.createNotificationChannel(channel)
  }

  @SuppressLint("MissingPermission")
  fun showReminderNotification(context: Context) {
    val appContext = context.applicationContext
    if (!canPostNotifications(appContext)) return

    ensureChannel(appContext)

    val launchIntent = Intent(appContext, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or
        Intent.FLAG_ACTIVITY_CLEAR_TOP or
        Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      appContext,
      CONTENT_REQUEST_CODE,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_journal)
      .setContentTitle(appContext.getString(R.string.reminder_notification_title))
      .setContentText(appContext.getString(R.string.reminder_notification_body))
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
  }

  fun cancelReminderNotification(context: Context) {
    NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
  }

  fun createNotificationSettingsIntent(context: Context): Intent {
    val appContext = context.applicationContext
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
      }
    } else {
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", appContext.packageName, null)
      }
    }
  }
}
