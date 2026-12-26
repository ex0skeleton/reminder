package com.ex0skeleton.remwiz.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.ex0skeleton.remwiz.MainActivity
import com.ex0skeleton.remwiz.R
import com.ex0skeleton.remwiz.data.model.ReminderEntity
import com.ex0skeleton.remwiz.domain.RecurrenceEngine
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object RemWizNotifier {
  const val CHANNEL_REMINDERS_ALERT = "remwiz_reminders_alert_v1"
  const val CHANNEL_REMINDERS_SILENT = "remwiz_reminders_shade_v1"
  private const val NOTIFICATION_BASE_ID = 4000

  fun createChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val alertChannel = NotificationChannel(
      CHANNEL_REMINDERS_ALERT,
      "RemWiz Reminder Popups",
      NotificationManager.IMPORTANCE_HIGH
    ).apply {
      description = "High-priority heads-up reminders"
      setSound(null, null)
      enableVibration(false)
      lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
    }

    val shadeChannel = NotificationChannel(
      CHANNEL_REMINDERS_SILENT,
      "RemWiz Delayed Notifications",
      NotificationManager.IMPORTANCE_DEFAULT
    ).apply {
      description = "Delayed reminders waiting in the notification bar"
      setSound(null, null)
      enableVibration(false)
      lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
    }

    nm.createNotificationChannels(listOf(alertChannel, shadeChannel))
  }

  fun showReminderNotification(
    context: Context,
    reminder: ReminderEntity,
    silent: Boolean = false,
  ) {
    createChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val notifId = NOTIFICATION_BASE_ID + reminder.id.toInt()

    val openIntent = PendingIntent.getActivity(
      context,
      notifId,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val donePendingIntent = buildActionIntent(
      context,
      NotificationActionReceiver.ACTION_DONE,
      reminder.id,
      requestCode = notifId * 10 + 1
    )
    val repeatPendingIntent = buildActionIntent(
      context,
      NotificationActionReceiver.ACTION_REPEAT,
      reminder.id,
      requestCode = notifId * 10 + 2
    )
    val swipeDismissPendingIntent = buildActionIntent(
      context,
      NotificationActionReceiver.ACTION_DELAY_NAG,
      reminder.id,
      requestCode = notifId * 10 + 3
    )

    val zdt = Instant.ofEpochMilli(reminder.triggerAtMillis).atZone(ZoneId.systemDefault())
    val compactTime = zdt.format(DateTimeFormatter.ofPattern("h:mm a"))
    val timeLabel = zdt.format(DateTimeFormatter.ofPattern("h:mm a • EEE, MMM d"))

    val subtitle = buildString {
      append(timeLabel)
      if (reminder.isRepeating) {
        append("  |  ")
        append(
          RecurrenceEngine.formatRepeatSummary(
            reminder.repeatMode,
            reminder.weekDaysMask,
            reminder.customIntervalValue,
            reminder.customIntervalUnit
          )
        )
      }
    }

    val compactLayoutRes = if (reminder.isRepeating) {
      R.layout.notification_reminder_repeat_compact
    } else {
      R.layout.notification_reminder_single_compact
    }
    val expandedLayoutRes = if (reminder.isRepeating) {
      R.layout.notification_reminder_repeat
    } else {
      R.layout.notification_reminder_single
    }

    val compactViews = RemoteViews(context.packageName, compactLayoutRes).apply {
      setTextViewText(R.id.notif_title, reminder.title.ifBlank { "RemWiz Reminder" })
      setTextViewText(R.id.notif_time_compact, compactTime)
      setOnClickPendingIntent(R.id.notif_btn_done, donePendingIntent)
      if (reminder.isRepeating) {
        setOnClickPendingIntent(R.id.notif_btn_repeat, repeatPendingIntent)
      }
    }

    val expandedViews = RemoteViews(context.packageName, expandedLayoutRes).apply {
      setTextViewText(R.id.notif_title, reminder.title.ifBlank { "RemWiz Reminder" })
      setTextViewText(R.id.notif_subtitle, subtitle)
      if (reminder.note.isNotBlank()) {
        setViewVisibility(R.id.notif_note, View.VISIBLE)
        setTextViewText(R.id.notif_note, reminder.note)
      } else {
        setViewVisibility(R.id.notif_note, View.GONE)
      }
      setOnClickPendingIntent(R.id.notif_btn_done, donePendingIntent)
      if (reminder.isRepeating) {
        setOnClickPendingIntent(R.id.notif_btn_repeat, repeatPendingIntent)
      }
    }

    val fullContentText = buildString {
      append(subtitle)
      if (reminder.note.isNotBlank()) {
        append("\n")
        append(reminder.note)
      }
    }

    val channelId = if (silent) CHANNEL_REMINDERS_SILENT else CHANNEL_REMINDERS_ALERT
    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_notif_bell)
      .setContentTitle(reminder.title.ifBlank { "RemWiz Reminder" })
      .setContentText(fullContentText)
      .setCustomContentView(compactViews)
      .setCustomBigContentView(expandedViews)
      .setCustomHeadsUpContentView(compactViews)
      .setStyle(NotificationCompat.DecoratedCustomViewStyle())
      .setContentIntent(openIntent)
      .setDeleteIntent(swipeDismissPendingIntent)
      .setGroup("remwiz_item_${reminder.id}")
      .setAutoCancel(false)
      .setOngoing(false)
      .setOnlyAlertOnce(silent)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setPriority(if (silent) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_MAX)

    nm.notify(notifId, builder.build())
  }

  fun cancelNotification(context: Context, reminderId: Long) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancel(NOTIFICATION_BASE_ID + reminderId.toInt())
  }

  private fun buildActionIntent(
    context: Context,
    action: String,
    reminderId: Long,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, NotificationActionReceiver::class.java).apply {
      this.action = action
      putExtra(NotificationActionReceiver.EXTRA_REMINDER_ID, reminderId)
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
  }
}
