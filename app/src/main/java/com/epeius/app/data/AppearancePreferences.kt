package com.epeius.app.data

import android.content.Context
import com.epeius.app.data.model.AppearanceSettings
import com.epeius.app.data.model.ThemeMode

class AppearancePreferences(context: Context) {

    private val prefs = context.getSharedPreferences("epeius_appearance", Context.MODE_PRIVATE)

    fun load(): AppearanceSettings {
        val modeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val mode = ThemeMode.entries.firstOrNull { it.name == modeName } ?: ThemeMode.SYSTEM
        val dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)
        val proxySingleColumn = prefs.getBoolean(KEY_PROXY_SINGLE_COLUMN, false)
        return AppearanceSettings(
            themeMode = mode,
            dynamicColor = dynamicColor,
            proxySingleColumn = proxySingleColumn
        )
    }

    fun save(settings: AppearanceSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putBoolean(KEY_DYNAMIC_COLOR, settings.dynamicColor)
            .putBoolean(KEY_PROXY_SINGLE_COLUMN, settings.proxySingleColumn)
            .apply()
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_PROXY_SINGLE_COLUMN = "proxy_single_column"
    }
}
