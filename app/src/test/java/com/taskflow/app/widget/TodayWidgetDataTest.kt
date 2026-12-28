package com.taskflow.app.widget

import com.taskflow.app.core.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class TodayWidgetDataTest {
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.now(zone)

    private fun millisAt(date: LocalDate, hour: Int, minute: Int = 0): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun emptyWhenOnlyCompletedAndFutureTasksExist() {
        val tasks = listOf(
            Task(id = "done-today", title = "Done", dueAt = millisAt(today, 9), isCompleted = true),
            Task(id = "tomorrow", title = "Future", dueAt = millisAt(today.plusDays(1), 10)),
        )

        val snapshot = buildTodayWidgetSnapshot(tasks, WidgetAppearance(), today = today, zoneId = zone)

        assertTrue(snapshot.tasks.isEmpty())
        assertEquals(0, snapshot.overdueCount)
        assertEquals(0, snapshot.totalTodayCount)
        assertEquals(0, snapshot.overflowCount)
    }

    @Test
    fun ordersOverdueFirstThenDatedThenUndatedAndCapsAtFive() {
        val now = System.currentTimeMillis()
        val yesterday = millisAt(today.minusDays(1), 9)
        val twoDaysAgo = millisAt(today.minusDays(2), 14)
        val threeDaysAgo = millisAt(today.minusDays(3), 8)
        val fourDaysAgo = millisAt(today.minusDays(4), 10)
        val fiveDaysAgo = millisAt(today.minusDays(5), 11)
        val sixDaysAgo = millisAt(today.minusDays(6), 12)
        val todayDateOnly = millisAt(today, 0)

        val tasks = listOf(
            Task(id = "undated", title = "Undated", dueAt = null, createdAt = 10),
            Task(id = "today-date", title = "Due today", dueAt = todayDateOnly, hasDueTime = false, createdAt = 20),
            Task(id = "overdue-1", title = "Overdue 1", dueAt = yesterday, hasDueTime = false),
            Task(id = "overdue-2", title = "Overdue 2", dueAt = twoDaysAgo, hasDueTime = true),
            Task(id = "overdue-3", title = "Overdue 3", dueAt = threeDaysAgo, hasDueTime = false),
            Task(id = "overdue-4", title = "Overdue 4", dueAt = fourDaysAgo, hasDueTime = false),
            Task(id = "overdue-5", title = "Overdue 5", dueAt = fiveDaysAgo, hasDueTime = false),
            Task(id = "overdue-6", title = "Overdue 6", dueAt = sixDaysAgo, hasDueTime = false),
        )

        val snapshot = buildTodayWidgetSnapshot(
            allTasks = tasks,
            appearance = WidgetAppearance(),
            nowMillis = now,
            today = today,
            zoneId = zone,
        )

        assertEquals(6, snapshot.overdueCount)
        assertEquals(8, snapshot.totalTodayCount)
        assertEquals(5, snapshot.tasks.size)
        assertEquals(3, snapshot.overflowCount)
        assertEquals(
            listOf("overdue-6", "overdue-5", "overdue-4", "overdue-3", "overdue-2"),
            snapshot.tasks.map { it.id },
        )
        assertTrue(snapshot.tasks.all { it.isOverdue })
    }

    @Test
    fun dateOnlyTaskDueTodayIsNotOverdueAndUsesTodayLabel() {
        val todayStart = millisAt(today, 0)
        val tasks = listOf(
            Task(id = "today-only", title = "Buy milk", dueAt = todayStart, hasDueTime = false),
        )

        val snapshot = buildTodayWidgetSnapshot(tasks, WidgetAppearance(), today = today, zoneId = zone)

        assertEquals(1, snapshot.tasks.size)
        assertEquals(0, snapshot.overdueCount)
        assertFalse(snapshot.tasks.first().isOverdue)
        assertEquals("Today", snapshot.tasks.first().dueLabel)
    }

    @Test
    fun taskLimitShrinksForTwoByTwo() {
        assertEquals(2, widgetTaskLimit(110f, 110f))
        assertEquals(3, widgetTaskLimit(250f, 180f))
        assertEquals(5, widgetTaskLimit(320f, 300f))
        assertTrue(widgetIsCompact(110f, 110f))
        assertFalse(widgetIsCompact(320f, 300f))
    }

    @Test
    fun formatsCompactWidgetDueLabels() {
        val todayTimed = millisAt(today, 15, 30)
        val expectedTime = LocalTime.of(15, 30).format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))
        val expectedOlder = today.minusDays(4).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))

        assertEquals(expectedTime, formatCompactWidgetDue(todayTimed, hasTime = true, today = today, zoneId = zone))
        assertEquals("Today", formatCompactWidgetDue(todayTimed, hasTime = false, today = today, zoneId = zone))
        assertEquals("Yesterday", formatCompactWidgetDue(millisAt(today.minusDays(1), 10), hasTime = false, today = today, zoneId = zone))
        assertEquals(expectedOlder, formatCompactWidgetDue(millisAt(today.minusDays(4), 10), hasTime = true, today = today, zoneId = zone))
    }
}
