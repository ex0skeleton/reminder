package com.ex0skeleton.remwiz.domain

import com.ex0skeleton.remwiz.data.model.RepeatMode
import com.ex0skeleton.remwiz.data.model.RepeatUnit
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

data class ParsedVoiceReminder(
  val title: String,
  val date: LocalDate,
  val hour12: Int?,
  val minute: Int?,
  val isPm: Boolean?,
  val repeatMode: RepeatMode,
  val weekDaysMask: Int,
  val customValue: Int,
  val customUnit: RepeatUnit,
  val rawTranscript: String,
)

interface VoiceCommandParser {
  fun parse(rawTranscript: String, now: ZonedDateTime = ZonedDateTime.now()): ParsedVoiceReminder
}

/**
 * Offline, free-form, self-correction-aware Kotlin command parser.
 * Splits rambling speech into sequential clauses so later corrections ("no no", "wait",
 * "actually", "sorry", "i mean") cleanly override earlier repeat/time/date/title statements.
 */
class OfflineVoiceCommandParser : VoiceCommandParser {

  private val wordNumbers = mapOf(
    "zero" to 0, "one" to 1, "a" to 1, "an" to 1, "two" to 2, "three" to 3, "four" to 4,
    "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
    "eleven" to 11, "twelve" to 12, "thirteen" to 13, "fourteen" to 14, "fifteen" to 15,
    "sixteen" to 16, "seventeen" to 17, "eighteen" to 18, "nineteen" to 19, "twenty" to 20,
    "thirty" to 30, "forty" to 40, "forty-five" to 45, "fifty" to 50, "sixty" to 60,
    "half" to 30,
  )

  private val weekdayAliases = listOf(
    DayOfWeek.MONDAY to listOf("monday", "mon", "mondays"),
    DayOfWeek.TUESDAY to listOf("tuesday", "tue", "tues", "tuesdays"),
    DayOfWeek.WEDNESDAY to listOf("wednesday", "wed", "weds", "wednesdays"),
    DayOfWeek.THURSDAY to listOf("thursday", "thu", "thur", "thurs", "thursdays"),
    DayOfWeek.FRIDAY to listOf("friday", "fri", "fridays"),
    DayOfWeek.SATURDAY to listOf("saturday", "sat", "saturdays"),
    DayOfWeek.SUNDAY to listOf("sunday", "sun", "sundays"),
  )

  private val correctionSplitter = Regex(
    """(?:,\s*|\b(?:no[,\s]+no|no\s+wait|actually|sorry|i\s+mean|scratch\s+that|cancel\s+that|wait)\b[,\s]*)""",
    RegexOption.IGNORE_CASE,
  )

