package com.ex0skeleton.remwiz.data.model

enum class ReminderStatus {
  ACTIVE,
  FINISHED,
}

enum class RepeatMode {
  NONE,
  WEEKLY_DAYS,
  CUSTOM_INTERVAL,
}

enum class RepeatUnit(val singular: String, val plural: String) {
  MINUTE("minute", "minutes"),
  HOUR("hour", "hours"),
  DAY("day", "days"),
  WEEK("week", "weeks"),
  MONTH("month", "months"),
  YEAR("year", "years"),
}
