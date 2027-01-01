package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.CalendarDate
import com.example.data.KeralaCalendarRepository
import com.example.data.KeralaDayDetails
import java.util.Locale

/**
 * Schedules a single chained morning notification (07:30 local time) for the next upcoming
 * named Kerala Public Holiday.
 *
 * Rules:
 * - Ordinary Saturdays and Sundays (with no named public holiday) NEVER trigger notifications.
 * - Named public holidays that happen to fall on a Saturday or Sunday DO trigger notifications.
 * - Fires once per holiday date (deduplicated via PublicHolidayNotificationPrefs).
 */
object PublicHolidayNotificationScheduler {

    private const val REQUEST_CODE_NEXT_HOLIDAY = 77_001
    private const val NOTIFY_HOUR = 7
    private const val NOTIFY_MINUTE = 30

    /**
     * Returns true only when [day] contains at least one real named public holiday
     * (excluding generic weekend labels such as "Sunday", "Saturday", or "Second Saturday").
     */
    fun isNotifiablePublicHoliday(day: KeralaDayDetails): Boolean {
        if (!day.hasHoliday) return false
        return day.holidays.any { raw ->
            val clean = raw.trim().lowercase(Locale.US)
            clean.isNotEmpty() &&
                clean != "sunday" &&
                clean != "saturday" &&
                clean != "second saturday" &&
                !clean.startsWith("closed public holiday")
        }
    }

    /**
     * Returns the display holiday names excluding any generic weekend labels.
     */
    private fun publicHolidayTitles(day: KeralaDayDetails): String {
        return day.holidays
            .map { it.trim() }
            .filter { raw ->
                val lower = raw.lowercase(Locale.US)
                lower.isNotEmpty() &&
                    lower != "sunday" &&
                    lower != "saturday" &&
                    lower != "second saturday"
            }
            .joinToString(" / ")
    }

    private fun buildNotificationBody(day: KeralaDayDetails): String {
        return buildString {
            append(day.date.weekdayFull)
            if (day.malayalamDateLabel.isNotBlank()) {
                append("  •  ")
                append(day.malayalamDateLabel)
            }
            append("\nKerala Government Public Holiday")
            if (day.holidayMalayalamTitles.isNotEmpty()) {
                append(" (")
                append(day.holidayMalayalamTitles.joinToString(" / "))
                append(")")
            }
        }
    }

    /**
     * Finds the earliest upcoming named public holiday strictly after [nowMillis].
     */
    fun findNextPublicHoliday(
        repository: KeralaCalendarRepository,
        nowMillis: Long = System.currentTimeMillis(),
        excludeDateIso: String? = null
    ): Pair<KeralaDayDetails, Long>? {
        val today = CalendarDate.today()
        val startYear = today.year.coerceAtLeast(KeralaCalendarRepository.MIN_YEAR)
        val endYear = (today.year + 1).coerceAtMost(KeralaCalendarRepository.MAX_YEAR)
        if (startYear > endYear) return null

        for (year in startYear..endYear) {
            val holidays = repository.getHolidaysForYear(year)
            for (day in holidays) {
                if (!isNotifiablePublicHoliday(day)) continue
                val iso = day.date.toIso()
                if (excludeDateIso != null && iso == excludeDateIso) continue
                val triggerAtMillis = day.date.toJavaCalendar(NOTIFY_HOUR, NOTIFY_MINUTE).timeInMillis
                if (triggerAtMillis > nowMillis) {
                    return day to triggerAtMillis
                }
            }
        }
        return null
    }

    /**
     * Immediately sends a notification if TODAY is a named public holiday, alerts are enabled,
     * permission is granted, and today hasn't already been notified.
     */
    fun checkAndNotifyTodayIfNeeded(
        context: Context,
        repository: KeralaCalendarRepository
    ) {
        val appContext = context.applicationContext
        if (!PublicHolidayNotificationPrefs.isEnabled(appContext)) return
        if (!PublicHolidayNotificationReceiver.hasNotificationPermission(appContext)) return

        val today = CalendarDate.today()
        val todayIso = today.toIso()
        if (PublicHolidayNotificationPrefs.getLastNotifiedDateIso(appContext) == todayIso) return

        val details = repository.getDayDetails(today)
        if (!isNotifiablePublicHoliday(details)) return

        val title = publicHolidayTitles(details)
        if (title.isBlank()) return

        PublicHolidayNotificationReceiver.postNotification(
            context = appContext,
            dateIso = todayIso,
            holidayTitle = title,
            bodyText = buildNotificationBody(details)
        )
        PublicHolidayNotificationPrefs.markNotified(appContext, todayIso)
    }

    /**
     * Schedules the next upcoming named public holiday alert (or cancels if disabled / none left).
     */
    fun syncSchedule(
        context: Context,
        repository: KeralaCalendarRepository? = null,
        excludeDateIso: String? = null
    ) {
        val appContext = context.applicationContext
        if (!PublicHolidayNotificationPrefs.isEnabled(appContext)) {
            cancel(appContext)
            return
        }

        val repo = repository ?: KeralaCalendarRepository(appContext)
        val next = findNextPublicHoliday(
            repository = repo,
            nowMillis = System.currentTimeMillis(),
            excludeDateIso = excludeDateIso
        )

        if (next == null) {
            cancel(appContext)
            return
        }

        val (holidayDay, triggerAtMillis) = next
        val dateIso = holidayDay.date.toIso()
        val title = publicHolidayTitles(holidayDay)
        val body = buildNotificationBody(holidayDay)

        PublicHolidayNotificationReceiver.ensureChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(appContext, PublicHolidayNotificationReceiver::class.java).apply {
            action = PublicHolidayNotificationReceiver.ACTION_FIRE_PUBLIC_HOLIDAY
            putExtra(PublicHolidayNotificationReceiver.EXTRA_DATE_ISO, dateIso)
            putExtra(PublicHolidayNotificationReceiver.EXTRA_HOLIDAY_TITLE, title)
            putExtra(PublicHolidayNotificationReceiver.EXTRA_BODY_TEXT, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_NEXT_HOLIDAY,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (ReminderScheduler.canScheduleExactAlarms(appContext)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                PublicHolidayNotificationPrefs.setScheduledDateIso(appContext, dateIso)
                return
            } catch (_: SecurityException) {
                // Fall back to inexact allow-while-idle alarm.
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
        PublicHolidayNotificationPrefs.setScheduledDateIso(appContext, dateIso)
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, PublicHolidayNotificationReceiver::class.java).apply {
            action = PublicHolidayNotificationReceiver.ACTION_FIRE_PUBLIC_HOLIDAY
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE_NEXT_HOLIDAY,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        PublicHolidayNotificationPrefs.setScheduledDateIso(appContext, null)
    }

    /**
     * Concise display text for the drawer menu subtitle (e.g., "Next: Republic Day • 26 Jan").
     */
    fun getNextHolidayShortLabel(repository: KeralaCalendarRepository): String? {
        val next = findNextPublicHoliday(repository)?.first ?: return null
        val firstTitle = publicHolidayTitles(next).substringBefore(" / ").ifBlank { return null }
        return "$firstTitle • ${next.date.day} ${next.date.monthShort}"
    }
}
