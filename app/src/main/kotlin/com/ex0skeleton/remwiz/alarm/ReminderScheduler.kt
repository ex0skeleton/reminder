package com.ex0skeleton.remwiz.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ex0skeleton.remwiz.MainActivity
import com.ex0skeleton.remwiz.data.model.ReminderEntity

class ReminderScheduler(private val context: Context) {

  private val alarmManager: AlarmManager
    get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

  fun canScheduleExactAlarms(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  fun scheduleReminder(reminder: ReminderEntity) {
    val triggerAt = reminder.nagNextAtMillis ?: reminder.triggerAtMillis
    scheduleAt(reminder.id, triggerAt, isNag = reminder.isNagging)
  }

  fun scheduleNag(reminderId: Long, triggerAtMillis: Long) {
    scheduleAt(reminderId, triggerAtMillis, isNag = true)
  }

  private fun scheduleAt(reminderId: Long, triggerAtMillis: Long, isNag: Boolean) {
    val safeTime = maxOf(triggerAtMillis, System.currentTimeMillis() + 1_000L)
    val pendingIntent = buildAlarmPendingIntent(reminderId, isNag)

    val showIntent = PendingIntent.getActivity(
      context,
      reminderId.toInt(),
      Intent(context, MainActivity::class.java),
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    if (canScheduleExactAlarms()) {
      val info = AlarmManager.AlarmClockInfo(safeTime, showIntent)
      alarmManager.setAlarmClock(info, pendingIntent)
    } else {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTime, pendingIntent)
    }
  }

  fun cancelReminder(reminderId: Long) {
    alarmManager.cancel(buildAlarmPendingIntent(reminderId, isNag = false))
    alarmManager.cancel(buildAlarmPendingIntent(reminderId, isNag = true))
  }

  private fun buildAlarmPendingIntent(reminderId: Long, isNag: Boolean): PendingIntent {
    val intent = Intent(context, AlarmReceiver::class.java).apply {
      action = ACTION_TRIGGER_REMINDER
      putExtra(EXTRA_REMINDER_ID, reminderId)
      putExtra(EXTRA_IS_NAG, isNag)
    }
    val requestCode = if (isNag) (reminderId.toInt() * 2) + 1 else reminderId.toInt() * 2
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }

  companion object {
    const val ACTION_TRIGGER_REMINDER = "com.ex0skeleton.remwiz.ACTION_TRIGGER_REMINDER"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_IS_NAG = "extra_is_nag"
  }
}
