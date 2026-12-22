package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.CalendarDate
import com.example.data.ReminderItem

/**
 * Schedules and cancels local AlarmManager notifications for reminders.
 * Uses battery-friendly setAndAllowWhileIdle without requiring restricted exact-alarm permissions.
 */
object ReminderScheduler {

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
        val pendingIntent = buildPendingIntent(context, reminder)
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

    private fun buildPendingIntent(context: Context, reminder: ReminderItem): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderReceiver.EXTRA_TITLE, reminder.title)
            putExtra(ReminderReceiver.EXTRA_NOTE, reminder.note)
            putExtra(ReminderReceiver.EXTRA_DATE_ISO, reminder.dateIso)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
