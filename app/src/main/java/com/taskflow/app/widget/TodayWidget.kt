package com.taskflow.app.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.unit.ColorProvider as FixedColorProvider
import com.taskflow.app.MainActivity
import com.taskflow.app.R
import com.taskflow.app.core.preferences.ColorTheme
import com.taskflow.app.core.preferences.ThemePreferences
import com.taskflow.app.ui.theme.taskflowColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

/**
 * Triggers updates for all placed Taskflow home screen widgets.
 *
 * Bumping [refreshSignal] ensures an already-active Glance session reloads
 * fresh tasks from [com.taskflow.app.core.data.TaskRepository], while [updateAll]
 * wakes up inactive sessions.
 */
object TodayWidgetUpdater {
    private val _refreshSignal = MutableStateFlow(0L)
    internal val refreshSignal: StateFlow<Long> = _refreshSignal

    suspend fun refresh(context: Context) {
        _refreshSignal.update { it + 1L }
        TodayWidget().updateAll(context.applicationContext)
    }
}

class TodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayWidget()
}

class TodayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext
        val preferences = ThemePreferences(appContext)
        val initialToken = TodayWidgetUpdater.refreshSignal.value
        val initialTasks = loadWidgetTasks(appContext)
        val initialAppearance = loadWidgetAppearance(preferences)

        val snapshotFlow = combine(
            TodayWidgetUpdater.refreshSignal
                .filter { it != initialToken }
                .map { loadWidgetTasks(appContext) }
                .onStart { emit(initialTasks) },
            combine(preferences.darkTheme, preferences.colorTheme) { darkTheme, colorTheme ->
                WidgetAppearance(darkTheme = darkTheme, colorTheme = colorTheme)
            },
        ) { tasks, appearance ->
            buildTodayWidgetSnapshot(allTasks = tasks, appearance = appearance)
        }.flowOn(Dispatchers.IO)

        val initialSnapshot = buildTodayWidgetSnapshot(
            allTasks = initialTasks,
            appearance = initialAppearance,
        )

        provideContent {
            val snapshot by snapshotFlow.collectAsState(initial = initialSnapshot)
            TodayWidgetContent(snapshot)
        }
    }
}

