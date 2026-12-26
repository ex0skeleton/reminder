package com.ex0skeleton.remwiz.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ex0skeleton.remwiz.RemWizApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED &&
      action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
      action != Intent.ACTION_MY_PACKAGE_REPLACED &&
      action != "android.intent.action.QUICKBOOT_POWERON"
    ) {
      return
    }
    val app = context.applicationContext as RemWizApp
    val pendingResult = goAsync()
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        app.container.reminderRepository.rescheduleAllOnBoot()
      } finally {
        pendingResult.finish()
      }
    }
  }
}
