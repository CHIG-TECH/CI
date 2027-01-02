package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AdminRole(val key: String, val label: String) {
    SUPER_ADMIN("SUPER_ADMIN", "Super Administrator"),
    ADMIN("ADMIN", "Administrator"),
    CONTENT_EDITOR("CONTENT_EDITOR", "Content Editor"),
    REVIEWER("REVIEWER", "Reviewer & Approver"),
    DAWAH_COORDINATOR("DAWAH_COORDINATOR", "Da’wah Coordinator"),
    USER("USER", "Standard Learner");

    companion object {
        fun fromKey(raw: String?): AdminRole =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: USER
    }
}

enum class AdminPermission(val label: String) {
    MANAGE_ADMINS("Manage administrator accounts & roles"),
    MANAGE_USERS("Manage learner & member accounts"),
    MANAGE_CONTENT("Create, edit & delete educational content"),
    REVIEW_PUBLISH("Review, approve, schedule & publish content"),
    MANAGE_DAWAH("Manage New Muslims, mentorship & Da’wah reports"),
    MANAGE_ANNOUNCEMENTS("Publish announcements & notifications"),
    MANAGE_SETTINGS("Edit app settings, navigation & sync config"),
    VIEW_AUDIT_LOGS("View security & activity audit logs"),
    MANAGE_BACKUPS("Export & import ecosystem backup bundles"),
}

object RolePermissions {
    private val matrix: Map<AdminRole, Set<AdminPermission>> = mapOf(
        AdminRole.SUPER_ADMIN to AdminPermission.entries.toSet(),
        AdminRole.ADMIN to setOf(
            AdminPermission.MANAGE_USERS,
            AdminPermission.MANAGE_CONTENT,
            AdminPermission.REVIEW_PUBLISH,
            AdminPermission.MANAGE_DAWAH,
            AdminPermission.MANAGE_ANNOUNCEMENTS,
            AdminPermission.MANAGE_SETTINGS,
            AdminPermission.VIEW_AUDIT_LOGS,
            AdminPermission.MANAGE_BACKUPS,
        ),
        AdminRole.CONTENT_EDITOR to setOf(
            AdminPermission.MANAGE_CONTENT,
        ),
        AdminRole.REVIEWER to setOf(
            AdminPermission.REVIEW_PUBLISH,
            AdminPermission.MANAGE_ANNOUNCEMENTS,
            AdminPermission.VIEW_AUDIT_LOGS,
        ),
        AdminRole.DAWAH_COORDINATOR to setOf(
            AdminPermission.MANAGE_DAWAH,
            AdminPermission.MANAGE_ANNOUNCEMENTS,
        ),
        AdminRole.USER to emptySet(),
    )

    fun permissionsFor(role: AdminRole): Set<AdminPermission> = matrix[role].orEmpty()

    fun hasPermission(role: AdminRole, permission: AdminPermission): Boolean =
        permission in permissionsFor(role)

    fun canAccessPanel(role: AdminRole): Boolean = role != AdminRole.USER

    fun assignableRoles(actorRole: AdminRole): List<AdminRole> = when (actorRole) {
        AdminRole.SUPER_ADMIN -> AdminRole.entries
        AdminRole.ADMIN -> listOf(
            AdminRole.CONTENT_EDITOR,
            AdminRole.REVIEWER,
            AdminRole.DAWAH_COORDINATOR,
            AdminRole.USER,
        )
        else -> emptyList()
    }

    fun canManageContentDomain(role: AdminRole, domain: ContentDomain): Boolean = when (role) {
        AdminRole.SUPER_ADMIN, AdminRole.ADMIN -> true
        AdminRole.CONTENT_EDITOR -> domain !in listOf(ContentDomain.MENTORSHIP, ContentDomain.DAWAH_REPORT)
        AdminRole.REVIEWER -> false // Reviewers approve/publish rather than authoring directly
        AdminRole.DAWAH_COORDINATOR -> domain in listOf(
            ContentDomain.MENTORSHIP,
            ContentDomain.DAWAH_REPORT,
            ContentDomain.ANNOUNCEMENT,
        )
        AdminRole.USER -> false
    }
}

enum class ContentDomain(val key: String, val label: String) {
    ARTICLE("ARTICLE", "Articles & Publications"),
    QURAN("QURAN", "Qur’an Resources"),
    DUA("DUA", "Du’a & Dhikr"),
    DOWNLOAD("DOWNLOAD", "Books, PDFs & Downloads"),
    MEDIA("MEDIA", "Audio & Video"),
    COURSE("COURSE", "Courses, Lessons & Exams"),
    MENTORSHIP("MENTORSHIP", "New Muslims & Mentorship"),
    DAWAH_REPORT("DAWAH_REPORT", "Da’wah Activities & Reports"),
    ANNOUNCEMENT("ANNOUNCEMENT", "Announcements & Alerts");

    companion object {
        fun fromKey(raw: String?): ContentDomain =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ARTICLE
    }
}

enum class PublishStatus(val key: String, val label: String) {
    DRAFT("DRAFT", "Draft"),
    IN_REVIEW("IN_REVIEW", "In Review"),
    APPROVED("APPROVED", "Approved"),
    SCHEDULED("SCHEDULED", "Scheduled"),
    PUBLISHED("PUBLISHED", "Published"),
    ARCHIVED("ARCHIVED", "Archived");

