package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.AdminContentEntity
import com.example.data.model.AdminRole
import com.example.data.model.AdminUserEntity
import com.example.data.model.ContentDomain
import com.example.data.model.PublishStatus
import com.example.data.model.RolePermissions

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminContentEditorDialog(
    initial: AdminContentEntity?,
    defaultDomain: ContentDomain,
    canPublishDirectly: Boolean,
    onDismiss: () -> Unit,
    onSave: (AdminContentEntity) -> Unit,
) {
    var domain by remember { mutableStateOf(initial?.let { ContentDomain.fromKey(it.domain) } ?: defaultDomain) }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(initial?.subtitle.orEmpty()) }
    var body by remember { mutableStateOf(initial?.body.orEmpty()) }
    var arabicText by remember { mutableStateOf(initial?.arabicText.orEmpty()) }
    var sourceEdition by remember { mutableStateOf(initial?.sourceEdition.orEmpty()) }
    var language by remember { mutableStateOf(initial?.language ?: "EN") }
    var category by remember { mutableStateOf(initial?.category ?: "General") }
    var mediaUrl by remember { mutableStateOf(initial?.mediaUrl.orEmpty()) }
    var status by remember { mutableStateOf(initial?.let { PublishStatus.fromKey(it.status) } ?: PublishStatus.DRAFT) }
    var isFeatured by remember { mutableStateOf(initial?.isFeatured ?: false) }
    var isOfflineApproved by remember { mutableStateOf(initial?.isOfflineApproved ?: true) }

    val availableStatuses = if (canPublishDirectly) {
        PublishStatus.entries
    } else {
        listOf(PublishStatus.DRAFT, PublishStatus.IN_REVIEW)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Content Item" else "Edit Content Item") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Content Domain", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ContentDomain.entries.forEach { d ->
                        FilterChip(
                            selected = domain == d,
                            onClick = { domain = d },
                            label = { Text(d.label.substringBefore(" ")) },
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_content_title_input"),
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtitle / Summary") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Body / Details / Notes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = arabicText,
                    onValueChange = { arabicText = it },
                    label = { Text("Arabic Text (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sourceEdition,
                    onValueChange = { sourceEdition = it },
                    label = { Text("Source / Edition Attribution") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = language,
                        onValueChange = { language = it.uppercase().take(4) },
                        label = { Text("Lang") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(2f),
                    )
                }
                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = { mediaUrl = it },
                    label = { Text("External HTTPS Link / Media URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Publication Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    availableStatuses.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFeatured, onCheckedChange = { isFeatured = it })
                    Text("Featured item", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isOfflineApproved, onCheckedChange = { isOfflineApproved = it })
                    Text("Approve for Offline Download Centre", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val base = initial ?: AdminContentEntity(id = "", domain = domain.key, title = title)
                    onSave(
                        base.copy(
                            domain = domain.key,
                            title = title,
                            subtitle = subtitle,
                            body = body,
                            arabicText = arabicText,
                            sourceEdition = sourceEdition,
                            language = language.ifBlank { "EN" },
                            category = category.ifBlank { "General" },
                            mediaUrl = mediaUrl,
                            status = status.key,
                            isFeatured = isFeatured,
                            isOfflineApproved = isOfflineApproved,
                        )
                    )
                },
                enabled = title.trim().length >= 2,
                modifier = Modifier.testTag("admin_content_save_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminUserEditorDialog(
    initial: AdminUserEntity?,
    actorRole: AdminRole,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        fullName: String,
        email: String,
        role: AdminRole,
        status: AccountStatus,
        department: String,
        notes: String,
        newPassphrase: String?,
    ) -> Unit,
) {
    val assignable = RolePermissions.assignableRoles(actorRole)
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var role by remember {
        mutableStateOf(
            initial?.let { AdminRole.fromKey(it.role) }?.takeIf { it in assignable }
                ?: assignable.lastOrNull()
                ?: AdminRole.USER
        )
    }
    var status by remember { mutableStateOf(initial?.let { AccountStatus.fromKey(it.status) } ?: AccountStatus.ACTIVE) }
    var department by remember { mutableStateOf(initial?.department ?: "Da’wah") }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }
    var newPassphrase by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add User / Admin" else "Edit Account") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_user_name_input"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_user_email_input"),
                )
                Text("Role (RBAC)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    assignable.forEach { r ->
                        FilterChip(
                            selected = role == r,
                            onClick = { role = r },
                            label = { Text(r.label.substringBefore(" ")) },
                        )
                    }
                }
                Text("Account Status", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Department / Team") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Mentorship Info") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (RolePermissions.canAccessPanel(role)) {
                    OutlinedTextField(
                        value = newPassphrase,
                        onValueChange = { newPassphrase = it },
                        label = {
                            Text(if (initial == null) "Initial Passphrase (8+ chars) *" else "Reset Passphrase (optional)")
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial?.id,
                        fullName,
                        email,
                        role,
                        status,
                        department,
                        notes,
                        newPassphrase.takeIf { it.isNotBlank() },
                    )
                },
                enabled = fullName.isNotBlank() && email.contains("@"),
                modifier = Modifier.testTag("admin_user_save_button"),
            ) {
                Text("Save Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun RecoveryCodeDialog(
    code: String,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Your Recovery Code") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Store this one-time recovery code safely offline. It is shown only once and is saved exclusively as a salted SHA-256 hash.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = code,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("I Saved It") }
        },
    )
}

@Composable
fun BackupImportDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
) {
    var jsonText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Ecosystem Bundle JSON") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paste a 'coap-ecosystem-bundle-v1' JSON exported from the Web Admin Portal or another Android admin backup.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    label = { Text("Backup JSON") },
                    minLines = 6,
                    maxLines = 10,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(jsonText) },
                enabled = jsonText.trim().startsWith("{"),
            ) { Text("Validate & Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
