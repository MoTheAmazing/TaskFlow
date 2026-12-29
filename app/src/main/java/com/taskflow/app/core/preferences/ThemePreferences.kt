package com.taskflow.app.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.longPreferencesKey
import com.taskflow.app.core.backup.AutoBackupState

private val Context.settingsStore by preferencesDataStore(name = "settings")

enum class ColorTheme {
    GREEN,
    BLUE,
    AMOLED_BLACK,
}

/** How long before a task is due the final reminder fires. */
enum class ReminderLead(val minutes: Int, val label: String) {
    AT_DUE(0, "At due time"),
    THIRTY_MINUTES(30, "30 min before"),
    ONE_HOUR(60, "1 hour before"),
    ONE_DAY(24 * 60, "1 day before"),
}

class ThemePreferences(context: Context) {
    private val store = context.settingsStore
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val colorThemeKey = stringPreferencesKey("color_theme")
    private val floatingNavigationKey = booleanPreferencesKey("floating_navigation")
    private val dailyBriefEnabledKey = booleanPreferencesKey("daily_brief_enabled")
    private val taskRemindersEnabledKey = booleanPreferencesKey("task_reminders_enabled")
    private val calendarEventsEnabledKey = booleanPreferencesKey("calendar_events_enabled")
    private val calendarOptInDismissedKey = booleanPreferencesKey("calendar_opt_in_dismissed")
    private val hiddenCalendarIdsKey = stringSetPreferencesKey("hidden_calendar_ids")
    private val expandedCalendarAccountsKey = stringSetPreferencesKey("expanded_calendar_accounts")
    private val collapsedCalendarAccountsKey = stringSetPreferencesKey("collapsed_calendar_accounts")
    private val reminderLeadKey = stringPreferencesKey("reminder_lead")
    private val briefMorningMinutesKey = intPreferencesKey("brief_morning_minutes")
    private val briefAfternoonMinutesKey = intPreferencesKey("brief_afternoon_minutes")
    private val hapticsEnabledKey = booleanPreferencesKey("haptics_enabled")
    private val useSystemFontKey = booleanPreferencesKey("use_system_font")
    private val blurEnabledKey = booleanPreferencesKey("blur_enabled")
    private val projectsKey = stringSetPreferencesKey("projects")
    private val deletedProjectsKey = stringSetPreferencesKey("deleted_projects")
    private val autoBackupEnabledKey = booleanPreferencesKey("auto_backup_enabled")
    private val autoBackupFolderUriKey = stringPreferencesKey("auto_backup_folder_uri")
    private val autoBackupFolderNameKey = stringPreferencesKey("auto_backup_folder_name")
    private val autoBackupLastAtKey = longPreferencesKey("auto_backup_last_at")
    private val autoBackupLastErrorKey = stringPreferencesKey("auto_backup_last_error")

