package com.taskflow.app.ui

import android.app.TimePickerDialog
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardActions
import com.taskflow.app.MainActivity
import com.taskflow.app.TaskViewModel
import com.taskflow.app.core.data.Priority
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.nlp.NaturalLanguageParser
import com.taskflow.app.core.preferences.ColorTheme
import com.taskflow.app.ui.theme.TaskflowTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Destination(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    PROJECTS("Projects"),
    PROJECT_TASKS("Project"),
    COMPLETED("Done"),
    SETTINGS("Settings"),
}

@Composable
fun TaskflowApp(viewModel: TaskViewModel) {
    val context = LocalContext.current
    val tasks by viewModel.tasks.collectAsState()
    val appearance by viewModel.appearance.collectAsState()
    val floatingNavigation by viewModel.floatingNavigation.collectAsState()
    val dailyBriefEnabled by viewModel.dailyBriefEnabled.collectAsState()
    val savedProjects by viewModel.projects.collectAsState()
    val loadedAppearance = appearance
    if (loadedAppearance == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isSystemInDarkTheme()) Color(0xFF171D19) else Color(0xFFF7F6F2)),
        )
        return
    }
    val colorTheme = loadedAppearance.colorTheme
    val darkTheme = colorTheme == ColorTheme.AMOLED_BLACK ||
        (loadedAppearance.darkTheme ?: isSystemInDarkTheme())
    var destination by remember { mutableStateOf(Destination.TODAY) }
    var previousDestination by remember { mutableStateOf(Destination.TODAY) }
    var selectedProject by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var composerProject by remember { mutableStateOf("Personal") }
    var showComposer by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val completeTask: (Task) -> Unit = { task ->
        if (task.isCompleted) {
            viewModel.setCompleted(task, false)
        } else {
            viewModel.setCompleted(task, true)
            coroutineScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "Task completed",
                    actionLabel = "Undo",
                    withDismissAction = true,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.setCompleted(task, false)
                }
            }
        }
    }
    val addTask = {
        editingTask = null
        composerProject = "Personal"
        showComposer = true
    }
    val addTaskToProject: (String) -> Unit = { project ->
        editingTask = null
        composerProject = project
        showComposer = true
    }
    val openSettings = {
        previousDestination = destination.takeUnless { it == Destination.SETTINGS } ?: previousDestination
        destination = Destination.SETTINGS
    }
    val closeSettings = { destination = previousDestination }
    val closeProject = {
        selectedProject = null
        destination = Destination.PROJECTS
    }
    BackHandler(enabled = destination == Destination.SETTINGS || destination == Destination.PROJECT_TASKS) {
        if (destination == Destination.SETTINGS) closeSettings() else closeProject()
    }

    TaskflowTheme(colorTheme = colorTheme, darkTheme = darkTheme) {
        val colors = MaterialTheme.colorScheme
        SideEffect {
            (context as? MainActivity)?.window?.let { window ->
                window.statusBarColor = AndroidColor.TRANSPARENT
                window.navigationBarColor = AndroidColor.TRANSPARENT
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = colors.background,
                contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            modifier = Modifier
                                .padding(horizontal = 20.dp, vertical = if (floatingNavigation) 96.dp else 8.dp)
                                .widthIn(max = 320.dp)
                                .wrapContentWidth(Alignment.CenterHorizontally),
                            shape = MaterialTheme.shapes.medium,
                            containerColor = if (darkTheme) Color(0xFF252525) else colors.inverseSurface,
                            contentColor = if (darkTheme) Color.White else colors.inverseOnSurface,
                            actionColor = if (darkTheme) colors.primary else colors.inversePrimary,
                            dismissActionContentColor = if (darkTheme) colors.onSurfaceVariant else colors.inverseOnSurface,
                        )
                    }
                },
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = destination != Destination.SETTINGS,
                        enter = scaleIn(
                            initialScale = 0.8f,
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                        ) + fadeIn(tween(180)),
                        exit = scaleOut(
                            targetScale = 0.8f,
                            animationSpec = tween(150, easing = FastOutSlowInEasing),
                        ) + fadeOut(tween(130)),
                    ) {
                        FloatingActionButton(
                            onClick = {
                                selectedProject?.takeIf { destination == Destination.PROJECT_TASKS }
                                    ?.let(addTaskToProject) ?: addTask()
                            },
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.padding(bottom = if (floatingNavigation) 100.dp else 8.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add task", modifier = Modifier.size(26.dp))
                        }
                    }
                },
                bottomBar = {
                    if (destination != Destination.SETTINGS && !floatingNavigation) {
                        TaskflowNavigation(
                            selected = if (destination == Destination.PROJECT_TASKS) Destination.PROJECTS else destination,
                            floating = false,
                            onSelect = { destination = it },
                        )
                    }
                },
            ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(innerPadding),
                ) {
                TopBar(
                    darkTheme = darkTheme,
                    canToggleTheme = colorTheme != ColorTheme.AMOLED_BLACK,
                    settingsPage = destination == Destination.SETTINGS,
                    projectPageTitle = "Projects".takeIf { destination == Destination.PROJECT_TASKS },
                    onThemeClick = { viewModel.setDarkTheme(!darkTheme) },
                    onSettingsClick = openSettings,
                    onBackClick = {
                        if (destination == Destination.SETTINGS) closeSettings() else closeProject()
                    },
                )
                AnimatedVisibility(
                    visible = destination != Destination.SETTINGS && destination != Destination.PROJECT_TASKS,
                    enter = fadeIn(tween(190)) + expandVertically(tween(260, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(130)) + shrinkVertically(tween(210, easing = FastOutSlowInEasing)),
                ) {
                    SearchBar(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .padding(horizontal = 22.dp)
                            .padding(bottom = 8.dp),
                    )
                }
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = {
                        if (targetState == Destination.PROJECT_TASKS || initialState == Destination.PROJECT_TASKS) {
                            val openingProject = targetState == Destination.PROJECT_TASKS
                            (
                                fadeIn(tween(240)) +
                                    slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) {
                                        if (openingProject) it / 4 else -it / 4
                                    } +
                                    scaleIn(
                                        initialScale = if (openingProject) 0.97f else 0.99f,
                                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                                    )
                                ).togetherWith(
                                fadeOut(tween(190)) +
                                    slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                                        if (openingProject) -it / 6 else it / 4
                                    } +
                                    scaleOut(
                                        targetScale = if (openingProject) 0.99f else 0.97f,
                                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                                    ),
                            )
                        } else if (targetState == Destination.SETTINGS || initialState == Destination.SETTINGS) {
                            val enteringSettings = targetState == Destination.SETTINGS
                            (
                                fadeIn(tween(240)) +
                                    slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) {
                                        if (enteringSettings) it / 12 else -it / 20
                                    } +
                                    scaleIn(initialScale = 0.985f, animationSpec = tween(320, easing = FastOutSlowInEasing))
                                ).togetherWith(
                                fadeOut(tween(180)) +
                                    slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) {
                                        if (enteringSettings) -it / 24 else it / 12
                                    } +
                                    scaleOut(targetScale = 0.99f, animationSpec = tween(250, easing = FastOutSlowInEasing)),
                            )
                        } else {
                            (fadeIn(tween(190)) + slideInHorizontally(tween(230, easing = FastOutSlowInEasing)) { it / 18 })
                                .togetherWith(
                                    fadeOut(tween(120)) + slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 18 },
                                )
                        }
                    },
                    label = "destination",
                    modifier = Modifier.weight(1f),
                ) { target ->
                    val matching = tasks.filter { task ->
                        query.isBlank() || task.title.contains(query, ignoreCase = true) ||
                            task.description.contains(query, ignoreCase = true) ||
                            task.category.contains(query, ignoreCase = true)
                    }
                    when (target) {
                        Destination.TODAY -> TodayScreen(
                            tasks = matching.filter {
                                !it.isCompleted &&
                                    (it.dueAt == null || isToday(it.dueAt) || it.dueAt < System.currentTimeMillis())
                            },
                            allTasks = matching,
                            onComplete = completeTask,
                            onEdit = { editingTask = it; showComposer = true },
                            onDelete = viewModel::delete,
                            onAdd = addTask,
                        )
                        Destination.UPCOMING -> TaskListScreen(
                            title = "Coming up",
                            subtitle = "A little preparation goes a long way.",
                            tasks = matching.filter {
                                !it.isCompleted && it.dueAt?.let { due -> due > System.currentTimeMillis() && !isToday(due) } == true
                            },
                            onComplete = completeTask,
                            onEdit = { editingTask = it; showComposer = true },
                            onDelete = viewModel::delete,
                            compactTasks = true,
                        )
                        Destination.PROJECTS -> ProjectsScreen(
                            projects = (savedProjects + tasks.map { it.category }).distinct().sortedBy { it.lowercase() },
                            tasks = matching.filterNot { it.isCompleted },
                            onOpenProject = { category ->
                                selectedProject = category
                                destination = Destination.PROJECT_TASKS
                            },
                            onAddProject = viewModel::addProject,
                            onDeleteProject = viewModel::removeProject,
                            onAddTask = addTaskToProject,
                        )
                        Destination.PROJECT_TASKS -> TaskListScreen(
                            title = selectedProject ?: "Project",
                            subtitle = "Tasks in this project, ordered by due date.",
                            tasks = tasks.filter { it.category == selectedProject }
                                .sortedWith(compareBy<Task> { it.dueAt == null }.thenBy { it.dueAt }),
                            onComplete = completeTask,
                            onEdit = { editingTask = it; showComposer = true },
                            onDelete = viewModel::delete,
                            emptyTitle = "No tasks yet",
                            emptyMessage = "Tasks you add to this project will appear here.",
                        )
                        Destination.COMPLETED -> TaskListScreen(
                            title = "All caught up",
                            subtitle = "Look at everything you’ve moved forward.",
                            tasks = matching.filter { it.isCompleted },
                            onComplete = completeTask,
                            onEdit = { editingTask = it; showComposer = true },
                            onDelete = viewModel::delete,
                        )
                        Destination.SETTINGS -> SettingsScreen(
                            colorTheme = colorTheme,
                            onColorThemeChange = viewModel::setColorTheme,
                            floatingNavigation = floatingNavigation,
                            onFloatingNavigationChange = viewModel::setFloatingNavigation,
                            dailyBriefEnabled = dailyBriefEnabled,
                            onDailyBriefEnabledChange = { enabled ->
                                viewModel.setDailyBriefEnabled(enabled)
                                if (enabled) (context as? MainActivity)?.requestReminderPermissionIfNeeded()
                            },
                        )
                    }
                }
                }
                AnimatedVisibility(
                    visible = destination != Destination.SETTINGS && floatingNavigation,
                    modifier = Modifier.align(Alignment.BottomCenter),
                    enter = fadeIn(tween(190)) +
                        slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 3 } +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(320, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(130)) +
                        slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 4 } +
                        scaleOut(targetScale = 0.98f, animationSpec = tween(210, easing = FastOutSlowInEasing)),
                ) {
                    TaskflowNavigation(
                        selected = if (destination == Destination.PROJECT_TASKS) Destination.PROJECTS else destination,
                        floating = true,
                        onSelect = { destination = it },
                    )
                }
            }
            }
            if (showComposer) {
                TaskComposer(
                    task = editingTask,
                    initialCategory = composerProject,
                    projectOptions = (savedProjects + tasks.map { it.category }).distinct().sortedBy { it.lowercase() },
                    onDismiss = { showComposer = false },
                    onDelete = {
                        editingTask?.let(viewModel::delete)
                        showComposer = false
                    },
                    onSave = { title, description, category, priority, dueAt, hasDueTime ->
                        viewModel.save(editingTask?.id, title, description, category, priority, dueAt, hasDueTime)
                        if (dueAt != null) (context as? MainActivity)?.requestReminderPermissionIfNeeded()
                        showComposer = false
                    },
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    darkTheme: Boolean,
    canToggleTheme: Boolean,
    settingsPage: Boolean,
    projectPageTitle: String?,
    onThemeClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onBackClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = if (settingsPage) "Settings" else projectPageTitle,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { if (targetState != null) 8 else -8 })
                    .togetherWith(fadeOut(tween(140)) + slideOutVertically(tween(180)) { if (targetState != null) -5 else 5 })
            },
            label = "topBarTitle",
        ) { pageTitle ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (pageTitle != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
                    }
                    Text(pageTitle, style = MaterialTheme.typography.titleLarge, color = colors.onBackground)
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(colors.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "taskflow",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp,
                        color = colors.onBackground,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = !settingsPage && canToggleTheme,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(130)),
        ) {
            IconButton(onClick = onThemeClick) {
                AnimatedContent(
                    targetState = darkTheme,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = tween(200)))
                            .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.72f, animationSpec = tween(150)))
                    },
                    label = "themeToggleIcon",
                ) { isDark ->
                    Icon(
                        if (isDark) Icons.Outlined.LightMode else Icons.Outlined.NightsStay,
                        contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme",
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = !settingsPage,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(130)),
        ) {
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SearchBar(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        singleLine = true,
        placeholder = { Text("Find a task or project", style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
        trailingIcon = {
            AnimatedVisibility(
                visible = value.isNotEmpty(),
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.7f, animationSpec = tween(150)),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.7f, animationSpec = tween(120)),
            ) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Outlined.Close, "Clear search", modifier = Modifier.size(18.dp))
                }
            }
        },
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = colors.surface,
            focusedContainerColor = colors.surface,
            unfocusedBorderColor = colors.outline.copy(alpha = 0.55f),
            focusedBorderColor = colors.primary,
        ),
    )
}

