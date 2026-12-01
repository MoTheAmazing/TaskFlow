package com.taskflow.app.core.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class TaskConverters {
    @TypeConverter
    fun priorityFromStorage(value: String): Priority = Priority.valueOf(value)

    @TypeConverter
    fun priorityToStorage(value: Priority): String = value.name
}

@Database(entities = [Task::class], version = 1, exportSchema = false)
@TypeConverters(TaskConverters::class)
abstract class TaskDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}
