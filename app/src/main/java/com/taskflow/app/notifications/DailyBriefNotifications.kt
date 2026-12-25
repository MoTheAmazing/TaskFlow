package com.taskflow.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.room.Room
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.data.TaskDatabase
import com.taskflow.app.core.preferences.ThemePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

class DailyBriefScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun schedule() {
        BRIEF_HOURS.forEach { hour ->
            cancel(hour)
            scheduleNext(hour)
        }
    }

    fun cancel() {
        BRIEF_HOURS.forEach(::cancel)
    }

    fun scheduleNext(hour: Int) {
        val triggerAt = Calendar.getInstance().run {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            timeInMillis
        }
        val intent = briefIntent(hour)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            hour,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    private fun cancel(hour: Int) {
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            hour,
            briefIntent(hour),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun briefIntent(hour: Int): Intent =
        Intent(appContext, DailyBriefReceiver::class.java)
            .setAction(ACTION_DAILY_BRIEF)
            .setData(Uri.parse("taskflow://daily-brief/$hour"))
            .putExtra(EXTRA_HOUR, hour)

    private companion object {
        const val ACTION_DAILY_BRIEF = "com.taskflow.app.notifications.DAILY_BRIEF"
        const val EXTRA_HOUR = "brief_hour"
        val BRIEF_HOURS = listOf(7, 16)
    }
}

class DailyBriefReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val hour = intent.getIntExtra(EXTRA_HOUR, -1)
        if (hour !in BRIEF_HOURS) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (!ThemePreferences(context).dailyBriefEnabled.first()) return@launch
                val database = Room.databaseBuilder(context, TaskDatabase::class.java, "taskflow.db").build()
                val tasks = try {
                    database.taskDao().getAll()
                } finally {
                    database.close()
                }
                showBrief(context, hour, tasks)
                DailyBriefScheduler(context).scheduleNext(hour)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showBrief(context: Context, hour: Int, tasks: List<Task>) {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Daily task briefs", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }

        val dueToday = tasks.filter { !it.isCompleted && it.isForToday() }
        val summary = if (dueToday.isEmpty()) {
            "Nothing left to do today"
        } else {
            "${dueToday.size} ${if (dueToday.size == 1) "task" else "tasks"} left today"
        }
        val details = if (dueToday.isEmpty()) {
            summary
        } else {
            dueToday.joinToString(separator = "\n") { it.title }
        }
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (hour == 7) "Good morning" else "Your afternoon brief")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BASE + hour, notification)
        } catch (_: SecurityException) {
            // The user can revoke notification access after daily briefs are enabled.
        }
    }

    private fun Task.isForToday(): Boolean {
        val dueAt = dueAt ?: return true
        val startOfTomorrow = LocalDate.now()
            .plusDays(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        return dueAt < startOfTomorrow
    }

    private companion object {
        const val CHANNEL_ID = "daily_task_briefs"
        const val EXTRA_HOUR = "brief_hour"
        const val NOTIFICATION_ID_BASE = 10_000
        const val ACTION_DAILY_BRIEF = "com.taskflow.app.notifications.DAILY_BRIEF"
        val BRIEF_HOURS = setOf(7, 16)
    }
}

class NotificationRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val database = Room.databaseBuilder(context, TaskDatabase::class.java, "taskflow.db").build()
                try {
                    val tasks = database.taskDao().getAll()
                    val taskScheduler = TaskReminderScheduler(context)
                    if (ThemePreferences(context).taskRemindersEnabled.first()) {
                        val now = System.currentTimeMillis()
                        tasks.forEach { task ->
                            if (!task.isCompleted && (task.dueAt ?: 0L) > now) {
                                taskScheduler.schedule(task)
                            } else {
                                taskScheduler.cancel(task.id)
                            }
                        }
                    } else {
                        tasks.forEach { task -> taskScheduler.cancel(task.id) }
                    }
                    if (ThemePreferences(context).dailyBriefEnabled.first()) {
                        DailyBriefScheduler(context).schedule()
                    }
                } finally {
                    database.close()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
