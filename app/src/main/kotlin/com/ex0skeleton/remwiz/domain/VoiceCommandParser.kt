package com.ex0skeleton.remwiz.domain

import com.ex0skeleton.remwiz.data.model.RepeatMode
import com.ex0skeleton.remwiz.data.model.RepeatUnit
import java.time.LocalDate
import java.time.ZonedDateTime

data class ParsedVoiceReminder(
  val title: String,
  val date: LocalDate,
  val hour12: Int?,
  val minute: Int?,
  val isPm: Boolean?,
  val repeatMode: RepeatMode = RepeatMode.NONE,
  val weekDaysMask: Int = 0,
  val customValue: Int = 1,
  val customUnit: RepeatUnit = RepeatUnit.DAY,
  val rawTranscript: String,
)

interface VoiceCommandParser {
  fun parse(rawTranscript: String, now: ZonedDateTime = ZonedDateTime.now()): ParsedVoiceReminder
}

/**
 * Focused Name + Time parser designed for Quick Voice Task:
 * Concrete format: "<Task Name> at <Hour[:Minute] AM/PM>" (e.g. "Drink water at 6:30 PM").
 * Preserves the task name verbatim without corrupting numbers or articles inside the name.
 */
class OfflineVoiceCommandParser : VoiceCommandParser {

  private val spokenHourWords = mapOf(
    "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6,
    "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "eleven" to 11, "twelve" to 12,
  )

  private val spokenMinuteWords = mapOf(
    "oh" to 0, "o" to 0,
    "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5,
    "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
    "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14, "fifteen" to 15,
    "sixteen" to 16, "seventeen" to 17, "eighteen" to 18, "nineteen" to 19,
    "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
  )

  override fun parse(rawTranscript: String, now: ZonedDateTime): ParsedVoiceReminder {
    val cleanedInput = normalizeAmPmMarkers(rawTranscript)

    var targetDate: LocalDate = now.toLocalDate()
    var hour12: Int? = null
    var minute: Int? = null
    var isPm: Boolean? = null
    var workingForTitle = cleanedInput

    // 1. Check for numeric time patterns:
    // - "at 6:30 pm", "6:30 pm", "at 6.30 pm", "at 6 30 pm", "at 8 am", "at 630 pm", "at 18:30", "at 7"
    val numericTimeRegex = Regex(
      """\b(?:at\s+)?(\d{1,4})(?:\s*[:.\s]\s*(\d{2}))?\s*(am|pm|o'?clock)?(?:\s+(?:in\s+the\s+)?(morning|afternoon|evening|night))?\b""",
      RegexOption.IGNORE_CASE,
    )

    // Pick the last strong time match in the sentence (usually at the end: "<Name> at <Time>")
    val matches = numericTimeRegex.findAll(cleanedInput).toList()
    val bestNumericMatch = matches.lastOrNull { m ->
      val rawNum = m.groupValues[1]
      val hasMinGroup = m.groupValues[2].isNotEmpty()
      val hasSuffix = m.groupValues[3].isNotEmpty() || m.groupValues[4].isNotEmpty()
      val hasAt = m.value.trimStart().startsWith("at", ignoreCase = true)
      val fusedValid = rawNum.length in 3..4 && (hasAt || hasSuffix)
      val singleValid = rawNum.length in 1..2 && (hasAt || hasMinGroup || hasSuffix)
      fusedValid || singleValid
    }

    if (bestNumericMatch != null) {
      val parsedTime = extractNumericTime(bestNumericMatch)
      if (parsedTime != null) {
        hour12 = parsedTime.first
        minute = parsedTime.second
        isPm = parsedTime.third
        workingForTitle = cleanedInput.removeRange(bestNumericMatch.range)
      }
    } else {
      // 2. Fallback: spoken number time at end, e.g. "at six thirty pm" or "eight am"
      val hourWordAlternation = spokenHourWords.keys.joinToString("|")
      val minWordAlternation = spokenMinuteWords.keys.joinToString("|")
      val spokenTimeRegex = Regex(
        """\b(?:at\s+)?($hourWordAlternation)(?:\s+($minWordAlternation)(?:\s+($minWordAlternation))?)?\s*(am|pm|o'?clock)?(?:\s+(?:in\s+the\s+)?(morning|afternoon|evening|night))?\b""",
        RegexOption.IGNORE_CASE,
      )
      val spokenMatch = spokenTimeRegex.findAll(cleanedInput).lastOrNull { m ->
        val hasAt = m.value.trimStart().startsWith("at", ignoreCase = true)
        val hasSuffix = m.groupValues[4].isNotEmpty() || m.groupValues[5].isNotEmpty()
        hasAt || hasSuffix
      }
      if (spokenMatch != null) {
        val hWord = spokenMatch.groupValues[1].lowercase()
        val mWord1 = spokenMatch.groupValues[2].lowercase()
        val mWord2 = spokenMatch.groupValues[3].lowercase()
        val amPmRaw = spokenMatch.groupValues[4].lowercase()
        val periodRaw = spokenMatch.groupValues[5].lowercase()

        val hVal = spokenHourWords[hWord]
        if (hVal != null) {
          val mVal = parseSpokenMinutes(mWord1, mWord2)
          if (mVal in 0..59) {
            hour12 = hVal
            minute = mVal
            isPm = resolveAmPm(amPmRaw, periodRaw)
            workingForTitle = cleanedInput.removeRange(spokenMatch.range)
          }
        }
      }
    }

    // Smart date: today if still ahead, tomorrow if already passed today
    val h12 = hour12
    val min = minute
    val pm = isPm
    if (h12 != null && min != null && pm != null) {
      val h24 = to24Hour(h12, pm)
      val candidateToday = now.withHour(h24).withMinute(min).withSecond(0).withNano(0)
      if (!candidateToday.isAfter(now)) {
        targetDate = targetDate.plusDays(1)
      }
    }

    val finalTitle = cleanTitle(workingForTitle)

    return ParsedVoiceReminder(
      title = finalTitle,
      date = targetDate,
      hour12 = hour12,
      minute = minute,
      isPm = isPm,
      rawTranscript = rawTranscript,
    )
  }

