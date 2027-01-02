package com.example.data.repository

import com.example.admin.AdminBundleSerializer
import com.example.admin.AdminSecurity
import com.example.admin.AdminSeedCatalog
import com.example.data.local.CoapDao
import com.example.data.model.AccountStatus
import com.example.data.model.AdminAppConfig
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminPermission
import com.example.data.model.AdminRole
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AdminUserEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.ContentDomain
import com.example.data.model.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.GlossaryStatus
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.LanguagePackEntity
import com.example.data.model.LearningProfileEntity
import com.example.data.model.LearningProgressEntity
import com.example.data.model.PublishStatus
import com.example.data.model.RolePermissions
import com.example.data.model.TranslationProviderConfig
import com.example.data.model.TranslationProviderType
import com.example.data.model.TranslationRecordEntity
import com.example.data.model.TranslationStatus
import com.example.i18n.BuiltInLanguages
import com.example.i18n.I18nSettingKeys
import com.example.i18n.IslamicGlossaryCatalog
import com.example.i18n.LanguageDefinition
import com.example.i18n.TranslationEngine
import com.example.i18n.TranslationRegistry
import com.example.offline.DownloadStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

data class AdminSession(
    val userId: String,
    val fullName: String,
    val email: String,
    val role: AdminRole,
)

data class SuperAdminClaimResult(
    val session: AdminSession,
    val recoveryCodePlainOnce: String,
)

