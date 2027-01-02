package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CoapDatabase
import com.example.data.local.LocalPreferences
import com.example.data.model.AdminRole
import com.example.data.model.AppLanguage
import com.example.data.model.stringsFromI18n
import com.example.data.repository.AdminRepository
import com.example.data.repository.AdminSession
import com.example.i18n.I18nSettingKeys
import com.example.i18n.I18nState
import com.example.i18n.TranslationRegistry
import com.example.offline.DownloadStorageManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultilingualSystemTest {
    private lateinit var context: Context
    private lateinit var db: CoapDatabase
    private lateinit var adminRepo: AdminRepository
    private lateinit var storage: DownloadStorageManager

    private val superAdmin = AdminSession("sa_1", "Super Admin", "owner@coap.org", AdminRole.SUPER_ADMIN)
    private val learner = AdminSession("u_1", "Learner User", "learner@coap.org", AdminRole.USER)

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, CoapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        storage = DownloadStorageManager(context)
        adminRepo = AdminRepository(db.coapDao(), storage)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun allTenBuiltInLanguagesExistWithCoreKeysAndCorrectRtlFlags() {
        assertEquals(10, AppLanguage.entries.size)
        val expectedCodes = setOf("en", "ny", "ar", "fr", "pt", "sw", "ha", "ur", "id", "tr")
        assertEquals(expectedCodes, AppLanguage.entries.map { it.code }.toSet())

        val rtlCodes = AppLanguage.entries.filter { it.isRtl }.map { it.code }.toSet()
        assertEquals(setOf("ar", "ur"), rtlCodes)

        AppLanguage.entries.forEach { lang ->
            val pack = TranslationRegistry.builtIn(lang.code)
            assertTrue("Missing pack for ${lang.code}", pack.isNotEmpty())
            assertFalse("nav.home blank for ${lang.code}", pack["nav.home"].isNullOrBlank())
            assertFalse("nav.login blank for ${lang.code}", pack["nav.login"].isNullOrBlank())
            assertFalse("auth.sign_in_btn blank for ${lang.code}", pack["auth.sign_in_btn"].isNullOrBlank())
            val state = I18nState(activeCode = lang.code)
            val strings = stringsFromI18n(state)
            assertTrue("navHome blank for ${lang.code}", strings.navHome.isNotBlank())
            assertEquals("RTL mismatch for ${lang.code}", lang.isRtl, state.isRtl)
        }
    }

    @Test
    fun fallbackChainPrefersActiveOverrideThenBuiltInThenEnglishOverrideThenEnglishThenKey() {
        val state = I18nState(
            activeCode = "yo",
            overrides = mapOf(
                "yo" to mapOf("nav.home" to "Ile"),
                "en" to mapOf("nav.login" to "Sign In Custom"),
            ),
        )
        assertEquals("Ile", state.t("nav.home")) // override[active]
        assertEquals("Sign In Custom", state.t("nav.login")) // override[en]
        assertEquals("Settings", state.t("nav.settings")) // builtIn[en]
        assertEquals("missing.custom.key", state.t("missing.custom.key")) // key fallback

        val swState = I18nState(activeCode = "sw")
        assertEquals("Nyumbani", swState.t("nav.home")) // builtIn[active]
    }

    @Test
    fun adminLanguageCrudAndRbacEnforcementAndCompleteness() = runBlocking {
        adminRepo.ensureSeeded()

        // Non-admin must be denied
        val denied = adminRepo.addCustomLanguage(learner, "yo", "Yoruba", "Yorùbá", false)
        assertTrue(denied.isFailure)

        // Super Admin adds custom language
        val added = adminRepo.addCustomLanguage(superAdmin, "yo", "Yoruba", "Yorùbá", false)
        assertTrue(added.isSuccess)

        // Cannot remove built-in language
        assertTrue(adminRepo.removeCustomLanguage(superAdmin, "en").isFailure)

        // Publish override for custom language and verify completeness rises
        assertTrue(adminRepo.publishTranslationOverride(superAdmin, "yo", "nav.home", "Ile").isSuccess)
        assertTrue(adminRepo.publishTranslationOverride(superAdmin, "yo", "nav.login", "Wọle").isSuccess)

        val settings = db.coapDao().getAdminSettingsOnce()
        val state = I18nSettingKeys.buildState("yo", settings)
        assertTrue(state.languages.any { it.code == "yo" && !it.isBuiltIn })
        assertEquals("Ile", state.t("nav.home"))
        assertEquals("Wọle", state.t("nav.login"))
        assertTrue(state.completenessPercent("yo") in 1..99)
        assertTrue(state.isOverridden("yo", "nav.home"))
        assertTrue(state.isUntranslated("yo", "nav.settings"))

        // Set default to custom language -> cannot delete while default
        assertTrue(adminRepo.setDefaultLanguage(superAdmin, "yo").isSuccess)
        assertTrue(adminRepo.removeCustomLanguage(superAdmin, "yo").isFailure)

        // Switch default back to Arabic -> can delete custom language
        assertTrue(adminRepo.setDefaultLanguage(superAdmin, "ar").isSuccess)
        assertTrue(adminRepo.removeCustomLanguage(superAdmin, "yo").isSuccess)

        val afterDelete = I18nSettingKeys.buildState("missing", db.coapDao().getAdminSettingsOnce())
        assertEquals("ar", afterDelete.defaultCode)
        assertEquals("ar", afterDelete.activeCode)
        assertTrue(afterDelete.isRtl)
    }

    @Test
    fun ecosystemBundleRoundTripPreservesCustomLanguagesAndOverrides() = runBlocking {
        adminRepo.ensureSeeded()
        adminRepo.addCustomLanguage(superAdmin, "so", "Somali", "Soomaali", false).getOrThrow()
        adminRepo.publishTranslationOverride(superAdmin, "so", "nav.home", "Guriga").getOrThrow()
        adminRepo.setDefaultLanguage(superAdmin, "fr").getOrThrow()

        val exportedJson = adminRepo.exportBackupBundle(superAdmin).getOrThrow()

        // Fresh DB simulates another device importing the bundle
        val otherDb = Room.inMemoryDatabaseBuilder(context, CoapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val otherRepo = AdminRepository(otherDb.coapDao(), storage)
            otherRepo.ensureSeeded()
            assertTrue(otherRepo.importBackupBundle(superAdmin, exportedJson).isSuccess)
            val importedState = I18nSettingKeys.buildState("so", otherDb.coapDao().getAdminSettingsOnce())
            assertEquals("fr", importedState.defaultCode)
            assertEquals("so", importedState.activeCode)
            assertEquals("Guriga", importedState.t("nav.home"))
        } finally {
            otherDb.close()
        }
    }

    @Test
    fun localPreferencesPersistCustomLanguageCodeWithoutClearingTheme() = runBlocking {
        val prefs = LocalPreferences(context)
        prefs.setFontScale(1.15f)
        prefs.setLanguageCode("so")

        val snapshot = prefs.preferences.first()
        assertEquals("so", snapshot.languageCode)
        assertEquals(1.15f, snapshot.fontScale, 0.01f)
    }
}
