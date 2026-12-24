package com.example.ui.theme

import android.content.Context

/**
 * Local preference storage for explicit Light / Dark theme selection.
 * Returns null if the user has not yet overridden the system default.
 */
object ThemePrefs {
    private const val PREFS_NAME = "kerala_calendar_theme_prefs"
    private const val KEY_DARK_THEME = "dark_theme_override"

    fun readDarkThemeOverride(context: Context): Boolean? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return if (prefs.contains(KEY_DARK_THEME)) {
            prefs.getBoolean(KEY_DARK_THEME, false)
        } else {
            null
        }
    }

    fun setDarkTheme(context: Context, darkTheme: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_THEME, darkTheme)
            .apply()
    }
}
