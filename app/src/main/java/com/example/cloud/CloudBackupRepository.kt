package com.example.cloud

import android.content.Context
import com.example.R
import com.example.data.DiaryEntry
import com.example.data.DiaryMood
import com.example.data.ReminderItem
import com.example.data.ReminderPriority
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class CloudBackupInfo(
    val lastBackupAtMillis: Long,
    val diaryCount: Int,
    val reminderCount: Int,
    val schedule: BackupSchedule
)

data class CloudBackupSnapshot(
    val diaries: List<DiaryEntry>,
    val reminders: List<ReminderItem>,
    val info: CloudBackupInfo?
)

/**
 * Cloud Firestore backup & restore repository scoped strictly to the signed-in Google user's UID
 * and initialized exclusively with the named database ID (R.string.firestore_database_id).
 */
class CloudBackupRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before using cloud backup.")
    }

    suspend fun fetchBackupInfo(): Result<CloudBackupInfo?> {
        var docPath = "users/unauthenticated/meta/backupInfo"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
                .collection("meta").document("backupInfo")
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.success(null)
            }
            Result.success(parseBackupInfo(snap))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun backupNow(
        diaries: List<DiaryEntry>,
        reminders: List<ReminderItem>,
        schedule: BackupSchedule
    ): Result<CloudBackupInfo> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)

            // 1. Read existing doc IDs once so updates preserve immutable createdAt timestamps
            val diaryCol = userRef.collection("diaryEntries")
            currentPath = diaryCol.path
            val existingDiaryIds = diaryCol.get().await().documents.map { it.id }.toSet()

            val reminderCol = userRef.collection("reminders")
            currentPath = reminderCol.path
            val existingReminderIds = reminderCol.get().await().documents.map { it.id }.toSet()

            // 2. Upload diary entries (rule-aligned bounds; omit null optional fields)
            var validDiaryCount = 0
            for (entry in diaries) {
                if (!DATE_ISO_REGEX.matches(entry.dateIso)) continue
                val docRef = diaryCol.document(entry.dateIso)
                currentPath = docRef.path

                val cleanTitle = entry.title.trim().take(120)
                val cleanContent = entry.content.trim().take(5000)
                val cleanImportant = entry.importantInfo.trim().take(1000)
                val cleanLocation = entry.locationName.trim().take(180)
                val cleanMood = DiaryMood.fromRaw(entry.mood).name
                val validLat = entry.locationLat?.takeIf { it in -90.0..90.0 }
                val validLng = entry.locationLng?.takeIf { it in -180.0..180.0 }

                if (existingDiaryIds.contains(entry.dateIso)) {
                    val updateMap = mutableMapOf<String, Any?>(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "importantInfo" to cleanImportant,
                        "mood" to cleanMood,
                        "locationName" to cleanLocation,
                        "locationLat" to validLat,
                        "locationLng" to validLng,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.update(updateMap).await()
                } else {
                    val createMap = mutableMapOf<String, Any?>(
                        "dateIso" to entry.dateIso,
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "importantInfo" to cleanImportant,
                        "mood" to cleanMood,
                        "locationName" to cleanLocation,
                        "locationLat" to validLat,
                        "locationLng" to validLng,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    docRef.set(createMap).await()
                }
                validDiaryCount++
            }

            // 3. Upload reminders (rule-aligned bounds)
            var validReminderCount = 0
            for (reminder in reminders) {
                if (reminder.id.length !in 1..128 || !VALID_ID_REGEX.matches(reminder.id) || !DATE_ISO_REGEX.matches(reminder.dateIso)) continue
                val cleanTitle = reminder.title.trim().take(120)
                if (cleanTitle.isEmpty()) continue
                val cleanNote = reminder.note.trim().take(500)
                val cleanPriority = ReminderPriority.fromRaw(reminder.priority).name
                val docRef = reminderCol.document(reminder.id)
                currentPath = docRef.path

                if (existingReminderIds.contains(reminder.id)) {
                    val updateMap = mapOf(
                        "dateIso" to reminder.dateIso,
                        "title" to cleanTitle,
                        "note" to cleanNote,
                        "hour" to reminder.hourInt,
                        "minute" to reminder.minuteInt,
                        "priority" to cleanPriority,
                        "completed" to reminder.completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updateMap).await()
                } else {
                    val createMap = mapOf(
                        "dateIso" to reminder.dateIso,
                        "title" to cleanTitle,
                        "note" to cleanNote,
                        "hour" to reminder.hourInt,
                        "minute" to reminder.minuteInt,
                        "priority" to cleanPriority,
                        "completed" to reminder.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createMap).await()
                }
                validReminderCount++
            }

            // 4. Write backup summary metadata
            val infoRef = userRef.collection("meta").document("backupInfo")
            currentPath = infoRef.path
            val safeSchedule = schedule.name
            val infoPayload = mapOf(
                "lastBackupAt" to FieldValue.serverTimestamp(),
                "diaryCount" to validDiaryCount,
                "reminderCount" to validReminderCount,
                "schedule" to safeSchedule,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            infoRef.set(infoPayload).await()

            Result.success(
                CloudBackupInfo(
                    lastBackupAtMillis = System.currentTimeMillis(),
                    diaryCount = validDiaryCount,
                    reminderCount = validReminderCount,
                    schedule = schedule
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreFromCloud(): Result<CloudBackupSnapshot> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)

            val diaryCol = userRef.collection("diaryEntries")
            currentPath = diaryCol.path
            val diarySnap = diaryCol.get().await()
            val diaries = diarySnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val dateIso = (data["dateIso"] as? String)?.takeIf { DATE_ISO_REGEX.matches(it) } ?: doc.id
                if (!DATE_ISO_REGEX.matches(dateIso)) return@mapNotNull null
                val createdMs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDate()?.time ?: System.currentTimeMillis()
                val updatedMs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDate()?.time ?: createdMs
                DiaryEntry(
                    dateIso = dateIso,
                    title = (data["title"] as? String).orEmpty(),
                    content = (data["content"] as? String).orEmpty(),
                    importantInfo = (data["importantInfo"] as? String).orEmpty(),
                    mood = DiaryMood.fromRaw((data["mood"] as? String).orEmpty()).name,
                    locationName = (data["locationName"] as? String).orEmpty(),
                    locationLat = (data["locationLat"] as? Number)?.toDouble(),
                    locationLng = (data["locationLng"] as? Number)?.toDouble(),
                    createdAtMillis = createdMs,
                    updatedAtMillis = updatedMs
                )
            }

            val reminderCol = userRef.collection("reminders")
            currentPath = reminderCol.path
            val reminderSnap = reminderCol.get().await()
            val reminders = reminderSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val dateIso = (data["dateIso"] as? String) ?: return@mapNotNull null
                val title = (data["title"] as? String)?.trim().orEmpty()
                if (!DATE_ISO_REGEX.matches(dateIso) || title.isEmpty()) return@mapNotNull null
                val createdMs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDate()?.time ?: System.currentTimeMillis()
                val updatedMs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.toDate()?.time ?: createdMs
                ReminderItem(
                    id = doc.id,
                    dateIso = dateIso,
                    title = title,
                    note = (data["note"] as? String).orEmpty(),
                    hour = ((data["hour"] as? Number)?.toInt() ?: 9).coerceIn(0, 23),
                    minute = ((data["minute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59),
                    priority = ReminderPriority.fromRaw((data["priority"] as? String).orEmpty()).name,
                    completed = (data["completed"] as? Boolean) ?: false,
                    createdAtMillis = createdMs,
                    updatedAtMillis = updatedMs
                )
            }

            val infoRef = userRef.collection("meta").document("backupInfo")
            currentPath = infoRef.path
            val infoDoc = infoRef.get().await()
            val info = if (infoDoc.exists()) parseBackupInfo(infoDoc) else null

            Result.success(
                CloudBackupSnapshot(
                    diaries = diaries,
                    reminders = reminders,
                    info = info
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentPath)
            Result.failure(e)
        }
    }

    private fun parseBackupInfo(doc: DocumentSnapshot): CloudBackupInfo {
        val data = doc.data.orEmpty()
        val lastMs = doc.getTimestamp("lastBackupAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?.toDate()?.time ?: 0L
        return CloudBackupInfo(
            lastBackupAtMillis = lastMs,
            diaryCount = (data["diaryCount"] as? Number)?.toInt() ?: 0,
            reminderCount = (data["reminderCount"] as? Number)?.toInt() ?: 0,
            schedule = BackupSchedule.fromRaw(data["schedule"] as? String)
        )
    }

    companion object {
        private val DATE_ISO_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
        private val VALID_ID_REGEX = Regex("""^[a-zA-Z0-9_\-]+$""")

        fun createOrNull(context: Context): CloudBackupRepository? {
            if (!isFirebaseAvailable(context)) return null
            return try {
                CloudBackupRepository(context)
            } catch (_: Exception) {
                null
            }
        }
    }
}
