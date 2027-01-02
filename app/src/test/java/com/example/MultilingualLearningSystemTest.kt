package com.example

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CoapDatabase
import com.example.data.model.LanguageLearningCatalog
import com.example.data.model.LearningLevel
import com.example.data.model.TranslationProviderConfig
import com.example.data.model.TranslationProviderType
import com.example.i18n.BuiltInLanguages
import com.example.i18n.IslamicGlossaryCatalog
import com.example.i18n.TranslationEngine
import com.example.i18n.TranslationRegistry
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultilingualLearningSystemTest {

    @Test
    fun allFifteenRequiredIslamicGlossaryTermsAreProtectedWithCanonicalArabic() {
        val terms = IslamicGlossaryCatalog.seedTerms(now = 1_000L)
        val expectedKeys = setOf(
            "allah", "tawheed", "quran", "sunnah", "hadith",
            "salah", "zakah", "sawm", "hajj", "dawah",
            "hidayah", "iman", "islam", "muslim", "shahadah",
        )
        assertEquals(15, terms.size)
        assertEquals(expectedKeys, terms.map { it.termKey }.toSet())
        terms.forEach { term ->
            assertTrue("Canonical Arabic missing for ${term.termKey}", term.canonicalArabic.isNotBlank())
            assertTrue("Term ${term.termKey} must be sacred protected", term.isSacredProtected)
            assertTrue("Source verification missing for ${term.termKey}", term.sourceVerification.isNotBlank())
            assertTrue("Chichewa term missing for ${term.termKey}", term.chichewaTerm.isNotBlank())
        }
    }

    @Test
    fun detectSourceLanguageIdentifiesArabicChichewaAndEnglish() {
        assertEquals("ar", TranslationEngine.detectSourceLanguage("السلام عليكم ورحمة الله وبركاته"))
        assertEquals("ny", TranslationEngine.detectSourceLanguage("Tiyeni tiphunzire choonadi cha Chisilamu ndi ulemu"))
        assertEquals("en", TranslationEngine.detectSourceLanguage("Welcome to the Islamic learning library"))
        assertEquals("en", TranslationEngine.detectSourceLanguage("   "))
    }

    @Test
    fun protectedTermsAndSacredArabicScriptAreDetectedAccurately() {
        val glossary = IslamicGlossaryCatalog.seedTerms()
        val found = TranslationEngine.findProtectedIslamicTerms(
            "Understanding Tawheed, Salah, and the Qur'an through authentic Hadith.",
            glossary,
        )
        val keys = found.map { it.termKey }.toSet()
        assertTrue(keys.contains("tawheed"))
        assertTrue(keys.contains("salah"))
        assertTrue(keys.contains("quran"))
        assertTrue(keys.contains("hadith"))

        assertTrue(TranslationEngine.containsSacredArabicWarning("النبي محمد ﷺ"))
        assertTrue(TranslationEngine.containsSacredArabicWarning("﴿ قُلْ هُوَ اللَّهُ أَحَدٌ ﴾"))
        assertFalse(TranslationEngine.containsSacredArabicWarning("مرحبا بكم في التطبيق"))
    }

    @Test
    fun appendHistoryJsonMaintainsVersionHistoryAndCapsAtFifteen() {
        var json = "[]"
        for (i in 1..18) {
            json = TranslationEngine.appendHistoryJson(
                existingJson = json,
                editor = "admin@coap.test",
                newStatus = "UNDER_REVIEW",
                valueSummary = "v$i",
                now = i.toLong(),
            )
        }
        val arr = JSONArray(json)
        assertEquals(15, arr.length())
        assertEquals("v4", arr.getJSONObject(0).getString("value"))
        assertEquals("v18", arr.getJSONObject(14).getString("value"))
    }

    @Test
    fun buildOfflineLanguagePackJsonOutputsValidSchemaWithGlossaryAndTranslations() {
        val arabic = BuiltInLanguages.first { it.code == "ar" }
        val glossary = IslamicGlossaryCatalog.seedTerms()
        val strings = TranslationRegistry.builtIn("ar")
        val raw = TranslationEngine.buildOfflineLanguagePackJson(
            language = arabic,
            strings = strings,
            glossary = glossary,
            version = 2,
            generatedAt = 123_456L,
        )
        val obj = JSONObject(raw)
        assertEquals(TranslationEngine.PACK_SCHEMA, obj.getString("schema"))
        assertEquals("ar", obj.getString("languageCode"))
        assertTrue(obj.getBoolean("isRtl"))
        assertEquals(2, obj.getInt("version"))
        assertEquals(strings.size, obj.getInt("entryCount"))
        assertEquals(15, obj.getJSONArray("glossary").length())
        assertTrue(obj.getJSONObject("translations").has("nav.language_centre"))
    }

    @Test
    fun allTenBuiltInLanguagesMaintainFullKeyParityForLanguageCentreKeys() {
        val requiredNewKeys = listOf(
            "nav.language_centre",
            "lang.subtitle",
            "lang.tab_learn",
            "lang.tab_glossary",
            "lang.tab_tutor",
            "lang.tab_packs",
            "lang.daily_goal",
            "lang.streak",
            "lang.start_lesson",
            "lang.certificate",
        )
        val enKeys = TranslationRegistry.builtIn("en").keys
        requiredNewKeys.forEach { key ->
            assertTrue("Missing $key in en", enKeys.contains(key))
        }
        BuiltInLanguages.forEach { lang ->
            val pack = TranslationRegistry.builtIn(lang.code)
            assertEquals("Key parity mismatch for ${lang.code}", enKeys, pack.keys)
            requiredNewKeys.forEach { key ->
                assertFalse("Blank $key in ${lang.code}", pack[key].isNullOrBlank())
            }
        }
    }

    @Test
    fun languageLearningCatalogCoversAllFourProgrammesAndThreeLevels() {
        val programmeCodes = LanguageLearningCatalog.programmes.map { it.code }.toSet()
        assertEquals(setOf("islamic_ar", "ar", "en", "ny"), programmeCodes)

        programmeCodes.forEach { code ->
            LearningLevel.entries.forEach { level ->
                val found = LanguageLearningCatalog.lessonsFor(code, level)
                assertTrue("No lessons for $code / $level", found.isNotEmpty())
                found.forEach { lesson ->
                    assertTrue("Lesson ${lesson.id} has no exercises", lesson.exercises.isNotEmpty())
                }
            }
        }

        assertEquals(1, LanguageLearningCatalog.levelForXp(0))
        assertEquals(1, LanguageLearningCatalog.levelForXp(99))
        assertEquals(2, LanguageLearningCatalog.levelForXp(100))
        assertEquals(4, LanguageLearningCatalog.levelForXp(350))
        assertNotNull(LanguageLearningCatalog.dailyChallengeLesson(42))
    }

    @Test
    fun migration3To4CreatesAllNewTablesWithoutDroppingExistingData() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "test_migration_3_4.db"
        context.deleteDatabase(dbName)

        // Create a minimal v3 schema with an existing bookmark row to confirm preservation.
        val openHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            "CREATE TABLE IF NOT EXISTS `bookmarks` (`id` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `reference` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                        )
                        db.execSQL(
                            "INSERT INTO `bookmarks` (`id`, `category`, `title`, `reference`, `savedAt`) VALUES ('bm1', 'QURAN', 'Al-Fatihah', '1:1', 999)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val v3Db = openHelper.writableDatabase
        CoapDatabase.MIGRATION_3_4.migrate(v3Db)

        // Verify all 5 v4 tables exist.
        val expectedTables = listOf(
            "translation_records",
            "islamic_glossary",
            "language_packs",
            "learning_progress",
            "learning_profile",
        )
        expectedTables.forEach { table ->
            val cursor = v3Db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='$table'")
            cursor.use {
                assertTrue("Expected table $table after MIGRATION_3_4", it.moveToFirst())
            }
        }

        // Verify pre-existing v3 bookmark survived intact.
        val bmCursor = v3Db.query("SELECT title FROM bookmarks WHERE id='bm1'")
        bmCursor.use {
            assertTrue("Existing bookmark must be preserved", it.moveToFirst())
            assertEquals("Al-Fatihah", it.getString(0))
        }

        v3Db.close()
        openHelper.close()
        context.deleteDatabase(dbName)

        // Also sanity-check Room in-memory v4 database opens cleanly.
        val memDb = Room.inMemoryDatabaseBuilder(context, CoapDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        memDb.coapDao().insertGlossaryTermsIfAbsent(IslamicGlossaryCatalog.seedTerms())
        assertEquals(15, memDb.coapDao().getIslamicGlossaryOnce().size)
        memDb.close()
    }

    @Test
    fun translationProviderConfigDefaultsAvoidHardcodedSecretsAndProtectIslamicTerms() {
        val cfg = TranslationProviderConfig.fromSettings(emptyList())
        assertEquals(TranslationProviderType.INTERNAL_DB, cfg.primaryProvider)
        assertEquals("", cfg.backendProxyEndpoint)
        assertTrue(cfg.requireScholarApprovalForIslamicTerms)
        assertTrue(cfg.cacheEnabled)
        assertTrue(cfg.autoDetectSourceLanguage)
    }
}
