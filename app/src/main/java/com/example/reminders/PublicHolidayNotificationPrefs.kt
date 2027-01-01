package com.example.reminders

import android.content.Context
import androidx.core.content.edit

/**
 * Stores user preference and deduplication state for automatic Kerala Public Holiday notifications.
 * Enabled by default so named public holidays (including festivals on Sat/Sun) always notify,
 * while ordinary Saturdays and Sundays without a named public holiday never trigger alerts.
 */
object PublicHolidayNotificationPrefs {
    private const val PREFS_NAME = "kerala_calendar_holiday_notif_prefs"
    private const val KEY_ENABLED = "holiday_notifications_enabled"
    private const val KEY_LAST_NOTIFIED_DATE = "last_notified_holiday_date_iso"
    private const val KEY_SCHEDULED_DATE = "scheduled_holiday_date_iso"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_ENABLED, enabled) }
    }

    fun getLastNotifiedDateIso(context: Context): String? =
        prefs(context).getString(KEY_LAST_NOTIFIED_DATE, null)?.takeIf { it.isNotBlank() }

    fun markNotified(context: Context, dateIso: String) {
        prefs(context).edit { putString(KEY_LAST_NOTIFIED_DATE, dateIso) }
    }

    fun getScheduledDateIso(context: Context): String? =
        prefs(context).getString(KEY_SCHEDULED_DATE, null)?.takeIf { it.isNotBlank() }

    fun setScheduledDateIso(context: Context, dateIso: String?) {
        prefs(context).edit {
            if (dateIso.isNullOrBlank()) {
                remove(KEY_SCHEDULED_DATE)
            } else {
                putString(KEY_SCHEDULED_DATE, dateIso)
            }
        }
    }
}
