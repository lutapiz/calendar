package com.example.cloud

import android.content.Context

enum class BackupSchedule(val label: String, val intervalMillis: Long?, val description: String) {
    OFF("Off", null, "Automatic backups are turned off."),
    MANUAL("Manual only", null, "Back up only when you tap Back Up Now."),
    DAILY("Daily", 24L * 60L * 60L * 1000L, "Automatically backs up once every 24 hours."),
    WEEKLY("Weekly", 7L * 24L * 60L * 60L * 1000L, "Automatically backs up once every 7 days."),
    MONTHLY("Monthly", 30L * 24L * 60L * 60L * 1000L, "Automatically backs up once every 30 days.");

    companion object {
        fun fromRaw(raw: String?): BackupSchedule =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DAILY
    }
}

data class CloudBackupLocalState(
    val schedule: BackupSchedule = BackupSchedule.DAILY,
    val lastBackupAtMillis: Long = 0L,
    val lastRestoreAtMillis: Long = 0L,
    val lastDiaryCount: Int = 0,
    val lastReminderCount: Int = 0,
    val lastLocalBackupAtMillis: Long = 0L,
    val lastLocalDiaryCount: Int = 0,
    val lastLocalReminderCount: Int = 0
) {
    fun nextScheduledBackupMillis(): Long? {
        val interval = schedule.intervalMillis ?: return null
        return if (lastBackupAtMillis > 0L) lastBackupAtMillis + interval else null
    }
}

class CloudBackupPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(): CloudBackupLocalState = CloudBackupLocalState(
        schedule = BackupSchedule.fromRaw(prefs.getString(KEY_SCHEDULE, BackupSchedule.DAILY.name)),
        lastBackupAtMillis = prefs.getLong(KEY_LAST_BACKUP_MS, 0L),
        lastRestoreAtMillis = prefs.getLong(KEY_LAST_RESTORE_MS, 0L),
        lastDiaryCount = prefs.getInt(KEY_LAST_DIARY_COUNT, 0),
        lastReminderCount = prefs.getInt(KEY_LAST_REMINDER_COUNT, 0),
        lastLocalBackupAtMillis = prefs.getLong(KEY_LAST_LOCAL_BACKUP_MS, 0L),
        lastLocalDiaryCount = prefs.getInt(KEY_LAST_LOCAL_DIARY_COUNT, 0),
        lastLocalReminderCount = prefs.getInt(KEY_LAST_LOCAL_REMINDER_COUNT, 0)
    )

    fun setSchedule(schedule: BackupSchedule) {
        prefs.edit().putString(KEY_SCHEDULE, schedule.name).apply()
    }

    fun recordBackup(diaryCount: Int, reminderCount: Int, timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_LAST_BACKUP_MS, timestampMillis)
            .putInt(KEY_LAST_DIARY_COUNT, diaryCount)
            .putInt(KEY_LAST_REMINDER_COUNT, reminderCount)
            .apply()
    }

    fun recordLocalBackup(diaryCount: Int, reminderCount: Int, timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_LAST_LOCAL_BACKUP_MS, timestampMillis)
            .putInt(KEY_LAST_LOCAL_DIARY_COUNT, diaryCount)
            .putInt(KEY_LAST_LOCAL_REMINDER_COUNT, reminderCount)
            .apply()
    }

    fun recordRestore(diaryCount: Int, reminderCount: Int, timestampMillis: Long = System.currentTimeMillis()) {
        prefs.edit()
            .putLong(KEY_LAST_RESTORE_MS, timestampMillis)
            .putInt(KEY_LAST_DIARY_COUNT, diaryCount)
            .putInt(KEY_LAST_REMINDER_COUNT, reminderCount)
            .apply()
    }

    fun isBackupDue(): Boolean {
        val state = read()
        val interval = state.schedule.intervalMillis ?: return false
        return System.currentTimeMillis() - state.lastBackupAtMillis >= interval
    }

    companion object {
        private const val PREFS_NAME = "kerala_calendar_cloud_backup_prefs"
        private const val KEY_SCHEDULE = "backup_schedule"
        private const val KEY_LAST_BACKUP_MS = "last_backup_ms"
        private const val KEY_LAST_RESTORE_MS = "last_restore_ms"
        private const val KEY_LAST_DIARY_COUNT = "last_diary_count"
        private const val KEY_LAST_REMINDER_COUNT = "last_reminder_count"
        private const val KEY_LAST_LOCAL_BACKUP_MS = "last_local_backup_ms"
        private const val KEY_LAST_LOCAL_DIARY_COUNT = "last_local_diary_count"
        private const val KEY_LAST_LOCAL_REMINDER_COUNT = "last_local_reminder_count"
    }
}
