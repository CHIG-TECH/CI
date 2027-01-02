package com.example.ui.screens.admin

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminPermission
import com.example.data.model.AdminRole
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AdminUserEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.ContentDomain
import com.example.data.model.NetworkStatus
import com.example.data.model.RolePermissions
import com.example.data.model.StorageSummary
import com.example.data.repository.AdminSession
import com.example.i18n.I18nState
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.CoapBrandEmblem
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.viewmodel.AdminFeedback
import com.example.ui.viewmodel.AdminViewModel
import com.example.update.EXPECTED_PACKAGE_ID
import com.example.update.InstalledAppVersion

private enum class AdminSection(val labelKey: String, val icon: ImageVector, val tag: String) {
    ACCOUNT("nav.my_account", Icons.Rounded.Person, "admin_tab_account"),
    DASHBOARD("admin.dashboard", Icons.Rounded.Dashboard, "admin_tab_dashboard"),
    CONTENT("admin.content", Icons.Rounded.Article, "admin_tab_content"),
    USERS("admin.users", Icons.Rounded.Group, "admin_tab_users"),
    LANGUAGES("admin.languages", Icons.Rounded.Language, "admin_tab_languages"),
    UPDATES("admin.updates", Icons.Rounded.SystemUpdate, "admin_tab_updates"),
    SETTINGS("admin.settings", Icons.Rounded.Settings, "admin_tab_settings"),
    AUDIT("admin.audit", Icons.Rounded.History, "admin_tab_audit"),
}

private fun allowedSectionsForRole(role: AdminRole): List<AdminSection> = when (role) {
    AdminRole.USER -> listOf(AdminSection.ACCOUNT)
    AdminRole.CONTENT_EDITOR -> listOf(AdminSection.CONTENT, AdminSection.DASHBOARD, AdminSection.ACCOUNT)
    AdminRole.REVIEWER -> listOf(AdminSection.CONTENT, AdminSection.LANGUAGES, AdminSection.DASHBOARD, AdminSection.AUDIT, AdminSection.ACCOUNT)
    AdminRole.DAWAH_COORDINATOR -> listOf(AdminSection.CONTENT, AdminSection.DASHBOARD, AdminSection.ACCOUNT)
    AdminRole.ADMIN, AdminRole.SUPER_ADMIN -> listOf(
        AdminSection.DASHBOARD,
        AdminSection.CONTENT,
        AdminSection.USERS,
        AdminSection.LANGUAGES,
        AdminSection.UPDATES,
        AdminSection.SETTINGS,
        AdminSection.AUDIT,
        AdminSection.ACCOUNT,
    )
}

private fun defaultTitleForRole(role: AdminRole): String = when (role) {
    AdminRole.USER -> "My Account"
    AdminRole.CONTENT_EDITOR -> "Content Studio"
    AdminRole.REVIEWER -> "Review Desk"
    AdminRole.DAWAH_COORDINATOR -> "Da’wah Hub"
    AdminRole.ADMIN -> "Admin Workspace"
    AdminRole.SUPER_ADMIN -> "Super Admin Workspace"
}

