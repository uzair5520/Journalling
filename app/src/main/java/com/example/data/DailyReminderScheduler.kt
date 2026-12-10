package com.example.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.reminder.DailyReminderReceiver
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DailyReminderScheduler(context: Context) {
  private val appContext = context.applicationContext
  private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

  fun scheduleNext(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()) {
    val triggerAtMillis = computeNextTriggerMillis(
      hour = hour,
      minute = minute,
      nowMillis = nowMillis,
      advanceBufferMillis = 0L,
    )
    scheduleAt(triggerAtMillis)
  }

  fun scheduleNextAfterTrigger(hour: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()) {
    val triggerAtMillis = computeNextTriggerMillis(
      hour = hour,
      minute = minute,
      nowMillis = nowMillis,
      advanceBufferMillis = 60_000L,
    )
    scheduleAt(triggerAtMillis)
  }

  fun cancelReminder() {
    val existingIntent = PendingIntent.getBroadcast(
      appContext,
      ALARM_REQUEST_CODE,
      Intent(appContext, DailyReminderReceiver::class.java),
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (existingIntent != null) {
      alarmManager?.cancel(existingIntent)
      existingIntent.cancel()
    }
    DailyReminderNotificationHelper.cancelReminderNotification(appContext)
  }

  fun computeNextTriggerMillis(
    hour: Int,
    minute: Int,
    nowMillis: Long = System.currentTimeMillis(),
    advanceBufferMillis: Long = 0L,
  ): Long {
    val safeHour = hour.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, safeHour)
      set(Calendar.MINUTE, safeMinute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (cal.timeInMillis <= nowMillis + advanceBufferMillis) {
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return cal.timeInMillis
  }

  fun localDayBounds(nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
    val cal = Calendar.getInstance().apply {
      timeInMillis = nowMillis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val startOfDay = cal.timeInMillis
    cal.set(Calendar.HOUR_OF_DAY, 23)
    cal.set(Calendar.MINUTE, 59)
    cal.set(Calendar.SECOND, 59)
    cal.set(Calendar.MILLISECOND, 999)
    val endOfDay = cal.timeInMillis
    return startOfDay to endOfDay
  }

  fun formatLocalDayKey(nowMillis: Long = System.currentTimeMillis()): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return formatter.format(Date(nowMillis))
  }

  private fun scheduleAt(triggerAtMillis: Long) {
    DailyReminderNotificationHelper.ensureChannel(appContext)
    val pendingIntent = PendingIntent.getBroadcast(
      appContext,
      ALARM_REQUEST_CODE,
      Intent(appContext, DailyReminderReceiver::class.java),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    runCatching {
      alarmManager?.setAndAllowWhileIdle(
        AlarmManager.RTC_WAKEUP,
        triggerAtMillis,
        pendingIntent,
      )
    }
  }

  private companion object {
    const val ALARM_REQUEST_CODE = 1101
  }
}
