package com.taskflow.app.core.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class TaskConverters {
    @TypeConverter
    fun priorityFromStorage(value: String): Priority = Priority.valueOf(value)

    @TypeConverter
    fun priorityToStorage(value: Priority): String = value.name

    @TypeConverter
    fun repeatFrequencyFromStorage(value: String): RepeatFrequency =
        RepeatFrequency.entries.firstOrNull { it.name == value } ?: RepeatFrequency.NONE

    @TypeConverter
    fun repeatFrequencyToStorage(value: RepeatFrequency): String = value.name
}

@Database(entities = [Task::class], version = 2, exportSchema = false)
@TypeConverters(TaskConverters::class)
abstract class TaskDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN repeatFrequency TEXT NOT NULL DEFAULT 'NONE'",
                )
                db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN repeatInterval INTEGER NOT NULL DEFAULT 1",
                )
                db.execSQL(
                    "ALTER TABLE tasks ADD COLUMN spawnedFromId TEXT",
                )
            }
        }
    }
}
