package com.taskflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskflow.app.core.data.Task
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
internal fun TodayScreen(
    tasks: List<Task>,
    allTasks: List<Task>,
    onComplete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onAdd: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = tasks.filter { task ->
        task.dueAt == null || task.dueAt.let { due -> isToday(due) || due < System.currentTimeMillis() }
    }
    val completedToday = allTasks.count { task ->
        task.isCompleted && (
            task.dueAt == null ||
                task.dueAt.let { due -> isToday(due) || due < System.currentTimeMillis() }
            )
    }
    val totalToday = today.size + completedToday
    val progress = if (totalToday == 0) 0f else completedToday.toFloat() / totalToday
    val animatedProgress by animateFloatAsState(progress, animationSpec = tween(600), label = "progress")
    val upcomingTasks = allTasks.filter {
        !it.isCompleted && it.dueAt != null && it.dueAt > System.currentTimeMillis() && !isToday(it.dueAt)
    }.sortedBy { it.dueAt }
    val upcoming = upcomingTasks.take(3)
    val nextTask = upcoming.firstOrNull()
    val nextTaskTime = nextTask?.dueAt?.let { formatDue(it, nextTask.hasDueTime) }
    val momentumTitle = when {
        totalToday > 0 -> "$completedToday of $totalToday done"
        nextTask != null -> "Nothing due today"
        else -> "All clear today"
    }
    val momentumDetail = when {
        totalToday == 0 && nextTask != null -> "Next up · ${nextTask.title} · ${nextTaskTime.orEmpty()}"
        totalToday == 0 -> "No tasks planned today or ahead."
        upcomingTasks.isNotEmpty() -> "${upcomingTasks.size} coming up · Next: ${nextTask?.title}"
        else -> "You’re building a good rhythm."
    }
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning,"
        in 12..16 -> "Good afternoon,"
        else -> "Good evening,"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    greeting,
                    fontSize = 29.sp,
                    lineHeight = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-1.1).sp,
                    color = colors.onBackground,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Make room for what matters.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.primaryContainer.copy(alpha = 0.7f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = colors.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "TODAY’S MOMENTUM",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = colors.onPrimary.copy(alpha = 0.72f),
                        )
                        AnimatedContent(
                            targetState = momentumTitle,
                            transitionSpec = {
                                (fadeIn(tween(170)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 })
                                    .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(170)) { -it / 4 })
                            },
                            label = "momentumTitle",
                        ) { title ->
                            Text(
                                title,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.5).sp,
                                color = colors.onPrimary,
                            )
                        }
                        AnimatedContent(
                            targetState = momentumDetail,
                            transitionSpec = {
                                (fadeIn(tween(180)) + slideInVertically(tween(230, easing = FastOutSlowInEasing)) { it / 4 })
                                    .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(170)) { -it / 4 })
                            },
                            label = "momentumDetail",
                        ) { detail ->
                            Text(
                                detail,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 17.sp,
                                color = colors.onPrimary.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (totalToday > 0) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            // Soft glow behind the ring: a blurred primary
                            // disc, decorative only.
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .uniformBlur(isBlurEnabled(LocalContext.current), 18.dp)
                                    .clip(CircleShape)
                                    .background(colors.onPrimary.copy(alpha = 0.35f)),
                            )
                            Canvas(Modifier.fillMaxSize()) {
                                val stroke = 5.dp.toPx()
                                drawArc(
                                    color = colors.onPrimary.copy(alpha = 0.2f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(stroke, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = colors.onPrimary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(stroke, cap = StrokeCap.Round),
                                )
                            }
                            Text("${(animatedProgress * 100).toInt()}%", color = colors.onPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .border(1.dp, colors.onPrimary.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (nextTask == null) Icons.Outlined.CheckCircle else Icons.Outlined.CalendarMonth,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
            }
        }
        if (tasks.isNotEmpty()) {
            item(key = "focus-header") {
                Row(
                    modifier = Modifier.animateItem(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your focus", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${tasks.size} ${if (tasks.size == 1) "task" else "tasks"} on your list",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onAdd) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add task", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            items(tasks, key = { it.id }) { task ->
                TaskCard(
                    task = task,
                    onComplete = { onComplete(task) },
                    onClick = { onEdit(task) },
                    onDelete = { onDelete(task) },
                    compact = true,
                    modifier = Modifier.animateItem(
                        fadeOutSpec = tween(240, easing = FastOutSlowInEasing),
                    ),
                )
            }
        } else if (upcoming.isEmpty()) {
            item(key = "empty-day-action") {
                TextButton(
                    onClick = onAdd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Plan a task", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (upcoming.isNotEmpty()) {
            item(key = "on-horizon") {
                Column(
                    modifier = Modifier.animateItem(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("On the horizon", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            items(upcoming, key = { "horizon-${it.id}" }) { task ->
                UpcomingPreview(
                    task,
                    onComplete = { onComplete(task) },
                    onClick = { onEdit(task) },
                    modifier = Modifier.animateItem(
                        fadeOutSpec = tween(240, easing = FastOutSlowInEasing),
                    ),
                )
            }
        }
    }
}
