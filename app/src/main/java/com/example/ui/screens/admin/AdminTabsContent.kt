package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminPermission
import com.example.data.model.AdminRole
import com.example.data.model.AdminSettingEntity
import com.example.data.model.AdminUserEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.ContentDomain
import com.example.data.model.NetworkStatus
import com.example.data.model.PublishStatus
import com.example.data.model.RolePermissions
import com.example.data.model.StorageSummary
import com.example.offline.DownloadStorageManager
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.components.QuickMetricPill
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapTeal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatAdminTime(epochMs: Long): String {
    if (epochMs <= 0L) return "Never"
    return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date(epochMs))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardTab(
    stats: AdminDashboardStats,
    networkStatus: NetworkStatus,
    storageSummary: StorageSummary,
    recentLogs: List<AuditLogEntity>,
    onNavigateToContent: (ContentDomain?) -> Unit,
    onNavigateToUsers: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAudit: () -> Unit,
    onExportBackup: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Live Ecosystem Overview", style = MaterialTheme.typography.titleLarge)
            Text(
                "All metrics below are computed directly from your real Room v3 database and offline storage.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickMetricPill("Total Content", "${stats.totalContent}", CoapTeal)
                QuickMetricPill("Published", "${stats.publishedCount}", CoapEmerald)
                QuickMetricPill("In Review", "${stats.reviewQueueCount}", CoapGold)
                QuickMetricPill("Scheduled", "${stats.scheduledCount}", MaterialTheme.colorScheme.primary)
                QuickMetricPill("Offline Ready", "${stats.offlineApprovedCount}", CoapEmerald)
                QuickMetricPill("Users & Admins", "${stats.totalUsers} (${stats.adminCount} staff)", CoapTeal)
                QuickMetricPill("Mentorship", "${stats.mentorshipCount}", CoapGold)
                QuickMetricPill("Da’wah Reports", "${stats.dawahReportsCount}", MaterialTheme.colorScheme.primary)
            }
        }

        // Content Pipeline Bar Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publication Workflow Distribution", style = MaterialTheme.typography.titleMedium)
                    val total = stats.totalContent.coerceAtLeast(1)
                    WorkflowProgressRow("Published", stats.publishedCount, total, CoapEmerald)
                    WorkflowProgressRow("Draft", stats.draftCount, total, MaterialTheme.colorScheme.outline)
                    WorkflowProgressRow("In Review", stats.reviewQueueCount, total, CoapGold)
                    WorkflowProgressRow("Scheduled", stats.scheduledCount, total, CoapTeal)
                    WorkflowProgressRow("Archived", stats.archivedCount, total, CoapError)
                }
            }
        }

        // System Health & Learner Activity Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("System Health & Learner Activity", style = MaterialTheme.typography.titleMedium)
                    Text("Database Schema: Room v4 (non-destructive migrations 1→2→3→4)", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Connectivity: ${if (networkStatus.isOnline) "Online (${networkStatus.transportLabel})" else "Offline — Local-First Mode"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (networkStatus.isOnline) CoapEmerald else CoapGold,
                    )
                    Text(
                        "Offline Packs: ${stats.completedDownloadsCount} downloaded (${DownloadStorageManager.formatBytes(stats.downloadedStorageBytes)}) · Temp: ${DownloadStorageManager.formatBytes(storageSummary.tempBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Pending Sync Queue: ${stats.pendingSyncQueueCount} · Audit Events: ${stats.totalAuditEvents}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Learner Progress (This Device): ${stats.totalLessonsCompleted} lessons done · ${stats.totalQuizzesPassed} quizzes passed · ${stats.totalLearnerBookmarks} bookmarks · ${stats.totalLearnerNotes} notes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Management Shortcuts
        item {
            Text("Management Shortcuts", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = { onNavigateToContent(ContentDomain.ANNOUNCEMENT) }) { Text("Announcements") }
                OutlinedButton(onClick = { onNavigateToContent(ContentDomain.MENTORSHIP) }) { Text("Mentorship") }
                OutlinedButton(onClick = { onNavigateToContent(ContentDomain.DAWAH_REPORT) }) { Text("Da’wah Reports") }
                OutlinedButton(onClick = { onNavigateToContent(ContentDomain.DOWNLOAD) }) { Text("Books & PDFs") }
                OutlinedButton(onClick = onNavigateToUsers) { Text("Users & Roles") }
                OutlinedButton(onClick = onNavigateToSettings) { Text("App Settings") }
                Button(onClick = onExportBackup, modifier = Modifier.testTag("admin_quick_backup")) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Export Backup")
                }
            }
        }

        // Recent Audit Activity
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Recent Audit Activity", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onNavigateToAudit) { Text("View All") }
            }
        }
        if (recentLogs.isEmpty()) {
            item {
                Text(
                    "No administrative audit entries recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(recentLogs) { log ->
                AuditLogRow(log)
            }
        }
    }
}

