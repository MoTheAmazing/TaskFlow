package com.taskflow.app.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.core.data.Task
import com.taskflow.app.ui.theme.projectColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun ProjectsScreen(
    projects: List<String>,
    tasks: List<Task>,
    onOpenProject: (String) -> Unit,
    onAddProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddTask: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val colors = MaterialTheme.colorScheme
    // Deleting a project collapses its card out; creating one fades
    // in while siblings placement-spring aside (see LeaveReturn.kt).
    val leaveReturn = rememberLeaveReturn(projects, key = { it })
    val view = LocalView.current
    val taskCounts = tasks.groupBy { it.category }
    var showAddProject by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var projectPendingDelete by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        state = rememberSaveable(saver = LazyListState.Saver) { LazyListState() },
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = pageTopPadding(), bottom = FEED_BOTTOM_CLEARANCE),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Your spaces", style = MaterialTheme.typography.headlineMedium)
                    Text("Keep different parts of life in view.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                IconButton(onClick = { showAddProject = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create project", tint = colors.primary, modifier = Modifier.size(24.dp))
                }
            }
        }
        if (leaveReturn.entries.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Your projects will live here",
                    message = "Create a project to give related tasks a home.",
                    ctaLabel = "Create project",
                    onCta = { showAddProject = true },
                    modifier = Modifier.animateItem(
                        placementSpec = Motion.gentle(),
                        fadeInSpec = Motion.effects(),
                        fadeOutSpec = Motion.effects(),
                    ),
                )
            }
        } else {
            items(leaveReturn.entries, key = { it.key }) { entry ->
                val name = entry.item
                val projectTasks = taskCounts[name].orEmpty()
                val activeCount = projectTasks.count { !it.isCompleted }
                val completedCount = projectTasks.size - activeCount
                LeaveReturnItem(
                    entry = entry,
                    modifier = Modifier.animateItem(
                        placementSpec = Motion.gentle(),
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    ),
                ) {
                Card(
                    onClick = { onOpenProject(name) },
                    modifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                        with(sharedTransitionScope) {
                            Modifier.sharedBounds(
                                rememberSharedContentState(key = "project-$name"),
                                animatedVisibilityScope = animatedVisibilityScope,
                                boundsTransform = BoundsTransform { _, _ -> Motion.standard() },
                            )
                        }
                    } else Modifier,
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val pastel = projectColors(name, colors.background)
                        ProjectProgressRing(
                            completed = completedCount,
                            total = projectTasks.size,
                            trackColor = pastel.container,
                            ringColor = pastel.content,
                            modifier = Modifier.semantics {
                                contentDescription = if (projectTasks.isEmpty()) {
                                    "$name, no tasks yet"
                                } else {
                                    "$name, $completedCount of ${projectTasks.size} tasks done"
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = pastel.content, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                when {
                                    projectTasks.isEmpty() -> "No tasks yet"
                                    activeCount == 0 -> "All ${projectTasks.size} done"
                                    else -> "$activeCount active ${if (activeCount == 1) "task" else "tasks"}" +
                                        if (completedCount > 0) " · $completedCount done" else ""
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Normal,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onAddTask(name) },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add task to $name", tint = colors.primary, modifier = Modifier.size(20.dp))
                        }
                        if (!name.equals("Personal", ignoreCase = true)) {
                            IconButton(
                                onClick = { projectPendingDelete = name },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete project $name",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                }
            }
        }
    }
    if (showAddProject) {
        TaskflowDialog(
            onDismissRequest = { showAddProject = false },
            title = "Create a project",
            confirmLabel = "Create",
            onConfirm = {
                onAddProject(projectName)
                projectName = ""
                showAddProject = false
            },
            confirmEnabled = projectName.isNotBlank(),
            dismissLabel = "Cancel",
            onDismiss = {
                projectName = ""
                showAddProject = false
            },
        ) {
            OutlinedTextField(
                value = projectName,
                onValueChange = { projectName = it },
                singleLine = true,
                label = { Text("Project name") },
                // Nested in the 20dp dialog segment across 20dp padding: 12dp.
                shape = MaterialTheme.shapes.extraSmall,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    projectPendingDelete?.let { name ->
        TaskflowDialog(
            onDismissRequest = { projectPendingDelete = null },
            title = "Delete $name?",
            confirmLabel = "Delete",
            onConfirm = {
                view.rejectHaptic()
                onDeleteProject(name)
                projectPendingDelete = null
            },
            confirmDestructive = true,
            dismissLabel = "Cancel",
        ) {
            Text("Its tasks will be kept and moved to Personal.")
        }
    }
}

/**
 * Pastel progress ring around the project folder icon: track is
 * the pastel container, arc is the pastel content colour, sweep =
 * completed/total (empty project = track only). Same arc
 * construction as the Today momentum ring, gentle spring.
 */
@Composable
private fun ProjectProgressRing(
    completed: Int,
    total: Int,
    trackColor: androidx.compose.ui.graphics.Color,
    ringColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = if (total == 0) 0f else completed.toFloat() / total
    val animatedProgress by animateFloatAsState(
        progress,
        animationSpec = Motion.gentle(),
        label = "projectProgress",
    )
    Box(
        modifier = modifier.size(44.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 3.5.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(trackColor),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

