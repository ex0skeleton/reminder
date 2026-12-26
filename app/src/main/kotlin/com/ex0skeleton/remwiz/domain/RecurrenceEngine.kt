package com.ex0skeleton.remwiz.domain

import com.ex0skeleton.remwiz.data.model.RepeatMode
import com.ex0skeleton.remwiz.data.model.RepeatUnit
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

object RecurrenceEngine {

  private const val ALL_DAYS_MASK = 0b1111111

  fun dayBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

  fun isDaySelected(mask: Int, dayOfWeek: DayOfWeek): Boolean =
    (mask and dayBit(dayOfWeek)) != 0

  fun toggleDay(mask: Int, dayOfWeek: DayOfWeek): Int =
    mask xor dayBit(dayOfWeek)

  fun computeNextOccurrence(
    fromMillis: Long,
    nowMillis: Long,
    repeatMode: RepeatMode,
    weekDaysMask: Int,
    customValue: Int,
    customUnit: RepeatUnit,
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): Long? {
    return when (repeatMode) {
      RepeatMode.NONE -> null
      RepeatMode.WEEKLY_DAYS -> {
        if (weekDaysMask == 0) return null
        val anchor = Instant.ofEpochMilli(fromMillis).atZone(zoneId)
        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        var candidate = anchor.plusDays(1)
        if (candidate.toInstant().toEpochMilli() <= nowMillis) {
          candidate = now.withHour(anchor.hour).withMinute(anchor.minute).withSecond(0).withNano(0)
          if (candidate.toInstant().toEpochMilli() <= nowMillis) {
            candidate = candidate.plusDays(1)
          }
        }
        repeat(8) {
          if (isDaySelected(weekDaysMask, candidate.dayOfWeek)) {
            return candidate.toInstant().toEpochMilli()
          }
          candidate = candidate.plusDays(1)
        }
        null
      }
      RepeatMode.CUSTOM_INTERVAL -> {
        val step = customValue.coerceAtLeast(1).toLong()
        var next = Instant.ofEpochMilli(fromMillis).atZone(zoneId)
        var guard = 0
        do {
          next = addInterval(next, step, customUnit)
          guard++
        } while (next.toInstant().toEpochMilli() <= nowMillis && guard < 10_000)
        if (next.toInstant().toEpochMilli() <= nowMillis) {
          addInterval(Instant.ofEpochMilli(nowMillis).atZone(zoneId), step, customUnit)
            .toInstant().toEpochMilli()
        } else {
          next.toInstant().toEpochMilli()
        }
      }
    }
  }

  private fun addInterval(zdt: ZonedDateTime, step: Long, unit: RepeatUnit): ZonedDateTime {
    return when (unit) {
      RepeatUnit.MINUTE -> zdt.plusMinutes(step)
      RepeatUnit.HOUR -> zdt.plusHours(step)
      RepeatUnit.DAY -> zdt.plusDays(step)
      RepeatUnit.WEEK -> zdt.plusWeeks(step)
      RepeatUnit.MONTH -> zdt.plusMonths(step)
      RepeatUnit.YEAR -> zdt.plusYears(step)
    }
  }

  fun formatRepeatSummary(
    repeatMode: RepeatMode,
    weekDaysMask: Int,
    customValue: Int,
    customUnit: RepeatUnit,
  ): String {
    return when (repeatMode) {
      RepeatMode.NONE -> "One-time reminder"
      RepeatMode.WEEKLY_DAYS -> {
        if (weekDaysMask == 0) {
          "No repeat days selected"
        } else if ((weekDaysMask and ALL_DAYS_MASK) == ALL_DAYS_MASK) {
          "The alarm will repeat every day"
        } else {
          val days = DayOfWeek.entries
            .filter { isDaySelected(weekDaysMask, it) }
            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
          "The alarm will repeat every $days"
        }
      }
      RepeatMode.CUSTOM_INTERVAL -> {
        val safeVal = customValue.coerceAtLeast(1)
        val unitLabel = if (safeVal == 1) customUnit.singular else customUnit.plural
        "The alarm will repeat every $safeVal $unitLabel"
      }
    }
  }

  fun formatTimeRemaining(targetMillis: Long, nowMillis: Long): String {
    val diff = targetMillis - nowMillis
    if (diff <= 0L) return "Due now"
    val totalMinutes = diff / 60_000L
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val minutes = totalMinutes % 60
    return when {
      days > 0 && hours > 0 -> "In ${days}d ${hours}h"
      days > 0 -> "In ${days}d"
      hours > 0 && minutes > 0 -> "In ${hours}h ${minutes}m"
      hours > 0 -> "In ${hours}h"
      minutes > 0 -> "In ${minutes}m"
      else -> "In < 1m"
    }
  }

  /**
   * Main card human-readable status message:
   * - Future: "You will be reminded in X minutes" (or hours/days)
   * - Past:   "You have been reminded X minutes ago"
   */
  fun formatReminderStatusLine(targetMillis: Long, nowMillis: Long): String {
    val diff = targetMillis - nowMillis
    val absMinutes = abs(diff) / 60_000L
    val durationText = formatHumanDuration(absMinutes)
    return if (diff >= 0L) {
      if (absMinutes < 1L) {
        "You will be reminded in less than a minute"
      } else {
        "You will be reminded in $durationText"
      }
    } else {
      if (absMinutes < 1L) {
        "You have been reminded just now"
      } else {
        "You have been reminded $durationText ago"
      }
    }
  }

  private fun formatHumanDuration(totalMinutes: Long): String {
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val minutes = totalMinutes % 60
    val parts = mutableListOf<String>()
    if (days > 0) parts += if (days == 1L) "1 day" else "$days days"
    if (hours > 0) parts += if (hours == 1L) "1 hour" else "$hours hours"
    if (minutes > 0 && days == 0L) {
      parts += if (minutes == 1L) "1 minute" else "$minutes minutes"
    }
    return if (parts.isEmpty()) "0 minutes" else parts.joinToString(" ")
  }
}
