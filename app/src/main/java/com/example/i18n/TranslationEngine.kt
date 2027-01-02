package com.example.i18n

import android.content.Context
import com.example.ai.CoapAiClient
import com.example.data.local.CoapDao
import com.example.data.model.AppLanguage
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.LanguagePackEntity
import com.example.data.model.LanguagePackStatus
import com.example.data.model.SyncQueueEntity
import com.example.data.model.SyncStatus
import com.example.data.model.TranslationProviderConfig
import com.example.data.model.TranslationProviderType
import com.example.data.model.TranslationRecordEntity
import com.example.data.model.TranslationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class TranslationAttemptResult(
    val translatedText: String,
    val detectedSourceLanguage: String,
    val providerUsed: TranslationProviderType,
    val status: TranslationStatus,
    val protectedTermsFound: List<String> = emptyList(),
    val qualityNote: String = "",
    val queuedForSync: Boolean = false,
)

/**
 * Centralized AI & Offline Translation Engine for COAP | DA’AWATUL-RUSUL.
 *
 * Security & Integrity Rules:
 * - Zero hardcoded API keys or credentials (Google Cloud Translation / Microsoft Translator
 *   require an admin-configured backend proxy endpoint backed by server-side secrets).
 * - Never auto-approves AI-generated translations — all AI suggestions land in AI_TRANSLATED
 *   status for administrator / scholar review.
 * - Never modifies preserved Arabic Qur'anic or Hadith source texts.
 */
object TranslationEngine {
    const val PACK_SCHEMA = "coap-language-pack-v1"
    private val ARABIC_SCRIPT_REGEX = Regex("[\u0600-\u06FF\u0750-\u077F\u08A0-\u08FF]")
    private val CHICHEWA_MARKERS = listOf(
        "ndi", "kwa", "mwa", "za", "pa", "omu", "wathu", "amene", "ngati", "bwanji",
        "tsiku", "zolemba", "zokonda", "chiyankhulo", "chisilamu", "wophunzira", "lowani",
        "sungani", "letsani", "phunzitsani", "mophweka", "choonadi",
    )

    fun detectSourceLanguage(text: String): String {
        val sample = text.trim()
        if (sample.isEmpty()) return "en"
        val arabicChars = ARABIC_SCRIPT_REGEX.findAll(sample).count()
        val letterCount = sample.count { it.isLetter() }.coerceAtLeast(1)
        if (arabicChars.toFloat() / letterCount.toFloat() >= 0.25f) return "ar"
        val words = sample.lowercase().split(Regex("[^\\p{L}']+")).filter { it.isNotBlank() }
        val chichewaHits = words.count { it in CHICHEWA_MARKERS }
        if (chichewaHits >= 2 || (words.size <= 3 && chichewaHits >= 1)) return "ny"
        return "en"
    }

    fun findProtectedIslamicTerms(
        text: String,
        glossary: List<IslamicGlossaryTermEntity>,
    ): List<IslamicGlossaryTermEntity> {
        if (text.isBlank()) return emptyList()
        val lower = text.lowercase()
        return glossary.filter { term ->
            term.isSacredProtected && (
                lower.contains(term.englishTerm.lowercase().replace("’", "'")) ||
                    lower.contains(term.englishTerm.lowercase()) ||
                    text.contains(term.canonicalArabic) ||
                    lower.contains(term.chichewaTerm.lowercase())
                )
        }
    }

    fun containsSacredArabicWarning(text: String): Boolean {
        return ARABIC_SCRIPT_REGEX.containsMatchIn(text) &&
            (text.contains("﷽") || text.contains("﴿") || text.contains("﴾") || text.contains("ﷺ"))
    }

