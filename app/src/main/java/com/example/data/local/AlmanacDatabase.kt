package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.DiaryAttachment
import com.example.data.DiaryEntry
import com.example.data.ReminderItem
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY dateIso DESC")
    fun observeAllEntries(): Flow<List<DiaryEntry>>

    @Query("SELECT * FROM diary_entries ORDER BY dateIso DESC")
    suspend fun getAllEntries(): List<DiaryEntry>

    @Query("SELECT * FROM diary_entries WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): DiaryEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: DiaryEntry)

    @Query("DELETE FROM diary_entries WHERE dateIso = :dateIso")
    suspend fun deleteByDate(dateIso: String)
}

@Dao
interface DiaryAttachmentDao {
    @Query("SELECT * FROM diary_attachments ORDER BY createdAtMillis ASC")
    fun observeAllAttachments(): Flow<List<DiaryAttachment>>

    @Query("SELECT * FROM diary_attachments WHERE dateIso = :dateIso ORDER BY createdAtMillis ASC")
    suspend fun getByDate(dateIso: String): List<DiaryAttachment>

    @Query("SELECT * FROM diary_attachments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DiaryAttachment?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DiaryAttachment>)

    @Query("DELETE FROM diary_attachments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM diary_attachments WHERE dateIso = :dateIso")
    suspend fun deleteByDate(dateIso: String)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY dateIso ASC, hour ASC, minute ASC, title ASC")
    fun observeAllReminders(): Flow<List<ReminderItem>>

    @Query("SELECT * FROM reminders ORDER BY dateIso ASC, hour ASC, minute ASC, title ASC")
    suspend fun getAllReminders(): List<ReminderItem>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReminderItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderItem)

    @Query("UPDATE reminders SET completed = :completed, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun setCompleted(id: String, completed: Boolean, updatedAtMillis: Long)

    @Query("SELECT * FROM reminders WHERE completed = 0 ORDER BY dateIso ASC, hour ASC, minute ASC")
    suspend fun getActiveReminders(): List<ReminderItem>

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [DiaryEntry::class, DiaryAttachment::class, ReminderItem::class],
    version = 2,
    exportSchema = false
)
abstract class AlmanacDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao
    abstract fun diaryAttachmentDao(): DiaryAttachmentDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: AlmanacDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN locationName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN locationLat REAL")
                db.execSQL("ALTER TABLE diary_entries ADD COLUMN locationLng REAL")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `diary_attachments` (
                        `id` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `localPath` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AlmanacDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlmanacDatabase::class.java,
                    "kerala_calendar_almanac.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
