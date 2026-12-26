package com.ex0skeleton.remwiz.data

import android.content.Context
import com.ex0skeleton.remwiz.alarm.AlarmAudioPlayer
import com.ex0skeleton.remwiz.alarm.ReminderScheduler
import com.ex0skeleton.remwiz.data.local.ReminderDao
import com.ex0skeleton.remwiz.data.model.ReminderEntity
import com.ex0skeleton.remwiz.data.model.ReminderStatus
import com.ex0skeleton.remwiz.data.prefs.SettingsRepository
import com.ex0skeleton.remwiz.domain.RecurrenceEngine
import com.ex0skeleton.remwiz.notification.HeadsUpOverlayService
import com.ex0skeleton.remwiz.notification.RemWizNotifier
import com.ex0skeleton.remwiz.widget.RemWizWidgetUpdater
import kotlinx.coroutines.flow.Flow

class ReminderRepository(
  private val context: Context,
  private val dao: ReminderDao,
  private val scheduler: ReminderScheduler,
  private val settingsRepository: SettingsRepository,
) {
  val activeReminders: Flow<List<ReminderEntity>> = dao.observeByStatusAsc(ReminderStatus.ACTIVE)
  val finishedReminders: Flow<List<ReminderEntity>> = dao.observeFinished(ReminderStatus.FINISHED)

  suspend fun getById(id: Long): ReminderEntity? = dao.getById(id)

  suspend fun getActiveSync(): List<ReminderEntity> = dao.getActiveSync()

  suspend fun saveReminder(entity: ReminderEntity): Long {
    val normalized = entity.copy(
      status = ReminderStatus.ACTIVE,
      completedAtMillis = null,
      isNagging = false,
      nagNextAtMillis = null,
    )
    val savedId = if (normalized.id == 0L) {
      dao.insert(normalized)
    } else {
      dao.update(normalized)
      normalized.id
    }
    val persisted = normalized.copy(id = savedId)
    scheduler.cancelReminder(savedId)
    scheduler.scheduleReminder(persisted)
    RemWizWidgetUpdater.refreshAll(context)
    return savedId
  }

  suspend fun markDone(reminderId: Long) {
    val existing = dao.getById(reminderId) ?: return
    AlarmAudioPlayer.stop()
    HeadsUpOverlayService.dismissIfShowing(context, reminderId)
    RemWizNotifier.cancelNotification(context, reminderId)
    scheduler.cancelReminder(reminderId)

    val updated = existing.copy(
      status = ReminderStatus.FINISHED,
      completedAtMillis = System.currentTimeMillis(),
      isNagging = false,
      nagNextAtMillis = null,
    )
    dao.update(updated)
    RemWizWidgetUpdater.refreshAll(context)
  }

  suspend fun markRepeatNext(reminderId: Long) {
    val existing = dao.getById(reminderId) ?: return
    AlarmAudioPlayer.stop()
    HeadsUpOverlayService.dismissIfShowing(context, reminderId)
    RemWizNotifier.cancelNotification(context, reminderId)
    scheduler.cancelReminder(reminderId)

    val now = System.currentTimeMillis()
    val nextTrigger = RecurrenceEngine.computeNextOccurrence(
      fromMillis = existing.triggerAtMillis,
      nowMillis = now,
      repeatMode = existing.repeatMode,
      weekDaysMask = existing.weekDaysMask,
      customValue = existing.customIntervalValue,
      customUnit = existing.customIntervalUnit,
    )

    if (nextTrigger == null) {
      val finished = existing.copy(
        status = ReminderStatus.FINISHED,
        completedAtMillis = now,
        isNagging = false,
        nagNextAtMillis = null,
      )
      dao.update(finished)
    } else {
      val nextActive = existing.copy(
        triggerAtMillis = nextTrigger,
        status = ReminderStatus.ACTIVE,
        completedAtMillis = null,
        isNagging = false,
        nagNextAtMillis = null,
      )
      dao.update(nextActive)
      scheduler.scheduleReminder(nextActive)
    }
    RemWizWidgetUpdater.refreshAll(context)
  }

  /**
   * Called when user Swipes Up on the popped-out banner or when an active reminder starts its
   * 10-minute (or custom snooze) re-pop cycle while remaining in the notification bar.
   */
  suspend fun scheduleDelayedRePop(reminderId: Long, stopAudio: Boolean) {
    val existing = dao.getById(reminderId) ?: return
    if (existing.status != ReminderStatus.ACTIVE) return
    if (stopAudio) {
      AlarmAudioPlayer.stop()
    }
    val settings = settingsRepository.getCurrent()
    val delayMinutes = if (existing.snoozeEnabled) {
      existing.snoozeMinutes.coerceAtLeast(1)
    } else {
      settings.defaultNagMinutes.coerceAtLeast(1)
    }
    val nextPopMillis = System.currentTimeMillis() + delayMinutes * 60_000L
    val updated = existing.copy(
      isNagging = true,
      nagNextAtMillis = nextPopMillis,
    )
    dao.update(updated)
    scheduler.scheduleNag(reminderId, nextPopMillis)
    RemWizNotifier.showReminderNotification(context, updated, silent = true)
  }

  suspend fun deleteReminder(reminderId: Long) {
    AlarmAudioPlayer.stop()
    HeadsUpOverlayService.dismissIfShowing(context, reminderId)
    RemWizNotifier.cancelNotification(context, reminderId)
    scheduler.cancelReminder(reminderId)
    dao.deleteById(reminderId)
    RemWizWidgetUpdater.refreshAll(context)
  }

  suspend fun clearFinished() {
    dao.clearFinished()
  }

  suspend fun rescheduleAllOnBoot() {
    val active = dao.getActiveSync()
    val now = System.currentTimeMillis()
    for (item in active) {
      if (item.isNagging && item.nagNextAtMillis != null) {
        val next = maxOf(item.nagNextAtMillis, now + 3_000L)
        scheduler.scheduleNag(item.id, next)
      } else {
        scheduler.scheduleReminder(item)
      }
    }
    RemWizWidgetUpdater.refreshAll(context)
  }
}
