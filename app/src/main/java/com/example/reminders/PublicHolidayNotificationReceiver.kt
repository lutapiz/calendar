package com.example.reminders

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Posts a clean, non-alarm notification for named Kerala Public Holidays (including holidays
 * that fall on Saturdays or Sundays, while never notifying for ordinary weekends).
 * Automatically chains scheduling for the next upcoming public holiday after each alert.
 */
class PublicHolidayNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE_PUBLIC_HOLIDAY) return

        val dateIso = intent.getStringExtra(EXTRA_DATE_ISO).orEmpty()
        val holidayTitle = intent.getStringExtra(EXTRA_HOLIDAY_TITLE).orEmpty()
        val bodyText = intent.getStringExtra(EXTRA_BODY_TEXT).orEmpty()
        val appContext = context.applicationContext

        if (dateIso.isNotBlank() &&
            holidayTitle.isNotBlank() &&
            PublicHolidayNotificationPrefs.isEnabled(appContext) &&
            PublicHolidayNotificationPrefs.getLastNotifiedDateIso(appContext) != dateIso
        ) {
            postNotification(
                context = appContext,
                dateIso = dateIso,
                holidayTitle = holidayTitle,
                bodyText = bodyText.ifBlank { "Today is a Kerala Public Holiday." }
            )
            PublicHolidayNotificationPrefs.markNotified(appContext, dateIso)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Advance past the day that just fired so the next distinct public holiday is queued.
                PublicHolidayNotificationScheduler.syncSchedule(
                    context = appContext,
                    excludeDateIso = dateIso.takeIf { it.isNotBlank() }
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val CHANNEL_ID = "kerala_calendar_public_holidays_v1"
        const val ACTION_FIRE_PUBLIC_HOLIDAY = "com.example.reminders.ACTION_FIRE_PUBLIC_HOLIDAY"
        const val EXTRA_DATE_ISO = "extra_holiday_date_iso"
        const val EXTRA_HOLIDAY_TITLE = "extra_holiday_title"
        const val EXTRA_BODY_TEXT = "extra_holiday_body"
        private const val NOTIFICATION_ID_BASE = 88_000

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.holiday_channel_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = context.getString(R.string.holiday_channel_desc)
                        enableLights(true)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun postNotification(
            context: Context,
            dateIso: String,
            holidayTitle: String,
            bodyText: String
        ) {
            ensureChannel(context)
            if (!hasNotificationPermission(context)) return

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(ReminderReceiver.EXTRA_DATE_ISO, dateIso)
                putExtra(ReminderReceiver.EXTRA_OPEN_REMINDERS, false)
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID_BASE + (dateIso.hashCode() and 0x0FFF),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = context.getString(R.string.holiday_notification_title, holidayTitle)
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            val notifId = NOTIFICATION_ID_BASE + (dateIso.hashCode() and 0x0FFF)
            NotificationManagerCompat.from(context).notify(notifId, notification)
        }
    }
}
