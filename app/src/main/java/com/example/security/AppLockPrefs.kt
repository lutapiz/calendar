package com.example.security

import android.content.Context

/**
 * Local preference storage for the optional App Lock feature.
 * Disabled by default so users can opt in when desired.
 */
object AppLockPrefs {
    private const val PREFS_NAME = "kerala_calendar_lock_prefs"
    private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"

    fun isEnabled(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_APP_LOCK_ENABLED, false)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_APP_LOCK_ENABLED, enabled)
            .apply()
    }
}

/**
 * Tracks transient in-process state so launching system pickers, permission dialogs,
 * Google Sign-In, or BiometricPrompt does not trigger a spurious re-lock on return.
 */
object AppLockSession {
    @Volatile
    private var suppressNextRelock: Boolean = false

    fun suppressNextRelock() {
        suppressNextRelock = true
    }

    fun consumeSuppressNextRelock(): Boolean {
        val value = suppressNextRelock
        suppressNextRelock = false
        return value
    }

    fun clearSuppress() {
        suppressNextRelock = false
    }
}
