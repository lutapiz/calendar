package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CalendarViewMode(val label: String) {
    DAY("Day Wise"),
    MONTH("Month Wise"),
    YEAR("Year Wise")
}

enum class DiaryMood(val displayName: String, val shortLabel: String) {
    PEACEFUL("Peaceful", "Peaceful"),
    JOYFUL("Joyful", "Joyful"),
    FOCUSED("Focused", "Focused"),
    GRATEFUL("Grateful", "Grateful"),
    TIRED("Tired", "Tired"),
    REFLECTIVE("Reflective", "Reflective");

    companion object {
        fun fromRaw(raw: String): DiaryMood =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PEACEFUL
    }
}

enum class ReminderPriority(val displayName: String) {
    LOW("Low"),
    NORMAL("Normal"),
    HIGH("High");

    companion object {
        fun fromRaw(raw: String): ReminderPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NORMAL
    }
}

enum class MoonPhase(val label: String, val malayalamLabel: String) {
    NONE("", ""),
    FULL("Full Moon", "പൗർണമി"),
    NEW("New Moon", "അമാവാസി"),
    FIRST_QUARTER("Half Moon", "ശുക്ല അഷ്ടമി"),
    LAST_QUARTER("Half Moon", "കൃഷ്ണ അഷ്ടമി")
}

data class LocalHoliday(
    val date: CalendarDate,
    val titleEn: String,
    val titleMl: String,
    val districts: List<String>
)

data class RestrictedHoliday(
    val date: CalendarDate,
    val name: String,
    val eligibility: String
)

data class KeralaDayDetails(
    val date: CalendarDate,
    val malayalamYear: Int,
    val malayalamMonth: String,
    val malayalamMonthScript: String, // e.g., "ധനു"
    val malayalamDay: Int,
    val malayalamDateLabel: String,   // e.g., "1202 ധനു 10"
    val malayalamDateEnglish: String, // e.g., "1202 Dhanu 10"
    val sakaDateLabel: String = "",   // e.g., "4-10-1948"
    val sakaMonthsLabel: String = "", // e.g., "Pousha – Magha"
    val hijriEraLabel: String = "",   // e.g., "1440-1441 • Rabi ul Akhir / Jama dul Awwal"
    val star: String,                 // Nakshatra (English)
    val starMalayalam: String,        // Nakshatra (Malayalam script)
    val tithi: String,                // Tithi (English)
    val tithiMalayalam: String,       // Tithi (Malayalam script)
    val paksham: String,
    val pakshamMalayalam: String,
    val moonPhase: MoonPhase,
    val moonPhaseNote: String = "",
    val holidays: List<String>,
    val holidayMalayalamTitles: List<String> = emptyList(),
    val localHolidays: List<LocalHoliday> = emptyList(),
    val restrictedHolidays: List<RestrictedHoliday> = emptyList(),
    val notableEvents: List<String> = emptyList(),
    val isBankHolidayFlag: Boolean = false,
    val bankHolidayNote: String? = null,
    val sunrise: String,
    val sunset: String,
    val rahuKalam: String,
    val gulikaKalam: String,
    val yamaganda: String,
    val fromOfficialDataset: Boolean
) {
    val hasHoliday: Boolean get() = holidays.isNotEmpty()
    val hasLocalHoliday: Boolean get() = localHolidays.isNotEmpty()
    val hasRestrictedHoliday: Boolean get() = restrictedHolidays.isNotEmpty()
    val hasNotableEvents: Boolean get() = notableEvents.isNotEmpty()
    val isSunday: Boolean get() = date.isSunday
    val isSecondSaturday: Boolean get() = date.isSecondSaturday
    val isRedDay: Boolean get() = isSunday || isSecondSaturday || hasHoliday
    val weeklyOffLabel: String?
        get() = when {
            isSecondSaturday -> "Second Saturday • Closed Public Holiday"
            isSunday -> "Sunday • Closed Public Holiday"
            else -> null
        }
}

enum class AttachmentType {
    IMAGE,
    FILE;

    companion object {
        fun fromRaw(raw: String): AttachmentType =
            if (raw.equals(IMAGE.name, ignoreCase = true)) IMAGE else FILE
    }
}

@Entity(tableName = "diary_entries")
data class DiaryEntry(
    @PrimaryKey val dateIso: String,
    val title: String = "",
    val content: String = "",
    val importantInfo: String = "",
    val mood: String = DiaryMood.PEACEFUL.name,
    val locationName: String = "",
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val id: String get() = dateIso
    val moodEnum: DiaryMood get() = DiaryMood.fromRaw(mood)
    val hasLocation: Boolean get() = locationName.isNotBlank() || (locationLat != null && locationLng != null)
}

@Entity(tableName = "diary_attachments")
data class DiaryAttachment(
    @PrimaryKey val id: String,
    val dateIso: String,
    val type: String, // IMAGE or FILE
    val displayName: String,
    val localPath: String,
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val attachmentType: AttachmentType get() = AttachmentType.fromRaw(type)
    val isImage: Boolean get() = attachmentType == AttachmentType.IMAGE
}

@Entity(tableName = "reminders")
data class ReminderItem(
    @PrimaryKey val id: String,
    val dateIso: String,
    val title: String,
    val note: String = "",
    val hour: Int = 9,
    val minute: Int = 0,
    val priority: String = ReminderPriority.NORMAL.name,
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val hourInt: Int get() = hour.coerceIn(0, 23)
    val minuteInt: Int get() = minute.coerceIn(0, 59)
    val priorityEnum: ReminderPriority get() = ReminderPriority.fromRaw(priority)
    val formattedTime: String get() = CalendarDate.formatTime12Hour(hourInt, minuteInt)
}

data class CalendarMarkerSummary(
    val hasDiary: Boolean = false,
    val reminderCount: Int = 0,
    val activeReminderCount: Int = 0
) {
    val hasReminder: Boolean get() = reminderCount > 0
}
