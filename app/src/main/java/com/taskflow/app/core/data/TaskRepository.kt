package com.taskflow.app.core.data

import kotlinx.coroutines.flow.Flow
import java.time.ZoneId
import java.util.UUID

class TaskRepository(private val taskDao: TaskDao) {
    val tasks: Flow<List<Task>> = taskDao.observeAll()

    suspend fun save(task: Task) = taskDao.upsert(task)

    suspend fun delete(id: String) = taskDao.delete(id)

    suspend fun moveTasksToProject(source: String, destination: String) =
        taskDao.moveTasksToProject(source, destination)

    /**
     * Marks [task] completed and, if it is recurring, inserts the single next
     * occurrence. Returns the spawned task so undo can delete it and restore
     * the exact pre-complete state.
     */
    suspend fun completeTask(
        task: Task,
        now: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        idGenerator: () -> String = { UUID.randomUUID().toString() },
    ): Task? {
        val completed = task.copy(isCompleted = true)
        taskDao.upsert(completed)
        // Never spawn a second next occurrence while an earlier spawned
        // one is still live (e.g. complete -> uncomplete -> complete, or
        // a double completion): one series, one live next occurrence.
        val hasLiveNext = taskDao.getSpawnedFrom(task.id).any { !it.isCompleted }
        val spawned = if (hasLiveNext) {
            null
        } else {
            nextOccurrenceTask(
                completed = completed,
                now = now,
                zone = zone,
                newId = idGenerator(),
            )
        }
        if (spawned != null) {
            taskDao.upsert(spawned)
        }
        return spawned
    }

    /**
     * Restores [task] to incomplete and removes any [spawnedNext] occurrence
     * that was created when [task] was completed.
     */
    suspend fun undoComplete(task: Task, spawnedNext: Task? = null) {
        taskDao.upsert(task.copy(isCompleted = false))
        if (spawnedNext != null) {
            taskDao.delete(spawnedNext.id)
        }
    }

    /**
     * Manual uncomplete (e.g. unchecking in Done, long after the undo
     * toast is gone): restores [task] to incomplete and removes the next
     * occurrence it spawned, so the series has one live copy again —
     * the same end state as toast Undo.
     *
     * The spawned occurrence is only removed while it is still
     * incomplete and still recurring. If it was already completed (the
     * series advanced further), deleted, or had its repeat turned off
     * (detached into a one-off), it is left alone and only [task] is
     * uncompleted. Likewise, if [task] itself no longer repeats, its
     * spawned occurrence is the live series and stays.
     *
     * Returns the removed occurrences so the caller can cancel their
     * reminders/notifications.
     */
    suspend fun uncompleteTask(task: Task): List<Task> {
        val current = taskDao.getAll().firstOrNull { it.id == task.id } ?: task
        taskDao.upsert(current.copy(isCompleted = false))
        if (current.repeatFrequency == RepeatFrequency.NONE) return emptyList()
        val removable = taskDao.getSpawnedFrom(current.id).filter {
            !it.isCompleted && it.repeatFrequency != RepeatFrequency.NONE
        }
        removable.forEach { taskDao.delete(it.id) }
        return removable
    }
}
