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
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AdminUserEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.BookmarkEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.LanguagePackEntity
import com.example.data.model.LearningProfileEntity
import com.example.data.model.LearningProgressEntity
import com.example.data.model.NoteEntity
import com.example.data.model.QuranProgressEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.StageProgressEntity
import com.example.data.model.StudyTaskEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.SyncStatus
import com.example.data.model.TranslationRecordEntity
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

    // --- New v3 Admin Control Panel entities (additive, non-destructive) ---
    @Query("SELECT * FROM admin_users ORDER BY role ASC, fullName ASC")
    fun getAdminUsers(): Flow<List<AdminUserEntity>>

    @Query("SELECT * FROM admin_users")
    suspend fun getAdminUsersOnce(): List<AdminUserEntity>

    @Query("SELECT * FROM admin_users WHERE lower(email) = lower(:email) LIMIT 1")
    suspend fun getAdminUserByEmail(email: String): AdminUserEntity?

    @Query("SELECT * FROM admin_users WHERE id = :id LIMIT 1")
    suspend fun getAdminUserById(id: String): AdminUserEntity?

    @Query("SELECT COUNT(*) FROM admin_users WHERE role = 'SUPER_ADMIN' AND status = 'ACTIVE'")
    suspend fun countActiveSuperAdmins(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdminUser(user: AdminUserEntity)

    @Query("DELETE FROM admin_users WHERE id = :id")
    suspend fun deleteAdminUser(id: String)

    @Query("SELECT * FROM admin_content ORDER BY updatedAt DESC")
    fun getAdminContent(): Flow<List<AdminContentEntity>>

    @Query("SELECT * FROM admin_content ORDER BY updatedAt DESC")
    suspend fun getAdminContentOnce(): List<AdminContentEntity>

    @Query("SELECT * FROM admin_content WHERE id = :id LIMIT 1")
    suspend fun getAdminContentById(id: String): AdminContentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdminContent(item: AdminContentEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAdminContentIfAbsent(items: List<AdminContentEntity>)

    @Query("DELETE FROM admin_content WHERE id = :id")
    suspend fun deleteAdminContent(id: String)

    @Query("SELECT * FROM admin_settings ORDER BY category ASC, key ASC")
    fun getAdminSettings(): Flow<List<AdminSettingEntity>>

    @Query("SELECT * FROM admin_settings")
    suspend fun getAdminSettingsOnce(): List<AdminSettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAdminSetting(setting: AdminSettingEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAdminSettingsIfAbsent(settings: List<AdminSettingEntity>)

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 300")
    fun getAuditLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 300")
    suspend fun getAuditLogsOnce(): List<AuditLogEntity>

    @Insert
    suspend fun insertAuditLog(entry: AuditLogEntity)

    // --- New v4 Multilingual AI & Language Learning Centre entities (additive, non-destructive) ---
    @Query("SELECT * FROM translation_records ORDER BY translationKey ASC")
    fun getTranslationRecords(): Flow<List<TranslationRecordEntity>>

    @Query("SELECT * FROM translation_records ORDER BY translationKey ASC")
    suspend fun getTranslationRecordsOnce(): List<TranslationRecordEntity>

    @Query("SELECT * FROM translation_records WHERE translationKey = :key LIMIT 1")
    suspend fun getTranslationRecord(key: String): TranslationRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslationRecord(record: TranslationRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTranslationRecordsIfAbsent(records: List<TranslationRecordEntity>)

    @Query("SELECT * FROM islamic_glossary ORDER BY englishTerm ASC")
    fun getIslamicGlossary(): Flow<List<IslamicGlossaryTermEntity>>

    @Query("SELECT * FROM islamic_glossary ORDER BY englishTerm ASC")
    suspend fun getIslamicGlossaryOnce(): List<IslamicGlossaryTermEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGlossaryTerm(term: IslamicGlossaryTermEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGlossaryTermsIfAbsent(terms: List<IslamicGlossaryTermEntity>)

    @Query("DELETE FROM islamic_glossary WHERE termKey = :termKey")
    suspend fun deleteGlossaryTerm(termKey: String)

    @Query("SELECT * FROM language_packs ORDER BY isRtl ASC, displayName ASC")
    fun getLanguagePacks(): Flow<List<LanguagePackEntity>>

    @Query("SELECT * FROM language_packs")
    suspend fun getLanguagePacksOnce(): List<LanguagePackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLanguagePack(pack: LanguagePackEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLanguagePacksIfAbsent(packs: List<LanguagePackEntity>)

    @Query("SELECT * FROM learning_progress ORDER BY lessonId ASC")
    fun getLearningProgress(): Flow<List<LearningProgressEntity>>

    @Query("SELECT * FROM learning_progress")
    suspend fun getLearningProgressOnce(): List<LearningProgressEntity>

    @Query("SELECT * FROM learning_progress WHERE lessonId = :lessonId LIMIT 1")
    suspend fun getLearningProgressById(lessonId: String): LearningProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLearningProgress(progress: LearningProgressEntity)

    @Query("SELECT * FROM learning_profile WHERE id = 'default' LIMIT 1")
    fun getLearningProfile(): Flow<LearningProfileEntity?>

    @Query("SELECT * FROM learning_profile WHERE id = 'default' LIMIT 1")
    suspend fun getLearningProfileOnce(): LearningProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLearningProfile(profile: LearningProfileEntity)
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
        AdminUserEntity::class,
        AdminContentEntity::class,
        AdminSettingEntity::class,
        AuditLogEntity::class,
        TranslationRecordEntity::class,
        IslamicGlossaryTermEntity::class,
        LanguagePackEntity::class,
        LearningProgressEntity::class,
        LearningProfileEntity::class,
    ],
    version = 4,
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

        /**
         * Safe non-destructive migration preserving all existing v1 and v2 records
         * while introducing the Admin Control Panel tables.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_users` (
                        `id` TEXT NOT NULL,
                        `fullName` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `passwordSalt` TEXT NOT NULL,
                        `passwordHash` TEXT NOT NULL,
                        `recoveryCodeHash` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `lastLoginAt` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_content` (
                        `id` TEXT NOT NULL,
                        `domain` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `arabicText` TEXT NOT NULL,
                        `sourceEdition` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `mediaUrl` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `scheduledAt` INTEGER,
                        `publishedAt` INTEGER,
                        `authorEmail` TEXT NOT NULL,
                        `reviewerEmail` TEXT NOT NULL,
                        `isFeatured` INTEGER NOT NULL,
                        `isOfflineApproved` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `admin_settings` (
                        `key` TEXT NOT NULL,
                        `value` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `updatedBy` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`key`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audit_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `actorEmail` TEXT NOT NULL,
                        `actorRole` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Safe non-destructive migration preserving all existing v1, v2, and v3 records
         * while introducing the central multilingual translation database, Islamic glossary,
         * downloadable language packs, and COAP Language Learning Centre tables.
         */
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `translation_records` (
                        `translationKey` TEXT NOT NULL,
                        `englishText` TEXT NOT NULL,
                        `chichewaText` TEXT NOT NULL,
                        `arabicText` TEXT NOT NULL,
                        `sourceLanguage` TEXT NOT NULL,
                        `provider` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `translatorInfo` TEXT NOT NULL,
                        `reviewerInfo` TEXT NOT NULL,
                        `version` INTEGER NOT NULL,
                        `historyJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`translationKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_translation_records_status` ON `translation_records` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_translation_records_provider` ON `translation_records` (`provider`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `islamic_glossary` (
                        `termKey` TEXT NOT NULL,
                        `canonicalArabic` TEXT NOT NULL,
                        `englishTerm` TEXT NOT NULL,
                        `englishDefinition` TEXT NOT NULL,
                        `chichewaTerm` TEXT NOT NULL,
                        `chichewaDefinition` TEXT NOT NULL,
                        `arabicExplanation` TEXT NOT NULL,
                        `sourceVerification` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `scholarReviewer` TEXT NOT NULL,
                        `isSacredProtected` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`termKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_islamic_glossary_status` ON `islamic_glossary` (`status`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `language_packs` (
                        `languageCode` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `nativeName` TEXT NOT NULL,
                        `isRtl` INTEGER NOT NULL,
                        `version` INTEGER NOT NULL,
                        `entryCount` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `localPath` TEXT,
                        `lastUpdatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`languageCode`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learning_progress` (
                        `lessonId` TEXT NOT NULL,
                        `programmeCode` TEXT NOT NULL,
                        `level` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `bestScore` INTEGER NOT NULL,
                        `totalQuestions` INTEGER NOT NULL,
                        `xpEarned` INTEGER NOT NULL,
                        `attempts` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        PRIMARY KEY(`lessonId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_progress_programmeCode` ON `learning_progress` (`programmeCode`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_learning_progress_completed` ON `learning_progress` (`completed`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `learning_profile` (
                        `id` TEXT NOT NULL,
                        `targetLanguageCode` TEXT NOT NULL,
                        `level` TEXT NOT NULL,
                        `dailyGoalXp` INTEGER NOT NULL,
                        `totalXp` INTEGER NOT NULL,
                        `currentStreak` INTEGER NOT NULL,
                        `longestStreak` INTEGER NOT NULL,
                        `lastPracticeDate` TEXT NOT NULL,
                        `todayXp` INTEGER NOT NULL,
                        `unlockedBadgesCsv` TEXT NOT NULL,
                        `earnedCertificatesCsv` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
