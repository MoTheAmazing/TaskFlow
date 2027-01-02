package com.taskflow.app.core.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

enum class RepeatFrequency {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

const val MIN_REPEAT_INTERVAL = 1
const val MAX_REPEAT_INTERVAL = 365

fun normalizeRepeatInterval(interval: Int): Int =
    interval.coerceIn(MIN_REPEAT_INTERVAL, MAX_REPEAT_INTERVAL)

fun formatRepeatLabel(frequency: RepeatFrequency, interval: Int): String {
    val safeInterval = normalizeRepeatInterval(interval)
    return when (frequency) {
        RepeatFrequency.NONE -> "None"
        RepeatFrequency.DAILY -> if (safeInterval == 1) "Daily" else "Every $safeInterval days"
        RepeatFrequency.WEEKLY -> if (safeInterval == 1) "Weekly" else "Every $safeInterval weeks"
        RepeatFrequency.MONTHLY -> if (safeInterval == 1) "Monthly" else "Every $safeInterval months"
        RepeatFrequency.YEARLY -> if (safeInterval == 1) "Yearly" else "Every $safeInterval years"
    }
}

/**
 * Computes the next due epoch millis strictly ahead of the past for a
 * recurring task. Steps from the original [dueAt] anchor by multiples of
 * [interval] so month-end clamping (e.g. Jan 31 -> Feb 28 -> Mar 31) and
 * leap-year clamping (Feb 29 -> Feb 28 -> Feb 29) do not drift permanently.
 *
 * Uses java.time local date/time arithmetic re-zoned into [zone] so wall-clock
 * times stay stable across DST transitions and date-only tasks remain at
 * local midnight.
 *
 * For late completions:
 * - Timed tasks step forward until the resulting instant is strictly after [now].
 * - Date-only tasks step forward until the resulting local date is not before
 *   today in [zone] (consistent with TaskFlow's overdue definition).
 */
fun nextDueAt(
    dueAt: Long,
    hasDueTime: Boolean,
    frequency: RepeatFrequency,
    interval: Int,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): Long? {
    if (frequency == RepeatFrequency.NONE) return null
    val safeInterval = normalizeRepeatInterval(interval).toLong()
    val baseDateTime = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDateTime()
    val baseDate = baseDateTime.toLocalDate()
    val baseTime = if (hasDueTime) baseDateTime.toLocalTime() else LocalTime.MIDNIGHT
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    var step = 1L
    while (true) {
        val nextDate = when (frequency) {
            RepeatFrequency.NONE -> return null
            RepeatFrequency.DAILY -> baseDate.plusDays(safeInterval * step)
            RepeatFrequency.WEEKLY -> baseDate.plusWeeks(safeInterval * step)
            RepeatFrequency.MONTHLY -> baseDate.plusMonths(safeInterval * step)
            RepeatFrequency.YEARLY -> baseDate.plusYears(safeInterval * step)
        }
        val candidateMillis = ZonedDateTime.of(nextDate, baseTime, zone).toInstant().toEpochMilli()
        val isInPast = if (hasDueTime) {
            candidateMillis <= now
        } else {
            nextDate.isBefore(today)
        }
        if (!isInPast) {
            return candidateMillis
        }
        step++
    }
}

/**
 * Creates the single next occurrence for a completed recurring [Task], or
 * returns null if [completed] is non-recurring or has no due date.
 */
fun nextOccurrenceTask(
    completed: Task,
    now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
    newId: String = UUID.randomUUID().toString(),
): Task? {
    val due = completed.dueAt ?: return null
    val nextDue = nextDueAt(
        dueAt = due,
        hasDueTime = completed.hasDueTime,
        frequency = completed.repeatFrequency,
        interval = completed.repeatInterval,
        now = now,
        zone = zone,
    ) ?: return null
    return completed.copy(
        id = newId,
        dueAt = nextDue,
        isCompleted = false,
        createdAt = now,
        spawnedFromId = completed.id,
    )
}
