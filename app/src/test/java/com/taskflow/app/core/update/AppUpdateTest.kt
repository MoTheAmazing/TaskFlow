package com.taskflow.app.core.update

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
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

    @Test
    fun autoCheckRespectsSwitchAndInterval() {
        val interval = AppUpdate.AUTO_CHECK_INTERVAL_MS
        assertTrue(AppUpdate.shouldAutoCheck(true, 0L, interval))
        assertTrue(AppUpdate.shouldAutoCheck(true, 1000L, 1000L + interval))
        assertFalse(AppUpdate.shouldAutoCheck(true, 1000L, 1000L + interval - 1))
        // Off means off, however stale the last check is.
        assertFalse(AppUpdate.shouldAutoCheck(false, 0L, interval * 365))
    }

    @Test
    fun digestParsingRequiresFullSha256() {
        val hex = "a".repeat(64)
        assertEquals(hex, AppUpdate.parseSha256Digest("sha256:$hex"))
        assertEquals(hex, AppUpdate.parseSha256Digest(hex.uppercase()))
        assertNull(AppUpdate.parseSha256Digest(null))
        assertNull(AppUpdate.parseSha256Digest(""))
        assertNull(AppUpdate.parseSha256Digest("sha256:abc123"))
        assertNull(AppUpdate.parseSha256Digest("md5:" + "a".repeat(64)))
    }

    @Test
    fun missingDigestBlocksDownload() {
        val base = UpdateInfo(
            version = "2.2",
            notes = "",
            downloadUrl = "https://example.invalid/TaskFlow-v2.2.apk",
            sizeBytes = 123L,
            sha256 = null,
        )
        assertNotNull(AppUpdate.downloadBlockReason(base))
        assertNull(AppUpdate.downloadBlockReason(base.copy(sha256 = "b".repeat(64))))
    }

    @Test
    fun conditionalHeadersCarryStoredEtagOnly() {
        assertEquals(
            mapOf("If-None-Match" to "W/\"abc\""),
            AppUpdate.conditionalHeaders("W/\"abc\""),
        )
        assertTrue(AppUpdate.conditionalHeaders(null).isEmpty())
        assertTrue(AppUpdate.conditionalHeaders("").isEmpty())
    }

    @Test
    fun cacheCleanupDeletesApksButKeepsTheRest() {
        val dir = Files.createTempDirectory("taskflow-updates").toFile()
        try {
            val old = File(dir, "TaskFlow-v2.0.apk").apply { writeText("old") }
            val preview = File(dir, "TaskFlow-preview-1-abc.apk").apply { writeText("p") }
            val keep = File(dir, "TaskFlow-v2.1.apk").apply { writeText("new") }
            val other = File(dir, "notes.txt").apply { writeText("keep me") }

            assertEquals(2, AppUpdate.cleanUpdateApks(dir, keep = keep))
            assertFalse(old.exists())
            assertFalse(preview.exists())
            assertTrue(keep.exists())
            assertTrue(other.exists())

            // No keep: every APK goes, other files still untouched.
            assertEquals(1, AppUpdate.cleanUpdateApks(dir))
            assertFalse(keep.exists())
            assertTrue(other.exists())
            assertEquals(0, AppUpdate.cleanUpdateApks(File(dir, "missing")))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun developerModeHiddenByDefaultAndKeptForPreviewUsers() {
        // Nothing stored, preview builds off: hidden.
        assertFalse(resolveDeveloperModeEnabled(stored = null, previewBuildsEnabled = false))
        // Nothing stored, preview builds already on: stays visible.
        assertTrue(resolveDeveloperModeEnabled(stored = null, previewBuildsEnabled = true))
        // Stored choice always wins, either way.
        assertTrue(resolveDeveloperModeEnabled(stored = true, previewBuildsEnabled = false))
        assertFalse(resolveDeveloperModeEnabled(stored = false, previewBuildsEnabled = true))
    }
}
