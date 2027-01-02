package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TranslationProviderType(val key: String, val label: String, val requiresExternalConfig: Boolean) {
    INTERNAL_DB("INTERNAL_DB", "Internal Approved Database", false),
    GOOGLE_CLOUD_TRANSLATE("GOOGLE_CLOUD_TRANSLATE", "Google Cloud Translation API", true),
    MICROSOFT_TRANSLATOR("MICROSOFT_TRANSLATOR", "Microsoft Translator", true),
    FIREBASE_AI_ASSIST("FIREBASE_AI_ASSIST", "COAP AI Assist (Firebase AI Logic)", false);

    companion object {
        fun fromKey(raw: String?): TranslationProviderType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: INTERNAL_DB
    }
}

enum class TranslationStatus(val key: String, val label: String) {
    PENDING("PENDING", "Pending"),
    AI_TRANSLATED("AI_TRANSLATED", "AI Translated"),
    UNDER_REVIEW("UNDER_REVIEW", "Under Review"),
    APPROVED("APPROVED", "Approved"),
    REJECTED("REJECTED", "Rejected");

    companion object {
        fun fromKey(raw: String?): TranslationStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class GlossaryStatus(val key: String, val label: String) {
    PENDING("PENDING", "Pending Review"),
    UNDER_REVIEW("UNDER_REVIEW", "Under Scholar Review"),
    APPROVED("APPROVED", "Scholar Approved");

    companion object {
        fun fromKey(raw: String?): GlossaryStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class LanguagePackStatus(val key: String, val label: String) {
    BUNDLED("BUNDLED", "Bundled Offline"),
    DOWNLOADED("DOWNLOADED", "Downloaded"),
    AVAILABLE("AVAILABLE", "Available"),
    UPDATE_AVAILABLE("UPDATE_AVAILABLE", "Update Available"),
    FAILED("FAILED", "Download Failed");

    companion object {
        fun fromKey(raw: String?): LanguagePackStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: AVAILABLE
    }
}

enum class LearningLevel(val key: String, val label: String) {
    BEGINNER("BEGINNER", "Beginner"),
    INTERMEDIATE("INTERMEDIATE", "Intermediate"),
    ADVANCED("ADVANCED", "Advanced");

    companion object {
        fun fromKey(raw: String?): LearningLevel =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: BEGINNER
    }
}

@Entity(
    tableName = "translation_records",
    indices = [Index(value = ["status"]), Index(value = ["provider"])],
)
data class TranslationRecordEntity(
    @PrimaryKey val translationKey: String,
    val englishText: String = "",
    val chichewaText: String = "",
    val arabicText: String = "",
    val sourceLanguage: String = "en",
    val provider: String = TranslationProviderType.INTERNAL_DB.key,
    val status: String = TranslationStatus.APPROVED.key,
    val translatorInfo: String = "COAP Built-in",
    val reviewerInfo: String = "",
    val version: Int = 1,
    val historyJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "islamic_glossary",
    indices = [Index(value = ["status"])],
)
data class IslamicGlossaryTermEntity(
    @PrimaryKey val termKey: String,
    val canonicalArabic: String,
    val englishTerm: String,
    val englishDefinition: String,
    val chichewaTerm: String,
    val chichewaDefinition: String,
    val arabicExplanation: String,
    val sourceVerification: String,
    val status: String = GlossaryStatus.APPROVED.key,
    val scholarReviewer: String = "COAP Scholarly Baseline",
    val isSacredProtected: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "language_packs")
data class LanguagePackEntity(
    @PrimaryKey val languageCode: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean = false,
    val version: Int = 1,
    val entryCount: Int = 0,
    val sizeBytes: Long = 0L,
    val status: String = LanguagePackStatus.BUNDLED.key,
    val localPath: String? = null,
    val lastUpdatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "learning_progress",
    indices = [Index(value = ["programmeCode"]), Index(value = ["completed"])],
)
data class LearningProgressEntity(
    @PrimaryKey val lessonId: String,
    val programmeCode: String,
    val level: String = LearningLevel.BEGINNER.key,
    val completed: Boolean = false,
    val bestScore: Int = 0,
    val totalQuestions: Int = 0,
    val xpEarned: Int = 0,
    val attempts: Int = 0,
    val completedAt: Long? = null,
)

@Entity(tableName = "learning_profile")
data class LearningProfileEntity(
    @PrimaryKey val id: String = "default",
    val targetLanguageCode: String = "ar",
    val level: String = LearningLevel.BEGINNER.key,
    val dailyGoalXp: Int = 30,
    val totalXp: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastPracticeDate: String = "",
    val todayXp: Int = 0,
    val unlockedBadgesCsv: String = "",
    val earnedCertificatesCsv: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Provider configuration persisted inside admin_settings (NO hardcoded API keys/secrets).
 * External paid translation endpoints must be supplied via secure backend proxy / environment secrets.
 */
data class TranslationProviderConfig(
    val primaryProvider: TranslationProviderType = TranslationProviderType.GOOGLE_CLOUD_TRANSLATE,
    val fallbackProvider: TranslationProviderType = TranslationProviderType.INTERNAL_DB,
    val enableMicrosoftTranslator: Boolean = false,
    val enableFirebaseAiAssist: Boolean = true,
    val backendProxyEndpoint: String = "",
    val monthlyCharQuota: Long = 500_000L,
    val usedCharsThisMonth: Long = 0L,
    val requireScholarApprovalForIslamicTerms: Boolean = true,
    val autoDetectSourceLanguage: Boolean = true,
    val cacheEnabled: Boolean = true,
) {
    val quotaPercentUsed: Int
        get() = if (monthlyCharQuota <= 0L) 0
        else ((usedCharsThisMonth * 100.0) / monthlyCharQuota.toDouble()).toInt().coerceIn(0, 100)

    companion object {
        const val KEY_PRIMARY = "i18n.provider.primary"
        const val KEY_FALLBACK = "i18n.provider.fallback"
        const val KEY_ENABLE_MS = "i18n.provider.enable_microsoft"
        const val KEY_ENABLE_AI = "i18n.provider.enable_firebase_ai"
        const val KEY_ENDPOINT = "i18n.provider.backend_proxy_url"
        const val KEY_QUOTA = "i18n.provider.monthly_quota"
        const val KEY_USED = "i18n.provider.used_chars"
        const val KEY_REQUIRE_SCHOLAR = "i18n.provider.require_scholar_approval"
        const val KEY_AUTO_DETECT = "i18n.provider.auto_detect_source"
        const val KEY_CACHE = "i18n.provider.cache_enabled"

        fun fromSettings(settings: List<AdminSettingEntity>): TranslationProviderConfig {
            val map = settings.associateBy { it.key }
            return TranslationProviderConfig(
                primaryProvider = TranslationProviderType.fromKey(map[KEY_PRIMARY]?.value),
                fallbackProvider = TranslationProviderType.fromKey(map[KEY_FALLBACK]?.value ?: TranslationProviderType.INTERNAL_DB.key),
                enableMicrosoftTranslator = map[KEY_ENABLE_MS]?.value.equals("true", ignoreCase = true),
                enableFirebaseAiAssist = map[KEY_ENABLE_AI]?.value?.equals("false", ignoreCase = true) != true,
                backendProxyEndpoint = map[KEY_ENDPOINT]?.value.orEmpty(),
                monthlyCharQuota = map[KEY_QUOTA]?.value?.toLongOrNull()?.coerceAtLeast(1_000L) ?: 500_000L,
                usedCharsThisMonth = map[KEY_USED]?.value?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                requireScholarApprovalForIslamicTerms = map[KEY_REQUIRE_SCHOLAR]?.value?.equals("false", ignoreCase = true) != true,
                autoDetectSourceLanguage = map[KEY_AUTO_DETECT]?.value?.equals("false", ignoreCase = true) != true,
                cacheEnabled = map[KEY_CACHE]?.value?.equals("false", ignoreCase = true) != true,
            )
        }
    }
}
