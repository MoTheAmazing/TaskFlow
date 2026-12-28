package com.taskflow.app.core.calendar

import com.taskflow.app.core.data.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

data class CalendarEvent(
    val id: Long,
    val title: String,
    val startMillis: Long,
    val endMillis: Long,
    val allDay: Boolean,
    val color: Int?,
    val calendarId: Long = 0L,
)

/** One calendar on the device, for the Settings show/hide filter. */
data class DeviceCalendar(
    val id: Long,
    val name: String,
    val color: Int?,
    val accountName: String?,
)

sealed interface CalendarTimelineEntry {
    val startMillis: Long
    val dateOnly: Boolean

    data class TaskEntry(val task: Task) : CalendarTimelineEntry {
        override val startMillis: Long = task.dueAt ?: Long.MAX_VALUE
        override val dateOnly: Boolean = task.dueAt == null || !task.hasDueTime
    }

    data class EventEntry(val event: CalendarEvent) : CalendarTimelineEntry {
        override val startMillis: Long = event.startMillis
        override val dateOnly: Boolean = event.allDay
    }
}

fun mergeCalendarTimeline(
    tasks: List<Task>,
    events: List<CalendarEvent>,
    date: LocalDate,
    zone: ZoneId,
    includeOverdueTasks: Boolean = false,
): List<CalendarTimelineEntry> {
    val taskEntries = tasks
        .filter { task ->
            task.dueAt?.let { dueAt ->
                val dueDate = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate()
                dueDate == date || (includeOverdueTasks && dueDate < date)
            } ?: true
        }
        .map(CalendarTimelineEntry::TaskEntry)
    val eventEntries = events
        .filter { it.occursOn(date, zone) }
        .map(CalendarTimelineEntry::EventEntry)

    return (taskEntries + eventEntries).sortedWith(
        compareBy<CalendarTimelineEntry> { it.dateOnly }
            .thenBy { it.startMillis }
            .thenBy {
                when (it) {
                    is CalendarTimelineEntry.TaskEntry -> it.task.title
                    is CalendarTimelineEntry.EventEntry -> it.event.title
                }
            },
    )
}

fun CalendarEvent.occursOn(date: LocalDate, zone: ZoneId): Boolean {
    if (allDay) {
        val startDate = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).toLocalDate()
        val endDate = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).toLocalDate()
        // Some providers emit zero-length all-day events (end == start);
        // treat those as the single start day instead of never showing.
        return if (endDate > startDate) {
            date >= startDate && date < endDate
        } else {
            date == startDate
        }
    }
    val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val nextDayStart = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return startMillis < nextDayStart && endMillis > dayStart
}
