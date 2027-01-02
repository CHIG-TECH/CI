package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CoapAiService
import com.example.data.local.CoapDatabase
import com.example.data.local.LocalPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.BookmarkEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.NetworkStatus
import com.example.data.model.StarterContentCatalog
import com.example.data.model.SyncStatus
import com.example.data.model.stringsFor
import com.example.data.repository.CoapRepository
import com.example.offline.ConnectivityProvider
import com.example.offline.DownloadStorageManager
import com.example.ui.navigation.CoapOverlayScreen
import com.example.ui.navigation.CoapTab
import com.example.ui.viewmodel.AiChatUiStatus
import com.example.ui.viewmodel.CoapAiViewModel
import com.example.ui.viewmodel.CoapMainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private class FakeConnectivityProvider(initialOnline: Boolean = true) : ConnectivityProvider {
    private val _status = MutableStateFlow(
        NetworkStatus(
            isOnline = initialOnline,
            isWifi = initialOnline,
            isMetered = false,
            transportLabel = if (initialOnline) "Wi-Fi" else "Offline",
        )
    )
    override val networkStatus: StateFlow<NetworkStatus> = _status.asStateFlow()

    override fun refreshNow(): NetworkStatus = _status.value

    fun setOnline(online: Boolean, transport: String = if (online) "Wi-Fi" else "Offline") {
        _status.value = NetworkStatus(
            isOnline = online,
            isWifi = online && transport == "Wi-Fi",
            isMetered = online && transport == "Mobile Data",
            transportLabel = transport,
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Keep pinned to 36; Robolectric 4.16.1 does not support API 37
class CoapOfflineFirstTest {

    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var db: CoapDatabase
    private lateinit var storageManager: DownloadStorageManager
    private lateinit var preferences: LocalPreferences
    private lateinit var repository: CoapRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "coap_test_${System.nanoTime()}").apply { mkdirs() }
        db = Room.inMemoryDatabaseBuilder(context, CoapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        storageManager = DownloadStorageManager(tempDir)
        preferences = LocalPreferences(context)
        repository = CoapRepository(
            dao = db.coapDao(),
            preferences = preferences,
            storageManager = storageManager,
            appContext = null,
        )
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    @Test
    fun `migration 1 to 2 preserves existing user records and adds offline tables`() = runTest {
        val dbFile = File(context.cacheDir, "migration_test_${System.nanoTime()}.db")
        try {
            // Create a genuine v1 SQLite schema matching CoapDatabase v1
            val v1Db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            v1Db.execSQL(
                "CREATE TABLE bookmarks (id TEXT NOT NULL PRIMARY KEY, type TEXT NOT NULL, title TEXT NOT NULL, subtitle TEXT NOT NULL, targetId TEXT NOT NULL, savedAt INTEGER NOT NULL)"
            )
            v1Db.execSQL(
                "CREATE TABLE notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, category TEXT NOT NULL, updatedAt INTEGER NOT NULL)"
            )
            v1Db.execSQL(
                "CREATE TABLE stage_progress (stageNumber INTEGER NOT NULL PRIMARY KEY, completedLessonIds TEXT NOT NULL, quizScore INTEGER NOT NULL, quizTotal INTEGER NOT NULL, reflectionNotes TEXT NOT NULL, completedAt INTEGER)"
            )
            v1Db.execSQL(
                "CREATE TABLE reminders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, timeLabel TEXT NOT NULL, dayGroup TEXT NOT NULL, category TEXT NOT NULL, isDone INTEGER NOT NULL)"
            )
            v1Db.execSQL(
                "CREATE TABLE quran_progress (surahNumber INTEGER NOT NULL PRIMARY KEY, isCompleted INTEGER NOT NULL, lastReadAt INTEGER NOT NULL)"
            )
            v1Db.execSQL(
                "CREATE TABLE study_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, dayLabel TEXT NOT NULL, minutes INTEGER NOT NULL, isCompleted INTEGER NOT NULL)"
            )
            // Seed v1 user records
            v1Db.execSQL(
                "INSERT INTO bookmarks VALUES ('bm_1', 'atawhid', 'Tawheed Basics', 'Stage 2', '2', 1700000000000)"
            )
            v1Db.execSQL(
                "INSERT INTO notes (title, content, category, updatedAt) VALUES ('My Reflection', 'Allāh is One.', 'ATAWHID', 1700000001000)"
            )
            v1Db.execSQL(
                "INSERT INTO stage_progress VALUES (1, 's1_l1,s1_l2', 3, 3, 'Grateful for guidance', 1700000002000)"
            )
            v1Db.version = 1
            v1Db.close()

            // Re-open with Room v4 and apply chained migrations MIGRATION_1_2 -> MIGRATION_2_3 -> MIGRATION_3_4
            val migrated = Room.databaseBuilder(context, CoapDatabase::class.java, dbFile.absolutePath)
                .openHelperFactory(FrameworkSQLiteOpenHelperFactory())
                .addMigrations(CoapDatabase.MIGRATION_1_2, CoapDatabase.MIGRATION_2_3, CoapDatabase.MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()

            try {
                val bookmarks = migrated.coapDao().getBookmarks().first()
                assertEquals(1, bookmarks.size)
                assertEquals("Tawheed Basics", bookmarks.first().title)

                val notes = migrated.coapDao().getNotes().first()
                assertEquals(1, notes.size)
                assertEquals("My Reflection", notes.first().title)

                val progress = migrated.coapDao().getStageProgress().first()
                assertEquals(1, progress.size)
                assertEquals(3, progress.first().quizScore)

                // Verify new v2 tables exist and work cleanly
                migrated.coapDao().upsertChatMessage(
                    ChatMessageEntity(
                        id = "msg_mig_1",
                        isUser = true,
                        text = "What is Tawheed?",
                        languageCode = "en",
                        isAiGenerated = false,
                    )
                )
                assertEquals(1, migrated.coapDao().getChatMessagesOnce().size)
                assertTrue(migrated.coapDao().getDownloads().first().isEmpty())
                assertTrue(migrated.coapDao().getSyncQueue().first().isEmpty())
            } finally {
                migrated.close()
            }
        } finally {
            dbFile.delete()
        }
    }

    @Test
    fun `offline startup seeds starter catalog and materializes core offline packs`() = runTest {
        preferences.setStarterPacksInitialized(false)
        repository.ensureStarterPacksSeeded()

        val downloads = db.coapDao().getDownloads().first()
        assertEquals(StarterContentCatalog.starterPacks.size, downloads.size)

        val atawhidPack = downloads.first { it.id == "pack_atawhid_en" }
        assertEquals(DownloadStatus.COMPLETED, atawhidPack.status)
        assertNotNull(atawhidPack.localPath)
        assertNotNull(atawhidPack.checksumSha256)
        assertTrue(atawhidPack.downloadedBytes > 0L)

        val content = repository.readOfflineResourceText(atawhidPack.localPath)
        assertNotNull(content)
        assertTrue(content!!.contains("ATAW-HID"))

        val duaPack = downloads.first { it.id == "pack_dua_quran_starter" }
        assertEquals(DownloadStatus.COMPLETED, duaPack.status)
        assertNotNull(repository.readOfflineResourceText(duaPack.localPath))
    }

    @Test
    fun `bookmarks notes and learning progress persist offline and enqueue deduplicated sync items`() = runTest {
        val bookmark = BookmarkEntity(
            id = "stage_2",
            type = "atawhid",
            title = "Stage 2: Tawheed",
            subtitle = "Oneness of Allāh",
            targetId = "2",
        )
        repository.toggleBookmark(bookmark, currentlySaved = false)
        repository.saveNote("Lesson Notes", "Practising sincerity daily", "Study")
        repository.toggleLessonComplete(stageNumber = 1, lessonId = "s1_l1", totalLessonsInStage = 3)
        repository.saveQuizResult(stageNumber = 1, score = 2, total = 3)
        repository.saveQuizResult(stageNumber = 1, score = 3, total = 3)
        repository.saveQuizResult(stageNumber = 1, score = 1, total = 3) // Must keep best score (3)

        assertEquals(1, db.coapDao().getBookmarks().first().size)
        assertEquals(1, db.coapDao().getNotes().first().size)
        val stage1 = db.coapDao().getStageProgressOnce(1)
        assertNotNull(stage1)
        assertEquals(3, stage1!!.quizScore)
        assertTrue(stage1.completedLessonIds.contains("s1_l1"))

        val queue = db.coapDao().getSyncQueue().first()
        assertTrue(queue.any { it.id == "bookmark_stage_2" && it.status == SyncStatus.PENDING })
        assertTrue(queue.any { it.id == "stage_progress_stage_1_quiz" })
        // Deduplication ensures only 1 quiz sync item for stage 1
        assertEquals(1, queue.count { it.id == "stage_progress_stage_1_quiz" })
    }

    @Test
    fun `download prevents duplicates rejects incomplete part files and manages storage`() = runTest {
        preferences.setStarterPacksInitialized(false)
        repository.ensureStarterPacksSeeded()

        // Already completed valid file must not be re-downloaded
        val duplicateStarted = repository.downloadResource("pack_atawhid_en", useWorkManager = false)
        assertFalse(duplicateStarted)

        // Incomplete .part file must never be promoted to a complete resource
        val part = storageManager.partFile("incomplete_guide.txt")
        part.writeText("partial bytes")
        assertNull(storageManager.finalizePartFile("incomplete_guide.txt", expectedTotalBytes = 10_000L))
        assertFalse(storageManager.finalFile("incomplete_guide.txt").exists())

        // Empty .part file rejected
        val emptyPart = storageManager.partFile("empty_guide.txt")
        emptyPart.writeText("")
        assertNull(storageManager.finalizePartFile("empty_guide.txt"))

        // Clean temp files removes both .part files
        val removedTemps = repository.cleanTempFiles()
        assertEquals(2, removedTemps)

        // Path traversal outside downloads directory must be blocked
        val outsideFile = File(context.cacheDir, "outside_secret.txt").apply { writeText("nope") }
        try {
            assertNull(storageManager.readTextSafe(outsideFile.absolutePath))
        } finally {
            outsideFile.delete()
        }

        // Delete downloaded pack resets status and frees storage
        val beforeSummary = repository.getStorageSummary()
        assertTrue(beforeSummary.downloadedBytes > 0L)
        repository.deleteDownload("pack_atawhid_en")
        val afterDelete = db.coapDao().getDownloadById("pack_atawhid_en")
        assertEquals(DownloadStatus.AVAILABLE, afterDelete?.status)
        assertNull(afterDelete?.localPath)
        val afterSummary = repository.getStorageSummary()
        assertTrue(afterSummary.downloadedBytes < beforeSummary.downloadedBytes)
    }

    @Test
    fun `sync queue handles failure retries safely and recovers without deleting user records`() = runTest {
        repository.toggleBookmark(
            BookmarkEntity(
                id = "mod_islam",
                type = "module",
                title = "Learn About Islam",
                subtitle = "Module 1",
                targetId = "islam",
            ),
            currentlySaved = false,
        )

        val failedCount = repository.processSyncQueueDirectly(simulateFailure = true)
        assertEquals(0, failedCount)

        val afterFailureQueue = db.coapDao().getSyncQueue().first()
        assertEquals(1, afterFailureQueue.size)
        assertEquals(SyncStatus.FAILED, afterFailureQueue.first().status)
        assertEquals(1, afterFailureQueue.first().retryCount)
        // Crucial: local user data is NEVER deleted on sync failure
        assertEquals(1, db.coapDao().getBookmarks().first().size)

        val recoveredCount = repository.processSyncQueueDirectly(simulateFailure = false)
        assertEquals(1, recoveredCount)
        assertTrue(db.coapDao().getSyncQueue().first().isEmpty())
        assertEquals(1, db.coapDao().getBookmarks().first().size)
    }

    @Test
    fun `connectivity changes update main viewmodel and block fabricated offline AI replies`() = runTest {
        val fakeNet = FakeConnectivityProvider(initialOnline = true)
        val mainVm = CoapMainViewModel(repository, fakeNet)
        advanceUntilIdle()
        assertTrue(mainVm.networkStatus.value.isOnline)

        // Seed a saved local chat message
        repository.saveChatMessage(
            ChatMessageEntity(
                id = "saved_1",
                isUser = true,
                text = "What are the Five Pillars?",
                languageCode = "en",
                isAiGenerated = false,
            )
        )

        // Transition online -> offline
        fakeNet.setOnline(false)
        advanceUntilIdle()
        assertFalse(mainVm.networkStatus.value.isOnline)

        val aiVm = CoapAiViewModel(
            aiService = CoapAiService(),
            repository = repository,
            connectivityProvider = fakeNet,
        )
        // Wait for Room's background query executor to deliver saved local history
        var waitedMs = 0L
        while (aiVm.state.value.messages.isEmpty() && waitedMs < 2_000L) {
            advanceUntilIdle()
            if (aiVm.state.value.messages.isNotEmpty()) break
            Thread.sleep(25L)
            waitedMs += 25L
        }
        // Saved local history remains readable offline
        assertEquals(1, aiVm.state.value.messages.size)

        // Sending a prompt offline must NOT fabricate an AI reply
        aiVm.sendPrompt("Explain Surah Al-Fatihah")
        advanceUntilIdle()
        val status = aiVm.state.value.status
        assertTrue(status is AiChatUiStatus.Error)
        assertTrue((status as AiChatUiStatus.Error).message.contains("offline", ignoreCase = true))
        assertEquals(1, aiVm.state.value.messages.size)

        // Transition offline -> online updates network state cleanly
        fakeNet.setOnline(true, transport = "Mobile Data")
        advanceUntilIdle()
        assertTrue(mainVm.networkStatus.value.isOnline)
        assertEquals("Mobile Data", mainVm.networkStatus.value.transportLabel)
    }

    @Test
    fun `arabic chichewa and english strings support RTL and offline navigation models`() {
        assertTrue(AppLanguage.ARABIC.isRtl)
        assertFalse(AppLanguage.ENGLISH.isRtl)
        assertFalse(AppLanguage.CHICHEWA.isRtl)

        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertTrue("${lang.code} downloadCentreTitle", s.downloadCentreTitle.isNotBlank())
            assertTrue("${lang.code} offlineLabel", s.offlineLabel.isNotBlank())
            assertTrue("${lang.code} onlineLabel", s.onlineLabel.isNotBlank())
            assertTrue("${lang.code} duaQuranTitle", s.duaQuranTitle.isNotBlank())
            assertTrue("${lang.code} aiOfflineTitle", s.aiOfflineTitle.isNotBlank())
        }

        // Verified starter Qur'an & Du'a catalog integrity
        assertEquals(4, StarterContentCatalog.verifiedShortSurahs.size)
        assertTrue(StarterContentCatalog.QURAN_EDITION_DISCLOSURE.contains("Hafs"))
        assertTrue(StarterContentCatalog.dailyDuasAndDhikr.size >= 7)

        // Core offline navigation destinations exist
        assertTrue(CoapTab.entries.contains(CoapTab.HOME))
        assertTrue(CoapTab.entries.contains(CoapTab.ATAWHID))
        assertNotNull(CoapOverlayScreen.Downloads)
        assertNotNull(CoapOverlayScreen.DuaQuran)
        assertEquals("pack_atawhid_en", CoapOverlayScreen.OfflineReader("pack_atawhid_en").downloadId)
    }
}