    val darkTheme: Flow<Boolean?> = store.data.map { preferences -> preferences[darkThemeKey] }
    /**
     * Tide blue is the default for new installs. A saved choice is
     * always honoured as-is: only a missing/unrecognised value falls
     * back to blue, so anyone who explicitly picked Forest (or AMOLED)
     * keeps it. Installs that never touched the setting have no saved
     * value and move from the old green default to blue.
     */
    val colorTheme: Flow<ColorTheme> = store.data.map { preferences ->
        when (preferences[colorThemeKey]) {
            ColorTheme.GREEN.name -> ColorTheme.GREEN
            ColorTheme.AMOLED_BLACK.name -> ColorTheme.AMOLED_BLACK
            else -> ColorTheme.BLUE
        }
    }
    /**
     * Floating toolbar is the default for new installs. A saved choice
     * is always honoured: only a missing value falls back to floating,
     * so anyone who explicitly picked full-width keeps it.
     */
    val floatingNavigation: Flow<Boolean> = store.data.map { preferences ->
        preferences[floatingNavigationKey] ?: true
    }
    val dailyBriefEnabled: Flow<Boolean> = store.data.map { preferences ->
        preferences[dailyBriefEnabledKey] ?: false
    }
    val taskRemindersEnabled: Flow<Boolean> = store.data.map { preferences ->
        preferences[taskRemindersEnabledKey] ?: true
    }
    val calendarEventsEnabled: Flow<Boolean> = store.data.map { preferences ->
        preferences[calendarEventsEnabledKey] ?: false
    }
    /** "Not now" on the Today opt-in card: don't nag again. Cleared
     * when calendar access is turned on, so a later permission revoke
     * can explain itself with the card again. */
    val calendarOptInDismissed: Flow<Boolean> = store.data.map { preferences ->
        preferences[calendarOptInDismissedKey] ?: false
    }
    /** Device calendars the user hid in Settings > Calendar (e.g. holidays). */
    val hiddenCalendarIds: Flow<Set<Long>> = store.data.map { preferences ->
        preferences[hiddenCalendarIdsKey].orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()
    }
    /** Account groups the user explicitly expanded/collapsed in
     * Settings > Calendar; absent from both = size-based default. */
    val expandedCalendarAccounts: Flow<Set<String>> = store.data.map { preferences ->
        preferences[expandedCalendarAccountsKey].orEmpty()
    }
    val collapsedCalendarAccounts: Flow<Set<String>> = store.data.map { preferences ->
        preferences[collapsedCalendarAccountsKey].orEmpty()
    }
    val reminderLead: Flow<ReminderLead> = store.data.map { preferences ->
        ReminderLead.entries.firstOrNull { it.name == preferences[reminderLeadKey] }
            ?: ReminderLead.THIRTY_MINUTES
    }
    /** Minutes after midnight; defaults keep the original 7 am / 4 pm briefs. */
    val briefMorningMinutes: Flow<Int> = store.data.map { preferences ->
        preferences[briefMorningMinutesKey] ?: DEFAULT_BRIEF_MORNING_MINUTES
    }
    val briefAfternoonMinutes: Flow<Int> = store.data.map { preferences ->
        preferences[briefAfternoonMinutesKey] ?: DEFAULT_BRIEF_AFTERNOON_MINUTES
    }
    val hapticsEnabled: Flow<Boolean> = store.data.map { preferences ->
        preferences[hapticsEnabledKey] ?: true
    }
    /** Default off: Google Sans Flex. On swaps the whole scale to the system font. */
    val useSystemFont: Flow<Boolean> = store.data.map { preferences ->
        preferences[useSystemFontKey] ?: false
    }
    /** Default on: blur effects (nav, composer backdrop, top edge). */
    val blurEnabled: Flow<Boolean> = store.data.map { preferences ->
        preferences[blurEnabledKey] ?: true
    }
    val projects: Flow<List<String>> = store.data.map { preferences ->
        (DEFAULT_PROJECTS + preferences[projectsKey].orEmpty())
            .distinct()
            .filterNot { it in preferences[deletedProjectsKey].orEmpty() }
            .sortedBy { it.lowercase() }
    }

    val autoBackup: Flow<AutoBackupState> = store.data.map { preferences ->
        AutoBackupState(
            enabled = preferences[autoBackupEnabledKey] ?: false,
            folderUri = preferences[autoBackupFolderUriKey],
            folderName = preferences[autoBackupFolderNameKey],
            lastBackupAt = preferences[autoBackupLastAtKey],
            lastError = preferences[autoBackupLastErrorKey],
        )
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        store.edit { it[autoBackupEnabledKey] = enabled }
    }

    suspend fun setAutoBackupFolder(uri: String, name: String?) {
        store.edit { preferences ->
            preferences[autoBackupFolderUriKey] = uri
            if (name != null) preferences[autoBackupFolderNameKey] = name
            else preferences.remove(autoBackupFolderNameKey)
            preferences.remove(autoBackupLastErrorKey)
        }
    }

