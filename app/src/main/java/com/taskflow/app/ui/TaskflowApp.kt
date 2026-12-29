package com.taskflow.app.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Snackbar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.taskflow.app.MainActivity
import com.taskflow.app.ShortcutAction
import com.taskflow.app.TaskViewModel
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.preferences.ColorTheme
import com.taskflow.app.core.update.AppUpdate
import com.taskflow.app.core.update.UpdateCheckResult
import com.taskflow.app.core.update.PreviewCheckResult
import com.taskflow.app.core.update.UpdateInfo
import com.taskflow.app.core.update.UpdatePreferences
import com.taskflow.app.ui.theme.TaskflowTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

internal enum class Destination(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    PROJECTS("Projects"),
    PROJECT_TASKS("Project"),
    COMPLETED("Done"),
    SETTINGS("Settings"),
    SEARCH("Search"),
}

@Composable
fun TaskflowApp(viewModel: TaskViewModel) {
    val context = LocalContext.current
    val tasks by viewModel.tasks.collectAsState()
    val appearance by viewModel.appearance.collectAsState()
    val floatingNavigation by viewModel.floatingNavigation.collectAsState()
    val taskRemindersEnabled by viewModel.taskRemindersEnabled.collectAsState()
    val calendarEventsEnabled by viewModel.calendarEventsEnabled.collectAsState()
    val calendarOptInDismissed by viewModel.calendarOptInDismissed.collectAsState()
    val hiddenCalendarIds by viewModel.hiddenCalendarIds.collectAsState()
    val expandedCalendarAccounts by viewModel.expandedCalendarAccounts.collectAsState()
    val collapsedCalendarAccounts by viewModel.collapsedCalendarAccounts.collectAsState()
    val dailyBriefEnabled by viewModel.dailyBriefEnabled.collectAsState()
    val reminderLead by viewModel.reminderLead.collectAsState()
    val briefMorningMinutes by viewModel.briefMorningMinutes.collectAsState()
    val briefAfternoonMinutes by viewModel.briefAfternoonMinutes.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val useSystemFont by viewModel.useSystemFont.collectAsState()
    val blurEnabledPref by viewModel.blurEnabled.collectAsState()
    var calendarPermissionGranted by remember(context) {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALENDAR,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    // Set when a permission request comes back denied, so a
    // permanent denial (no rationale, system auto-denies further
    // requests) can route to app Settings instead of a dead button.
    var calendarPermissionDenied by remember(context) { mutableStateOf(false) }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        calendarPermissionGranted = granted
        calendarPermissionDenied = !granted
        viewModel.setCalendarEventsEnabled(granted)
    }
    LifecycleResumeEffect(calendarEventsEnabled, context) {
        calendarPermissionGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR,
        ) == PackageManager.PERMISSION_GRANTED
        if (calendarPermissionGranted) calendarPermissionDenied = false
        if (!calendarPermissionGranted && calendarEventsEnabled == true) {
            viewModel.setCalendarEventsEnabled(false)
        }
        onPauseOrDispose { }
    }
    val activity = context as? MainActivity
    val calendarPermissionPermanentlyDenied = !calendarPermissionGranted &&
        calendarPermissionDenied && activity != null &&
        !ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.READ_CALENDAR,
        )
    val enableCalendar: () -> Unit = {
        when {
            calendarPermissionGranted -> viewModel.setCalendarEventsEnabled(true)
            calendarPermissionPermanentlyDenied -> {
                // The system would auto-deny another request without
                // showing anything; app Settings is the only route.
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                }
            }
            else -> calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }
    val calendarAccessAvailable = calendarPermissionGranted && calendarEventsEnabled == true
    HapticsSettings.enabled = hapticsEnabled
    val savedProjects by viewModel.projects.collectAsState()
    val loadedAppearance = appearance
    if (loadedAppearance == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isSystemInDarkTheme()) Color(0xFF101820) else Color(0xFFEEF2F5)),
        )
        return
    }
    val colorTheme = loadedAppearance.colorTheme
    val darkTheme = colorTheme == ColorTheme.AMOLED_BLACK ||
        (loadedAppearance.darkTheme ?: isSystemInDarkTheme())
    var destination by remember { mutableStateOf(Destination.TODAY) }
    // Bumped when the current tab is re-tapped (Today/Upcoming scroll
    // back to top/today instead of doing nothing).
    var retapTick by remember { mutableStateOf(0) }
    val selectDestination: (Destination) -> Unit = { target ->
        if (target == destination &&
            (target == Destination.TODAY || target == Destination.UPCOMING)
        ) {
            retapTick++
        } else {
            destination = target
        }
    }
    var previousDestination by remember { mutableStateOf(Destination.TODAY) }
    var searchOrigin by remember { mutableStateOf(Destination.TODAY) }
    var settingsPage by remember { mutableStateOf(SettingsPage.ROOT) }
    var selectedProject by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var composerProject by remember { mutableStateOf("Personal") }
    // Shortcut/deep-link prefill for the composer: set only by a
    // NEW_TASK request carrying a title/category, keyed by request id
    // so the composer applies it exactly once. Opening is all it
    // does — saving still needs the user's Add task tap.
    var composerPrefillTitle by remember { mutableStateOf<String?>(null) }
    var composerPrefillCategory by remember { mutableStateOf<String?>(null) }
    var composerPrefillDate by remember { mutableStateOf<String?>(null) }
    var composerPrefillPriority by remember {
        mutableStateOf<com.taskflow.app.core.data.Priority?>(null)
    }
    var composerPrefillRequestId by remember { mutableStateOf(0L) }
    val shortcutRequest by viewModel.shortcutRequest.collectAsState()
    // The composer observes this state in its own restart scope. Reading it
    // here would recompose Scaffold and relayout the FAB on every toggle.
    val showComposer = remember { mutableStateOf(false) }
    var autoUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    // Automatic update check: at most once a day, and never for a version the
    // user already dismissed with "Later". Manual checks live in About.
    // With the preview-builds dev option on, also prompt for a preview newer
    // than the last one installed through the app (official update wins).
    LaunchedEffect(Unit) {
        // Any APK from a previous install attempt is done with now.
        AppUpdate.cleanUpdateCache(context)
        val preferences = UpdatePreferences(context)
        val now = System.currentTimeMillis()
        val autoCheck = preferences.autoCheckEnabled.first()
        if (AppUpdate.shouldAutoCheck(autoCheck, preferences.lastCheckMs.first(), now)) {
            val result = AppUpdate.check(context)
            if (result is UpdateCheckResult.Available &&
                result.info.version != preferences.dismissedVersion.first()
            ) {
                autoUpdate = result.info
            }
        }
        if (autoUpdate == null &&
            preferences.previewBuildsEnabled.first() &&
            AppUpdate.shouldAutoCheck(autoCheck, preferences.lastPreviewCheckMs.first(), now)
        ) {
            val preview = AppUpdate.checkPreview(context)
            if (preview is PreviewCheckResult.Found &&
                preview.info.previewRun > preferences.lastInstalledPreviewRun.first() &&
                preview.info.version != preferences.dismissedPreviewTag.first()
            ) {
                autoUpdate = preview.info
            }
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    // The composer sheet covers the snackbar zone; a toast left running
    // underneath it would expire unseen, so opening the composer
    // dismisses any showing toast.
    LaunchedEffect(showComposer) {
        snapshotFlow { showComposer.value }.collect { visible ->
            if (visible) snackbarHostState.currentSnackbarData?.dismiss()
        }
    }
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
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.setCompleted(task, false)
                }
            }
        }
    }
    // Same toast as completion (themed host above the FAB, Short = 4s):
    // delete is immediate, Undo restores the exact task snapshot and
    // reschedules its reminders. Covers every delete entry point,
    // including the composer's Delete (the sheet closes first, then the
    // toast shows in the Scaffold host). Opening the composer dismisses
    // a showing toast, as with completion, so Undo can't expire unseen
    // under the sheet.
    val deleteTask: (Task) -> Unit = { task ->
        viewModel.delete(task)
        coroutineScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Task deleted",
                actionLabel = "Undo",
                withDismissAction = true,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restore(task)
            }
        }
    }
    val morphState = remember { ComposerMorphState() }
    val addTask = {
        if (!morphState.inputLocked) {
        morphState.originRect = morphState.fabRect
        morphState.originIsFab = true
        morphState.originCornerRadius = 24.dp
        editingTask = null
        composerProject = "Personal"
        showComposer.value = true
        }
    }
    val addTaskOnDate: (java.time.LocalDate) -> Unit = { date ->
        if (!morphState.inputLocked) {
            morphState.originRect = morphState.fabRect
            morphState.originIsFab = true
            morphState.originCornerRadius = 24.dp
            editingTask = null
            composerProject = "Personal"
            composerPrefillTitle = null
            composerPrefillCategory = null
            composerPrefillDate = date.toString()
            composerPrefillPriority = null
            composerPrefillRequestId = System.currentTimeMillis()
            showComposer.value = true
        }
    }
    val addTaskToProject: (String) -> Unit = { project ->
        if (!morphState.inputLocked) {
        morphState.originRect = morphState.fabRect
        morphState.originIsFab = true
        morphState.originCornerRadius = 24.dp
        editingTask = null
        composerProject = project
        showComposer.value = true
        }
    }
    // Single FAB tap semantics: real FAB and composer exit-phase
    // re-open taps (intercepted above the FAB) both call this.
    val fabClick = {
        // Input lockout: ignore FAB taps while the composer morph
        // or keyboard animation is still running.
        if (!morphState.inputLocked) {
            selectedProject
                ?.takeIf { destination == Destination.PROJECT_TASKS }
                ?.let(addTaskToProject) ?: addTask()
        }
    }
    val openSettings = {
        previousDestination = destination.takeUnless { it == Destination.SETTINGS } ?: previousDestination
        settingsPage = SettingsPage.ROOT
        destination = Destination.SETTINGS
    }
    val closeSettings = {
        settingsPage = SettingsPage.ROOT
        destination = previousDestination
    }
    val settingsBack = {
        if (settingsPage != SettingsPage.ROOT) {
            settingsPage = SettingsPage.ROOT
        } else {
            closeSettings()
        }
    }
    val closeProject = {
        selectedProject = null
        destination = Destination.PROJECTS
    }
    val openSearch = {
        searchOrigin = destination
        query = ""
        destination = Destination.SEARCH
    }
    val closeSearch = {
        query = ""
        destination = searchOrigin
    }
    // Launcher shortcuts / deep links (MainActivity parses the
    // intent, singleTop delivers repeats via onNewIntent). Each
    // request id is handled once, then consumed.
    // Keyed on tasks too: a widget edit tap on cold start arrives
    // before Room has emitted, so EDIT_TASK waits (unconsumed)
    // until the task can be found instead of being dropped.
    LaunchedEffect(shortcutRequest?.id, tasks) {
        val request = shortcutRequest ?: return@LaunchedEffect
        when (request.action) {
            ShortcutAction.TODAY -> {
                showComposer.value = false
                query = ""
                selectedProject = null
                destination = Destination.TODAY
            }
            ShortcutAction.SEARCH -> {
                showComposer.value = false
                if (destination != Destination.SEARCH) {
                    searchOrigin = destination
                }
                query = request.title.orEmpty()
                destination = Destination.SEARCH
            }
            ShortcutAction.EDIT_TASK -> {
                val task = tasks.firstOrNull { it.id == request.taskId }
                if (task == null) {
                    // Still loading (or the task is gone): keep the
                    // request pending while tasks are empty; once
                    // loaded, a missing id just lands on Today.
                    if (tasks.isEmpty()) return@LaunchedEffect
                    destination = Destination.TODAY
                } else {
                    if (destination == Destination.SETTINGS ||
                        destination == Destination.SEARCH
                    ) {
                        destination = Destination.TODAY
                    }
                    morphState.originRect = morphState.fabRect
                    morphState.originIsFab = true
                    morphState.originCornerRadius = 24.dp
                    editingTask = task
                    composerProject = task.category
                    showComposer.value = true
                }
            }
            ShortcutAction.NEW_TASK -> {
                // Land somewhere the FAB/composer belong before
                // opening, so the morph origin is the real FAB.
                if (destination == Destination.SETTINGS ||
                    destination == Destination.SEARCH
                ) {
                    destination = Destination.TODAY
                }
                morphState.originRect = morphState.fabRect
                morphState.originIsFab = true
                morphState.originCornerRadius = 24.dp
                editingTask = null
                composerProject = request.category
                    ?.takeIf { it in savedProjects } ?: "Personal"
                composerPrefillTitle = request.title
                composerPrefillCategory = request.category
                    ?.takeIf { it in savedProjects }
                composerPrefillDate = request.date
                composerPrefillPriority = request.priority
                composerPrefillRequestId = request.id
                showComposer.value = true
            }
        }
        viewModel.consumeShortcutRequest(request.id)
    }
    // Predictive back (Sameer navigation.md, adapted without a
    // Nav3 rewrite): detail destinations scrub with the gesture —
    // elastic slide from either edge, scale, rounded corners —
    // over the real back-target screen, dimmed/blurred as an
    // underlay. Composer keeps its own BackHandler: scrubbing the
    // morph would fight the keyboard/input-lockout machinery, so
    // this handler disables itself while the composer is open.
    val predictiveBack = remember { PredictiveBackState() }
    val predictiveEnabled = destination == Destination.SEARCH ||
        destination == Destination.SETTINGS ||
        destination == Destination.PROJECT_TASKS
    val backTarget = when (destination) {
        Destination.SEARCH -> searchOrigin
        Destination.SETTINGS ->
            if (settingsPage != SettingsPage.ROOT) Destination.SETTINGS
            else previousDestination
        else -> Destination.PROJECTS
    }
    // Freeze the underlay target once a gesture commits: after
    // the swap, backTarget recomputes from the NEW destination
    // (Settings sub-page -> root flips it to the previous tab),
    // and a live underlay would switch content mid-cover and
    // ghost over the page it is meant to match.
    var frozenUnderlayTarget by remember { mutableStateOf(backTarget) }
    var frozenUnderlayPage by remember { mutableStateOf(SettingsPage.ROOT) }
    LaunchedEffect(predictiveBack.committing) {
        if (predictiveBack.committing) {
            frozenUnderlayTarget = backTarget
            frozenUnderlayPage =
                if (backTarget == Destination.SETTINGS) SettingsPage.ROOT
                else settingsPage
        }
    }
    val underlayTarget =
        if (predictiveBack.committing) frozenUnderlayTarget else backTarget
    val underlayPage =
        if (predictiveBack.committing) frozenUnderlayPage
        else if (backTarget == Destination.SETTINGS) SettingsPage.ROOT
        else settingsPage
    PredictiveBackController(
        state = predictiveBack,
        // Stay enabled while active: disabling on the swap
        // (detail -> tab) cancelled the commit coroutine
        // mid-cover and animated progress back over the new page.
        enabled = predictiveEnabled || predictiveBack.active,
        composerVisible = showComposer,
        onBack = {
            when (destination) {
                Destination.SEARCH -> closeSearch()
                Destination.SETTINGS -> settingsBack()
                else -> closeProject()
            }
        },
    )

    TaskflowTheme(colorTheme = colorTheme, darkTheme = darkTheme, useSystemFont = useSystemFont) {
      CompositionLocalProvider(
        LocalComposerMorph provides morphState,
        LocalBlurEnabled provides blurEnabledPref,
      ) {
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
        val blurEnabled = rememberBlurEnabled()
        // Composer backdrop blur is applied in the layer phase
        // below (graphicsLayer renderEffect reading progress
        // there). Reading the radius in composition recomposed
        // the whole Scaffold every animation frame, and
        // uniformBlur dropping its modifier at radius 0 changed
        // the modifier chain structure on every toggle — both
        // read as jank/ghosting during spam.
        val destinationContent: @Composable (Destination, SettingsPage) -> Unit =
            { target, page ->
                when (target) {
                    Destination.TODAY -> TodayScreen(
                        tasks = tasks.filter {
                            !it.isCompleted &&
                                (it.dueAt == null || isToday(it.dueAt) || it.dueAt < System.currentTimeMillis())
                        },
                        allTasks = tasks,
                        onComplete = completeTask,
                        onEdit = { if (!morphState.inputLocked) { editingTask = it; showComposer.value = true } },
                        onDelete = deleteTask,
                        onAdd = addTask,
                        calendarEnabled = calendarAccessAvailable,
                        hiddenCalendarIds = hiddenCalendarIds,
                        showCalendarOptIn = calendarEventsEnabled == false &&
                            calendarOptInDismissed == false,
                        onEnableCalendar = enableCalendar,
                        onDismissCalendarOptIn = {
                            viewModel.setCalendarOptInDismissed(true)
                        },
                        calendarPermissionPermanentlyDenied =
                            calendarPermissionPermanentlyDenied,
                        onOpenEvent = { openCalendarEvent(context, it) },
                        retapTick = retapTick,
                    )
                    Destination.UPCOMING -> UpcomingCalendarScreen(
                        tasks = tasks,
                        calendarEnabled = calendarAccessAvailable,
                        hiddenCalendarIds = hiddenCalendarIds,
                        onAddTaskOnDate = addTaskOnDate,
                        onAddCalendarEvent = { date -> openNewCalendarEvent(context, date) },
                        retapTick = retapTick,
                        onComplete = completeTask,
                        onEdit = { if (!morphState.inputLocked) { editingTask = it; showComposer.value = true } },
                        onDelete = deleteTask,
                        onOpenEvent = { openCalendarEvent(context, it) },
                    )
                    Destination.PROJECTS -> ProjectsScreen(
                        projects = (savedProjects + tasks.map { it.category }).distinct().sortedBy { it.lowercase() },
                        tasks = tasks,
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
                        onEdit = { if (!morphState.inputLocked) { editingTask = it; showComposer.value = true } },
                        onDelete = deleteTask,
                        emptyTitle = "No tasks yet",
                        emptyMessage = "Tasks you add to this project will appear here.",
                    )
                    Destination.COMPLETED -> TaskListScreen(
                        title = "All caught up",
                        subtitle = "Look at everything you’ve moved forward.",
                        tasks = tasks.filter { it.isCompleted },
                        onComplete = completeTask,
                        onEdit = { if (!morphState.inputLocked) { editingTask = it; showComposer.value = true } },
                        onDelete = deleteTask,
                    )
                    Destination.SETTINGS -> SettingsScreen(
                        colorTheme = colorTheme,
                        onColorThemeChange = viewModel::setColorTheme,
                        darkTheme = darkTheme,
                        onDarkThemeChange = viewModel::setDarkTheme,
                        floatingNavigation = floatingNavigation,
                        onFloatingNavigationChange = viewModel::setFloatingNavigation,
                        taskRemindersEnabled = taskRemindersEnabled,
                        onTaskRemindersEnabledChange = { enabled ->
                            viewModel.setTaskRemindersEnabled(enabled)
                            if (enabled) (context as? MainActivity)?.requestReminderPermissionIfNeeded()
                        },
                        dailyBriefEnabled = dailyBriefEnabled,
                        onDailyBriefEnabledChange = { enabled ->
                            viewModel.setDailyBriefEnabled(enabled)
                            if (enabled) (context as? MainActivity)?.requestReminderPermissionIfNeeded()
                        },
                        reminderLead = reminderLead,
                        onReminderLeadChange = viewModel::setReminderLead,
                        briefMorningMinutes = briefMorningMinutes,
                        onBriefMorningMinutesChange = viewModel::setBriefMorningMinutes,
                        briefAfternoonMinutes = briefAfternoonMinutes,
                        onBriefAfternoonMinutesChange = viewModel::setBriefAfternoonMinutes,
                        hapticsEnabled = hapticsEnabled,
                        onHapticsEnabledChange = viewModel::setHapticsEnabled,
                        useSystemFont = useSystemFont,
                        onUseSystemFontChange = viewModel::setUseSystemFont,
                        blurEnabled = blurEnabledPref,
                        onBlurEnabledChange = viewModel::setBlurEnabled,
                        currentPage = page,
                        suppressPageTransition = predictiveBack.commitSnap,
                        onPageChange = { settingsPage = it },
                        calendarEventsEnabled = calendarEventsEnabled == true,
                        calendarPermissionPermanentlyDenied =
                            calendarPermissionPermanentlyDenied,
                        onCalendarEventsEnabledChange = { enabled ->
                            if (enabled) enableCalendar() else viewModel.setCalendarEventsEnabled(false)
                        },
                        hiddenCalendarIds = hiddenCalendarIds.orEmpty(),
                        onCalendarHiddenChange = viewModel::setCalendarHidden,
                        expandedCalendarAccounts = expandedCalendarAccounts,
                        collapsedCalendarAccounts = collapsedCalendarAccounts,
                        onCalendarAccountExpandedChange =
                            viewModel::setCalendarAccountExpanded,
                        onExportBackup = viewModel::exportBackupJson,
                        onImportBackup = viewModel::importBackup,
                    )
                    Destination.SEARCH -> {
                        val matchingTasks = if (query.isBlank()) {
                            emptyList()
                        } else {
                            tasks.filter { task ->
                                task.title.contains(query, ignoreCase = true) ||
                                    task.description.contains(query, ignoreCase = true) ||
                                    task.category.contains(query, ignoreCase = true)
                            }.sortedBy { it.isCompleted }
                        }
                        val matchingProjects = if (query.isBlank()) {
                            emptyList()
                        } else {
                            (savedProjects + tasks.map { it.category })
                                .distinct()
                                .filter { it.contains(query, ignoreCase = true) }
                                .sortedBy { it.lowercase() }
                        }
                        SearchScreen(
                            query = query,
                            onQueryChange = { query = it },
                            tasks = matchingTasks,
                            projects = matchingProjects,
                            allTasks = tasks,
                            onComplete = completeTask,
                            onEdit = { if (!morphState.inputLocked) { editingTask = it; showComposer.value = true } },
                            onDelete = deleteTask,
                            onOpenProject = { category ->
                                selectedProject = category
                                query = ""
                                destination = Destination.PROJECT_TASKS
                            },
                        )
                    }
                }
            }
        val showFloatingNav = destination != Destination.SETTINGS &&
            destination != Destination.SEARCH && floatingNavigation
        Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
            // Underlay: the real back-target screen, composed only
            // while the predictive gesture is active, dimmed and
            // blurred (Sameer's UnderlayBlur: 0.25 dim, 12dp blur,
            // both clearing as progress completes), scaling up
            // from 0.96. Non-interactive and semantics-cleared: it
            // is a peek, not a second live screen.
            if (predictiveBack.scrubbing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // The underlay is bare destination content
                        // (no Scaffold): without its own background,
                        // transparent surfaces (icon buttons, empty
                        // areas) showed the black window behind.
                        .background(colors.background)
                        .clearAndSetSemantics { }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent().changes.forEach { it.consume() }
                                }
                            }
                        }
                        .graphicsLayer {
                            val p = predictiveBack.progress.value.coerceIn(0f, 1f)
                            val scale = predictiveUnderlayScale(p)
                            scaleX = scale
                            scaleY = scale
                            val blurPx = if (blurEnabled) {
                                predictiveUnderlayBlurDp(p).dp.toPx()
                            } else {
                                0f
                            }
                            renderEffect = if (blurPx > 0.5f) {
                                BlurEffect(blurPx, blurPx, TileMode.Clamp)
                            } else {
                                null
                            }
                        },
                ) {
                    // Full chrome replica, not bare content: the
                    // real page has edge blur, gradient strip,
                    // top bar, FAB and nav, and an underlay
                    // without them flashed all four popping in
                    // at the swap (ghost "Your day", missing
                    // chrome frame in the recording).
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val underlayDensity = LocalDensity.current
                        val underlayStatusTop = with(underlayDensity) {
                            WindowInsets.statusBars.getTop(underlayDensity).toDp()
                        }
                        val underlayTail =
                            if (underlayTarget == Destination.SEARCH) 0.dp else TOP_EDGE_TAIL
                        val underlayStripHeight =
                            underlayStatusTop + TOP_BAR_HEIGHT + underlayTail
                        val underlayStripFraction =
                            if (maxHeight.value > 0f) {
                                (underlayStripHeight / maxHeight).coerceIn(0.02f, 0.4f)
                            } else {
                                0.12f
                            }
                        Box(
                            modifier = Modifier
                                .edgeProgressiveBlur(
                                    enabled = blurEnabled,
                                    topStripFraction = underlayStripFraction,
                                    bottomEnabled = underlayTarget != Destination.SETTINGS &&
                                        underlayTarget != Destination.SEARCH &&
                                        floatingNavigation,
                                )
                                .fillMaxSize(),
                        ) {
                            destinationContent(underlayTarget, underlayPage)
                        }
                        val underlayStripBase = if (blurEnabled) 0.25f else 0.97f
                        val underlayStripMid = if (blurEnabled) 0.10f else 0.94f
                        val underlayStripTailAlpha = if (blurEnabled) 0.03f else 0.90f
                        val underlayTailStart =
                            ((underlayStripHeight - underlayTail) / underlayStripHeight)
                                .coerceIn(0f, 1f)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(underlayStripHeight)
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0f to colors.background.copy(alpha = underlayStripBase),
                                            underlayTailStart * 0.55f to colors.background.copy(alpha = underlayStripMid),
                                            underlayTailStart to colors.background.copy(alpha = underlayStripTailAlpha),
                                            1f to Color.Transparent,
                                        ),
                                    ),
                                ),
                        )
                        Box(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                            TopBar(
                                settingsPage = underlayTarget == Destination.SETTINGS,
                                searchPage = underlayTarget == Destination.SEARCH,
                                settingsPageTitle = underlayPage.title,
                                projectPageTitle = "Projects".takeIf {
                                    underlayTarget == Destination.PROJECT_TASKS
                                },
                                onSettingsClick = {},
                                onSearchClick = {},
                                onBackClick = {},
                                instantTitle = true,
                            )
                        }
                        if (underlayTarget != Destination.SETTINGS &&
                            underlayTarget != Destination.SEARCH
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter),
                            ) {
                                TaskflowNavigation(
                                    selected = if (underlayTarget == Destination.PROJECT_TASKS) {
                                        Destination.PROJECTS
                                    } else {
                                        underlayTarget
                                    },
                                    floating = floatingNavigation,
                                    onSelect = {},
                                )
                            }
                            FloatingActionButton(
                                onClick = {},
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(
                                        end = 16.dp,
                                        // Scaffold FAB margin (16)
                                        // + the FAB's own bottom
                                        // padding (100 floating /
                                        // 8 + 64dp bar otherwise).
                                        bottom = if (floatingNavigation) 116.dp else 88.dp,
                                    ),
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawBehind {
                                drawRect(
                                    Color.Black.copy(
                                        alpha = predictiveUnderlayDim(
                                            predictiveBack.progress.value,
                                        ),
                                    ),
                                )
                            },
                    )
                }
            }
            Scaffold(
                modifier = Modifier.graphicsLayer {
                    // Composer backdrop blur (progress read in the
                    // layer phase, as before) plus the predictive
                    // back transform on the whole detail page:
                    // elastic slide away from the swipe edge,
                    // scale down, corners rounding to 32dp.
                    val r = if (blurEnabled) {
                        18.dp.toPx() *
                            morphState.progress.value.coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    renderEffect = if (r > 0.5f) {
                        BlurEffect(r, r, TileMode.Decal)
                    } else {
                        null
                    }
                    // Gated on scrubbing, not progress alone:
                    // at commit progress stays 1 through the
                    // cover frames, and dropping scrubbing must
                    // restore the swapped-in page in the same
                    // recomposition that removes the underlay.
                    val p = if (predictiveBack.scrubbing) {
                        predictiveBack.progress.value.coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    if (p > 0f) {
                        val reduced = isReducedMotionEnabled(context)
                        // Scrub: elastic peek (max 20%). Commit:
                        // slide fully off screen, opaque — fading
                        // over the underlay ghosted both pages'
                        // text through each other.
                        translationX = if (predictiveBack.committing) {
                            predictiveCommitTranslationFraction(
                                p,
                                predictiveBack.commitStart,
                                predictiveBack.edge,
                                reduced,
                            )
                        } else {
                            predictiveTranslationFraction(
                                p,
                                predictiveBack.edge,
                                reduced,
                            )
                        } * size.width
                        val scale = predictiveScale(p, reduced)
                        scaleX = scale
                        scaleY = scale
                        clip = true
                        shape = RoundedCornerShape(
                            predictiveCornerDp(p, reduced).dp,
                        )
                        shadowElevation = 16.dp.toPx() *
                            predictiveEased(p)
                        alpha = predictiveForegroundAlpha(p, reduced)
                    } else {
                        // Explicit reset: layer properties set
                        // during scrub must not stick at p = 0.
                        translationX = 0f
                        scaleX = 1f
                        scaleY = 1f
                        clip = false
                        shadowElevation = 0f
                        alpha = 1f
                    }
                },
                containerColor = colors.background,
                contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal),
                snackbarHost = {
                    // Scaffold already lifts the snackbar above the FAB
                    // slot (whose measured height includes the FAB's
                    // 100dp bottom padding in floating mode), so only a
                    // small gap is needed here. The old 96dp vertical
                    // padding double-counted that lift and left the toast
                    // floating mid-list. When the FAB is hidden
                    // (Settings/Search) there is no slot to lift over,
                    // so inset from the navigation bar instead.
                    // Colours use the themed container ladder, not
                    // inverseSurface: in dark/AMOLED schemes the inverse
                    // roles are near-white by design, which read as a
                    // white toast on a black screen.
                    val fabVisible = destination != Destination.SETTINGS &&
                        destination != Destination.SEARCH
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            modifier = Modifier
                                .then(
                                    if (fabVisible) {
                                        Modifier
                                    } else {
                                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                    },
                                )
                                .padding(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = 8.dp,
                                    bottom = if (fabVisible) 12.dp else 16.dp,
                                )
                                .widthIn(max = 320.dp)
                                .wrapContentWidth(Alignment.CenterHorizontally),
                            shape = MaterialTheme.shapes.medium,
                            containerColor = colors.surfaceContainerHigh,
                            contentColor = colors.onSurface,
                            actionColor = colors.primary,
                            dismissActionContentColor = colors.onSurfaceVariant,
                        )
                    }
                },
                floatingActionButton = {
                    AnimatedVisibility(
                        visible = destination != Destination.SETTINGS && destination != Destination.SEARCH,
                        // No enter animation on a predictive
                        // commit: the underlay already showed this
                        // page, chrome animating back in reads as
                        // the previous page re-entering.
                        enter = if (predictiveBack.commitSnap) {
                            EnterTransition.None
                        } else {
                            scaleIn(
                                initialScale = 0.8f,
                                animationSpec = Motion.snappy(),
                            ) + fadeIn(Motion.fade(180))
                        },
                        exit = scaleOut(
                            targetScale = 0.8f,
                            animationSpec = Motion.snappy(),
                        ) + fadeOut(Motion.fade(130)),
                    ) {
                        FloatingActionButton(
                            onClick = fabClick,
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .padding(bottom = if (floatingNavigation) 100.dp else 8.dp)
                                .onGloballyPositioned { morphState.fabRect = it.boundsInRoot() }
                                .graphicsLayer {
                                    // Morph surface replaces the FAB.
                                    // Continuous alpha (the old 0.01
                                    // threshold snapped the FAB on/off
                                    // against the morph blob). Tap
                                    // target stays for spam re-open.
                                    // Edit-origin morph shrinks to a
                                    // card that may sit behind the
                                    // FAB: fading the FAB back in at
                                    // 8% progress flashed it over the
                                    // still-visible morph surface.
                                    // Non-FAB origins keep the FAB
                                    // hidden until the final 2%, when
                                    // the morph is card-sized; the
                                    // composer root also z-orders
                                    // above the Scaffold FAB.
                                    // Wide gradual span both ways: the
                                    // 0.02 card-origin span popped the
                                    // FAB back in the final 2% (flash
                                    // on every card close). Composer
                                    // z-orders above the FAB, so a
                                    // gradual fade under the morph is
                                    // safe even card-behind-FAB.
                                    val span = 0.18f
                                    val t = (morphState.progress.value / span)
                                        .coerceIn(0f, 1f)
                                    alpha = 1f - t * t * (3f - 2f * t)
                                },
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add task", modifier = Modifier.size(26.dp))
                        }
                    }
                },
                bottomBar = {
                    AnimatedVisibility(
                        visible = destination != Destination.SETTINGS &&
                            destination != Destination.SEARCH && !floatingNavigation,
                        enter = if (predictiveBack.commitSnap) {
                            EnterTransition.None
                        } else {
                            fadeIn(Motion.fade(190)) +
                                slideInVertically(Motion.standard()) { it / 3 }
                        },
                        exit = fadeOut(Motion.fade(130)) +
                            slideOutVertically(Motion.standard()) { it / 4 },
                    ) {
                        TaskflowNavigation(
                            selected = if (destination == Destination.PROJECT_TASKS) Destination.PROJECTS else destination,
                            floating = false,
                            onSelect = selectDestination,
                        )
                    }
                },
            ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                val density = LocalDensity.current
                val statusBarTop = with(density) {
                    WindowInsets.statusBars.getTop(density).toDp()
                }
                // Strip the content melts into: status bar + top bar +
                // short 16dp fade tail. Screen top padding is the
                // pre-blur status + bar + original margin
                // (topContentPadding), so at rest nothing sits inside
                // the strip and nothing moved down.
                // Search keeps its field sharp: no fade tail over it.
                val topTail = if (destination == Destination.SEARCH) 0.dp else TOP_EDGE_TAIL
                val topStripHeight = statusBarTop + TOP_BAR_HEIGHT + topTail
                val topStripFraction = if (maxHeight.value > 0f) {
                    (topStripHeight / maxHeight).coerceIn(0.02f, 0.4f)
                } else {
                    0.12f
                }
                Box(
                    modifier = Modifier
                        .edgeProgressiveBlur(
                            // NOT gated on showComposer: flipping
                            // this boolean added/removed the whole
                            // progressive-blur modifier instantly on
                            // every toggle, snapping top/bottom edge
                            // blur on/off against the morph.
                            enabled = blurEnabled,
                            topStripFraction = topStripFraction,
                            bottomEnabled = showFloatingNav,
                        )
                        .fillMaxSize(),
                ) {
                AnimatedContent(
                    targetState = destination,
                    transitionSpec = {
                        if (predictiveBack.commitSnap) {
                            // Predictive commit already animated the
                            // exit over the underlay; running this
                            // transition too was the double animation.
                            EnterTransition.None togetherWith ExitTransition.None
                        } else if (targetState == Destination.PROJECT_TASKS || initialState == Destination.PROJECT_TASKS) {
                            val openingProject = targetState == Destination.PROJECT_TASKS
                            (
                                fadeIn(Motion.fade(240)) +
                                    slideInHorizontally(Motion.standard()) {
                                        if (openingProject) it / 4 else -it / 4
                                    } +
                                    scaleIn(
                                        initialScale = if (openingProject) 0.97f else 0.99f,
                                        animationSpec = Motion.snappy(),
                                    )
                                ).togetherWith(
                                fadeOut(Motion.fade(190)) +
                                    slideOutHorizontally(Motion.standard()) {
                                        if (openingProject) -it / 6 else it / 4
                                    } +
                                    scaleOut(
                                        targetScale = if (openingProject) 0.99f else 0.97f,
                                        animationSpec = Motion.snappy(),
                                    ),
                            )
                        } else if (targetState == Destination.SETTINGS || initialState == Destination.SETTINGS) {
                            val enteringSettings = targetState == Destination.SETTINGS
                            (
                                fadeIn(Motion.fade(240)) +
                                    slideInHorizontally(Motion.standard()) {
                                        if (enteringSettings) it / 12 else -it / 20
                                    } +
                                    scaleIn(initialScale = 0.985f, animationSpec = Motion.snappy())
                                ).togetherWith(
                                fadeOut(Motion.fade(180)) +
                                    slideOutHorizontally(Motion.standard()) {
                                        if (enteringSettings) -it / 24 else it / 12
                                    } +
                                    scaleOut(targetScale = 0.99f, animationSpec = Motion.snappy()),
                            )
                        } else if (targetState == Destination.SEARCH || initialState == Destination.SEARCH) {
                            // Search is modal: fade + scale, no tab slide.
                            val openingSearch = targetState == Destination.SEARCH
                            (
                                fadeIn(Motion.fade(200)) +
                                    scaleIn(
                                        initialScale = if (openingSearch) 0.97f else 1.01f,
                                        animationSpec = Motion.snappy(),
                                    )
                                ).togetherWith(
                                fadeOut(Motion.fade(150)) +
                                    scaleOut(
                                        targetScale = if (openingSearch) 1.01f else 0.97f,
                                        animationSpec = Motion.snappy(),
                                    ),
                            )
                        } else {
                            // Direction from tab order: moving right slides
                            // leftward, moving left slides rightward.
                            val forward = targetState.ordinal > initialState.ordinal
                            (
                                fadeIn(Motion.fade(190)) +
                                    slideInHorizontally(Motion.standard()) {
                                        if (forward) it / 18 else -it / 18
                                    }
                                ).togetherWith(
                                fadeOut(Motion.fade(120)) +
                                    slideOutHorizontally(Motion.standard()) {
                                        if (forward) -it / 18 else it / 18
                                    },
                            )
                        }
                    },
                    label = "destination",
                    modifier = Modifier.fillMaxSize(),
                ) { target ->
                    destinationContent(target, settingsPage)
                }
                }
                // Legibility gradient over the strip: with blur on, keep
                // it very light (25% at the status bar, mostly gone by
                // mid-strip) so the progressive blur itself does the
                // softening, like the bottom nav edge which has no
                // overlay at all — a heavier overlay read as a harsh
                // band. Near-opaque fade only when blur is unavailable
                // (pre-API 33 progressive / battery saver). AMOLED
                // background is black, so this is a black fade there.
                val stripBase = if (blurEnabled) 0.25f else 0.97f
                val stripMid = if (blurEnabled) 0.10f else 0.94f
                val stripTail = if (blurEnabled) 0.03f else 0.90f
                val tailStart = ((topStripHeight - topTail) / topStripHeight)
                    .coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(topStripHeight)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to colors.background.copy(alpha = stripBase),
                                    tailStart * 0.55f to colors.background.copy(alpha = stripMid),
                                    tailStart to colors.background.copy(alpha = stripTail),
                                    1f to Color.Transparent,
                                ),
                            ),
                        ),
                )
                Box(modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars)) {
                TopBar(
                    settingsPage = destination == Destination.SETTINGS,
                    searchPage = destination == Destination.SEARCH,
                    settingsPageTitle = settingsPage.title,
                    projectPageTitle = "Projects".takeIf { destination == Destination.PROJECT_TASKS },
                    onSettingsClick = openSettings,
                    onSearchClick = openSearch,
                    onBackClick = {
                        when (destination) {
                            Destination.SEARCH -> closeSearch()
                            Destination.SETTINGS -> settingsBack()
                            else -> closeProject()
                        }
                    },
                    instantTitle = predictiveBack.commitSnap,
                )
                }
                AnimatedVisibility(
                    visible = destination != Destination.SETTINGS &&
                        destination != Destination.SEARCH &&
                        floatingNavigation,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            val p = morphState.progress.value.coerceIn(0f, 1f)
                            alpha = 1f - p
                            translationY = 12.dp.toPx() * p
                        },
                    enter = if (predictiveBack.commitSnap) {
                        EnterTransition.None
                    } else {
                        fadeIn(Motion.fade(190)) +
                            slideInVertically(Motion.standard()) { it / 3 } +
                            scaleIn(initialScale = 0.96f, animationSpec = Motion.snappy())
                    },
                    exit = fadeOut(Motion.fade(130)) +
                        slideOutVertically(Motion.standard()) { it / 4 } +
                        scaleOut(targetScale = 0.98f, animationSpec = Motion.snappy()),
                ) {
                    TaskflowNavigation(
                        selected = if (destination == Destination.PROJECT_TASKS) Destination.PROJECTS else destination,
                        floating = true,
                        onSelect = selectDestination,
                    )
                }
            }
            }
            // Always composed: the composer animates its own sheet in/out
            // from `visible`, so rapid open/close reverses one spring
            // instead of unmount/remount restarting the enter animation.
            TaskComposer(
                visibleState = showComposer,
                task = editingTask,
                initialCategory = composerProject,
                prefillTitle = composerPrefillTitle,
                prefillCategory = composerPrefillCategory,
                prefillDate = composerPrefillDate,
                prefillPriority = composerPrefillPriority,
                prefillRequestId = composerPrefillRequestId,
                projectOptions = (savedProjects + tasks.map { it.category }).distinct().sortedBy { it.lowercase() },
                onDismiss = { showComposer.value = false },
                onReopen = fabClick,
                onDelete = {
                    editingTask?.let(deleteTask)
                    showComposer.value = false
                },
                onSave = { title, description, category, priority, dueAt, hasDueTime ->
                    viewModel.save(editingTask?.id, title, description, category, priority, dueAt, hasDueTime)
                    if (dueAt != null && taskRemindersEnabled) {
                        (context as? MainActivity)?.requestReminderPermissionIfNeeded()
                    }
                    showComposer.value = false
                },
            )
            autoUpdate?.let { info ->
                UpdateDialog(
                    info = info,
                    currentVersion = AppUpdate.currentVersion(context),
                    isReinstall = false,
                    onDismiss = { autoUpdate = null },
                )
            }
        }
    }
      }

}
