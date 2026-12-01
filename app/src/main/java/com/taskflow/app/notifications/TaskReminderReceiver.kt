package com.taskflow.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.core.data.Task

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: return
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Task reminders", NotificationManager.IMPORTANCE_DEFAULT),
            )
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Coming up")
            .setContentText(title)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(intent.getStringExtra(EXTRA_ID).hashCode(), notification)
        } catch (_: SecurityException) {
            // The user can revoke notification access after an alarm is scheduled.
        }
    }

    companion object {
        private const val CHANNEL_ID = "task_reminders"
        private const val EXTRA_ID = "task_id"
        private const val EXTRA_TITLE = "task_title"
    }
}

class TaskReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)

    fun schedule(task: Task) {
        cancel(task.id)
        val dueAt = task.dueAt ?: return
        val reminderAt = if (task.hasDueTime) dueAt else dueAt + DATE_ONLY_REMINDER_HOUR_MILLIS
        val triggerAt = reminderAt - REMINDER_LEAD_MILLIS
        if (triggerAt <= System.currentTimeMillis()) return

        val intent = Intent(appContext, TaskReminderReceiver::class.java)
            .putExtra("task_id", task.id)
            .putExtra("task_title", task.title)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            task.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }

    fun cancel(id: String) {
        val intent = Intent(appContext, TaskReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            id.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private companion object {
        const val REMINDER_LEAD_MILLIS = 30 * 60 * 1000L
        const val DATE_ONLY_REMINDER_HOUR_MILLIS = 9 * 60 * 60 * 1000L
    }
}
