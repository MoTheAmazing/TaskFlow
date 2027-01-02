package com.taskflow.app.widget

import android.content.Context
import androidx.room.Room
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.data.TaskDatabase
import com.taskflow.app.core.data.TaskRepository
import com.taskflow.app.core.preferences.ColorTheme
import com.taskflow.app.core.preferences.ThemePreferences
import com.taskflow.app.ui.isOverdue
import com.taskflow.app.ui.isToday
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal const val MAX_WIDGET_TASKS = 5

/** Tasks that fit at a given widget size; 2x2 (~110dp) shows two. */
internal fun widgetTaskLimit(widthDp: Float, heightDp: Float): Int = when {
    heightDp < 150f -> 2
    heightDp < 210f -> 3
    heightDp < 270f -> 4
    else -> MAX_WIDGET_TASKS
}

internal fun widgetIsCompact(widthDp: Float, heightDp: Float): Boolean =
    widthDp < 200f || heightDp < 170f

internal data class WidgetAppearance(
    val darkTheme: Boolean? = null,
    val colorTheme: ColorTheme = ColorTheme.BLUE,
)

internal data class WidgetTaskItem(
    val id: String,
    val title: String,
    val dueLabel: String?,
    val isOverdue: Boolean,
)

internal data class TodayWidgetSnapshot(
    val dateLabel: String,
    val overdueCount: Int,
    val totalTodayCount: Int,
    val tasks: List<WidgetTaskItem>,
    val overflowCount: Int,
    val appearance: WidgetAppearance,
)

internal suspend fun loadWidgetTasks(context: Context): List<Task> = withContext(Dispatchers.IO) {
    val appContext = context.applicationContext
    val database = Room.databaseBuilder(appContext, TaskDatabase::class.java, "taskflow.db").addMigrations(TaskDatabase.MIGRATION_1_2, TaskDatabase.MIGRATION_2_3).build()
    try {
        TaskRepository(database.taskDao()).tasks.first()
    } finally {
        database.close()
    }
}

internal suspend fun loadWidgetAppearance(preferences: ThemePreferences): WidgetAppearance =
    WidgetAppearance(
        darkTheme = preferences.darkTheme.first(),
        colorTheme = preferences.colorTheme.first(),
    )

internal fun buildTodayWidgetSnapshot(
    allTasks: List<Task>,
    appearance: WidgetAppearance,
    nowMillis: Long = System.currentTimeMillis(),
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): TodayWidgetSnapshot {
    val todayTasks = allTasks.filter { task ->
        !task.isCompleted && (
            task.dueAt == null ||
                isToday(task.dueAt) ||
                task.dueAt < nowMillis
            )
    }

    val ranked = todayTasks
        .map { task ->
            val overdue = task.dueAt?.let { isOverdue(it, task.hasDueTime, task.isCompleted) } == true
            task to overdue
        }
        .sortedWith(
            compareBy<Pair<Task, Boolean>>(
                { (_, overdue) -> !overdue },
                { (task, _) -> task.dueAt == null },
                { (task, _) -> task.dueAt ?: Long.MAX_VALUE },
                { (task, _) -> -task.createdAt },
            ),
        )

    val overdueCount = ranked.count { (_, overdue) -> overdue }
    val visible = ranked.take(MAX_WIDGET_TASKS).map { (task, overdue) ->
        WidgetTaskItem(
            id = task.id,
            title = task.title,
            dueLabel = task.dueAt?.let { formatCompactWidgetDue(it, task.hasDueTime, today, zoneId) },
            isOverdue = overdue,
        )
    }

    val dateLabel = today.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))

    return TodayWidgetSnapshot(
        dateLabel = dateLabel,
        overdueCount = overdueCount,
        totalTodayCount = ranked.size,
        tasks = visible,
        overflowCount = (ranked.size - visible.size).coerceAtLeast(0),
        appearance = appearance,
    )
}

internal fun formatCompactWidgetDue(
    timestamp: Long,
    hasTime: Boolean,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    val dateTime = Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDateTime()
    val date = dateTime.toLocalDate()
    val locale = Locale.getDefault()
    return when {
        date == today && hasTime -> dateTime.format(DateTimeFormatter.ofPattern("h:mm a", locale))
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("d MMM", locale))
    }
}
