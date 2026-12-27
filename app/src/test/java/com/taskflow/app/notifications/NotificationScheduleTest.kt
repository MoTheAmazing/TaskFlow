package com.taskflow.app.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class NotificationScheduleTest {
    private val zone = ZoneId.of("Pacific/Auckland")

    private fun millis(dateTime: LocalDateTime): Long =
        dateTime.atZone(zone).toInstant().toEpochMilli()

    private fun dateOnlyMillis(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    // Monday 2026-12-28 07:00 NZDT, before the 8:30 date-only reminder.
    private val mondayMorning = millis(LocalDateTime.of(2026, 12, 28, 7, 0))

    @Test
    fun dateOnlyTaskRemindsAtEightThirtyWithDefaultLead() {
        val instants = reminderInstants(
            dueAt = dateOnlyMillis(LocalDate.of(2026, 12, 30)),
            hasDueTime = false,
            leadMinutes = 30,
            now = mondayMorning,
            zone = zone,
        )

        assertEquals(millis(LocalDateTime.of(2026, 12, 30, 8, 30)), instants.beforeDue)
        // Two calendar days before the 9 am reminder moment.
        assertEquals(millis(LocalDateTime.of(2026, 12, 28, 9, 0)), instants.twoDaysBefore)
    }

    @Test
    fun dateOnlyReminderUsesWallClockAcrossDst() {
        // NZDT starts Sunday 2026-09-27; a date-only task due that day
        // still reminds 8:30 am wall-clock, not 7:30/9:30.
        val now = millis(LocalDateTime.of(2026, 9, 25, 7, 0))
        val instants = reminderInstants(
            dueAt = dateOnlyMillis(LocalDate.of(2026, 9, 27)),
            hasDueTime = false,
            leadMinutes = 30,
            now = now,
            zone = zone,
        )

        assertEquals(millis(LocalDateTime.of(2026, 9, 27, 8, 30)), instants.beforeDue)
        assertEquals(millis(LocalDateTime.of(2026, 9, 25, 9, 0)), instants.twoDaysBefore)
    }

    @Test
    fun leadTimesShiftFinalReminder() {
        val due = millis(LocalDateTime.of(2026, 12, 30, 17, 0))
        fun beforeDue(lead: Int) = reminderInstants(due, true, lead, mondayMorning, zone).beforeDue

        assertEquals(due, beforeDue(0))
        assertEquals(millis(LocalDateTime.of(2026, 12, 30, 16, 30)), beforeDue(30))
        assertEquals(millis(LocalDateTime.of(2026, 12, 30, 16, 0)), beforeDue(60))
        assertEquals(millis(LocalDateTime.of(2026, 12, 29, 17, 0)), beforeDue(24 * 60))
    }

    @Test
    fun timedTaskInsideLeadWindowRemindsImmediately() {
        // Due in 10 minutes with a 30-minute lead: remind in ~5s, not never.
        val due = mondayMorning + 10 * 60_000L
        val instants = reminderInstants(due, true, 30, mondayMorning, zone)

        assertEquals(mondayMorning + 5_000L, instants.beforeDue)
        assertNull(instants.twoDaysBefore)
    }

    @Test
    fun dateOnlyTaskCreatedAfterReminderMomentStaysQuiet() {
        // 10 am on the due date: 8:30 has passed, no immediate reminder.
        val now = millis(LocalDateTime.of(2026, 12, 28, 10, 0))
        val instants = reminderInstants(
            dueAt = dateOnlyMillis(LocalDate.of(2026, 12, 28)),
            hasDueTime = false,
            leadMinutes = 30,
            now = now,
            zone = zone,
        )

        assertNull(instants.beforeDue)
        assertNull(instants.twoDaysBefore)
    }

    @Test
    fun pastTaskGetsNoReminders() {
        val due = mondayMorning - 60_000L
        val instants = reminderInstants(due, true, 30, mondayMorning, zone)

        assertNull(instants.beforeDue)
        assertNull(instants.twoDaysBefore)
    }

    @Test
    fun twoDayHeadsUpOnlyWhenStillFuture() {
        // Due tomorrow 5 pm: two-day heads-up (yesterday 5 pm) is past,
        // final reminder still fires.
        val due = millis(LocalDateTime.of(2026, 12, 29, 17, 0))
        val instants = reminderInstants(due, true, 30, mondayMorning, zone)

        assertNull(instants.twoDaysBefore)
        assertEquals(millis(LocalDateTime.of(2026, 12, 29, 16, 30)), instants.beforeDue)
    }

    @Test
    fun briefLaterTodayFiresToday() {
        assertEquals(
            millis(LocalDateTime.of(2026, 12, 28, 16, 0)),
            nextBriefTrigger(16 * 60, mondayMorning, zone),
        )
    }

    @Test
    fun briefAlreadyPassedFiresTomorrow() {
        val evening = millis(LocalDateTime.of(2026, 12, 28, 17, 0))
        assertEquals(
            millis(LocalDateTime.of(2026, 12, 29, 7, 0)),
            nextBriefTrigger(7 * 60, evening, zone),
        )
    }

    @Test
    fun briefExactlyNowFiresTomorrowNotImmediately() {
        val seven = millis(LocalDateTime.of(2026, 12, 28, 7, 0))
        assertEquals(
            millis(LocalDateTime.of(2026, 12, 29, 7, 0)),
            nextBriefTrigger(7 * 60, seven, zone),
        )
    }

    @Test
    fun briefKeepsWallClockAcrossDst() {
        // Evening before NZDT starts: tomorrow's 7 am brief is 7 am
        // wall-clock on the short day.
        val now = millis(LocalDateTime.of(2026, 9, 26, 20, 0))
        assertEquals(
            millis(LocalDateTime.of(2026, 9, 27, 7, 0)),
            nextBriefTrigger(7 * 60, now, zone),
        )
    }

    @Test
    fun firstDisabledChannelFollowsOrderAndIgnoresMissing() {
        val ids = listOf("task_reminders", "daily_task_briefs")
        assertEquals(
            "task_reminders",
            firstDisabledChannel(ids, mapOf("task_reminders" to 0, "daily_task_briefs" to 0)),
        )
        assertEquals(
            "daily_task_briefs",
            firstDisabledChannel(ids, mapOf("task_reminders" to 3, "daily_task_briefs" to 0)),
        )
        assertNull(firstDisabledChannel(ids, mapOf("task_reminders" to 3, "daily_task_briefs" to 3)))
        assertNull(firstDisabledChannel(ids, emptyMap()))
    }

    @Test
    fun exactAlarmNeedsGrantOnlyFromApi31() {
        assertTrue(shouldUseExactAlarm(26, canScheduleExactAlarms = false))
        assertTrue(shouldUseExactAlarm(30, canScheduleExactAlarms = false))
        assertFalse(shouldUseExactAlarm(31, canScheduleExactAlarms = false))
        assertTrue(shouldUseExactAlarm(31, canScheduleExactAlarms = true))
        assertFalse(shouldUseExactAlarm(36, canScheduleExactAlarms = false))
    }
}