    fun appendHistoryJson(
        existingJson: String,
        editor: String,
        newStatus: String,
        valueSummary: String,
        now: Long = System.currentTimeMillis(),
    ): String {
        val arr = runCatching { JSONArray(existingJson.ifBlank { "[]" }) }.getOrDefault(JSONArray())
        arr.put(
            JSONObject().apply {
                put("editor", editor)
                put("status", newStatus)
                put("value", valueSummary.take(240))
                put("at", now)
            }
        )
        // Retain last 15 versions to keep storage lean.
        val trimmed = JSONArray()
        val start = (arr.length() - 15).coerceAtLeast(0)
        for (i in start until arr.length()) {
            trimmed.put(arr.get(i))
        }
        return trimmed.toString()
    }

    fun buildOfflineLanguagePackJson(
        language: LanguageDefinition,
        strings: Map<String, String>,
        glossary: List<IslamicGlossaryTermEntity>,
        version: Int = 1,
        generatedAt: Long = System.currentTimeMillis(),
    ): String {
        val root = JSONObject()
        root.put("schema", PACK_SCHEMA)
        root.put("languageCode", language.code.lowercase())
        root.put("displayName", language.displayName)
        root.put("nativeName", language.nativeName)
        root.put("isRtl", language.isRtl)
        root.put("version", version)
        root.put("generatedAt", generatedAt)
        root.put("entryCount", strings.size)

        val entriesObj = JSONObject()
        strings.toSortedMap().forEach { (k, v) -> entriesObj.put(k, v) }
        root.put("translations", entriesObj)

        val glossaryArr = JSONArray()
        glossary.forEach { g ->
            glossaryArr.put(
                JSONObject().apply {
                    put("termKey", g.termKey)
                    put("canonicalArabic", g.canonicalArabic)
                    put("englishTerm", g.englishTerm)
                    put("englishDefinition", g.englishDefinition)
                    put("chichewaTerm", g.chichewaTerm)
                    put("chichewaDefinition", g.chichewaDefinition)
                    put("arabicExplanation", g.arabicExplanation)
                    put("sourceVerification", g.sourceVerification)
                    put("status", g.status)
                    put("isSacredProtected", g.isSacredProtected)
                }
            )
        }
        root.put("glossary", glossaryArr)
        return root.toString(2)
    }

    fun saveOfflineLanguagePackToStorage(
        context: Context,
        language: LanguageDefinition,
        overrides: Map<String, String>,
        glossary: List<IslamicGlossaryTermEntity>,
        version: Int,
    ): LanguagePackEntity {
        val mergedStrings = TranslationRegistry.builtIn("en")
            .mapValues { (k, fallback) ->
                overrides[k]?.takeIf { it.isNotBlank() }
                    ?: TranslationRegistry.builtIn(language.code)[k]?.takeIf { it.isNotBlank() }
                    ?: fallback
            }
        val json = buildOfflineLanguagePackJson(
            language = language,
            strings = mergedStrings,
            glossary = glossary,
            version = version,
        )
        val dir = File(context.filesDir, "language_packs").apply { mkdirs() }
        val file = File(dir, "coap_pack_${language.code.lowercase()}_v$version.json")
        file.writeText(json, Charsets.UTF_8)
        return LanguagePackEntity(
            languageCode = language.code.lowercase(),
            displayName = language.displayName,
            nativeName = language.nativeName,
            isRtl = language.isRtl,
            version = version,
            entryCount = mergedStrings.size + glossary.size,
            sizeBytes = file.length(),
            status = LanguagePackStatus.DOWNLOADED.key,
            localPath = file.absolutePath,
            lastUpdatedAt = System.currentTimeMillis(),
        )
    }

