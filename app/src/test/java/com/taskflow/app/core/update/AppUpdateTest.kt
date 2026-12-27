package com.taskflow.app.core.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateTest {
    @Test
    fun newerPatchMinorAndMajorAreUpdates() {
        assertTrue(AppUpdate.isNewer("2.0.1", "2.0.2"))
        assertTrue(AppUpdate.isNewer("2.0.1", "2.1.0"))
        assertTrue(AppUpdate.isNewer("2.0.1", "3.0.0"))
        assertTrue(AppUpdate.isNewer("1.12", "2.0"))
    }

    @Test
    fun sameOrOlderVersionsAreNotUpdates() {
        assertFalse(AppUpdate.isNewer("2.0.1", "2.0.1"))
        assertFalse(AppUpdate.isNewer("2.0.1", "2.0.0"))
        assertFalse(AppUpdate.isNewer("2.0.1", "1.12"))
        assertFalse(AppUpdate.isNewer("2.1", "2.0.9"))
    }

    @Test
    fun missingComponentsCountAsZero() {
        assertFalse(AppUpdate.isNewer("2.0", "2.0.0"))
        assertTrue(AppUpdate.isNewer("2.0", "2.0.1"))
        assertFalse(AppUpdate.isNewer("2", "2.0.0"))
    }

    @Test
    fun leadingVAndWhitespaceAreIgnored() {
        assertTrue(AppUpdate.isNewer("v2.0.1", " v2.0.2 "))
        assertFalse(AppUpdate.isNewer("2.0.2", "v2.0.1"))
    }

    @Test
    fun stableBeatsPrereleaseOfSameVersion() {
        assertTrue(AppUpdate.isNewer("2.1.0-beta.1", "2.1.0"))
        assertFalse(AppUpdate.isNewer("2.1.0", "2.1.0-beta.1"))
        assertTrue(AppUpdate.isNewer("2.0.1", "2.1.0-beta.1"))
    }

    @Test
    fun garbageComponentsDoNotCrash() {
        assertFalse(AppUpdate.isNewer("2.0.1", ""))
        assertFalse(AppUpdate.isNewer("2.0.1", "not-a-version"))
    }
}
