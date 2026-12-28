package com.taskflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskflow.app.core.data.Task
import java.time.LocalDate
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
    // Hoisted by TaskflowApp so the top bar can read the same scroll
    // position in its layer phase for the collapsing greeting.
    listState: LazyListState,
    greeting: String,
    collapseProgress: State<Float>,
    reducedMotion: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val momentum = momentumCounts(allTasks, System.currentTimeMillis())
    val completedToday = momentum.completedToday
    val totalToday = momentum.totalToday
    val progress = if (totalToday == 0) 0f else completedToday.toFloat() / totalToday
    val animatedProgress by animateFloatAsState(progress, animationSpec = Motion.gentle(), label = "progress")
    val upcomingTasks = allTasks.filter {
        !it.isCompleted && it.dueAt != null && it.dueAt > System.currentTimeMillis() && !isToday(it.dueAt)
    }.sortedBy { it.dueAt }
    // "On the horizon" shows the next three by default; Show all
    // reveals the rest in place. rememberSaveable keeps the choice
    // across tab switches and rotation instead of snapping back to
    // three every time Today is revisited.
    var horizonExpanded by rememberSaveable { mutableStateOf(false) }
    val upcoming = if (horizonExpanded) upcomingTasks else upcomingTasks.take(3)
    val nextTask = upcomingTasks.firstOrNull()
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
    // Momentum breakdown (expanded card). Derived from existing fields
    // only — no schema change, no streaks/history.
    val overdueCount = momentum.overdue
    val dueTodayCount = momentum.dueToday
    val nextDueTask = allTasks
        .filter { !it.isCompleted && it.dueAt != null }
        .minByOrNull { it.dueAt!! }
    var momentumExpanded by rememberSaveable { mutableStateOf(false) }
    val morphState = LocalComposerMorph.current
    var nextUpRect by remember { mutableStateOf<Rect?>(null) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (momentumExpanded) 180f else 0f,
        animationSpec = Motion.standard(),
        label = "momentumChevron",
    )
    // Completed/deleted tasks collapse out as ghosts and expand back
    // on Undo (see LeaveReturn.kt). Momentum counts above still read
    // the real data, so next-up updates the moment a task commits,
    // while its card is still collapsing below.
    val focusLeaveReturn = rememberLeaveReturn(tasks, key = { it.id })
    val horizonLeaveReturn = rememberLeaveReturn(upcoming, key = { it.id })
    // Placement springs only while a leave/return is running: at rest
    // they lag the momentum card's height spring and draw items over
    // the header (the reason placement was null here), but during a
    // collapse/expand siblings should spring with the height change
    // and absorb the final spacing shift when a ghost drops.
    val placementSpec: androidx.compose.animation.core.FiniteAnimationSpec<androidx.compose.ui.unit.IntOffset>? =
        if (focusLeaveReturn.isAnimating || horizonLeaveReturn.isAnimating) {
            Motion.gentle()
        } else {
            null
        }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = topContentPadding(marginBelowBar = 16.dp), bottom = FEED_BOTTOM_CLEARANCE),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                // Collapsing greeting: every transform is a pure
                // function of scroll progress, read inside
                // graphicsLayer so scrolling never recomposes this
                // header — only the draw layer moves. Layout (and
                // therefore list spacing and the resting top
                // padding under the blur strip) never changes, so
                // there is no jump at either end and reversing
                // mid-scroll or flinging just retraces the same
                // curve. See CollapsingGreeting.kt for the geometry.
                Text(
                    "$greeting,",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.onBackground,
                    modifier = Modifier.graphicsLayer {
                        val progress = collapseProgress.value
                        val scale = greetingScale(progress, reducedMotion)
                        scaleX = scale
                        scaleY = scale
                        // Shrink toward the left gutter the compact
                        // top-bar greeting lands on, not the centre.
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationY = greetingTranslationYDp(progress, reducedMotion).dp.toPx()
                        alpha = greetingAlpha(progress, reducedMotion)
                    },
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.graphicsLayer {
                        val progress = collapseProgress.value
                        alpha = subtitleAlpha(progress)
                        translationY = subtitleTranslationYDp(progress, reducedMotion).dp.toPx()
                    },
                ) {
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
                            .background(colors.primaryContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
        item {
            // primaryContainer, not solid primary: the big block no longer
            // competes with the FAB / nav pill, which keep solid primary.
            // Tap expands in place (spring via animateContentSize).
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    // No grey ripple highlight over primaryContainer
                    // (same lesson as the nav pill); press feedback
                    // is the expand spring itself. Card's onClick
                    // overload has no indication parameter, so the
                    // click lives on the modifier instead.
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { momentumExpanded = !momentumExpanded }
                    .animateContentSize(animationSpec = Motion.standard()),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "TODAY’S MOMENTUM",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                Icons.Rounded.ExpandMore,
                                contentDescription = if (momentumExpanded) {
                                    "Collapse momentum details"
                                } else {
                                    "Expand momentum details"
                                },
                                tint = colors.onPrimaryContainer.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(chevronRotation),
                            )
                        }
                        AnimatedContent(
                            targetState = momentumTitle,
                            transitionSpec = {
                                (fadeIn(Motion.fade(170)) + slideInVertically(Motion.standard()) { it / 4 })
                                    .togetherWith(fadeOut(Motion.fade(120)) + slideOutVertically(Motion.standard()) { -it / 4 })
                            },
                            label = "momentumTitle",
                        ) { title ->
                            Text(
                                title,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onPrimaryContainer,
                            )
                        }
                        AnimatedContent(
                            targetState = momentumDetail,
                            transitionSpec = {
                                (fadeIn(Motion.fade(180)) + slideInVertically(Motion.standard()) { it / 4 })
                                    .togetherWith(fadeOut(Motion.fade(120)) + slideOutVertically(Motion.standard()) { -it / 4 })
                            },
                            label = "momentumDetail",
                        ) { detail ->
                            Text(
                                detail,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 17.sp,
                                color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (totalToday > 0) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            Canvas(Modifier.fillMaxSize()) {
                                val stroke = 5.dp.toPx()
                                drawArc(
                                    color = colors.primary.copy(alpha = 0.18f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(stroke, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = colors.primary,
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(stroke, cap = StrokeCap.Round),
                                )
                            }
                            Text("${(animatedProgress * 100).toInt()}%", color = colors.onPrimaryContainer, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .border(1.dp, colors.onPrimaryContainer.copy(alpha = 0.28f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (nextTask == null) Icons.Rounded.CheckCircle else Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                }
                AnimatedVisibility(
                    visible = momentumExpanded,
                    // Spring height both ways: fade-only exit made
                    // close snap shut harshly while open sprang.
                    enter = expandVertically(Motion.standard()) + fadeIn(Motion.fade(200)),
                    exit = shrinkVertically(Motion.standard()) + fadeOut(Motion.fade(140)),
                ) {
                    Column(
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        HorizontalDivider(
                            color = colors.onPrimaryContainer.copy(alpha = 0.16f),
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            MomentumStat(
                                value = overdueCount,
                                label = "Overdue",
                                valueColor = if (overdueCount > 0) {
                                    colors.error
                                } else {
                                    colors.onPrimaryContainer
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MomentumStat(
                                value = dueTodayCount,
                                label = "Due today",
                                valueColor = colors.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            MomentumStat(
                                value = upcomingTasks.size,
                                label = "Upcoming",
                                valueColor = colors.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (nextDueTask != null) {
                            Surface(
                                onClick = {
                                    // Same lockout as FAB/card taps:
                                    // ignore while a morph/keyboard
                                    // transition is still running.
                                    if (morphState?.inputLocked == true) {
                                        return@Surface
                                    }
                                    // Morph from this row, not a stale
                                    // origin left by a previous card/FAB
                                    // tap (that ghosted horribly).
                                    morphState?.originRect = nextUpRect
                                    morphState?.originIsFab = false
                                    // Next-up row is extraSmall (12dp, concentric
                                    // in the momentum card); morph from that corner.
                                    morphState?.originCornerRadius = 12.dp
                                    morphState?.originColor = lerp(
                                        colors.primaryContainer,
                                        colors.onPrimaryContainer,
                                        0.08f,
                                    )
                                    onEdit(nextDueTask)
                                },
                                // Concentric in the extraLarge (32dp) momentum
                                // card across its 20dp padding: 32 - 20 = 12
                                // = extraSmall (was large/24).
                                shape = MaterialTheme.shapes.extraSmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.08f),
                                contentColor = colors.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth()
                                    .onGloballyPositioned { nextUpRect = it.boundsInRoot() },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            "NEXT UP",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.5.sp,
                                            color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                                        )
                                        Text(
                                            nextDueTask.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            formatDue(nextDueTask.dueAt!!, nextDueTask.hasDueTime),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = "Edit next task",
                                        tint = colors.onPrimaryContainer.copy(alpha = 0.72f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        } else {
                            Text(
                                "No dated tasks coming up.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                            )
                        }
                    }
                }
            }
        }
        if (focusLeaveReturn.entries.isNotEmpty()) {
            item(key = "focus-header") {
                Row(
                    // Placement spring only during leave/return (see
                    // placementSpec above); otherwise layout pushes
                    // this rigidly with the momentum card.
                    modifier = Modifier.animateItem(
                        placementSpec = placementSpec,
                        fadeInSpec = Motion.effects(),
                        fadeOutSpec = Motion.effects(),
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your focus", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${focusLeaveReturn.entries.size} ${if (focusLeaveReturn.entries.size == 1) "task" else "tasks"} on your list",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onAdd) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add task", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            items(focusLeaveReturn.entries, key = { it.key }) { entry ->
                val task = entry.item
                LeaveReturnItem(
                    entry = entry,
                    modifier = Modifier.animateItem(
                        placementSpec = placementSpec,
                        // LeaveReturnItem drives fade/scale/slide/height.
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    ),
                ) {
                    TaskCard(
                        task = task,
                        onComplete = { onComplete(task) },
                        onClick = { onEdit(task) },
                        onDelete = { onDelete(task) },
                        compact = true,
                    )
                }
            }
        } else if (horizonLeaveReturn.entries.isEmpty()) {
            item(key = "empty-day-action") {
                EmptyState(
                    icon = Icons.Rounded.WbSunny,
                    title = "A clear day",
                    message = "Nothing planned for today yet.",
                    modifier = Modifier.animateItem(
                        placementSpec = placementSpec,
                        fadeInSpec = Motion.effects(),
                        fadeOutSpec = Motion.effects(),
                    ),
                    ctaLabel = "Plan a task",
                    onCta = onAdd,
                )
            }
        }
        if (horizonLeaveReturn.entries.isNotEmpty()) {
            item(key = "on-horizon") {
                Column(
                    modifier = Modifier.animateItem(
                        placementSpec = placementSpec,
                        fadeInSpec = Motion.effects(),
                        fadeOutSpec = Motion.effects(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("On the horizon", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        if (upcomingTasks.size > 3) {
                            // Chevron springs round as the list opens;
                            // items below fade/place in on the same
                            // Motion springs, so expanding and
                            // collapsing retarget smoothly mid-flight.
                            val chevronRotation by animateFloatAsState(
                                targetValue = if (horizonExpanded) 180f else 0f,
                                animationSpec = Motion.standard(),
                                label = "horizonChevron",
                            )
                            TextButton(onClick = { horizonExpanded = !horizonExpanded }) {
                                Text(
                                    if (horizonExpanded) {
                                        "Show less"
                                    } else {
                                        "Show all (${upcomingTasks.size})"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Spacer(Modifier.width(2.dp))
                                Icon(
                                    Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer { rotationZ = chevronRotation },
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            items(horizonLeaveReturn.entries, key = { "horizon-${it.key}" }) { entry ->
                val task = entry.item
                LeaveReturnItem(
                    entry = entry,
                    modifier = Modifier.animateItem(
                        // Completing/deleting collapses the row and
                        // Undo expands it back; Show less collapses
                        // the extra rows the same way, Show all fades
                        // them in (expanding if they left via Show
                        // less). Placement springs while that runs.
                        placementSpec = placementSpec,
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    ),
                ) {
                    UpcomingPreview(
                        task,
                        onComplete = { onComplete(task) },
                        onClick = { onEdit(task) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MomentumStat(
    value: Int,
    label: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = valueColor,
        )
        Text(
            label.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colors.onPrimaryContainer.copy(alpha = 0.72f),
        )
    }
}
