package com.example.data.repository

import android.content.Context
import com.example.data.local.CoapDao
import com.example.data.local.LocalPreferences
import com.example.data.local.OfflineSyncPrefs
import com.example.data.model.AppLanguage
import com.example.data.model.BookmarkEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.NoteEntity
import com.example.data.model.QuranProgressEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.StageProgressEntity
import com.example.data.model.StarterContentCatalog
import com.example.data.model.StorageSummary
import com.example.data.model.StudyTaskEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.SyncStatus
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesState
import com.example.offline.DownloadStorageManager
import com.example.offline.DownloadWorker
import com.example.offline.SyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

class CoapRepository(
    private val dao: CoapDao,
    private val preferences: LocalPreferences,
    private val storageManager: DownloadStorageManager,
    private val appContext: Context? = null,
) {
    val userPreferences: Flow<UserPreferencesState> = preferences.preferences
    val offlineSyncPrefs: Flow<OfflineSyncPrefs> = preferences.offlineSyncPrefs
    val bookmarks: Flow<List<BookmarkEntity>> = dao.getBookmarks()
    val notes: Flow<List<NoteEntity>> = dao.getNotes()
    val stageProgress: Flow<List<StageProgressEntity>> = dao.getStageProgress()
    val reminders: Flow<List<ReminderEntity>> = dao.getReminders()
    val quranProgress: Flow<List<QuranProgressEntity>> = dao.getQuranProgress()
    val studyTasks: Flow<List<StudyTaskEntity>> = dao.getStudyTasks()
    val downloads: Flow<List<DownloadEntity>> = dao.getDownloads()
    val syncQueue: Flow<List<SyncQueueEntity>> = dao.getSyncQueue()
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.getChatMessages()

    suspend fun setLanguage(language: AppLanguage) = setLanguageCode(language.code)

    suspend fun setLanguageCode(code: String) {
        val clean = code.trim().lowercase().ifEmpty { AppLanguage.ENGLISH.code }
        preferences.setLanguageCode(clean)
        enqueueSyncEvent("preference", "language", "UPSERT", clean)
    }
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setFontScale(scale: Float) = preferences.setFontScale(scale)
    suspend fun setNotificationsEnabled(enabled: Boolean) = preferences.setNotificationsEnabled(enabled)
    suspend fun setWifiOnlyDownloads(wifiOnly: Boolean) = preferences.setWifiOnlyDownloads(wifiOnly)
    suspend fun setTasbih(count: Int, target: Int, phraseIndex: Int) =
        preferences.setTasbih(count, target, phraseIndex)

    suspend fun setDashboardWidgetVisibility(
        showDailyVerse: Boolean? = null,
        showDailyHadith: Boolean? = null,
        showPrayerNotice: Boolean? = null,
        showEventsWidget: Boolean? = null,
    ) = preferences.setDashboardWidgetVisibility(showDailyVerse, showDailyHadith, showPrayerNotice, showEventsWidget)

    suspend fun setArabicFontScale(scale: Float) = preferences.setArabicFontScale(scale)
    suspend fun setPrayerCalcMethod(method: String) = preferences.setPrayerCalcMethod(method)
    suspend fun setTimezoneLabel(label: String) = preferences.setTimezoneLabel(label)
    suspend fun setQuranReadingTheme(theme: String) = preferences.setQuranReadingTheme(theme)

    suspend fun recordRecentModule(moduleId: String) = preferences.recordRecentModule(moduleId)

    /**
     * Seeds starter pack catalog entries into Room (never overwrites user-modified rows)
     * and auto-materializes the essential starter guides offline on first upgrade launch.
     */
    suspend fun ensureStarterPacksSeeded() = withContext(Dispatchers.IO) {
        val seeds = StarterContentCatalog.starterPacks.map { pack ->
            DownloadEntity(
                id = pack.id,
                title = pack.title,
                category = pack.category,
                language = pack.language,
                description = pack.description,
                sourceEdition = pack.sourceEdition,
                remoteUrl = pack.remoteUrl,
                fileName = pack.fileName,
                isBundled = pack.isBundled,
                status = DownloadStatus.AVAILABLE,
                totalBytes = pack.bundledTextContent.toByteArray(Charsets.UTF_8).size.toLong(),
            )
        }
        dao.insertDownloadsIfAbsent(seeds)

        val syncPrefs = preferences.offlineSyncPrefs.first()
        if (!syncPrefs.starterPacksInitialized) {
            // Materialize the 2 core beginner packs automatically so users immediately have
            // offline-ready files on disk even before touching the Download Centre.
            listOf("pack_atawhid_en", "pack_dua_quran_starter").forEach { id ->
                downloadResource(id, wifiOnly = false, useWorkManager = false)
            }
            preferences.setStarterPacksInitialized(true)
        }
    }

    suspend fun downloadResource(
        id: String,
        wifiOnly: Boolean = false,
        useWorkManager: Boolean = true,
    ): Boolean = withContext(Dispatchers.IO) {
        val item = dao.getDownloadById(id) ?: return@withContext false

        // Duplicate download prevention
        if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED) {
            return@withContext false
        }
        if (item.status == DownloadStatus.COMPLETED && !item.localPath.isNullOrBlank()) {
            val f = File(item.localPath)
            if (f.exists() && f.length() > 0L) {
                return@withContext false
            }
        }

        if (item.isBundled || item.remoteUrl.isBlank()) {
            val seed = StarterContentCatalog.starterPacks.firstOrNull { it.id == id } ?: return@withContext false
            return@withContext try {
                val res = storageManager.writeBundledResourceAtomically(seed.fileName, seed.bundledTextContent)
                dao.updateDownloadState(
                    id = item.id,
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = res.bytes,
                    totalBytes = res.bytes,
                    localPath = res.file.absolutePath,
                    checksum = res.sha256,
                    errorMessage = null,
                    retryCount = 0,
                )
                true
            } catch (e: Exception) {
                dao.updateDownloadState(
                    id = item.id,
                    status = DownloadStatus.FAILED,
                    downloadedBytes = 0L,
                    totalBytes = item.totalBytes,
                    localPath = null,
                    checksum = null,
                    errorMessage = e.localizedMessage ?: "Failed to save locally",
                    retryCount = item.retryCount + 1,
                )
                false
            }
        }

        dao.updateDownloadState(
            id = item.id,
            status = DownloadStatus.QUEUED,
            downloadedBytes = item.downloadedBytes,
            totalBytes = item.totalBytes,
            localPath = null,
            checksum = null,
            errorMessage = null,
            retryCount = item.retryCount,
        )
        if (useWorkManager && appContext != null) {
            DownloadWorker.enqueue(appContext, id, isBundled = false, wifiOnly = wifiOnly)
        }
        true
    }

    suspend fun pauseDownload(id: String) = withContext(Dispatchers.IO) {
        val item = dao.getDownloadById(id) ?: return@withContext
        appContext?.let { DownloadWorker.cancel(it, id) }
        if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED) {
            dao.updateDownloadState(
                id = id,
                status = DownloadStatus.PAUSED,
                downloadedBytes = item.downloadedBytes,
                totalBytes = item.totalBytes,
                localPath = null,
                checksum = null,
                errorMessage = "Paused by user",
                retryCount = item.retryCount,
            )
        }
    }

    suspend fun cancelDownload(id: String) = withContext(Dispatchers.IO) {
        val item = dao.getDownloadById(id) ?: return@withContext
        appContext?.let { DownloadWorker.cancel(it, id) }
        storageManager.partFile(item.fileName).let { if (it.exists()) it.delete() }
        dao.updateDownloadState(
            id = id,
            status = DownloadStatus.CANCELLED,
            downloadedBytes = 0L,
            totalBytes = item.totalBytes,
            localPath = null,
            checksum = null,
            errorMessage = null,
            retryCount = 0,
        )
    }

    suspend fun deleteDownload(id: String) = withContext(Dispatchers.IO) {
        val item = dao.getDownloadById(id) ?: return@withContext
        appContext?.let { DownloadWorker.cancel(it, id) }
        storageManager.deleteResourceFiles(item.fileName)
        dao.updateDownloadState(
            id = id,
            status = DownloadStatus.AVAILABLE,
            downloadedBytes = 0L,
            totalBytes = item.totalBytes,
            localPath = null,
            checksum = null,
            errorMessage = null,
            retryCount = 0,
        )
    }

    suspend fun readOfflineResourceText(localPath: String?): String? = withContext(Dispatchers.IO) {
        storageManager.readTextSafe(localPath)
    }

    suspend fun getStorageSummary(): StorageSummary = withContext(Dispatchers.IO) {
        val completed = dao.getCompletedDownloadsOnce().size
        val inProgress = dao.getDownloadsByStatuses(
            listOf(DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.PAUSED)
        ).size
        storageManager.calculateStorageSummary(completed, inProgress)
    }

    suspend fun cleanTempFiles(): Int = withContext(Dispatchers.IO) {
        storageManager.deleteTempFiles()
    }

    suspend fun retryPendingDownloadsAndSync(isOnline: Boolean, wifiOnly: Boolean) = withContext(Dispatchers.IO) {
        if (!isOnline) {
            preferences.setLastSync(System.currentTimeMillis(), "Offline — queued safely")
            return@withContext
        }
        val pausedOrFailed = dao.getDownloadsByStatuses(listOf(DownloadStatus.PAUSED, DownloadStatus.FAILED))
        pausedOrFailed.filter { !it.isBundled && it.remoteUrl.isNotBlank() }.forEach {
            downloadResource(it.id, wifiOnly = wifiOnly, useWorkManager = true)
        }
        if (appContext != null) {
            SyncWorker.enqueue(appContext, requireNetwork = false)
        } else {
            processSyncQueueDirectly()
        }
    }

    /**
     * Deterministic queue processor also callable directly from unit/Robolectric tests.
     * Deduplicates by deterministic primary key and preserves failed items for retry.
     */
    suspend fun processSyncQueueDirectly(simulateFailure: Boolean = false): Int = withContext(Dispatchers.IO) {
        val items = dao.getEligibleSyncItems()
        var syncedCount = 0
        items.forEach { item ->
            if (simulateFailure) {
                dao.updateSyncItemStatus(
                    id = item.id,
                    status = SyncStatus.FAILED,
                    retryCount = item.retryCount + 1,
                    lastError = "Network unavailable — local record preserved",
                )
            } else {
                dao.updateSyncItemStatus(
                    id = item.id,
                    status = SyncStatus.SYNCED,
                    retryCount = item.retryCount,
                    lastError = null,
                )
                syncedCount++
            }
        }
        if (!simulateFailure) {
            dao.pruneSyncedItems()
            preferences.setLastSync(System.currentTimeMillis(), "Verified locally ($syncedCount items)")
        } else {
            preferences.setLastSync(System.currentTimeMillis(), "Retry pending (offline/error)")
        }
        syncedCount
    }

    private suspend fun enqueueSyncEvent(entityType: String, entityId: String, operation: String, payload: String) {
        val dedupId = "${entityType}_${entityId}"
        val now = System.currentTimeMillis()
        dao.upsertSyncItem(
            SyncQueueEntity(
                id = dedupId,
                entityType = entityType,
                entityId = entityId,
                operation = operation,
                payloadJson = payload,
                status = SyncStatus.PENDING,
                retryCount = 0,
                maxRetries = 3,
                lastError = null,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun saveChatMessage(message: ChatMessageEntity) {
        dao.upsertChatMessage(message)
    }

    suspend fun getChatMessagesOnce(): List<ChatMessageEntity> = dao.getChatMessagesOnce()

    suspend fun clearChatHistory() {
        dao.clearChatMessages()
    }

    // --- Existing v1 user operations preserved with additive sync queue tracking ---
    suspend fun toggleBookmark(item: BookmarkEntity, currentlySaved: Boolean) {
        if (currentlySaved) {
            dao.deleteBookmark(item.id)
            enqueueSyncEvent("bookmark", item.id, "DELETE", item.title)
        } else {
            dao.upsertBookmark(item)
            enqueueSyncEvent("bookmark", item.id, "UPSERT", item.title)
        }
    }

    suspend fun removeBookmark(id: String) {
        dao.deleteBookmark(id)
        enqueueSyncEvent("bookmark", id, "DELETE", id)
    }

    suspend fun saveNote(title: String, content: String, category: String = "Study") {
        val note = NoteEntity(
            title = title.trim(),
            content = content.trim(),
            category = category,
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsertNote(note)
        enqueueSyncEvent("note", "${note.updatedAt}", "UPSERT", note.title)
    }

    suspend fun deleteNote(id: Int) {
        dao.deleteNote(id)
        enqueueSyncEvent("note", "$id", "DELETE", "$id")
    }

    suspend fun toggleLessonComplete(stageNumber: Int, lessonId: String, totalLessonsInStage: Int) {
        val current = dao.getStageProgressOnce(stageNumber) ?: StageProgressEntity(stageNumber)
        val ids = current.completedLessonIds
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableSet()
        if (!ids.add(lessonId)) {
            ids.remove(lessonId)
        }
        val completedAt = if (ids.size >= totalLessonsInStage && current.quizScore >= 0) {
            current.completedAt ?: System.currentTimeMillis()
        } else {
            current.completedAt
        }
        dao.upsertStageProgress(
            current.copy(
                completedLessonIds = ids.joinToString(","),
                completedAt = completedAt,
            )
        )
        enqueueSyncEvent("stage_progress", "stage_$stageNumber", "UPSERT", ids.joinToString(","))
    }

    suspend fun saveQuizResult(stageNumber: Int, score: Int, total: Int) {
        val current = dao.getStageProgressOnce(stageNumber) ?: StageProgressEntity(stageNumber)
        val bestScore = maxOf(current.quizScore, score)
        dao.upsertStageProgress(
            current.copy(
                quizScore = bestScore,
                quizTotal = total,
                completedAt = System.currentTimeMillis(),
            )
        )
        enqueueSyncEvent("stage_progress", "stage_${stageNumber}_quiz", "UPSERT", "$bestScore/$total")
    }

    suspend fun saveReflection(stageNumber: Int, text: String) {
        val current = dao.getStageProgressOnce(stageNumber) ?: StageProgressEntity(stageNumber)
        dao.upsertStageProgress(current.copy(reflectionNotes = text))
        enqueueSyncEvent("stage_progress", "stage_${stageNumber}_reflection", "UPSERT", text.take(120))
    }

    suspend fun addReminder(title: String, timeLabel: String, dayGroup: String, category: String) {
        dao.upsertReminder(
            ReminderEntity(
                title = title.trim(),
                timeLabel = timeLabel.trim(),
                dayGroup = dayGroup,
                category = category,
            )
        )
    }

    suspend fun toggleReminderDone(reminder: ReminderEntity) {
        dao.upsertReminder(reminder.copy(isDone = !reminder.isDone))
    }

    suspend fun deleteReminder(id: Int) = dao.deleteReminder(id)

    suspend fun toggleSurahCompleted(surahNumber: Int, currentlyCompleted: Boolean) {
        dao.upsertQuranProgress(
            QuranProgressEntity(
                surahNumber = surahNumber,
                isCompleted = !currentlyCompleted,
                lastReadAt = System.currentTimeMillis(),
            )
        )
        enqueueSyncEvent("quran_progress", "surah_$surahNumber", "UPSERT", "${!currentlyCompleted}")
    }

    suspend fun addStudyTask(title: String, dayLabel: String, minutes: Int) {
        dao.upsertStudyTask(
            StudyTaskEntity(
                title = title.trim(),
                dayLabel = dayLabel,
                minutes = minutes.coerceIn(5, 240),
            )
        )
    }

    suspend fun toggleStudyTaskDone(task: StudyTaskEntity) {
        dao.upsertStudyTask(task.copy(isCompleted = !task.isCompleted))
    }

    suspend fun deleteStudyTask(id: Int) = dao.deleteStudyTask(id)

    suspend fun resetAllLocalData() {
        dao.clearBookmarks()
        dao.clearNotes()
        dao.clearStageProgress()
        dao.clearReminders()
        dao.clearQuranProgress()
        dao.clearStudyTasks()
        dao.clearSyncQueue()
        dao.clearChatMessages()
        preferences.clearAll()
    }
}