class AdminRepository(
    private val dao: CoapDao,
    private val storageManager: DownloadStorageManager,
) {
    val users: Flow<List<AdminUserEntity>> = dao.getAdminUsers()
    val content: Flow<List<AdminContentEntity>> = dao.getAdminContent()
    val settings: Flow<List<AdminSettingEntity>> = dao.getAdminSettings()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.getAuditLogs()
    val translationRecords: Flow<List<TranslationRecordEntity>> = dao.getTranslationRecords()
    val islamicGlossary: Flow<List<IslamicGlossaryTermEntity>> = dao.getIslamicGlossary()
    val languagePacks: Flow<List<LanguagePackEntity>> = dao.getLanguagePacks()
    val learningProgress: Flow<List<LearningProgressEntity>> = dao.getLearningProgress()
    val learningProfile: Flow<LearningProfileEntity?> = dao.getLearningProfile()

    val appConfig: Flow<AdminAppConfig> = settings.map { AdminAppConfig.fromSettings(it) }
    val translationProviderConfig: Flow<TranslationProviderConfig> = settings.map {
        TranslationProviderConfig.fromSettings(it)
    }

    val publishedAnnouncements: Flow<List<AdminContentEntity>> = content.map { list ->
        val now = System.currentTimeMillis()
        list.filter {
            it.domain == ContentDomain.ANNOUNCEMENT.key &&
                (it.status == PublishStatus.PUBLISHED.key ||
                    (it.status == PublishStatus.SCHEDULED.key && (it.scheduledAt ?: Long.MAX_VALUE) <= now))
        }.sortedByDescending { it.publishedAt ?: it.updatedAt }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        dao.insertAdminSettingsIfAbsent(AdminSeedCatalog.initialSettings())
        dao.insertAdminContentIfAbsent(AdminSeedCatalog.initialContent())
        dao.insertGlossaryTermsIfAbsent(IslamicGlossaryCatalog.seedTerms())
        dao.insertLanguagePacksIfAbsent(IslamicGlossaryCatalog.seedLanguagePacks())
        dao.insertTranslationRecordsIfAbsent(IslamicGlossaryCatalog.seedTranslationRecords())
        if (dao.getLearningProfileOnce() == null) {
            dao.upsertLearningProfile(LearningProfileEntity())
        }
    }

    suspend fun hasSuperAdmin(): Boolean = withContext(Dispatchers.IO) {
        dao.countActiveSuperAdmins() > 0
    }

    /**
     * One-time bootstrap claim creating the first Super Administrator with a user-chosen
     * passphrase. Locks itself permanently once an active Super Admin exists.
     */
    suspend fun claimInitialSuperAdmin(
        fullName: String,
        email: String,
        passphrase: String,
    ): Result<SuperAdminClaimResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(dao.countActiveSuperAdmins() == 0) {
                "Super Administrator account is already configured."
            }
            val cleanName = AdminSecurity.sanitizeText(fullName, 120)
            val cleanEmail = AdminSecurity.normalizeEmail(email)
            require(cleanName.length >= 2) { "Enter your full name (at least 2 characters)." }
            require(AdminSecurity.isValidEmail(cleanEmail)) { "Enter a valid administrator email address." }
            require(passphrase.length >= 8) { "Passphrase must be at least 8 characters long." }

            val salt = AdminSecurity.generateSalt()
            val hash = AdminSecurity.hashSecret(passphrase, salt)
            val recoveryCode = AdminSecurity.generateRecoveryCode()
            val recoveryHash = AdminSecurity.hashRecoveryCode(recoveryCode)
            val now = System.currentTimeMillis()
            val id = "admin_${UUID.randomUUID().toString().take(12)}"

            val entity = AdminUserEntity(
                id = id,
                fullName = cleanName,
                email = cleanEmail,
                role = AdminRole.SUPER_ADMIN.key,
                status = AccountStatus.ACTIVE.key,
                department = "Executive Leadership",
                notes = "Initial Super Administrator claimed via first-run setup.",
                passwordSalt = salt,
                passwordHash = hash,
                recoveryCodeHash = recoveryHash,
                createdAt = now,
                updatedAt = now,
                lastLoginAt = now,
            )
            dao.upsertAdminUser(entity)
            logAudit(
                actorEmail = cleanEmail,
                actorRole = AdminRole.SUPER_ADMIN.key,
                action = "SETUP",
                entityType = "admin_user",
                entityId = id,
                summary = "Initial Super Administrator account configured.",
            )
            SuperAdminClaimResult(
                session = AdminSession(id, cleanName, cleanEmail, AdminRole.SUPER_ADMIN),
                recoveryCodePlainOnce = recoveryCode,
            )
        }
    }

    /**
     * Open self-registration allowing anyone to create a personal COAP account.
     * Security invariant: Public registration strictly assigns AdminRole.USER and
     * never grants administrative, editorial, or reviewer privileges.
     */
    suspend fun registerPublicAccount(
        fullName: String,
        email: String,
        passphrase: String,
    ): Result<SuperAdminClaimResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = AdminSecurity.sanitizeText(fullName, 120)
            val cleanEmail = AdminSecurity.normalizeEmail(email)
            require(cleanName.length >= 2) { "Enter your full name (at least 2 characters)." }
            require(AdminSecurity.isValidEmail(cleanEmail)) { "Enter a valid email address." }
            require(passphrase.length >= 8) { "Passphrase must be at least 8 characters long." }
            require(dao.getAdminUserByEmail(cleanEmail) == null) {
                "An account with this email already exists. Please sign in instead."
            }

            val salt = AdminSecurity.generateSalt()
            val hash = AdminSecurity.hashSecret(passphrase, salt)
            val recoveryCode = AdminSecurity.generateRecoveryCode()
            val recoveryHash = AdminSecurity.hashRecoveryCode(recoveryCode)
            val now = System.currentTimeMillis()
            val id = "usr_${UUID.randomUUID().toString().take(12)}"

            val entity = AdminUserEntity(
                id = id,
                fullName = cleanName,
                email = cleanEmail,
                role = AdminRole.USER.key,
                status = AccountStatus.ACTIVE.key,
                department = "Community Learner",
                notes = "Self-registered personal account.",
                passwordSalt = salt,
                passwordHash = hash,
                recoveryCodeHash = recoveryHash,
                createdAt = now,
                updatedAt = now,
                lastLoginAt = now,
            )
            dao.upsertAdminUser(entity)
            logAudit(
                actorEmail = cleanEmail,
                actorRole = AdminRole.USER.key,
                action = "REGISTER",
                entityType = "user_account",
                entityId = id,
                summary = "New learner account registered.",
            )
            SuperAdminClaimResult(
                session = AdminSession(id, cleanName, cleanEmail, AdminRole.USER),
                recoveryCodePlainOnce = recoveryCode,
            )
        }
    }

    suspend fun updateOwnProfile(
        actor: AdminSession,
        fullName: String,
        department: String,
        notes: String,
    ): Result<AdminSession> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = dao.getAdminUserById(actor.userId) ?: error("Account not found.")
            val cleanName = AdminSecurity.sanitizeText(fullName, 120)
            require(cleanName.length >= 2) { "Full name must be at least 2 characters." }
            val updated = existing.copy(
                fullName = cleanName,
                department = AdminSecurity.sanitizeText(department.ifBlank { existing.department }, 80),
                notes = AdminSecurity.sanitizeText(notes, 1_000),
                updatedAt = System.currentTimeMillis(),
            )
            dao.upsertAdminUser(updated)
            logAudit(
                actorEmail = updated.email,
                actorRole = updated.role,
                action = "PROFILE_UPDATE",
                entityType = "user_account",
                entityId = updated.id,
                summary = "Updated own profile details.",
            )
            AdminSession(updated.id, updated.fullName, updated.email, AdminRole.fromKey(updated.role))
        }
    }

    suspend fun signIn(email: String, passphrase: String): Result<AdminSession> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = AdminSecurity.normalizeEmail(email)
            require(AdminSecurity.isValidEmail(cleanEmail)) { "Enter a valid email address." }
            val user = dao.getAdminUserByEmail(cleanEmail)
                ?: run {
                    logAudit(cleanEmail, "UNKNOWN", "DENIED", "auth", cleanEmail, "Failed sign-in attempt (account not found).")
                    error("Invalid email or passphrase.")
                }
            val role = AdminRole.fromKey(user.role)
            if (user.status != AccountStatus.ACTIVE.key) {
                logAudit(cleanEmail, role.key, "DENIED", "auth", user.id, "Blocked sign-in on suspended account.")
                error("This account is suspended. Contact the Super Administrator.")
            }
            if (!AdminSecurity.verifySecret(passphrase, user.passwordSalt, user.passwordHash)) {
                logAudit(cleanEmail, role.key, "DENIED", "auth", user.id, "Invalid passphrase supplied.")
                error("Invalid email or passphrase.")
            }
            val now = System.currentTimeMillis()
            dao.upsertAdminUser(user.copy(lastLoginAt = now, updatedAt = now))
            logAudit(cleanEmail, role.key, "LOGIN", "auth", user.id, "Signed in (${role.label}).")
            AdminSession(user.id, user.fullName, user.email, role)
        }
    }

    suspend fun recoverAccount(
        email: String,
        recoveryCode: String,
        newPassphrase: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = AdminSecurity.normalizeEmail(email)
            val user = dao.getAdminUserByEmail(cleanEmail) ?: error("Account not found.")
            if (user.recoveryCodeHash.isBlank() ||
                !AdminSecurity.verifyRecoveryCode(recoveryCode, user.recoveryCodeHash)
            ) {
                logAudit(cleanEmail, user.role, "DENIED", "auth", user.id, "Invalid account recovery code submitted.")
                error("Invalid recovery code.")
            }
            require(newPassphrase.length >= 8) { "New passphrase must be at least 8 characters long." }
            val newSalt = AdminSecurity.generateSalt()
            val newHash = AdminSecurity.hashSecret(newPassphrase, newSalt)
            val nextRecovery = AdminSecurity.generateRecoveryCode()
            val nextRecoveryHash = AdminSecurity.hashRecoveryCode(nextRecovery)
            dao.upsertAdminUser(
                user.copy(
                    passwordSalt = newSalt,
                    passwordHash = newHash,
                    recoveryCodeHash = nextRecoveryHash,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            logAudit(cleanEmail, user.role, "RECOVERY", "auth", user.id, "Passphrase reset via one-time recovery code.")
            nextRecovery
        }
    }

    suspend fun signOut(session: AdminSession) = withContext(Dispatchers.IO) {
        logAudit(session.email, session.role.key, "LOGOUT", "auth", session.userId, "Signed out.")
    }

    /**
     * Safe self-service account deletion requiring passphrase confirmation.
     * Prevents removing the last active Super Administrator to avoid ecosystem lockout.
     */
    suspend fun deleteOwnAccount(
        actor: AdminSession,
        confirmationPassphrase: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val user = dao.getAdminUserById(actor.userId) ?: error("Account not found.")
            if (confirmationPassphrase.isBlank() ||
                !AdminSecurity.verifySecret(confirmationPassphrase, user.passwordSalt, user.passwordHash)
            ) {
                logAudit(actor.email, actor.role.key, "DENIED", "user_account", actor.userId, "Account deletion blocked: invalid passphrase.")
                error("Incorrect passphrase. Account was not deleted.")
            }
            if (AdminRole.fromKey(user.role) == AdminRole.SUPER_ADMIN && dao.countActiveSuperAdmins() <= 1) {
                logAudit(actor.email, actor.role.key, "DENIED", "user_account", actor.userId, "Blocked deletion of last active Super Administrator.")
                error("Cannot delete the last active Super Administrator. Appoint another Super Admin first.")
            }
            dao.deleteAdminUser(user.id)
            logAudit(user.email, user.role, "DELETE", "user_account", user.id, "Account self-deleted by owner.")
        }
    }

    // --- Role-Enforced User & Administrator Management ---
    suspend fun saveUser(
        actor: AdminSession,
        existingId: String?,
        fullName: String,
        email: String,
        role: AdminRole,
        status: AccountStatus,
        department: String,
        notes: String,
        newPassphrase: String?,
    ): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            val isAdminTarget = role == AdminRole.SUPER_ADMIN || role == AdminRole.ADMIN
            val needed = if (isAdminTarget) AdminPermission.MANAGE_ADMINS else AdminPermission.MANAGE_USERS
            requirePermission(actor, needed, "admin_user", existingId ?: "new")

            if (role !in RolePermissions.assignableRoles(actor.role)) {
                logAudit(actor.email, actor.role.key, "DENIED", "admin_user", existingId ?: "new", "Attempted unauthorized role assignment: ${role.key}")
                error("Your role cannot assign ${role.label}.")
            }

            val cleanName = AdminSecurity.sanitizeText(fullName, 120)
            val cleanEmail = AdminSecurity.normalizeEmail(email)
            require(cleanName.length >= 2) { "Full name must be at least 2 characters." }
            require(AdminSecurity.isValidEmail(cleanEmail)) { "Enter a valid email address." }

            val existing = existingId?.let { dao.getAdminUserById(it) }
            if (existing != null && existing.role == AdminRole.SUPER_ADMIN.key && actor.role != AdminRole.SUPER_ADMIN) {
                error("Only a Super Administrator can modify another Super Administrator.")
            }
            if (existing != null && existing.role == AdminRole.SUPER_ADMIN.key &&
                (role != AdminRole.SUPER_ADMIN || status == AccountStatus.SUSPENDED) &&
                dao.countActiveSuperAdmins() <= 1
            ) {
                error("Cannot suspend or demote the last active Super Administrator.")
            }

            val duplicate = dao.getAdminUserByEmail(cleanEmail)
            if (duplicate != null && duplicate.id != existing?.id) {
                error("An account with email $cleanEmail already exists.")
            }

            var salt = existing?.passwordSalt.orEmpty()
            var hash = existing?.passwordHash.orEmpty()
            var recoveryHash = existing?.recoveryCodeHash.orEmpty()
            var generatedRecovery: String? = null

            if (!newPassphrase.isNullOrBlank()) {
                require(newPassphrase.length >= 8) { "Passphrase must be at least 8 characters long." }
                salt = AdminSecurity.generateSalt()
                hash = AdminSecurity.hashSecret(newPassphrase, salt)
                if (RolePermissions.canAccessPanel(role) && recoveryHash.isBlank()) {
                    val code = AdminSecurity.generateRecoveryCode()
                    recoveryHash = AdminSecurity.hashRecoveryCode(code)
                    generatedRecovery = code
                }
            } else if (existing == null && RolePermissions.canAccessPanel(role)) {
                require(false) { "Provide an initial passphrase (8+ characters) for administrator accounts." }
            }

            val now = System.currentTimeMillis()
            val id = existing?.id ?: "usr_${UUID.randomUUID().toString().take(12)}"
            val entity = AdminUserEntity(
                id = id,
                fullName = cleanName,
                email = cleanEmail,
                role = role.key,
                status = status.key,
                department = AdminSecurity.sanitizeText(department.ifBlank { "General" }, 80),
                notes = AdminSecurity.sanitizeText(notes, 1_000),
                passwordSalt = salt,
                passwordHash = hash,
                recoveryCodeHash = recoveryHash,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                lastLoginAt = existing?.lastLoginAt,
            )
            dao.upsertAdminUser(entity)
            val action = when {
                existing == null -> "CREATE"
                existing.role != role.key -> "ROLE_CHANGE"
                else -> "UPDATE"
            }
            logAudit(
                actor.email,
                actor.role.key,
                action,
                "admin_user",
                id,
                "${action}: $cleanEmail (${role.label}, ${status.label})",
            )
            generatedRecovery
        }
    }

    suspend fun deleteUser(actor: AdminSession, userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val target = dao.getAdminUserById(userId) ?: error("User not found.")
            val targetRole = AdminRole.fromKey(target.role)
            val needed = if (targetRole == AdminRole.SUPER_ADMIN || targetRole == AdminRole.ADMIN) {
                AdminPermission.MANAGE_ADMINS
            } else {
                AdminPermission.MANAGE_USERS
            }
            requirePermission(actor, needed, "admin_user", userId)
            if (target.id == actor.userId) error("You cannot delete the account currently signed in.")
            if (targetRole == AdminRole.SUPER_ADMIN && dao.countActiveSuperAdmins() <= 1) {
                error("Cannot delete the last active Super Administrator.")
            }
            dao.deleteAdminUser(userId)
            logAudit(actor.email, actor.role.key, "DELETE", "admin_user", userId, "Removed account ${target.email}.")
        }
    }

    // --- Content CRUD & Publication Workflow ---
    suspend fun saveContent(
        actor: AdminSession,
        item: AdminContentEntity,
    ): Result<AdminContentEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val domain = ContentDomain.fromKey(item.domain)
            val canManage = RolePermissions.canManageContentDomain(actor.role, domain) ||
                RolePermissions.hasPermission(actor.role, AdminPermission.MANAGE_CONTENT)
            if (!canManage) {
                logAudit(actor.email, actor.role.key, "DENIED", "admin_content", item.id, "Unauthorized edit in ${domain.label}")
                error("Your role cannot create or edit items in ${domain.label}.")
            }
            val cleanTitle = AdminSecurity.sanitizeText(item.title, 200)
            require(cleanTitle.length >= 2) { "Title must be at least 2 characters." }
            require(AdminSecurity.isSafeExternalUrl(item.mediaUrl)) {
                "Media/download URL must begin with https:// or http://."
            }

            val existing = dao.getAdminContentById(item.id)
            val targetStatus = PublishStatus.fromKey(item.status)
            // Enforce review/publish gate for editors who lack REVIEW_PUBLISH permission
            val resolvedStatus = if (
                targetStatus in listOf(PublishStatus.APPROVED, PublishStatus.SCHEDULED, PublishStatus.PUBLISHED) &&
                !RolePermissions.hasPermission(actor.role, AdminPermission.REVIEW_PUBLISH) &&
                !(domain == ContentDomain.ANNOUNCEMENT && RolePermissions.hasPermission(actor.role, AdminPermission.MANAGE_ANNOUNCEMENTS))
            ) {
                PublishStatus.IN_REVIEW
            } else {
                targetStatus
            }

            val now = System.currentTimeMillis()
            val saved = item.copy(
                id = item.id.ifBlank { "cnt_${UUID.randomUUID().toString().take(12)}" },
                domain = domain.key,
                title = cleanTitle,
                subtitle = AdminSecurity.sanitizeText(item.subtitle, 240),
                body = AdminSecurity.sanitizeText(item.body, 40_000),
                arabicText = AdminSecurity.sanitizeText(item.arabicText, 12_000),
                sourceEdition = AdminSecurity.sanitizeText(item.sourceEdition, 240),
                mediaUrl = item.mediaUrl.trim(),
                category = AdminSecurity.sanitizeText(item.category.ifBlank { "General" }, 80),
                status = resolvedStatus.key,
                authorEmail = existing?.authorEmail?.ifBlank { actor.email } ?: actor.email,
                reviewerEmail = if (resolvedStatus in listOf(PublishStatus.APPROVED, PublishStatus.PUBLISHED)) actor.email else existing?.reviewerEmail.orEmpty(),
                publishedAt = if (resolvedStatus == PublishStatus.PUBLISHED) (existing?.publishedAt ?: now) else existing?.publishedAt,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
            dao.upsertAdminContent(saved)
            syncOfflineMaterialization(saved)

            val action = if (existing == null) "CREATE" else "UPDATE"
            logAudit(actor.email, actor.role.key, action, "admin_content", saved.id, "$action [${domain.label}] ${saved.title} (${saved.status})")
            saved
        }
    }

    suspend fun transitionContentStatus(
        actor: AdminSession,
        contentId: String,
        newStatus: PublishStatus,
        scheduledAt: Long? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val item = dao.getAdminContentById(contentId) ?: error("Content item not found.")
            val domain = ContentDomain.fromKey(item.domain)

            val needsReviewPerm = newStatus in listOf(
                PublishStatus.APPROVED,
                PublishStatus.SCHEDULED,
                PublishStatus.PUBLISHED,
                PublishStatus.ARCHIVED,
            )
            if (needsReviewPerm &&
                !RolePermissions.hasPermission(actor.role, AdminPermission.REVIEW_PUBLISH) &&
                !(domain == ContentDomain.ANNOUNCEMENT && RolePermissions.hasPermission(actor.role, AdminPermission.MANAGE_ANNOUNCEMENTS))
            ) {
                logAudit(actor.email, actor.role.key, "DENIED", "admin_content", contentId, "Unauthorized transition to ${newStatus.key}")
                error("Only Reviewers, Admins, or Super Admins can ${newStatus.label.lowercase()} content.")
            }
            if (newStatus == PublishStatus.SCHEDULED && scheduledAt == null) {
                error("Choose a schedule date/time.")
            }

            val now = System.currentTimeMillis()
            val updated = item.copy(
                status = newStatus.key,
                scheduledAt = if (newStatus == PublishStatus.SCHEDULED) scheduledAt else item.scheduledAt,
                publishedAt = if (newStatus == PublishStatus.PUBLISHED) now else item.publishedAt,
                reviewerEmail = if (needsReviewPerm) actor.email else item.reviewerEmail,
                updatedAt = now,
            )
            dao.upsertAdminContent(updated)
            syncOfflineMaterialization(updated)
            logAudit(
                actor.email,
                actor.role.key,
                "STATUS_CHANGE",
                "admin_content",
                contentId,
                "${item.title}: ${item.status} → ${newStatus.key}",
            )
        }
    }

    suspend fun deleteContent(actor: AdminSession, contentId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val item = dao.getAdminContentById(contentId) ?: error("Content item not found.")
            val domain = ContentDomain.fromKey(item.domain)
            val allowed = RolePermissions.canManageContentDomain(actor.role, domain) ||
                RolePermissions.hasPermission(actor.role, AdminPermission.MANAGE_CONTENT)
            if (!allowed) {
                logAudit(actor.email, actor.role.key, "DENIED", "admin_content", contentId, "Unauthorized delete attempt.")
                error("Your role cannot delete items in ${domain.label}.")
            }
            dao.deleteAdminContent(contentId)
            logAudit(actor.email, actor.role.key, "DELETE", "admin_content", contentId, "Deleted [${domain.label}] ${item.title}")
        }
    }

    /**
     * When an approved/published item is marked for offline reading, automatically sync a
     * verified readable file into internal storage & the Download Centre table so users
     * can read it without internet connectivity.
     */
    private suspend fun syncOfflineMaterialization(item: AdminContentEntity) {
        if (!item.isOfflineApproved || item.status != PublishStatus.PUBLISHED.key) return
        if (item.domain !in listOf(
                ContentDomain.ARTICLE.key,
                ContentDomain.DOWNLOAD.key,
                ContentDomain.QURAN.key,
                ContentDomain.DUA.key,
                ContentDomain.COURSE.key,
            )
        ) return
        if (item.id.startsWith("seed_pack_")) return // Already managed by StarterContentCatalog

        val bodyText = buildString {
            appendLine(item.title.uppercase())
            if (item.subtitle.isNotBlank()) appendLine(item.subtitle)
            if (item.sourceEdition.isNotBlank()) appendLine("Source / Edition: ${item.sourceEdition}")
            appendLine("=".repeat(48))
            appendLine()
            if (item.arabicText.isNotBlank()) {
                appendLine(item.arabicText)
                appendLine()
            }
            appendLine(item.body)
        }
        val fileName = "cms_${item.id}.txt"
        val writeRes = storageManager.writeBundledResourceAtomically(fileName, bodyText)
        dao.upsertDownload(
            DownloadEntity(
                id = "cms_${item.id}",
                title = item.title,
                category = item.category.ifBlank { item.domain },
                language = item.language,
                description = item.subtitle.ifBlank { "Published offline reading material." },
                sourceEdition = item.sourceEdition.ifBlank { "COAP Admin Published Content" },
                remoteUrl = item.mediaUrl,
                fileName = fileName,
                localPath = writeRes.file.absolutePath,
                isBundled = true,
                status = DownloadStatus.COMPLETED,
                downloadedBytes = writeRes.bytes,
                totalBytes = writeRes.bytes,
                checksumSha256 = writeRes.sha256,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    // --- App Settings & Navigation ---
    suspend fun updateSetting(
        actor: AdminSession,
        key: String,
        value: String,
        category: String = "General",
        label: String = key,
        description: String = "",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_SETTINGS, "admin_setting", key)
            if (key == AdminAppConfig.KEY_SYNC_ENDPOINT) {
                require(AdminSecurity.isSafeExternalUrl(value)) {
                    "Sync endpoint must be a valid https:// or http:// URL."
                }
            }
            val cleanValue = AdminSecurity.sanitizeText(value, 2_000)
            dao.upsertAdminSetting(
                AdminSettingEntity(
                    key = key,
                    value = cleanValue,
                    category = category,
                    label = label,
                    description = description,
                    updatedBy = actor.email,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            logAudit(actor.email, actor.role.key, "UPDATE", "admin_setting", key, "Updated setting $key.")
        }
    }

    // --- Global Multilingual Management (RBAC-enforced & bundle-synced) ---
    suspend fun addCustomLanguage(
        actor: AdminSession,
        code: String,
        displayName: String,
        nativeName: String,
        isRtl: Boolean,
    ): Result<LanguageDefinition> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_SETTINGS, "i18n_language", code)
            val cleanCode = code.trim().lowercase()
            require(cleanCode.matches(Regex("^[a-z]{2,8}(-[a-z]{2,4})?$"))) {
                "Language code must be 2–8 lowercase letters (e.g., yo, am, so, pt-br)."
            }
            require(BuiltInLanguages.none { it.code.equals(cleanCode, ignoreCase = true) }) {
                "Language '$cleanCode' is already built in."
            }
            val cleanDisplay = AdminSecurity.sanitizeText(displayName, 60)
            val cleanNative = AdminSecurity.sanitizeText(nativeName.ifBlank { cleanDisplay }, 60)
            require(cleanDisplay.length >= 2) { "Enter a valid language name." }

            val allSettings = dao.getAdminSettingsOnce()
            val existingCustom = I18nSettingKeys.parseCustomLanguages(
                allSettings.firstOrNull { it.key == I18nSettingKeys.CUSTOM_LANGUAGES }?.value
            ).filterNot { it.code.equals(cleanCode, ignoreCase = true) }

            val newLang = LanguageDefinition(
                code = cleanCode,
                displayName = cleanDisplay,
                nativeName = cleanNative,
                isRtl = isRtl,
                isBuiltIn = false,
            )
            dao.upsertAdminSetting(
                AdminSettingEntity(
                    key = I18nSettingKeys.CUSTOM_LANGUAGES,
                    value = I18nSettingKeys.encodeCustomLanguages(existingCustom + newLang),
                    category = "Localization",
                    label = "Custom Languages",
                    description = "Administrator-added languages synchronized across Android and Web.",
                    updatedBy = actor.email,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            logAudit(
                actor.email,
                actor.role.key,
                "CREATE",
                "i18n_language",
                cleanCode,
                "Added custom language $cleanDisplay ($cleanCode, rtl=$isRtl).",
            )
            newLang
        }
    }

    suspend fun removeCustomLanguage(
        actor: AdminSession,
        code: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_SETTINGS, "i18n_language", code)
            val cleanCode = code.trim().lowercase()
            require(BuiltInLanguages.none { it.code.equals(cleanCode, ignoreCase = true) }) {
                "Built-in languages cannot be removed."
            }
            val allSettings = dao.getAdminSettingsOnce()
            val defaultCode = allSettings.firstOrNull { it.key == I18nSettingKeys.DEFAULT_LANGUAGE }?.value
                ?.trim()?.lowercase().orEmpty()
            require(cleanCode != defaultCode) {
                "Change the default app language before removing '$cleanCode'."
            }
            val existingCustom = I18nSettingKeys.parseCustomLanguages(
                allSettings.firstOrNull { it.key == I18nSettingKeys.CUSTOM_LANGUAGES }?.value
            )
            require(existingCustom.any { it.code.equals(cleanCode, ignoreCase = true) }) {
                "Custom language '$cleanCode' was not found."
            }
            val remaining = existingCustom.filterNot { it.code.equals(cleanCode, ignoreCase = true) }
            dao.upsertAdminSetting(
                AdminSettingEntity(
                    key = I18nSettingKeys.CUSTOM_LANGUAGES,
                    value = I18nSettingKeys.encodeCustomLanguages(remaining),
                    category = "Localization",
                    label = "Custom Languages",
                    description = "Administrator-added languages synchronized across Android and Web.",
                    updatedBy = actor.email,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            logAudit(
                actor.email,
                actor.role.key,
                "DELETE",
                "i18n_language",
                cleanCode,
                "Removed custom language '$cleanCode'.",
            )
        }
    }

    suspend fun setDefaultLanguage(
        actor: AdminSession,
        code: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_SETTINGS, "i18n_default", code)
            val cleanCode = code.trim().lowercase()
            val allSettings = dao.getAdminSettingsOnce()
            val customLangs = I18nSettingKeys.parseCustomLanguages(
                allSettings.firstOrNull { it.key == I18nSettingKeys.CUSTOM_LANGUAGES }?.value
            )
            val valid = (BuiltInLanguages + customLangs).any { it.code.equals(cleanCode, ignoreCase = true) }
            require(valid) { "Language '$cleanCode' is not registered." }
            dao.upsertAdminSetting(
                AdminSettingEntity(
                    key = I18nSettingKeys.DEFAULT_LANGUAGE,
                    value = cleanCode,
                    category = "Localization",
                    label = "Default Application Language",
                    description = "Default language applied for new sessions and fallback.",
                    updatedBy = actor.email,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            logAudit(
                actor.email,
                actor.role.key,
                "UPDATE",
                "i18n_default",
                cleanCode,
                "Set default app language to '$cleanCode'.",
            )
        }
    }

    suspend fun publishTranslationOverride(
        actor: AdminSession,
        langCode: String,
        translationKey: String,
        translatedText: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_SETTINGS, "i18n_override", "$langCode:$translationKey")
            val cleanCode = langCode.trim().lowercase()
            val cleanKey = translationKey.trim()
            require(cleanKey in TranslationRegistry.allKeys || cleanKey.matches(Regex("^[a-z0-9_.]{3,64}$"))) {
                "Invalid translation key."
            }
            val settingKey = I18nSettingKeys.overrideKeyFor(cleanCode)
            val allSettings = dao.getAdminSettingsOnce()
            val currentMap = I18nSettingKeys.parseOverrides(
                allSettings.firstOrNull { it.key == settingKey }?.value
            ).toMutableMap()

            val cleanValue = translatedText.replace("\u0000", "").trim().take(2_000)
            if (cleanValue.isEmpty()) {
                currentMap.remove(cleanKey)
            } else {
                currentMap[cleanKey] = cleanValue
            }
            dao.upsertAdminSetting(
                AdminSettingEntity(
                    key = settingKey,
                    value = I18nSettingKeys.encodeOverrides(currentMap),
                    category = "Localization",
                    label = "Translations (${cleanCode.uppercase()})",
                    description = "Published translation overrides for $cleanCode.",
                    updatedBy = actor.email,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            logAudit(
                actor.email,
                actor.role.key,
                if (cleanValue.isEmpty()) "DELETE" else "PUBLISH",
                "i18n_override",
                "$cleanCode:$cleanKey",
                if (cleanValue.isEmpty()) {
                    "Reverted translation override $cleanKey in $cleanCode."
                } else {
                    "Published translation override $cleanKey in $cleanCode."
                },
            )
        }
    }

    suspend fun saveTranslationRecordWorkflow(
        actor: AdminSession,
        translationKey: String,
        englishText: String,
        chichewaText: String,
        arabicText: String,
        newStatus: TranslationStatus,
        provider: TranslationProviderType,
        note: String = "",
    ): Result<TranslationRecordEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val canReview = RolePermissions.hasPermission(actor.role, AdminPermission.REVIEW_PUBLISH) ||
                RolePermissions.hasPermission(actor.role, AdminPermission.MANAGE_SETTINGS)
            require(canReview) { "Permission denied: Review or Manage Settings required." }

            val cleanKey = AdminSecurity.sanitizeText(translationKey, 120)
            require(cleanKey.isNotEmpty()) { "Translation key is required." }

            val existing = dao.getTranslationRecord(cleanKey)
            val now = System.currentTimeMillis()
            val updatedHistory = TranslationEngine.appendHistoryJson(
                existingJson = existing?.historyJson ?: "[]",
                editor = actor.email,
                newStatus = newStatus.key,
                valueSummary = note.ifBlank { "EN=${englishText.take(40)} | NY=${chichewaText.take(40)} | AR=${arabicText.take(40)}" },
                now = now,
            )
            val record = TranslationRecordEntity(
                translationKey = cleanKey,
                englishText = englishText.trim(),
                chichewaText = chichewaText.trim(),
                arabicText = arabicText.trim(),
                sourceLanguage = TranslationEngine.detectSourceLanguage(englishText.ifBlank { chichewaText }),
                provider = provider.key,
                status = newStatus.key,
                translatorInfo = existing?.translatorInfo?.ifBlank { actor.email } ?: actor.email,
                reviewerInfo = if (newStatus == TranslationStatus.APPROVED || newStatus == TranslationStatus.REJECTED) actor.email else existing?.reviewerInfo.orEmpty(),
                version = (existing?.version ?: 0) + 1,
                historyJson = updatedHistory,
                updatedAt = now,
            )
            dao.upsertTranslationRecord(record)

            // Automatically sync APPROVED records into live app overrides.
            if (newStatus == TranslationStatus.APPROVED) {
                val updates = mapOf("en" to record.englishText, "ny" to record.chichewaText, "ar" to record.arabicText)
                val settingsMap = dao.getAdminSettingsOnce().associateBy { it.key }
                updates.forEach { (code, value) ->
                    if (value.isNotBlank()) {
                        val settingKey = I18nSettingKeys.overrideKeyFor(code)
                        val cur = I18nSettingKeys.parseOverrides(settingsMap[settingKey]?.value).toMutableMap()
                        cur[cleanKey] = value
                        dao.upsertAdminSetting(
                            AdminSettingEntity(
                                key = settingKey,
                                value = I18nSettingKeys.encodeOverrides(cur),
                                category = "Localization",
                                label = "Translations (${code.uppercase()})",
                                description = "Approved & published overrides for $code.",
                                updatedBy = actor.email,
                                updatedAt = now,
                            )
                        )
                    }
                }
            }

            logAudit(
                actor.email,
                actor.role.key,
                "TRANSLATION_${newStatus.key}",
                "translation_record",
                cleanKey,
                "Updated translation record '$cleanKey' to ${newStatus.label} (v${record.version}).",
            )
            record
        }
    }

    suspend fun saveGlossaryTerm(
        actor: AdminSession,
        term: IslamicGlossaryTermEntity,
    ): Result<IslamicGlossaryTermEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val canReview = RolePermissions.hasPermission(actor.role, AdminPermission.REVIEW_PUBLISH) ||
                RolePermissions.hasPermission(actor.role, AdminPermission.MANAGE_SETTINGS)
            require(canReview) { "Permission denied: Reviewer or Administrator role required." }
            require(term.englishTerm.isNotBlank() && term.canonicalArabic.isNotBlank()) {
                "Both English term and canonical Arabic script are required."
            }
            val now = System.currentTimeMillis()
            val cleaned = term.copy(
                termKey = term.termKey.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_").ifBlank { "term_${now}" },
                status = GlossaryStatus.fromKey(term.status).key,
                scholarReviewer = actor.email,
                updatedAt = now,
            )
            dao.upsertGlossaryTerm(cleaned)
            logAudit(
                actor.email,
                actor.role.key,
                "GLOSSARY_UPDATE",
                "islamic_glossary",
                cleaned.termKey,
                "Saved Islamic glossary term '${cleaned.englishTerm}' (${cleaned.status}).",
            )
            cleaned
        }
    }

    suspend fun updateTranslationProviderConfig(
        actor: AdminSession,
        config: TranslationProviderConfig,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_SETTINGS, "translation_provider", "config")
            val now = System.currentTimeMillis()
            val entries = listOf(
                Triple(TranslationProviderConfig.KEY_PRIMARY, config.primaryProvider.key, "Primary Translation Provider"),
                Triple(TranslationProviderConfig.KEY_FALLBACK, config.fallbackProvider.key, "Fallback Translation Provider"),
                Triple(TranslationProviderConfig.KEY_ENABLE_MS, config.enableMicrosoftTranslator.toString(), "Enable Microsoft Translator"),
                Triple(TranslationProviderConfig.KEY_ENABLE_AI, config.enableFirebaseAiAssist.toString(), "Enable Firebase AI Assist"),
                Triple(TranslationProviderConfig.KEY_ENDPOINT, config.backendProxyEndpoint.trim(), "Backend Translation Proxy URL"),
                Triple(TranslationProviderConfig.KEY_QUOTA, config.monthlyCharQuota.coerceAtLeast(1_000L).toString(), "Monthly Character Quota"),
                Triple(TranslationProviderConfig.KEY_REQUIRE_SCHOLAR, config.requireScholarApprovalForIslamicTerms.toString(), "Require Scholar Review for Islamic Terms"),
                Triple(TranslationProviderConfig.KEY_AUTO_DETECT, config.autoDetectSourceLanguage.toString(), "Auto-Detect Source Language"),
                Triple(TranslationProviderConfig.KEY_CACHE, config.cacheEnabled.toString(), "Enable Local Translation Cache"),
            )
            entries.forEach { (key, value, label) ->
                dao.upsertAdminSetting(
                    AdminSettingEntity(
                        key = key,
                        value = value,
                        category = "Localization",
                        label = label,
                        description = "Managed translation infrastructure setting (no API secrets stored here).",
                        updatedBy = actor.email,
                        updatedAt = now,
                    )
                )
            }
            logAudit(
                actor.email,
                actor.role.key,
                "UPDATE",
                "translation_provider",
                "config",
                "Updated translation providers (primary=${config.primaryProvider.key}, quota=${config.monthlyCharQuota}).",
            )
        }
    }

    // --- Backup Export & Unified Web Portal Bundle Import ---
    suspend fun exportBackupBundle(actor: AdminSession): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_BACKUPS, "backup", "export")
            val json = AdminBundleSerializer.exportBundle(
                content = dao.getAdminContentOnce(),
                settings = dao.getAdminSettingsOnce(),
                users = dao.getAdminUsersOnce(),
                auditLogs = dao.getAuditLogsOnce(),
                sourcePlatform = "android",
            )
            val now = System.currentTimeMillis()
            dao.upsertAdminSetting(
                AdminSettingEntity(
                    key = AdminAppConfig.KEY_LAST_BACKUP_AT,
                    value = now.toString(),
                    category = "Backup",
                    label = "Last Backup Export Timestamp",
                    description = "Unix epoch milliseconds of the most recent JSON backup export.",
                    updatedBy = actor.email,
                    updatedAt = now,
                )
            )
            logAudit(actor.email, actor.role.key, "BACKUP_EXPORT", "backup", "bundle_v1", "Exported sanitized ecosystem bundle.")
            json
        }
    }

    suspend fun importBackupBundle(actor: AdminSession, rawJson: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requirePermission(actor, AdminPermission.MANAGE_BACKUPS, "backup", "import")
            val parsed = AdminBundleSerializer.parseBundle(rawJson).getOrThrow()
            var contentCount = 0
            parsed.content.forEach { item ->
                dao.upsertAdminContent(item)
                syncOfflineMaterialization(item)
                contentCount++
            }
            var settingsCount = 0
            parsed.settings.forEach { s ->
                dao.upsertAdminSetting(s)
                settingsCount++
            }
            // Merge non-credential user metadata safely without wiping password hashes or demoting Super Admin
            var userCount = 0
            parsed.users.forEach { incoming ->
                val existing = dao.getAdminUserById(incoming.id) ?: dao.getAdminUserByEmail(incoming.email)
                if (existing != null) {
                    dao.upsertAdminUser(
                        existing.copy(
                            fullName = incoming.fullName,
                            department = incoming.department,
                            notes = incoming.notes,
                            updatedAt = incoming.updatedAt,
                        )
                    )
                } else if (incoming.role != AdminRole.SUPER_ADMIN.key) {
                    dao.upsertAdminUser(incoming)
                }
                userCount++
            }
            val summary = "Imported $contentCount content items, $settingsCount settings, $userCount user records from ${parsed.sourcePlatform}."
            logAudit(actor.email, actor.role.key, "BACKUP_IMPORT", "backup", "bundle_v1", summary)
            summary
        }
    }

    private suspend fun requirePermission(
        actor: AdminSession,
        permission: AdminPermission,
        entityType: String,
        entityId: String,
    ) {
        if (!RolePermissions.hasPermission(actor.role, permission)) {
            logAudit(
                actor.email,
                actor.role.key,
                "DENIED",
                entityType,
                entityId,
                "Missing required permission: ${permission.name}",
            )
            error("Permission denied: ${permission.label}")
        }
    }

    private suspend fun logAudit(
        actorEmail: String,
        actorRole: String,
        action: String,
        entityType: String,
        entityId: String,
        summary: String,
    ) {
        dao.insertAuditLog(
            AuditLogEntity(
                actorEmail = actorEmail,
                actorRole = actorRole,
                action = action,
                entityType = entityType,
                entityId = entityId,
                summary = summary.take(500),
                timestamp = System.currentTimeMillis(),
            )
        )
    }
}
