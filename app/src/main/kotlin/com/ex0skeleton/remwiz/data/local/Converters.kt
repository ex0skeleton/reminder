package com.ex0skeleton.remwiz.data.local

import androidx.room.TypeConverter
import com.ex0skeleton.remwiz.data.model.ReminderStatus
import com.ex0skeleton.remwiz.data.model.RepeatMode
import com.ex0skeleton.remwiz.data.model.RepeatUnit

class Converters {
  @TypeConverter
  fun fromStatus(value: ReminderStatus): String = value.name

  @TypeConverter
  fun toStatus(value: String): ReminderStatus =
    runCatching { ReminderStatus.valueOf(value) }.getOrDefault(ReminderStatus.ACTIVE)

  @TypeConverter
  fun fromRepeatMode(value: RepeatMode): String = value.name

  @TypeConverter
  fun toRepeatMode(value: String): RepeatMode =
    runCatching { RepeatMode.valueOf(value) }.getOrDefault(RepeatMode.NONE)

  @TypeConverter
  fun fromRepeatUnit(value: RepeatUnit): String = value.name

  @TypeConverter
  fun toRepeatUnit(value: String): RepeatUnit =
    runCatching { RepeatUnit.valueOf(value) }.getOrDefault(RepeatUnit.DAY)
}
