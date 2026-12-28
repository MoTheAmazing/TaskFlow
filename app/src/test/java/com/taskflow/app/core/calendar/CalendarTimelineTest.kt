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

    private fun task(id: String, title: String, dueAt: Long, hasDueTime: Boolean) =
        Task(
            id = id,
            title = title,
            dueAt = dueAt,
            hasDueTime = hasDueTime,
        )
}
