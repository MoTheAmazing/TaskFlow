package com.taskflow.app.core.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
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

private fun RepeatFrequency.usesAnchorDay(): Boolean =
    this == RepeatFrequency.MONTHLY || this == RepeatFrequency.YEARLY

/**
 * The anchor day to store when a task is saved with [frequency] and
 * [dueAt]. Monthly/yearly repeats anchor to the due day-of-month, but
 * editing a task whose due date is unchanged keeps its existing
 * anchor — otherwise editing the Feb 28 occurrence of a Jan 31 series
 * (even just its title) would re-anchor the series to the 28th.
 * Changing the due date re-anchors to the new due day. Daily/weekly
 * and non-recurring tasks store no anchor.
 */
fun resolveRepeatAnchorDay(
    frequency: RepeatFrequency,
    dueAt: Long?,
    existing: Task?,
    zone: ZoneId = ZoneId.systemDefault(),
): Int? {
    if (!frequency.usesAnchorDay() || dueAt == null) return null
    val existingAnchor = existing?.repeatAnchorDay
    if (
        existing != null &&
        existing.dueAt == dueAt &&
        existing.repeatFrequency.usesAnchorDay() &&
        existingAnchor != null && existingAnchor in 1..31
    ) {
        return existingAnchor
    }
    return Instant.ofEpochMilli(dueAt).atZone(zone).dayOfMonth
}

/**
 * The anchor day [task]'s series actually runs on: its stored anchor,
 * or — for recurring tasks created before anchors were stored — the
 * day-of-month it is currently due. Null when the frequency does not
 * use an anchor or there is no due date.
 */
fun effectiveRepeatAnchorDay(
    task: Task,
    zone: ZoneId = ZoneId.systemDefault(),
): Int? {
    if (!task.repeatFrequency.usesAnchorDay()) return null
    val due = task.dueAt ?: return null
    val stored = task.repeatAnchorDay
    if (stored != null && stored in 1..31) return stored
    return Instant.ofEpochMilli(due).atZone(zone).dayOfMonth
}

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
 * recurring task. Steps from the original [dueAt] by multiples of
 * [interval]. For MONTHLY/YEARLY, [anchorDay] is the series' original
 * day-of-month, clamped to each target month's length, so month-end
 * clamping (Jan 31 -> Feb 28 -> Mar 31 -> Apr 30) and leap-year
 * clamping (Feb 29 -> Feb 28 -> Feb 29) do not drift permanently even
 * though each spawned occurrence is due on the clamped date. A null
 * or invalid [anchorDay] falls back to [dueAt]'s day-of-month.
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
    anchorDay: Int? = null,
): Long? {
    if (frequency == RepeatFrequency.NONE) return null
    val safeInterval = normalizeRepeatInterval(interval).toLong()
    val baseDateTime = Instant.ofEpochMilli(dueAt).atZone(zone).toLocalDateTime()
    val baseDate = baseDateTime.toLocalDate()
    val anchor = anchorDay?.takeIf { it in 1..31 } ?: baseDate.dayOfMonth
    val baseTime = if (hasDueTime) baseDateTime.toLocalTime() else LocalTime.MIDNIGHT
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()

    var step = 1L
    while (true) {
        val nextDate = when (frequency) {
            RepeatFrequency.NONE -> return null
            RepeatFrequency.DAILY -> baseDate.plusDays(safeInterval * step)
            RepeatFrequency.WEEKLY -> baseDate.plusWeeks(safeInterval * step)
            RepeatFrequency.MONTHLY -> YearMonth.from(baseDate)
                .plusMonths(safeInterval * step)
                .let { it.atDay(minOf(anchor, it.lengthOfMonth())) }
            RepeatFrequency.YEARLY -> YearMonth.from(baseDate.plusYears(safeInterval * step))
                .let { it.atDay(minOf(anchor, it.lengthOfMonth())) }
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
    // Preserve (or, for pre-anchor tasks, derive) the series anchor so
    // the spawned occurrence — due on a possibly clamped date like
    // Feb 28 — still spawns back to Mar 31 / leap-year Feb 29.
    val anchor = effectiveRepeatAnchorDay(completed, zone)
    val nextDue = nextDueAt(
        dueAt = due,
        hasDueTime = completed.hasDueTime,
        frequency = completed.repeatFrequency,
        interval = completed.repeatInterval,
        now = now,
        zone = zone,
        anchorDay = anchor,
    ) ?: return null
    return completed.copy(
        id = newId,
        dueAt = nextDue,
        isCompleted = false,
        createdAt = now,
        spawnedFromId = completed.id,
        repeatAnchorDay = anchor,
    )
}
