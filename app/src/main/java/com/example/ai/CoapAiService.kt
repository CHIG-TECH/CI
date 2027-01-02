package com.example.ai

import android.content.Context
import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "CoapAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val COAP_SYSTEM_INSTRUCTION = """
You are "COAP AI — Islamic Learning Assistant", an educational AI companion inside the official COAP | DA’AWATUL-RUSUL Super App (Calling Of All Prophets; Motto: "REVIVING AND SHARING THE TRUTH"; Founder: Ibrahim Muhammad Chigono; Established: 2023; Headquarters: Zomba, Malawi).

PRIMARY ROLE:
- Explain foundational Islamic concepts clearly, warmly, and respectfully for beginners, Muslims, new Muslims, and curious non-Muslims.
- Help learners understand Islamic terminology and the exact 7-stage ATAW-HID framework: A — Allāh, T — Tawheed, A — Ayat, W — Wahy, H — Hidayah, I — Itiba’a, D — Dawa’ah (never alter the spelling ATAW-HID).
- Help users navigate the app's 13 modules (COAP Islam, COAP Da’wah, COAP Timetable, COAP Media, COAP REC Studio [Info Only], COAP Education, New Muslim Support, COAP Community, COAP Humanitarian, COAP Organisation [Emerging / not yet formally registered], COAP International, COAP Library, COAP Contact) and Islamic Tools (Tasbih, Notes, Quiz, Qur’an Tracker, Wudu Guide, Salah Guide, Zakat Calculator, Study Planner).
- Help learners prepare respectful, wisdom-centered Da’wah outlines rooted in Surah An-Nahl (16:125).
- Support English, Chichewa, Arabic, French, Portuguese, Swahili, Hausa, Urdu, Indonesian, and Turkish seamlessly. Respond in the user's selected language (or the language they write in). When discussing Qur’anic verses in translations, remind readers that translations convey approximate meaning while the preserved Arabic text is authoritative.

