package com.ex0skeleton.remwiz.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ex0skeleton.remwiz.RemWizApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
    if (reminderId <= 0L) return

    val app = context.applicationContext as RemWizApp
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        when (intent.action) {
          ACTION_DONE -> app.container.reminderRepository.markDone(reminderId)
          ACTION_REPEAT -> app.container.reminderRepository.markRepeatNext(reminderId)
          ACTION_DELAY_NAG -> app.container.reminderRepository.scheduleDelayedRePop(reminderId, stopAudio = true)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_DONE = "com.ex0skeleton.remwiz.ACTION_DONE"
    const val ACTION_REPEAT = "com.ex0skeleton.remwiz.ACTION_REPEAT"
    const val ACTION_DELAY_NAG = "com.ex0skeleton.remwiz.ACTION_DELAY_NAG"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
  }
}
