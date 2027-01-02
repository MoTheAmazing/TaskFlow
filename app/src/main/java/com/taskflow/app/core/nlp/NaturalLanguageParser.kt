package com.taskflow.app.core.nlp

import com.taskflow.app.core.data.MAX_REPEAT_INTERVAL
import com.taskflow.app.core.data.MIN_REPEAT_INTERVAL
import com.taskflow.app.core.data.RepeatFrequency
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.DateTimeException
import java.util.Locale

data class ParsedTask(
    val title: String,
    val dueAt: LocalDateTime?,
    val recognizedDate: Boolean,
    val recognizedTime: Boolean,
    /** Ranges in the original input that were consumed as date/time/repeat phrases. */
    val matchedRanges: List<IntRange> = emptyList(),
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val repeatInterval: Int = 1,
)

class NaturalLanguageParser(
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    fun parse(input: String): ParsedTask {
        val now = LocalDateTime.now(clock)
        val source = input.trim()
        if (source.isEmpty()) return ParsedTask("", null, false, false)

        var remainder = source
        // Maps each index in [remainder] back to its index in the original
        // input, so consumed phrases can be reported as original ranges
        // even after earlier phrases have been removed from [remainder].
        val leadingTrim = input.length - input.trimStart().length
        val indexMap = source.indices.map { it + leadingTrim }.toMutableList()
        val matchedRanges = mutableListOf<IntRange>()
        fun consume(range: IntRange) {
            matchedRanges += indexMap[range.first]..indexMap[range.last]
            repeat(range.count()) { indexMap.removeAt(range.first) }
            remainder = remainder.removeRange(range)
        }
        var date: LocalDate? = null
        var time: LocalTime? = null
        var dateRecognized = false
        var timeRecognized = false
        var repeatFrequency = RepeatFrequency.NONE
        var repeatInterval = 1
        var repeatAnchorDate: LocalDate? = null

        val repeatMatch = repeatPattern.find(remainder)
        if (repeatMatch != null) {
            val parsedRepeat = parseRepeat(repeatMatch.value, now.toLocalDate())
            if (parsedRepeat != null) {
                repeatFrequency = parsedRepeat.frequency
                repeatInterval = parsedRepeat.interval
                repeatAnchorDate = parsedRepeat.anchorDate
                consume(repeatMatch.range)
            }
        }

        val timeMatch = timePattern.find(remainder)
        if (timeMatch != null) {
            val parsedTime = parseTime(timeMatch.value)
            if (parsedTime != null) {
                time = parsedTime
                timeRecognized = true
                consume(timeMatch.range)
            }
        }
        val informalTimeMatch = informalTimePattern.find(remainder)
        if (time == null && informalTimeMatch != null) {
            time = when (informalTimeMatch.value.lowercase(Locale.ROOT)) {
                "this afternoon" -> LocalTime.of(15, 0)
                "this evening" -> LocalTime.of(18, 0)
                "tonight" -> LocalTime.of(20, 0)
                else -> null
            }
            if (time != null) {
                timeRecognized = true
                consume(informalTimeMatch.range)
            }
        }

        val phraseMatch = datePhrasePattern.find(remainder)
        if (phraseMatch != null) {
            date = resolveDatePhrase(phraseMatch.value.lowercase(Locale.ROOT), now.toLocalDate())
            if (date != null) {
                dateRecognized = true
                consume(phraseMatch.range)
            }
        }

        if (!dateRecognized) {
            val weekdayMatch = weekdayPattern.find(remainder)
            if (weekdayMatch != null) {
                date = resolveDatePhrase(weekdayMatch.value.lowercase(Locale.ROOT), now.toLocalDate())
                if (date != null) {
                    dateRecognized = true
                    consume(weekdayMatch.range)
                }
            }
        }

        if (!dateRecognized) {
            val explicitMatch = explicitDatePattern.find(remainder)
            if (explicitMatch != null) {
                date = parseExplicitDate(explicitMatch.value, now.toLocalDate())
                if (date != null) {
                    dateRecognized = true
                    consume(explicitMatch.range)
                }
            }
        }

        if (!dateRecognized) {
            val relativeMatch = relativeDatePattern.find(remainder)
            if (relativeMatch != null) {
                date = resolveRelativeDate(relativeMatch.value.lowercase(Locale.ROOT), now.toLocalDate())
                if (date != null) {
                    dateRecognized = true
                    consume(relativeMatch.range)
                }
            }
        }

        if (!dateRecognized && repeatFrequency != RepeatFrequency.NONE) {
            date = repeatAnchorDate ?: now.toLocalDate()
            dateRecognized = true
        }

        if (!dateRecognized && timeRecognized) {
            date = now.toLocalDate()
            dateRecognized = true
        }
        val dueAt = date?.let { LocalDateTime.of(it, time ?: LocalTime.MIDNIGHT) }
        if (dueAt != null && timeRecognized && dueAt.isBefore(now.minusMinutes(1))) {
            return ParsedTask(source, null, false, false)
        }
        if (dueAt != null && !timeRecognized && dueAt.toLocalDate().isBefore(now.toLocalDate())) {
            return ParsedTask(source, null, false, false)
        }

        // Only strip a dangling "at" left behind by a consumed time/date
        // phrase ("Meet at 5pm" -> "Meet"); a real "at" inside the title
        // ("Meet at the park tomorrow") must survive.
        val title = remainder
            .replace(trailingAtPattern, " ")
            .replace(leadingAtPattern, " ")
            .replace(whitespacePattern, " ")
            .trim(' ', ',', '.', '-', '—')
            .replace(whitespacePattern, " ")
            .trim()

        return ParsedTask(
            title = title,
            dueAt = dueAt,
            recognizedDate = dateRecognized || (timeRecognized && dueAt != null),
            recognizedTime = timeRecognized && dueAt != null,
            matchedRanges = if (dueAt != null) matchedRanges.sortedBy { it.first } else emptyList(),
            repeatFrequency = if (dueAt != null) repeatFrequency else RepeatFrequency.NONE,
            repeatInterval = if (dueAt != null) repeatInterval else 1,
        )
    }

    private fun parseTime(value: String): LocalTime? {
        val normalized = value.lowercase(Locale.ROOT).replace(".", "")
        val meridiemMatch = meridiemPattern.matchEntire(normalized)
        if (meridiemMatch != null) {
            val hour = meridiemMatch.groupValues[1].toIntOrNull() ?: return null
            val minute = meridiemMatch.groupValues[2].takeIf(String::isNotEmpty)?.toIntOrNull() ?: 0
            val meridiem = meridiemMatch.groupValues[3]
            if (hour !in 1..12 || minute !in 0..59) return null
            return LocalTime.of((hour % 12) + if (meridiem == "pm") 12 else 0, minute)
        }

        val twentyFourHourMatch = twentyFourHourPattern.matchEntire(normalized) ?: return null
        val hour = twentyFourHourMatch.groupValues[1].toIntOrNull() ?: return null
        val minute = twentyFourHourMatch.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return LocalTime.of(hour, minute)
    }

    private fun resolveDatePhrase(phrase: String, today: LocalDate): LocalDate? {
        val normalized = phrase.replace(whitespacePattern, " ").trim()
        when (normalized) {
            "today" -> return today
            "tomorrow", "tmr", "tmw" -> return today.plusDays(1)
            "day after tomorrow" -> return today.plusDays(2)
            "tonight", "this evening", "this afternoon" -> return today
            "next week" -> return today.plusWeeks(1)
            "next month" -> return today.plusMonths(1)
        }

        val nextWeekday = nextWeekdayPattern.matchEntire(normalized)
        if (nextWeekday != null) {
            val target = weekday(nextWeekday.groupValues[1]) ?: return null
            val daysAhead = ((target.value - today.dayOfWeek.value + 7) % 7).let {
                if (it == 0) 7 else it
            }
            return today.plusDays(daysAhead.toLong())
        }

        val weekdayMatch = weekdayPattern.matchEntire(normalized) ?: return null
        val target = weekday(weekdayMatch.groupValues[1]) ?: return null
        val daysAhead = (target.value - today.dayOfWeek.value + 7) % 7
        return today.plusDays(daysAhead.toLong())
    }

    private fun resolveRelativeDate(phrase: String, today: LocalDate): LocalDate? {
        val inDays = relativeDatePattern.matchEntire(phrase) ?: return null
        val rawCount = inDays.groupValues[1].lowercase(Locale.ROOT)
        val count = when (rawCount) {
            "a", "one" -> 1L
            else -> rawCount.toLongOrNull()
        } ?: return null
        if (count !in 1..3650) return null
        return when (inDays.groupValues[2].lowercase(Locale.ROOT)) {
            "day", "days" -> today.plusDays(count)
            "week", "weeks" -> today.plusWeeks(count)
            "month", "months" -> today.plusMonths(count)
            else -> null
        }
    }

    private fun parseExplicitDate(value: String, today: LocalDate): LocalDate? {
        val match = explicitDatePattern.matchEntire(value.lowercase(Locale.ROOT)) ?: return null
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val month = monthNumber(match.groupValues[2]) ?: return null
        val suppliedYear = match.groupValues[3].takeIf(String::isNotEmpty)?.toIntOrNull()
        val year = suppliedYear ?: today.year
        val parsed = try {
            LocalDate.of(year, month, day)
        } catch (_: DateTimeException) {
            return null
        }
        if (suppliedYear != null) return parsed.takeIf { !it.isBefore(today) }
        return if (parsed.isBefore(today)) parsed.plusYears(1) else parsed
    }

    private fun weekday(value: String): DayOfWeek? = when (value.lowercase(Locale.ROOT)) {
        "mon", "monday" -> DayOfWeek.MONDAY
        "tue", "tues", "tuesday" -> DayOfWeek.TUESDAY
        "wed", "wednesday" -> DayOfWeek.WEDNESDAY
        "thu", "thur", "thurs", "thursday" -> DayOfWeek.THURSDAY
        "fri", "friday" -> DayOfWeek.FRIDAY
        "sat", "saturday" -> DayOfWeek.SATURDAY
        "sun", "sunday" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun monthNumber(value: String): Int? =
        monthNames[value.lowercase(Locale.ROOT).take(3)]

    private data class ParsedRepeat(
        val frequency: RepeatFrequency,
        val interval: Int,
        val anchorDate: LocalDate? = null,
    )

    private fun parseRepeat(value: String, today: LocalDate): ParsedRepeat? {
        val normalized = value.lowercase(Locale.ROOT).replace(whitespacePattern, " ").trim()
        when (normalized) {
            "daily", "every day" -> return ParsedRepeat(RepeatFrequency.DAILY, 1)
            "weekly", "every week" -> return ParsedRepeat(RepeatFrequency.WEEKLY, 1)
            "monthly", "every month" -> return ParsedRepeat(RepeatFrequency.MONTHLY, 1)
            "yearly", "every year" -> return ParsedRepeat(RepeatFrequency.YEARLY, 1)
        }
        val everyIntervalMatch = everyIntervalPattern.matchEntire(normalized)
        if (everyIntervalMatch != null) {
            val interval = everyIntervalMatch.groupValues[1].toIntOrNull() ?: return null
            if (interval !in MIN_REPEAT_INTERVAL..MAX_REPEAT_INTERVAL) return null
            val frequency = when (everyIntervalMatch.groupValues[2]) {
                "day", "days" -> RepeatFrequency.DAILY
                "week", "weeks" -> RepeatFrequency.WEEKLY
                "month", "months" -> RepeatFrequency.MONTHLY
                "year", "years" -> RepeatFrequency.YEARLY
                else -> return null
            }
            return ParsedRepeat(frequency, interval)
        }
        val everyWeekdayMatch = everyWeekdayPattern.matchEntire(normalized)
        if (everyWeekdayMatch != null) {
            val target = weekday(everyWeekdayMatch.groupValues[1]) ?: return null
            val daysAhead = (target.value - today.dayOfWeek.value + 7) % 7
            return ParsedRepeat(
                frequency = RepeatFrequency.WEEKLY,
                interval = 1,
                anchorDate = today.plusDays(daysAhead.toLong()),
            )
        }
        return null
    }

    companion object {
        private val whitespacePattern = Regex("\\s+")
        private val trailingAtPattern = Regex("(?i)\\s+at\\s*$")
        private val leadingAtPattern = Regex("(?i)^\\s*at\\s+")
        private val repeatPattern = Regex(
            "(?i)\\b(?:every\\s+(?:\\d{1,3}\\s+(?:days?|weeks?|months?|years?)|day|week|month|year|monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)|daily|weekly|monthly|yearly)\\b",
        )
        private val everyIntervalPattern = Regex("^every (\\d{1,3}) (days?|weeks?|months?|years?)$")
        private val everyWeekdayPattern = Regex(
            "^every (monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)$",
        )
        private val timePattern = Regex(
            "(?i)(?<![\\w:])(?:[01]?\\d|2[0-3]):[0-5]\\d(?!\\d)|(?<!\\w)(?:1[0-2]|0?[1-9])(?::[0-5]\\d)?\\s*[ap]m\\b"
        )
        private val informalTimePattern = Regex("(?i)\\bthis\\s+(?:afternoon|evening)|\\btonight\\b")
        private val meridiemPattern = Regex("^(\\d{1,2})(?::(\\d{2}))?\\s*([ap]m)$")
        private val twentyFourHourPattern = Regex("^(\\d{1,2}):(\\d{2})$")
        private val datePhrasePattern = Regex(
            "(?i)\\b(?:next\\s+(?:week|month|monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)|day\\s+after\\s+tomorrow|this\\s+(?:afternoon|evening)|today|tomorrow|tmr|tmw|tonight|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b"
        )
        private val relativeDatePattern = Regex("(?i)\\bin\\s+(a|one|\\d{1,4})\\s+(days?|weeks?|months?)\\b")
        private val weekdayPattern = Regex("(?i)\\b(monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)\\b")
        private val nextWeekdayPattern = Regex("(?i)\\bnext\\s+(monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thur|thu|friday|fri|saturday|sat|sunday|sun)\\b")
        private val explicitDatePattern = Regex(
            "(?i)\\b(\\d{1,2})\\s+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)(?:\\s+(\\d{4}))?\\b"
        )
        private val monthNames = mapOf(
            "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
            "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
        )
    }
}
