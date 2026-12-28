package com.taskflow.app.core.calendar

import com.taskflow.app.core.data.Task
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarTimelineTest {
    private val zone = ZoneId.of("America/Los_Angeles")
    private val day = LocalDate.of(2026, 3, 8)

    @Test
    fun timedEventsAndTasksSortBeforeDateOnlyTasksAndAllDayEvents() {
        val entries = mergeCalendarTimeline(
            tasks = listOf(
                task("date-only", "Date only", day.atStartOfDay(zone).toInstant().toEpochMilli(), false),
                task("later", "Later task", day.atTime(14, 0).atZone(zone).toInstant().toEpochMilli(), true),
                task("earlier", "Earlier task", day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(), true),
            ),
            events = listOf(
                CalendarEvent(
                    id = 1,
                    title = "All day",
                    startMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                    endMillis = day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                    allDay = true,
                    color = null,
                ),
                CalendarEvent(
                    id = 2,
                    title = "Midday",
                    startMillis = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
                    endMillis = day.atTime(13, 0).atZone(zone).toInstant().toEpochMilli(),
                    allDay = false,
                    color = null,
                ),
            ),
            date = day,
            zone = zone,
        )

        assertEquals(
            listOf("Earlier task", "Midday", "Later task", "All day", "Date only"),
            entries.map {
                when (it) {
                    is CalendarTimelineEntry.TaskEntry -> it.task.title
                    is CalendarTimelineEntry.EventEntry -> it.event.title
                }
            },
        )
    }

    @Test
    fun allDayEventUsesUtcDateAndExclusiveEndAcrossLocalTimezone() {
        val event = CalendarEvent(
            id = 1,
            title = "All day",
            startMillis = day.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            endMillis = day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            allDay = true,
            color = null,
        )

        assertTrue(event.occursOn(day, zone))
        assertFalse(event.occursOn(day.minusDays(1), zone))
        assertFalse(event.occursOn(day.plusDays(1), zone))
    }

    @Test
    fun multiDayTimedEventOccursOnEachDayButNotAfterMidnightEnd() {
        val event = CalendarEvent(
            id = 1,
            title = "Trip",
            startMillis = day.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
            endMillis = day.plusDays(2).atStartOfDay(zone).toInstant().toEpochMilli(),
            allDay = false,
            color = null,
        )

        assertTrue(event.occursOn(day, zone))
        assertTrue(event.occursOn(day.plusDays(1), zone))
        // Ends exactly at midnight: not on the end day.
        assertFalse(event.occursOn(day.plusDays(2), zone))
        assertFalse(event.occursOn(day.minusDays(1), zone))
    }

    @Test
    fun zeroLengthTimedEventAtMidnightOccursOnItsStartDay() {
        val event = CalendarEvent(
            id = 1,
            title = "Instant",
            startMillis = day.atStartOfDay(zone).toInstant().toEpochMilli(),
            endMillis = day.atStartOfDay(zone).toInstant().toEpochMilli(),
            allDay = false,
            color = null,
        )

        assertTrue(event.occursOn(day, zone))
        assertFalse(event.occursOn(day.minusDays(1), zone))
        assertFalse(event.occursOn(day.plusDays(1), zone))
    }

    @Test
    fun groupEventsByDayClampsToRangeAndSpansMultiDayEvents() {
        val trip = CalendarEvent(
            id = 1,
            title = "Trip",
            startMillis = day.minusDays(2).atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
            endMillis = day.plusDays(2).atTime(17, 0).atZone(zone).toInstant().toEpochMilli(),
            allDay = false,
            color = null,
        )
        val holiday = CalendarEvent(
            id = 2,
            title = "Holiday",
            startMillis = day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            endMillis = day.plusDays(3).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            allDay = true,
            color = null,
        )

        val grouped = groupEventsByDay(
            events = listOf(trip, holiday),
            rangeStart = day,
            rangeEndExclusive = day.plusDays(2),
            zone = zone,
        )

        assertEquals(listOf("Trip"), grouped[day]?.map { it.title })
        assertEquals(listOf("Trip", "Holiday"), grouped[day.plusDays(1)]?.map { it.title })
        assertEquals(null, grouped[day.plusDays(2)])
        assertEquals(null, grouped[day.minusDays(1)])
    }

    @Test
    fun normalizeCalendarColorDropsUnsetAndForcesOpaque() {
        assertEquals(null, normalizeCalendarColor(null))
        assertEquals(null, normalizeCalendarColor(0))
        assertEquals(0xFF112233.toInt(), normalizeCalendarColor(0x00112233))
        assertEquals(0xFF112233.toInt(), normalizeCalendarColor(0x80112233.toInt()))
    }

    private fun task(id: String, title: String, dueAt: Long, hasDueTime: Boolean) =
        Task(
            id = id,
            title = title,
            dueAt = dueAt,
            hasDueTime = hasDueTime,
        )
}
