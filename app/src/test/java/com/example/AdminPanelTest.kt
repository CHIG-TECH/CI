package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.admin.AdminBundleSerializer
import com.example.admin.AdminSecurity
import com.example.data.local.CoapDatabase
import com.example.data.local.LocalPreferences
import com.example.data.model.AccountStatus
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminRole
import com.example.data.model.ContentDomain
import com.example.data.model.PublishStatus
import com.example.data.repository.AdminRepository
import com.example.data.repository.CoapRepository
import com.example.offline.DownloadStorageManager
import com.example.ui.viewmodel.AdminViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36]) // Keep pinned to 36; Robolectric 4.16.1 does not support API 37
class AdminPanelTest {

    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var db: CoapDatabase
    private lateinit var storageManager: DownloadStorageManager
    private lateinit var adminRepo: AdminRepository
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "coap_admin_test_${System.nanoTime()}").apply { mkdirs() }
        db = Room.inMemoryDatabaseBuilder(context, CoapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        storageManager = DownloadStorageManager(tempDir)
        adminRepo = AdminRepository(dao = db.coapDao(), storageManager = storageManager)
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
        Dispatchers.resetMain()
    }

    @Test
    fun `migration 2 to 3 preserves all existing learner records and creates admin tables`() = runTest {
        val dbFile = File(context.cacheDir, "mig_2_3_${System.nanoTime()}.db")
        try {
            val v2 = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
            v2.execSQL("CREATE TABLE bookmarks (id TEXT NOT NULL PRIMARY KEY, type TEXT NOT NULL, title TEXT NOT NULL, subtitle TEXT NOT NULL, targetId TEXT NOT NULL, savedAt INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, content TEXT NOT NULL, category TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE stage_progress (stageNumber INTEGER NOT NULL PRIMARY KEY, completedLessonIds TEXT NOT NULL, quizScore INTEGER NOT NULL, quizTotal INTEGER NOT NULL, reflectionNotes TEXT NOT NULL, completedAt INTEGER)")
            v2.execSQL("CREATE TABLE reminders (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, timeLabel TEXT NOT NULL, dayGroup TEXT NOT NULL, category TEXT NOT NULL, isDone INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE quran_progress (surahNumber INTEGER NOT NULL PRIMARY KEY, isCompleted INTEGER NOT NULL, lastReadAt INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE study_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, dayLabel TEXT NOT NULL, minutes INTEGER NOT NULL, isCompleted INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE downloads (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, category TEXT NOT NULL, language TEXT NOT NULL, description TEXT NOT NULL, sourceEdition TEXT NOT NULL, remoteUrl TEXT NOT NULL, fileName TEXT NOT NULL, localPath TEXT, isBundled INTEGER NOT NULL, status TEXT NOT NULL, downloadedBytes INTEGER NOT NULL, totalBytes INTEGER NOT NULL, retryCount INTEGER NOT NULL, errorMessage TEXT, checksumSha256 TEXT, updatedAt INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE sync_queue (id TEXT NOT NULL PRIMARY KEY, entityType TEXT NOT NULL, entityId TEXT NOT NULL, operation TEXT NOT NULL, payloadJson TEXT NOT NULL, status TEXT NOT NULL, retryCount INTEGER NOT NULL, maxRetries INTEGER NOT NULL, lastError TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
            v2.execSQL("CREATE TABLE chat_messages (id TEXT NOT NULL PRIMARY KEY, isUser INTEGER NOT NULL, text TEXT NOT NULL, languageCode TEXT NOT NULL, isAiGenerated INTEGER NOT NULL, isOfflineFallback INTEGER NOT NULL, timestamp INTEGER NOT NULL)")

            // Seed v2 data
            v2.execSQL("INSERT INTO bookmarks VALUES ('bm_v2', 'atawhid', 'Tawheed', 'Stage 2', '2', 1700000000000)")
            v2.execSQL("INSERT INTO notes (title, content, category, updatedAt) VALUES ('Reflection', 'Keep sincerity', 'Study', 1700000001000)")
            v2.execSQL("INSERT INTO stage_progress VALUES (1, 's1_l1', 3, 3, 'Done', 1700000002000)")
            v2.execSQL("INSERT INTO downloads VALUES ('dl_1', 'Starter Pack', 'Guide', 'EN', 'Desc', 'COAP', '', 'starter.txt', '/tmp/s.txt', 1, 'COMPLETED', 120, 120, 0, NULL, 'abc', 1700000003000)")
            v2.execSQL("INSERT INTO chat_messages VALUES ('chat_1', 1, 'What is Islam?', 'en', 0, 0, 1700000004000)")
            v2.version = 2
            v2.close()

            val migrated = Room.databaseBuilder(context, CoapDatabase::class.java, dbFile.absolutePath)
                .openHelperFactory(FrameworkSQLiteOpenHelperFactory())
                .addMigrations(CoapDatabase.MIGRATION_2_3, CoapDatabase.MIGRATION_3_4)
                .allowMainThreadQueries()
                .build()

            try {
                assertEquals(1, migrated.coapDao().getBookmarks().first().size)
                assertEquals(1, migrated.coapDao().getNotes().first().size)
                assertEquals(1, migrated.coapDao().getStageProgress().first().size)
                assertEquals(1, migrated.coapDao().getDownloads().first().size)
                assertEquals(1, migrated.coapDao().getChatMessagesOnce().size)

                // New v3 tables operate normally
                val repo = AdminRepository(migrated.coapDao(), storageManager)
                repo.ensureSeeded()
                assertTrue(migrated.coapDao().getAdminSettingsOnce().isNotEmpty())
                assertTrue(migrated.coapDao().getAdminContentOnce().isNotEmpty())
                assertFalse(repo.hasSuperAdmin())
            } finally {
                migrated.close()
            }
        } finally {
            dbFile.delete()
        }
    }

    @Test
    fun `security helpers hash with salt normalize recovery codes and block unsafe urls`() {
        val salt1 = AdminSecurity.generateSalt()
        val salt2 = AdminSecurity.generateSalt()
        assertNotEquals(salt1, salt2)

        val hash1 = AdminSecurity.hashSecret("StrongPass!2027", salt1)
        assertNotEquals("StrongPass!2027", hash1)
        assertTrue(AdminSecurity.verifySecret("StrongPass!2027", salt1, hash1))
        assertFalse(AdminSecurity.verifySecret("WrongPass!2027", salt1, hash1))
        assertFalse(AdminSecurity.verifySecret("StrongPass!2027", salt2, hash1))

        val code = AdminSecurity.generateRecoveryCode()
        val codeHash = AdminSecurity.hashRecoveryCode(code)
        assertTrue(AdminSecurity.verifyRecoveryCode(code.lowercase().replace("-", " - "), codeHash))
        assertFalse(AdminSecurity.verifyRecoveryCode("COAP-0000-0000-0000", codeHash))

        assertTrue(AdminSecurity.isSafeExternalUrl(""))
        assertTrue(AdminSecurity.isSafeExternalUrl("https://www.youtube.com/@coapdaawatulrusul"))
        assertTrue(AdminSecurity.isSafeExternalUrl("http://localhost:8080/bundle.json"))
        assertFalse(AdminSecurity.isSafeExternalUrl("javascript:alert(1)"))
        assertFalse(AdminSecurity.isSafeExternalUrl("data:text/html,<script>x</script>"))
        assertFalse(AdminSecurity.isSafeExternalUrl("file:///etc/passwd"))
        assertFalse(AdminSecurity.isSafeExternalUrl("content://com.example/secret"))
    }

    @Test
    fun `auth recovery rbac workflow and last super admin protection work end to end`() = runTest {
        adminRepo.ensureSeeded()
        assertFalse(adminRepo.hasSuperAdmin())

        val claim = adminRepo.claimInitialSuperAdmin(
            fullName = "Lead Admin",
            email = "lead@coap.example",
            passphrase = "CorrectHorse!1",
        ).getOrThrow()
        assertTrue(adminRepo.hasSuperAdmin())

        // Second claim must fail permanently
        assertTrue(
            adminRepo.claimInitialSuperAdmin("Attacker", "evil@coap.example", "BadPass123!").isFailure
        )

        // Wrong passphrase denied & audited
        assertTrue(adminRepo.signIn("lead@coap.example", "WrongPass!").isFailure)
        assertTrue(db.coapDao().getAuditLogsOnce().any { it.action == "DENIED" })

        // Valid sign-in succeeds
        val superSession = adminRepo.signIn("lead@coap.example", "CorrectHorse!1").getOrThrow()
        assertEquals(AdminRole.SUPER_ADMIN, superSession.role)

        // Cannot delete or demote the last active Super Admin
        assertTrue(adminRepo.deleteUser(superSession, superSession.userId).isFailure)
        assertTrue(
            adminRepo.saveUser(
                actor = superSession,
                existingId = superSession.userId,
                fullName = "Lead Admin",
                email = "lead@coap.example",
                role = AdminRole.ADMIN,
                status = AccountStatus.ACTIVE,
                department = "Exec",
                notes = "",
                newPassphrase = null,
            ).isFailure
        )

        // Recovery rotates recovery code and resets passphrase
        val nextRecovery = adminRepo.recoverAccount(
            email = "lead@coap.example",
            recoveryCode = claim.recoveryCodePlainOnce,
            newPassphrase = "RotatedPass!2",
        ).getOrThrow()
        assertNotEquals(claim.recoveryCodePlainOnce, nextRecovery)
        assertTrue(adminRepo.signIn("lead@coap.example", "CorrectHorse!1").isFailure)
        assertTrue(adminRepo.signIn("lead@coap.example", "RotatedPass!2").isSuccess)

        // Create Editor, Reviewer, Suspended user, and Standard Learner
        adminRepo.saveUser(
            superSession, null, "Editor One", "editor@coap.example",
            AdminRole.CONTENT_EDITOR, AccountStatus.ACTIVE, "Editorial", "", "EditorPass!1",
        ).getOrThrow()
        adminRepo.saveUser(
            superSession, null, "Reviewer One", "reviewer@coap.example",
            AdminRole.REVIEWER, AccountStatus.ACTIVE, "Review", "", "ReviewPass!1",
        ).getOrThrow()
        adminRepo.saveUser(
            superSession, null, "Suspended User", "paused@coap.example",
            AdminRole.ADMIN, AccountStatus.SUSPENDED, "Ops", "", "PausedPass!1",
        ).getOrThrow()
        adminRepo.saveUser(
            superSession, null, "Learner", "learner@coap.example",
            AdminRole.USER, AccountStatus.ACTIVE, "Community", "", null,
        ).getOrThrow()

        // Suspended user is still blocked
        assertTrue(adminRepo.signIn("paused@coap.example", "PausedPass!1").isFailure)

        // Anyone can self-register a personal account (strictly assigned USER role)
        val selfReg = adminRepo.registerPublicAccount(
            fullName = "New Learner",
            email = "newlearner@coap.example",
            passphrase = "LearnerPass!1",
        ).getOrThrow()
        assertEquals(AdminRole.USER, selfReg.session.role)
        assertTrue(
            adminRepo.registerPublicAccount("Dup", "newlearner@coap.example", "AnotherPass!1").isFailure
        )

        // Learner can sign in and update own profile (without escalating role)
        val learnerSession = adminRepo.signIn("newlearner@coap.example", "LearnerPass!1").getOrThrow()
        val updatedLearner = adminRepo.updateOwnProfile(
            learnerSession,
            fullName = "Updated Learner",
            department = "Youth Group",
            notes = "Studying ATAW-HID",
        ).getOrThrow()
        assertEquals("Updated Learner", updatedLearner.fullName)
        assertEquals(AdminRole.USER, updatedLearner.role)

        // Learner is still strictly blocked from admin operations
        assertTrue(
            adminRepo.saveContent(
                learnerSession,
                AdminContentEntity(
                    id = "unauth_1",
                    domain = ContentDomain.ARTICLE.key,
                    title = "Unauthorized",
                ),
            ).isFailure
        )
        assertTrue(
            adminRepo.updateSetting(learnerSession, "org.motto", "HACKED").isFailure
        )

        val editor = adminRepo.signIn("editor@coap.example", "EditorPass!1").getOrThrow()
        val reviewer = adminRepo.signIn("reviewer@coap.example", "ReviewPass!1").getOrThrow()

        // Editor attempting to publish directly is downgraded to IN_REVIEW
        val saved = adminRepo.saveContent(
            editor,
            AdminContentEntity(
                id = "art_test_1",
                domain = ContentDomain.ARTICLE.key,
                title = "Understanding Sincerity",
                body = "Ikhlas means purifying intention solely for Allah.",
                sourceEdition = "COAP Editorial Verified",
                status = PublishStatus.PUBLISHED.key,
                isOfflineApproved = true,
            ),
        ).getOrThrow()
        assertEquals(PublishStatus.IN_REVIEW.key, saved.status)

        // Editor cannot approve or publish directly
        assertTrue(
            adminRepo.transitionContentStatus(editor, "art_test_1", PublishStatus.PUBLISHED).isFailure
        )

        // Reviewer can approve, schedule, publish, and archive
        adminRepo.transitionContentStatus(reviewer, "art_test_1", PublishStatus.APPROVED).getOrThrow()
        adminRepo.transitionContentStatus(
            reviewer, "art_test_1", PublishStatus.SCHEDULED, System.currentTimeMillis() + 86_400_000L
        ).getOrThrow()
        adminRepo.transitionContentStatus(reviewer, "art_test_1", PublishStatus.PUBLISHED).getOrThrow()

        // Publishing offline-approved article materializes a local readable file & download row
        val materialized = db.coapDao().getDownloadById("cms_art_test_1")
        assertNotNull(materialized)
        assertTrue(File(materialized!!.localPath!!).exists())
        assertTrue(storageManager.readTextSafe(materialized.localPath)!!.contains("Ikhlas"))

        adminRepo.transitionContentStatus(reviewer, "art_test_1", PublishStatus.ARCHIVED).getOrThrow()
        assertEquals(PublishStatus.ARCHIVED.key, db.coapDao().getAdminContentById("art_test_1")?.status)
    }

    @Test
    fun `bundle serializer strips secrets validates schema and round trips safely`() = runTest {
        adminRepo.ensureSeeded()
        val session = adminRepo.claimInitialSuperAdmin(
            "Bundle Owner", "owner@coap.example", "BundlePass!1"
        ).getOrThrow().session

        val json = adminRepo.exportBackupBundle(session).getOrThrow()
        assertFalse(json.contains("passwordHash"))
        assertFalse(json.contains("passwordSalt"))
        assertFalse(json.contains("recoveryCodeHash"))

        val root = JSONObject(json)
        assertEquals(AdminBundleSerializer.SCHEMA_VERSION, root.getString("schema"))

        // Reject wrong schema
        assertTrue(AdminBundleSerializer.parseBundle("""{"schema":"bad-schema","data":{}}""").isFailure)

        // Reject unsafe URL in content
        val badUrlBundle = """{"schema":"coap-ecosystem-bundle-v1","data":{"content":[{"id":"x","title":"Bad","mediaUrl":"javascript:alert(1)"}]}}"""
        assertTrue(AdminBundleSerializer.parseBundle(badUrlBundle).isFailure)

        // Round-trip import preserves content and settings
        val summary = adminRepo.importBackupBundle(session, json).getOrThrow()
        assertTrue(summary.contains("Imported"))
    }

    @Test
    fun `admin viewmodel computes live dashboard stats directly from room records`() = runTest {
        adminRepo.ensureSeeded()
        val coapRepo = CoapRepository(
            dao = db.coapDao(),
            preferences = LocalPreferences(context),
            storageManager = storageManager,
            appContext = null,
        )
        val vm = AdminViewModel(adminRepo, coapRepo)
        val vmStore = androidx.lifecycle.ViewModelStore()
        vmStore.put("admin_test", vm)
        val collector = launch { vm.dashboardStats.collect {} }
        advanceUntilIdle()

        var waitedMs = 0L
        while (vm.dashboardStats.value.totalContent == 0 && waitedMs < 2_000L) {
            advanceUntilIdle()
            if (vm.dashboardStats.value.totalContent > 0) break
            Thread.sleep(25L)
            waitedMs += 25L
        }

        val stats = vm.dashboardStats.value
        collector.cancel()
        vmStore.clear()
        advanceUntilIdle()
        assertEquals(db.coapDao().getAdminContentOnce().size, stats.totalContent)
        assertTrue(stats.publishedCount > 0)
        assertTrue(stats.offlineApprovedCount > 0)
    }
}
