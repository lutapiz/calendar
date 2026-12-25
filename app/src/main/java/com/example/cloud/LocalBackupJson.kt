package com.example.cloud

import android.content.Context
import android.net.Uri
import com.example.data.DiaryEntry
import com.example.data.DiaryMood
import com.example.data.ReminderItem
import com.example.data.ReminderPriority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalBackupPayload(
    val exportedAtMillis: Long,
    val schedule: BackupSchedule?,
    val diaries: List<DiaryEntry>,
    val reminders: List<ReminderItem>
)

/**
 * Offline JSON backup & restore using Android's zero-permission Storage Access Framework.
 * Allows saving backups to phone storage or Google Drive even in builds without Firebase config.
 */
object LocalBackupJson {

    private const val FORMAT_VERSION = 1
    private val DATE_ISO_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val VALID_ID_REGEX = Regex("""^[a-zA-Z0-9_\-]+$""")

    fun defaultFileName(nowMillis: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(nowMillis))
        return "kerala_calendar_backup_$stamp.json"
    }

    suspend fun writeToUri(
        context: Context,
        uri: Uri,
        diaries: List<DiaryEntry>,
        reminders: List<ReminderItem>,
        schedule: BackupSchedule
    ): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = serialize(diaries, reminders, schedule)
            val out = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IllegalStateException("Could not open the selected file for writing.")
            out.use { stream ->
                stream.write(payload.toByteArray(Charsets.UTF_8))
                stream.flush()
            }
            diaries.size to reminders.size
        }
    }

    suspend fun readFromUri(
        context: Context,
        uri: Uri
    ): Result<LocalBackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not open the selected backup file.")
            val raw = input.use { stream ->
                stream.bufferedReader(Charsets.UTF_8).readText()
            }
            parse(raw)
        }
    }

    fun serialize(
        diaries: List<DiaryEntry>,
        reminders: List<ReminderItem>,
        schedule: BackupSchedule,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject().apply {
            put("app", "Kerala Calendar")
            put("formatVersion", FORMAT_VERSION)
            put("exportedAtMillis", nowMillis)
            put("schedule", schedule.name)

            val diaryArray = JSONArray()
            diaries.forEach { d ->
                diaryArray.put(
                    JSONObject().apply {
                        put("dateIso", d.dateIso)
                        put("title", d.title)
                        put("content", d.content)
                        put("importantInfo", d.importantInfo)
                        put("mood", d.mood)
                        put("createdAtMillis", d.createdAtMillis)
                        put("updatedAtMillis", d.updatedAtMillis)
                        put("locationName", d.locationName)
                        if (d.locationLat != null) put("locationLat", d.locationLat)
                        if (d.locationLng != null) put("locationLng", d.locationLng)
                    }
                )
            }
            put("diaries", diaryArray)

            val reminderArray = JSONArray()
            reminders.forEach { r ->
                reminderArray.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("dateIso", r.dateIso)
                        put("title", r.title)
                        put("note", r.note)
                        put("hour", r.hour)
                        put("minute", r.minute)
                        put("priority", r.priority)
                        put("completed", r.completed)
                        put("createdAtMillis", r.createdAtMillis)
                        put("updatedAtMillis", r.updatedAtMillis)
                    }
                )
            }
            put("reminders", reminderArray)
        }
        return root.toString(2)
    }

    fun parse(raw: String): LocalBackupPayload {
        if (raw.isBlank()) {
            throw IllegalArgumentException("The selected backup file is empty.")
        }
        val root = JSONObject(raw)
        if (!root.has("diaries") && !root.has("reminders")) {
            throw IllegalArgumentException("This file does not look like a Kerala Calendar backup.")
        }
        val exportedAt = root.optLong("exportedAtMillis", 0L)
        val rawSchedule = root.optString("schedule", "").takeIf { it.isNotBlank() }
        val schedule = rawSchedule?.let {
            BackupSchedule.entries.firstOrNull { entry -> entry.name.equals(it, ignoreCase = true) }
        }

        val diaries = mutableListOf<DiaryEntry>()
        val diaryArray = root.optJSONArray("diaries") ?: JSONArray()
        for (i in 0 until diaryArray.length()) {
            val obj = diaryArray.optJSONObject(i) ?: continue
            val dateIso = obj.optString("dateIso", "")
            if (!DATE_ISO_REGEX.matches(dateIso)) continue
            val moodRaw = obj.optString("mood", DiaryMood.PEACEFUL.name)
            val mood = DiaryMood.fromRaw(moodRaw).name
            val updatedAt = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            diaries.add(
                DiaryEntry(
                    dateIso = dateIso,
                    title = obj.optString("title", ""),
                    content = obj.optString("content", ""),
                    importantInfo = obj.optString("importantInfo", ""),
                    mood = mood,
                    locationName = obj.optString("locationName", ""),
                    locationLat = if (obj.has("locationLat") && !obj.isNull("locationLat")) obj.optDouble("locationLat") else null,
                    locationLng = if (obj.has("locationLng") && !obj.isNull("locationLng")) obj.optDouble("locationLng") else null,
                    createdAtMillis = obj.optLong("createdAtMillis", updatedAt),
                    updatedAtMillis = updatedAt
                )
            )
        }

        val reminders = mutableListOf<ReminderItem>()
        val reminderArray = root.optJSONArray("reminders") ?: JSONArray()
        for (i in 0 until reminderArray.length()) {
            val obj = reminderArray.optJSONObject(i) ?: continue
            val id = obj.optString("id", "")
            val dateIso = obj.optString("dateIso", "")
            if (!VALID_ID_REGEX.matches(id) || !DATE_ISO_REGEX.matches(dateIso)) continue
            val priorityRaw = obj.optString("priority", ReminderPriority.NORMAL.name)
            val priority = ReminderPriority.fromRaw(priorityRaw).name
            val updatedAt = obj.optLong("updatedAtMillis", System.currentTimeMillis())
            reminders.add(
                ReminderItem(
                    id = id,
                    dateIso = dateIso,
                    title = obj.optString("title", ""),
                    note = obj.optString("note", ""),
                    hour = obj.optInt("hour", 9).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    priority = priority,
                    completed = obj.optBoolean("completed", false),
                    createdAtMillis = obj.optLong("createdAtMillis", updatedAt),
                    updatedAtMillis = updatedAt
                )
            )
        }

        return LocalBackupPayload(
            exportedAtMillis = exportedAt,
            schedule = schedule,
            diaries = diaries,
            reminders = reminders
        )
    }
}
