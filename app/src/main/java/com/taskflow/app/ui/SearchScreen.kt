package com.taskflow.app.ui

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.core.data.Task
import com.taskflow.app.ui.theme.projectColors

@Composable
internal fun SearchScreen(
    query: String,
    onQueryChange: (String) -> Unit,
    tasks: List<Task>,
    projects: List<String>,
    allTasks: List<Task>,
    onComplete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onOpenProject: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val blurEnabled = rememberBlurEnabled()
    val resultsState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val density = LocalDensity.current
    var resultsHeightPx by remember { mutableIntStateOf(0) }
    // Scroll gate: 0 exactly at rest (first heading sharp — never blurred
    // at rest, the PR #28 lesson), ramping to 1 over the first strip-height
    // of scroll. Quantised so scrolling recomposes only on gate steps.
    val scrollGate by remember {
        derivedStateOf {
            val stripPx = with(density) { SEARCH_TOP_STRIP.toPx() }
            val raw = if (resultsState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (resultsState.firstVisibleItemScrollOffset / stripPx).coerceIn(0f, 1f)
            }
            (raw * 20f).toInt() / 20f
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        SearchBar(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .padding(horizontal = 22.dp)
                .padding(top = topContentPadding(marginBelowBar = 0.dp), bottom = 8.dp),
            autoFocus = true,
        )
        // Blur-off fallback (toggle / battery saver / pre-API-31 /
        // reduced motion): no blur, so a hairline
        // separates scrolled results from the field. Hidden at rest.
        if (!blurEnabled && scrollGate > 0f) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 22.dp),
                color = colors.outlineVariant,
            )
        }
        when {
            query.isBlank() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 22.dp, vertical = 16.dp),
            ) {
                // Blank page: unified empty state, room below for recents later.
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Search tasks and projects",
                    message = "Results appear as you type.",
                )
            }
            tasks.isEmpty() && projects.isEmpty() -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 22.dp, vertical = 16.dp),
            ) {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No results",
                    message = "Nothing matches \u201c$query\u201d yet.",
                )
            }
            else -> Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = resultsState,
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { resultsHeightPx = it.height }
                    .searchTopStripBlur(
                        enabled = blurEnabled,
                        gate = scrollGate,
                        stripFraction = if (resultsHeightPx > 0) {
                            with(density) { SEARCH_TOP_STRIP.toPx() } / resultsHeightPx
                        } else {
                            0.04f
                        },
                    ),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = FEED_BOTTOM_CLEARANCE),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (projects.isNotEmpty()) {
                    item(key = "projects-heading") {
                        Text(
                            "Projects",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    items(projects, key = { "project-$it" }) { project ->
                        val activeTaskCount = allTasks.count { it.category == project && !it.isCompleted }
                        Card(
                            onClick = { onOpenProject(project) },
                            modifier = Modifier.animateItem(
                                placementSpec = Motion.gentle(),
                                fadeInSpec = Motion.effects(),
                                fadeOutSpec = Motion.fade(220),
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
                                val pastel = projectColors(project, colors.background)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(pastel.container),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = pastel.content,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(project, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "$activeTaskCount active ${if (activeTaskCount == 1) "task" else "tasks"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Normal,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
                if (tasks.isNotEmpty()) {
                    item(key = "tasks-heading") {
                        Column {
                            if (projects.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                                    color = colors.outlineVariant,
                                )
                            }
                            Text(
                                "Tasks",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
                items(tasks, key = { "task-${it.id}" }) { task ->
                    TaskCard(
                        task = task,
                        onComplete = { onComplete(task) },
                        onClick = { onEdit(task) },
                        onDelete = { onDelete(task) },
                    )
                }
            }
            // Melt overlay: background gradient over the strip so
            // scrolled results fade into the field area instead of
            // slicing at the list's top edge (hard black cutoff).
            // Alpha follows the scroll gate; at rest it is invisible
            // and gate is 0 so resting content is fully sharp.
            if (scrollGate > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SEARCH_TOP_STRIP)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to colors.background.copy(alpha = 0.92f * scrollGate),
                                    0.55f to colors.background.copy(alpha = 0.45f * scrollGate),
                                    1f to Color.Transparent,
                                ),
                            ),
                        ),
                )
            }
            }
        }
    }
}