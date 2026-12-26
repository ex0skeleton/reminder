package com.ex0skeleton.remwiz.domain

import com.ex0skeleton.remwiz.data.model.RepeatMode
import com.ex0skeleton.remwiz.data.model.RepeatUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class OfflineVoiceCommandParserTest {

  private val parser = OfflineVoiceCommandParser()
  private val fixedNow = ZonedDateTime.of(2026, 12, 26, 10, 0, 0, 0, ZoneId.of("UTC"))

  @Test
  fun `parses non-chronological repeat, time, and title`() {
    val result = parser.parse("Every 10 days at 7:30 pm remind me to check water filter", fixedNow)
    assertEquals("Check water filter", result.title)
    assertEquals(RepeatMode.CUSTOM_INTERVAL, result.repeatMode)
    assertEquals(10, result.customValue)
    assertEquals(RepeatUnit.DAY, result.customUnit)
    assertEquals(7, result.hour12)
    assertEquals(30, result.minute)
    assertEquals(true, result.isPm)
  }

  @Test
  fun `parses rambling speech with hesitation and self-corrections`() {
    val result = parser.parse(
      "Ummmm, set a reminder, named Drink water, it will be repeated in monday, Tuesday, no no, It will repeat everyday, at 6.30 PM, no no 6.30 am",
      fixedNow,
    )
    assertEquals("Drink water", result.title)
    assertEquals(RepeatMode.CUSTOM_INTERVAL, result.repeatMode)
    assertEquals(1, result.customValue)
    assertEquals(RepeatUnit.DAY, result.customUnit)
    assertEquals(6, result.hour12)
    assertEquals(30, result.minute)
    assertEquals(false, result.isPm)
  }

  @Test
  fun `parses hurried speech with title first and date last`() {
    val result = parser.parse("Pay electric bill tomorrow 6 pm", fixedNow)
    assertEquals("Pay electric bill", result.title)
    assertEquals(fixedNow.toLocalDate().plusDays(1), result.date)
    assertEquals(6, result.hour12)
    assertEquals(0, result.minute)
    assertEquals(true, result.isPm)
  }

  @Test
  fun `parses weekly days repeat`() {
    val result = parser.parse("Take vitamins every Monday Wednesday and Friday 8 am", fixedNow)
    assertEquals("Take vitamins", result.title)
    assertEquals(RepeatMode.WEEKLY_DAYS, result.repeatMode)
    assertTrue(RecurrenceEngine.isDaySelected(result.weekDaysMask, DayOfWeek.MONDAY))
    assertTrue(RecurrenceEngine.isDaySelected(result.weekDaysMask, DayOfWeek.WEDNESDAY))
    assertTrue(RecurrenceEngine.isDaySelected(result.weekDaysMask, DayOfWeek.FRIDAY))
    assertEquals(8, result.hour12)
    assertEquals(false, result.isPm)
  }

  @Test
  fun `leaves am pm null when omitted so user must choose`() {
    val result = parser.parse("Remind me at 7 to call bank", fixedNow)
    assertEquals("Call bank", result.title)
    assertEquals(7, result.hour12)
    assertEquals(0, result.minute)
    assertNull(result.isPm)
  }

  @Test
  fun `parses relative minutes with spoken number words`() {
    val result = parser.parse("In twenty minutes turn off stove", fixedNow)
    assertEquals("Turn off stove", result.title)
    assertEquals(10, result.hour12)
    assertEquals(20, result.minute)
    assertEquals(false, result.isPm)
  }

  @Test
  fun `handles noisy homophones near time`() {
    val result = parser.parse("Hey please call dad at for pm", fixedNow)
    assertEquals("Call dad", result.title)
    assertEquals(4, result.hour12)
    assertEquals(true, result.isPm)
  }
}
