package com.taskflow.app.core.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Priority {
    NONE,
    LOW,
    MEDIUM,
    HIGH,
}

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val category: String = "Personal",
    val priority: Priority = Priority.NONE,
    val dueAt: Long? = null,
    val hasDueTime: Boolean = false,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val repeatInterval: Int = 1,
    /**
     * Id of the completed occurrence that spawned this task, or null for
     * tasks that were not spawned by completing a recurring task. Lets
     * uncompleting the original find and remove this next occurrence
     * instead of leaving two live copies of the series.
     */
    val spawnedFromId: String? = null,
)
