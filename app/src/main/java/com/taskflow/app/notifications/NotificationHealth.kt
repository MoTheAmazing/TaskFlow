package com.taskflow.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build

/**
 * Shared notification plumbing: channel ids, eager channel creation, and
 * exact-alarm scheduling with an inexact fallback.
 *
 * Channels used to be created only when the first notification fired, which
 * meant a channel the user had switched off was invisible to the Settings
 * health check (it only looked at the app-level permission). Creating them
 * eagerly lets the health check see per-channel importance.
 */
object NotificationHealth {
    const val TASK_REMINDERS_CHANNEL_ID = "task_reminders"
    const val DAILY_BRIEFS_CHANNEL_ID = "daily_task_briefs"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.createNotificationChannel(
            NotificationChannel(
                TASK_REMINDERS_CHANNEL_ID,
                "Task reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        notificationManager.createNotificationChannel(
            NotificationChannel(
                DAILY_BRIEFS_CHANNEL_ID,
                "Daily task briefs",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    /** First channel the user has switched off (importance NONE), if any. */
    fun disabledChannelId(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        ensureChannels(context)
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channelIds = listOf(TASK_REMINDERS_CHANNEL_ID, DAILY_BRIEFS_CHANNEL_ID)
        return firstDisabledChannel(
            channelIds,
            channelIds.associateWith { channelId ->
                notificationManager.getNotificationChannel(channelId)?.importance
            },
        )
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        return shouldUseExactAlarm(Build.VERSION.SDK_INT, alarmManager.canScheduleExactAlarms())
    }

    /**
     * Exact when allowed, inexact otherwise. Plain setAndAllowWhileIdle is
     * inexact: Android batches it and Doze can defer it well past the
     * intended lead time, so reminders could arrive late or effectively
     * never be noticed. SCHEDULE_EXACT_ALARM is user-granted on Android
     * 12+; until granted we keep the old behaviour rather than failing.
     */
    fun setAlarm(context: Context, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        if (canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }
}