@Composable
private fun TodayScreen(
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

@Composable
private fun TaskListScreen(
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
) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactTasks) 8.dp else 12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Text(
                    "${tasks.size} ${if (tasks.size == 1) "task" else "tasks"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Normal,
                    color = colors.primary,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        if (tasks.isEmpty()) {
            item {
                val emptyIcon = when {
                    title == "Coming up" -> Icons.Outlined.CalendarMonth
                    title == "All caught up" -> Icons.Outlined.CheckCircle
                    else -> Icons.Outlined.FolderOpen
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(colors.surface)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(colors.primaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(emptyIcon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                    }
                    Text(emptyTitle, fontWeight = FontWeight.SemiBold)
                    Text(emptyMessage, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                TaskCard(
                    task,
                    { onComplete(task) },
                    { onEdit(task) },
                    { onDelete(task) },
                    compact = compactTasks,
                    modifier = Modifier.animateItem(
                        fadeOutSpec = tween(240, easing = FastOutSlowInEasing),
                    ),
                )
            }
        }
    }
}

@Composable
private fun ProjectsScreen(
    projects: List<String>,
    tasks: List<Task>,
    onOpenProject: (String) -> Unit,
    onAddProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onAddTask: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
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
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = colors.primary)
                        Text("Your projects will live here", fontWeight = FontWeight.SemiBold)
                        Text("Create a project to give related tasks a home.", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { showAddProject = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Create project")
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
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(colors.primaryContainer.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = colors.primary)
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
            onDismissRequest = { projectPendingDelete = null },
            title = { Text("Delete $name?") },
            text = { Text("Its tasks will be kept and moved to Personal.") },
            confirmButton = {
                TextButton(
                    onClick = {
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

@Composable
private fun TaskCard(
    task: Task,
    onComplete: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember(task.id) { mutableStateOf(false) }
    val cardColor by animateColorAsState(
        if (task.isCompleted) colors.surface.copy(alpha = 0.68f) else colors.surface,
        animationSpec = tween(220),
        label = "cardColor",
    )
    val titleColor by animateColorAsState(
        if (task.isCompleted) colors.onSurfaceVariant else colors.onSurface,
        animationSpec = tween(200),
        label = "taskTitleColor",
    )
    Card(
        onClick = {
            if (task.description.isNotBlank()) expanded = !expanded else onClick()
        },
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)),
        shape = if (compact) MaterialTheme.shapes.medium else MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = cardColor),
    ) {
        Column(
            modifier = Modifier.padding(
                start = if (compact) 12.dp else 16.dp,
                top = if (compact) 10.dp else 14.dp,
                end = if (compact) 8.dp else 12.dp,
                bottom = if (compact) 10.dp else 12.dp,
            ),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(modifier = Modifier.padding(top = 2.dp)) {
                    CompletionButton(checked = task.isCompleted, onClick = onComplete)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    task.title,
                    modifier = Modifier.weight(1f).padding(top = if (compact) 8.dp else 10.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onClick, modifier = Modifier.size(if (compact) 36.dp else 40.dp)) {
                    Icon(Icons.Outlined.MoreHoriz, contentDescription = "Edit task", tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 48.dp, top = if (compact) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    task.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = colors.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = 96.dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(colors.primaryContainer.copy(alpha = 0.62f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                task.dueAt?.let { due ->
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    Text(
                        formatDue(due, task.hasDueTime),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Normal,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 130.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (task.priority != Priority.NONE) {
                    PriorityMark(task.priority)
                }
            }
            AnimatedVisibility(
                visible = expanded && task.description.isNotBlank(),
                enter = fadeIn(tween(130)) + expandVertically(tween(200)),
                exit = fadeOut(tween(100)) + shrinkVertically(tween(170)),
            ) {
                Column(modifier = Modifier.padding(start = 48.dp, top = 12.dp)) {
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))
                    Text(
                        task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                    )
                    Row {
                        TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 0.dp)) {
                            Text("Edit task", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Normal)
                        }
                        Spacer(Modifier.width(16.dp))
                        TextButton(
                            onClick = onDelete,
                            contentPadding = PaddingValues(horizontal = 0.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = colors.error),
                        ) {
                            Icon(Icons.Outlined.Delete, null, modifier = Modifier.size(16.dp))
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
private fun CompletionButton(checked: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val borderColor by animateColorAsState(
        if (checked) colors.primary else colors.outline,
        animationSpec = tween(190),
        label = "completionBorder",
    )
    val fillColor by animateColorAsState(
        if (checked) colors.primary else Color.Transparent,
        animationSpec = tween(190),
        label = "completionFill",
    )
    val scale by animateFloatAsState(
        if (checked) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 420f),
        label = "checkScale",
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(25.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(fillColor)
                .border(1.7.dp, borderColor, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visible = checked,
                enter = scaleIn(
                    initialScale = 0.4f,
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                ) + fadeIn(tween(150)),
                exit = scaleOut(
                    targetScale = 0.4f,
                    animationSpec = tween(120),
                ) + fadeOut(tween(120)),
            ) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Mark incomplete",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun PriorityMark(priority: Priority) {
    val colors = MaterialTheme.colorScheme
    val (label, color) = when (priority) {
        Priority.NONE -> return
        Priority.HIGH -> "High" to colors.error
        Priority.MEDIUM -> "Medium" to colors.secondary
        Priority.LOW -> "Low" to colors.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(color.copy(alpha = 0.12f))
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
        Text(label, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = color, maxLines = 1)
    }
}

@Composable
private fun UpcomingPreview(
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
            CompletionButton(checked = task.isCompleted, onClick = onComplete)
            Spacer(Modifier.width(8.dp))
            Text(task.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            Text(task.dueAt?.let { formatDue(it, task.hasDueTime) } ?: "", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun TaskflowNavigation(
    selected: Destination,
    floating: Boolean,
    onSelect: (Destination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(if (floating) Modifier else Modifier.background(colors.surface))
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (floating) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
                    .height(68.dp),
                color = colors.surface,
                shape = RoundedCornerShape(34.dp),
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.25f)),
            ) {
                NavigationItems(selected, onSelect)
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                color = colors.surface,
                shape = RoundedCornerShape(0.dp),
                shadowElevation = 0.dp,
            ) {
                NavigationItems(selected, onSelect)
            }
        }
    }
}

@Composable
private fun NavigationItems(selected: Destination, onSelect: (Destination) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Destination.values().filter {
            it == Destination.TODAY || it == Destination.UPCOMING ||
                it == Destination.PROJECTS || it == Destination.COMPLETED
        }.forEach { destination ->
            val active = selected == destination
            val pillColor by animateColorAsState(
                targetValue = if (active) colors.primaryContainer.copy(alpha = 0.72f) else Color.Transparent,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "navPillColor",
            )
            val contentTint by animateColorAsState(
                targetValue = if (active) colors.primary else colors.onSurfaceVariant,
                animationSpec = tween(200, easing = FastOutSlowInEasing),
                label = "navContentTint",
            )
            val icon = when (destination) {
                Destination.TODAY -> Icons.Outlined.WbSunny
                Destination.UPCOMING -> Icons.Outlined.CalendarMonth
                Destination.PROJECTS -> Icons.Outlined.FolderOpen
                Destination.PROJECT_TASKS -> Icons.Outlined.FolderOpen
                Destination.COMPLETED -> Icons.Outlined.CheckCircle
                Destination.SETTINGS -> Icons.Outlined.Settings
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(destination) }
                    .offset(y = (-1).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(pillColor)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = destination.label,
                        tint = contentTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    destination.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentTint,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskComposer(
    task: Task?,
    initialCategory: String,
    projectOptions: List<String>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (String, String, String, Priority, Long?, Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val parser = remember { NaturalLanguageParser() }
    val titleFocusRequester = remember { FocusRequester() }
    var text by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var description by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var category by remember(task?.id, initialCategory) { mutableStateOf(task?.category ?: initialCategory) }
    var priority by remember(task?.id) { mutableStateOf(task?.priority ?: Priority.NONE) }
    var selectedDueAt by remember(task?.id) { mutableStateOf(task?.dueAt) }
    var selectedHasDueTime by remember(task?.id) { mutableStateOf(task?.hasDueTime ?: false) }
    var manualDueOverride by remember(task?.id) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var scheduleMenuExpanded by remember { mutableStateOf(false) }
    var projectMenuExpanded by remember(task?.id) { mutableStateOf(false) }
    var priorityMenuExpanded by remember { mutableStateOf(false) }
    val parsed = remember(text) { parser.parse(text) }
    val parsedDueAt = if (manualDueOverride) {
        selectedDueAt
    } else if (parsed.dueAt != null && text != task?.title) {
        parsed.dueAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } else {
        selectedDueAt
    }
    val parsedHasDueTime = if (manualDueOverride) {
        selectedHasDueTime
    } else if (parsed.dueAt != null && text != task?.title) {
        parsed.recognizedTime
    } else {
        task?.hasDueTime ?: selectedHasDueTime
    }
    val displayTitle = parsed.title.ifBlank { text.trim() }
    // Highlight the date/time phrase the parser consumed, in place, so it
    // doesn't read as part of the title. Only while the parsed date is the
    // one in effect (not manually overridden, not the untouched edit title).
    val highlightRanges = if (!manualDueOverride && parsed.dueAt != null && text != task?.title) {
        parsed.matchedRanges
    } else {
        emptyList()
    }
    val dateHighlight = remember(highlightRanges, colors.primary, colors.primaryContainer) {
        VisualTransformation { input ->
            val annotated = buildAnnotatedString {
                append(input.text)
                highlightRanges.forEach { range ->
                    val start = range.first.coerceIn(0, input.text.length)
                    val end = (range.last + 1).coerceIn(start, input.text.length)
                    if (end > start) {
                        addStyle(
                            SpanStyle(
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                                background = colors.primaryContainer.copy(alpha = 0.65f),
                            ),
                            start,
                            end,
                        )
                    }
                }
            }
            TransformedText(annotated, OffsetMapping.Identity)
        }
    }

    // In-window sheet (not ModalBottomSheet): the composer lives in the
    // activity window, so the keyboard inset animates in the same window
    // as the sheet instead of resizing a separate dialog window, which
    // made the keyboard twitch on dismiss.
    var sheetVisible by remember(task?.id, initialCategory) { mutableStateOf(false) }
    var closing by remember(task?.id, initialCategory) { mutableStateOf(false) }
    var pendingAction by remember(task?.id, initialCategory) { mutableStateOf<(() -> Unit)?>(null) }
    val dragOffset = remember(task?.id, initialCategory) { Animatable(0f) }
    val composerScope = rememberCoroutineScope()

    // Animate out first, then run the captured action exactly once.
    // `closing` guards against double-taps / re-entrant dismissals.
    val closeSheet: (() -> Unit) -> Unit = { action ->
        if (!closing) {
            closing = true
            pendingAction = action
            sheetVisible = false
        }
    }
    val dismissSheet: () -> Unit = { closeSheet(onDismiss) }
    val saveTask: () -> Unit = {
        val finalTitle = parsed.title.ifBlank { text.trim() }
        if (finalTitle.isNotBlank() && !closing) {
            val capturedDescription = description
            val capturedCategory = category
            val capturedPriority = priority
            val capturedDueAt = parsedDueAt
            val capturedHasDueTime = parsedHasDueTime
            closeSheet {
                onSave(
                    finalTitle,
                    capturedDescription,
                    capturedCategory,
                    capturedPriority,
                    capturedDueAt,
                    capturedHasDueTime,
                )
            }
        }
    }
    val deleteTask: () -> Unit = { closeSheet(onDelete) }

    LaunchedEffect(task?.id, initialCategory) {
        sheetVisible = true
        delay(180)
        titleFocusRequester.requestFocus()
        keyboardController?.show()
    }
    // Fire the pending action once the exit animation has finished.
    // The parent keeps this composable mounted until then because
    // showComposer only flips inside the action itself.
    LaunchedEffect(closing) {
        if (closing) {
            delay(300)
            val action = pendingAction
            pendingAction = null
            if (action != null) action() else onDismiss()
        }
    }
    BackHandler(enabled = !closing) { dismissSheet() }


    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = sheetVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = dismissSheet,
                    ),
            )
        }
        AnimatedVisibility(
            visible = sheetVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding(),
            enter = slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(220)),
            exit = slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { it } +
                fadeOut(tween(200)),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = colors.surface,
                contentColor = colors.onSurface,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .offset { IntOffset(0, dragOffset.value.roundToInt()) },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Drag handle: swipe down past the threshold to dismiss.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = rememberDraggableState { delta ->
                                    composerScope.launch {
                                        dragOffset.snapTo(
                                            (dragOffset.value + delta).coerceAtLeast(0f),
                                        )
                                    }
                                },
                                onDragStopped = { velocity ->
                                    if (dragOffset.value > 120f || velocity > 900f) {
                                        dismissSheet()
                                    } else {
                                        dragOffset.animateTo(0f, tween(220))
                                    }
                                },
                            )
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(colors.outline.copy(alpha = 0.6f)),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocusRequester),
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp,
                    color = colors.onSurface,
                ),
                cursorBrush = SolidColor(colors.primary),
                visualTransformation = dateHighlight,
                minLines = 1,
                maxLines = 2,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (text.isNotBlank()) saveTask() else keyboardController?.hide()
                    },
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                "What needs doing?",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        }
                        innerTextField()
                    }
                },
            )
            BasicTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                minLines = 1,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (description.isEmpty()) {
                            Text(
                                "Add a note…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        }
                        innerTextField()
                    }
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    val scheduleLabel = parsedDueAt?.let {
                        val local = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                        val dateLabel = when (local.toLocalDate()) {
                            LocalDate.now() -> "Today"
                            LocalDate.now().plusDays(1) -> "Tmrw"
                            else -> local.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                        }
                        if (parsedHasDueTime) {
                            val timeLabel = local.format(
                                DateTimeFormatter.ofPattern(
                                    if (local.minute == 0) "ha" else "h:mma",
                                    Locale.getDefault(),
                                ),
                            ).lowercase(Locale.getDefault())
                            "$dateLabel $timeLabel"
                        } else {
                            dateLabel
                        }
                    } ?: "Schedule"
                    ComposerChip(
                        label = scheduleLabel,
                        width = 148.dp,
                        icon = Icons.Outlined.CalendarMonth,
                        selected = parsedDueAt != null,
                        expanded = scheduleMenuExpanded,
                        onClick = {
                            scheduleMenuExpanded = true
                        },
                    )
                    DropdownMenu(
                        expanded = scheduleMenuExpanded,
                        onDismissRequest = { scheduleMenuExpanded = false },
                        modifier = Modifier.widthIn(min = 208.dp),
                        shape = MaterialTheme.shapes.large,
                        properties = PopupProperties(focusable = false),
                    ) {
                        listOf(
                            "Today" to LocalDate.now(),
                            "Tomorrow" to LocalDate.now().plusDays(1),
                            "In a week" to LocalDate.now().plusWeeks(1),
                            "In a month" to LocalDate.now().plusMonths(1),
                        ).forEach { (label, date) ->
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text(label) },
                                leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                                onClick = {
                                    selectedDueAt = LocalDateTime.of(date, LocalTime.MIDNIGHT)
                                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    selectedHasDueTime = false
                                    manualDueOverride = true
                                    scheduleMenuExpanded = false
                                },
                            )
                        }
                        DropdownMenuItem(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            text = { Text("Choose date") },
                            leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                            onClick = {
                                scheduleMenuExpanded = false
                                showDatePicker = true
                            },
                        )
                        DropdownMenuItem(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            text = { Text(if (parsedHasDueTime) "Change time" else "Add time") },
                            leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                            onClick = {
                                scheduleMenuExpanded = false
                                val existing = if (parsedHasDueTime) {
                                    parsedDueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
                                } else {
                                    null
                                } ?: LocalTime.of(9, 0)
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        val date = parsedDueAt?.let {
                                            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                                        } ?: LocalDate.now()
                                        selectedDueAt = LocalDateTime.of(date, LocalTime.of(hour, minute))
                                            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                        selectedHasDueTime = true
                                        manualDueOverride = true
                                        if (parsedDueAt == null && text.isNotBlank()) {
                                            text = "${text.trim()} today"
                                        }
                                    },
                                    existing.hour,
                                    existing.minute,
                                    false,
                                ).show()
                            },
                        )
                        if (parsedDueAt != null) {
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text("Remove schedule") },
                                leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                                onClick = {
                                    text = displayTitle
                                    selectedDueAt = null
                                    selectedHasDueTime = false
                                    manualDueOverride = true
                                    scheduleMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                Box {
                    ComposerChip(
                        label = category,
                        width = 148.dp,
                        icon = Icons.Outlined.FolderOpen,
                        selected = category != initialCategory,
                        expanded = projectMenuExpanded,
                        onClick = {
                            projectMenuExpanded = true
                        },
                    )
                    DropdownMenu(
                        expanded = projectMenuExpanded,
                        onDismissRequest = { projectMenuExpanded = false },
                        modifier = Modifier.widthIn(min = 192.dp),
                        shape = MaterialTheme.shapes.large,
                        properties = PopupProperties(focusable = false),
                    ) {
                        projectOptions.forEach { project ->
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text(project) },
                                onClick = {
                                    category = project
                                    projectMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                Box {
                    val priorityDot = when (priority) {
                        Priority.NONE -> colors.outline
                        Priority.HIGH -> colors.error
                        Priority.MEDIUM -> colors.secondary
                        Priority.LOW -> colors.primary
                    }
                    ComposerChip(
                        width = 148.dp,
                        label = if (priority == Priority.NONE) {
                            "Priority"
                        } else {
                            priority.name.lowercase().replaceFirstChar { it.uppercase() }
                        },
                        dotColor = priorityDot,
                        selected = priority != Priority.NONE,
                        expanded = priorityMenuExpanded,
                        onClick = {
                            priorityMenuExpanded = true
                        },
                    )
                    DropdownMenu(
                        expanded = priorityMenuExpanded,
                        onDismissRequest = { priorityMenuExpanded = false },
                        modifier = Modifier.widthIn(min = 176.dp),
                        shape = MaterialTheme.shapes.large,
                        properties = PopupProperties(focusable = false),
                    ) {
                        Priority.values().forEach { option ->
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text(option.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    priority = option
                                    priorityMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (task != null) {
                    IconButton(onClick = deleteTask) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete task",
                            tint = colors.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    "Enter saves",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (task != null) 2.dp else 0.dp),
                )
                Button(
                    onClick = saveTask,
                    enabled = text.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(
                        if (task == null) "Add task" else "Save changes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                    }
                }
            }
        }
    }
    }

    if (showDatePicker) {
        val initialDate = parsedDueAt?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate?.atStartOfDay(ZoneId.of("UTC"))?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                            val time = if (parsedHasDueTime) {
                                parsedDueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
                            } else {
                                null
                            } ?: LocalTime.MIDNIGHT
                            selectedDueAt = LocalDateTime.of(date, time)
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            selectedHasDueTime = parsedHasDueTime
                            manualDueOverride = true
                        }
                        showDatePicker = false
                    },
                ) { Text("Set date") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ComposerChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    dotColor: Color? = null,
    selected: Boolean = false,
    expanded: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurface,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary.copy(alpha = 0.5f) else colors.outline.copy(alpha = 0.5f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipBorder",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.primary,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipIconTint",
    )
    val animatedDotColor by animateColorAsState(
        targetValue = dotColor ?: Color.Transparent,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "composerChipDotColor",
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "composerChipArrowRotation",
    )
    Surface(
        onClick = onClick,
        color = containerColor,
        contentColor = contentColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .width(width)
            .height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(animatedDotColor),
                )
            } else if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
            }
            AnimatedContent(
                modifier = Modifier.weight(1f).height(20.dp),
                contentAlignment = Alignment.CenterStart,
                targetState = label,
                transitionSpec = {
                    (fadeIn(tween(150)) + slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 3 })
                        .togetherWith(fadeOut(tween(110)) + slideOutVertically(tween(150)) { -it / 3 })
                },
                label = "composerChipLabel",
            ) { visibleLabel ->
                Text(
                    visibleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(arrowRotation),
            )
        }
    }
}

private fun isToday(timestamp: Long): Boolean =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()

private fun formatDue(timestamp: Long, hasTime: Boolean): String {
    val dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val date = dateTime.toLocalDate()
    if (!hasTime) {
        return when (date) {
            LocalDate.now() -> "Today"
            LocalDate.now().plusDays(1) -> "Tomorrow"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        }
    }
    return when (date) {
        LocalDate.now() -> "Today, ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))}"
        LocalDate.now().plusDays(1) -> "Tomorrow, ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))}"
        else -> dateTime.format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.getDefault()))
    }
}