  override fun parse(rawTranscript: String, now: ZonedDateTime): ParsedVoiceReminder {
    val normalized = normalizeSpeech(rawTranscript)
    val clauses = normalized.split(correctionSplitter).map { it.trim() }.filter { it.isNotBlank() }

    var repeatMode = RepeatMode.NONE
    var weekDaysMask = 0
    var customValue = 1
    var customUnit = RepeatUnit.DAY

    var targetDate: LocalDate = now.toLocalDate()
    var hasExplicitDate = false
    var hour12: Int? = null
    var minute: Int? = null
    var isPm: Boolean? = null
    var periodHintPm: Boolean? = null

    var explicitNamedTitle: String? = null
    val residualTitleFragments = mutableListOf<String>()

    for (rawClause in clauses) {
      var working = rawClause

      // Detect explicit naming phrase in this clause: "named Drink water", "called Pay rent"
      val namedRegex = Regex(
        """\b(?:named|called|titled)\s+(.+)$""",
        RegexOption.IGNORE_CASE,
      )
      namedRegex.find(working)?.let { m ->
        val extracted = cleanTaskTitle(stripTimeAndRepeatTokens(m.groupValues[1]))
        if (extracted.isNotBlank()) {
          explicitNamedTitle = extracted
        }
        working = working.removeRange(m.range).trim()
      }

      // 1. Relative offset: "in X minutes/hours/days"
      val relativeRegex = Regex(
        """\bin\s+(\d+)\s+(minutes?|mins?|hours?|hrs?|days?|weeks?|wks?)\b""",
        RegexOption.IGNORE_CASE,
      )
      relativeRegex.find(working)?.let { match ->
        val amount = match.groupValues[1].toLongOrNull() ?: 1L
        val unitRaw = match.groupValues[2].lowercase()
        val shifted = when {
          unitRaw.startsWith("min") -> now.plusMinutes(amount)
          unitRaw.startsWith("h") -> now.plusHours(amount)
          unitRaw.startsWith("d") -> now.plusDays(amount)
          unitRaw.startsWith("w") -> now.plusWeeks(amount)
          else -> now
        }
        targetDate = shifted.toLocalDate()
        hasExplicitDate = true
        val h24 = shifted.hour
        isPm = h24 >= 12
        hour12 = when {
          h24 == 0 -> 12
          h24 > 12 -> h24 - 12
          else -> h24
        }
        minute = shifted.minute
        working = working.removeRange(match.range)
      }

      // 2. Custom repeat in this clause (later clauses overwrite earlier repeat specs!)
      var clauseMatchedRepeat = false
      val everyCustomRegex = Regex(
        """\b(?:it\s+will\s+(?:be\s+)?repeat(?:ed)?\s+)?every\s+(?:(\d+)\s+)?(minutes?|mins?|hours?|hrs?|days?|weeks?|wks?|months?|mos?|years?|yrs?)\b""",
        RegexOption.IGNORE_CASE,
      )
      everyCustomRegex.find(working)?.let { match ->
        val qty = match.groupValues[1].toIntOrNull() ?: 1
        val unitWord = match.groupValues[2].lowercase()
        customValue = qty.coerceAtLeast(1)
        customUnit = when {
          unitWord.startsWith("min") -> RepeatUnit.MINUTE
          unitWord.startsWith("h") -> RepeatUnit.HOUR
          unitWord.startsWith("d") -> RepeatUnit.DAY
          unitWord.startsWith("w") -> RepeatUnit.WEEK
          unitWord.startsWith("mo") -> RepeatUnit.MONTH
          else -> RepeatUnit.YEAR
        }
        repeatMode = RepeatMode.CUSTOM_INTERVAL
        weekDaysMask = 0
        clauseMatchedRepeat = true
        working = working.removeRange(match.range)
      }

      if (!clauseMatchedRepeat) {
        val singleWordRepeat = mapOf(
          "hourly" to RepeatUnit.HOUR,
          "daily" to RepeatUnit.DAY,
          "everyday" to RepeatUnit.DAY,
          "weekly" to RepeatUnit.WEEK,
          "monthly" to RepeatUnit.MONTH,
          "yearly" to RepeatUnit.YEAR,
          "annually" to RepeatUnit.YEAR,
        )
        for ((kw, unit) in singleWordRepeat) {
          val kwRegex = Regex("""\b$kw\b""", RegexOption.IGNORE_CASE)
          if (kwRegex.containsMatchIn(working)) {
            repeatMode = RepeatMode.CUSTOM_INTERVAL
            customValue = 1
            customUnit = unit
            weekDaysMask = 0
            clauseMatchedRepeat = true
            working = kwRegex.replace(working, " ")
            break
          }
        }
      }

      // 3. Weekdays in this clause
      val matchedDays = mutableListOf<DayOfWeek>()
      val repeatCueInClause = Regex(
        """\b(?:every|repeat(?:ed|ing)?|weekdays|weekends?)\b""",
        RegexOption.IGNORE_CASE,
      ).containsMatchIn(working)

      if (Regex("""\bweekdays\b""", RegexOption.IGNORE_CASE).containsMatchIn(working)) {
        matchedDays.addAll(
          listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
          )
        )
        working = Regex("""\b(?:on\s+|in\s+|every\s+)?weekdays\b""", RegexOption.IGNORE_CASE)
          .replace(working, " ")
      }
      if (Regex("""\bweekends?\b""", RegexOption.IGNORE_CASE).containsMatchIn(working)) {
        matchedDays.addAll(listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))
        working = Regex("""\b(?:on\s+|in\s+|every\s+)?weekends?\b""", RegexOption.IGNORE_CASE)
          .replace(working, " ")
      }
      for ((day, aliases) in weekdayAliases) {
        val aliasPattern = aliases.joinToString("|")
        val dayRegex = Regex("""\b(?:(?:on|in|every|and)\s+)*($aliasPattern)\b""", RegexOption.IGNORE_CASE)
        if (dayRegex.containsMatchIn(working)) {
          matchedDays.add(day)
          working = dayRegex.replace(working, " ")
        }
      }