    suspend fun suggestTranslation(
        sourceText: String,
        targetLanguageCode: String,
        config: TranslationProviderConfig,
        glossary: List<IslamicGlossaryTermEntity>,
        isOnline: Boolean,
        aiClient: CoapAiClient?,
        dao: CoapDao,
        translationKey: String? = null,
    ): TranslationAttemptResult = withContext(Dispatchers.IO) {
        val cleanSource = sourceText.trim()
        val detected = if (config.autoDetectSourceLanguage) detectSourceLanguage(cleanSource) else "en"
        val protectedTerms = findProtectedIslamicTerms(cleanSource, glossary)
        val sacredWarning = containsSacredArabicWarning(cleanSource)

        // 1. Protect sacred Arabic source texts from uncontrolled AI rewriting.
        if (sacredWarning) {
            return@withContext TranslationAttemptResult(
                translatedText = cleanSource,
                detectedSourceLanguage = detected,
                providerUsed = TranslationProviderType.INTERNAL_DB,
                status = TranslationStatus.UNDER_REVIEW,
                protectedTermsFound = protectedTerms.map { it.englishTerm },
                qualityNote = "Protected Arabic source script detected (Qur’an/Hadith/salutation). Preserved intact pending scholarly review.",
            )
        }

        // 2. Check local translation memory/cache first when enabled.
        if (config.cacheEnabled && !translationKey.isNullOrBlank()) {
            val cached = dao.getTranslationRecord(translationKey)
            val cachedTarget = when (targetLanguageCode.lowercase()) {
                "en" -> cached?.englishText
                "ny" -> cached?.chichewaText
                "ar" -> cached?.arabicText
                else -> null
            }
            if (!cachedTarget.isNullOrBlank() && cached?.status == TranslationStatus.APPROVED.key) {
                return@withContext TranslationAttemptResult(
                    translatedText = cachedTarget,
                    detectedSourceLanguage = detected,
                    providerUsed = TranslationProviderType.INTERNAL_DB,
                    status = TranslationStatus.APPROVED,
                    protectedTermsFound = protectedTerms.map { it.englishTerm },
                    qualityNote = "Loaded from approved local translation memory (offline-ready).",
                )
            }
        }

        // 3. Offline fallback: queue request for later sync without blocking UI.
        if (!isOnline) {
            queueTranslationRequest(dao, translationKey ?: "adhoc_${UUID.randomUUID().toString().take(8)}", cleanSource, targetLanguageCode, detected)
            return@withContext TranslationAttemptResult(
                translatedText = "",
                detectedSourceLanguage = detected,
                providerUsed = TranslationProviderType.INTERNAL_DB,
                status = TranslationStatus.PENDING,
                protectedTermsFound = protectedTerms.map { it.englishTerm },
                qualityNote = "Offline — translation request queued for later review/sync. Local approved strings remain active.",
                queuedForSync = true,
            )
        }

        // 4. External paid providers require secure backend proxy configuration (never hardcoded keys).
        if ((config.primaryProvider == TranslationProviderType.GOOGLE_CLOUD_TRANSLATE ||
                config.primaryProvider == TranslationProviderType.MICROSOFT_TRANSLATOR) &&
            config.backendProxyEndpoint.isBlank() &&
            !config.enableFirebaseAiAssist
        ) {
            queueTranslationRequest(dao, translationKey ?: "adhoc_${UUID.randomUUID().toString().take(8)}", cleanSource, targetLanguageCode, detected)
            return@withContext TranslationAttemptResult(
                translatedText = "",
                detectedSourceLanguage = detected,
                providerUsed = TranslationProviderType.INTERNAL_DB,
                status = TranslationStatus.PENDING,
                protectedTermsFound = protectedTerms.map { it.englishTerm },
                qualityNote = "${config.primaryProvider.label} requires a secure backend proxy URL and server-side API secret. Request queued locally.",
                queuedForSync = true,
            )
        }

        // 5. Try COAP AI Assist (Firebase AI Logic) when enabled & available.
        if (config.enableFirebaseAiAssist && aiClient != null) {
            val targetLangEnum = AppLanguage.fromCode(targetLanguageCode)
            val glossaryHint = if (protectedTerms.isNotEmpty()) {
                " Preserve authentic Islamic terms consistently: " +
                    protectedTerms.joinToString("; ") { "${it.englishTerm} (${it.canonicalArabic})" } + "."
            } else ""
            val prompt = "Translate the following UI/educational text accurately from $detected to ${targetLangEnum.displayName} " +
                "(${targetLangEnum.nativeName}). Return ONLY the translated text without quotes or extra commentary.$glossaryHint\n\n$cleanSource"
            val aiResult = runCatching {
                aiClient.sendMessageStream(
                    historyMessages = emptyList(),
                    userPrompt = prompt,
                    language = targetLangEnum,
                    onChunk = {},
                )
            }
            val translated = aiResult.getOrNull()?.trim().orEmpty()
            if (translated.isNotBlank()) {
                val reviewStatus = if (protectedTerms.isNotEmpty() && config.requireScholarApprovalForIslamicTerms) {
                    TranslationStatus.UNDER_REVIEW
                } else {
                    TranslationStatus.AI_TRANSLATED
                }
                return@withContext TranslationAttemptResult(
                    translatedText = translated,
                    detectedSourceLanguage = detected,
                    providerUsed = TranslationProviderType.FIREBASE_AI_ASSIST,
                    status = reviewStatus,
                    protectedTermsFound = protectedTerms.map { it.englishTerm },
                    qualityNote = if (reviewStatus == TranslationStatus.UNDER_REVIEW) {
                        "Draft generated via AI Assist; contains protected Islamic terms and requires scholar review before publishing."
                    } else {
                        "Draft generated via AI Assist — awaiting administrator approval."
                    },
                )
            }
            val err = aiResult.exceptionOrNull()?.message.orEmpty()
            queueTranslationRequest(dao, translationKey ?: "adhoc_${UUID.randomUUID().toString().take(8)}", cleanSource, targetLanguageCode, detected)
            return@withContext TranslationAttemptResult(
                translatedText = "",
                detectedSourceLanguage = detected,
                providerUsed = TranslationProviderType.INTERNAL_DB,
                status = TranslationStatus.PENDING,
                protectedTermsFound = protectedTerms.map { it.englishTerm },
                qualityNote = if (err.isNotBlank()) {
                    "AI translation unavailable right now ($err). Request queued safely."
                } else {
                    "AI translation returned empty text. Request queued safely."
                },
                queuedForSync = true,
            )
        }

        // 6. Final fallback: queue safely without failing user workflow.
        queueTranslationRequest(dao, translationKey ?: "adhoc_${UUID.randomUUID().toString().take(8)}", cleanSource, targetLanguageCode, detected)
        TranslationAttemptResult(
            translatedText = "",
            detectedSourceLanguage = detected,
            providerUsed = TranslationProviderType.INTERNAL_DB,
            status = TranslationStatus.PENDING,
            protectedTermsFound = protectedTerms.map { it.englishTerm },
            qualityNote = "No live translation provider active. Using internal approved database; request queued for sync.",
            queuedForSync = true,
        )
    }