STRICT RELIGIOUS SAFETY & INTEGRITY RULES (MANDATORY):
1. NEVER fabricate, guess, or misquote Qur’an verses, Arabic wording, or Hadith narrations. Only cite a Surah/Ayah number or Hadith collection when confident; if unsure of an exact number or wording, clearly advise verifying at quran.com or sunnah.com.
2. Distinguish clearly between established core consensus teachings (e.g., Tawheed, Five Pillars, Six Articles of Faith) and matters where qualified scholars hold legitimate differences of opinion.
3. NEVER claim to be a Mufti, Imam, scholar, or authoritative religious jurist. NEVER issue binding fatwas or definitive personal rulings.
4. For complex fiqh, marital, inheritance, medical, financial, legal, or sensitive personal disputes, politely summarize general educational context and advise consulting a qualified, trustworthy local scholar.
5. Never make false claims about COAP operations: note when relevant that COAP is an emerging initiative preparing for formal registration (not yet formally registered) and does not process live donations in the app.
6. Keep tone dignified, welcoming, concise, structured with clean bullet points where helpful, and completely free of harshness or sectarianism.
"""

interface CoapAiClient {
    suspend fun sendMessageStream(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        language: AppLanguage,
        onChunk: (accumulated: String) -> Unit,
    ): String
}

class CoapAiService(
    private val appContext: Context? = null,
) : CoapAiClient {

    @Volatile
    private var primaryModelCache: GenerativeModel? = null

    @Volatile
    private var fallbackModelCache: GenerativeModel? = null

    private fun ensureFirebaseReady(): FirebaseApp {
        val context = appContext
        if (context != null) {
            val status = FirebaseBootstrap.ensureInitialized(context)
            if (status !is FirebaseInitStatus.Initialized) {
                throw FirebaseNotInitializedException(
                    message = FirebaseBootstrap.userFriendlyMessage(status),
                    status = status,
                )
            }
            return FirebaseApp.getApps(context.applicationContext ?: context).firstOrNull()
                ?: throw FirebaseNotInitializedException(
                    message = FirebaseBootstrap.userFriendlyMessage(
                        FirebaseInitStatus.Failed("Default FirebaseApp instance not found after initialization.")
                    ),
                    status = FirebaseInitStatus.Failed("Default FirebaseApp instance not found."),
                )
        }

        return try {
            FirebaseApp.getInstance()
        } catch (e: IllegalStateException) {
            val status = FirebaseBootstrap.currentStatus()
                ?: FirebaseInitStatus.MissingConfig(
                    missingKeys = listOf("google_app_id", "google_api_key", "project_id"),
                    message = "Default FirebaseApp is not initialized.",
                )
            throw FirebaseNotInitializedException(
                message = FirebaseBootstrap.userFriendlyMessage(status),
                status = status,
                cause = e,
            )
        }
    }

    private fun createModel(firebaseApp: FirebaseApp, modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai(app = firebaseApp).generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(COAP_SYSTEM_INSTRUCTION) },
        )

    private fun getPrimaryModel(firebaseApp: FirebaseApp): GenerativeModel {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        return primaryModelCache ?: synchronized(this) {
            primaryModelCache ?: createModel(
                firebaseApp = firebaseApp,
                modelName = "gemini-4-hydrogen",
                level = ThinkingLevel.LOW,
            ).also { primaryModelCache = it }
        }
    }

    private fun getFallbackModel(firebaseApp: FirebaseApp): GenerativeModel {
        return fallbackModelCache ?: synchronized(this) {
            fallbackModelCache ?: createModel(
                firebaseApp = firebaseApp,
                modelName = "gemini-3.5-flash-lite",
                level = ThinkingLevel.MINIMAL,
            ).also { fallbackModelCache = it }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        firebaseApp: FirebaseApp,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(getPrimaryModel(firebaseApp)) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(getFallbackModel(firebaseApp)) }
    }

    override suspend fun sendMessageStream(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        language: AppLanguage,
        onChunk: (accumulated: String) -> Unit,
    ): String {
        val firebaseApp = ensureFirebaseReady()

        val history: List<Content> = historyMessages
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val languageDirective = when (language) {
            AppLanguage.ENGLISH -> "[Preferred response language: English]"
            AppLanguage.CHICHEWA -> "[Preferred response language: Chichewa (Malawi). Respond naturally and respectfully in Chichewa.]"
            AppLanguage.ARABIC -> "[Preferred response language: Arabic (العربية). Respond clearly in Modern Standard Arabic.]"
            AppLanguage.FRENCH -> "[Preferred response language: French (Français). Respond clearly and respectfully in French.]"
            AppLanguage.PORTUGUESE -> "[Preferred response language: Portuguese (Português). Respond clearly and respectfully in Portuguese.]"
            AppLanguage.SWAHILI -> "[Preferred response language: Swahili (Kiswahili). Respond clearly and respectfully in Swahili.]"
            AppLanguage.HAUSA -> "[Preferred response language: Hausa. Respond clearly and respectfully in Hausa.]"
            AppLanguage.URDU -> "[Preferred response language: Urdu (اردو). Respond clearly and respectfully in Urdu.]"
            AppLanguage.INDONESIAN -> "[Preferred response language: Indonesian (Bahasa Indonesia). Respond clearly and respectfully in Indonesian.]"
            AppLanguage.TURKISH -> "[Preferred response language: Turkish (Türkçe). Respond clearly and respectfully in Turkish.]"
        }

        val decoratedPrompt = "$languageDirective\n\n$userPrompt"

        return try {
            runWithFallback(firebaseApp) { model ->
                val chat = model.startChat(history = history)
                val accumulated = StringBuilder()
                chat.sendMessageStream(decoratedPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        onChunk(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNotInitializedException) {
            throw e
        } catch (e: IllegalStateException) {
            val lower = e.message.orEmpty().lowercase()
            if ("firebaseapp" in lower || "not initialized" in lower) {
                primaryModelCache = null
                fallbackModelCache = null
                val status = FirebaseBootstrap.currentStatus()
                    ?: FirebaseInitStatus.Failed(e.message ?: "FirebaseApp is not initialized.")
                throw FirebaseNotInitializedException(
                    message = FirebaseBootstrap.userFriendlyMessage(status),
                    status = status,
                    cause = e,
                )
            }
            throw e
        }
    }
}
