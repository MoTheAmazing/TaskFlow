package com.taskflow.app.core.backup

import com.taskflow.app.core.data.Priority
import com.taskflow.app.core.data.RepeatFrequency
import com.taskflow.app.core.data.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TaskBackupTest {
    private val sampleInstant = Instant.parse("2026-12-28T22:15:00Z")

    private val sampleTasks = listOf(
        Task(
            id = "task-1",
            title = "Write \"quarterly\" report",
            description = "Line 1\nLine 2\twith backslash \\ and emoji \uD83D\uDCDD",
            category = "Work",
            priority = Priority.HIGH,
            dueAt = 1767000000000L,
            hasDueTime = true,
            isCompleted = false,
            createdAt = 1766900000000L,
        ),
        Task(
            id = "task-2",
            title = "Buy groceries",
            description = "",
            category = "Personal",
            priority = Priority.NONE,
            dueAt = null,
            hasDueTime = false,
            isCompleted = true,
            createdAt = 1766800000000L,
        ),
        Task(
            id = "task-3",
            title = "Revise chapter 4",
            description = "Focus on graphs",
            category = "Study",
            priority = Priority.MEDIUM,
            dueAt = 1767052800000L,
            hasDueTime = false,
            isCompleted = false,
            createdAt = 1766850000000L,
            repeatFrequency = RepeatFrequency.WEEKLY,
            repeatInterval = 2,
            spawnedFromId = "task-1",
        ),
        Task(
            id = "task-4",
            title = "Rent",
            description = "",
            category = "Home",
            priority = Priority.NONE,
            dueAt = 1767052800000L,
            hasDueTime = false,
            isCompleted = false,
            createdAt = 1766850000000L,
            repeatFrequency = RepeatFrequency.MONTHLY,
            repeatInterval = 1,
            spawnedFromId = "task-3",
            repeatAnchorDay = 31,
        ),
    )

    private val sampleProjects = listOf("Home", "Personal", "Study", "Work")

    @Test
    fun defaultFileNameMatchesExpectedDateFormat() {
        assertEquals(
            "taskflow-backup-2026-12-28.json",
            defaultBackupFileName(LocalDate.of(2026, 12, 28)),
        )
    }

    @Test
    fun exportImportRoundTripPreservesEveryField() {
        val original = TaskBackupCodec.createBackup(
            tasks = sampleTasks,
            projects = sampleProjects,
            appVersion = "2.1.1",
            exportedAt = sampleInstant,
        )
        val json = TaskBackupCodec.encode(original)
        val parsed = TaskBackupCodec.decode(json)

        assertTrue("Expected valid backup, got $parsed", parsed is BackupParseResult.Valid)
        val restored = (parsed as BackupParseResult.Valid).backup

        assertEquals(BACKUP_FORMAT_VERSION, restored.formatVersion)
        assertEquals(sampleInstant.toString(), restored.exportedAt)
        assertEquals("2.1.1", restored.appVersion)
        assertEquals(sampleProjects, restored.projects)
        assertEquals(sampleTasks.size, restored.tasks.size)
        assertEquals(sampleTasks, restored.tasks.map { it.toTask() })
        assertNull(restored.tasks[1].dueAt)
        assertEquals(Priority.HIGH, restored.tasks[0].priority)
        assertTrue(restored.tasks[0].hasDueTime)
        assertFalse(restored.tasks[0].isCompleted)
    }

    @Test
    fun mergeSkipsExactDuplicatesAndRemapsCollidingIds() {
        val existing = listOf(
            Task(
                id = "dup-id",
                title = "Exact match",
                description = "Same body",
                category = "Work",
                priority = Priority.LOW,
                dueAt = 1767000000000L,
                hasDueTime = false,
                isCompleted = false,
                createdAt = 1000L,
            ),
            Task(
                id = "collide-id",
                title = "Existing task",
                description = "Keep me",
                category = "Personal",
                priority = Priority.MEDIUM,
                dueAt = null,
                hasDueTime = false,
                isCompleted = false,
                createdAt = 2000L,
            ),
        )
        val backup = TaskBackup(
            formatVersion = BACKUP_FORMAT_VERSION,
            exportedAt = sampleInstant.toString(),
            appVersion = "2.1.1",
            projects = listOf("work", "Errands"),
            tasks = listOf(
                // Exact duplicate with different id and case-different project name
                BackupTask(
                    id = "other-dup-id",
                    title = "Exact match",
                    description = "Same body",
                    category = "work",
                    priority = Priority.LOW,
                    dueAt = 1767000000000L,
                    hasDueTime = false,
                    isCompleted = false,
                    createdAt = 1000L,
                ),
                // Colliding id with different content -> must remap id
                BackupTask(
                    id = "collide-id",
                    title = "Different imported task",
                    description = "Imported body",
                    category = "Errands",
                    priority = Priority.HIGH,
                    dueAt = 1767100000000L,
                    hasDueTime = true,
                    isCompleted = false,
                    createdAt = 3000L,
                ),
                // Fresh task with no collision, linking to existing "Work" project case-insensitively
                BackupTask(
                    id = "fresh-id",
                    title = "New work task",
                    description = "",
                    category = "work",
                    priority = Priority.NONE,
                    dueAt = null,
                    hasDueTime = false,
                    isCompleted = false,
                    createdAt = 4000L,
                ),
            ),
        )

        val generated = ArrayDeque(listOf("collide-id", "remapped-1"))
        val plan = TaskBackupPlanner.plan(
            backup = backup,
            existingTasks = existing,
            existingProjects = listOf("Personal", "Work"),
            mode = ImportMode.MERGE,
            idGenerator = { generated.removeFirst() },
        )

        assertFalse(plan.replaceAll)
        assertEquals(1, plan.skippedDuplicates)
        assertEquals(1, plan.remappedIds)
        assertEquals(2, plan.tasksToInsert.size)
        assertEquals("remapped-1", plan.tasksToInsert[0].id)
        assertEquals("Errands", plan.tasksToInsert[0].category)
        assertEquals("fresh-id", plan.tasksToInsert[1].id)
        assertEquals("Work", plan.tasksToInsert[1].category)
        assertEquals(listOf("Personal", "Work", "Errands"), plan.projectsToSave)
    }

    @Test
    fun replacePlansFullOverwriteAndPreservesBackupIdsAndProjects() {
        val backup = TaskBackupCodec.createBackup(
            tasks = sampleTasks.take(2),
            projects = listOf("Custom"),
            appVersion = "2.1.1",
            exportedAt = sampleInstant,
        )

        val plan = TaskBackupPlanner.plan(
            backup = backup,
            existingTasks = listOf(sampleTasks[2]),
            existingProjects = listOf("Personal", "Study", "Work"),
            mode = ImportMode.REPLACE,
        )

        assertTrue(plan.replaceAll)
        assertEquals(0, plan.skippedDuplicates)
        assertEquals(0, plan.remappedIds)
        assertEquals(sampleTasks.take(2), plan.tasksToInsert)
        assertEquals(listOf("Personal", "Custom", "Work"), plan.projectsToSave)
    }

    @Test
    fun decodeRejectsEmptyCorruptAndTrailingGarbage() {
        assertInvalid("")
        assertInvalid("   \n\t  ")
        assertInvalid("{not valid json")
        assertInvalid("[]")
        assertInvalid("""{"formatVersion": 1} extra""")
        assertInvalid("""{"formatVersion": 1, "formatVersion": 1}""")
    }

    @Test
    fun decodeRejectsNewerAndUnsupportedFormatVersions() {
        val newerJson = """
            {
              "formatVersion": 99,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "9.0.0",
              "projects": ["Personal"],
              "tasks": []
            }
        """.trimIndent()
        val newerResult = TaskBackupCodec.decode(newerJson)
        assertTrue(newerResult is BackupParseResult.Invalid)
        assertTrue(
            (newerResult as BackupParseResult.Invalid).message.contains("newer", ignoreCase = true),
        )

        val zeroVersionJson = newerJson.replace("99", "0")
        assertInvalid(zeroVersionJson)
    }

    @Test
    fun decodeRejectsMissingFieldsInvalidPriorityAndDuplicateIds() {
        val missingDueAt = """
            {
              "formatVersion": 1,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.1.1",
              "projects": ["Personal"],
              "tasks": [
                {
                  "id": "a",
                  "title": "Test",
                  "description": "",
                  "category": "Personal",
                  "priority": "NONE",
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 1234
                }
              ]
            }
        """.trimIndent()
        assertInvalid(missingDueAt)

        val invalidPriority = """
            {
              "formatVersion": 1,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.1.1",
              "projects": ["Personal"],
              "tasks": [
                {
                  "id": "a",
                  "title": "Test",
                  "description": "",
                  "category": "Personal",
                  "priority": "URGENT",
                  "dueAt": null,
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 1234
                }
              ]
            }
        """.trimIndent()
        assertInvalid(invalidPriority)

        val duplicateTaskIds = """
            {
              "formatVersion": 1,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.1.1",
              "projects": ["Personal"],
              "tasks": [
                {
                  "id": "same-id",
                  "title": "One",
                  "description": "",
                  "category": "Personal",
                  "priority": "NONE",
                  "dueAt": null,
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 1
                },
                {
                  "id": "same-id",
                  "title": "Two",
                  "description": "",
                  "category": "Personal",
                  "priority": "NONE",
                  "dueAt": null,
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 2
                }
              ]
            }
        """.trimIndent()
        assertInvalid(duplicateTaskIds)

        val blankProject = """
            {
              "formatVersion": 1,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.1.1",
              "projects": ["  "],
              "tasks": []
            }
        """.trimIndent()
        assertInvalid(blankProject)
    }

    @Test
    fun backupFormatVersionIsBumpedForRecurrence() {
        assertEquals(2, BACKUP_FORMAT_VERSION)
    }

    @Test
    fun v1LegacyBackupWithoutRepeatFieldsImportsAsNonRecurring() {
        val v1Json = """
            {
              "formatVersion": 1,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.3",
              "projects": ["Personal"],
              "tasks": [
                {
                  "id": "legacy-1",
                  "title": "Old task",
                  "description": "",
                  "category": "Personal",
                  "priority": "NONE",
                  "dueAt": 1767052800000,
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 1766850000000
                }
              ]
            }
        """.trimIndent()

        val result = TaskBackupCodec.decode(v1Json)
        assertTrue("Expected valid v1 backup, got $result", result is BackupParseResult.Valid)
        val task = (result as BackupParseResult.Valid).backup.tasks.single().toTask()
        assertEquals(RepeatFrequency.NONE, task.repeatFrequency)
        assertEquals(1, task.repeatInterval)
        assertNull(task.repeatAnchorDay)
    }

    @Test
    fun decodeRejectsInvalidRepeatValues() {
        val badFrequency = """
            {
              "formatVersion": 2,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.4",
              "projects": ["Personal"],
              "tasks": [
                {
                  "id": "bad-1",
                  "title": "Task",
                  "description": "",
                  "category": "Personal",
                  "priority": "NONE",
                  "dueAt": null,
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 1,
                  "repeatFrequency": "HOURLY",
                  "repeatInterval": 1
                }
              ]
            }
        """.trimIndent()
        assertInvalid(badFrequency)

        val zeroInterval = badFrequency
            .replace("\"HOURLY\"", "\"DAILY\"")
            .replace("\"repeatInterval\": 1", "\"repeatInterval\": 0")
        assertInvalid(zeroInterval)
    }

    @Test
    fun mergeRemapsSpawnedFromIdWhenParentIdCollides() {
        val existing = listOf(
            Task(
                id = "parent-id",
                title = "Unrelated existing task",
                category = "Personal",
                createdAt = 500L,
            ),
        )
        val backup = TaskBackup(
            formatVersion = BACKUP_FORMAT_VERSION,
            exportedAt = sampleInstant.toString(),
            appVersion = "2.4",
            projects = listOf("Personal"),
            tasks = listOf(
                // Child listed before its parent on purpose.
                BackupTask(
                    id = "child-id",
                    title = "Gym",
                    description = "",
                    category = "Personal",
                    priority = Priority.NONE,
                    dueAt = 1767139200000L,
                    hasDueTime = false,
                    isCompleted = false,
                    createdAt = 2000L,
                    repeatFrequency = RepeatFrequency.WEEKLY,
                    repeatInterval = 1,
                    spawnedFromId = "parent-id",
                ),
                BackupTask(
                    id = "parent-id",
                    title = "Gym",
                    description = "",
                    category = "Personal",
                    priority = Priority.NONE,
                    dueAt = 1766534400000L,
                    hasDueTime = false,
                    isCompleted = true,
                    createdAt = 1000L,
                    repeatFrequency = RepeatFrequency.WEEKLY,
                    repeatInterval = 1,
                ),
                BackupTask(
                    id = "orphan-id",
                    title = "Orphan",
                    description = "",
                    category = "Personal",
                    priority = Priority.NONE,
                    dueAt = null,
                    hasDueTime = false,
                    isCompleted = false,
                    createdAt = 3000L,
                    spawnedFromId = "missing-parent",
                ),
            ),
        )

        val plan = TaskBackupPlanner.plan(
            backup = backup,
            existingTasks = existing,
            existingProjects = listOf("Personal"),
            mode = ImportMode.MERGE,
            idGenerator = { "remapped-parent" },
        )

        val byId = plan.tasksToInsert.associateBy { it.id }
        assertEquals("remapped-parent", byId.getValue("child-id").spawnedFromId)
        assertNull(byId.getValue("orphan-id").spawnedFromId)
    }

    @Test
    fun v2BackupWithoutSpawnedFromIdImportsWithNoLinkAndInvalidLinkRejected() {
        val noLinkJson = """
            {
              "formatVersion": 2,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.4",
              "projects": ["Personal"],
              "tasks": [
                {
                  "id": "early-v2",
                  "title": "Gym",
                  "description": "",
                  "category": "Personal",
                  "priority": "NONE",
                  "dueAt": 1767052800000,
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 1766850000000,
                  "repeatFrequency": "WEEKLY",
                  "repeatInterval": 1
                }
              ]
            }
        """.trimIndent()
        val result = TaskBackupCodec.decode(noLinkJson)
        assertTrue("Expected valid early v2 backup, got $result", result is BackupParseResult.Valid)
        assertNull((result as BackupParseResult.Valid).backup.tasks.single().spawnedFromId)

        assertInvalid(noLinkJson.replace(
            "\"repeatInterval\": 1",
            "\"repeatInterval\": 1, \"spawnedFromId\": 42",
        ))
        assertInvalid(noLinkJson.replace(
            "\"repeatInterval\": 1",
            "\"repeatInterval\": 1, \"spawnedFromId\": \"  \"",
        ))
    }

    @Test
    fun v2BackupWithoutAnchorImportsWithNullAnchorAndInvalidAnchorRejected() {
        val noAnchorJson = """
            {
              "formatVersion": 2,
              "exportedAt": "2026-12-28T22:15:00Z",
              "appVersion": "2.4",
              "projects": ["Personal"],
              "tasks": [
                {
                  "id": "early-v2-anchor",
                  "title": "Rent",
                  "description": "",
                  "category": "Personal",
                  "priority": "NONE",
                  "dueAt": 1767052800000,
                  "hasDueTime": false,
                  "isCompleted": false,
                  "createdAt": 1766850000000,
                  "repeatFrequency": "MONTHLY",
                  "repeatInterval": 1
                }
              ]
            }
        """.trimIndent()
        val result = TaskBackupCodec.decode(noAnchorJson)
        assertTrue("Expected valid early v2 backup, got $result", result is BackupParseResult.Valid)
        assertNull((result as BackupParseResult.Valid).backup.tasks.single().repeatAnchorDay)

        // Explicit null is fine; out-of-range or non-number anchors are not.
        val explicitNull = TaskBackupCodec.decode(
            noAnchorJson.replace(
                "\"repeatInterval\": 1",
                "\"repeatInterval\": 1, \"repeatAnchorDay\": null",
            ),
        )
        assertTrue(explicitNull is BackupParseResult.Valid)
        for (bad in listOf("0", "32", "\"31\"", "true")) {
            assertInvalid(noAnchorJson.replace(
                "\"repeatInterval\": 1",
                "\"repeatInterval\": 1, \"repeatAnchorDay\": $bad",
            ))
        }
    }

    @Test
    fun mergeDuplicateSignatureAccountsForAnchorDay() {
        val existing = listOf(
            Task(
                id = "existing-1",
                title = "Rent",
                category = "Home",
                dueAt = 1767052800000L,
                hasDueTime = false,
                createdAt = 1000L,
                repeatFrequency = RepeatFrequency.MONTHLY,
                repeatInterval = 1,
                repeatAnchorDay = null,
            ),
        )
        fun backupWithAnchor(anchor: Int?) = TaskBackup(
            formatVersion = BACKUP_FORMAT_VERSION,
            exportedAt = sampleInstant.toString(),
            appVersion = "2.4",
            projects = listOf("Home"),
            tasks = listOf(
                BackupTask(
                    id = "incoming-1",
                    title = "Rent",
                    description = "",
                    category = "Home",
                    priority = Priority.NONE,
                    dueAt = 1767052800000L,
                    hasDueTime = false,
                    isCompleted = false,
                    createdAt = 1000L,
                    repeatFrequency = RepeatFrequency.MONTHLY,
                    repeatInterval = 1,
                    repeatAnchorDay = anchor,
                ),
            ),
        )

        // Same content but a stored anchor: not an exact duplicate.
        val withAnchor = TaskBackupPlanner.plan(
            backup = backupWithAnchor(31),
            existingTasks = existing,
            existingProjects = listOf("Home"),
            mode = ImportMode.MERGE,
        )
        assertEquals(0, withAnchor.skippedDuplicates)
        assertEquals(31, withAnchor.tasksToInsert.single().repeatAnchorDay)

        // Identical including the (null) anchor: skipped as duplicate.
        val identical = TaskBackupPlanner.plan(
            backup = backupWithAnchor(null),
            existingTasks = existing,
            existingProjects = listOf("Home"),
            mode = ImportMode.MERGE,
        )
        assertEquals(1, identical.skippedDuplicates)
        assertTrue(identical.tasksToInsert.isEmpty())
    }

    private fun assertInvalid(json: String) {
        val result = TaskBackupCodec.decode(json)
        assertTrue("Expected Invalid for input:\n$json\nbut got $result", result is BackupParseResult.Invalid)
    }
}
