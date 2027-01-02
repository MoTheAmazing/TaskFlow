package com.taskflow.app.core.backup

import com.taskflow.app.core.data.Priority
import com.taskflow.app.core.data.RepeatFrequency
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.data.normalizeRepeatInterval
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// Version 2 adds repeatFrequency and repeatInterval on tasks.
// Older app versions (v1) reject unknown formatVersion > 1 instead of silently dropping recurrence.
const val BACKUP_FORMAT_VERSION = 2
const val BACKUP_MIME_TYPE = "application/json"

fun defaultBackupFileName(date: LocalDate = LocalDate.now()): String =
    "taskflow-backup-$date.json"

/**
 * Serialisable snapshot of a [Task] matching every column in the Room entity.
 */
data class BackupTask(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val priority: Priority,
    val dueAt: Long?,
    val hasDueTime: Boolean,
    val isCompleted: Boolean,
    val createdAt: Long,
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val repeatInterval: Int = 1,
) {
    fun toTask(idOverride: String = id, categoryOverride: String = category): Task = Task(
        id = idOverride,
        title = title,
        description = description,
        category = categoryOverride,
        priority = priority,
        dueAt = dueAt,
        hasDueTime = hasDueTime,
        isCompleted = isCompleted,
        createdAt = createdAt,
        repeatFrequency = repeatFrequency,
        repeatInterval = normalizeRepeatInterval(repeatInterval),
    )

    companion object {
        fun fromTask(task: Task): BackupTask = BackupTask(
            id = task.id,
            title = task.title,
            description = task.description,
            category = task.category,
            priority = task.priority,
            dueAt = task.dueAt,
            hasDueTime = task.hasDueTime,
            isCompleted = task.isCompleted,
            createdAt = task.createdAt,
            repeatFrequency = task.repeatFrequency,
            repeatInterval = normalizeRepeatInterval(task.repeatInterval),
        )
    }
}

/**
 * Versioned TaskFlow backup document containing all tasks and saved projects.
 */
data class TaskBackup(
    val formatVersion: Int = BACKUP_FORMAT_VERSION,
    val exportedAt: String,
    val appVersion: String,
    val projects: List<String>,
    val tasks: List<BackupTask>,
)

sealed interface BackupParseResult {
    data class Valid(val backup: TaskBackup) : BackupParseResult
    data class Invalid(val message: String) : BackupParseResult
}

enum class ImportMode {
    MERGE,
    REPLACE,
}

data class ImportPlan(
    val mode: ImportMode,
    val tasksToInsert: List<Task>,
    val skippedDuplicates: Int,
    val remappedIds: Int,
    val projectsToSave: List<String>,
    val replaceAll: Boolean,
)

/** Content-only equality key used to skip exact duplicates during Merge. */
private data class TaskSignature(
    val title: String,
    val description: String,
    val category: String,
    val priority: Priority,
    val dueAt: Long?,
    val hasDueTime: Boolean,
    val isCompleted: Boolean,
    val createdAt: Long,
    val repeatFrequency: RepeatFrequency,
    val repeatInterval: Int,
)

private fun Task.signature(canonicalCategory: String = category): TaskSignature = TaskSignature(
    title = title,
    description = description,
    category = canonicalCategory,
    priority = priority,
    dueAt = dueAt,
    hasDueTime = hasDueTime,
    isCompleted = isCompleted,
    createdAt = createdAt,
    repeatFrequency = repeatFrequency,
    repeatInterval = normalizeRepeatInterval(repeatInterval),
)

private fun BackupTask.signature(canonicalCategory: String = category): TaskSignature = TaskSignature(
    title = title,
    description = description,
    category = canonicalCategory,
    priority = priority,
    dueAt = dueAt,
    hasDueTime = hasDueTime,
    isCompleted = isCompleted,
    createdAt = createdAt,
    repeatFrequency = repeatFrequency,
    repeatInterval = normalizeRepeatInterval(repeatInterval),
)

object TaskBackupCodec {
    fun createBackup(
        tasks: List<Task>,
        projects: List<String>,
        appVersion: String,
        exportedAt: Instant = Instant.now(),
    ): TaskBackup = TaskBackup(
        formatVersion = BACKUP_FORMAT_VERSION,
        exportedAt = exportedAt.toString(),
        appVersion = appVersion.ifBlank { "Unknown" },
        projects = projects.map { it.trim() }.filter { it.isNotBlank() }.distinct(),
        tasks = tasks.map(BackupTask::fromTask),
    )

