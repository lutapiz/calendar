package com.example.data

import com.example.data.local.DiaryAttachmentDao
import com.example.data.local.DiaryDao
import com.example.data.local.LocalAttachmentStorage
import com.example.data.local.ReminderDao
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Local standalone repository storing daily diary entries, location metadata,
 * locally copied images/files, and date reminders directly on device via Room.
 */
class UserDataRepository(
    private val diaryDao: DiaryDao,
    private val attachmentDao: DiaryAttachmentDao,
    private val reminderDao: ReminderDao,
    private val attachmentStorage: LocalAttachmentStorage
) {
    fun observeDiaryEntries(): Flow<List<DiaryEntry>> = diaryDao.observeAllEntries()

    fun observeAllAttachments(): Flow<List<DiaryAttachment>> = attachmentDao.observeAllAttachments()

    fun observeReminders(): Flow<List<ReminderItem>> = reminderDao.observeAllReminders()

    suspend fun saveDiaryEntry(
        dateIso: String,
        title: String,
        content: String,
        importantInfo: String,
        mood: DiaryMood,
        locationName: String = "",
        locationLat: Double? = null,
        locationLng: Double? = null,
        addedAttachments: List<DiaryAttachment> = emptyList(),
        removedAttachmentIds: List<String> = emptyList()
    ): Result<Unit> = try {
        val cleanTitle = title.trim().take(120)
        val cleanContent = content.trim().take(5000)
        val cleanImportant = importantInfo.trim().take(1000)
        val cleanLocation = locationName.trim().take(180)
        require(DATE_ISO_REGEX.matches(dateIso)) { "Invalid date format." }
        require(
            cleanContent.isNotEmpty() ||
                addedAttachments.isNotEmpty() ||
                cleanLocation.isNotEmpty()
        ) {
            "Please write a note, add a location, or attach a photo/file."
        }

        val now = System.currentTimeMillis()
        val existing = diaryDao.getByDate(dateIso)
        diaryDao.upsert(
            DiaryEntry(
                dateIso = dateIso,
                title = cleanTitle,
                content = cleanContent,
                importantInfo = cleanImportant,
                mood = mood.name,
                locationName = cleanLocation,
                locationLat = locationLat,
                locationLng = locationLng,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
        )

        if (addedAttachments.isNotEmpty()) {
            val normalized = addedAttachments.map { it.copy(dateIso = dateIso) }
            attachmentDao.insertAll(normalized)
        }

        if (removedAttachmentIds.isNotEmpty()) {
            withContext(Dispatchers.IO) {
                removedAttachmentIds.forEach { id ->
                    val record = attachmentDao.getById(id)
                    if (record != null) {
                        attachmentDao.deleteById(id)
                        attachmentStorage.deleteLocalFile(record.localPath)
                    }
                }
            }
        }

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteDiaryEntry(dateIso: String): Result<Unit> = try {
        require(DATE_ISO_REGEX.matches(dateIso)) { "Invalid date format." }
        val attachments = attachmentDao.getByDate(dateIso)
        attachmentDao.deleteByDate(dateIso)
        diaryDao.deleteByDate(dateIso)
        withContext(Dispatchers.IO) {
            attachments.forEach { attachmentStorage.deleteLocalFile(it.localPath) }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveReminder(
        existingId: String?,
        dateIso: String,
        title: String,
        note: String,
        hour: Int,
        minute: Int,
        priority: ReminderPriority,
        completed: Boolean
    ): Result<ReminderItem> = try {
        val targetId = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val cleanTitle = title.trim().take(120)
        val cleanNote = note.trim().take(500)
        require(DATE_ISO_REGEX.matches(dateIso)) { "Invalid date format." }
        require(cleanTitle.isNotEmpty()) { "Reminder title cannot be empty." }

        val now = System.currentTimeMillis()
        val existing = if (!existingId.isNullOrBlank()) reminderDao.getById(existingId) else null
        val item = ReminderItem(
            id = targetId,
            dateIso = dateIso,
            title = cleanTitle,
            note = cleanNote,
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            priority = priority.name,
            completed = completed,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        reminderDao.upsert(item)
        Result.success(item)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleReminderCompleted(reminderId: String, completed: Boolean): Result<Unit> = try {
        require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
        reminderDao.setCompleted(reminderId, completed, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> = try {
        require(reminderId.isNotBlank()) { "Reminder ID must not be blank" }
        reminderDao.deleteById(reminderId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getSnapshotForBackup(): Pair<List<DiaryEntry>, List<ReminderItem>> =
        withContext(Dispatchers.IO) {
            diaryDao.getAllEntries() to reminderDao.getAllReminders()
        }

    suspend fun mergeRestoredData(
        diaries: List<DiaryEntry>,
        reminders: List<ReminderItem>
    ): Result<List<ReminderItem>> = try {
        withContext(Dispatchers.IO) {
            diaries.forEach { remote ->
                val local = diaryDao.getByDate(remote.dateIso)
                if (local == null || remote.updatedAtMillis >= local.updatedAtMillis) {
                    val mergedLocationName = remote.locationName.ifBlank { local?.locationName.orEmpty() }
                    val mergedLat = remote.locationLat ?: local?.locationLat
                    val mergedLng = remote.locationLng ?: local?.locationLng
                    diaryDao.upsert(
                        remote.copy(
                            locationName = mergedLocationName,
                            locationLat = mergedLat,
                            locationLng = mergedLng
                        )
                    )
                }
            }
            reminders.forEach { remote ->
                val local = reminderDao.getById(remote.id)
                if (local == null || remote.updatedAtMillis >= local.updatedAtMillis) {
                    reminderDao.upsert(remote)
                }
            }
            Result.success(reminderDao.getActiveReminders())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private companion object {
        val DATE_ISO_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
    }
}
