package com.taskflow.app.ui

import com.taskflow.app.core.data.RepeatFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposerRepeatPickTest {
    private val monday = 1_800_000_000_000L
    private val mondayNineAm = monday + 9 * 60 * 60 * 1000L
    private val today = 1_799_000_000_000L

    @Test
    fun repeatOffKeepsShownDateAsOneOff() {
        // "Gym every monday": shown schedule is Monday + weekly, then
        // the user sets Repeat to None — the date must stay.
        val pick = composerRepeatPick(
            currentDueAt = monday,
            currentHasDueTime = false,
            currentInterval = 1,
            frequency = RepeatFrequency.NONE,
            todayStartMillis = today,
        )
        assertEquals(monday, pick.dueAt)
        assertFalse(pick.hasDueTime)
        assertEquals(RepeatFrequency.NONE, pick.repeatFrequency)
        assertEquals(1, pick.repeatInterval)
    }

    @Test
    fun repeatOffKeepsShownTimeOfDay() {
        val pick = composerRepeatPick(
            currentDueAt = mondayNineAm,
            currentHasDueTime = true,
            currentInterval = 2,
            frequency = RepeatFrequency.NONE,
            todayStartMillis = today,
        )
        assertEquals(mondayNineAm, pick.dueAt)
        assertTrue(pick.hasDueTime)
        assertEquals(1, pick.repeatInterval)
    }

    @Test
    fun repeatOffWithNoDateStaysDateless() {
        val pick = composerRepeatPick(
            currentDueAt = null,
            currentHasDueTime = false,
            currentInterval = 1,
            frequency = RepeatFrequency.NONE,
            todayStartMillis = today,
        )
        assertNull(pick.dueAt)
        assertFalse(pick.hasDueTime)
    }

    @Test
    fun repeatBackOnSnapshotsKeptDate() {
        val off = composerRepeatPick(
            currentDueAt = mondayNineAm,
            currentHasDueTime = true,
            currentInterval = 1,
            frequency = RepeatFrequency.NONE,
            todayStartMillis = today,
        )
        val backOn = composerRepeatPick(
            currentDueAt = off.dueAt,
            currentHasDueTime = off.hasDueTime,
            currentInterval = off.repeatInterval,
            frequency = RepeatFrequency.WEEKLY,
            todayStartMillis = today,
        )
        assertEquals(mondayNineAm, backOn.dueAt)
        assertTrue(backOn.hasDueTime)
        assertEquals(RepeatFrequency.WEEKLY, backOn.repeatFrequency)
        assertEquals(1, backOn.repeatInterval)
    }

    @Test
    fun repeatOnWithNoDateDefaultsToTodayAndSwitchingKeepsInterval() {
        val on = composerRepeatPick(
            currentDueAt = null,
            currentHasDueTime = false,
            currentInterval = 1,
            frequency = RepeatFrequency.DAILY,
            todayStartMillis = today,
        )
        assertEquals(today, on.dueAt)
        assertFalse(on.hasDueTime)

        val switched = composerRepeatPick(
            currentDueAt = monday,
            currentHasDueTime = false,
            currentInterval = 3,
            frequency = RepeatFrequency.MONTHLY,
            todayStartMillis = today,
        )
        assertEquals(monday, switched.dueAt)
        assertEquals(3, switched.repeatInterval)
    }
}
