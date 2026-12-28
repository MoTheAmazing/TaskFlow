package com.taskflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

private const val INITIAL_FEED_DAYS = 21
private const val FEED_EXTENSION_DAYS = 14

/**
 * Todoist-style Upcoming: the week strip stays pinned at the top and the
 * days below it form one continuous feed. Tapping a day in the strip
 * scrolls the feed to that day's section; scrolling on just keeps going
 * through the following days (the feed extends as you near the end).
 */
@OptIn(ExperimentalFoundationApi::class)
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
    val today = LocalDate.now()
    var selectedDateText by rememberSaveable { mutableStateOf(today.toString()) }
    val selectedDate = runCatching { LocalDate.parse(selectedDateText) }.getOrElse { today }
    val weekStart = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    // The feed starts on the Monday of the selected week and extends
    // indefinitely. Changing week re-anchors it; tapping a day inside the
    // current feed only scrolls.
    var feedStartText by rememberSaveable { mutableStateOf(weekStart.toString()) }
    val feedStart = runCatching { LocalDate.parse(feedStartText) }.getOrElse { weekStart }
    var feedDayCount by rememberSaveable { mutableIntStateOf(INITIAL_FEED_DAYS) }

    val events = rememberCalendarEvents(
        feedStart.minusDays(7),
        feedStart.plusDays(feedDayCount.toLong() + 7),
        calendarEnabled,
    )
    val colors = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    // Land the tapped day's heading just below the pinned week strip.
    val scrollOffsetPx = with(density) { -132.dp.roundToPx() }

    fun scrollToDay(day: LocalDate) {
        val index = ChronoUnit.DAYS.between(feedStart, day).toInt()
        if (index < 0) return
        scope.launch {
            listState.animateScrollToItem(index + 2, scrollOffsetPx)
        }
    }

    fun jumpToWeek(day: LocalDate) {
        selectedDateText = day.toString()
        feedStartText = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
        feedDayCount = INITIAL_FEED_DAYS
        val index = ChronoUnit.DAYS.between(
            day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
            day,
        ).toInt()
        scope.launch {
            listState.animateScrollToItem(index + 2, scrollOffsetPx)
        }
    }

    // Extend the feed as the end approaches, so it never runs out.
    LaunchedEffect(listState, feedDayCount) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .collect { lastVisible ->
                if (lastVisible >= feedDayCount - 5) {
                    feedDayCount += FEED_EXTENSION_DAYS
                }
            }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 22.dp,
            end = 22.dp,
            top = topContentPadding(marginBelowBar = 16.dp),
            bottom = FEED_BOTTOM_CLEARANCE,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Coming up", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "A little preparation goes a long way.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        stickyHeader(key = "weekStrip") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { jumpToWeek(selectedDate.minusWeeks(1)) },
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
                        onClick = { jumpToWeek(selectedDate.plusWeeks(1)) },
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
                                            jumpToWeek(
                                                selectedDate.plusWeeks(
                                                    if (dragDistance < 0f) 1 else -1,
                                                ),
                                            )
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
                            // Every day gets the same fixed-size pill, centred
                            // in its cell, so the selected day is a balanced
                            // 40x60dp shape instead of a tall oval stretched
                            // to the full cell height.
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(40.dp)
                                        .height(60.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(
                                            if (isSelected) colors.primaryContainer
                                            else Color.Transparent,
                                        )
                                        .clickable {
                                            selectedDateText = day.toString()
                                            scrollToDay(day)
                                        }
                                        .semantics(mergeDescendants = true) {
                                            selected = isSelected
                                            role = Role.RadioButton
                                            contentDescription = buildString {
                                                append(
                                                    day.format(
                                                        DateTimeFormatter.ofPattern(
                                                            "EEEE, MMMM d",
                                                            locale,
                                                        ),
                                                    ),
                                                )
                                                if (dayTaskCount > 0) append(", $dayTaskCount tasks")
                                                if (dayEvents.isNotEmpty()) {
                                                    append(", ${dayEvents.size} events")
                                                }
                                                if (isSelected) append(", selected")
                                            }
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        day.format(DateTimeFormatter.ofPattern("EEEEE", locale)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) {
                                            colors.onPrimaryContainer
                                        } else {
                                            colors.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSelected) {
                                            colors.onPrimaryContainer
                                        } else {
                                            colors.onSurface
                                        },
                                        textAlign = TextAlign.Center,
                                    )
                                    // Fixed-height, centred dot row: the same
                                    // space whether or not there are dots, so
                                    // nothing shifts between days.
                                    Row(
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .height(6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(
                                            3.dp,
                                            Alignment.CenterHorizontally,
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (dayTaskCount > 0) {
                                            Box(
                                                Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            colors.onPrimaryContainer
                                                        } else {
                                                            colors.primary
                                                        },
                                                    ),
                                            )
                                        }
                                        dayEvents.take(2).forEach { event ->
                                            Box(
                                                Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) {
                                                            colors.onPrimaryContainer
                                                        } else {
                                                            event.color?.let(::Color)
                                                                ?: colors.tertiary
                                                        },
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        items(
            count = feedDayCount,
            key = { index -> feedStart.plusDays(index.toLong()).toString() },
        ) { index ->
            val day = feedStart.plusDays(index.toLong())
            val entries = mergeCalendarTimeline(
                tasks.filter { task ->
                    !task.isCompleted && task.dueAt?.let {
                        Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == day
                    } == true
                },
                events,
                day,
                zone,
            )
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when (day) {
                        today -> "Today · " +
                            day.format(DateTimeFormatter.ofPattern("d MMMM", locale))
                        today.plusDays(1) -> "Tomorrow · " +
                            day.format(DateTimeFormatter.ofPattern("d MMMM", locale))
                        else -> day.format(
                            DateTimeFormatter.ofPattern("EEEE, d MMMM", locale),
                        )
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
                if (entries.isEmpty()) {
                    Text(
                        "Nothing planned",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    CalendarTimeline(
                        entries = entries,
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
}
