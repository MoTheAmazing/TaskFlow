package com.taskflow.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.core.data.Task
import com.taskflow.app.ui.theme.projectColors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@Composable
internal fun ProjectsScreen(
    projects: List<String>,
    tasks: List<Task>,
    onOpenProject: (String) -> Unit,
    onAddProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddTask: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val view = LocalView.current
    val taskCounts = tasks.groupBy { it.category }
    var showAddProject by remember { mutableStateOf(false) }
    var projectName by remember { mutableStateOf("") }
    var projectPendingDelete by remember { mutableStateOf<String?>(null) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Your spaces", style = MaterialTheme.typography.headlineMedium)
                    Text("Keep different parts of life in view.", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                IconButton(onClick = { showAddProject = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Create project", tint = colors.primary)
                }
            }
        }
        if (projects.isEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Your projects will live here", fontWeight = FontWeight.SemiBold)
                            Text("Create a project to give related tasks a home.", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            TextButton(
                                onClick = { showAddProject = true },
                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Create project")
                            }
                        }
                    }
                }
            }
        } else {
            items(projects, key = { it }) { name ->
                val projectTasks = taskCounts[name].orEmpty()
                Card(
                    onClick = { onOpenProject(name) },
                    modifier = Modifier.animateItem(
                        fadeOutSpec = tween(220, easing = FastOutSlowInEasing),
                    ),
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
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(pastel.container),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = pastel.content)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            Text("${projectTasks.size} active ${if (projectTasks.size == 1) "task" else "tasks"}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal, color = colors.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { onAddTask(name) },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add task to $name", tint = colors.primary)
                        }
                        if (!name.equals("Personal", ignoreCase = true)) {
                            IconButton(
                                onClick = { projectPendingDelete = name },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Delete,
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
    if (showAddProject) {
        AlertDialog(
            properties = blurredDialogProperties(),
            onDismissRequest = { showAddProject = false },
            title = { Text("Create a project") },
            text = {
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    singleLine = true,
                    label = { Text("Project name") },
                    shape = MaterialTheme.shapes.small,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddProject(projectName)
                        projectName = ""
                        showAddProject = false
                    },
                    enabled = projectName.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        projectName = ""
                        showAddProject = false
                    },
                ) { Text("Cancel") }
            },
        )
    }
    projectPendingDelete?.let { name ->
        AlertDialog(
            properties = blurredDialogProperties(),
            onDismissRequest = { projectPendingDelete = null },
            title = { Text("Delete $name?") },
            text = { Text("Its tasks will be kept and moved to Personal.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        view.rejectHaptic()
                        onDeleteProject(name)
                        projectPendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { projectPendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}
