package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val isRtl: Boolean,
) {
    ENGLISH("en", "English", "English", false),
    CHICHEWA("ny", "Chichewa", "Chichewa", false),
    ARABIC("ar", "Arabic", "العربية", true),
    FRENCH("fr", "French", "Français", false),
    PORTUGUESE("pt", "Portuguese", "Português", false),
    SWAHILI("sw", "Swahili", "Kiswahili", false),
    HAUSA("ha", "Hausa", "Hausa", false),
    URDU("ur", "Urdu", "اردو", true),
    INDONESIAN("id", "Indonesian", "Bahasa Indonesia", false),
    TURKISH("tr", "Turkish", "Türkçe", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: ENGLISH
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
}

data class AtawhidLesson(
    val id: String,
    val title: String,
    val arabicKey: String? = null,
    val summary: String,
    val body: List<String>,
    val referenceNote: String,
)

data class QuizQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

data class AtawhidStage(
    val number: Int,
    val letter: String,
    val title: String,
    val arabicTitle: String,
    val subtitle: String,
    val overview: String,
    val learningObjectives: List<String>,
    val lessons: List<AtawhidLesson>,
    val practicalExamples: List<String>,
    val reflectionQuestions: List<String>,
    val assessment: List<QuizQuestion>,
    val dawahNote: String? = null,
)

data class ModuleSectionItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val body: List<String>,
    val arabicAccent: String? = null,
    val badge: String? = null,
    val externalUrl: String? = null,
)

data class CoapModule(
    val id: String,
    val number: Int,
    val title: String,
    val shortTitle: String,
    val arabicTitle: String,
    val category: String,
    val description: String,
    val noticeBanner: String? = null,
    val isDemoData: Boolean = false,
    val sections: List<ModuleSectionItem>,
    val keyHighlights: List<String> = emptyList(),
)

data class DailyReminder(
    val id: String,
    val title: String,
    val arabic: String? = null,
    val message: String,
    val sourceNote: String,
)

data class StepGuideItem(
    val step: Int,
    val title: String,
    val arabicPhrase: String? = null,
    val transliteration: String? = null,
    val instruction: String,
)

data class LibrarySurahItem(
    val number: Int,
    val name: String,
    val arabicName: String,
    val ayahs: Int,
    val revelationType: String,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val type: String, // "atawhid", "module", "section", "lesson", "library"
    val title: String,
    val subtitle: String,
    val targetId: String,
    val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val category: String = "Study",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "stage_progress")
data class StageProgressEntity(
    @PrimaryKey val stageNumber: Int,
    val completedLessonIds: String = "", // comma-separated
    val quizScore: Int = -1,
    val quizTotal: Int = 0,
    val reflectionNotes: String = "",
    val completedAt: Long? = null,
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val timeLabel: String,
    val dayGroup: String,
    val category: String,
    val isDone: Boolean = false,
)

@Entity(tableName = "quran_progress")
data class QuranProgressEntity(
    @PrimaryKey val surahNumber: Int,
    val isCompleted: Boolean = false,
    val lastReadAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "study_tasks")
data class StudyTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val dayLabel: String,
    val minutes: Int = 20,
    val isCompleted: Boolean = false,
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val timestamp: Long = System.currentTimeMillis(),
    val isStreaming: Boolean = false,
    val isAiGenerated: Boolean = !isUser,
)

data class UserPreferencesState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val languageCode: String = language.code,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: Float = 1.0f,
    val tasbihCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihPhraseIndex: Int = 0,
    val localNotificationsEnabled: Boolean = true,
    val recentlyVisitedModuleIds: List<String> = emptyList(),
    // Ultimate Edition personalization (additive defaults)
    val showDailyVerse: Boolean = true,
    val showDailyHadith: Boolean = true,
    val showPrayerNotice: Boolean = true,
    val showEventsWidget: Boolean = true,
    val arabicFontScale: Float = 1.0f,
    val prayerCalcMethod: String = "Local Masjid Timetable (Recommended)",
    val timezoneLabel: String = "Africa/Blantyre (CAT, UTC+2)",
    val quranReadingTheme: String = "default", // default, sepia, night
)

object CoapIdentity {
    const val APP_TITLE = "COAP | DA’AWATUL-RUSUL"
    const val APP_SUBTITLE = "Super App"
    const val ORGANISATION = "COAP — Calling Of All Prophets"
    const val MOTTO = "REVIVING AND SHARING THE TRUTH"
    const val FOUNDER = "Ibrahim Muhammad Chigono"
    const val ESTABLISHED = "2023"
    const val HEADQUARTERS = "Zomba, Malawi"
    const val EMAIL = "coapdaawatulrusul@gmail.com"
    const val WHATSAPP_DISPLAY = "+265 990 068 935"
    const val WHATSAPP_NUMBER = "265990068935"
    const val FACEBOOK_URL = "https://www.facebook.com/Coapdaawtulrusul"
    const val YOUTUBE_URL = "https://www.youtube.com/@COAPDAAWATUL-RUSUL"
    const val TIKTOK_URL = "https://www.tiktok.com/@coap.daawatulrusu"
    const val STATUS_DISCLOSURE =
        "COAP is an emerging Islamic initiative established in 2023 in Zomba, Malawi, currently preparing for formal registration and not yet formally registered."
}
