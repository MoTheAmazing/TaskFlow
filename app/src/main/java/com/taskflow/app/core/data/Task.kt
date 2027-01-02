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
    /**
     * Original day-of-month a MONTHLY/YEARLY series is anchored to
     * (1..31), so month-end clamping does not drift: a Jan 31 monthly
     * task spawns Feb 28, then Mar 31 again, and a Feb 29 yearly task
     * returns to Feb 29 in leap years. Null for other frequencies and
     * for recurring tasks created before this column existed; those
     * derive the anchor from their current due day when they spawn.
     */
    val repeatAnchorDay: Int? = null,
)
