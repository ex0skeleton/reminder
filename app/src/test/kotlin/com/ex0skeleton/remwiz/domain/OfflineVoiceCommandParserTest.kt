package com.ex0skeleton.remwiz.domain

import com.ex0skeleton.remwiz.data.model.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class OfflineVoiceCommandParserTest {

  private val parser = OfflineVoiceCommandParser()
  private val fixedNow = ZonedDateTime.of(2026, 12, 26, 10, 0, 0, 0, ZoneId.of("UTC"))

  @Test
  fun `parses standard demo format Drink water at 6_30 PM`() {
    val result = parser.parse("Drink water at 6:30 p.m.", fixedNow)
    assertEquals("Drink water", result.title)
    assertEquals(6, result.hour12)
    assertEquals(30, result.minute)
    assertEquals(true, result.isPm)
    assertEquals(fixedNow.toLocalDate(), result.date)
    assertEquals(RepeatMode.NONE, result.repeatMode)
  }

  @Test
  fun `preserves numbers and articles inside task name`() {
    val result1 = parser.parse("Buy two apples at 5 p.m.", fixedNow)
    assertEquals("Buy two apples", result1.title)
    assertEquals(5, result1.hour12)
    assertEquals(0, result1.minute)
    assertEquals(true, result1.isPm)

    val result2 = parser.parse("Call a doctor at 8:00 a.m.", fixedNow)
    assertEquals("Call a doctor", result2.title)
    assertEquals(8, result2.hour12)
    assertEquals(0, result2.minute)
    assertEquals(false, result2.isPm)
    // 8:00 AM is before 10:00 AM fixedNow -> rolls over to tomorrow
    assertEquals(fixedNow.toLocalDate().plusDays(1), result2.date)
  }

  @Test
  fun `parses fused digits and spaced minutes`() {
    val r1 = parser.parse("Check email 630 pm", fixedNow)
    assertEquals("Check email", r1.title)
    assertEquals(6, r1.hour12)
    assertEquals(30, r1.minute)
    assertEquals(true, r1.isPm)

    val r2 = parser.parse("Take medicine 9 15 pm", fixedNow)
    assertEquals("Take medicine", r2.title)
    assertEquals(9, r2.hour12)
    assertEquals(15, r2.minute)
    assertEquals(true, r2.isPm)
  }

  @Test
  fun `parses spoken word time`() {
    val result = parser.parse("Pay bill at six thirty pm", fixedNow)
    assertEquals("Pay bill", result.title)
    assertEquals(6, result.hour12)
    assertEquals(30, result.minute)
    assertEquals(true, result.isPm)
  }

  @Test
  fun `leaves am pm null when omitted so user must choose`() {
    val result = parser.parse("Call bank at 7", fixedNow)
    assertEquals("Call bank", result.title)
    assertEquals(7, result.hour12)
    assertEquals(0, result.minute)
    assertNull(result.isPm)
  }
}
