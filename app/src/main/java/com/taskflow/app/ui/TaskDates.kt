package com.taskflow.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import com.taskflow.app.core.data.Task
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun isToday(timestamp: Long): Boolean =
    isToday(timestamp, LocalDate.now(), ZoneId.systemDefault())

internal fun isToday(timestamp: Long, today: LocalDate, zone: ZoneId): Boolean =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate() == today

internal fun formatDue(timestamp: Long, hasTime: Boolean): String {
    val dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val date = dateTime.toLocalDate()
    if (!hasTime) {
        return when (date) {
            LocalDate.now() -> "Today"
            LocalDate.now().plusDays(1) -> "Tomorrow"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        }
    }
    return when (date) {
        LocalDate.now() -> "Today, ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))}"
        LocalDate.now().plusDays(1) -> "Tomorrow, ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))}"
        else -> dateTime.format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.getDefault()))
    }
}

/**
 * A task is overdue when it is not completed and its due moment has passed.
 * Timed tasks compare against the current instant; date-only tasks are only
 * overdue once their due date is before today, so a task due "Today" never
 * turns red during the day.
 */
internal fun isOverdue(dueAt: Long, hasDueTime: Boolean, isCompleted: Boolean): Boolean =
    isOverdue(dueAt, hasDueTime, isCompleted, System.currentTimeMillis(), ZoneId.systemDefault())

internal fun isOverdue(
    dueAt: Long,
    hasDueTime: Boolean,
    isCompleted: Boolean,
    now: Long,
    zone: ZoneId,
): Boolean {
    if (isCompleted) return false
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return if (hasDueTime) {
        dueAt < now
    } else {
        Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDate() < today
    }
}

/** Counts behind the Today momentum card, derived from existing fields only. */
internal data class MomentumCounts(
    val completedToday: Int,
    val totalToday: Int,
    val overdue: Int,
    val dueToday: Int,
    val upcoming: Int,
)

/**
 * "Today" for momentum means undated, due today, or already past due —
 * the same set the Today list shows. [MomentumCounts.totalToday] is that
 * set (completed and not), so progress is completedToday / totalToday.
 */
internal fun momentumCounts(
    tasks: List<Task>,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): MomentumCounts {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    fun Task.countsForToday(): Boolean =
        dueAt == null || isToday(dueAt, today, zone) || dueAt < now
    val completedToday = tasks.count { it.isCompleted && it.countsForToday() }
    val openToday = tasks.count { !it.isCompleted && it.countsForToday() }
    return MomentumCounts(
        completedToday = completedToday,
        totalToday = openToday + completedToday,
        overdue = tasks.count { task ->
            !task.isCompleted &&
                task.dueAt?.let { isOverdue(it, task.hasDueTime, task.isCompleted, now, zone) } == true
        },
        dueToday = tasks.count { task ->
            !task.isCompleted && task.dueAt?.let { isToday(it, today, zone) } == true
        },
        upcoming = tasks.count { task ->
            !task.isCompleted && task.dueAt != null && task.dueAt > now &&
                !isToday(task.dueAt, today, zone)
        },
    )
}

/** Project-page sections, in display order. */
internal enum class ProjectTaskSection { OVERDUE, COMING_UP, DONE }

/**
 * Which project section a task belongs to: done tasks are always DONE
 * (never overdue), open tasks past due are OVERDUE, and everything
 * else open — due today, future, or undated — is COMING_UP.
 */
internal fun projectTaskSection(
    task: Task,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): ProjectTaskSection = when {
    task.isCompleted -> ProjectTaskSection.DONE
    task.dueAt?.let { isOverdue(it, task.hasDueTime, task.isCompleted, now, zone) } == true ->
        ProjectTaskSection.OVERDUE
    else -> ProjectTaskSection.COMING_UP
}

/** Within a section: earliest due first, undated last, then oldest first. */
internal val projectTaskComparator: Comparator<Task> =
    compareBy<Task> { it.dueAt == null }
        .thenBy { it.dueAt }
        .thenBy { it.createdAt }
        .thenBy { it.title.lowercase() }

/** Overdue, then coming up, then done — each section due-date ordered. */
internal fun sortProjectTasks(
    tasks: List<Task>,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): List<Task> = tasks.sortedWith(
    compareBy<Task> { projectTaskSection(it, now, zone).ordinal }
        .then(projectTaskComparator),
)
