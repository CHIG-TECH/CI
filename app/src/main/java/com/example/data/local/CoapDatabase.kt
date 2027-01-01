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
import com.example.data.model.BookmarkEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.NoteEntity
import com.example.data.model.QuranProgressEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.StageProgressEntity
import com.example.data.model.StudyTaskEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface CoapDao {
    // --- Existing v1 entities (preserved unchanged) ---
    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun getBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun getNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Int)

    @Query("SELECT * FROM stage_progress ORDER BY stageNumber ASC")
    fun getStageProgress(): Flow<List<StageProgressEntity>>

    @Query("SELECT * FROM stage_progress WHERE stageNumber = :stageNumber LIMIT 1")
    suspend fun getStageProgressOnce(stageNumber: Int): StageProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStageProgress(progress: StageProgressEntity)

    @Query("SELECT * FROM reminders ORDER BY id DESC")
    fun getReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: Int)

    @Query("SELECT * FROM quran_progress ORDER BY surahNumber ASC")
    fun getQuranProgress(): Flow<List<QuranProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuranProgress(item: QuranProgressEntity)

    @Query("SELECT * FROM study_tasks ORDER BY id DESC")
    fun getStudyTasks(): Flow<List<StudyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyTask(task: StudyTaskEntity)

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteStudyTask(id: Int)

    // --- New v2 offline-first entities ---
    @Query("SELECT * FROM downloads ORDER BY isBundled DESC, title ASC")
    fun getDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getDownloadById(id: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status IN (:statuses)")
    suspend fun getDownloadsByStatuses(statuses: List<String>): List<DownloadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(item: DownloadEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDownloadsIfAbsent(items: List<DownloadEntity>)

    @Query(
        "UPDATE downloads SET status = :status, downloadedBytes = :downloadedBytes, " +
            "totalBytes = :totalBytes, localPath = :localPath, checksumSha256 = :checksum, " +
            "errorMessage = :errorMessage, retryCount = :retryCount, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateDownloadState(
        id: String,
        status: String,
        downloadedBytes: Long,
        totalBytes: Long,
        localPath: String?,
        checksum: String?,
        errorMessage: String?,
        retryCount: Int,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("SELECT * FROM downloads WHERE status = '${DownloadStatus.COMPLETED}'")
    suspend fun getCompletedDownloadsOnce(): List<DownloadEntity>

    @Query("SELECT * FROM sync_queue ORDER BY createdAt ASC")
    fun getSyncQueue(): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue WHERE status IN ('${SyncStatus.PENDING}', '${SyncStatus.FAILED}') AND retryCount < maxRetries ORDER BY createdAt ASC")
    suspend fun getEligibleSyncItems(): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncItem(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status, retryCount = :retryCount, lastError = :lastError, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateSyncItemStatus(
        id: String,
        status: String,
        retryCount: Int,
        lastError: String?,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM sync_queue WHERE status = '${SyncStatus.SYNCED}'")
    suspend fun pruneSyncedItems()

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    suspend fun getChatMessagesOnce(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChatMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChatMessages()

    // --- Safe personal reset helpers (never triggered automatically) ---
    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM notes")
    suspend fun clearNotes()

    @Query("DELETE FROM stage_progress")
    suspend fun clearStageProgress()

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM quran_progress")
    suspend fun clearQuranProgress()

    @Query("DELETE FROM study_tasks")
    suspend fun clearStudyTasks()

    @Query("DELETE FROM sync_queue")
    suspend fun clearSyncQueue()
}

@Database(
    entities = [
        BookmarkEntity::class,
        NoteEntity::class,
        StageProgressEntity::class,
        ReminderEntity::class,
        QuranProgressEntity::class,
        StudyTaskEntity::class,
        DownloadEntity::class,
        SyncQueueEntity::class,
        ChatMessageEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class CoapDatabase : RoomDatabase() {
    abstract fun coapDao(): CoapDao

    companion object {
        /**
         * Safe non-destructive migration preserving all existing v1 user records
         * (bookmarks, notes, stage_progress, reminders, quran_progress, study_tasks).
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `downloads` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `sourceEdition` TEXT NOT NULL,
                        `remoteUrl` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `localPath` TEXT,
                        `isBundled` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `downloadedBytes` INTEGER NOT NULL,
                        `totalBytes` INTEGER NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `errorMessage` TEXT,
                        `checksumSha256` TEXT,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_queue` (
                        `id` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `operation` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `maxRetries` INTEGER NOT NULL,
                        `lastError` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_messages` (
                        `id` TEXT NOT NULL,
                        `isUser` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `isAiGenerated` INTEGER NOT NULL,
                        `isOfflineFallback` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var instance: CoapDatabase? = null

        fun getInstance(context: Context): CoapDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoapDatabase::class.java,
                    "coap_local.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
