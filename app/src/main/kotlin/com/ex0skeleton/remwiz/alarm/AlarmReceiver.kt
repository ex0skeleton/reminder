package com.ex0skeleton.remwiz.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ex0skeleton.remwiz.RemWizApp
import com.ex0skeleton.remwiz.data.model.ReminderStatus
import com.ex0skeleton.remwiz.notification.RemWizNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != ReminderScheduler.ACTION_TRIGGER_REMINDER) return
    val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
    if (reminderId <= 0L) return

    val app = context.applicationContext as RemWizApp
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val repo = app.container.reminderRepository
        val settings = app.container.settingsRepository.getCurrent()
        val reminder = repo.getById(reminderId) ?: return@launch
        if (reminder.status != ReminderStatus.ACTIVE) return@launch

        // Play alarm tone on USAGE_ALARM (respects Alarm volume) + optional vibration
        AlarmAudioPlayer.play(context, reminder.soundUri, settings.vibrateOnAlarm)

        val shouldAutoReAlert = reminder.snoozeEnabled || settings.defaultNagEnabled
        val updatedEntity = if (shouldAutoReAlert) {
          val delayMinutes = if (reminder.snoozeEnabled) {
            reminder.snoozeMinutes.coerceAtLeast(1)
          } else {
            settings.defaultNagMinutes.coerceAtLeast(1)
          }
          val nextNagMillis = System.currentTimeMillis() + delayMinutes * 60_000L
          val nagging = reminder.copy(isNagging = true, nagNextAtMillis = nextNagMillis)
          app.container.database.reminderDao().update(nagging)
          app.container.scheduler.scheduleNag(reminderId, nextNagMillis)
          nagging
        } else {
          val once = reminder.copy(isNagging = false, nagNextAtMillis = null)
          app.container.database.reminderDao().update(once)
          once
        }

        // Standard Android heads-up notification: pops out with sound, retracts into notification bar
        RemWizNotifier.showReminderNotification(context, updatedEntity, silent = false)
      } finally {
        pendingResult.finish()
      }
    }
  }
}
