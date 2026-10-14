package com.unes.projecttracker.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val lastProjectId: String? = null,
    val lastBackupAt: Long? = null
)

/** Small key-value settings. SharedPreferences is enough here and adds no dependency. */
class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun read() = AppSettings(
        themeMode = prefs.getString(KEY_THEME, null)
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC, false),
        lastProjectId = prefs.getString(KEY_LAST_PROJECT, null),
        lastBackupAt = prefs.getLong(KEY_LAST_BACKUP, 0L).takeIf { it > 0 }
    )

    private fun edit(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _settings.value = read()
    }

    fun setThemeMode(mode: ThemeMode) = edit { putString(KEY_THEME, mode.name) }
    fun setDynamicColor(enabled: Boolean) = edit { putBoolean(KEY_DYNAMIC, enabled) }
    fun setLastProjectId(id: String?) {
        if (prefs.getString(KEY_LAST_PROJECT, null) != id) edit { putString(KEY_LAST_PROJECT, id) }
    }
    fun setLastBackupAt(millis: Long) = edit { putLong(KEY_LAST_BACKUP, millis) }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_LAST_PROJECT = "last_project_id"
        const val KEY_LAST_BACKUP = "last_backup_at"
    }
}
