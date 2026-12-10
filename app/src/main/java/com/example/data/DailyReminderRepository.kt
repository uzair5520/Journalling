package com.example.data

import android.content.Context
import com.example.data.local.SessionStore
import com.example.model.DailyReminderConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class DailyReminderRepository(
  private val context: Context,
  private val sessionStore: SessionStore,
  private val scheduler: DailyReminderScheduler,
) {
  val config: Flow<DailyReminderConfig> = sessionStore.dailyReminderConfigFlow

  fun canPostNotifications(): Boolean =
    DailyReminderNotificationHelper.canPostNotifications(context)

  suspend fun setEnabled(enabled: Boolean): Boolean {
    if (enabled && !DailyReminderNotificationHelper.canPostNotifications(context)) {
      sessionStore.saveDailyReminderEnabled(enabled = false, clearNotifiedDay = false)
      scheduler.cancelReminder()
      return false
    }

    sessionStore.saveDailyReminderEnabled(enabled = enabled, clearNotifiedDay = enabled)
    val updated = sessionStore.dailyReminderConfigFlow.first()
    if (updated.enabled) {
      scheduler.scheduleNext(updated.hour, updated.minute)
    } else {
      scheduler.cancelReminder()
    }
    return updated.enabled
  }

  suspend fun setReminderTime(hour: Int, minute: Int) {
    sessionStore.saveDailyReminderTime(hour = hour, minute = minute)
    val updated = sessionStore.dailyReminderConfigFlow.first()
    if (updated.enabled) {
      if (DailyReminderNotificationHelper.canPostNotifications(context)) {
        scheduler.scheduleNext(updated.hour, updated.minute)
      } else {
        sessionStore.saveDailyReminderEnabled(enabled = false, clearNotifiedDay = false)
        scheduler.cancelReminder()
      }
    }
  }

  suspend fun syncSchedule() {
    val current = sessionStore.dailyReminderConfigFlow.first()
    if (current.enabled) {
      scheduler.scheduleNext(current.hour, current.minute)
    } else {
      scheduler.cancelReminder()
    }
  }

  fun clearVisibleReminderNotification() {
    DailyReminderNotificationHelper.cancelReminderNotification(context)
  }
}
