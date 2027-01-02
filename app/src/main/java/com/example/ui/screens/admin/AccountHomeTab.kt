package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminDashboardStats
import com.example.data.model.AdminRole
import com.example.data.model.AdminUserEntity
import com.example.data.model.RolePermissions
import com.example.data.repository.AdminSession
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.PillBadge
import com.example.ui.components.QuickMetricPill
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapTeal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountHomeTab(
    session: AdminSession,
    userRecord: AdminUserEntity?,
    stats: AdminDashboardStats,
    onUpdateProfile: (fullName: String, department: String, notes: String) -> Unit,
    onOpenAtawhid: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenDuaQuran: () -> Unit,
    onDeleteOwnAccount: (confirmationPassphrase: String) -> Unit = {},
) {
    var fullName by rememberSaveable(session.userId, session.fullName) { mutableStateOf(session.fullName) }
    var department by rememberSaveable(session.userId, userRecord?.department) {
        mutableStateOf(userRecord?.department ?: if (session.role == AdminRole.USER) "Community Learner" else "COAP Team")
    }
    var notes by rememberSaveable(session.userId, userRecord?.notes) {
        mutableStateOf(userRecord?.notes.orEmpty())
    }
    val i18n = LocalCoapI18n.current

    val permissions = remember(session.role) { RolePermissions.permissionsFor(session.role) }
    val responsibilities = remember(session.role) {
        when (session.role) {
            AdminRole.SUPER_ADMIN -> listOf(
                "Full control over administrator accounts, roles, and permissions",
                "Approve, schedule, publish, archive, and delete all content",
                "Manage global settings, backups, and security audit logs",
            )
            AdminRole.ADMIN -> listOf(
                "Manage learner, editor, reviewer, and coordinator accounts",
                "Review, publish, schedule, and organize ecosystem content",
                "Configure app settings, backups, and review audit logs",
            )
            AdminRole.CONTENT_EDITOR -> listOf(
                "Create and edit articles, Qur’an guides, Du’a, courses, and downloads",
                "Submit completed drafts into the Review Queue for approval",
                "Track publication status across your content studio",
            )
            AdminRole.REVIEWER -> listOf(
                "Review submitted content for accuracy and source attribution",
                "Approve, schedule, publish, or archive reviewed items",
                "Post announcements and inspect activity audit logs",
            )
            AdminRole.DAWAH_COORDINATOR -> listOf(
                "Manage New Muslim mentorship records and follow-ups",
                "Publish Da’wah activity reports and community announcements",
                "Coordinate outreach updates for offline & online learners",
            )
            AdminRole.USER -> listOf(
                "Track personal ATAW-HID 7-stage progress and quiz scores",
                "Save bookmarks, study notes, and offline reading packs",
                "Manage your personal profile and access Daily Du’a & Qur’an offline",
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Account Identity Header
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = CoapTeal)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.fullName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = session.email,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PillBadge(
                        text = i18n.t("role.${session.role.key}"),
                        containerColor = CoapNavy.copy(alpha = 0.12f),
                        contentColor = CoapNavy,
                    )
                }
                Text(
                    text = "Department / Group: ${userRecord?.department ?: "Community Learner"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Personal Learning Progress Summary
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(i18n.t("account.learning_overview"), style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickMetricPill(i18n.t("nav.atawhid"), "${stats.totalLessonsCompleted}", CoapTeal)
                    QuickMetricPill(i18n.t("atawhid.assess"), "${stats.totalQuizzesPassed}", CoapGold)
                    QuickMetricPill(i18n.t("nav.bookmarks"), "${stats.totalLearnerBookmarks}", CoapNavy)
                    QuickMetricPill(i18n.t("account.notes"), "${stats.totalLearnerNotes}", CoapTeal)
                    QuickMetricPill(i18n.t("dl.used"), "${stats.completedDownloadsCount}", CoapGold)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(onClick = onOpenAtawhid, modifier = Modifier.testTag("account_open_atawhid")) {
                        Icon(Icons.Rounded.Star, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(i18n.t("nav.atawhid"))
                    }
                    OutlinedButton(onClick = onOpenDownloads, modifier = Modifier.testTag("account_open_downloads")) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(i18n.t("nav.downloads"))
                    }
                    OutlinedButton(onClick = onOpenBookmarks, modifier = Modifier.testTag("account_open_bookmarks")) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(i18n.t("nav.bookmarks"))
                    }
                    OutlinedButton(onClick = onOpenDuaQuran, modifier = Modifier.testTag("account_open_dua")) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null)
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Text(i18n.t("nav.dua_quran"))
                    }
                }
            }
        }

        // Role Responsibilities & Permissions
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = i18n.t("account.responsibilities"),
                    style = MaterialTheme.typography.titleMedium,
                )
                responsibilities.forEach { line ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = CoapTeal,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Text(line, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (permissions.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Granted Workspace Permissions (${permissions.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = CoapGold,
                    )
                    permissions.forEach { perm ->
                        Text(
                            text = "• ${perm.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Self-Service Profile Editor (never edits role or account status)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(i18n.t("account.edit_profile"), style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(i18n.t("auth.full_name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_profile_name"),
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text(i18n.t("account.department")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("account_profile_dept"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(i18n.t("account.notes")) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("account_profile_notes"),
                )
                Button(
                    onClick = { onUpdateProfile(fullName, department, notes) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("account_profile_save"),
                ) {
                    Text(i18n.t("account.save_profile"))
                }
            }
        }

        // Safe Self-Service Account Deletion
        var showDeleteDialog by remember { mutableStateOf(false) }
        var deletePassphrase by remember { mutableStateOf("") }
        OutlinedButton(
            onClick = {
                deletePassphrase = ""
                showDeleteDialog = true
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("account_delete_button"),
        ) {
            Text(i18n.t("account.delete_account"))
        }

        if (showDeleteDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text(i18n.t("account.delete_account")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Enter your passphrase to permanently delete this account. The last active Super Administrator cannot be deleted.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedTextField(
                            value = deletePassphrase,
                            onValueChange = { deletePassphrase = it },
                            label = { Text(i18n.t("auth.passphrase")) },
                            singleLine = true,
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("account_delete_passphrase"),
                        )
                    }
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            val pass = deletePassphrase
                            showDeleteDialog = false
                            deletePassphrase = ""
                            onDeleteOwnAccount(pass)
                        },
                        enabled = deletePassphrase.isNotBlank(),
                    ) {
                        Text(i18n.t("common.delete"), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { showDeleteDialog = false }) {
                        Text(i18n.t("common.cancel"))
                    }
                },
            )
        }

        Spacer(Modifier.height(24.dp))
    }
}