@Composable
private fun TodayWidgetContent(snapshot: TodayWidgetSnapshot) {
    val palette = widgetPalette(snapshot.appearance)
    val context = LocalContext.current
    val openApp = actionStartActivity(Intent(context, MainActivity::class.java))
    // Distinct data URIs per action: Glance wraps these in
    // PendingIntents, which Android conflates when intents differ
    // only by extras (Intent.filterEquals ignores extras).
    val addTask = actionStartActivity(widgetDeepLink(context, "taskflow://add"))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(palette.background)
            .cornerRadius(24.dp)
            .padding(14.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(openApp),
            ) {
                Text(
                    text = "Today",
                    style = TextStyle(
                        color = palette.onBackground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = snapshot.dateLabel,
                    style = TextStyle(
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
            if (snapshot.overdueCount > 0) {
                Box(
                    modifier = GlanceModifier
                        .background(palette.overdueBadgeBackground)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${snapshot.overdueCount} overdue",
                        style = TextStyle(
                            color = palette.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
            } else if (snapshot.totalTodayCount > 0) {
                Box(
                    modifier = GlanceModifier
                        .background(palette.countBadgeBackground)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${snapshot.totalTodayCount} left",
                        style = TextStyle(
                            color = palette.onPrimaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .size(32.dp)
                    .background(palette.primary)
                    .cornerRadius(16.dp)
                    .semantics { contentDescription = "Add task" }
                    .clickable(addTask),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_add),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(palette.onPrimary),
                    modifier = GlanceModifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (snapshot.tasks.isEmpty()) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .background(palette.surface)
                    // Concentric in the 24dp widget shell across its
                    // 14dp padding: 24 - 14 = 10 (was 16). Glance
                    // cornerRadius is circular-only, no squircle here.
                    .cornerRadius(10.dp)
                    .semantics { contentDescription = "Add task" }
                    .clickable(addTask)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_check),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(palette.primary),
                    modifier = GlanceModifier.size(26.dp),
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "All clear today",
                    style = TextStyle(
                        color = palette.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "Tap to plan a task",
                    style = TextStyle(
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                    ),
                    maxLines = 1,
                )
            }
        } else {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.Top,
            ) {
                snapshot.tasks.forEachIndexed { index, task ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                    WidgetTaskRow(
                        item = task,
                        palette = palette,
                        onClick = actionStartActivity(
                            widgetDeepLink(
                                context,
                                "taskflow://edit?id=${Uri.encode(task.id)}",
                            ),
                        ),
                    )
                }
                if (snapshot.overflowCount > 0) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .clickable(openApp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "+${snapshot.overflowCount} more in TaskFlow",
                            style = TextStyle(
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetTaskRow(
    item: WidgetTaskItem,
    palette: WidgetPalette,
    onClick: androidx.glance.action.Action,
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(palette.surface)
            // Concentric: 24dp shell - 14dp padding = 10 (was 12).
            .cornerRadius(10.dp)
            .semantics { contentDescription = "Edit task: ${item.title}" }
            .clickable(onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(8.dp)
                .background(if (item.isOverdue) palette.error else palette.primary)
                .cornerRadius(4.dp),
        ) {}
        Spacer(modifier = GlanceModifier.width(9.dp))
        Text(
            text = item.title,
            modifier = GlanceModifier.defaultWeight(),
            style = TextStyle(
                color = if (item.isOverdue) palette.error else palette.onSurface,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 1,
        )
        item.dueLabel?.let { label ->
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = label,
                style = TextStyle(
                    color = if (item.isOverdue) palette.error else palette.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = if (item.isOverdue) FontWeight.Bold else FontWeight.Normal,
                ),
                maxLines = 1,
            )
        }
    }
}

private data class WidgetPalette(
    val background: ColorProvider,
    val onBackground: ColorProvider,
    val surface: ColorProvider,
    val onSurface: ColorProvider,
    val onSurfaceVariant: ColorProvider,
    val primary: ColorProvider,
    val onPrimary: ColorProvider,
    val countBadgeBackground: ColorProvider,
    val onPrimaryContainer: ColorProvider,
    val error: ColorProvider,
    val overdueBadgeBackground: ColorProvider,
)

private fun widgetPalette(appearance: WidgetAppearance): WidgetPalette {
    val light = taskflowColorScheme(appearance.colorTheme, darkTheme = false)
    val dark = taskflowColorScheme(appearance.colorTheme, darkTheme = true)

    fun color(selector: (ColorScheme) -> Color): ColorProvider {
        val day = selector(light)
        val night = selector(dark)
        return when {
            appearance.colorTheme == ColorTheme.AMOLED_BLACK -> FixedColorProvider(night)
            appearance.darkTheme == true -> FixedColorProvider(night)
            appearance.darkTheme == false -> FixedColorProvider(day)
            else -> DayNightColorProvider(day = day, night = night)
        }
    }

    return WidgetPalette(
        background = color { it.background },
        onBackground = color { it.onBackground },
        surface = color { it.surface },
        onSurface = color { it.onSurface },
        onSurfaceVariant = color { it.onSurfaceVariant },
        primary = color { it.primary },
        onPrimary = color { it.onPrimary },
        countBadgeBackground = color { it.primaryContainer.copy(alpha = 0.85f) },
        onPrimaryContainer = color { it.onPrimaryContainer },
        error = color { it.error },
        overdueBadgeBackground = color { it.error.copy(alpha = 0.14f) },
    )
}

/** Explicit-component VIEW intent for a taskflow:// deep link. */
private fun widgetDeepLink(context: Context, uri: String): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .setData(Uri.parse(uri))