      if (matchedDays.isNotEmpty() && !clauseMatchedRepeat) {
        val distinctDays = matchedDays.distinct()
        if (repeatCueInClause || distinctDays.size > 1 || repeatMode == RepeatMode.WEEKLY_DAYS) {
          // If this is a new repeat clause following an earlier clause, replace the mask cleanly
          var nextMask = weekDaysMask
          if (repeatCueInClause) {
            nextMask = 0
          }
          distinctDays.forEach { nextMask = nextMask or RecurrenceEngine.dayBit(it) }
          weekDaysMask = nextMask
          repeatMode = RepeatMode.WEEKLY_DAYS
          var probe = now.toLocalDate()
          for (i in 0..7) {
            if (RecurrenceEngine.isDaySelected(weekDaysMask, probe.dayOfWeek)) {
              targetDate = probe
              hasExplicitDate = true
              break
            }
            probe = probe.plusDays(1)
          }
        } else {
          targetDate = now.toLocalDate().with(TemporalAdjusters.nextOrSame(distinctDays.first()))
          hasExplicitDate = true
        }
      }

      // 4. Relative dates
      val dayAfterRegex = Regex("""\b(?:day\s+after\s+tomorrow|overmorrow)\b""", RegexOption.IGNORE_CASE)
      if (dayAfterRegex.containsMatchIn(working)) {
        targetDate = now.toLocalDate().plusDays(2)
        hasExplicitDate = true
        working = dayAfterRegex.replace(working, " ")
      }
      val tomorrowRegex = Regex("""\b(?:tomorrow|tmrw|2mrw)\b""", RegexOption.IGNORE_CASE)
      if (tomorrowRegex.containsMatchIn(working)) {
        targetDate = now.toLocalDate().plusDays(1)
        hasExplicitDate = true
        working = tomorrowRegex.replace(working, " ")
      }
      val todayRegex = Regex("""\b(?:today|tonight)\b""", RegexOption.IGNORE_CASE)
      todayRegex.find(working)?.let {
        if (it.value.equals("tonight", ignoreCase = true)) {
          periodHintPm = true
        }
        targetDate = now.toLocalDate()
        hasExplicitDate = true
        working = working.removeRange(it.range)
      }

      val periodHints = listOf(
        Regex("""\b(?:in\s+the\s+)?morning\b""", RegexOption.IGNORE_CASE) to false,
        Regex("""\b(?:in\s+the\s+)?afternoon\b""", RegexOption.IGNORE_CASE) to true,
        Regex("""\b(?:in\s+the\s+)?evening\b""", RegexOption.IGNORE_CASE) to true,
        Regex("""\bat\s+night\b""", RegexOption.IGNORE_CASE) to true,
      )
      for ((regex, pmFlag) in periodHints) {
        if (regex.containsMatchIn(working)) {
          periodHintPm = pmFlag
          working = regex.replace(working, " ")
        }
      }

      // 5. Clock time in this clause (later clauses overwrite earlier time specs!)
      val timeRegex = Regex(
        """\b(?:at\s+)?(\d{1,2})(?:\s*[:.\s]\s*(\d{2}))?\s*(a\.?m\.?|p\.?m\.?|o'?clock)?\b""",
        RegexOption.IGNORE_CASE,
      )
      val candidates = timeRegex.findAll(working).toList()
      val chosen = candidates.lastOrNull { match ->
        val full = match.value
        val hasAt = full.trimStart().startsWith("at", ignoreCase = true)
        val hasColonOrMin = match.groupValues[2].isNotEmpty()
        val hasAmPmOrOclock = match.groupValues[3].isNotEmpty()
        val hVal = match.groupValues[1].toIntOrNull() ?: -1
        (hasAt || hasColonOrMin || hasAmPmOrOclock) && hVal in 0..23
      }
      chosen?.let { match ->
        val rawHour = match.groupValues[1].toInt()
        val rawMin = match.groupValues[2].toIntOrNull() ?: 0
        val suffix = match.groupValues[3].lowercase().replace(".", "")
        if (rawMin in 0..59) {
          minute = rawMin
          when {
            rawHour == 0 -> {
              hour12 = 12
              isPm = false
            }
            rawHour in 13..23 -> {
              hour12 = rawHour - 12
              isPm = true
            }
            else -> {
              hour12 = rawHour
              isPm = when {
                suffix.startsWith("p") -> true
                suffix.startsWith("a") -> false
                else -> periodHintPm
              }
            }
          }
          working = working.removeRange(match.range)
        }
      }

