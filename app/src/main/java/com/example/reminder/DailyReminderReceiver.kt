package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DailyReminderNotificationHelper
import com.example.data.DailyReminderScheduler
import com.example.data.local.JournalDatabase
import com.example.data.local.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DailyReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val sessionStore = SessionStore(appContext)
        val config = sessionStore.dailyReminderConfigFlow.first()
        if (!config.enabled) return@launch

        val scheduler = DailyReminderScheduler(appContext)
        scheduler.scheduleNextAfterTrigger(config.hour, config.minute)

        val nowMillis = System.currentTimeMillis()
        val todayKey = scheduler.formatLocalDayKey(nowMillis)
        val lastNotifiedDay = sessionStore.dailyReminderLastNotifiedDayFlow.first()
        if (lastNotifiedDay == todayKey) return@launch

        val (startOfDay, endOfDay) = scheduler.localDayBounds(nowMillis)
        val todayEntryCount = JournalDatabase.getInstance(appContext)
          .journalEntryDao()
          .countActiveEntriesInRange(startOfDay, endOfDay)
        if (todayEntryCount > 0) return@launch

        if (DailyReminderNotificationHelper.canPostNotifications(appContext)) {
          DailyReminderNotificationHelper.showReminderNotification(appContext)
          sessionStore.saveDailyReminderLastNotifiedDay(todayKey)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