  private fun extractNumericTime(match: MatchResult): Triple<Int, Int, Boolean?>? {
    val numToken = match.groupValues[1]
    val minGroup = match.groupValues[2]
    val suffix = match.groupValues[3].lowercase()
    val period = match.groupValues[4].lowercase()

    val rawHour: Int
    val rawMin: Int
    if (minGroup.isNotEmpty()) {
      rawHour = numToken.toIntOrNull() ?: return null
      rawMin = minGroup.toIntOrNull() ?: return null
    } else if (numToken.length == 3) {
      rawHour = numToken.substring(0, 1).toIntOrNull() ?: return null
      rawMin = numToken.substring(1, 3).toIntOrNull() ?: return null
    } else if (numToken.length == 4) {
      rawHour = numToken.substring(0, 2).toIntOrNull() ?: return null
      rawMin = numToken.substring(2, 4).toIntOrNull() ?: return null
    } else {
      rawHour = numToken.toIntOrNull() ?: return null
      rawMin = 0
    }

    if (rawHour !in 0..23 || rawMin !in 0..59) return null

    return when {
      rawHour == 0 -> Triple(12, rawMin, false)
      rawHour in 13..23 -> Triple(rawHour - 12, rawMin, true)
      else -> Triple(rawHour, rawMin, resolveAmPm(suffix, period))
    }
  }

  private fun parseSpokenMinutes(m1: String, m2: String): Int {
    if (m1.isEmpty()) return 0
    val v1 = spokenMinuteWords[m1] ?: return -1
    if (m2.isEmpty()) return v1
    val v2 = spokenMinuteWords[m2] ?: return -1
    return if (v1 >= 20 && v2 in 1..9) v1 + v2 else if (v1 == 0 && v2 in 1..9) v2 else -1
  }

  private fun resolveAmPm(suffix: String, period: String): Boolean? {
    return when {
      suffix.startsWith("p") -> true
      suffix.startsWith("a") -> false
      period == "morning" -> false
      period == "afternoon" || period == "evening" || period == "night" -> true
      else -> null
    }
  }

  private fun normalizeAmPmMarkers(input: String): String {
    return input.trim()
      .replace(Regex("""\bp\s*\.?\s*m\.?(?!\w)""", RegexOption.IGNORE_CASE), "pm")
      .replace(Regex("""\ba\s*\.?\s*m\.?(?!\w)""", RegexOption.IGNORE_CASE), "am")
      .replace(Regex("""\s+"""), " ")
      .trim()
  }

  private fun cleanTitle(raw: String): String {
    var s = raw.replace(Regex("""\s+"""), " ").trim()
    val leading = Regex(
      """^(?:remind me to|remind me|set a reminder to|set a reminder for|set a reminder|set reminder|add task|add reminder|named|called)\s+""",
      RegexOption.IGNORE_CASE,
    )
    s = leading.replaceFirst(s, "").trim()
    val trailing = Regex("""[\s,]+(?:at|by|for|on)$""", RegexOption.IGNORE_CASE)
    s = trailing.replace(s, "").trim().trim(',', '.', ';', ':').trim()
    return s.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
  }

  companion object {
    fun to24Hour(hour12: Int, isPm: Boolean): Int {
      val h = hour12.coerceIn(1, 12)
      return when {
        h == 12 && !isPm -> 0
        h == 12 && isPm -> 12
        isPm -> h + 12
        else -> h
      }
    }
  }
}
