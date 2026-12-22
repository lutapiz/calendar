package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.CalendarDate
import com.example.data.ReminderItem

/**
 * Schedules and cancels exact local AlarmManager alarm-clock alerts for reminders.
 * Uses setAlarmClock when permitted so reminders fire on the exact minute with
 * screen wake-up and alarm tone even when the app is closed or the device is idle.
 */
object ReminderScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun schedule(context: Context, reminder: ReminderItem) {
        if (reminder.id.isBlank() || reminder.completed) {
            cancel(context, reminder.id)
            return
        }
        val date = CalendarDate.parseIso(reminder.dateIso) ?: return
        val triggerAtMillis = date.toJavaCalendar(reminder.hourInt, reminder.minuteInt).timeInMillis
        if (triggerAtMillis <= System.currentTimeMillis()) {
            cancel(context, reminder.id)
            return
        }

        ReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(
            context = context,
            reminderId = reminder.id,
            title = reminder.title,
            note = reminder.note,
            dateIso = reminder.dateIso,
            hour = reminder.hourInt,
            minute = reminder.minuteInt
        )
        scheduleAlarmAt(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = triggerAtMillis,
            reminderId = reminder.id,
            dateIso = reminder.dateIso,
            pendingIntent = pendingIntent
        )
    }

    fun scheduleSnooze(
        context: Context,
        reminderId: String,
        title: String,
        note: String,
        dateIso: String,
        snoozeMinutes: Int = 5
    ) {
        if (reminderId.isBlank()) return
        ReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAtMillis = System.currentTimeMillis() + (snoozeMinutes * 60_000L)
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = triggerAtMillis }
        val pendingIntent = buildPendingIntent(
            context = context,
            reminderId = reminderId,
            title = title,
            note = note,
            dateIso = dateIso,
            hour = cal.get(java.util.Calendar.HOUR_OF_DAY),
            minute = cal.get(java.util.Calendar.MINUTE)
        )
        scheduleAlarmAt(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = triggerAtMillis,
            reminderId = reminderId,
            dateIso = dateIso,
            pendingIntent = pendingIntent
        )
    }

    private fun scheduleAlarmAt(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        reminderId: String,
        dateIso: String,
        pendingIntent: PendingIntent
    ) {
        if (canScheduleExactAlarms(context)) {
            val showIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(ReminderReceiver.EXTRA_DATE_ISO, dateIso)
                putExtra(ReminderReceiver.EXTRA_OPEN_REMINDERS, true)
            }
            val showPendingIntent = PendingIntent.getActivity(
                context,
                reminderId.hashCode() + 100_000,
                showIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
                alarmManager.setAlarmClock(info, pendingIntent)
                return
            } catch (_: SecurityException) {
                // Fall back gracefully if exact-alarm permission was revoked right before scheduling.
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancel(context: Context, reminderId: String) {
        if (reminderId.isBlank()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        ReminderReceiver.cancelNotification(context, reminderId)
    }

    fun syncAll(context: Context, reminders: List<ReminderItem>) {
        reminders.forEach { reminder ->
            if (reminder.completed) {
                cancel(context, reminder.id)
            } else {
                schedule(context, reminder)
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        reminderId: String,
        title: String,
        note: String,
        dateIso: String,
        hour: Int,
        minute: Int
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_FIRE_REMINDER
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_NOTE, note)
            putExtra(ReminderReceiver.EXTRA_DATE_ISO, dateIso)
            putExtra(ReminderReceiver.EXTRA_HOUR, hour)
            putExtra(ReminderReceiver.EXTRA_MINUTE, minute)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
