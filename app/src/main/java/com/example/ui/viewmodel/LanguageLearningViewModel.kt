package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.CoapAiClient
import com.example.ai.CoapAiService
import com.example.ai.FirebaseBootstrap
import com.example.ai.FirebaseNotInitializedException
import com.example.data.local.CoapDao
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.LanguageLearningCatalog
import com.example.data.model.LanguageLesson
import com.example.data.model.LanguagePackEntity
import com.example.data.model.LearningLevel
import com.example.data.model.LearningProfileEntity
import com.example.data.model.LearningProgressEntity
import com.example.i18n.BuiltInLanguages
import com.example.i18n.IslamicGlossaryCatalog
import com.example.i18n.LanguageDefinition
import com.example.i18n.TranslationEngine
import com.example.offline.ConnectivityProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class TutorChatState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val lastFailedPrompt: String? = null,
)

class LanguageLearningViewModel(
    private val appContext: Context,
    private val dao: CoapDao,
    private val connectivityProvider: ConnectivityProvider,
    private val aiClient: CoapAiClient = CoapAiService(appContext = appContext.applicationContext ?: appContext),
) : ViewModel() {

    val glossary: StateFlow<List<IslamicGlossaryTermEntity>> = dao.getIslamicGlossary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val languagePacks: StateFlow<List<LanguagePackEntity>> = dao.getLanguagePacks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val progressList: StateFlow<List<LearningProgressEntity>> = dao.getLearningProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profile: StateFlow<LearningProfileEntity> = dao.getLearningProfile()
        .map { it ?: LearningProfileEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LearningProfileEntity())

    private val _tutorState = MutableStateFlow(TutorChatState())
    val tutorState: StateFlow<TutorChatState> = _tutorState.asStateFlow()

    private val _packMessage = MutableStateFlow<String?>(null)
    val packMessage: StateFlow<String?> = _packMessage.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertGlossaryTermsIfAbsent(IslamicGlossaryCatalog.seedTerms())
            dao.insertLanguagePacksIfAbsent(IslamicGlossaryCatalog.seedLanguagePacks())
            dao.insertTranslationRecordsIfAbsent(IslamicGlossaryCatalog.seedTranslationRecords())
            if (dao.getLearningProfileOnce() == null) {
                dao.upsertLearningProfile(LearningProfileEntity())
            }
        }
    }

    fun clearPackMessage() {
        _packMessage.value = null
    }

    fun updateLearningPreferences(targetLanguageCode: String, level: LearningLevel, dailyGoalXp: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = dao.getLearningProfileOnce() ?: LearningProfileEntity()
            dao.upsertLearningProfile(
                current.copy(
                    targetLanguageCode = targetLanguageCode,
                    level = level.key,
                    dailyGoalXp = dailyGoalXp.coerceIn(10, 200),
                    updatedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun recordLessonCompletion(lesson: LanguageLesson, score: Int, totalQuestions: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val prev = dao.getLearningProgressById(lesson.id)
            val safeTotal = totalQuestions.coerceAtLeast(1)
            val passed = score * 2 >= safeTotal
            val earnedXp = if (passed) lesson.xpReward + (if (score == safeTotal) 5 else 0) else 5

            val updatedProgress = LearningProgressEntity(
                lessonId = lesson.id,
                programmeCode = lesson.programmeCode,
                level = lesson.level.key,
                completed = (prev?.completed == true) || passed,
                bestScore = maxOf(prev?.bestScore ?: 0, score),
                totalQuestions = safeTotal,
                xpEarned = maxOf(prev?.xpEarned ?: 0, earnedXp),
                attempts = (prev?.attempts ?: 0) + 1,
                completedAt = if (passed) now else prev?.completedAt,
            )
            dao.upsertLearningProgress(updatedProgress)

            val allProgress = dao.getLearningProgressOnce()
            val totalXp = allProgress.sumOf { it.xpEarned }
            val completedCount = allProgress.count { it.completed }
            val islamicCompleted = allProgress.count { it.completed && it.programmeCode == "islamic_ar" }

            val today = dateKey(now)
            val yesterday = dateKey(now - 86_400_000L)
            val curProfile = dao.getLearningProfileOnce() ?: LearningProfileEntity()

            val newStreak = when (curProfile.lastPracticeDate) {
                today -> curProfile.currentStreak.coerceAtLeast(1)
                yesterday -> curProfile.currentStreak + 1
                else -> 1
            }
            val newTodayXp = if (curProfile.lastPracticeDate == today) curProfile.todayXp + earnedXp else earnedXp

            val unlockedBadges = LanguageLearningCatalog.badges
                .filter { it.requiredCondition(totalXp, completedCount, newStreak, islamicCompleted) }
                .map { it.id }

            val earnedCerts = LanguageLearningCatalog.programmes
                .filter { prog ->
                    val progLessons = LanguageLearningCatalog.lessonsFor(prog.code)
                    progLessons.isNotEmpty() && progLessons.all { pl ->
                        allProgress.any { it.lessonId == pl.id && it.completed }
                    }
                }
                .map { it.code }

            dao.upsertLearningProfile(
                curProfile.copy(
                    totalXp = totalXp,
                    currentStreak = newStreak,
                    longestStreak = maxOf(curProfile.longestStreak, newStreak),
                    lastPracticeDate = today,
                    todayXp = newTodayXp,
                    unlockedBadgesCsv = unlockedBadges.joinToString(","),
                    earnedCertificatesCsv = earnedCerts.joinToString(","),
                    updatedAt = now,
                )
            )
        }
    }

    fun downloadLanguagePack(language: LanguageDefinition, overrides: Map<String, String>) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val glossaryTerms = dao.getIslamicGlossaryOnce().ifEmpty { IslamicGlossaryCatalog.seedTerms() }
                    val existing = dao.getLanguagePacksOnce().firstOrNull { it.languageCode.equals(language.code, ignoreCase = true) }
                    val nextVer = (existing?.version ?: 0) + 1
                    val savedPack = TranslationEngine.saveOfflineLanguagePackToStorage(
                        context = appContext,
                        language = language,
                        overrides = overrides,
                        glossary = glossaryTerms,
                        version = nextVer,
                    )
                    dao.upsertLanguagePack(savedPack)
                    savedPack
                }
            }.onSuccess { saved ->
                _packMessage.value = "Downloaded offline pack for ${saved.displayName} (v${saved.version}, ${saved.entryCount} entries)."
            }.onFailure { err ->
                _packMessage.value = "Could not save offline pack: ${err.message ?: "storage error"}"
            }
        }
    }

    fun askAiTutor(rawPrompt: String, uiLanguageCode: String, learningLanguageTitle: String) {
        executeTutorPrompt(rawPrompt, uiLanguageCode, learningLanguageTitle, isRetry = false)
    }

    fun retryTutor(uiLanguageCode: String, learningLanguageTitle: String) {
        val last = _tutorState.value.lastFailedPrompt ?: return
        executeTutorPrompt(last, uiLanguageCode, learningLanguageTitle, isRetry = true)
    }

    private fun executeTutorPrompt(
        rawPrompt: String,
        uiLanguageCode: String,
        learningLanguageTitle: String,
        isRetry: Boolean,
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _tutorState.value.isLoading) return

        val isOnline = connectivityProvider.refreshNow().isOnline
        if (!isOnline) {
            _tutorState.update {
                it.copy(
                    error = "You are offline. The AI Language Tutor requires an internet connection. Offline lessons, quizzes, glossary, and downloaded language packs remain available.",
                    lastFailedPrompt = prompt,
                )
            }
            return
        }

        val uiLang = AppLanguage.fromCode(uiLanguageCode)
        val currentMsgs = _tutorState.value.messages
        val trailingMatch = isRetry && currentMsgs.lastOrNull()?.let { it.isUser && it.text == prompt } == true
        val history = if (trailingMatch) currentMsgs.dropLast(1) else currentMsgs

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = prompt,
            language = uiLang,
        )
        val assistantId = UUID.randomUUID().toString()

        _tutorState.update {
            it.copy(
                messages = if (trailingMatch) it.messages else it.messages + userMsg,
                isLoading = true,
                error = null,
                lastFailedPrompt = null,
            )
        }

        viewModelScope.launch {
            val tutorPrompt = "[COAP AI LANGUAGE TUTOR] Learner is studying: $learningLanguageTitle. " +
                "Explain clearly in ${uiLang.displayName} (${uiLang.nativeName}). " +
                "Provide practical vocabulary, grammar tips, short examples, pronunciation hints, and gentle corrections. " +
                "Never alter authentic Qur’anic Arabic text; label translations clearly.\n\nLearner question: $prompt"
            runCatching {
                aiClient.sendMessageStream(
                    historyMessages = history,
                    userPrompt = tutorPrompt,
                    language = uiLang,
                    onChunk = { partial ->
                        _tutorState.update { cur ->
                            val exists = cur.messages.any { it.id == assistantId }
                            val updated = if (exists) {
                                cur.messages.map { m -> if (m.id == assistantId) m.copy(text = partial, isStreaming = true) else m }
                            } else {
                                cur.messages + ChatMessage(id = assistantId, isUser = false, text = partial, language = uiLang, isStreaming = true)
                            }
                            cur.copy(messages = updated)
                        }
                    },
                )
            }.onSuccess { finalText ->
                _tutorState.update { cur ->
                    val clean = finalText.trim()
                    if (clean.isEmpty()) {
                        cur.copy(
                            messages = cur.messages.filterNot { it.id == assistantId },
                            isLoading = false,
                            error = "The AI Tutor returned an empty response. Please tap Retry.",
                            lastFailedPrompt = prompt,
                        )
                    } else {
                        val exists = cur.messages.any { it.id == assistantId }
                        val updated = if (exists) {
                            cur.messages.map { m ->
                                if (m.id == assistantId) m.copy(text = clean, isStreaming = false, isAiGenerated = true) else m
                            }
                        } else {
                            cur.messages + ChatMessage(id = assistantId, isUser = false, text = clean, language = uiLang, isStreaming = false, isAiGenerated = true)
                        }
                        cur.copy(messages = updated, isLoading = false, error = null, lastFailedPrompt = null)
                    }
                }
            }.onFailure { err ->
                val message = when (err) {
                    is FirebaseNotInitializedException -> err.message.orEmpty().ifBlank {
                        FirebaseBootstrap.userFriendlyMessage(err.status)
                    }
                    else -> {
                        val lower = err.message.orEmpty().lowercase()
                        when {
                            "firebaseapp" in lower || "not initialized" in lower ->
                                "COAP AI Tutor is unavailable because cloud AI is not configured in this APK build. All offline language lessons remain available."
                            "403" in lower || "app check" in lower ->
                                "Cloud verification (App Check) rejected this request. Please verify the official build configuration and retry."
                            else -> "Unable to reach the AI Language Tutor right now. Please check connectivity and tap Retry."
                        }
                    }
                }
                _tutorState.update { cur ->
                    cur.copy(
                        messages = cur.messages.filterNot { it.id == assistantId },
                        isLoading = false,
                        error = message,
                        lastFailedPrompt = prompt,
                    )
                }
            }
        }
    }

    fun clearTutorChat() {
        _tutorState.value = TutorChatState()
    }

    companion object {
        fun dateKey(timeMs: Long): String {
            val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
            return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(cal.timeInMillis))
        }

        fun calculateStreakTest(lastDate: String, today: String, yesterday: String, currentStreak: Int): Int =
            when (lastDate) {
                today -> currentStreak.coerceAtLeast(1)
                yesterday -> currentStreak + 1
                else -> 1
            }

        fun availableLanguages(custom: List<LanguageDefinition>): List<LanguageDefinition> =
            BuiltInLanguages + custom.filter { c -> BuiltInLanguages.none { it.code.equals(c.code, ignoreCase = true) } }
    }

    class Factory(
        private val appContext: Context,
        private val dao: CoapDao,
        private val connectivityProvider: ConnectivityProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LanguageLearningViewModel(
                appContext = appContext.applicationContext ?: appContext,
                dao = dao,
                connectivityProvider = connectivityProvider,
            ) as T
        }
    }
}