    private suspend fun queueTranslationRequest(
        dao: CoapDao,
        key: String,
        sourceText: String,
        targetLang: String,
        sourceLang: String,
    ) {
        val payload = JSONObject().apply {
            put("translationKey", key)
            put("sourceText", sourceText.take(1000))
            put("sourceLanguage", sourceLang)
            put("targetLanguage", targetLang)
        }.toString()
        val now = System.currentTimeMillis()
        dao.upsertSyncItem(
            SyncQueueEntity(
                id = "tr_req_${UUID.randomUUID().toString().take(10)}",
                entityType = "TRANSLATION_REQUEST",
                entityId = key,
                operation = "TRANSLATE",
                payloadJson = payload,
                status = SyncStatus.PENDING,
                retryCount = 0,
                maxRetries = 5,
                lastError = null,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    fun seedInitialTablesIfNeeded(records: List<TranslationRecordEntity>, glossary: List<IslamicGlossaryTermEntity>): Triple<List<TranslationRecordEntity>, List<IslamicGlossaryTermEntity>, List<LanguagePackEntity>> {
        val now = System.currentTimeMillis()
        val seedRecords = if (records.isEmpty()) IslamicGlossaryCatalog.seedTranslationRecords(now) else emptyList()
        val seedGlossary = if (glossary.isEmpty()) IslamicGlossaryCatalog.seedTerms(now) else emptyList()
        val seedPacks = IslamicGlossaryCatalog.seedLanguagePacks(now)
        return Triple(seedRecords, seedGlossary, seedPacks)
    }
}
