package com.taskflow.app.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "settings")

enum class ColorTheme {
    GREEN,
    BLUE,
    AMOLED_BLACK,
}

class ThemePreferences(context: Context) {
    private val store = context.settingsStore
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val colorThemeKey = stringPreferencesKey("color_theme")
    private val floatingNavigationKey = booleanPreferencesKey("floating_navigation")
    private val dailyBriefEnabledKey = booleanPreferencesKey("daily_brief_enabled")
    private val taskRemindersEnabledKey = booleanPreferencesKey("task_reminders_enabled")
    private val projectsKey = stringSetPreferencesKey("projects")
    private val deletedProjectsKey = stringSetPreferencesKey("deleted_projects")

    val darkTheme: Flow<Boolean?> = store.data.map { preferences -> preferences[darkThemeKey] }
    val colorTheme: Flow<ColorTheme> = store.data.map { preferences ->
        when (preferences[colorThemeKey]) {
            ColorTheme.BLUE.name -> ColorTheme.BLUE
            ColorTheme.AMOLED_BLACK.name -> ColorTheme.AMOLED_BLACK
            else -> ColorTheme.GREEN
        }
    }
    val floatingNavigation: Flow<Boolean> = store.data.map { preferences ->
        preferences[floatingNavigationKey] ?: false
    }
    val dailyBriefEnabled: Flow<Boolean> = store.data.map { preferences ->
        preferences[dailyBriefEnabledKey] ?: false
    }
    val taskRemindersEnabled: Flow<Boolean> = store.data.map { preferences ->
        preferences[taskRemindersEnabledKey] ?: true
    }
    val projects: Flow<List<String>> = store.data.map { preferences ->
        (DEFAULT_PROJECTS + preferences[projectsKey].orEmpty())
            .distinct()
            .filterNot { it in preferences[deletedProjectsKey].orEmpty() }
            .sortedBy { it.lowercase() }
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

    private companion object {
        val DEFAULT_PROJECTS = listOf("Personal", "Work", "Study", "Home")
    }
}
