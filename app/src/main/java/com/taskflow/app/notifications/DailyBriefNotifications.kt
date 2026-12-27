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
    private val themePreferences = ThemePreferences(appContext)

    suspend fun schedule() {
        cancel()
        scheduleNext(SLOT_MORNING, themePreferences.briefMorningMinutes.first())
        scheduleNext(SLOT_AFTERNOON, themePreferences.briefAfternoonMinutes.first())
    }

    fun cancel() {
        cancelSlot(SLOT_MORNING)
        cancelSlot(SLOT_AFTERNOON)
        // Alarms from before brief times were configurable used the hour as
        // both request code and data URI; clear those too.
        LEGACY_BRIEF_HOURS.forEach(::cancelLegacy)
    }

    fun scheduleNext(slot: Int, minutesAfterMidnight: Int) {
        val triggerAt = Calendar.getInstance().run {
            set(Calendar.HOUR_OF_DAY, minutesAfterMidnight / 60)
            set(Calendar.MINUTE, minutesAfterMidnight % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            timeInMillis
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_BASE + slot,
            briefIntent(slot),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        NotificationHealth.setAlarm(appContext, triggerAt, pendingIntent)
    }

    private fun cancelSlot(slot: Int) {
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_BASE + slot,
            briefIntent(slot),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun cancelLegacy(hour: Int) {
        val intent = Intent(appContext, DailyBriefReceiver::class.java)
            .setAction(ACTION_DAILY_BRIEF)
            .setData(Uri.parse("taskflow://daily-brief/$hour"))
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            hour,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun briefIntent(slot: Int): Intent =
        Intent(appContext, DailyBriefReceiver::class.java)
            .setAction(ACTION_DAILY_BRIEF)
            .setData(Uri.parse("taskflow://daily-brief/slot/$slot"))
            .putExtra(EXTRA_SLOT, slot)

    companion object {
        const val SLOT_MORNING = 0
        const val SLOT_AFTERNOON = 1
        const val ACTION_DAILY_BRIEF = "com.taskflow.app.notifications.DAILY_BRIEF"
        const val EXTRA_SLOT = "brief_slot"
        private const val REQUEST_CODE_BASE = 20_000
        private val LEGACY_BRIEF_HOURS = listOf(7, 16)
    }
}

class DailyBriefReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getIntExtra(EXTRA_SLOT, -1)
        if (slot != DailyBriefScheduler.SLOT_MORNING && slot != DailyBriefScheduler.SLOT_AFTERNOON) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val preferences = ThemePreferences(context)
                if (!preferences.dailyBriefEnabled.first()) {
                    DailyBriefScheduler(context).cancel()
                    return@launch
                }
                // Reschedule tomorrow first so the chain survives even if
                // showing this brief fails.
                val minutes = if (slot == DailyBriefScheduler.SLOT_MORNING) {
                    preferences.briefMorningMinutes.first()
                } else {
                    preferences.briefAfternoonMinutes.first()
                }
                DailyBriefScheduler(context).scheduleNext(slot, minutes)
                val database = Room.databaseBuilder(context, TaskDatabase::class.java, "taskflow.db").build()
                val tasks = try {
                    database.taskDao().getAll()
                } finally {
                    database.close()
                }
                showBrief(context, slot, tasks)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showBrief(context: Context, slot: Int, tasks: List<Task>) {
        NotificationHealth.ensureChannels(context)

        val dueToday = tasks.filter { !it.isCompleted && it.isForToday() }
        val summary = if (dueToday.isEmpty()) {
            "Nothing left to do today"
        } else {
            "${dueToday.size} ${if (dueToday.size == 1) "task" else "tasks"} left today"
        }
        val details = if (dueToday.isEmpty()) {
            summary
        } else {
            dailyBriefDetails(dueToday.map { it.title })
        }
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            // Brand colour: same blue as the launcher icon background, so
            // the status-bar check and shade accent match the app icon.
            .setColor(ContextCompat.getColor(context, R.color.ic_launcher_background))
            .setContentTitle(if (slot == DailyBriefScheduler.SLOT_MORNING) "Good morning" else "Your afternoon brief")
            .setContentText(summary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BASE + slot, notification)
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
        private const val CHANNEL_ID = NotificationHealth.DAILY_BRIEFS_CHANNEL_ID
        const val EXTRA_SLOT = "brief_slot"
        const val NOTIFICATION_ID_BASE = 10_000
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
                        // Do not filter on dueAt > now: date-only tasks store
                        // midnight, so that check cancelled today's 8:30 am
                        // reminder on every boot / app update / timezone
                        // change. schedule() itself only sets future alarms.
                        tasks.forEach { task ->
                            if (!task.isCompleted) {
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
                    } else {
                        DailyBriefScheduler(context).cancel()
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

private const val MAX_BRIEF_ITEMS = 5
private const val MAX_BRIEF_TITLE_CHARS = 60

/**
 * Expanded daily-brief body, capped so a long list cannot push the
 * notification past a readable height: at most [MAX_BRIEF_ITEMS] titles,
 * each collapsed to one line and ellipsised, then a "+N more" line for
 * anything hidden. The summary line already carries the full count.
 */
internal fun dailyBriefDetails(titles: List<String>): String {
    val shown = titles.take(MAX_BRIEF_ITEMS).map { title ->
        val oneLine = title.replace(Regex("\\s+"), " ").trim()
        if (oneLine.length > MAX_BRIEF_TITLE_CHARS) {
            oneLine.take(MAX_BRIEF_TITLE_CHARS - 1).trimEnd() + "\u2026"
        } else {
            oneLine
        }
    }
    val hidden = titles.size - shown.size
    val lines = if (hidden > 0) shown + "+$hidden more" else shown
    return lines.joinToString(separator = "\n")
}