    fun encode(backup: TaskBackup): String {
        val root = linkedMapOf<String, Any?>(
            "formatVersion" to backup.formatVersion,
            "exportedAt" to backup.exportedAt,
            "appVersion" to backup.appVersion,
            "projects" to backup.projects,
            "tasks" to backup.tasks.map { task ->
                linkedMapOf<String, Any?>(
                    "id" to task.id,
                    "title" to task.title,
                    "description" to task.description,
                    "category" to task.category,
                    "priority" to task.priority.name,
                    "dueAt" to task.dueAt,
                    "hasDueTime" to task.hasDueTime,
                    "isCompleted" to task.isCompleted,
                    "createdAt" to task.createdAt,
                    "repeatFrequency" to task.repeatFrequency.name,
                    "repeatInterval" to normalizeRepeatInterval(task.repeatInterval),
                )
            },
        )
        return BackupJson.encode(root)
    }

    fun decode(json: String): BackupParseResult {
        val rootAny = try {
            BackupJson.decode(json)
        } catch (e: BackupFormatException) {
            return BackupParseResult.Invalid("This file isn't valid JSON: ${e.message}")
        }
        val root = rootAny as? Map<*, *>
            ?: return BackupParseResult.Invalid("This file isn't a TaskFlow backup.")

        val formatVersionLong = root.requireLong("formatVersion")
            ?: return BackupParseResult.Invalid("Missing or invalid formatVersion.")
        if (formatVersionLong < 1L) {
            return BackupParseResult.Invalid("Unsupported backup format version: $formatVersionLong.")
        }
        if (formatVersionLong > BACKUP_FORMAT_VERSION) {
            return BackupParseResult.Invalid(
                "This backup uses format version $formatVersionLong, which is newer than this version of TaskFlow supports (version $BACKUP_FORMAT_VERSION). Update TaskFlow to import it.",
            )
        }

        val exportedAt = root.requireNonBlankString("exportedAt")
            ?: return BackupParseResult.Invalid("Missing or invalid exportedAt timestamp.")
        val appVersion = root.requireNonBlankString("appVersion")
            ?: return BackupParseResult.Invalid("Missing or invalid appVersion.")

        val rawProjects = root["projects"] as? List<*>
            ?: return BackupParseResult.Invalid("Missing or invalid projects list.")
        val projects = ArrayList<String>(rawProjects.size)
        rawProjects.forEachIndexed { index, item ->
            val name = (item as? String)?.trim()
            if (name.isNullOrBlank()) {
                return BackupParseResult.Invalid("Project at index $index must be a non-empty string.")
            }
            projects.add(name)
        }

        val rawTasks = root["tasks"] as? List<*>
            ?: return BackupParseResult.Invalid("Missing or invalid tasks list.")
        val tasks = ArrayList<BackupTask>(rawTasks.size)
        val seenIds = HashSet<String>(rawTasks.size)
        rawTasks.forEachIndexed { index, item ->
            val obj = item as? Map<*, *>
                ?: return BackupParseResult.Invalid("Task at index $index must be a JSON object.")
            val task = parseTask(obj, index)
                ?: return BackupParseResult.Invalid("Task at index $index is missing required fields or has invalid values.")
            if (!seenIds.add(task.id)) {
                return BackupParseResult.Invalid("Backup contains duplicate task ID \"${task.id}\".")
            }
            tasks.add(task)
        }

        return BackupParseResult.Valid(
            TaskBackup(
                formatVersion = formatVersionLong.toInt(),
                exportedAt = exportedAt,
                appVersion = appVersion,
                projects = projects,
                tasks = tasks,
            ),
        )
    }

