package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminSettingEntity
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapTeal
import com.example.update.DEFAULT_UPDATE_ENDPOINT
import com.example.update.EXPECTED_PACKAGE_ID
import com.example.update.InstalledAppVersion
import com.example.update.UPDATE_MANIFEST_SCHEMA
import com.example.update.UpdatePolicyConfig
import com.example.update.UpdateSecurityVerifier

/**
 * Administrator App Update Management panel controlling:
 * - Central HTTPS update manifest endpoint
 * - Automatic startup & periodic check policy
 * - Mandatory vs optional minimum versionCode
 * - Update announcements synced with Web Admin Portal (/admin-portal/)
 * - Release compatibility verification summary
 */
@Composable
fun AdminUpdatesTab(
    settings: List<AdminSettingEntity>,
    installedVersion: InstalledAppVersion,
    canManage: Boolean,
    onUpdateSetting: (AdminSettingEntity, String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
) {
    val policy = remember(settings) { UpdatePolicyConfig.fromSettings(settings) }
    val settingByKey = remember(settings) { settings.associateBy { it.key } }

    var endpointDraft by remember(policy.endpointUrl) { mutableStateOf(policy.endpointUrl) }
    var intervalDraft by remember(policy.checkIntervalHours) { mutableStateOf(policy.checkIntervalHours.toString()) }
    var minVersionDraft by remember(policy.mandatoryMinVersionCode) { mutableStateOf(policy.mandatoryMinVersionCode.toString()) }
    var annTitleDraft by remember(policy.announcementTitle) { mutableStateOf(policy.announcementTitle) }
    var annBodyDraft by remember(policy.announcementBody) { mutableStateOf(policy.announcementBody) }
    var validationMsg by remember { mutableStateOf<String?>(null) }

    fun saveKey(key: String, label: String, description: String, value: String) {
        val existing = settingByKey[key] ?: AdminSettingEntity(
            key = key,
            value = value,
            category = "Updates",
            label = label,
            description = description,
        )
        onUpdateSetting(existing, value)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CoapTeal.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = CoapTeal)
                        Text("Android Update Management", style = MaterialTheme.typography.titleMedium)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillBadge("v${installedVersion.versionName} (${installedVersion.versionCode})", CoapEmerald.copy(alpha = 0.14f), CoapEmerald)
                        PillBadge(UPDATE_MANIFEST_SCHEMA, CoapTeal.copy(alpha = 0.14f), CoapTeal)
                    }
                    Text(
                        "Package ID: $EXPECTED_PACKAGE_ID",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    )
                    if (installedVersion.signingCertSha256.isNotBlank()) {
                        Text(
                            "Active Signing Cert SHA-256: ${installedVersion.signingCertSha256.take(32)}…",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    OutlinedButton(
                        onClick = onCheckUpdatesNow,
                        modifier = Modifier.testTag("admin_check_updates_now_btn"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Endpoint & Check Now")
                    }
                }
            }
        }

        if (!canManage) {
            item {
                NoticeBanner("Read-only view: only Administrators can change update policy or announcements.", isWarning = false)
            }
        }
        if (validationMsg != null) {
            item {
                NoticeBanner(validationMsg.orEmpty(), isWarning = true)
            }
        }

        // Release Endpoint & Check Policy
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Release Endpoint & Schedule", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Update Checks", style = MaterialTheme.typography.bodyMedium)
                            Text("Never blocks offline access when unreachable.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = policy.enabled,
                            enabled = canManage,
                            onCheckedChange = {
                                saveKey(UpdatePolicyConfig.KEY_ENABLED, "Enable Automatic App Update Checks", "Checks official HTTPS endpoint when online.", it.toString())
                            },
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Check on Launch & Reconnect", style = MaterialTheme.typography.bodyMedium)
                            Text("Runs silently respecting the check interval below.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = policy.autoCheckOnStart,
                            enabled = canManage,
                            onCheckedChange = {
                                saveKey(UpdatePolicyConfig.KEY_AUTO_CHECK, "Check for Updates on Startup", "Automatically checks when app launches online.", it.toString())
                            },
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wi-Fi Only Periodic Checks", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = policy.wifiOnly,
                            enabled = canManage,
                            onCheckedChange = {
                                saveKey(UpdatePolicyConfig.KEY_WIFI_ONLY, "Wi-Fi Only Periodic Update Checks", "Restrict background checks to Wi-Fi.", it.toString())
                            },
                        )
                    }
                    OutlinedTextField(
                        value = endpointDraft,
                        onValueChange = { endpointDraft = it; validationMsg = null },
                        label = { Text("Central Update Manifest URL (HTTPS)") },
                        placeholder = { Text(DEFAULT_UPDATE_ENDPOINT) },
                        enabled = canManage,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = intervalDraft,
                        onValueChange = { intervalDraft = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Periodic Check Interval (Hours, 1–168)") },
                        enabled = canManage,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (canManage) {
                        Button(
                            onClick = {
                                val candidate = endpointDraft.trim().ifBlank { DEFAULT_UPDATE_ENDPOINT }
                                val host = UpdateSecurityVerifier.extractHostIfHttps(candidate)
                                if (host == null || !UpdateSecurityVerifier.isTrustedUpdateUrl(candidate, host)) {
                                    validationMsg = "Endpoint must be a valid public HTTPS URL (no HTTP, localhost, or private IP)."
                                    return@Button
                                }
                                val hours = (intervalDraft.toIntOrNull() ?: 12).coerceIn(1, 168)
                                validationMsg = null
                                saveKey(UpdatePolicyConfig.KEY_ENDPOINT_URL, "Central Update Manifest URL (HTTPS)", "Official release manifest URL.", candidate)
                                saveKey(UpdatePolicyConfig.KEY_INTERVAL_HOURS, "Periodic Update Check Interval (Hours)", "Background check interval.", hours.toString())
                            },
                            modifier = Modifier.testTag("admin_save_update_endpoint_btn"),
                        ) {
                            Text("Save Endpoint & Schedule")
                        }
                    }
                }
            }
        }

        // Mandatory vs Optional Control
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mandatory vs Optional Policy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Force Mandatory Update", style = MaterialTheme.typography.bodyMedium)
                            Text("Disables 'Later' dismissal when a newer compatible APK is available.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = policy.forceMandatory,
                            enabled = canManage,
                            onCheckedChange = {
                                saveKey(UpdatePolicyConfig.KEY_FORCE_MANDATORY, "Force Mandatory Update Prompt", "Require users to keep update prompt active.", it.toString())
                            },
                        )
                    }
                    OutlinedTextField(
                        value = minVersionDraft,
                        onValueChange = { minVersionDraft = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Minimum Mandatory versionCode") },
                        enabled = canManage,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (canManage) {
                        Button(
                            onClick = {
                                val minCode = (minVersionDraft.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                                saveKey(UpdatePolicyConfig.KEY_MANDATORY_MIN_VERSION, "Minimum Mandatory versionCode", "Installed apps below this code must update.", minCode.toString())
                            },
                        ) {
                            Text("Save Minimum Version")
                        }
                    }
                }
            }
        }

        // Administrator Update Announcement Composer
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Update Announcement", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Displays a custom banner on the Home screen and inside the Update dialog. Synced with the Web Admin Portal via coap-ecosystem-bundle-v1.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = annTitleDraft,
                        onValueChange = { annTitleDraft = it },
                        label = { Text("Announcement Title") },
                        enabled = canManage,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = annBodyDraft,
                        onValueChange = { annBodyDraft = it },
                        label = { Text("Announcement Message") },
                        enabled = canManage,
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (canManage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    saveKey(UpdatePolicyConfig.KEY_ANNOUNCEMENT_TITLE, "Update Announcement Title", "Headline shown on update notices.", annTitleDraft.trim())
                                    saveKey(UpdatePolicyConfig.KEY_ANNOUNCEMENT_BODY, "Update Announcement Message", "Message shown on update notices.", annBodyDraft.trim())
                                },
                                modifier = Modifier.testTag("admin_save_update_announcement_btn"),
                            ) {
                                Text("Publish Announcement")
                            }
                            if (policy.announcementTitle.isNotBlank() || policy.announcementBody.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        annTitleDraft = ""
                                        annBodyDraft = ""
                                        saveKey(UpdatePolicyConfig.KEY_ANNOUNCEMENT_TITLE, "Update Announcement Title", "Headline shown on update notices.", "")
                                        saveKey(UpdatePolicyConfig.KEY_ANNOUNCEMENT_BODY, "Update Announcement Message", "Message shown on update notices.", "")
                                    },
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Security & Compatibility Checklist Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CoapEmerald.copy(alpha = 0.08f)),
                border = BorderStroke(1.dp, CoapEmerald.copy(alpha = 0.4f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = CoapEmerald, modifier = Modifier.size(18.dp))
                        Text("GitHub Actions Release Safeguards", style = MaterialTheme.typography.titleSmall, color = CoapEmerald)
                    }
                    Text("• Keeps package ID '$EXPECTED_PACKAGE_ID' unchanged across releases.", style = MaterialTheme.typography.bodySmall)
                    Text("• Increments versionCode automatically per release run.", style = MaterialTheme.typography.bodySmall)
                    Text("• Requires persistent GitHub Secrets (ANDROID_KEYSTORE_BASE64, STORE_PASSWORD, KEY_PASSWORD) before publishing official releases.", style = MaterialTheme.typography.bodySmall)
                    Text("• Verifies HTTPS host, SHA-256 checksum, and signing certificate match before Android installation.", style = MaterialTheme.typography.bodySmall)
                    Text("• Never stores signing keys, passwords, or secrets inside app code or browser portal.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
