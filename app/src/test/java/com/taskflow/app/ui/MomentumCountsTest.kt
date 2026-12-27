package com.taskflow.app.ui

import com.taskflow.app.core.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class MomentumCountsTest {
    private val zone = ZoneId.of("Pacific/Auckland")
    private val now = LocalDateTime.of(2026, 12, 28, 12, 0)
        .atZone(zone).toInstant().toEpochMilli()

    private fun millis(dateTime: LocalDateTime): Long =
        dateTime.atZone(zone).toInstant().toEpochMilli()

    private fun dateOnly(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun task(
        id: String,
        dueAt: Long? = null,
        hasDueTime: Boolean = false,
        isCompleted: Boolean = false,
    ) = Task(id = id, title = id, dueAt = dueAt, hasDueTime = hasDueTime, isCompleted = isCompleted)

    @Test
    fun countsOverdueDueTodayAndUpcoming() {
        val counts = momentumCounts(
            listOf(
                task("overdue-timed", millis(LocalDateTime.of(2026, 12, 28, 9, 0)), hasDueTime = true),
                task("overdue-date-only", dateOnly(LocalDate.of(2026, 12, 27))),
                task("due-today-date-only", dateOnly(LocalDate.of(2026, 12, 28))),
                task("due-today-timed", millis(LocalDateTime.of(2026, 12, 28, 17, 0)), hasDueTime = true),
                task("tomorrow", dateOnly(LocalDate.of(2026, 12, 29))),
                task("undated"),
            ),
            now,
            zone,
        )

        assertEquals(2, counts.overdue)
        // Includes the timed task from earlier today, now overdue.
        assertEquals(3, counts.dueToday)
        assertEquals(1, counts.upcoming)
        // Undated + overdue + due today count towards today's total.
        assertEquals(5, counts.totalToday)
        assertEquals(0, counts.completedToday)
    }

    @Test
    fun dateOnlyDueTodayIsNotOverdueDuringTheDay() {
        val due = dateOnly(LocalDate.of(2026, 12, 28))
        assertFalse(isOverdue(due, hasDueTime = false, isCompleted = false, now = now, zone = zone))
        assertTrue(
            isOverdue(
                dateOnly(LocalDate.of(2026, 12, 27)),
                hasDueTime = false,
                isCompleted = false,
                now = now,
                zone = zone,
            ),
        )
    }

    @Test
    fun completedTasksCountTowardsProgressNotOverdue() {
        val counts = momentumCounts(
            listOf(
                task("done-overdue", dateOnly(LocalDate.of(2026, 12, 27)), isCompleted = true),
                task("done-undated", isCompleted = true),
                task("done-tomorrow", dateOnly(LocalDate.of(2026, 12, 29)), isCompleted = true),
                task("open-today", dateOnly(LocalDate.of(2026, 12, 28))),
            ),
            now,
            zone,
        )

        assertEquals(2, counts.completedToday)
        assertEquals(3, counts.totalToday)
        assertEquals(0, counts.overdue)
        assertEquals(1, counts.dueToday)
        assertEquals(0, counts.upcoming)
    }

    @Test
    fun emptyListIsAllZero() {
        val counts = momentumCounts(emptyList(), now, zone)
        assertEquals(MomentumCounts(0, 0, 0, 0, 0), counts)
    }
}