      val residual = cleanTaskTitle(working)
      if (residual.isNotBlank()) {
        residualTitleFragments += residual
      }
    }

    val h12 = hour12
    val min = minute
    val pm = isPm
    if (!hasExplicitDate && h12 != null && min != null && pm != null) {
      val h24 = to24Hour(h12, pm)
      val candidateToday = now.withHour(h24).withMinute(min).withSecond(0).withNano(0)
      if (!candidateToday.isAfter(now)) {
        targetDate = targetDate.plusDays(1)
      }
    }

    val finalTitle = explicitNamedTitle?.takeIf { it.isNotBlank() }
      ?: cleanTaskTitle(residualTitleFragments.joinToString(" "))

    return ParsedVoiceReminder(
      title = finalTitle,
      date = targetDate,
      hour12 = hour12,
      minute = minute,
      isPm = isPm,
      repeatMode = repeatMode,
      weekDaysMask = weekDaysMask,
      customValue = customValue,
      customUnit = customUnit,
      rawTranscript = rawTranscript,
    )
  }

  private fun stripTimeAndRepeatTokens(input: String): String {
    var s = input
    s = s.replace(Regex("""\b(?:it\s+will\s+(?:be\s+)?repeat(?:ed)?|repeat(?:ed|ing)?\s+every)\b.*$""", RegexOption.IGNORE_CASE), "")
    s = s.replace(Regex("""\b(?:at\s+)?\d{1,2}(?:\s*[:.]\s*\d{2})?\s*(?:am|pm)\b""", RegexOption.IGNORE_CASE), "")
    return s
  }

  private fun normalizeSpeech(input: String): String {
    var text = " " + input.trim() + " "
    text = text.replace("p.m.", "pm", ignoreCase = true)
      .replace("a.m.", "am", ignoreCase = true)
      .replace("p. m.", "pm", ignoreCase = true)
      .replace("a. m.", "am", ignoreCase = true)
      .replace(Regex("""\b(?:u+m+|u+h+|e+r+|h+m+|a+h+)\b""", RegexOption.IGNORE_CASE), " ")
      .replace(Regex("""\bevery\s+day\b""", RegexOption.IGNORE_CASE), "everyday")
      .replace(Regex("""\bhalf\s+an\s+hour\b""", RegexOption.IGNORE_CASE), "30 minutes")
      .replace(Regex("""\bquarter\s+(?:of\s+an\s+)?hour\b""", RegexOption.IGNORE_CASE), "15 minutes")

    for ((word, num) in wordNumbers) {
      text = text.replace(Regex("""\b$word\b""", RegexOption.IGNORE_CASE), num.toString())
    }
    text = text.replace(Regex("""\bat\s+for\b""", RegexOption.IGNORE_CASE), "at 4")
      .replace(Regex("""\bfor\s+(pm|am|o'?clock)\b""", RegexOption.IGNORE_CASE)) { "4 ${it.groupValues[1]}" }
      .replace(Regex("""\b(?:to|too)\s+(pm|am|o'?clock)\b""", RegexOption.IGNORE_CASE)) { "2 ${it.groupValues[1]}" }
      .replace(Regex("""\btree\s+(pm|am|minutes?|hours?|days?)\b""", RegexOption.IGNORE_CASE)) { "3 ${it.groupValues[1]}" }

    return text.replace(Regex("""\s+"""), " ").trim()
  }

  private fun cleanTaskTitle(raw: String): String {
    var s = raw.replace(Regex("""\s+"""), " ").trim()
    val phraseRemovals = listOf(
      Regex("""\bit\s+will\s+(?:be\s+)?repeat(?:ed)?(?:\s+in|\s+on)?\b""", RegexOption.IGNORE_CASE),
      Regex("""\bwill\s+repeat\b""", RegexOption.IGNORE_CASE),
      Regex("""\bthen\s+repeat\b""", RegexOption.IGNORE_CASE),
    )
    for (r in phraseRemovals) {
      s = r.replace(s, " ").replace(Regex("""\s+"""), " ").trim()
    }

    val leadingFillers = listOf(
      Regex("""^(?:hey|ok|okay|hi|hello|please|remwiz|so|well)\b[\s,]*""", RegexOption.IGNORE_CASE),
      Regex("""^(?:can you|could you|please)\s+""", RegexOption.IGNORE_CASE),
      Regex("""^(?:remind me to|remind me|set a reminder to|set a reminder for|set a reminder|set reminder to|set reminder|set an alarm to|set an alarm for|set alarm for|add a task to|add task to|add reminder to|named|called|titled)\s*""", RegexOption.IGNORE_CASE),
      Regex("""^(?:to|for|at|on|in|every|and)\s+""", RegexOption.IGNORE_CASE),
    )
    var changed = true
    while (changed) {
      changed = false
      for (regex in leadingFillers) {
        val next = regex.replaceFirst(s, "").trim()
        if (next != s) {
          s = next
          changed = true
        }
      }
    }
    val trailingFillers = Regex("""[\s,]+(?:please|every|at|on|in|for|to|and|it|will|be|repeated|repeat)$""", RegexOption.IGNORE_CASE)
    var trailChanged = true
    while (trailChanged) {
      val next = trailingFillers.replace(s, "").trim().trim(',', '.', ';', ':')
      trailChanged = next != s
      s = next
    }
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
