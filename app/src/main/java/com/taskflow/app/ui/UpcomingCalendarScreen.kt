package com.taskflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.taskflow.app.core.calendar.CalendarEvent
import com.taskflow.app.core.calendar.groupEventsByDay
import com.taskflow.app.core.calendar.mergeCalendarTimeline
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
import kotlinx.coroutines.Job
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
    hiddenCalendarIds: Set<Long>? = emptySet(),
    onAddTaskOnDate: (LocalDate) -> Unit = {},
    onAddCalendarEvent: (LocalDate) -> Unit = {},
    retapTick: Int = 0,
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
    // Strip week is independent of the feed: arrows/swipe only change
    // which week the strip shows, never scroll the feed. Only tapping
    // a day scrolls.
    var stripWeekStartText by rememberSaveable { mutableStateOf(weekStart.toString()) }
    val stripWeekStart = runCatching { LocalDate.parse(stripWeekStartText) }.getOrElse { weekStart }

    // The feed starts at today -- past days of the current week are not
    // shown by default. They stay reachable: tapping a past day in the
    // strip re-anchors the feed to that day (see scrollToDay), and from
    // there today and everything after it is below. The feed then
    // extends indefinitely as you scroll.
    var feedStartText by rememberSaveable { mutableStateOf(today.toString()) }
    val feedStart = runCatching { LocalDate.parse(feedStartText) }.getOrElse { today }
    var feedDayCount by rememberSaveable { mutableIntStateOf(INITIAL_FEED_DAYS) }
    // The day the feed anchor was chosen. Saved state restored on a
    // later day (next morning, after travel) would otherwise reopen
    // Upcoming anchored on yesterday / a past day tapped days ago.
    var feedAnchorDayText by rememberSaveable { mutableStateOf(today.toString()) }

    val eventsRangeStart = minOf(feedStart, stripWeekStart).minusDays(7)
    val eventsRangeEnd = maxOf(
        feedStart.plusDays(feedDayCount.toLong()),
        stripWeekStart.plusDays(7),
    ).plusDays(7)
    val events = rememberCalendarEvents(
        eventsRangeStart,
        eventsRangeEnd,
        calendarEnabled,
        hiddenCalendarIds,
    )
    // Group once per task/event list: sections and strip dots look
    // their day up instead of each filtering every task and event
    // (the event list spans the whole loaded feed) on recomposition.
    val tasksByDay = remember(tasks, zone) {
        tasks.filter { !it.isCompleted && it.dueAt != null }
            .groupBy { Instant.ofEpochMilli(it.dueAt!!).atZone(zone).toLocalDate() }
    }
    val eventsByDay = remember(events, eventsRangeStart, eventsRangeEnd, zone) {
        groupEventsByDay(events.orEmpty(), eventsRangeStart, eventsRangeEnd, zone)
    }
    val colors = MaterialTheme.colorScheme
    val locale = Locale.getDefault()
    val listState = rememberSaveable(saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() }
    val scope = rememberCoroutineScope()
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    // Week-strip swipe: the strip follows the finger at half rate and
    // settles back on release with the finger's velocity handed into
    // the spring, so the week change (AnimatedContent slide) starts
    // from moving, not from a standstill. Half rate because the
    // incoming week also slides; full rate double-counts the travel.
    val stripDragOffset = remember { Animatable(0f) }
    var stripSettleJob by remember { mutableStateOf<Job?>(null) }
    // The feed viewport starts below the fixed week strip, so a tapped
    // day's heading lands at the top of the feed, clear of the strip.
    val scrollOffsetPx = 0

    // ONE continuous movement, driven frame by frame. The old
    // animateScrollBy(estimate) + animateScrollToItem(settle) was
    // two animations back to back: glide to roughly the target,
    // pause, then a second glide to exactly today -- the "two
    // stages" the user kept seeing. Here a single loop recomputes
    // the remaining distance every frame (exact once the target
    // section is visible, estimated from visible section heights
    // before that) and eases into it, so velocity is continuous
    // from first frame to arrival with no settle phase.
    suspend fun animateToIndex(index: Int) {
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            val first = visible.firstOrNull() ?: break
            val target = visible.firstOrNull { it.index == index }
            // Distance still to travel: target top should land at
            // the feed top (contentPadding top = 8dp, already in
            // the offset space, so 0 is the resting position).
            val distance = if (target != null) {
                target.offset.toFloat()
            } else {
                val avgHeight = visible.map { it.size }.average().toFloat()
                (index - first.index) * avgHeight - first.offset
            }
            // Settle threshold shared with the pixel springs: land
            // within half a pixel in the glide itself rather than
            // stopping 1px out and snapping the last pixel below.
            if (target != null && abs(distance) <= Motion.SETTLE_DISTANCE_PX) break
            val now = withFrameNanos { it }
            val dtSeconds = ((now - lastFrameNanos) / 1_000_000_000f)
                .coerceIn(0.001f, 0.05f)
            lastFrameNanos = now
            // Exponential approach (time constant ~140ms); near the
            // target the step shrinks with the distance, so it lands
            // softly in the same motion instead of stopping then
            // nudging. The speed cap scales with distance so a jump
            // of months (or back to today from deep in the feed)
            // still lands in well under a second instead of gliding
            // at a fixed pace for several seconds.
            val maxStep = maxOf(9_000f, abs(distance) * 2.5f) * dtSeconds
            val easedStep = abs(distance) * (dtSeconds / 0.14f)
            val step = minOf(abs(distance), maxStep, maxOf(easedStep, 1f))
            val consumed = listState.scrollBy(if (distance > 0f) step else -step)
            if (consumed == 0f) break
        }
        // Sub-pixel exact landing only (<=0.5px away by now).
        listState.scrollToItem(index, scrollOffsetPx)
    }

    fun scrollToDay(day: LocalDate) {
        // Tapping a day is the only strip action that scrolls the feed.
        // Days before the feed re-anchor it; days past the loaded end
        // extend it first so the target section exists.
        if (day < feedStart) {
            // Going back to a past day: anchor the feed exactly on that
            // day (not its Monday), long enough to scroll forward
            // through today and beyond.
            //
            // The scroll must wait for the re-anchored feed to lay
            // out. Firing scrollToItem(0) in the same frame scrolled
            // the OLD list (item 0 was still today, so it was a
            // no-op), then the keyed list kept the viewport anchored
            // on today with the past days inserted above it -- the
            // day only appeared, and a second tap was needed to
            // actually scroll to it. So: remember which section is
            // at the top now and where it will sit after the
            // prepend, wait until layout shows it there, then glide
            // to the new top in the same single movement.
            val prepended = ChronoUnit.DAYS.between(day, feedStart).toInt()
            val anchor = listState.layoutInfo.visibleItemsInfo.firstOrNull()
            feedStartText = day.toString()
            feedAnchorDayText = today.toString()
            val daysToToday = ChronoUnit.DAYS.between(day, today).toInt()
            feedDayCount = maxOf(INITIAL_FEED_DAYS, daysToToday + INITIAL_FEED_DAYS)
            scrollJob?.cancel()
            scrollJob = scope.launch {
                if (anchor != null) {
                    var frames = 0
                    while (frames < 60) {
                        val landed = listState.layoutInfo.visibleItemsInfo
                            .firstOrNull { it.key == anchor.key }
                        if (landed != null && landed.index == anchor.index + prepended) {
                            break
                        }
                        withFrameNanos { }
                        frames++
                    }
                }
                animateToIndex(0)
            }
            return
        }
        val index = ChronoUnit.DAYS.between(feedStart, day).toInt()
        if (index >= feedDayCount) {
            feedDayCount = index + INITIAL_FEED_DAYS
        }
        scrollJob?.cancel()
        scrollJob = scope.launch { animateToIndex(index) }
    }

    /** Arrows/swipe: change only the strip's week, feed stays put. */
    fun changeStripWeek(deltaWeeks: Long) {
        stripWeekStartText = stripWeekStart.plusWeeks(deltaWeeks).toString()
    }

    // Re-tapping Upcoming in the nav scrolls back to today.
    LaunchedEffect(retapTick) {
        if (retapTick > 0) {
            selectedDateText = today.toString()
            stripWeekStartText =
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
            scrollToDay(today)
        }
    }

    // A new day resets a restored anchor (see feedAnchorDayText):
    // reopening Upcoming tomorrow starts at tomorrow, not wherever
    // the feed was left. In-session past-day taps set the anchor day
    // to today, so they are never reset out from under the user.
    LaunchedEffect(today) {
        if (feedAnchorDayText != today.toString()) {
            feedAnchorDayText = today.toString()
            feedStartText = today.toString()
            feedDayCount = INITIAL_FEED_DAYS
            selectedDateText = today.toString()
            stripWeekStartText =
                today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
            scrollJob?.cancel()
            listState.scrollToItem(0)
        }
    }

    // Grabbing the feed cancels a strip/back-to-today glide instead
    // of the animation fighting the user's drag.
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) scrollJob?.cancel()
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

    // Fixed header + week strip BELOW the top-bar blur strip: the strip
    // used to be a stickyHeader inside the feed, so when pinned it sat
    // at the very top of the screen inside the progressive-blur zone
    // and rendered blurred/clipped under the top bar. Now it lives
    // outside the scrolling feed, resting sharp under the bar, and the
    // feed scrolls beneath it.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = pageTopPadding()),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 22.dp),
        ) {
            Text(
                "Coming up",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = { changeStripWeek(-1) },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Rounded.ChevronLeft,
                    contentDescription = "Previous week",
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                "${stripWeekStart.format(DateTimeFormatter.ofPattern("MMM d", locale))} – " +
                    stripWeekStart.plusDays(6)
                        .format(DateTimeFormatter.ofPattern("MMM d", locale)),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button) {
                        stripWeekStartText = today
                            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                            .toString()
                    }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .semantics { contentDescription = "Back to current week" },
            )
            IconButton(
                onClick = { changeStripWeek(1) },
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = "Next week",
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
                .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedContent(
                targetState = stripWeekStart,
                modifier = Modifier.graphicsLayer {
                    translationX = stripDragOffset.value
                },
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
                        .pointerInput(stripWeekStart) {
                            var dragDistance = 0f
                            var dragStartOffset = 0f
                            val velocityTracker = VelocityTracker()
                            fun settleStrip(releaseVelocity: Float) {
                                stripSettleJob?.cancel()
                                stripSettleJob = scope.launch {
                                    stripDragOffset.animatePxTo(
                                        0f,
                                        Motion.standardPx(),
                                        releaseVelocity = releaseVelocity,
                                        seedFirstFrame = true,
                                    )
                                }
                            }
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    dragDistance = 0f
                                    dragStartOffset = stripDragOffset.value
                                    velocityTracker.resetTracking()
                                    // Re-grabbing mid-settle: finger
                                    // takes over from the offset as it
                                    // stands, settle spring cancelled.
                                    stripSettleJob?.cancel()
                                    stripSettleJob = null
                                },
                                onHorizontalDrag = { change, amount ->
                                    dragDistance += amount
                                    velocityTracker.addPosition(
                                        change.uptimeMillis,
                                        change.position,
                                    )
                                    // From the offset as grabbed, so a
                                    // mid-settle re-grab does not jump
                                    // back toward zero.
                                    val followed = (dragStartOffset +
                                        dragDistance * 0.5f).coerceIn(-120f, 120f)
                                    scope.launch { stripDragOffset.snapTo(followed) }
                                },
                                onDragEnd = {
                                    val velocity =
                                        velocityTracker.calculateVelocity().x
                                    // Projected landing decides: a
                                    // short flick changes week, a long
                                    // drag flicked back does not.
                                    val direction = Motion.weekSwipeDirection(
                                        dragDistance,
                                        velocity,
                                    )
                                    if (direction != 0) {
                                        changeStripWeek(direction.toLong())
                                    }
                                    settleStrip(
                                        (velocity * 0.5f).coerceIn(-800f, 800f),
                                    )
                                },
                                onDragCancel = {
                                    // Cancelled swipe never changes the
                                    // week; the strip springs back from
                                    // wherever the finger left it.
                                    settleStrip(0f)
                                },
                            )
                        },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    (0L..6L).map(targetWeekStart::plusDays).forEach { day ->
                        val dayTaskCount = tasksByDay[day]?.size ?: 0
                        val dayEvents = eventsByDay[day].orEmpty()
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
                                    .combinedClickable(
                                        onClick = {
                                            selectedDateText = day.toString()
                                            scrollToDay(day)
                                        },
                                        onLongClick = { onAddTaskOnDate(day) },
                                        onLongClickLabel = "Add task on " +
                                            day.format(
                                                DateTimeFormatter.ofPattern(
                                                    "EEEE, MMMM d",
                                                    locale,
                                                ),
                                            ),
                                    )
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
                                            if (dayTaskCount > 0) {
                                                append(
                                                    ", $dayTaskCount " +
                                                        if (dayTaskCount == 1) "task" else "tasks",
                                                )
                                            }
                                            if (dayEvents.isNotEmpty()) {
                                                append(
                                                    ", ${dayEvents.size} " +
                                                        if (dayEvents.size == 1) {
                                                            "event"
                                                        } else {
                                                            "events"
                                                        },
                                                )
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
                                    fontWeight = if (day == today) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                    color = when {
                                        isSelected -> colors.onPrimaryContainer
                                        day == today -> colors.primary
                                        else -> colors.onSurface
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

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 8.dp, bottom = FEED_BOTTOM_CLEARANCE),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        items(
            count = feedDayCount,
            key = { index -> feedStart.plusDays(index.toLong()).toString() },
        ) { index ->
            val day = feedStart.plusDays(index.toLong())
            val dayTasks = tasksByDay[day].orEmpty()
            val dayEvents = eventsByDay[day].orEmpty()
            val entries = remember(day, dayTasks, dayEvents, zone) {
                mergeCalendarTimeline(dayTasks, dayEvents, day, zone)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { onAddCalendarEvent(day) },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
                        contentDescription = "Add calendar event on " +
                            day.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)),
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = { onAddTaskOnDate(day) },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Add task on " +
                            day.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale)),
                        modifier = Modifier.size(22.dp),
                    )
                }
                }
                if (entries.isEmpty() && events == null) {
                    // First calendar load: hold the empty text's
                    // height instead of flashing "Nothing planned"
                    // on days that are about to gain events.
                    Box(Modifier.height(20.dp))
                } else if (entries.isEmpty()) {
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
        // Scroll-gated melt under the fixed week strip: at rest alpha 0
        // (first heading sharp), once scrolled the feed fades into the
        // background under the strip instead of a harsh slice. The
        // strip itself stays sharp above it.
        val meltAlpha by remember {
            derivedStateOf {
                val offset = if (listState.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    (listState.firstVisibleItemScrollOffset / 72f).coerceIn(0f, 1f)
                }
                (offset * 20f).toInt() / 20f
            }
        }
        if (meltAlpha > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                colors.background.copy(alpha = meltAlpha),
                                colors.background.copy(alpha = 0f),
                            ),
                        ),
                    ),
            )
        }
        val todayIndex = ChronoUnit.DAYS.between(feedStart, today).toInt()
        val showBackToToday by remember(todayIndex) {
            derivedStateOf {
                abs(listState.firstVisibleItemIndex - todayIndex) > 6
            }
        }
        val todayIsBelow by remember(todayIndex) {
            derivedStateOf { listState.firstVisibleItemIndex < todayIndex }
        }
        if (showBackToToday) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surfaceContainerHigh,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 176.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button) {
                        selectedDateText = today.toString()
                        stripWeekStartText =
                            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                                .toString()
                        scrollToDay(today)
                    }
                    .semantics { contentDescription = "Back to today" },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        // Anchored on a past day, today is below.
                        if (todayIsBelow) {
                            Icons.Rounded.ArrowDownward
                        } else {
                            Icons.Rounded.ArrowUpward
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Text("Today", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        }
    }
}