    companion object {
        fun fromKey(raw: String?): PublishStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

enum class AccountStatus(val key: String, val label: String) {
    ACTIVE("ACTIVE", "Active"),
    SUSPENDED("SUSPENDED", "Suspended");

    companion object {
        fun fromKey(raw: String?): AccountStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

@Entity(tableName = "admin_users")
data class AdminUserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val role: String = AdminRole.USER.key,
    val status: String = AccountStatus.ACTIVE.key,
    val department: String = "General",
    val notes: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val recoveryCodeHash: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long? = null,
)

@Entity(tableName = "admin_content")
data class AdminContentEntity(
    @PrimaryKey val id: String,
    val domain: String,
    val title: String,
    val subtitle: String = "",
    val body: String = "",
    val arabicText: String = "",
    val sourceEdition: String = "",
    val language: String = "EN",
    val mediaUrl: String = "",
    val category: String = "General",
    val status: String = PublishStatus.DRAFT.key,
    val scheduledAt: Long? = null,
    val publishedAt: Long? = null,
    val authorEmail: String = "",
    val reviewerEmail: String = "",
    val isFeatured: Boolean = false,
    val isOfflineApproved: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "admin_settings")
data class AdminSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
    val category: String,
    val label: String,
    val description: String = "",
    val updatedBy: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val actorEmail: String,
    val actorRole: String,
    val action: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class AdminDashboardStats(
    val totalContent: Int = 0,
    val publishedCount: Int = 0,
    val reviewQueueCount: Int = 0,
    val scheduledCount: Int = 0,
    val draftCount: Int = 0,
    val archivedCount: Int = 0,
    val offlineApprovedCount: Int = 0,
    val totalUsers: Int = 0,
    val adminCount: Int = 0,
    val suspendedUsers: Int = 0,
    val mentorshipCount: Int = 0,
    val dawahReportsCount: Int = 0,
    val announcementsCount: Int = 0,
    val completedDownloadsCount: Int = 0,
    val downloadedStorageBytes: Long = 0L,
    val pendingSyncQueueCount: Int = 0,
    val totalLearnerBookmarks: Int = 0,
    val totalLearnerNotes: Int = 0,
    val totalLessonsCompleted: Int = 0,
    val totalQuizzesPassed: Int = 0,
    val totalAuditEvents: Int = 0,
)

data class AdminAppConfig(
    val motto: String = CoapIdentity.MOTTO,
    val contactEmail: String = CoapIdentity.EMAIL,
    val whatsapp: String = CoapIdentity.WHATSAPP_DISPLAY,
    val aiEnabled: Boolean = true,
    val downloadsEnabled: Boolean = true,
    val mentorshipEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "",
    val syncEndpointUrl: String = "",
    val lastBackupAt: Long = 0L,
) {
    companion object {
        const val KEY_MOTTO = "org.motto"
        const val KEY_EMAIL = "org.email"
        const val KEY_WHATSAPP = "org.whatsapp"
        const val KEY_AI_ENABLED = "feature.ai_enabled"
        const val KEY_DOWNLOADS_ENABLED = "feature.downloads_enabled"
        const val KEY_MENTORSHIP_ENABLED = "feature.mentorship_enabled"
        const val KEY_MAINTENANCE_MODE = "system.maintenance_mode"
        const val KEY_MAINTENANCE_MESSAGE = "system.maintenance_message"
        const val KEY_SYNC_ENDPOINT = "sync.endpoint_url"
        const val KEY_LAST_BACKUP_AT = "backup.last_export_at"

        fun fromSettings(rows: List<AdminSettingEntity>): AdminAppConfig {
            val map = rows.associateBy { it.key }
            return AdminAppConfig(
                motto = map[KEY_MOTTO]?.value?.takeIf { it.isNotBlank() } ?: CoapIdentity.MOTTO,
                contactEmail = map[KEY_EMAIL]?.value?.takeIf { it.isNotBlank() } ?: CoapIdentity.EMAIL,
                whatsapp = map[KEY_WHATSAPP]?.value?.takeIf { it.isNotBlank() } ?: CoapIdentity.WHATSAPP_DISPLAY,
                aiEnabled = map[KEY_AI_ENABLED]?.value?.toBooleanStrictOrNull() ?: true,
                downloadsEnabled = map[KEY_DOWNLOADS_ENABLED]?.value?.toBooleanStrictOrNull() ?: true,
                mentorshipEnabled = map[KEY_MENTORSHIP_ENABLED]?.value?.toBooleanStrictOrNull() ?: true,
                maintenanceMode = map[KEY_MAINTENANCE_MODE]?.value?.toBooleanStrictOrNull() ?: false,
                maintenanceMessage = map[KEY_MAINTENANCE_MESSAGE]?.value.orEmpty(),
                syncEndpointUrl = map[KEY_SYNC_ENDPOINT]?.value.orEmpty(),
                lastBackupAt = map[KEY_LAST_BACKUP_AT]?.value?.toLongOrNull() ?: 0L,
            )
        }
    }
}