@Composable
fun AdminControlPanelScreen(
    adminViewModel: AdminViewModel,
    session: AdminSession?,
    hasSuperAdmin: Boolean?,
    stats: AdminDashboardStats,
    content: List<AdminContentEntity>,
    users: List<AdminUserEntity>,
    settings: List<AdminSettingEntity>,
    auditLogs: List<AuditLogEntity>,
    networkStatus: NetworkStatus,
    storageSummary: StorageSummary,
    feedback: AdminFeedback?,
    recoveryCode: String?,
    exportedBackupJson: String?,
    i18nState: I18nState = I18nState(),
    installedVersion: InstalledAppVersion = InstalledAppVersion(EXPECTED_PACKAGE_ID, 1L, "1.0.0", ""),
    onCheckUpdatesNow: () -> Unit = {},
    onBack: () -> Unit,
    onOpenAtawhid: () -> Unit = onBack,
    onOpenDownloads: () -> Unit = onBack,
    onOpenBookmarks: () -> Unit = onBack,
    onOpenDuaQuran: () -> Unit = onBack,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val i18n = LocalCoapI18n.current

    // Share exported JSON backup via native Android Sharesheet
    LaunchedEffect(exportedBackupJson) {
        if (!exportedBackupJson.isNullOrBlank()) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "COAP Ecosystem Backup Bundle (v1)")
                putExtra(Intent.EXTRA_TEXT, exportedBackupJson)
            }
            runCatching {
                context.startActivity(Intent.createChooser(sendIntent, "Export COAP Backup Bundle"))
            }
            adminViewModel.dismissExportedBackup()
        }
    }

    if (recoveryCode != null) {
        RecoveryCodeDialog(code = recoveryCode, onDismiss = { adminViewModel.dismissRecoveryCode() })
    }

    if (session == null) {
        AdminAuthScreen(
            hasSuperAdmin = hasSuperAdmin,
            feedback = feedback,
            onBack = onBack,
            onClaimSuperAdmin = { n, e, p, c -> adminViewModel.claimSuperAdmin(n, e, p, c) },
            onRegister = { n, e, p, c -> adminViewModel.registerAccount(n, e, p, c) },
            onSignIn = { e, p -> adminViewModel.signIn(e, p) },
            onRecover = { e, rc, np, c -> adminViewModel.recoverAccount(e, rc, np, c) },
        )
        return
    }

    val allowedSections = remember(session.role) { allowedSectionsForRole(session.role) }
    var activeSectionName by rememberSaveable(session.userId) {
        mutableStateOf(allowedSections.first().name)
    }
    val activeSection = remember(activeSectionName, allowedSections) {
        allowedSections.firstOrNull { it.name == activeSectionName } ?: allowedSections.first()
    }
    var editingContent by remember { mutableStateOf<AdminContentEntity?>(null) }
    var showContentEditor by remember { mutableStateOf(false) }
    var selectedDomain by remember(session.userId) {
        mutableStateOf(
            if (session.role == AdminRole.DAWAH_COORDINATOR) ContentDomain.MENTORSHIP else ContentDomain.ARTICLE
        )
    }
    var editingUser by remember { mutableStateOf<AdminUserEntity?>(null) }
    var showUserEditor by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingDeleteContent by remember { mutableStateOf<AdminContentEntity?>(null) }
    var pendingDeleteUser by remember { mutableStateOf<AdminUserEntity?>(null) }

    val currentUserRecord = remember(users, session.userId) {
        users.firstOrNull { it.id == session.userId }
    }

    // Zero-permission SAF Document Picker for importing JSON backups directly
    val openBundleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { adminViewModel.importBackup(it) }
        }
    }

    val canManageContent = RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_CONTENT) ||
        RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_DAWAH) ||
        RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_ANNOUNCEMENTS)
    val canManageUsers = RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_USERS) ||
        RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_ADMINS)
    val canPublishDirectly = RolePermissions.hasPermission(session.role, AdminPermission.REVIEW_PUBLISH)

    Scaffold(
        floatingActionButton = {
            if (activeSection == AdminSection.CONTENT && canManageContent) {
                FloatingActionButton(
                    onClick = {
                        editingContent = null
                        showContentEditor = true
                    },
                    containerColor = CoapNavyDeep,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_fab_add_content"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create content")
                }
            } else if (activeSection == AdminSection.USERS && canManageUsers) {
                FloatingActionButton(
                    onClick = {
                        editingUser = null
                        showUserEditor = true
                    },
                    containerColor = CoapNavyDeep,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_fab_add_user"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add user or administrator")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            // Top Bar displaying the active role workspace
            Surface(
                color = CoapNavyDeep,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to app", tint = Color.White)
                    }
                    CoapBrandEmblem(modifier = Modifier.size(36.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (session.role == AdminRole.USER) i18n.t("nav.my_account") else defaultTitleForRole(session.role),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            PillBadge(
                                text = i18n.t("role.${session.role.key}"),
                                containerColor = CoapGold.copy(alpha = 0.25f),
                                contentColor = CoapGold,
                            )
                            Text(
                                text = session.email,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                    }
                    IconButton(
                        onClick = { adminViewModel.signOut() },
                        modifier = Modifier.testTag("admin_logout_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = i18n.t("auth.logout"), tint = Color.White)
                    }
                }
            }

            if (feedback != null) {
                NoticeBanner(
                    text = feedback.message,
                    isWarning = feedback.isError,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxSize()) {
                val wideLayout = maxWidth >= 720.dp && allowedSections.size > 1

                val sectionBody: @Composable () -> Unit = {
                    when (activeSection) {
                        AdminSection.ACCOUNT -> AccountHomeTab(
                            session = session,
                            userRecord = currentUserRecord,
                            stats = stats,
                            onUpdateProfile = { name, dept, notes ->
                                adminViewModel.updateOwnProfile(name, dept, notes)
                            },
                            onOpenAtawhid = onOpenAtawhid,
                            onOpenDownloads = onOpenDownloads,
                            onOpenBookmarks = onOpenBookmarks,
                            onOpenDuaQuran = onOpenDuaQuran,
                            onDeleteOwnAccount = { pass -> adminViewModel.deleteOwnAccount(pass) },
                        )

                        AdminSection.DASHBOARD -> AdminDashboardTab(
                            stats = stats,
                            networkStatus = networkStatus,
                            storageSummary = storageSummary,
                            recentLogs = if (RolePermissions.hasPermission(session.role, AdminPermission.VIEW_AUDIT_LOGS)) auditLogs.take(8) else emptyList(),
                            onNavigateToContent = { domain ->
                                if (domain != null) selectedDomain = domain
                                if (AdminSection.CONTENT in allowedSections) {
                                    activeSectionName = AdminSection.CONTENT.name
                                }
                            },
                            onNavigateToUsers = {
                                if (AdminSection.USERS in allowedSections) {
                                    activeSectionName = AdminSection.USERS.name
                                }
                            },
                            onNavigateToSettings = {
                                if (AdminSection.SETTINGS in allowedSections) {
                                    activeSectionName = AdminSection.SETTINGS.name
                                }
                            },
                            onNavigateToAudit = {
                                if (AdminSection.AUDIT in allowedSections) {
                                    activeSectionName = AdminSection.AUDIT.name
                                }
                            },
                            onExportBackup = { adminViewModel.exportBackup() },
                        )

                        AdminSection.CONTENT -> AdminContentCmsTab(
                            content = content,
                            selectedDomain = selectedDomain,
                            onSelectDomain = { selectedDomain = it },
                            canManageContent = canManageContent,
                            canPublishDirectly = canPublishDirectly,
                            sessionRole = session.role,
                            onCreate = {
                                editingContent = null
                                showContentEditor = true
                            },
                            onEdit = {
                                editingContent = it
                                showContentEditor = true
                            },
                            onStatusChange = { id, status, sched ->
                                adminViewModel.transitionContentStatus(id, status, sched)
                            },
                            onRequestDelete = { pendingDeleteContent = it },
                        )

                        AdminSection.USERS -> AdminUsersRbacTab(
                            users = users,
                            actorRole = session.role,
                            canManageUsers = canManageUsers,
                            onEditUser = {
                                editingUser = it
                                showUserEditor = true
                            },
                            onRequestDelete = { pendingDeleteUser = it },
                        )

                        AdminSection.LANGUAGES -> {
                            val trRecords by adminViewModel.translationRecords.collectAsStateWithLifecycle()
                            val glossaryTerms by adminViewModel.islamicGlossary.collectAsStateWithLifecycle()
                            val providerConfig by adminViewModel.translationProviderConfig.collectAsStateWithLifecycle()
                            val learnProgress by adminViewModel.learningProgress.collectAsStateWithLifecycle()
                            val learnProfile by adminViewModel.learningProfile.collectAsStateWithLifecycle()
                            val canReview = RolePermissions.hasPermission(session.role, AdminPermission.REVIEW_PUBLISH) ||
                                RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_SETTINGS)
                            AdminLanguagesTab(
                                i18nState = i18nState,
                                canManage = RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_SETTINGS),
                                canReview = canReview,
                                translationRecords = trRecords,
                                glossaryTerms = glossaryTerms,
                                providerConfig = providerConfig,
                                learningCompletedCount = learnProgress.count { it.completed },
                                learningTotalXp = learnProfile?.totalXp ?: 0,
                                learningStreak = learnProfile?.currentStreak ?: 0,
                                learningCertCount = learnProfile?.earnedCertificatesCsv
                                    ?.split(",")?.count { it.isNotBlank() } ?: 0,
                                onAddLanguage = { c, d, n, rtl -> adminViewModel.addCustomLanguage(c, d, n, rtl) },
                                onRemoveLanguage = { c -> adminViewModel.removeCustomLanguage(c) },
                                onSetDefaultLanguage = { c -> adminViewModel.setDefaultLanguage(c) },
                                onPublishOverride = { lc, k, v -> adminViewModel.publishTranslationOverride(lc, k, v) },
                                onSaveWorkflow = { k, en, ny, ar, st, pr ->
                                    adminViewModel.saveTranslationWorkflow(k, en, ny, ar, st, pr)
                                },
                                onSaveGlossaryTerm = { adminViewModel.saveGlossaryTerm(it) },
                                onSaveProviderConfig = { adminViewModel.saveTranslationProviderConfig(it) },
                            )
                        }

                        AdminSection.UPDATES -> AdminUpdatesTab(
                            settings = settings,
                            installedVersion = installedVersion,
                            canManage = RolePermissions.hasPermission(session.role, AdminPermission.MANAGE_SETTINGS),
                            onUpdateSetting = { setting, value -> adminViewModel.updateSetting(setting, value) },
                            onCheckUpdatesNow = onCheckUpdatesNow,
                        )

                        AdminSection.SETTINGS -> AdminSettingsSyncTab(
                            settings = settings,
                            sessionRole = session.role,
                            onUpdateSetting = { setting, value -> adminViewModel.updateSetting(setting, value) },
                            onExportBackup = { adminViewModel.exportBackup() },
                            onOpenImportPaste = { showImportDialog = true },
                            onOpenImportFile = { openBundleLauncher.launch(arrayOf("application/json", "text/*")) },
                        )

                        AdminSection.AUDIT -> AdminAuditLogsTab(
                            logs = auditLogs,
                            sessionRole = session.role,
                        )
                    }
                }

                if (allowedSections.size == 1) {
                    Box(modifier = Modifier.fillMaxSize()) { sectionBody() }
                } else if (wideLayout) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            allowedSections.forEach { sec ->
                                val selected = activeSection == sec
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) CoapNavyDeep else Color.Transparent)
                                        .clickable { activeSectionName = sec.name }
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                        .testTag(sec.tag),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        sec.icon,
                                        contentDescription = i18n.t(sec.labelKey),
                                        tint = if (selected) CoapGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = i18n.t(sec.labelKey),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            sectionBody()
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(allowedSections) { sec ->
                                val selected = activeSection == sec
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CoapNavyDeep else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { activeSectionName = sec.name }
                                        .testTag(sec.tag),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            sec.icon,
                                            contentDescription = i18n.t(sec.labelKey),
                                            tint = if (selected) CoapGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = i18n.t(sec.labelKey),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            sectionBody()
                        }
                    }
                }
            }
        }
    }

    if (showContentEditor) {
        AdminContentEditorDialog(
            initial = editingContent,
            defaultDomain = selectedDomain,
            canPublishDirectly = canPublishDirectly,
            onDismiss = { showContentEditor = false },
            onSave = { item ->
                adminViewModel.saveContent(item)
                showContentEditor = false
            },
        )
    }

    if (showUserEditor) {
        AdminUserEditorDialog(
            initial = editingUser,
            actorRole = session.role,
            onDismiss = { showUserEditor = false },
            onSave = { id, name, email, role, status, dept, notes, pass ->
                adminViewModel.saveUser(id, name, email, role, status, dept, notes, pass)
                showUserEditor = false
            },
        )
    }

    if (showImportDialog) {
        BackupImportDialog(
            onDismiss = { showImportDialog = false },
            onImport = { raw ->
                adminViewModel.importBackup(raw)
                showImportDialog = false
            },
        )
    }

    pendingDeleteContent?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteContent = null },
            title = { Text("Delete Content Item?") },
            text = { Text("Permanently remove '${item.title}'? This action is recorded in the audit log.") },
            confirmButton = {
                TextButton(onClick = {
                    adminViewModel.deleteContent(item.id)
                    pendingDeleteContent = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteContent = null }) { Text("Cancel") } },
        )
    }

    pendingDeleteUser?.let { acct ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            title = { Text("Remove Account?") },
            text = { Text("Remove '${acct.email}' (${acct.role}) from the directory?") },
            confirmButton = {
                TextButton(onClick = {
                    adminViewModel.deleteUser(acct.id)
                    pendingDeleteUser = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteUser = null }) { Text("Cancel") } },
        )
    }
}
