package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CoapDatabase
import com.example.data.local.LocalPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.HadithAndEcosystemCatalog
import com.example.data.model.ModulesCatalog
import com.example.data.model.QuranCatalog
import com.example.data.repository.AdminRepository
import com.example.i18n.TranslationRegistry
import com.example.offline.DownloadStorageManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UltimateEcosystemTest {

    private lateinit var context: Context
    private lateinit var tempDir: File
    private lateinit var db: CoapDatabase
    private lateinit var adminRepo: AdminRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "coap_ultimate_test_${System.nanoTime()}").apply { mkdirs() }
        db = Room.inMemoryDatabaseBuilder(context, CoapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        adminRepo = AdminRepository(db.coapDao(), DownloadStorageManager(tempDir))
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
    }

    @Test
    fun `quran catalog has all 114 surahs summing to 6236 ayahs`() {
        val surahs = QuranCatalog.allSurahs
        assertEquals(114, surahs.size)
        assertEquals((1..114).toList(), surahs.map { it.number })
        assertEquals(QuranCatalog.TOTAL_AYAHS, surahs.sumOf { it.ayahCount })
        assertTrue(surahs.all { it.arabicName.isNotBlank() && it.name.isNotBlank() && it.juzStart in 1..30 })
        assertTrue(QuranCatalog.dailyAyat.all { it.reference.isNotBlank() && it.arabic.isNotBlank() })
    }

    @Test
    fun `hadith catalog covers all 6 canonical collections with verified references`() {
        val collections = HadithAndEcosystemCatalog.sixCanonicalCollections
        assertEquals(6, collections.size)
        val colIds = collections.map { it.id }.toSet()
        assertEquals(
            setOf("bukhari", "muslim", "abudawud", "tirmidhi", "nasai", "ibnmajah"),
            colIds,
        )
        val hadiths = HadithAndEcosystemCatalog.verifiedHadiths
        assertTrue(hadiths.isNotEmpty())
        assertTrue(hadiths.all {
            it.collectionId in colIds &&
                it.reference.isNotBlank() &&
                it.grade.isNotBlank() &&
                it.arabicText.isNotBlank() &&
                it.englishText.isNotBlank()
        })
    }

    @Test
    fun `modules catalog has 13 modules and zero grs entries`() {
        assertEquals(13, ModulesCatalog.modules.size)
        assertTrue(ModulesCatalog.modules.none { it.id.equals("grs", ignoreCase = true) })
        assertTrue(ModulesCatalog.modules.none { it.title.contains("GRS", ignoreCase = false) })
    }

    @Test
    fun `deleteOwnAccount validates passphrase and protects last super admin`() = runTest {
        val superResult = adminRepo.claimInitialSuperAdmin("Founder Admin", "founder@coap.org", "SuperPass#123").getOrThrow()

        // Wrong passphrase denied
        val wrongPass = adminRepo.deleteOwnAccount(superResult.session, "WrongPass#999")
        assertTrue(wrongPass.isFailure)

        // Last active Super Admin protected even with correct passphrase
        val blockedLastSuper = adminRepo.deleteOwnAccount(superResult.session, "SuperPass#123")
        assertTrue(blockedLastSuper.isFailure)

        // Standard learner can self-delete with correct passphrase
        val learnerResult = adminRepo.registerPublicAccount("Amina Learner", "amina@coap.org", "LearnerPass#1").getOrThrow()
        assertTrue(adminRepo.deleteOwnAccount(learnerResult.session, "Wrong").isFailure)
        assertTrue(adminRepo.deleteOwnAccount(learnerResult.session, "LearnerPass#1").isSuccess)

        val remainingUsers = db.coapDao().getAdminUsersOnce()
        assertEquals(1, remainingUsers.size)
        assertEquals("founder@coap.org", remainingUsers.first().email)

        val auditActions = db.coapDao().getAuditLogsOnce().map { it.action }
        assertTrue("DENIED" in auditActions)
        assertTrue("DELETE" in auditActions)
    }

    @Test
    fun `all 10 built-in languages have full key parity including ultimate edition keys`() {
        val enKeys = TranslationRegistry.allKeys.toSet()
        assertTrue("nav.hadith" in enKeys)
        assertTrue("nav.events" in enKeys)
        assertTrue("nav.privacy_terms" in enKeys)
        assertTrue("account.delete_account" in enKeys)

        AppLanguage.entries.forEach { lang ->
            val pack = TranslationRegistry.builtIn(lang.code)
            val missing = enKeys - pack.keys
            assertTrue("Language ${lang.code} missing keys: $missing", missing.isEmpty())
            assertFalse("Language ${lang.code} has blank values", pack.values.any { it.isBlank() })
        }
    }

    @Test
    fun `dashboard personalization and quran reader preferences persist`() = runTest {
        val prefs = LocalPreferences(context)
        prefs.clearAll()

        prefs.setDashboardWidgetVisibility(showDailyVerse = false, showEventsWidget = false)
        prefs.setArabicFontScale(1.35f)
        prefs.setQuranReadingTheme("sepia")
        prefs.setPrayerCalcMethod("Umm al-Qura (Makkah)")
        prefs.setTimezoneLabel("Asia/Riyadh (AST, UTC+3)")

        val state = prefs.preferences.first()
        assertFalse(state.showDailyVerse)
        assertTrue(state.showDailyHadith)
        assertFalse(state.showEventsWidget)
        assertEquals(1.35f, state.arabicFontScale, 0.01f)
        assertEquals("sepia", state.quranReadingTheme)
        assertEquals("Umm al-Qura (Makkah)", state.prayerCalcMethod)
        assertEquals("Asia/Riyadh (AST, UTC+3)", state.timezoneLabel)
    }
}