@Composable
private fun WorkflowProgressRow(label: String, count: Int, total: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { count.toFloat() / total.toFloat() },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminContentCmsTab(
    content: List<AdminContentEntity>,
    selectedDomain: ContentDomain,
    onSelectDomain: (ContentDomain) -> Unit,
    canManageContent: Boolean,
    canPublishDirectly: Boolean,
    sessionRole: AdminRole,
    onCreate: () -> Unit,
    onEdit: (AdminContentEntity) -> Unit,
    onStatusChange: (id: String, status: PublishStatus, scheduledAt: Long?) -> Unit,
    onRequestDelete: (AdminContentEntity) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterAllDomains by remember { mutableStateOf(false) }
    var statusFilter by remember { mutableStateOf<PublishStatus?>(null) }

    val filtered = remember(content, selectedDomain, filterAllDomains, statusFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        content.filter { item ->
            val domainMatch = filterAllDomains || item.domain == selectedDomain.key
            val statusMatch = statusFilter == null || item.status == statusFilter?.key
            val queryMatch = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.subtitle.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.body.lowercase().contains(q)
            domainMatch && statusMatch && queryMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search content, Du’a, courses, reports...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_cms_search"),
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = filterAllDomains,
                        onClick = { filterAllDomains = true },
                        label = { Text("All (${content.size})") },
                    )
                }
                items(ContentDomain.entries) { domain ->
                    val count = content.count { it.domain == domain.key }
                    FilterChip(
                        selected = !filterAllDomains && selectedDomain == domain,
                        onClick = {
                            filterAllDomains = false
                            onSelectDomain(domain)
                        },
                        label = { Text("${domain.label.substringBefore(" ")} ($count)") },
                    )
                }
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Any Status") },
                    )
                }
                items(PublishStatus.entries) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.label) },
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("No items match this filter.", style = MaterialTheme.typography.titleSmall)
                        if (canManageContent) {
                            Button(onClick = onCreate) { Text("Create New Item") }
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val domain = ContentDomain.fromKey(item.domain)
                val status = PublishStatus.fromKey(item.status)
                val canEditThis = RolePermissions.canManageContentDomain(sessionRole, domain) ||
                    RolePermissions.hasPermission(sessionRole, AdminPermission.MANAGE_CONTENT)
                val statusColor = when (status) {
                    PublishStatus.PUBLISHED -> CoapEmerald
                    PublishStatus.APPROVED -> CoapTeal
                    PublishStatus.IN_REVIEW, PublishStatus.SCHEDULED -> CoapGold
                    PublishStatus.ARCHIVED -> CoapError
                    PublishStatus.DRAFT -> MaterialTheme.colorScheme.outline
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PillBadge(domain.label.substringBefore(" "), CoapTeal.copy(alpha = 0.14f), CoapTeal)
                                PillBadge(status.label, statusColor.copy(alpha = 0.16f), statusColor)
                                if (item.isOfflineApproved) {
                                    PillBadge("Offline", CoapEmerald.copy(alpha = 0.14f), CoapEmerald)
                                }
                            }
                            Text(item.language, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        if (item.subtitle.isNotBlank()) {
                            Text(
                                item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (item.sourceEdition.isNotBlank()) {
                            Text(
                                "Source: ${item.sourceEdition}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (canEditThis) {
                                IconButton(onClick = { onEdit(item) }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit ${item.title}")
                                }
                            }
                            if (status == PublishStatus.DRAFT && canEditThis) {
                                TextButton(onClick = { onStatusChange(item.id, PublishStatus.IN_REVIEW, null) }) {
                                    Text("Submit")
                                }
                            }
                            if (canPublishDirectly && status != PublishStatus.APPROVED && status != PublishStatus.PUBLISHED) {
                                TextButton(onClick = { onStatusChange(item.id, PublishStatus.APPROVED, null) }) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Approve")
                                }
                            }
                            if (canPublishDirectly && status != PublishStatus.PUBLISHED) {
                                TextButton(onClick = { onStatusChange(item.id, PublishStatus.PUBLISHED, null) }) {
                                    Text("Publish")
                                }
                                TextButton(onClick = {
                                    onStatusChange(item.id, PublishStatus.SCHEDULED, System.currentTimeMillis() + 86_400_000L)
                                }) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("+24h")
                                }
                            }
                            if (canPublishDirectly && status != PublishStatus.ARCHIVED) {
                                TextButton(onClick = { onStatusChange(item.id, PublishStatus.ARCHIVED, null) }) {
                                    Text("Archive")
                                }
                            }
                            if (canEditThis) {
                                IconButton(onClick = { onRequestDelete(item) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete ${item.title}", tint = CoapError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminUsersRbacTab(
    users: List<AdminUserEntity>,
    actorRole: AdminRole,
    canManageUsers: Boolean,
    onEditUser: (AdminUserEntity) -> Unit,
    onRequestDelete: (AdminUserEntity) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Accounts Directory (${users.size})", style = MaterialTheme.typography.titleMedium)
            if (!canManageUsers) {
                NoticeBanner("Read-only view: your role cannot modify user accounts.", isWarning = false)
            }
        }
        items(users, key = { it.id }) { acct ->
            val role = AdminRole.fromKey(acct.role)
            val status = AccountStatus.fromKey(acct.status)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = if (role == AdminRole.SUPER_ADMIN) CoapGold else CoapTeal)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(acct.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(acct.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PillBadge(role.label, CoapTeal.copy(alpha = 0.14f), CoapTeal)
                            PillBadge(
                                status.label,
                                if (status == AccountStatus.ACTIVE) CoapEmerald.copy(alpha = 0.14f) else CoapError.copy(alpha = 0.14f),
                                if (status == AccountStatus.ACTIVE) CoapEmerald else CoapError,
                            )
                        }
                    }
                    if (canManageUsers && (actorRole == AdminRole.SUPER_ADMIN || role != AdminRole.SUPER_ADMIN)) {
                        IconButton(onClick = { onEditUser(acct) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit ${acct.email}")
                        }
                        IconButton(onClick = { onRequestDelete(acct) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove ${acct.email}", tint = CoapError)
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(6.dp))
            Text("Role-Based Permission Matrix", style = MaterialTheme.typography.titleMedium)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminRole.entries.forEach { role ->
                        val perms = RolePermissions.permissionsFor(role)
                        Text(role.label, style = MaterialTheme.typography.labelLarge, color = CoapTeal)
                        Text(
                            if (perms.isEmpty()) "Personal account access — opens My Account & learning hub."
                            else perms.joinToString(" · ") { it.label },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (role != AdminRole.USER) HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSettingsSyncTab(
    settings: List<AdminSettingEntity>,
    sessionRole: AdminRole,
    onUpdateSetting: (AdminSettingEntity, String) -> Unit,
    onExportBackup: () -> Unit,
    onOpenImportPaste: () -> Unit,
    onOpenImportFile: () -> Unit,
) {
    val canEdit = RolePermissions.hasPermission(sessionRole, AdminPermission.MANAGE_SETTINGS)
    val canBackup = RolePermissions.hasPermission(sessionRole, AdminPermission.MANAGE_BACKUPS)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            NoticeBanner(
                text = "Cross-Platform Sync Architecture: Because cloud database provisioning (Firebase Firestore) was declined, this Android Admin Panel and the separate responsive Web Admin Portal (/admin-portal/) share the exact 'coap-ecosystem-bundle-v1' JSON schema. Export from either side and import into the other, or configure an HTTPS sync endpoint below.",
                isWarning = false,
            )
        }
        if (canBackup) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Backups & Web Portal Sync", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Exports strip password hashes, salts, and recovery codes automatically for safety.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onExportBackup, modifier = Modifier.testTag("admin_export_backup_btn")) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(onClick = onOpenImportFile, modifier = Modifier.testTag("admin_import_file_btn")) {
                                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Pick File")
                            }
                        }
                        TextButton(onClick = onOpenImportPaste) { Text("Paste JSON Bundle Instead") }
                    }
                }
            }
        }
        items(settings, key = { it.key }) { setting ->
            val isBool = setting.value.equals("true", true) || setting.value.equals("false", true)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                if (isBool) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(setting.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                setting.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = setting.value.equals("true", true),
                            onCheckedChange = { onUpdateSetting(setting, it.toString()) },
                            enabled = canEdit,
                        )
                    }
                } else {
                    var draft by remember(setting.key, setting.value) { mutableStateOf(setting.value) }
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(setting.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            setting.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            enabled = canEdit && setting.key != "backup.last_export_at",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (canEdit && draft != setting.value && setting.key != "backup.last_export_at") {
                            Button(onClick = { onUpdateSetting(setting, draft) }) { Text("Save Setting") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAuditLogsTab(
    logs: List<AuditLogEntity>,
    sessionRole: AdminRole,
) {
    val canView = RolePermissions.hasPermission(sessionRole, AdminPermission.VIEW_AUDIT_LOGS)
    var actionFilter by remember { mutableStateOf("ALL") }
    val actions = listOf("ALL", "LOGIN", "CREATE", "UPDATE", "DELETE", "STATUS_CHANGE", "ROLE_CHANGE", "DENIED", "BACKUP_EXPORT", "BACKUP_IMPORT")

    if (!canView) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            NoticeBanner("Your role does not have permission to view security audit logs.", isWarning = true)
        }
        return
    }

    val filtered = remember(logs, actionFilter) {
        if (actionFilter == "ALL") logs else logs.filter { it.action == actionFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(actions) { act ->
                    FilterChip(
                        selected = actionFilter == act,
                        onClick = { actionFilter = act },
                        label = { Text(act) },
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    "No matching audit events.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(filtered, key = { it.id }) { log ->
                AuditLogRow(log)
            }
        }
    }
}

@Composable
private fun AuditLogRow(log: AuditLogEntity) {
    val badgeColor = when (log.action) {
        "DENIED", "DELETE" -> CoapError
        "LOGIN", "SETUP", "BACKUP_EXPORT", "BACKUP_IMPORT" -> CoapEmerald
        "STATUS_CHANGE", "ROLE_CHANGE" -> CoapGold
        else -> CoapTeal
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillBadge(log.action, badgeColor.copy(alpha = 0.14f), badgeColor)
                Text(
                    formatAdminTime(log.timestamp),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.outline,
                )
            }
            Text(log.summary, style = MaterialTheme.typography.bodySmall)
            Text(
                "${log.actorEmail} (${log.actorRole}) · ${log.entityType}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
