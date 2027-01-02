package com.taskflow.app.core.nlp

import com.taskflow.app.core.data.RepeatFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class NaturalLanguageParserTest {
    private val zone = ZoneId.of("Pacific/Auckland")
    private val parser = NaturalLanguageParser(
        Clock.fixed(Instant.parse("2026-11-30T00:00:00Z"), zone),
    )

    @Test
    fun parsesAbbreviatedWeekdayAndMeridiemTime() {
        val result = parser.parse("Revise mechanics tue 5pm")

        assertEquals("Revise mechanics", result.title)
        assertEquals(LocalDateTime.of(2026, 12, 1, 17, 0), result.dueAt)
        assertTrue(result.recognizedDate)
        assertTrue(result.recognizedTime)
    }

    @Test
    fun parsesWeekdayVariantsAndNextWeekdayStrictlyAhead() {
        assertEquals(LocalDateTime.of(2026, 12, 4, 0, 0), parser.parse("Read notes fri").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 3, 0, 0), parser.parse("Read notes thurs").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 3, 0, 0), parser.parse("Physics thur").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 7, 0, 0), parser.parse("Study calc next mon").dueAt)
    }

    @Test
    fun parsesRelativeDatesAndTomorrowAliases() {
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), parser.parse("Call teacher tmr").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 2, 14, 30), parser.parse("Finish in 2 days 14:30").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 7, 0, 0), parser.parse("Submit report in a week").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 14, 0, 0), parser.parse("Review in 2 weeks").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 30, 0, 0), parser.parse("Plan in a month").dueAt)
        assertEquals(LocalDateTime.of(2027, 1, 30, 0, 0), parser.parse("Plan in 2 months").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 30, 0, 0), parser.parse("Plan next month").dueAt)
        assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), parser.parse("Call the day after tomorrow").dueAt)
    }

    @Test
    fun parsesTwentyFourHourAndExplicitMonthDate() {
        assertEquals(LocalDateTime.of(2026, 11, 30, 14, 30), parser.parse("Meeting today 14:30").dueAt)
        assertEquals(LocalDateTime.of(2027, 11, 25, 0, 0), parser.parse("Submit essay 25 Nov").dueAt)
    }

    @Test
    fun doesNotInventDateForAmbiguousOrInvalidExpressions() {
        assertNull(parser.parse("Do the work at 25").dueAt)
        assertNull(parser.parse("Task 31 Feb").dueAt)
        assertFalse(parser.parse("Task at 25").recognizedDate)
    }

    @Test
    fun mapsTimeOfDayPhrasesToExplicitTimes() {
        assertEquals(LocalDateTime.of(2026, 11, 30, 20, 0), parser.parse("Read tonight").dueAt)
        assertEquals(LocalDateTime.of(2026, 11, 30, 18, 0), parser.parse("Read this evening").dueAt)
        assertEquals(LocalDateTime.of(2026, 11, 30, 15, 0), parser.parse("Review this afternoon").dueAt)
    }

    @Test
    fun dateOnlyInputDoesNotInventATime() {
        val result = parser.parse("Maths homework wed")

        assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), result.dueAt)
        assertFalse(result.recognizedTime)
    }

    @Test
    fun reportsMatchedRangesInOriginalInput() {
        val input = "Revise mechanics tue 5pm"
        val result = parser.parse(input)
        assertEquals(
            listOf("tue", "5pm"),
            result.matchedRanges.map { input.substring(it) },
        )
        val relative = "Finish in 2 days 14:30"
        assertEquals(
            listOf("in 2 days", "14:30"),
            parser.parse(relative).matchedRanges.map { relative.substring(it) },
        )
        assertTrue(parser.parse("Do the work at 25").matchedRanges.isEmpty())
    }

    @Test
    fun parsesRepeatPhrasesAndNextMatchingDay() {
        // Clock is fixed at 2026-11-30 13:00 NZDT (Monday)
        val everyDay = parser.parse("Drink water every day")
        assertEquals("Drink water", everyDay.title)
        assertEquals(RepeatFrequency.DAILY, everyDay.repeatFrequency)
        assertEquals(1, everyDay.repeatInterval)
        assertEquals(LocalDateTime.of(2026, 11, 30, 0, 0), everyDay.dueAt)
        assertFalse(everyDay.recognizedTime)

        val daily = parser.parse("Journal daily")
        assertEquals("Journal", daily.title)
        assertEquals(RepeatFrequency.DAILY, daily.repeatFrequency)
        assertEquals(1, daily.repeatInterval)
        assertEquals(LocalDateTime.of(2026, 11, 30, 0, 0), daily.dueAt)

        val everyMonday = parser.parse("Team sync every monday")
        assertEquals("Team sync", everyMonday.title)
        assertEquals(RepeatFrequency.WEEKLY, everyMonday.repeatFrequency)
        assertEquals(1, everyMonday.repeatInterval)
        assertEquals(LocalDateTime.of(2026, 11, 30, 0, 0), everyMonday.dueAt)

        val everyWednesday = parser.parse("Gym every wednesday")
        assertEquals("Gym", everyWednesday.title)
        assertEquals(RepeatFrequency.WEEKLY, everyWednesday.repeatFrequency)
        assertEquals(1, everyWednesday.repeatInterval)
        assertEquals(LocalDateTime.of(2026, 12, 2, 0, 0), everyWednesday.dueAt)

        val weekly = parser.parse("Clean desk weekly")
        assertEquals("Clean desk", weekly.title)
        assertEquals(RepeatFrequency.WEEKLY, weekly.repeatFrequency)
        assertEquals(1, weekly.repeatInterval)

        val everyTwoWeeks = parser.parse("Laundry every 2 weeks")
        assertEquals("Laundry", everyTwoWeeks.title)
        assertEquals(RepeatFrequency.WEEKLY, everyTwoWeeks.repeatFrequency)
        assertEquals(2, everyTwoWeeks.repeatInterval)
        assertEquals(LocalDateTime.of(2026, 11, 30, 0, 0), everyTwoWeeks.dueAt)

        val monthly = parser.parse("Pay rent monthly")
        assertEquals("Pay rent", monthly.title)
        assertEquals(RepeatFrequency.MONTHLY, monthly.repeatFrequency)
        assertEquals(1, monthly.repeatInterval)

        val everyMonth = parser.parse("Review budget every month")
        assertEquals("Review budget", everyMonth.title)
        assertEquals(RepeatFrequency.MONTHLY, everyMonth.repeatFrequency)
        assertEquals(1, everyMonth.repeatInterval)

        val yearly = parser.parse("Renew passport yearly")
        assertEquals("Renew passport", yearly.title)
        assertEquals(RepeatFrequency.YEARLY, yearly.repeatFrequency)
        assertEquals(1, yearly.repeatInterval)

        val standup = parser.parse("Laundry every 2 weeks 14:30")
        assertEquals("Laundry", standup.title)
        assertEquals(RepeatFrequency.WEEKLY, standup.repeatFrequency)
        assertEquals(2, standup.repeatInterval)
        assertEquals(LocalDateTime.of(2026, 11, 30, 14, 30), standup.dueAt)
        assertTrue(standup.recognizedTime)
        val combinedInput = "Laundry every 2 weeks 14:30"
        assertEquals(
            listOf("every 2 weeks", "14:30"),
            standup.matchedRanges.map { combinedInput.substring(it) },
        )
        val rangeInput = "Pay rent every month"
        assertEquals(
            listOf("every month"),
            parser.parse(rangeInput).matchedRanges.map { rangeInput.substring(it) },
        )
    }
}