    private fun parseTask(obj: Map<*, *>, @Suppress("UNUSED_PARAMETER") index: Int): BackupTask? {
        val id = obj.requireNonBlankString("id") ?: return null
        val title = (obj["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null // preserve exact title spacing
        val description = obj["description"] as? String ?: return null
        val category = obj.requireNonBlankString("category") ?: return null
        val priorityName = obj.requireNonBlankString("priority") ?: return null
        val priority = Priority.entries.firstOrNull { it.name == priorityName } ?: return null
        if (!obj.containsKey("dueAt")) return null
        val dueAtRaw = obj["dueAt"]
        val dueAt: Long? = when (dueAtRaw) {
            null -> null
            is Long -> dueAtRaw
            is Int -> dueAtRaw.toLong()
            else -> return null
        }
        val hasDueTime = obj["hasDueTime"] as? Boolean ?: return null
        val isCompleted = obj["isCompleted"] as? Boolean ?: return null
        val createdAt = obj.requireLong("createdAt") ?: return null
        val repeatFrequency = if (obj.containsKey("repeatFrequency")) {
            val freqName = obj.requireNonBlankString("repeatFrequency") ?: return null
            RepeatFrequency.entries.firstOrNull { it.name == freqName } ?: return null
        } else {
            RepeatFrequency.NONE
        }
        val repeatInterval = if (obj.containsKey("repeatInterval")) {
            val rawInterval = obj.requireLong("repeatInterval") ?: return null
            if (rawInterval < 1L || rawInterval > Int.MAX_VALUE) return null
            rawInterval.toInt()
        } else {
            1
        }

        return BackupTask(
            id = id,
            title = title,
            description = description,
            category = category,
            priority = priority,
            dueAt = dueAt,
            hasDueTime = hasDueTime,
            isCompleted = isCompleted,
            createdAt = createdAt,
            repeatFrequency = repeatFrequency,
            repeatInterval = repeatInterval,
        )
    }

    private fun Map<*, *>.requireNonBlankString(key: String): String? {
        val value = this[key] as? String ?: return null
        return value.trim().takeIf { it.isNotEmpty() }
    }

    private fun Map<*, *>.requireLong(key: String): Long? = when (val value = this[key]) {
        is Long -> value
        is Int -> value.toLong()
        else -> null
    }
}

/**
 * Pure planner that computes the exact Room + project changes for either
 * [ImportMode.MERGE] or [ImportMode.REPLACE] without mutating any state.
 */
object TaskBackupPlanner {
    fun plan(
        backup: TaskBackup,
        existingTasks: List<Task>,
        existingProjects: List<String>,
        mode: ImportMode,
        idGenerator: () -> String = { UUID.randomUUID().toString() },
    ): ImportPlan = when (mode) {
        ImportMode.MERGE -> planMerge(backup, existingTasks, existingProjects, idGenerator)
        ImportMode.REPLACE -> planReplace(backup)
    }

    private fun planMerge(
        backup: TaskBackup,
        existingTasks: List<Task>,
        existingProjects: List<String>,
        idGenerator: () -> String,
    ): ImportPlan {
        // Canonical project name lookup (case-insensitive) so existing
        // project names win and task categories stay linked to them.
        val canonicalProjects = LinkedHashMap<String, String>()
        fun registerProject(raw: String): String {
            val trimmed = raw.trim().ifBlank { "Personal" }
            val key = trimmed.lowercase()
            return canonicalProjects.getOrPut(key) { trimmed }
        }

        registerProject("Personal")
        existingProjects.forEach(::registerProject)
        existingTasks.forEach { registerProject(it.category) }
        backup.projects.forEach(::registerProject)

        val usedIds = existingTasks.mapTo(HashSet()) { it.id }
        val knownSignatures = existingTasks.mapTo(HashSet()) { task ->
            task.signature(canonicalCategory = registerProject(task.category))
        }

        val tasksToInsert = ArrayList<Task>(backup.tasks.size)
        var skippedDuplicates = 0
        var remappedIds = 0

        for (incoming in backup.tasks) {
            val canonicalCategory = registerProject(incoming.category)
            val signature = incoming.signature(canonicalCategory = canonicalCategory)
            if (signature in knownSignatures) {
                skippedDuplicates++
                continue
            }

            val resolvedId = if (incoming.id in usedIds) {
                remappedIds++
                var candidate = idGenerator()
                while (candidate in usedIds) {
                    candidate = idGenerator()
                }
                candidate
            } else {
                incoming.id
            }

            usedIds.add(resolvedId)
            knownSignatures.add(signature)
            tasksToInsert.add(incoming.toTask(idOverride = resolvedId, categoryOverride = canonicalCategory))
        }

        return ImportPlan(
            mode = ImportMode.MERGE,
            tasksToInsert = tasksToInsert,
            skippedDuplicates = skippedDuplicates,
            remappedIds = remappedIds,
            projectsToSave = canonicalProjects.values.toList(),
            replaceAll = false,
        )
    }

    private fun planReplace(backup: TaskBackup): ImportPlan {
        val canonicalProjects = LinkedHashMap<String, String>()
        fun registerProject(raw: String): String {
            val trimmed = raw.trim().ifBlank { "Personal" }
            val key = trimmed.lowercase()
            return canonicalProjects.getOrPut(key) { trimmed }
        }

        registerProject("Personal")
        backup.projects.forEach(::registerProject)
        val tasksToInsert = backup.tasks.map { task ->
            val category = registerProject(task.category)
            task.toTask(categoryOverride = category)
        }

        return ImportPlan(
            mode = ImportMode.REPLACE,
            tasksToInsert = tasksToInsert,
            skippedDuplicates = 0,
            remappedIds = 0,
            projectsToSave = canonicalProjects.values.toList(),
            replaceAll = true,
        )
    }
}
