package com.taskflow.app

import android.Manifest
import android.content.Intent
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.room.withTransaction
import com.taskflow.app.core.backup.ImportMode
import com.taskflow.app.core.backup.ImportPlan
import com.taskflow.app.core.backup.TaskBackup
import com.taskflow.app.core.backup.TaskBackupCodec
import com.taskflow.app.core.backup.TaskBackupPlanner
import com.taskflow.app.core.backup.AutoBackupState
import com.taskflow.app.core.backup.AutoBackupWriter
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext
import com.taskflow.app.core.data.Priority
import com.taskflow.app.core.data.RepeatFrequency
import com.taskflow.app.core.data.normalizeRepeatInterval
import com.taskflow.app.core.data.resolveRepeatAnchorDay
import com.taskflow.app.core.deeplink.parseAddTaskUri
import com.taskflow.app.core.deeplink.parseEditTaskUri
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.data.TaskDatabase
import com.taskflow.app.core.data.TaskRepository
import com.taskflow.app.core.preferences.ColorTheme
import com.taskflow.app.core.preferences.ReminderLead
import com.taskflow.app.core.preferences.ThemePreferences
import com.taskflow.app.core.update.AppUpdate
import androidx.core.app.NotificationManagerCompat
import com.taskflow.app.notifications.DailyBriefScheduler
import com.taskflow.app.notifications.NotificationHealth
import com.taskflow.app.notifications.TaskReminderScheduler
import com.taskflow.app.ui.TaskflowApp
import com.taskflow.app.widget.TodayWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class ThemeAppearance(
    val darkTheme: Boolean?,
    val colorTheme: ColorTheme,
)

/** Where a launcher shortcut / deep link wants the app to land. */
enum class ShortcutAction { NEW_TASK, EDIT_TASK, SEARCH, TODAY }

/**
 * One shortcut/deep-link request. [id] makes every tap distinct so
 * tapping the same shortcut twice is handled twice. A NEW_TASK
 * request only opens the composer, optionally prefilled with
 * [title]/[category] — it never saves a task by itself.
 */
data class ShortcutRequest(
    val id: Long,
    val action: ShortcutAction,
    val title: String? = null,
    val category: String? = null,
    val date: String? = null,
    val priority: Priority? = null,
    /** Task to open in the composer, for EDIT_TASK (widget rows). */
    val taskId: String? = null,
)

class MainActivity : ComponentActivity() {
    private val viewModel: TaskViewModel by viewModels()
    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHealth.ensureChannels(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Cold start from a shortcut/deep link. On a restore
        // (rotation, process death) the intent is the same one that
        // already landed, so don't replay it and pop the composer
        // open again unasked.
        if (savedInstanceState == null) {
            handleShortcutIntent(intent)
        }
        setContent {
            TaskflowApp(viewModel)
        }
    }

    // singleTop: a shortcut tapped while TaskFlow is already running
    // (foreground or in the back stack top) arrives here instead of
    // creating a second activity.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        val request = parseShortcutIntent(intent) ?: return
        viewModel.onShortcutRequest(request)
    }

    fun requestReminderPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        const val ACTION_NEW_TASK = "com.taskflow.app.action.NEW_TASK"
        const val ACTION_SEARCH = "com.taskflow.app.action.SEARCH"
        const val ACTION_TODAY = "com.taskflow.app.action.TODAY"
        const val EXTRA_TITLE = "com.taskflow.app.extra.TITLE"
        const val EXTRA_CATEGORY = "com.taskflow.app.extra.CATEGORY"
        const val EXTRA_TASK_ID = "com.taskflow.app.extra.TASK_ID"
    }
}

/**
 * Parses a launcher-shortcut action or a taskflow:// deep link
 * (taskflow://new|search|today, optionally ?title=&category= or the
 * matching extras / EXTRA_TEXT) into a [ShortcutRequest]. Returns
 * null for a plain launcher start. Pure parsing: no task is created
 * here, a new-task request only prefills the composer for review.
 */
