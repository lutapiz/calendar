package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AlmanacDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Reschedules all active reminders from the local Room database after device reboot,
 * clock/timezone changes, or app updates so alarms stay reliable even when the app isn't opened.
 */
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminders = AlmanacDatabase.getInstance(context.applicationContext)
                    .reminderDao()
                    .getActiveReminders()
                ReminderScheduler.syncAll(context.applicationContext, reminders)

                val appContext = context.applicationContext
                PublicHolidayNotificationScheduler.syncSchedule(appContext)
                if (com.example.cloud.getFirebaseAuthOrNull(appContext)?.currentUser != null) {
                    val prefs = com.example.cloud.CloudBackupPrefs(appContext)
                    com.example.cloud.CloudBackupScheduler.applySchedule(
                        appContext,
                        prefs.read().schedule
                    )
                } else {
                    com.example.cloud.CloudBackupScheduler.cancel(appContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
