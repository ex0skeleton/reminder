package com.ex0skeleton.remwiz.domain

import com.ex0skeleton.remwiz.data.model.RepeatMode
import com.ex0skeleton.remwiz.data.model.RepeatUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurrenceEngineTest {

  private val zone = ZoneId.of("UTC")

  @Test
  fun `one time reminder returns null next occurrence`() {
    val now = ZonedDateTime.of(2026, 12, 26, 10, 0, 0, 0, zone).toInstant().toEpochMilli()
    assertNull(
      RecurrenceEngine.computeNextOccurrence(
        fromMillis = now,
        nowMillis = now,
        repeatMode = RepeatMode.NONE,
        weekDaysMask = 0,
        customValue = 1,
        customUnit = RepeatUnit.DAY,
        zoneId = zone,
      )
    )
  }

  @Test
  fun `custom 10 days repeat advances accurately and formats message`() {
    val anchor = ZonedDateTime.of(2026, 12, 26, 9, 30, 0, 0, zone)
    val anchorMs = anchor.toInstant().toEpochMilli()
    val nextMs = RecurrenceEngine.computeNextOccurrence(
      fromMillis = anchorMs,
      nowMillis = anchorMs,
      repeatMode = RepeatMode.CUSTOM_INTERVAL,
      weekDaysMask = 0,
      customValue = 10,
      customUnit = RepeatUnit.DAY,
      zoneId = zone,
    )
    assertNotNull(nextMs)
    val nextZdt = Instant.ofEpochMilli(nextMs!!).atZone(zone)
    assertEquals(ZonedDateTime.of(2027, 1, 5, 9, 30, 0, 0, zone), nextZdt)

    val summary = RecurrenceEngine.formatRepeatSummary(
      RepeatMode.CUSTOM_INTERVAL,
      0,
      10,
      RepeatUnit.DAY,
    )
    assertEquals("The alarm will repeat every 10 days", summary)
  }

  @Test
  fun `weekly days advances to next matching weekday`() {
    // 2026-12-26 is Saturday
    val saturday = ZonedDateTime.of(2026, 12, 26, 8, 0, 0, 0, zone)
    val satMs = saturday.toInstant().toEpochMilli()
    val mask = RecurrenceEngine.dayBit(DayOfWeek.MONDAY) or RecurrenceEngine.dayBit(DayOfWeek.WEDNESDAY)
    val nextMs = RecurrenceEngine.computeNextOccurrence(
      fromMillis = satMs,
      nowMillis = satMs,
      repeatMode = RepeatMode.WEEKLY_DAYS,
      weekDaysMask = mask,
      customValue = 1,
      customUnit = RepeatUnit.WEEK,
      zoneId = zone,
    )
    assertNotNull(nextMs)
    val nextZdt = Instant.ofEpochMilli(nextMs!!).atZone(zone)
    assertEquals(DayOfWeek.MONDAY, nextZdt.dayOfWeek)
    assertEquals(28, nextZdt.dayOfMonth)
  }
}