internal fun parseShortcutIntent(intent: Intent?): ShortcutRequest? {
    if (intent == null) return null
    val action = when (intent.action) {
        MainActivity.ACTION_NEW_TASK -> ShortcutAction.NEW_TASK
        MainActivity.ACTION_SEARCH -> ShortcutAction.SEARCH
        MainActivity.ACTION_TODAY -> ShortcutAction.TODAY
        Intent.ACTION_SEND -> ShortcutAction.NEW_TASK
        Intent.ACTION_VIEW -> when (intent.data?.host?.lowercase()) {
            "add", "new" -> ShortcutAction.NEW_TASK
            "edit" -> ShortcutAction.EDIT_TASK
            "search" -> ShortcutAction.SEARCH
            "today" -> ShortcutAction.TODAY
            else -> return null
        }
        else -> return null
    }
    // taskflow://add?... parsed by the pure, unit-tested parser;
    // extras/share text are the fallback for shortcuts and ACTION_SEND.
    val link = intent.dataString?.let { parseAddTaskUri(it) }
    val title = (
        intent.getStringExtra(MainActivity.EXTRA_TITLE)
            ?: intent.getStringExtra(Intent.EXTRA_TEXT)
            ?: link?.title
        )?.trim()?.takeIf { it.isNotEmpty() }
    val category = (
        intent.getStringExtra(MainActivity.EXTRA_CATEGORY)
            ?: link?.project
        )?.trim()?.takeIf { it.isNotEmpty() }
    return ShortcutRequest(
        id = System.nanoTime(),
        action = action,
        title = title,
        category = category,
        date = link?.date,
        priority = link?.priority,
        taskId = intent.dataString?.let { parseEditTaskUri(it) }
            ?: intent.getStringExtra(MainActivity.EXTRA_TASK_ID)
                ?.trim()?.takeIf { it.isNotEmpty() },
    )
}

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val database = Room.databaseBuilder(application, TaskDatabase::class.java, "taskflow.db")
        .addMigrations(TaskDatabase.MIGRATION_1_2, TaskDatabase.MIGRATION_2_3)
        .build()
    private val repository = TaskRepository(database.taskDao())
    private val reminderScheduler = TaskReminderScheduler(application)
    private val dailyBriefScheduler = DailyBriefScheduler(application)
    private val themePreferences = ThemePreferences(application)

    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val appearance: StateFlow<ThemeAppearance?> =
        combine(themePreferences.darkTheme, themePreferences.colorTheme) { darkTheme, colorTheme ->
        ThemeAppearance(darkTheme, colorTheme)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val floatingNavigation = themePreferences.floatingNavigation.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val dailyBriefEnabled = themePreferences.dailyBriefEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        false,
    )
    val taskRemindersEnabled = themePreferences.taskRemindersEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        true,
    )
    // Nullable until DataStore first emits: a false/empty initial
    // value flashed the opt-in card (and briefly un-hid hidden
    // calendars) on every cold start for users who had set them up.
    val calendarEventsEnabled: StateFlow<Boolean?> =
        themePreferences.calendarEventsEnabled.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            null,
        )
    val calendarOptInDismissed: StateFlow<Boolean?> =
        themePreferences.calendarOptInDismissed.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            null,
        )
    val hiddenCalendarIds: StateFlow<Set<Long>?> =
        themePreferences.hiddenCalendarIds.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            null,
        )
    val expandedCalendarAccounts = themePreferences.expandedCalendarAccounts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptySet(),
    )
    val collapsedCalendarAccounts = themePreferences.collapsedCalendarAccounts.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptySet(),
    )
    val reminderLead = themePreferences.reminderLead.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ReminderLead.THIRTY_MINUTES,
    )
    val briefMorningMinutes = themePreferences.briefMorningMinutes.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ThemePreferences.DEFAULT_BRIEF_MORNING_MINUTES,
    )
    val briefAfternoonMinutes = themePreferences.briefAfternoonMinutes.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ThemePreferences.DEFAULT_BRIEF_AFTERNOON_MINUTES,
    )
    val hapticsEnabled = themePreferences.hapticsEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        true,
    )
    val useSystemFont = themePreferences.useSystemFont.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        false,
    )
    /** Pending shortcut/deep-link request, consumed by TaskflowApp. */
    val shortcutRequest = MutableStateFlow<ShortcutRequest?>(null)

    fun onShortcutRequest(request: ShortcutRequest) {
        shortcutRequest.value = request
    }

    fun consumeShortcutRequest(id: Long) {
        if (shortcutRequest.value?.id == id) {
            shortcutRequest.value = null
        }
    }

    val blurEnabled = themePreferences.blurEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        true,
    )
    val autoBackup = themePreferences.autoBackup.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AutoBackupState(),
    )
    val projects = themePreferences.projects.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        listOf("Personal", "Work", "Study", "Home"),
    )

    init {
        watchForAutoBackup()
        viewModelScope.launch {
            // Re-arm everything on launch: alarms are lost on force-stop
            // and can be dropped by OEM battery management, and previously
            // only briefs were rescheduled here.
            if (themePreferences.dailyBriefEnabled.first()) {
                dailyBriefScheduler.schedule()
            } else {
                dailyBriefScheduler.cancel()
            }
            if (themePreferences.taskRemindersEnabled.first()) {
                database.taskDao().getAll()
                    .filter { !it.isCompleted }
                    .forEach { reminderScheduler.schedule(it) }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun watchForAutoBackup() {
        viewModelScope.launch {
            // Skip the first emission (initial load, not a change),
            // then debounce bursts of edits into one write.
            combine(repository.tasks, themePreferences.projects) { tasks, projects ->
                tasks to projects
            }.drop(1).distinctUntilChanged().debounce(3_000).collect {
                if (themePreferences.autoBackup.first().enabled) {
                    runAutoBackup()
                }
            }
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setAutoBackupEnabled(enabled)
            if (enabled) runAutoBackup()
        }
    }

    fun setAutoBackupFolder(uri: Uri) {
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) {
                runCatching { AutoBackupWriter.folderName(getApplication(), uri) }.getOrNull()
            }
            themePreferences.setAutoBackupFolder(uri.toString(), name)
            if (themePreferences.autoBackup.first().enabled) runAutoBackup()
        }
    }

    /** Manual "Back up now". Returns an error message, or null on success. */
    suspend fun backupNow(): String? = runAutoBackup()

    private suspend fun runAutoBackup(): String? {
        val state = themePreferences.autoBackup.first()
        val folder = state.folderUri ?: return "Pick a folder first."
        return try {
            val json = exportBackupJson()
            withContext(Dispatchers.IO) {
                AutoBackupWriter.write(getApplication(), Uri.parse(folder), json)
            }
            themePreferences.setAutoBackupResult(System.currentTimeMillis(), null)
            null
        } catch (e: Exception) {
            // Folder deleted / permission revoked lands here; keep it
            // visible in Settings instead of failing silently.
            val message = "Could not write to the backup folder. " +
                "It may have been moved, deleted, or access was revoked — pick it again."
            themePreferences.setAutoBackupResult(null, message)
            message
        }
    }

    fun save(
        taskId: String?,
        title: String,
        description: String,
        category: String,
        priority: Priority,
        dueAt: Long?,
        hasDueTime: Boolean,
        repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
        repeatInterval: Int = 1,
    ) {
        viewModelScope.launch {
            val safeFrequency = if (dueAt == null) RepeatFrequency.NONE else repeatFrequency
            val safeInterval = normalizeRepeatInterval(repeatInterval)
            val existing = tasks.value.firstOrNull { it.id == taskId }
            val task = Task(
                id = taskId ?: UUID.randomUUID().toString(),
                title = title.trim(),
                description = description.trim(),
                category = category.trim().ifBlank { "Personal" },
                priority = priority,
                dueAt = dueAt,
                hasDueTime = hasDueTime,
                isCompleted = existing?.isCompleted ?: false,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                repeatFrequency = safeFrequency,
                repeatInterval = safeInterval,
                // Editing must not sever the link to the occurrence that
                // spawned this task, or uncompleting the original could
                // no longer find and remove it.
                spawnedFromId = existing?.spawnedFromId,
                // Keep the series anchor when the due date is unchanged
                // (editing Feb 28 must not re-anchor Jan 31 -> 28);
                // re-anchor from the due day when it moves.
                repeatAnchorDay = resolveRepeatAnchorDay(safeFrequency, dueAt, existing),
            )
            repository.save(task)
            if (task.isCompleted) reminderScheduler.cancel(task.id) else reminderScheduler.schedule(task)
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    fun completeTask(task: Task, onResult: (Task?) -> Unit = {}) {
        viewModelScope.launch {
            val spawned = database.withTransaction {
                repository.completeTask(task)
            }
            reminderScheduler.cancel(task.id)
            NotificationManagerCompat.from(getApplication()).cancel(task.id.hashCode())
            if (spawned != null) {
                reminderScheduler.schedule(spawned)
            }
            TodayWidgetUpdater.refresh(getApplication())
            onResult(spawned)
        }
    }

    fun undoComplete(task: Task, spawnedNext: Task?) {
        viewModelScope.launch {
            database.withTransaction {
                repository.undoComplete(task, spawnedNext)
            }
            if (spawnedNext != null) {
                reminderScheduler.cancel(spawnedNext.id)
                NotificationManagerCompat.from(getApplication()).cancel(spawnedNext.id.hashCode())
            }
            reminderScheduler.schedule(task.copy(isCompleted = false))
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    fun setCompleted(task: Task, isCompleted: Boolean) {
        viewModelScope.launch {
            val updated = task.copy(isCompleted = isCompleted)
            if (updated.isCompleted) {
                repository.save(updated)
                reminderScheduler.cancel(task.id)
                NotificationManagerCompat.from(getApplication()).cancel(task.id.hashCode())
            } else {
                // Manual uncomplete: also remove the next occurrence this
                // task spawned when it was completed (if still live), so
                // unchecking in Done doesn't duplicate the series.
                val removed = database.withTransaction {
                    repository.uncompleteTask(task)
                }
                removed.forEach { spawned ->
                    reminderScheduler.cancel(spawned.id)
                    NotificationManagerCompat.from(getApplication()).cancel(spawned.id.hashCode())
                }
                reminderScheduler.schedule(updated)
            }
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    fun delete(task: Task) {
        viewModelScope.launch {
            reminderScheduler.cancel(task.id)
            NotificationManagerCompat.from(getApplication()).cancel(task.id.hashCode())
            repository.delete(task.id)
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    // Undo for delete(): re-insert the exact task snapshot (same id,
    // createdAt, due date/time, priority, completion state) and put its
    // reminders back the way setCompleted()/save() would. schedule()
    // re-derives both alarms from dueAt and gates on reminders being
    // enabled and the instants still being ahead (with the immediate
    // reminder if a timed task is now inside its lead window), so a
    // restored task never gets a stale or duplicate alarm. A completed
    // task stays reminder-free. Note: a reminder notification that was
    // already showing when the task was deleted is not re-posted; only
    // future alarms come back.
    fun restore(task: Task) {
        viewModelScope.launch {
            repository.save(task)
            if (task.isCompleted) {
                reminderScheduler.cancel(task.id)
                NotificationManagerCompat.from(getApplication()).cancel(task.id.hashCode())
            } else {
                reminderScheduler.schedule(task)
            }
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDarkTheme(enabled)
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    fun setColorTheme(theme: ColorTheme) {
        viewModelScope.launch {
            themePreferences.setColorTheme(theme)
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    fun setFloatingNavigation(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setFloatingNavigation(enabled) }
    }

    fun setDailyBriefEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setDailyBriefEnabled(enabled)
            if (enabled) dailyBriefScheduler.schedule() else dailyBriefScheduler.cancel()
        }
    }

    fun setTaskRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            themePreferences.setTaskRemindersEnabled(enabled)
            val allTasks = database.taskDao().getAll()
            if (enabled) {
                // No dueAt > now filter: date-only tasks store midnight, so
                // it cancelled today's reminder. schedule() gates on the
                // actual reminder instant.
                allTasks.forEach { task ->
                    if (!task.isCompleted) {
                        reminderScheduler.schedule(task)
                    } else {
                        reminderScheduler.cancel(task.id)
                    }
                }
            } else {
                allTasks.forEach { reminderScheduler.cancel(it.id) }
            }
        }
    }

    fun setCalendarEventsEnabled(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setCalendarEventsEnabled(enabled) }
    }

    fun setCalendarOptInDismissed(dismissed: Boolean) {
        viewModelScope.launch { themePreferences.setCalendarOptInDismissed(dismissed) }
    }

    fun setCalendarHidden(calendarId: Long, hidden: Boolean) {
        viewModelScope.launch { themePreferences.setCalendarHidden(calendarId, hidden) }
    }

    fun setCalendarAccountExpanded(account: String, expanded: Boolean) {
        viewModelScope.launch {
            themePreferences.setCalendarAccountExpanded(account, expanded)
        }
    }

    fun setReminderLead(lead: ReminderLead) {
        viewModelScope.launch {
            themePreferences.setReminderLead(lead)
            // Reschedule so existing tasks pick up the new lead time.
            database.taskDao().getAll().forEach { task ->
                if (!task.isCompleted) {
                    reminderScheduler.schedule(task)
                }
            }
        }
    }

    fun setBriefMorningMinutes(minutes: Int) {
        viewModelScope.launch {
            themePreferences.setBriefMorningMinutes(minutes)
            if (themePreferences.dailyBriefEnabled.first()) dailyBriefScheduler.schedule()
        }
    }

    fun setBriefAfternoonMinutes(minutes: Int) {
        viewModelScope.launch {
            themePreferences.setBriefAfternoonMinutes(minutes)
            if (themePreferences.dailyBriefEnabled.first()) dailyBriefScheduler.schedule()
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setHapticsEnabled(enabled) }
    }

    fun setUseSystemFont(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setUseSystemFont(enabled) }
    }

    fun setBlurEnabled(enabled: Boolean) {
        viewModelScope.launch { themePreferences.setBlurEnabled(enabled) }
    }

    fun addProject(name: String) {
        viewModelScope.launch { themePreferences.addProject(name) }
    }

    fun removeProject(name: String) {
        if (name.equals("Personal", ignoreCase = true)) return
        viewModelScope.launch {
            repository.moveTasksToProject(name, "Personal")
            themePreferences.removeProject(name)
            TodayWidgetUpdater.refresh(getApplication())
        }
    }

    suspend fun exportBackupJson(): String {
        val allTasks = database.taskDao().getAll()
        val allProjects = themePreferences.projects.first()
        val appVersion = AppUpdate.currentVersion(getApplication())
        val backup = TaskBackupCodec.createBackup(
            tasks = allTasks,
            projects = allProjects,
            appVersion = appVersion,
        )
        return TaskBackupCodec.encode(backup)
    }

    /**
     * Atomically applies a validated [backup] using [mode], then reschedules
     * task reminders and daily briefs and refreshes the home screen widget.
     */
    suspend fun importBackup(backup: TaskBackup, mode: ImportMode): ImportPlan {
        val existingTasks = database.taskDao().getAll()
        val existingProjects = themePreferences.projects.first()
        val plan = TaskBackupPlanner.plan(
            backup = backup,
            existingTasks = existingTasks,
            existingProjects = existingProjects,
            mode = mode,
        )
        val dao = database.taskDao()
        // Projects (DataStore) and tasks (Room) can't share one transaction,
        // so save projects first and roll them back if the Room write fails;
        // that keeps a failed import from half-applying.
        try {
            if (plan.replaceAll) {
                themePreferences.replaceProjects(plan.projectsToSave)
            } else {
                themePreferences.mergeProjects(plan.projectsToSave)
            }
            database.withTransaction {
                if (plan.replaceAll) {
                    dao.deleteAll()
                }
                if (plan.tasksToInsert.isNotEmpty()) {
                    dao.upsertAll(plan.tasksToInsert)
                }
            }
        } catch (e: Exception) {
            runCatching { themePreferences.replaceProjects(existingProjects) }
            throw e
        }

        val currentTasks = dao.getAll()
        val currentIds = currentTasks.mapTo(HashSet()) { it.id }
        val notificationManager = NotificationManagerCompat.from(getApplication())
        if (plan.replaceAll) {
            existingTasks.forEach { oldTask ->
                if (oldTask.id !in currentIds) {
                    reminderScheduler.cancel(oldTask.id)
                    notificationManager.cancel(oldTask.id.hashCode())
                }
            }
        }
        if (themePreferences.taskRemindersEnabled.first()) {
            currentTasks.forEach { task ->
                if (!task.isCompleted) {
                    reminderScheduler.schedule(task)
                } else {
                    reminderScheduler.cancel(task.id)
                    notificationManager.cancel(task.id.hashCode())
                }
            }
        } else {
            currentTasks.forEach { task -> reminderScheduler.cancel(task.id) }
        }
        if (themePreferences.dailyBriefEnabled.first()) {
            dailyBriefScheduler.schedule()
        } else {
            dailyBriefScheduler.cancel()
        }
        TodayWidgetUpdater.refresh(getApplication())
        return plan
    }

    override fun onCleared() {
        database.close()
        super.onCleared()
    }
}
