package com.taskflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.core.calendar.CalendarEvent
import com.taskflow.app.core.calendar.mergeCalendarTimeline
import com.taskflow.app.core.calendar.occursOn
import com.taskflow.app.core.data.Task
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun UpcomingCalendarScreen(
    tasks: List<Task>,
    calendarEnabled: Boolean,
    onComplete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit,
) {
    val zone = ZoneId.systemDefault()
    var selectedDateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val selectedDate = runCatching { LocalDate.parse(selectedDateText) }.getOrElse { LocalDate.now() }
    val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weekEnd = weekStart.plusDays(7)
    val events = rememberCalendarEvents(weekStart.minusDays(7), weekEnd.plusDays(7), calendarEnabled)
    val colors = MaterialTheme.colorScheme
    val locale = Locale.getDefault()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp)
            .padding(top = topContentPadding(marginBelowBar = 16.dp), bottom = FEED_BOTTOM_CLEARANCE)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Coming up", style = MaterialTheme.typography.headlineMedium)
            Text(
                "A little preparation goes a long way.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { selectedDateText = selectedDate.minusWeeks(1).toString() },
                    modifier = Modifier.semantics { contentDescription = "Previous week" },
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = null)
                }
                Text(
                    "${weekStart.format(DateTimeFormatter.ofPattern("MMM d", locale))} – " +
                        weekStart.plusDays(6).format(DateTimeFormatter.ofPattern("MMM d", locale)),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(
                    onClick = { selectedDateText = selectedDate.plusWeeks(1).toString() },
                    modifier = Modifier.semantics { contentDescription = "Next week" },
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                }
            }
            AnimatedContent(
                targetState = weekStart,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(Motion.standard()) { if (forward) it / 3 else -it / 3 } +
                        fadeIn(Motion.fade(180))) togetherWith
                        (slideOutHorizontally(Motion.standard()) { if (forward) -it / 3 else it / 3 } +
                            fadeOut(Motion.fade(120))) using SizeTransform(clip = false)
                },
                label = "weekStrip",
            ) { targetWeekStart ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(selectedDate) {
                        var dragDistance = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dragDistance = 0f },
                            onHorizontalDrag = { _, amount -> dragDistance += amount },
                            onDragEnd = {
                                if (abs(dragDistance) > 72f) {
                                    selectedDateText = selectedDate.plusWeeks(
                                        if (dragDistance < 0f) 1 else -1,
                                    ).toString()
                                }
                            },
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                (0L..6L).map(targetWeekStart::plusDays).forEach { day ->
                    val dayTaskCount = tasks.count { task ->
                        !task.isCompleted && task.dueAt?.let {
                            Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == day
                        } == true
                    }
                    val dayEvents = events.filter { it.occursOn(day, zone) }
                    val isSelected = day == selectedDate
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.large)
                            .background(if (isSelected) colors.primaryContainer else Color.Transparent)
                            .clickable { selectedDateText = day.toString() }
                            .semantics(mergeDescendants = true) {
                                selected = isSelected
                                role = Role.RadioButton
                                contentDescription = buildString {
                                    append(day.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)))
                                    if (dayTaskCount > 0) append(", $dayTaskCount tasks")
                                    if (dayEvents.isNotEmpty()) append(", ${dayEvents.size} events")
                                    if (isSelected) append(", selected")
                                }
                            }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            day.format(DateTimeFormatter.ofPattern("EEEEE", locale)),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        )
                        Text(
                            day.dayOfMonth.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                        )
                        Row(
                            modifier = Modifier.size(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (dayTaskCount > 0) {
                                Box(
                                    Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) colors.onPrimaryContainer else colors.primary),
                                )
                            }
                            dayEvents.take(2).forEach { event ->
                                Box(
                                    Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) colors.onPrimaryContainer
                                            else event.color?.let(::Color) ?: colors.tertiary,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        AnimatedContent(
            targetState = selectedDate,
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(Motion.standard()) { if (forward) it / 4 else -it / 4 } +
                    fadeIn(Motion.fade(180))) togetherWith
                    (slideOutHorizontally(Motion.standard()) { if (forward) -it / 4 else it / 4 } +
                        fadeOut(Motion.fade(120))) using SizeTransform(clip = false)
            },
            label = "dayTimeline",
        ) { targetDate ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                targetDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)),
                style = MaterialTheme.typography.titleLarge,
            )
            CalendarTimeline(
                entries = mergeCalendarTimeline(
                    tasks.filter { task ->
                        !task.isCompleted && task.dueAt?.let {
                            Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == targetDate
                        } == true
                    },
                    events,
                    targetDate,
                    zone,
                ),
                onComplete = onComplete,
                onEdit = onEdit,
                onDelete = onDelete,
                onOpenEvent = onOpenEvent,
                emptyTitle = "Nothing planned",
                emptyMessage = "Tasks and calendar events for this day will appear here.",
            )
        }
        }
    }
}
