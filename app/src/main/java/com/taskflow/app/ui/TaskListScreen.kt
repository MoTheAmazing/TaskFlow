package com.taskflow.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.core.data.Task

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun TaskListScreen(
    title: String,
    subtitle: String,
    tasks: List<Task>,
    onComplete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    emptyTitle: String = if (title == "Coming up") "A clear horizon" else "Nothing completed just yet",
    emptyMessage: String = if (title == "Coming up") {
        "Tasks with a future date will appear here."
    } else {
        "Finished tasks will find their way here."
    },
    compactTasks: Boolean = false,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    sharedProjectKey: String? = null,
    groupProjectTasks: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    // Completed/deleted tasks collapse out as ghosts and expand back
    // on Undo instead of only fading (see LeaveReturn.kt).
    val leaveReturn = rememberLeaveReturn(tasks, key = { it.id })
    // Project page only: Overdue / Coming up / Done sections (tasks
    // arrive pre-sorted by sortProjectTasks; ghosts keep the section
    // of the task they were). Done is collapsible, expanded by default
    // and remembered per project.
    var doneExpanded by rememberSaveable(title) { mutableStateOf(true) }
    val sections = if (groupProjectTasks) {
        ProjectTaskSection.entries.map { section ->
            section to leaveReturn.entries
                .filter { projectTaskSection(it.item) == section }
                .sortedWith(compareBy(projectTaskComparator) { it.item })
        }.filter { it.second.isNotEmpty() }
    } else {
        emptyList()
    }
    LazyColumn(
        state = rememberSaveable(title, saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = pageTopPadding(), bottom = FEED_BOTTOM_CLEARANCE),
        verticalArrangement = Arrangement.spacedBy(if (compactTasks) 8.dp else 12.dp),
    ) {
        item {
            Column(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .then(
                        if (sharedTransitionScope != null && animatedVisibilityScope != null && sharedProjectKey != null) {
                            with(sharedTransitionScope) {
                                Modifier.sharedBounds(
                                    rememberSharedContentState(key = sharedProjectKey),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    boundsTransform = BoundsTransform { _, _ -> Motion.standard() },
                                )
                            }
                        } else Modifier
                    )
                    .then(
                        if (sharedProjectKey != null) {
                            Modifier
                                .clip(MaterialTheme.shapes.large)
                                .background(colors.surface)
                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        } else Modifier
                    )
                    .fillMaxWidth()
            ) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Text(
                    "${leaveReturn.entries.size} ${if (leaveReturn.entries.size == 1) "task" else "tasks"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    color = colors.primary,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        if (leaveReturn.entries.isEmpty()) {
            item(key = "empty") {
                val emptyIcon = when {
                    title == "Coming up" -> Icons.Rounded.CalendarMonth
                    title == "All caught up" -> Icons.Rounded.CheckCircle
                    else -> Icons.Rounded.FolderOpen
                }
                EmptyState(
                    icon = emptyIcon,
                    title = emptyTitle,
                    message = emptyMessage,
                    modifier = Modifier.animateItem(
                        placementSpec = Motion.gentle(),
                        fadeInSpec = Motion.effects(),
                        fadeOutSpec = Motion.effects(),
                    ),
                )
            }
        } else if (!groupProjectTasks) {
            items(leaveReturn.entries, key = { it.key }) { entry ->
                ProjectTaskItem(entry, compactTasks, onComplete, onEdit, onDelete)
            }
        } else {
            sections.forEach { (section, entries) ->
                item(key = "section-$section") {
                    val isDone = section == ProjectTaskSection.DONE
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (doneExpanded) 180f else 0f,
                        animationSpec = Motion.standard(),
                        label = "doneChevron",
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                placementSpec = Motion.gentle(),
                                fadeInSpec = Motion.effects(),
                                fadeOutSpec = Motion.effects(),
                            )
                            .then(
                                if (isDone) {
                                    Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable { doneExpanded = !doneExpanded }
                                        .semantics {
                                            role = Role.Button
                                            contentDescription = "Done tasks"
                                            stateDescription =
                                                if (doneExpanded) "Expanded" else "Collapsed"
                                        }
                                        .padding(vertical = 4.dp)
                                } else {
                                    Modifier.padding(top = 4.dp)
                                },
                            ),
                    ) {
                        Text(
                            when (section) {
                                ProjectTaskSection.OVERDUE -> "Overdue"
                                ProjectTaskSection.COMING_UP -> "Coming up"
                                ProjectTaskSection.DONE -> "Done"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (section == ProjectTaskSection.OVERDUE) {
                                colors.error
                            } else {
                                colors.onSurfaceVariant
                            },
                        )
                        Text(
                            "  ${entries.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                        if (isDone) {
                            Spacer(Modifier.weight(1f))
                            Icon(
                                Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier
                                    .size(22.dp)
                                    .rotate(chevronRotation),
                            )
                        }
                    }
                }
                if (section == ProjectTaskSection.DONE) {
                    // One item so collapse/expand animates height as a
                    // single piece instead of cards popping in/out.
                    item(key = "section-done-tasks") {
                        AnimatedVisibility(
                            visible = doneExpanded,
                            enter = expandVertically(Motion.standard()) + fadeIn(Motion.fade(180)),
                            exit = shrinkVertically(Motion.standard()) + fadeOut(Motion.fade(140)),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(
                                    if (compactTasks) 8.dp else 12.dp,
                                ),
                            ) {
                                entries.forEach { entry ->
                                    ProjectTaskItem(
                                        entry, compactTasks, onComplete, onEdit, onDelete,
                                        animatePlacement = false,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(entries, key = { it.key }) { entry ->
                        ProjectTaskItem(entry, compactTasks, onComplete, onEdit, onDelete)
                    }
                }
            }
        }
    }
}


@Composable
private fun androidx.compose.foundation.lazy.LazyItemScope.ProjectTaskItem(
    entry: LeaveReturnEntry<Task>,
    compactTasks: Boolean,
    onComplete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    animatePlacement: Boolean = true,
) {
    val task = entry.item
    LeaveReturnItem(
        entry = entry,
        modifier = if (animatePlacement) {
            Modifier.animateItem(
                // Placement spring for siblings/reorders; the
                // leaving/returning card's own height, scale, slide
                // and alpha are driven by LeaveReturnItem, so
                // animateItem fades stay off (double fade).
                placementSpec = Motion.gentle(),
                fadeInSpec = null,
                fadeOutSpec = null,
            )
        } else {
            Modifier
        },
    ) {
        TaskCard(
            task,
            { onComplete(task) },
            { onEdit(task) },
            { onDelete(task) },
            compact = compactTasks,
        )
    }
}
