package com.ex0skeleton.remwiz.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val note: String = "",
  val triggerAtMillis: Long,
  val createdAtMillis: Long,
  val completedAtMillis: Long? = null,
  val status: ReminderStatus = ReminderStatus.ACTIVE,
  val repeatMode: RepeatMode = RepeatMode.NONE,
  val weekDaysMask: Int = 0,
  val customIntervalValue: Int = 1,
  val customIntervalUnit: RepeatUnit = RepeatUnit.DAY,
  val snoozeEnabled: Boolean = false,
  val snoozeMinutes: Int = 10,
  val soundUri: String? = null,
  val soundLabel: String = "Default (Beep)",
  val isNagging: Boolean = false,
  val nagNextAtMillis: Long? = null,
) {
  val isRepeating: Boolean
    get() = repeatMode != RepeatMode.NONE
}
