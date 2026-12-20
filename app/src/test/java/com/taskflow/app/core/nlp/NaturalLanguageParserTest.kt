package com.taskflow.app.core.nlp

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
}
