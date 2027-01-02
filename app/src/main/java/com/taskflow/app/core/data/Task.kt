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
)
