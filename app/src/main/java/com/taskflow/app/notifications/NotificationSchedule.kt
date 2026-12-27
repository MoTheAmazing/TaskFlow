package com.taskflow.app.notifications

import java.time.Instant
import java.time.ZoneId

/**
 * Pure scheduling decisions for task reminders and daily briefs, extracted
 * from the Android schedulers so they can be unit-tested without a device.
 * The schedulers only turn these instants into alarms; every rule about
 * *when* a notification fires lives here.
 */

/** Alarm instants for one task; null means that reminder does not fire. */
internal data class ReminderInstants(
    val twoDaysBefore: Long?,
    val beforeDue: Long?,
)

private const val TWO_DAY_LEAD_DAYS = 2L
private const val DATE_ONLY_REMINDER_HOUR = 9
private const val IMMEDIATE_REMINDER_DELAY_MILLIS = 5_000L

/**
 * Reminder instants for a task due at [dueAt].
 *
 * Date-only tasks remind at 9 am wall-clock on the due date (not midnight
 * + 9h, which lands at 8/10 am across a DST change), so with the default
 * 30-minute lead the final reminder is 8:30 am. A heads-up also fires two
 * calendar days before that moment. Only future instants are returned,
 * except that a timed task created/edited inside its lead window reminds
 * almost immediately instead of never; date-only tasks created after
 * their reminder moment stay quiet (the daily brief covers those).
 */
internal fun reminderInstants(
    dueAt: Long,
    hasDueTime: Boolean,
    leadMinutes: Int,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): ReminderInstants {
    val due = Instant.ofEpochMilli(dueAt).atZone(zone)
    val reminderAt = if (hasDueTime) {
        due
    } else {
        due.toLocalDate().atTime(DATE_ONLY_REMINDER_HOUR, 0).atZone(zone)
    }
    val twoDaysBefore = reminderAt.minusDays(TWO_DAY_LEAD_DAYS).toInstant().toEpochMilli()
    val finalReminderAt = reminderAt.toInstant().toEpochMilli() - leadMinutes * 60_000L
    val beforeDue = when {
        finalReminderAt > now -> finalReminderAt
        hasDueTime && dueAt > now -> now + IMMEDIATE_REMINDER_DELAY_MILLIS
        else -> null
    }
    return ReminderInstants(
        twoDaysBefore = twoDaysBefore.takeIf { it > now },
        beforeDue = beforeDue,
    )
}

/**
 * Next daily-brief trigger for a slot set [minutesAfterMidnight] into the
 * day: today at that wall-clock time, or tomorrow if it has passed
 * (including exactly now, so rescheduling from the receiver never
 * re-fires immediately).
 */
internal fun nextBriefTrigger(
    minutesAfterMidnight: Int,
    now: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): Long {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    // LocalDateTime arithmetic keeps the wall-clock time across DST.
    var trigger = today.atStartOfDay().plusMinutes(minutesAfterMidnight.toLong()).atZone(zone)
    if (trigger.toInstant().toEpochMilli() <= now) {
        trigger = trigger.plusDays(1)
    }
    return trigger.toInstant().toEpochMilli()
}

/** NotificationManager.IMPORTANCE_NONE, kept as a plain int for tests. */
internal const val IMPORTANCE_NONE = 0

/**
 * First channel (in [channelIds] order) the user has switched off, given
 * each channel's importance. Missing channels are not "off" — they are
 * created eagerly, so a missing entry means it does not exist yet.
 */
internal fun firstDisabledChannel(
    channelIds: List<String>,
    importanceByChannel: Map<String, Int?>,
): String? = channelIds.firstOrNull { importanceByChannel[it] == IMPORTANCE_NONE }

/**
 * Exact alarms need no grant before Android 12 (API 31); from 31 on they
 * are used only when the user has granted SCHEDULE_EXACT_ALARM.
 */
internal fun shouldUseExactAlarm(sdkInt: Int, canScheduleExactAlarms: Boolean): Boolean =
    sdkInt < 31 || canScheduleExactAlarms
