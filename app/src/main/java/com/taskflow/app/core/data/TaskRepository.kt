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
        val spawned = nextOccurrenceTask(
            completed = completed,
            now = now,
            zone = zone,
            newId = idGenerator(),
        )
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
}
