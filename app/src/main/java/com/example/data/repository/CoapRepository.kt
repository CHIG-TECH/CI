package com.example.data.repository

import com.example.data.local.CoapDao
import com.example.data.local.LocalPreferences
import com.example.data.model.AppLanguage
import com.example.data.model.BookmarkEntity
import com.example.data.model.NoteEntity
import com.example.data.model.QuranProgressEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.StageProgressEntity
import com.example.data.model.StudyTaskEntity
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesState
import kotlinx.coroutines.flow.Flow

class CoapRepository(
    private val dao: CoapDao,
    private val preferences: LocalPreferences,
) {
    val userPreferences: Flow<UserPreferencesState> = preferences.preferences
    val bookmarks: Flow<List<BookmarkEntity>> = dao.getBookmarks()
    val notes: Flow<List<NoteEntity>> = dao.getNotes()
    val stageProgress: Flow<List<StageProgressEntity>> = dao.getStageProgress()
    val reminders: Flow<List<ReminderEntity>> = dao.getReminders()
    val quranProgress: Flow<List<QuranProgressEntity>> = dao.getQuranProgress()
    val studyTasks: Flow<List<StudyTaskEntity>> = dao.getStudyTasks()

    suspend fun setLanguage(language: AppLanguage) = preferences.setLanguage(language)
    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)
    suspend fun setFontScale(scale: Float) = preferences.setFontScale(scale)
    suspend fun setNotificationsEnabled(enabled: Boolean) = preferences.setNotificationsEnabled(enabled)
    suspend fun setTasbih(count: Int, target: Int, phraseIndex: Int) =
        preferences.setTasbih(count, target, phraseIndex)

    suspend fun recordRecentModule(moduleId: String) = preferences.recordRecentModule(moduleId)

    suspend fun toggleBookmark(item: BookmarkEntity, currentlySaved: Boolean) {
        if (currentlySaved) {
            dao.deleteBookmark(item.id)
        } else {
            dao.upsertBookmark(item)
        }
    }

    suspend fun removeBookmark(id: String) = dao.deleteBookmark(id)

    suspend fun saveNote(title: String, content: String, category: String = "Study") {
        dao.upsertNote(
            NoteEntity(
                title = title.trim(),
                content = content.trim(),
                category = category,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteNote(id: Int) = dao.deleteNote(id)

    suspend fun toggleLessonComplete(stageNumber: Int, lessonId: String, totalLessonsInStage: Int) {
        val current = dao.getStageProgressOnce(stageNumber) ?: StageProgressEntity(stageNumber)
        val ids = current.completedLessonIds
            .split(",")
            .filter { it.isNotBlank() }
            .toMutableSet()
        if (!ids.add(lessonId)) {
            ids.remove(lessonId)
        }
        val completedAt = if (ids.size >= totalLessonsInStage && current.quizScore >= 0) {
            current.completedAt ?: System.currentTimeMillis()
        } else {
            current.completedAt
        }
        dao.upsertStageProgress(
            current.copy(
                completedLessonIds = ids.joinToString(","),
                completedAt = completedAt,
            )
        )
    }

    suspend fun saveQuizResult(stageNumber: Int, score: Int, total: Int) {
        val current = dao.getStageProgressOnce(stageNumber) ?: StageProgressEntity(stageNumber)
        val bestScore = maxOf(current.quizScore, score)
        dao.upsertStageProgress(
            current.copy(
                quizScore = bestScore,
                quizTotal = total,
                completedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun saveReflection(stageNumber: Int, text: String) {
        val current = dao.getStageProgressOnce(stageNumber) ?: StageProgressEntity(stageNumber)
        dao.upsertStageProgress(current.copy(reflectionNotes = text))
    }

    suspend fun addReminder(title: String, timeLabel: String, dayGroup: String, category: String) {
        dao.upsertReminder(
            ReminderEntity(
                title = title.trim(),
                timeLabel = timeLabel.trim(),
                dayGroup = dayGroup,
                category = category,
            )
        )
    }

    suspend fun toggleReminderDone(reminder: ReminderEntity) {
        dao.upsertReminder(reminder.copy(isDone = !reminder.isDone))
    }

    suspend fun deleteReminder(id: Int) = dao.deleteReminder(id)

    suspend fun toggleSurahCompleted(surahNumber: Int, currentlyCompleted: Boolean) {
        dao.upsertQuranProgress(
            QuranProgressEntity(
                surahNumber = surahNumber,
                isCompleted = !currentlyCompleted,
                lastReadAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun addStudyTask(title: String, dayLabel: String, minutes: Int) {
        dao.upsertStudyTask(
            StudyTaskEntity(
                title = title.trim(),
                dayLabel = dayLabel,
                minutes = minutes.coerceIn(5, 240),
            )
        )
    }

    suspend fun toggleStudyTaskDone(task: StudyTaskEntity) {
        dao.upsertStudyTask(task.copy(isCompleted = !task.isCompleted))
    }

    suspend fun deleteStudyTask(id: Int) = dao.deleteStudyTask(id)

    suspend fun resetAllLocalData() {
        dao.clearBookmarks()
        dao.clearNotes()
        dao.clearStageProgress()
        dao.clearReminders()
        dao.clearQuranProgress()
        dao.clearStudyTasks()
        preferences.clearAll()
    }
}
