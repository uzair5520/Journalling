package com.example.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DailyReminderNotificationHelper
import com.example.data.DailyReminderScheduler
import com.example.data.local.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DailyReminderRescheduleReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action !in SUPPORTED_ACTIONS) return

    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val sessionStore = SessionStore(appContext)
        val config = sessionStore.dailyReminderConfigFlow.first()
        if (!config.enabled) return@launch

        DailyReminderNotificationHelper.ensureChannel(appContext)
        DailyReminderScheduler(appContext).scheduleNext(config.hour, config.minute)
      } finally {
        pendingResult.finish()
      }
    }
  }

  private companion object {
    val SUPPORTED_ACTIONS = setOf(
      Intent.ACTION_BOOT_COMPLETED,
      Intent.ACTION_MY_PACKAGE_REPLACED,
      Intent.ACTION_TIME_CHANGED,
      Intent.ACTION_TIMEZONE_CHANGED,
    )
  }
}
