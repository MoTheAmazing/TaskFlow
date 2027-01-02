package com.taskflow.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskflow.app.core.data.Priority
import com.taskflow.app.core.data.RepeatFrequency
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.data.formatRepeatLabel
import com.taskflow.app.ui.theme.projectColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun TaskCard(
    task: Task,
    onComplete: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val morphState = LocalComposerMorph.current
    var cardRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    fun openEdit() {
        // Same lockout as the FAB: a tap mid-transition would
        // reuse the previous session's frozen origin rect and
        // morph from the wrong place.
        if (morphState?.inputLocked == true) return
        morphState?.originRect = cardRect
        morphState?.originIsFab = false
        morphState?.originCornerRadius = 24.dp
        morphState?.originColor = null
        onClick()
    }
    var expanded by remember(task.id) { mutableStateOf(false) }
    val cardColor by animateColorAsState(
        if (task.isCompleted) colors.surfaceContainerLow else colors.surface,
        animationSpec = Motion.fade(220),
        label = "cardColor",
    )
    val titleColor by animateColorAsState(
        if (task.isCompleted) colors.onSurfaceVariant else colors.onSurface,
        animationSpec = Motion.fade(200),
        label = "taskTitleColor",
    )
    Card(
        onClick = {
            if (task.description.isNotBlank()) expanded = !expanded else openEdit()
        },
        modifier = modifier
            .onGloballyPositioned { cardRect = it.boundsInRoot() }
            .fillMaxWidth()
            .animateContentSize(animationSpec = Motion.gentle()),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardColor),
    ) {
        Column(
            modifier = Modifier.padding(
                start = if (compact) 12.dp else 16.dp,
                top = if (compact) 8.dp else 10.dp,
                end = if (compact) 8.dp else 12.dp,
                bottom = if (compact) 8.dp else 10.dp,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    CompletionButton(checked = task.isCompleted, taskTitle = task.title, onClick = onComplete)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    task.title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // 48dp touch target in the same 36dp layout slot: the
                // button overflows its slot by 6dp a side (into the card
                // padding / title gap, still inside the card) so the
                // card's height and the 20dp icon are unchanged.
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = { openEdit() }, modifier = Modifier.requiredSize(48.dp)) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "Edit ${task.title}", tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 44.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    task.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = projectColors(task.category, colors.background).content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .graphicsLayer { alpha = if (task.isCompleted) 0.55f else 1f }
                        .widthIn(max = 96.dp)
                        .clip(CircleShape)
                        .background(projectColors(task.category, colors.background).container)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                task.dueAt?.let { due ->
                    val overdue = isOverdue(due, task.hasDueTime, task.isCompleted)
                    val dueColor by animateColorAsState(
                        if (overdue) colors.error else colors.onSurfaceVariant,
                        animationSpec = Motion.fade(200),
                        label = "dueColor",
                    )
                    val dueBackground by animateColorAsState(
                        if (overdue) colors.errorContainer else Color.Transparent,
                        animationSpec = Motion.fade(200),
                        label = "dueBackground",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(dueBackground)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, tint = dueColor, modifier = Modifier.size(14.dp))
                        Text(
                            formatDue(due, task.hasDueTime),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal,
                            color = dueColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 130.dp),
                        )
                    }
                }
                if (task.repeatFrequency != RepeatFrequency.NONE) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .graphicsLayer { alpha = if (task.isCompleted) 0.55f else 1f }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            formatRepeatLabel(task.repeatFrequency, task.repeatInterval),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (task.priority != Priority.NONE) {
                    PriorityMark(task.priority, faded = task.isCompleted)
                }
            }
            AnimatedVisibility(
                visible = expanded && task.description.isNotBlank(),
                enter = fadeIn(Motion.fade(130)) + expandVertically(Motion.standard()),
                exit = fadeOut(Motion.fade(100)) + shrinkVertically(Motion.standard()),
            ) {
                Column(modifier = Modifier.padding(start = 44.dp, top = 12.dp)) {
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(
                        task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                    )
                    Row {
                        TextButton(onClick = { openEdit() }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                            Text("Edit task", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                        }
                        Spacer(Modifier.width(16.dp))
                        val view = LocalView.current
                        TextButton(
                            onClick = {
                                view.rejectHaptic()
                                onDelete()
                            },
                            contentPadding = PaddingValues(horizontal = 0.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                        ) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletionButton(checked: Boolean, taskTitle: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    // Optimistic check: completing removes the card from the list, so
    // writing immediately killed the square->circle morph before it
    // played. Show the checked state locally first, then commit after
    // the morph/pop settle; the removal + Undo toast follow as before.
    // Tapping again during the wait cancels the completion. Unchecking
    // stays immediate (nothing disappears).
    var pendingCheck by remember { mutableStateOf(false) }
    var pendingJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val shownChecked = checked || pendingCheck
    LaunchedEffect(checked) {
        if (checked) pendingCheck = false
    }
    val borderColor by animateColorAsState(
        if (shownChecked) colors.primary else colors.outline,
        animationSpec = Motion.fade(190),
        label = "completionBorder",
    )
    val fillColor by animateColorAsState(
        if (shownChecked) colors.primary else Color.Transparent,
        animationSpec = Motion.fade(190),
        label = "completionFill",
    )
    // Shape morph (spatial, so it may overshoot): unchecked is a rounded
    // square, checked rounds all the way into a circle as the check pops
    // in. Radius past half the 25dp box is just a circle, so the spring
    // overshoot clamps visually instead of distorting. Colour/fill stay
    // on the effects fades above.
    val cornerRadius by animateFloatAsState(
        targetValue = if (shownChecked) 12.5f else 8f,
        animationSpec = Motion.snappy(),
        label = "completionCorner",
    )
    // A task that is actually done is always a circle, never the
    // rounded square: the animated radius alone sometimes left done
    // tasks opening square (composition reused / animation not yet
    // settled on first frame). The morph still plays via pendingCheck
    // while completing, and unchecking animates back down from the
    // settled 12.5dp radius, so both transitions stay smooth.
    val buttonShape = if (checked) CircleShape else RoundedCornerShape(cornerRadius.dp)
    // One timeline for the whole pop: dip -> overshoot -> exactly 1.0
    // in 420ms. The old version chained two springs (pop to 1.12, then
    // gentle back to 1.0); simulated, that takes ~850ms to settle, so
    // the 550ms commit below fired while the circle was still at
    // ~1.06 shrinking fast, and the list exit fade then cut it off
    // mid-shrink -- the visible end jump. Keyframes also remove the
    // snapTo(0.85) discontinuity and the velocity-dead handoff
    // between the two springs. Timeline ends at 420ms, commit at
    // 500ms: removal only ever starts from a settled circle.
    val scale = remember { Animatable(1f) }
    // Only pop on a false -> true transition, not when a done task
    // first composes already checked (opening a project replayed the
    // pop on every done checkbox).
    var wasShownChecked by remember { mutableStateOf(shownChecked) }
    LaunchedEffect(shownChecked) {
        val transitioned = shownChecked && !wasShownChecked
        wasShownChecked = shownChecked
        if (transitioned) {
            scale.animateTo(
                1f,
                keyframes {
                    durationMillis = 420
                    // Start from wherever the scale actually is: a
                    // re-check mid-return used to jump to 1f on the
                    // first keyframe before dipping.
                    scale.value at 0
                    0.88f at 70
                    1.12f at 190
                    1f at 420
                },
            )
        } else {
            scale.animateTo(1f, Motion.standard())
        }
    }
    // Layout slot stays 36dp (card height/alignment unchanged) while
    // the toggleable hit area is the full 48dp minimum, overflowing
    // 6dp a side into the card padding and title gap. The visible
    // shape stays 25dp. toggleable gives TalkBack the checkbox role
    // and checked state; the label names the task and the action.
    Box(
        modifier = Modifier.size(36.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .requiredSize(48.dp)
                .clip(CircleShape)
                .semantics {
                    contentDescription =
                        if (shownChecked) "Mark $taskTitle incomplete" else "Mark $taskTitle complete"
                }
                .toggleable(value = shownChecked, role = Role.Checkbox) {
                    when {
                        pendingCheck -> {
                            pendingJob?.cancel()
                            pendingCheck = false
                            view.tickHaptic()
                        }
                        checked -> {
                            view.tickHaptic()
                            onClick()
                        }
                        else -> {
                            view.confirmHaptic()
                            pendingCheck = true
                            pendingJob = scope.launch {
                                delay(500)
                                // Don't clear pendingCheck yet: shownChecked
                                // would flip false until the DB write lands,
                                // snapping corner/scale back and replaying
                                // the pop. LaunchedEffect(checked) clears it
                                // once the real state arrives. But expire it
                                // after a grace period regardless: in lists
                                // where the card leaves, the ghost snapshot
                                // never sees checked=true, so without expiry
                                // an Undo returning the same composition
                                // showed a stuck checked box on an
                                // incomplete task. By then the ghost has
                                // collapsed (or the real state has landed),
                                // so clearing is invisible.
                                onClick()
                                delay(450)
                                pendingCheck = false
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(25.dp)
                    .scale(scale.value)
                    .clip(buttonShape)
                    .background(fillColor)
                    .border(1.7.dp, borderColor, buttonShape),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedVisibility(
                    visible = shownChecked,
                    enter = scaleIn(
                        initialScale = 0.4f,
                        animationSpec = Motion.popIn(),
                    ) + fadeIn(Motion.fade(150)),
                    exit = scaleOut(
                        targetScale = 0.4f,
                        animationSpec = Motion.snappy(),
                    ) + fadeOut(Motion.fade(120)),
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        // Label lives on the toggleable target above; a
                        // second description here would double-announce.
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PriorityMark(priority: Priority, faded: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    // Solid container roles instead of alpha tints; completed tasks fade the
    // whole chip with the card.
    val (label, color, container) = when (priority) {
        Priority.NONE -> return
        Priority.HIGH -> Triple("High", colors.onErrorContainer, colors.errorContainer)
        Priority.MEDIUM -> Triple("Medium", colors.onSecondaryContainer, colors.secondaryContainer)
        Priority.LOW -> Triple("Low", colors.onSurfaceVariant, colors.surfaceVariant)
    }
    val chipAlpha by animateFloatAsState(
        if (faded) 0.55f else 1f,
        animationSpec = Motion.fade(220),
        label = "priorityChipAlpha",
    )
    Row(
        modifier = Modifier
            .graphicsLayer { alpha = chipAlpha }
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
internal fun UpcomingPreview(
    task: Task,
    onComplete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompletionButton(checked = task.isCompleted, taskTitle = task.title, onClick = onComplete)
            Spacer(Modifier.width(8.dp))
            Text(task.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            val overdue = task.dueAt?.let { isOverdue(it, task.hasDueTime, task.isCompleted) } == true
            Text(
                task.dueAt?.let { formatDue(it, task.hasDueTime) } ?: "",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (overdue) FontWeight.SemiBold else FontWeight.Normal,
                color = if (overdue) colors.error else colors.onSurfaceVariant,
            )
        }
    }
}