    suspend fun setAutoBackupResult(at: Long?, error: String?) {
        store.edit { preferences ->
            if (at != null) preferences[autoBackupLastAtKey] = at
            if (error != null) preferences[autoBackupLastErrorKey] = error
            else preferences.remove(autoBackupLastErrorKey)
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        store.edit { it[darkThemeKey] = enabled }
    }

    suspend fun setColorTheme(theme: ColorTheme) {
        store.edit { it[colorThemeKey] = theme.name }
    }

    suspend fun setFloatingNavigation(enabled: Boolean) {
        store.edit { it[floatingNavigationKey] = enabled }
    }

    suspend fun setDailyBriefEnabled(enabled: Boolean) {
        store.edit { it[dailyBriefEnabledKey] = enabled }
    }

    suspend fun setTaskRemindersEnabled(enabled: Boolean) {
        store.edit { it[taskRemindersEnabledKey] = enabled }
    }

    suspend fun setCalendarEventsEnabled(enabled: Boolean) {
        store.edit { preferences ->
            preferences[calendarEventsEnabledKey] = enabled
            if (enabled) preferences[calendarOptInDismissedKey] = false
        }
    }

    suspend fun setCalendarOptInDismissed(dismissed: Boolean) {
        store.edit { it[calendarOptInDismissedKey] = dismissed }
    }

    suspend fun setCalendarHidden(calendarId: Long, hidden: Boolean) {
        store.edit { preferences ->
            val current = preferences[hiddenCalendarIdsKey].orEmpty().toMutableSet()
            if (hidden) current += calendarId.toString() else current -= calendarId.toString()
            preferences[hiddenCalendarIdsKey] = current
        }
    }

    suspend fun setCalendarAccountExpanded(account: String, expanded: Boolean) {
        store.edit { preferences ->
            val expandedSet = preferences[expandedCalendarAccountsKey].orEmpty().toMutableSet()
            val collapsedSet = preferences[collapsedCalendarAccountsKey].orEmpty().toMutableSet()
            if (expanded) {
                expandedSet += account
                collapsedSet -= account
            } else {
                collapsedSet += account
                expandedSet -= account
            }
            preferences[expandedCalendarAccountsKey] = expandedSet
            preferences[collapsedCalendarAccountsKey] = collapsedSet
        }
    }

    suspend fun setReminderLead(lead: ReminderLead) {
        store.edit { it[reminderLeadKey] = lead.name }
    }

    suspend fun setBriefMorningMinutes(minutes: Int) {
        store.edit { it[briefMorningMinutesKey] = minutes.coerceIn(0, 23 * 60 + 59) }
    }

    suspend fun setBriefAfternoonMinutes(minutes: Int) {
        store.edit { it[briefAfternoonMinutesKey] = minutes.coerceIn(0, 23 * 60 + 59) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        store.edit { it[hapticsEnabledKey] = enabled }
    }

    suspend fun setUseSystemFont(enabled: Boolean) {
        store.edit { it[useSystemFontKey] = enabled }
    }

    suspend fun setBlurEnabled(enabled: Boolean) {
        store.edit { it[blurEnabledKey] = enabled }
    }

    suspend fun addProject(name: String) {
        val normalizedName = name.trim()
        if (normalizedName.isBlank()) return
        store.edit { preferences ->
            val projects = (preferences[projectsKey].orEmpty() + DEFAULT_PROJECTS).toMutableSet()
            projects.add(normalizedName)
            preferences[projectsKey] = projects
            val deleted = preferences[deletedProjectsKey].orEmpty().toMutableSet()
            deleted.remove(normalizedName)
            preferences[deletedProjectsKey] = deleted
        }
    }

    suspend fun removeProject(name: String) {
        if (name.equals("Personal", ignoreCase = true)) return
        store.edit { preferences ->
            val deleted = preferences[deletedProjectsKey].orEmpty().toMutableSet()
            deleted.add(name)
            preferences[deletedProjectsKey] = deleted
        }
    }

    /** Atomically adds any imported projects without removing existing ones. */
    suspend fun mergeProjects(imported: List<String>) {
        store.edit { preferences ->
            val deleted = preferences[deletedProjectsKey].orEmpty().toMutableSet()
            val existing = (DEFAULT_PROJECTS + preferences[projectsKey].orEmpty())
                .filterNot { it in deleted }
            val canonical = LinkedHashMap<String, String>()
            fun register(raw: String) {
                val trimmed = raw.trim()
                if (trimmed.isBlank()) return
                canonical.putIfAbsent(trimmed.lowercase(), trimmed)
            }
            register("Personal")
            existing.forEach(::register)
            imported.forEach(::register)
            val finalNames = canonical.values.toSet()
            val finalLower = canonical.keys
            preferences[projectsKey] = finalNames
            preferences[deletedProjectsKey] = DEFAULT_PROJECTS
                .filter { it.lowercase() !in finalLower }
                .toSet()
        }
    }

    /** Atomically replaces the saved project list with the imported projects. */
    suspend fun replaceProjects(imported: List<String>) {
        store.edit { preferences ->
            val canonical = LinkedHashMap<String, String>()
            fun register(raw: String) {
                val trimmed = raw.trim()
                if (trimmed.isBlank()) return
                canonical.putIfAbsent(trimmed.lowercase(), trimmed)
            }
            register("Personal")
            imported.forEach(::register)
            val finalNames = canonical.values.toSet()
            val finalLower = canonical.keys
            preferences[projectsKey] = finalNames
            preferences[deletedProjectsKey] = DEFAULT_PROJECTS
                .filter { it.lowercase() !in finalLower }
                .toSet()
        }
    }

    companion object {
        const val DEFAULT_BRIEF_MORNING_MINUTES = 7 * 60
        const val DEFAULT_BRIEF_AFTERNOON_MINUTES = 16 * 60
        private val DEFAULT_PROJECTS = listOf("Personal", "Work", "Study", "Home")
    }
}
