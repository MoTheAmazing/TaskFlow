package com.taskflow.app.core.data

import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {
    val tasks: Flow<List<Task>> = taskDao.observeAll()

    suspend fun save(task: Task) = taskDao.upsert(task)

    suspend fun delete(id: String) = taskDao.delete(id)

    suspend fun moveTasksToProject(source: String, destination: String) =
        taskDao.moveTasksToProject(source, destination)
}
