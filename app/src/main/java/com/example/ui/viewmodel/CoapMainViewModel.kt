package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineSyncPrefs
import com.example.data.model.AppLanguage
import com.example.data.model.AtawhidCurriculum
import com.example.data.model.BookmarkEntity
import com.example.data.model.DownloadEntity
import com.example.data.model.NetworkStatus
import com.example.data.model.NoteEntity
import com.example.data.model.QuranProgressEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.StageProgressEntity
import com.example.data.model.StorageSummary
import com.example.data.model.StudyTaskEntity
import com.example.data.model.SyncQueueEntity
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesState
import com.example.data.repository.CoapRepository
import com.example.offline.ConnectivityProvider
import com.example.ui.navigation.CoapOverlayScreen
import com.example.ui.navigation.CoapTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CoapMainViewModel(
    private val repository: CoapRepository,
    private val connectivityProvider: ConnectivityProvider,
) : ViewModel() {

    val preferences: StateFlow<UserPreferencesState> = repository.userPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    val offlineSyncPrefs: StateFlow<OfflineSyncPrefs> = repository.offlineSyncPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OfflineSyncPrefs())

    val networkStatus: StateFlow<NetworkStatus> = connectivityProvider.networkStatus

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stageProgress: StateFlow<List<StageProgressEntity>> = repository.stageProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quranProgress: StateFlow<List<QuranProgressEntity>> = repository.quranProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val studyTasks: StateFlow<List<StudyTaskEntity>> = repository.studyTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncQueue: StateFlow<List<SyncQueueEntity>> = repository.syncQueue
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _storageSummary = MutableStateFlow(StorageSummary())
    val storageSummary: StateFlow<StorageSummary> = _storageSummary.asStateFlow()

    private val _selectedTab = MutableStateFlow(CoapTab.HOME)
    val selectedTab: StateFlow<CoapTab> = _selectedTab.asStateFlow()

    private val _overlayStack = MutableStateFlow<List<CoapOverlayScreen>>(emptyList())
    val overlayStack: StateFlow<List<CoapOverlayScreen>> = _overlayStack.asStateFlow()

    private var wasOnline = connectivityProvider.networkStatus.value.isOnline

    init {
        viewModelScope.launch {
            repository.ensureStarterPacksSeeded()
            refreshStorageSummary()
        }
        viewModelScope.launch {
            downloads.collect {
                refreshStorageSummary()
            }
        }
        // Automatically retry eligible downloads and sync queue when returning online
        viewModelScope.launch {
            connectivityProvider.networkStatus.collect { status ->
                if (!wasOnline && status.isOnline) {
                    repository.retryPendingDownloadsAndSync(
                        isOnline = true,
                        wifiOnly = offlineSyncPrefs.value.wifiOnlyDownloads,
                    )
                }
                wasOnline = status.isOnline
            }
        }
    }

    fun refreshStorageSummary() {
        viewModelScope.launch {
            _storageSummary.value = repository.getStorageSummary()
        }
    }

    fun triggerSyncNow() {
        val status = connectivityProvider.refreshNow()
        viewModelScope.launch {
            repository.retryPendingDownloadsAndSync(
                isOnline = status.isOnline,
                wifiOnly = offlineSyncPrefs.value.wifiOnlyDownloads,
            )
            refreshStorageSummary()
        }
    }

    fun downloadResource(id: String) {
        viewModelScope.launch {
            repository.downloadResource(
                id = id,
                wifiOnly = offlineSyncPrefs.value.wifiOnlyDownloads,
                useWorkManager = true,
            )
            refreshStorageSummary()
        }
    }

    fun pauseDownload(id: String) {
        viewModelScope.launch {
            repository.pauseDownload(id)
            refreshStorageSummary()
        }
    }

    fun cancelDownload(id: String) {
        viewModelScope.launch {
            repository.cancelDownload(id)
            refreshStorageSummary()
        }
    }

    fun deleteDownload(id: String) {
        viewModelScope.launch {
            repository.deleteDownload(id)
            refreshStorageSummary()
        }
    }

    fun cleanTempFiles() {
        viewModelScope.launch {
            repository.cleanTempFiles()
            refreshStorageSummary()
        }
    }

    fun setWifiOnlyDownloads(wifiOnly: Boolean) {
        viewModelScope.launch { repository.setWifiOnlyDownloads(wifiOnly) }
    }

    suspend fun readOfflineResourceText(localPath: String?): String? {
        return repository.readOfflineResourceText(localPath)
    }

    fun selectTab(tab: CoapTab) {
        _overlayStack.value = emptyList()
        _selectedTab.value = tab
    }

    fun openOverlay(screen: CoapOverlayScreen) {
        if (screen is CoapOverlayScreen.ModuleDetail) {
            viewModelScope.launch { repository.recordRecentModule(screen.moduleId) }
        }
        _overlayStack.value = _overlayStack.value + screen
    }

    fun popOverlay() {
        val current = _overlayStack.value
        if (current.isNotEmpty()) {
            _overlayStack.value = current.dropLast(1)
        }
    }

    fun setLanguage(language: AppLanguage) {
        setLanguageCode(language.code)
    }

    fun setLanguageCode(code: String) {
        viewModelScope.launch { repository.setLanguageCode(code) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { repository.setFontScale(scale) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setDashboardWidgetVisibility(
        showDailyVerse: Boolean? = null,
        showDailyHadith: Boolean? = null,
        showPrayerNotice: Boolean? = null,
        showEventsWidget: Boolean? = null,
    ) {
        viewModelScope.launch {
            repository.setDashboardWidgetVisibility(showDailyVerse, showDailyHadith, showPrayerNotice, showEventsWidget)
        }
    }

    fun setArabicFontScale(scale: Float) {
        viewModelScope.launch { repository.setArabicFontScale(scale) }
    }

    fun setPrayerCalcMethod(method: String) {
        viewModelScope.launch { repository.setPrayerCalcMethod(method) }
    }

    fun setTimezoneLabel(label: String) {
        viewModelScope.launch { repository.setTimezoneLabel(label) }
    }

    fun setQuranReadingTheme(theme: String) {
        viewModelScope.launch { repository.setQuranReadingTheme(theme) }
    }

    fun incrementTasbih() {
        val prefs = preferences.value
        viewModelScope.launch {
            repository.setTasbih(prefs.tasbihCount + 1, prefs.tasbihTarget, prefs.tasbihPhraseIndex)
        }
    }

    fun resetTasbih() {
        val prefs = preferences.value
        viewModelScope.launch {
            repository.setTasbih(0, prefs.tasbihTarget, prefs.tasbihPhraseIndex)
        }
    }

    fun setTasbihTarget(target: Int) {
        val prefs = preferences.value
        viewModelScope.launch {
            repository.setTasbih(prefs.tasbihCount, target, prefs.tasbihPhraseIndex)
        }
    }

    fun selectTasbihPhrase(index: Int) {
        val prefs = preferences.value
        viewModelScope.launch {
            repository.setTasbih(0, prefs.tasbihTarget, index)
        }
    }

    fun toggleBookmark(bookmark: BookmarkEntity) {
        val exists = bookmarks.value.any { it.id == bookmark.id }
        viewModelScope.launch { repository.toggleBookmark(bookmark, exists) }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch { repository.removeBookmark(id) }
    }

    fun saveNote(title: String, content: String, category: String = "Study") {
        if (title.isBlank() && content.isBlank()) return
        viewModelScope.launch {
            repository.saveNote(
                title = title.ifBlank { "Study Note" },
                content = content,
                category = category,
            )
        }
    }

    fun deleteNote(id: Int) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun toggleLessonComplete(stageNumber: Int, lessonId: String) {
        val stage = AtawhidCurriculum.stages.firstOrNull { it.number == stageNumber } ?: return
        viewModelScope.launch {
            repository.toggleLessonComplete(stageNumber, lessonId, stage.lessons.size)
        }
    }

    fun saveQuizResult(stageNumber: Int, score: Int, total: Int) {
        viewModelScope.launch { repository.saveQuizResult(stageNumber, score, total) }
    }

    fun saveReflection(stageNumber: Int, text: String) {
        viewModelScope.launch { repository.saveReflection(stageNumber, text) }
    }

    fun addReminder(title: String, timeLabel: String, dayGroup: String, category: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addReminder(title, timeLabel.ifBlank { "08:00" }, dayGroup, category)
        }
    }

    fun toggleReminderDone(reminder: ReminderEntity) {
        viewModelScope.launch { repository.toggleReminderDone(reminder) }
    }

    fun deleteReminder(id: Int) {
        viewModelScope.launch { repository.deleteReminder(id) }
    }

    fun toggleSurahCompleted(surahNumber: Int) {
        val done = quranProgress.value.firstOrNull { it.surahNumber == surahNumber }?.isCompleted == true
        viewModelScope.launch { repository.toggleSurahCompleted(surahNumber, done) }
    }

    fun addStudyTask(title: String, dayLabel: String, minutes: Int) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.addStudyTask(title, dayLabel, minutes) }
    }

    fun toggleStudyTaskDone(task: StudyTaskEntity) {
        viewModelScope.launch { repository.toggleStudyTaskDone(task) }
    }

    fun deleteStudyTask(id: Int) {
        viewModelScope.launch { repository.deleteStudyTask(id) }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllLocalData()
            repository.ensureStarterPacksSeeded()
            refreshStorageSummary()
        }
    }

    class Factory(
        private val repository: CoapRepository,
        private val connectivityProvider: ConnectivityProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CoapMainViewModel(repository, connectivityProvider) as T
        }
    }
}
