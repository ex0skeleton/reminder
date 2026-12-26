package com.ex0skeleton.remwiz.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import com.ex0skeleton.remwiz.RemWizApp
import com.ex0skeleton.remwiz.data.model.ReminderStatus
import com.ex0skeleton.remwiz.notification.HeadsUpOverlayService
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

        // Schedule next automatic nag cycle (10m default or user custom snooze) so even if the
        // system collapses heads-up after a few seconds, it re-pops with sound until resolved.
        val delayMinutes = if (reminder.snoozeEnabled) {
          reminder.snoozeMinutes.coerceAtLeast(1)
        } else {
          settings.defaultNagMinutes.coerceAtLeast(1)
        }
        val nextNagMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val naggingEntity = reminder.copy(isNagging = true, nagNextAtMillis = nextNagMillis)
        app.container.database.reminderDao().update(naggingEntity)
        app.container.scheduler.scheduleNag(reminderId, nextNagMillis)

        // Post system notification (heads-up + notification bar)
        RemWizNotifier.showReminderNotification(context, naggingEntity, silent = false)

        // If screen is ON and floating overlay is enabled & permitted, pop the persistent Liquid Glass banner
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isInteractive && settings.useFloatingOverlay && Settings.canDrawOverlays(context)) {
          HeadsUpOverlayService.show(context, reminderId)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
