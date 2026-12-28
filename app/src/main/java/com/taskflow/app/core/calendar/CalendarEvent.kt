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
    // Zero-length (or corrupt end-before-start) timed events belong to
    // their start day; the overlap test below would drop one starting
    // exactly at midnight from every day.
    if (endMillis <= startMillis) {
        return Instant.ofEpochMilli(startMillis).atZone(zone).toLocalDate() == date
    }
    val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
    val nextDayStart = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return startMillis < nextDayStart && endMillis > dayStart
}

/**
 * Provider colours are sometimes 0 (unset) or carry a stray alpha;
 * normalise to an opaque colour or null so icons/dots never render
 * invisible.
 */
fun normalizeCalendarColor(color: Int?): Int? =
    color?.takeIf { it != 0 }?.let { it or 0xFF000000.toInt() }

/**
 * Events grouped by each day they occur on, clamped to
 * [rangeStart, rangeEndExclusive). Built once per event list so feed
 * sections and strip dots look their day up instead of every visible
 * section filtering the whole (potentially months-long) event list.
 */
fun groupEventsByDay(
    events: List<CalendarEvent>,
    rangeStart: LocalDate,
    rangeEndExclusive: LocalDate,
    zone: ZoneId,
): Map<LocalDate, List<CalendarEvent>> {
    if (events.isEmpty() || rangeEndExclusive <= rangeStart) return emptyMap()
    val byDay = mutableMapOf<LocalDate, MutableList<CalendarEvent>>()
    for (event in events) {
        val (first, lastExclusive) = if (event.allDay) {
            val start = Instant.ofEpochMilli(event.startMillis).atZone(ZoneOffset.UTC).toLocalDate()
            val end = Instant.ofEpochMilli(event.endMillis).atZone(ZoneOffset.UTC).toLocalDate()
            start to if (end > start) end else start.plusDays(1)
        } else if (event.endMillis <= event.startMillis) {
            val start = Instant.ofEpochMilli(event.startMillis).atZone(zone).toLocalDate()
            start to start.plusDays(1)
        } else {
            val start = Instant.ofEpochMilli(event.startMillis).atZone(zone).toLocalDate()
            // End is exclusive: an event ending exactly at midnight
            // does not occur on that next day.
            val last = Instant.ofEpochMilli(event.endMillis - 1).atZone(zone).toLocalDate()
            start to last.plusDays(1)
        }
        var day = maxOf(first, rangeStart)
        val stop = minOf(lastExclusive, rangeEndExclusive)
        while (day < stop) {
            byDay.getOrPut(day) { mutableListOf() } += event
            day = day.plusDays(1)
        }
    }
    return byDay
}
