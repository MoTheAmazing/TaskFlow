package com.taskflow.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.room.Room
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.data.TaskDatabase
import com.taskflow.app.core.preferences.ThemePreferences
import com.taskflow.app.widget.TodayWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_ID) ?: return
        if (intent.action == ACTION_COMPLETE) {
            completeTask(context, taskId)
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!ThemePreferences(context).taskRemindersEnabled.first()) return@launch
                // Re-read the task: it may have been completed, deleted, or
                // renamed after the alarm was scheduled.
                val database = Room.databaseBuilder(context, TaskDatabase::class.java, "taskflow.db").build()
                val task = try {
                    database.taskDao().getAll().firstOrNull { it.id == taskId }
                } finally {
                    database.close()
                }
                if (task == null || task.isCompleted) return@launch
                showReminder(context, taskId, task.title)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showReminder(context: Context, taskId: String, title: String) {
        NotificationHealth.ensureChannels(context)

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val completeTask = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            Intent(context, TaskReminderReceiver::class.java)
                .setAction(ACTION_COMPLETE)
                .setData(Uri.parse("taskflow://task/$taskId/complete"))
                .putExtra(EXTRA_ID, taskId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            // Brand colour: same blue as the launcher icon background, so
            // the status-bar check and shade accent match the app icon.
            .setColor(ContextCompat.getColor(context, R.color.ic_launcher_background))
            .setContentTitle("Coming up")
            .setContentText(title)
            .setContentIntent(openApp)
            .addAction(R.drawable.ic_notification, "Complete", completeTask)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(taskId.hashCode(), notification)
        } catch (_: SecurityException) {
            // The user can revoke notification access after an alarm is scheduled.
        }
    }

    private fun completeTask(context: Context, taskId: String) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val database = Room.databaseBuilder(context, TaskDatabase::class.java, "taskflow.db").build()
                try {
                    database.taskDao().complete(taskId)
                } finally {
                    database.close()
                }
                TaskReminderScheduler(context).cancel(taskId)
                NotificationManagerCompat.from(context).cancel(taskId.hashCode())
                TodayWidgetUpdater.refresh(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = NotificationHealth.TASK_REMINDERS_CHANNEL_ID
        private const val EXTRA_ID = "task_id"
        private const val EXTRA_TITLE = "task_title"
        const val ACTION_COMPLETE = "com.taskflow.app.notifications.COMPLETE_TASK"
    }
}

class TaskReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val themePreferences = ThemePreferences(appContext)

    suspend fun schedule(task: Task) {
        cancel(task.id)
        if (!themePreferences.taskRemindersEnabled.first()) return
        val dueAt = task.dueAt ?: return
        // Date-only tasks remind at 9 am wall-clock on the due date (not
        // midnight + 9h, which lands at 8/10 am across a DST change).
        val reminderAt = if (task.hasDueTime) dueAt else dueAt.atHour(DATE_ONLY_REMINDER_HOUR)
        val now = System.currentTimeMillis()
        val twoDayReminderAt = reminderAt.calendarDaysBefore(TWO_DAY_LEAD_DAYS)
        if (twoDayReminderAt > now) schedule(task, twoDayReminderAt, REMINDER_TWO_DAYS)

        val leadMinutes = themePreferences.reminderLead.first().minutes
        val finalReminderAt = reminderAt - leadMinutes * 60_000L
        when {
            finalReminderAt > now -> schedule(task, finalReminderAt, REMINDER_BEFORE_DUE)
            // Timed task created/edited inside its lead window (e.g. due in
            // 10 minutes with a 30-minute lead): remind almost immediately
            // instead of never. Date-only tasks created after 8:30 am stay
            // quiet; the daily brief covers those.
            task.hasDueTime && dueAt > now ->
                schedule(task, now + IMMEDIATE_REMINDER_DELAY_MILLIS, REMINDER_BEFORE_DUE)
        }
    }

    fun cancel(id: String) {
        cancel(id, REMINDER_TWO_DAYS)
        cancel(id, REMINDER_BEFORE_DUE)

        val oldPendingIntent = PendingIntent.getBroadcast(
            appContext,
            id.hashCode(),
            Intent(appContext, TaskReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        oldPendingIntent?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun schedule(task: Task, triggerAt: Long, reminderType: String) {
        val intent = Intent(appContext, TaskReminderReceiver::class.java)
            .setAction(ACTION_SHOW_REMINDER)
            .setData(Uri.parse("taskflow://task/${task.id}/$reminderType"))
            .putExtra("task_id", task.id)
            .putExtra("task_title", task.title)
        val alarmIntent = PendingIntent.getBroadcast(
            appContext,
            reminderRequestCode(task.id, reminderType),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        NotificationHealth.setAlarm(appContext, triggerAt, alarmIntent)
    }

    private fun cancel(id: String, reminderType: String) {
        val pendingIntent = reminderPendingIntent(id, reminderType, PendingIntent.FLAG_NO_CREATE) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun reminderPendingIntent(id: String, reminderType: String, flag: Int): PendingIntent? {
        val intent = Intent(appContext, TaskReminderReceiver::class.java)
            .setAction(ACTION_SHOW_REMINDER)
            .setData(Uri.parse("taskflow://task/$id/$reminderType"))
        return PendingIntent.getBroadcast(
            appContext,
            reminderRequestCode(id, reminderType),
            intent,
            flag or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun reminderRequestCode(id: String, reminderType: String): Int =
        31 * id.hashCode() + reminderType.hashCode()

    private companion object {
        const val ACTION_SHOW_REMINDER = "com.taskflow.app.notifications.SHOW_TASK_REMINDER"
        const val REMINDER_TWO_DAYS = "two-days"
        const val REMINDER_BEFORE_DUE = "before-due"
        const val TWO_DAY_LEAD_DAYS = 2
        const val DATE_ONLY_REMINDER_HOUR = 9
        const val IMMEDIATE_REMINDER_DELAY_MILLIS = 5_000L
    }
}

private fun Long.atHour(hour: Int): Long =
    Calendar.getInstance().apply {
        timeInMillis = this@atHour
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

private fun Long.calendarDaysBefore(days: Int): Long =
    Calendar.getInstance().apply {
        timeInMillis = this@calendarDaysBefore
        add(Calendar.DAY_OF_YEAR, -days)
    }.timeInMillis
