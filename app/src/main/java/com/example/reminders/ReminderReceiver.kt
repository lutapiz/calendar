package com.example.reminders

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Kerala Calendar Reminder" }
        val note = intent.getStringExtra(EXTRA_NOTE).orEmpty()
        val dateIso = intent.getStringExtra(EXTRA_DATE_ISO).orEmpty()
        val hour = intent.getIntExtra(EXTRA_HOUR, 9)
        val minute = intent.getIntExtra(EXTRA_MINUTE, 0)

        when (intent.action) {
            ACTION_DISMISS_REMINDER -> {
                cancelNotification(context, reminderId)
                return
            }

            ACTION_SNOOZE_REMINDER -> {
                cancelNotification(context, reminderId)
                ReminderScheduler.scheduleSnooze(
                    context = context,
                    reminderId = reminderId,
                    title = title,
                    note = note,
                    dateIso = dateIso,
                    snoozeMinutes = 5
                )
                return
            }
        }

        ensureChannel(context)
        wakeScreenBriefly(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val reqBase = reminderId.hashCode()

        // Tap notification -> open Kerala Calendar Reminders
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DATE_ISO, dateIso)
            putExtra(EXTRA_OPEN_REMINDERS, true)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            reqBase,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Full-screen wake-up alarm intent
        val alertIntent = Intent(context, ReminderAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTE, note)
            putExtra(EXTRA_DATE_ISO, dateIso)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        val fullScreenIntent = PendingIntent.getActivity(
            context,
            reqBase + 200_000,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Dismiss action
        val dismissIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_DISMISS_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            reqBase + 300_000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Snooze 5 min action
        val snoozeIntent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE_REMINDER
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTE, note)
            putExtra(EXTRA_DATE_ISO, dateIso)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            reqBase + 400_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = when {
            note.isNotBlank() -> note
            dateIso.isNotBlank() -> "Alarm reminder scheduled for $dateIso"
            else -> "Open Kerala Calendar to view details."
        }

        val alarmSoundUri = getDefaultAlarmUri()

        @Suppress("DEPRECATION")
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(alarmSoundUri, AudioManager.STREAM_ALARM)
            .setVibrate(ALARM_VIBRATION_PATTERN)
            .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(contentIntent)
            .setFullScreenIntent(fullScreenIntent, true)
            .addAction(0, "Snooze 5m", snoozePendingIntent)
            .addAction(0, "Dismiss", dismissPendingIntent)
            .build()
            .apply {
                // Loop the default alarm tone & vibration until the user taps, opens, or dismisses.
                flags = flags or Notification.FLAG_INSISTENT
            }

        NotificationManagerCompat.from(context).notify(reqBase, notification)
    }

    @SuppressLint("WakelockTimeout")
    private fun wakeScreenBriefly(context: Context) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (powerManager.isInteractive) return
        @Suppress("DEPRECATION")
        val wakeLock = powerManager.newWakeLock(
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                PowerManager.ACQUIRE_CAUSES_WAKEUP or
                PowerManager.ON_AFTER_RELEASE,
            "keralacalendar:reminder_wake"
        )
        try {
            wakeLock.acquire(10_000L)
        } catch (_: Throwable) {
            // Best-effort screen wake; full-screen intent also wakes lock screen.
        }
    }

    companion object {
        private const val LEGACY_CHANNEL_ID = "kerala_calendar_reminders"
        const val CHANNEL_ID = "kerala_calendar_alarm_reminders_v2"
        const val ACTION_FIRE_REMINDER = "com.example.reminders.ACTION_FIRE_REMINDER"
        const val ACTION_DISMISS_REMINDER = "com.example.reminders.ACTION_DISMISS_REMINDER"
        const val ACTION_SNOOZE_REMINDER = "com.example.reminders.ACTION_SNOOZE_REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTE = "extra_note"
        const val EXTRA_DATE_ISO = "extra_date_iso"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"
        const val EXTRA_OPEN_REMINDERS = "extra_open_reminders"

        private val ALARM_VIBRATION_PATTERN = longArrayOf(0L, 500L, 300L, 500L, 300L, 500L)

        fun getDefaultAlarmUri(): Uri? {
            return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        fun cancelNotification(context: Context, reminderId: String) {
            if (reminderId.isBlank()) return
            NotificationManagerCompat.from(context).cancel(reminderId.hashCode())
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (manager.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
                    manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
                }
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        context.getString(R.string.reminder_channel_name),
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = context.getString(R.string.reminder_channel_desc)
                        enableVibration(true)
                        vibrationPattern = ALARM_VIBRATION_PATTERN
                        enableLights(true)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                        setBypassDnd(true)
                        setSound(getDefaultAlarmUri(), audioAttributes)
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }
    }
}
