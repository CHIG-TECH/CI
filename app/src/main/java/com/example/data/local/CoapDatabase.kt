package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.BookmarkEntity
import com.example.data.model.NoteEntity
import com.example.data.model.QuranProgressEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.StageProgressEntity
import com.example.data.model.StudyTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CoapDao {
    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    fun getBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun getNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Int)

    @Query("SELECT * FROM stage_progress ORDER BY stageNumber ASC")
    fun getStageProgress(): Flow<List<StageProgressEntity>>

    @Query("SELECT * FROM stage_progress WHERE stageNumber = :stageNumber LIMIT 1")
    suspend fun getStageProgressOnce(stageNumber: Int): StageProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStageProgress(progress: StageProgressEntity)

    @Query("SELECT * FROM reminders ORDER BY id DESC")
    fun getReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: Int)

    @Query("SELECT * FROM quran_progress ORDER BY surahNumber ASC")
    fun getQuranProgress(): Flow<List<QuranProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuranProgress(item: QuranProgressEntity)

    @Query("SELECT * FROM study_tasks ORDER BY id DESC")
    fun getStudyTasks(): Flow<List<StudyTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyTask(task: StudyTaskEntity)

    @Query("DELETE FROM study_tasks WHERE id = :id")
    suspend fun deleteStudyTask(id: Int)

    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM notes")
    suspend fun clearNotes()

    @Query("DELETE FROM stage_progress")
    suspend fun clearStageProgress()

    @Query("DELETE FROM reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM quran_progress")
    suspend fun clearQuranProgress()

    @Query("DELETE FROM study_tasks")
    suspend fun clearStudyTasks()
}

@Database(
    entities = [
        BookmarkEntity::class,
        NoteEntity::class,
        StageProgressEntity::class,
        ReminderEntity::class,
        QuranProgressEntity::class,
        StudyTaskEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class CoapDatabase : RoomDatabase() {
    abstract fun coapDao(): CoapDao

    companion object {
        @Volatile
        private var instance: CoapDatabase? = null

        fun getInstance(context: Context): CoapDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoapDatabase::class.java,
                    "coap_local.db",
                ).build().also { instance = it }
            }
        }
    }
}
