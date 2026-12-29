package com.taskflow.app.ui

import com.taskflow.app.core.data.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ProjectTaskSortTest {
    private val zone = ZoneId.of("Pacific/Auckland")
    private val now = LocalDateTime.of(2026, 12, 30, 12, 0)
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
        createdAt: Long = 0L,
    ) = Task(
        id = id,
        title = id,
        dueAt = dueAt,
        hasDueTime = hasDueTime,
        isCompleted = isCompleted,
        createdAt = createdAt,
    )

    @Test
    fun sortsOverdueThenComingUpThenDone() {
        val sorted = sortProjectTasks(
            listOf(
                task("done-old", dateOnly(LocalDate.of(2026, 12, 20)), isCompleted = true),
                task("undated"),
                task("tomorrow", dateOnly(LocalDate.of(2026, 12, 31))),
                task("overdue-yesterday", dateOnly(LocalDate.of(2026, 12, 29))),
                task("today", dateOnly(LocalDate.of(2026, 12, 30))),
                task(
                    "overdue-timed",
                    millis(LocalDateTime.of(2026, 12, 30, 9, 0)),
                    hasDueTime = true,
                ),
                task("done-undated", isCompleted = true),
            ),
            now,
            zone,
        )

        assertEquals(
            listOf(
                "overdue-yesterday",
                "overdue-timed",
                "today",
                "tomorrow",
                "undated",
                "done-old",
                "done-undated",
            ),
            sorted.map { it.id },
        )
    }

    @Test
    fun sectionsClassifyDoneAndDateOnlyToday() {
        assertEquals(
            ProjectTaskSection.DONE,
            projectTaskSection(
                task("done", dateOnly(LocalDate.of(2026, 12, 1)), isCompleted = true),
                now,
                zone,
            ),
        )
        assertEquals(
            ProjectTaskSection.COMING_UP,
            projectTaskSection(task("today", dateOnly(LocalDate.of(2026, 12, 30))), now, zone),
        )
        assertEquals(
            ProjectTaskSection.OVERDUE,
            projectTaskSection(task("late", dateOnly(LocalDate.of(2026, 12, 29))), now, zone),
        )
    }
}
