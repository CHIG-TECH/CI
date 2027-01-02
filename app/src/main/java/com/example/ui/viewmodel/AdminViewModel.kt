package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountStatus
import com.example.data.model.AdminAppConfig
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminRole
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AdminUserEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.ContentDomain
import com.example.data.model.DownloadStatus
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.LanguagePackEntity
import com.example.data.model.LearningProfileEntity
import com.example.data.model.LearningProgressEntity
import com.example.data.model.PublishStatus
import com.example.data.model.SyncStatus
import com.example.data.model.TranslationProviderConfig
import com.example.data.model.TranslationProviderType
import com.example.data.model.TranslationRecordEntity
import com.example.data.model.TranslationStatus
import com.example.data.repository.AdminRepository
import com.example.data.repository.AdminSession
import com.example.data.repository.CoapRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminFeedback(
    val message: String,
    val isError: Boolean = false,
)

class AdminViewModel(
    private val adminRepository: AdminRepository,
    private val coapRepository: CoapRepository,
) : ViewModel() {

    private val _session = MutableStateFlow<AdminSession?>(null)
    val session: StateFlow<AdminSession?> = _session.asStateFlow()

    private val _hasSuperAdmin = MutableStateFlow<Boolean?>(null)
    val hasSuperAdmin: StateFlow<Boolean?> = _hasSuperAdmin.asStateFlow()

    private val _feedback = MutableStateFlow<AdminFeedback?>(null)
    val feedback: StateFlow<AdminFeedback?> = _feedback.asStateFlow()

    private val _oneTimeRecoveryCode = MutableStateFlow<String?>(null)
    val oneTimeRecoveryCode: StateFlow<String?> = _oneTimeRecoveryCode.asStateFlow()

    private val _exportedBackupJson = MutableStateFlow<String?>(null)
    val exportedBackupJson: StateFlow<String?> = _exportedBackupJson.asStateFlow()

    val users: StateFlow<List<AdminUserEntity>> = adminRepository.users
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val content: StateFlow<List<AdminContentEntity>> = adminRepository.content
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<List<AdminSettingEntity>> = adminRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appConfig: StateFlow<AdminAppConfig> = adminRepository.appConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminAppConfig())

    val publishedAnnouncements: StateFlow<List<AdminContentEntity>> = adminRepository.publishedAnnouncements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogs: StateFlow<List<AuditLogEntity>> = adminRepository.auditLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val translationRecords: StateFlow<List<TranslationRecordEntity>> = adminRepository.translationRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val islamicGlossary: StateFlow<List<IslamicGlossaryTermEntity>> = adminRepository.islamicGlossary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val languagePacks: StateFlow<List<LanguagePackEntity>> = adminRepository.languagePacks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learningProgress: StateFlow<List<LearningProgressEntity>> = adminRepository.learningProgress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val learningProfile: StateFlow<LearningProfileEntity?> = adminRepository.learningProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val translationProviderConfig: StateFlow<TranslationProviderConfig> = adminRepository.translationProviderConfig
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TranslationProviderConfig())

    val dashboardStats: StateFlow<AdminDashboardStats> = combine(
        content,
        users,
        auditLogs,
        coapRepository.downloads,
        combine(
            coapRepository.syncQueue,
            coapRepository.bookmarks,
            coapRepository.notes,
            coapRepository.stageProgress,
        ) { queue, bookmarks, notes, progress ->
            LearnerMetrics(
                pendingSync = queue.count { it.status == SyncStatus.PENDING || it.status == SyncStatus.FAILED },
                bookmarkCount = bookmarks.size,
                noteCount = notes.size,
                lessonsDone = progress.sumOf { p ->
                    p.completedLessonIds.split(",").count { it.isNotBlank() }
                },
                quizzesPassed = progress.count { it.quizScore >= 0 && it.quizTotal > 0 && it.quizScore * 2 >= it.quizTotal },
            )
        },
    ) { items, accts, logs, dls, learner ->
        val completedDls = dls.filter { it.status == DownloadStatus.COMPLETED }
        AdminDashboardStats(
            totalContent = items.size,
            publishedCount = items.count { it.status == PublishStatus.PUBLISHED.key },
            reviewQueueCount = items.count { it.status == PublishStatus.IN_REVIEW.key },
            scheduledCount = items.count { it.status == PublishStatus.SCHEDULED.key },
            draftCount = items.count { it.status == PublishStatus.DRAFT.key },
            archivedCount = items.count { it.status == PublishStatus.ARCHIVED.key },
            offlineApprovedCount = items.count { it.isOfflineApproved && it.status == PublishStatus.PUBLISHED.key },
            totalUsers = accts.size,
            adminCount = accts.count { AdminRole.fromKey(it.role) != AdminRole.USER },
            suspendedUsers = accts.count { it.status == AccountStatus.SUSPENDED.key },
            mentorshipCount = items.count { it.domain == ContentDomain.MENTORSHIP.key },
            dawahReportsCount = items.count { it.domain == ContentDomain.DAWAH_REPORT.key },
            announcementsCount = items.count { it.domain == ContentDomain.ANNOUNCEMENT.key && it.status == PublishStatus.PUBLISHED.key },
            completedDownloadsCount = completedDls.size,
            downloadedStorageBytes = completedDls.sumOf { it.downloadedBytes },
            pendingSyncQueueCount = learner.pendingSync,
            totalLearnerBookmarks = learner.bookmarkCount,
            totalLearnerNotes = learner.noteCount,
            totalLessonsCompleted = learner.lessonsDone,
            totalQuizzesPassed = learner.quizzesPassed,
            totalAuditEvents = logs.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminDashboardStats())

    private data class LearnerMetrics(
        val pendingSync: Int,
        val bookmarkCount: Int,
        val noteCount: Int,
        val lessonsDone: Int,
        val quizzesPassed: Int,
    )

    init {
        viewModelScope.launch {
            adminRepository.ensureSeeded()
            _hasSuperAdmin.value = adminRepository.hasSuperAdmin()
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun dismissRecoveryCode() {
        _oneTimeRecoveryCode.value = null
    }

    fun dismissExportedBackup() {
        _exportedBackupJson.value = null
    }

    fun claimSuperAdmin(fullName: String, email: String, passphrase: String, confirm: String) {
        if (passphrase != confirm) {
            _feedback.value = AdminFeedback("Passphrases do not match.", isError = true)
            return
        }
        viewModelScope.launch {
            adminRepository.claimInitialSuperAdmin(fullName, email, passphrase)
                .onSuccess { result ->
                    _hasSuperAdmin.value = true
                    _session.value = result.session
                    _oneTimeRecoveryCode.value = result.recoveryCodePlainOnce
                    _feedback.value = AdminFeedback("Super Administrator account created. Save your recovery code safely.")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Setup failed.", isError = true)
                }
        }
    }

    fun registerAccount(fullName: String, email: String, passphrase: String, confirm: String) {
        if (passphrase != confirm) {
            _feedback.value = AdminFeedback("Passphrases do not match.", isError = true)
            return
        }
        viewModelScope.launch {
            adminRepository.registerPublicAccount(fullName, email, passphrase)
                .onSuccess { result ->
                    _session.value = result.session
                    _oneTimeRecoveryCode.value = result.recoveryCodePlainOnce
                    _feedback.value = AdminFeedback("Account created! Welcome, ${result.session.fullName}. Save your recovery code safely.")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Account creation failed.", isError = true)
                }
        }
    }

    fun updateOwnProfile(fullName: String, department: String, notes: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.updateOwnProfile(actor, fullName, department, notes)
                .onSuccess { updated ->
                    _session.value = updated
                    _feedback.value = AdminFeedback("Your profile details were updated.")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Could not update profile.", isError = true)
                }
        }
    }

    fun signIn(email: String, passphrase: String) {
        viewModelScope.launch {
            adminRepository.signIn(email, passphrase)
                .onSuccess { active ->
                    _session.value = active
                    _feedback.value = AdminFeedback("Welcome back, ${active.fullName} (${active.role.label}).")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Sign-in failed.", isError = true)
                }
        }
    }

    fun recoverAccount(email: String, recoveryCode: String, newPassphrase: String, confirm: String) {
        if (newPassphrase != confirm) {
            _feedback.value = AdminFeedback("New passphrases do not match.", isError = true)
            return
        }
        viewModelScope.launch {
            adminRepository.recoverAccount(email, recoveryCode, newPassphrase)
                .onSuccess { nextRecovery ->
                    _oneTimeRecoveryCode.value = nextRecovery
                    _feedback.value = AdminFeedback("Passphrase reset. Save your new one-time recovery code.")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Recovery failed.", isError = true)
                }
        }
    }

    fun signOut() {
        val current = _session.value ?: return
        _session.value = null
        viewModelScope.launch {
            adminRepository.signOut(current)
            _feedback.value = AdminFeedback("Signed out securely.")
        }
    }

    fun deleteOwnAccount(confirmationPassphrase: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.deleteOwnAccount(actor, confirmationPassphrase)
                .onSuccess {
                    _session.value = null
                    _feedback.value = AdminFeedback("Your account was permanently deleted.")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Account deletion failed.", isError = true)
                }
        }
    }

    fun saveContent(item: AdminContentEntity) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.saveContent(actor, item)
                .onSuccess { saved ->
                    _feedback.value = AdminFeedback("Saved '${saved.title}' (${saved.status}).")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Failed to save item.", isError = true)
                }
        }
    }

    fun transitionContentStatus(contentId: String, status: PublishStatus, scheduledAt: Long? = null) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.transitionContentStatus(actor, contentId, status, scheduledAt)
                .onSuccess {
                    _feedback.value = AdminFeedback("Status updated to ${status.label}.")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Status change blocked.", isError = true)
                }
        }
    }

    fun deleteContent(contentId: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.deleteContent(actor, contentId)
                .onSuccess { _feedback.value = AdminFeedback("Content item deleted.") }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Delete blocked.", isError = true) }
        }
    }

    fun saveUser(
        existingId: String?,
        fullName: String,
        email: String,
        role: AdminRole,
        status: AccountStatus,
        department: String,
        notes: String,
        newPassphrase: String?,
    ) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.saveUser(actor, existingId, fullName, email, role, status, department, notes, newPassphrase)
                .onSuccess { recoveryCode ->
                    if (recoveryCode != null) _oneTimeRecoveryCode.value = recoveryCode
                    _feedback.value = AdminFeedback("Account saved for $email (${role.label}).")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Could not save account.", isError = true)
                }
        }
    }

    fun deleteUser(userId: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.deleteUser(actor, userId)
                .onSuccess { _feedback.value = AdminFeedback("Account removed.") }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Could not remove account.", isError = true) }
        }
    }

    fun updateSetting(setting: AdminSettingEntity, newValue: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.updateSetting(
                actor = actor,
                key = setting.key,
                value = newValue,
                category = setting.category,
                label = setting.label,
                description = setting.description,
            )
                .onSuccess { _feedback.value = AdminFeedback("Updated ${setting.label}.") }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Setting update denied.", isError = true) }
        }
    }

    fun addCustomLanguage(code: String, displayName: String, nativeName: String, isRtl: Boolean) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.addCustomLanguage(actor, code, displayName, nativeName, isRtl)
                .onSuccess { lang ->
                    _feedback.value = AdminFeedback("Added language ${lang.displayName} (${lang.code}).")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Could not add language.", isError = true)
                }
        }
    }

    fun removeCustomLanguage(code: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.removeCustomLanguage(actor, code)
                .onSuccess { _feedback.value = AdminFeedback("Removed custom language ($code).") }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Could not remove language.", isError = true) }
        }
    }

    fun setDefaultLanguage(code: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.setDefaultLanguage(actor, code)
                .onSuccess { _feedback.value = AdminFeedback("Default app language set to ${code.uppercase()}.") }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Could not set default language.", isError = true) }
        }
    }

    fun publishTranslationOverride(langCode: String, key: String, translatedText: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.publishTranslationOverride(actor, langCode, key, translatedText)
                .onSuccess {
                    val msg = if (translatedText.isBlank()) "Reset '$key' to default." else "Published translation for '$key' ($langCode)."
                    _feedback.value = AdminFeedback(msg)
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Could not publish translation.", isError = true)
                }
        }
    }

    fun saveTranslationWorkflow(
        key: String,
        englishText: String,
        chichewaText: String,
        arabicText: String,
        status: TranslationStatus,
        provider: TranslationProviderType = TranslationProviderType.INTERNAL_DB,
        note: String = "",
    ) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.saveTranslationRecordWorkflow(
                actor = actor,
                translationKey = key,
                englishText = englishText,
                chichewaText = chichewaText,
                arabicText = arabicText,
                newStatus = status,
                provider = provider,
                note = note,
            )
                .onSuccess { rec ->
                    _feedback.value = AdminFeedback("Saved '$key' as ${status.label} (v${rec.version}).")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Translation update denied.", isError = true)
                }
        }
    }

    fun saveGlossaryTerm(term: IslamicGlossaryTermEntity) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.saveGlossaryTerm(actor, term)
                .onSuccess { _feedback.value = AdminFeedback("Saved glossary term '${it.englishTerm}'.") }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Glossary update denied.", isError = true) }
        }
    }

    fun saveTranslationProviderConfig(config: TranslationProviderConfig) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.updateTranslationProviderConfig(actor, config)
                .onSuccess { _feedback.value = AdminFeedback("Translation provider settings updated.") }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Could not update provider settings.", isError = true) }
        }
    }

    fun exportBackup() {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.exportBackupBundle(actor)
                .onSuccess { json ->
                    _exportedBackupJson.value = json
                    _feedback.value = AdminFeedback("Backup bundle generated (credentials stripped safely).")
                }
                .onFailure { err ->
                    _feedback.value = AdminFeedback(err.message ?: "Export failed.", isError = true)
                }
        }
    }

    fun importBackup(rawJson: String) {
        val actor = _session.value ?: return
        viewModelScope.launch {
            adminRepository.importBackupBundle(actor, rawJson)
                .onSuccess { msg -> _feedback.value = AdminFeedback(msg) }
                .onFailure { err -> _feedback.value = AdminFeedback(err.message ?: "Invalid backup bundle.", isError = true) }
        }
    }

    class Factory(
        private val adminRepository: AdminRepository,
        private val coapRepository: CoapRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AdminViewModel(adminRepository, coapRepository) as T
        }
    }
}
