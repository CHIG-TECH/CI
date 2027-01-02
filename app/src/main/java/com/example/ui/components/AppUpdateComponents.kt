package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.offline.DownloadStorageManager
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTeal
import com.example.update.AppUpdateManifest
import com.example.update.InstalledAppVersion
import com.example.update.ReleaseHistoryEntry
import com.example.update.UpdatePolicyConfig
import com.example.update.UpdateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatCheckTime(epochMs: Long): String {
    if (epochMs <= 0L) return "Not checked yet"
    return SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(epochMs))
}

@Composable
fun AppUpdateBanner(
    uiState: UpdateUiState,
    policy: UpdatePolicyConfig,
    installedVersion: InstalledAppVersion,
    onOpenDialog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showAvailable = when (uiState) {
        is UpdateUiState.UpdateAvailable -> !uiState.isDismissed || uiState.isMandatory
        is UpdateUiState.Downloading,
        is UpdateUiState.Verifying,
        is UpdateUiState.ReadyToInstall,
        is UpdateUiState.PermissionRequired,
        -> true
        else -> false
    }

    val showAdminAnnouncement = !showAvailable && policy.announcementBody.isNotBlank()
    if (!showAvailable && !showAdminAnnouncement) return

    val accent = when (uiState) {
        is UpdateUiState.UpdateAvailable -> if (uiState.isMandatory) CoapGold else CoapEmerald
        is UpdateUiState.ReadyToInstall -> CoapEmerald
        is UpdateUiState.PermissionRequired -> CoapGold
        else -> CoapTeal
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDialog)
            .testTag("app_update_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (uiState is UpdateUiState.ReadyToInstall) Icons.Rounded.InstallMobile else Icons.Rounded.SystemUpdate,
                contentDescription = "App update notification",
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when (uiState) {
                    is UpdateUiState.UpdateAvailable -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Update v${uiState.manifest.versionName} Available",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            PillBadge(
                                text = if (uiState.isMandatory) "Required" else "Optional",
                                containerColor = accent.copy(alpha = 0.2f),
                                contentColor = accent,
                            )
                        }
                        Text(
                            text = "Current: v${installedVersion.versionName} · Tap to download & verify safely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is UpdateUiState.Downloading -> {
                        Text(
                            text = "Downloading v${uiState.manifest.versionName} (${(uiState.progressFraction * 100).toInt()}%)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        LinearProgressIndicator(
                            progress = { uiState.progressFraction },
                            color = accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                    }
                    is UpdateUiState.Verifying -> {
                        Text(
                            text = "Verifying SHA-256 & signing compatibility...",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        Text(
                            text = "v${uiState.manifest.versionName} Verified & Ready to Install",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Tap to install while preserving all user data & offline content.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is UpdateUiState.PermissionRequired -> {
                        Text(
                            text = "Install Permission Needed for v${uiState.manifest.versionName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Tap to allow COAP to install the verified update.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        Text(
                            text = policy.announcementTitle.ifBlank { "App Update Announcement" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = policy.announcementBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsAppUpdatesCard(
    installedVersion: InstalledAppVersion,
    uiState: UpdateUiState,
    lastCheckedAt: Long,
    onCheckNow: () -> Unit,
    onOpenDialog: () -> Unit,
    onClearInstaller: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag("settings_app_updates_card"),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = CoapTeal)
                    Text("App Updates", style = MaterialTheme.typography.titleMedium)
                }
                PillBadge(
                    text = "v${installedVersion.versionName} (${installedVersion.versionCode})",
                    containerColor = CoapTeal.copy(alpha = 0.14f),
                    contentColor = CoapTeal,
                )
            }

            Text(
                text = "Last checked: ${formatCheckTime(lastCheckedAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (installedVersion.signingCertSha256.isNotBlank()) {
                Text(
                    text = "Signature: ${installedVersion.signingCertSha256.take(16)}…",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.outline,
                )
            }

            val statusSummary = when (uiState) {
                is UpdateUiState.Checking -> "Checking official HTTPS release endpoint..."
                is UpdateUiState.UpToDate -> "You are running the latest verified release."
                is UpdateUiState.UpdateAvailable -> "New release v${uiState.manifest.versionName} is ready to download."
                is UpdateUiState.Downloading -> "Downloading v${uiState.manifest.versionName}: ${(uiState.progressFraction * 100).toInt()}%"
                is UpdateUiState.Verifying -> "Verifying APK SHA-256 checksum & signature..."
                is UpdateUiState.ReadyToInstall -> "v${uiState.manifest.versionName} is verified and ready to install."
                is UpdateUiState.PermissionRequired -> "Enable 'Install unknown apps' to finish installing v${uiState.manifest.versionName}."
                is UpdateUiState.Incompatible -> uiState.reason
                is UpdateUiState.OfflineSkipped -> uiState.message
                is UpdateUiState.Error -> uiState.message
                UpdateUiState.Idle -> "Checks automatically when online. Offline learning is never blocked."
            }
            Text(
                text = statusSummary,
                style = MaterialTheme.typography.bodySmall,
                color = when (uiState) {
                    is UpdateUiState.ReadyToInstall, is UpdateUiState.UpToDate -> CoapEmerald
                    is UpdateUiState.Incompatible, is UpdateUiState.Error -> CoapError
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCheckNow,
                    enabled = uiState !is UpdateUiState.Checking && uiState !is UpdateUiState.Downloading,
                    modifier = Modifier.weight(1f).testTag("settings_check_updates_btn"),
                ) {
                    if (uiState is UpdateUiState.Checking) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Check Updates")
                }
                OutlinedButton(
                    onClick = onOpenDialog,
                    modifier = Modifier.testTag("settings_open_update_details_btn"),
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Details")
                }
            }
            if (uiState is UpdateUiState.ReadyToInstall || uiState is UpdateUiState.PermissionRequired) {
                TextButton(onClick = onClearInstaller) {
                    Text("Remove cached APK file")
                }
            }
        }
    }
}

@Composable
fun AppUpdateDialog(
    uiState: UpdateUiState,
    installedVersion: InstalledAppVersion,
    policy: UpdatePolicyConfig,
    cachedManifest: AppUpdateManifest?,
    onCheckNow: () -> Unit,
    onDownload: (AppUpdateManifest) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallOrRequestPermission: () -> Unit,
    onRecheckPermission: () -> Unit,
    onDismissOptional: (Long) -> Unit,
    onClose: () -> Unit,
) {
    var showHistory by remember { mutableStateOf(false) }

    val activeManifest: AppUpdateManifest? = when (uiState) {
        is UpdateUiState.UpdateAvailable -> uiState.manifest
        is UpdateUiState.Downloading -> uiState.manifest
        is UpdateUiState.Verifying -> uiState.manifest
        is UpdateUiState.ReadyToInstall -> uiState.manifest
        is UpdateUiState.PermissionRequired -> uiState.manifest
        is UpdateUiState.Incompatible -> uiState.manifest
        is UpdateUiState.Error -> uiState.manifest ?: cachedManifest
        else -> cachedManifest
    }

    val isMandatory = when (uiState) {
        is UpdateUiState.UpdateAvailable -> uiState.isMandatory
        is UpdateUiState.Downloading -> uiState.isMandatory
        is UpdateUiState.Verifying -> uiState.isMandatory
        is UpdateUiState.ReadyToInstall -> uiState.isMandatory
        is UpdateUiState.PermissionRequired -> uiState.isMandatory
        is UpdateUiState.Error -> uiState.isMandatory
        else -> false
    }

    AlertDialog(
        onDismissRequest = { if (!isMandatory) onClose() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = when (uiState) {
                        is UpdateUiState.Incompatible, is UpdateUiState.Error -> Icons.Rounded.Warning
                        is UpdateUiState.ReadyToInstall, is UpdateUiState.UpToDate -> Icons.Rounded.CheckCircle
                        else -> Icons.Rounded.SystemUpdate
                    },
                    contentDescription = null,
                    tint = when (uiState) {
                        is UpdateUiState.Incompatible, is UpdateUiState.Error -> CoapError
                        is UpdateUiState.ReadyToInstall, is UpdateUiState.UpToDate -> CoapEmerald
                        else -> CoapNavyDeep
                    },
                )
                Text(
                    text = when (uiState) {
                        is UpdateUiState.UpdateAvailable -> "New Version Available"
                        is UpdateUiState.Downloading -> "Downloading Update"
                        is UpdateUiState.Verifying -> "Verifying Integrity"
                        is UpdateUiState.ReadyToInstall -> "Ready to Install"
                        is UpdateUiState.PermissionRequired -> "Allow App Installs"
                        is UpdateUiState.Incompatible -> "Compatibility Check Failed"
                        is UpdateUiState.UpToDate -> "COAP Is Up to Date"
                        is UpdateUiState.OfflineSkipped -> "Offline Mode Active"
                        is UpdateUiState.Checking -> "Checking Releases"
                        is UpdateUiState.Error -> "Update Notice"
                        UpdateUiState.Idle -> "COAP App Updates"
                    },
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Version Comparison Pill Row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Installed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            Text("v${installedVersion.versionName} (${installedVersion.versionCode})", fontWeight = FontWeight.SemiBold)
                        }
                        if (activeManifest != null && activeManifest.versionCode > installedVersion.versionCode) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    if (isMandatory) "Required Release" else "Available Release",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMandatory) CoapGold else CoapEmerald,
                                )
                                Text(
                                    "v${activeManifest.versionName} (${activeManifest.versionCode})",
                                    fontWeight = FontWeight.Bold,
                                    color = CoapEmerald,
                                )
                            }
                        }
                    }
                }

                // Admin announcement banner if present
                val annTitle = activeManifest?.announcementTitle?.ifBlank { policy.announcementTitle } ?: policy.announcementTitle
                val annBody = activeManifest?.announcementBody?.ifBlank { policy.announcementBody } ?: policy.announcementBody
                if (annBody.isNotBlank()) {
                    NoticeBanner(
                        text = if (annTitle.isNotBlank()) "$annTitle: $annBody" else annBody,
                        isWarning = isMandatory,
                    )
                }

                // State-specific details
                when (uiState) {
                    is UpdateUiState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Contacting official HTTPS release endpoint…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is UpdateUiState.Downloading -> {
                        LinearProgressIndicator(
                            progress = { uiState.progressFraction },
                            color = CoapEmerald,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                        val progressText = if (uiState.totalBytes > 0L) {
                            "${DownloadStorageManager.formatBytes(uiState.downloadedBytes)} / ${DownloadStorageManager.formatBytes(uiState.totalBytes)} (${(uiState.progressFraction * 100).toInt()}%)"
                        } else {
                            DownloadStorageManager.formatBytes(uiState.downloadedBytes)
                        }
                        Text(progressText, style = MaterialTheme.typography.labelMedium)
                    }
                    is UpdateUiState.Verifying -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CoapEmerald)
                            Text("Checking SHA-256 hash, package ID, and signing certificate…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is UpdateUiState.ReadyToInstall -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = CoapEmerald, modifier = Modifier.size(18.dp))
                            Text("SHA-256 & Signing Key Verified", style = MaterialTheme.typography.labelLarge, color = CoapEmerald)
                        }
                        Text(
                            "Hash: ${uiState.verifiedSha256.take(24)}…",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    is UpdateUiState.PermissionRequired -> {
                        NoticeBanner(
                            text = "Android requires one-time permission to install verified updates from COAP. Tap 'Open Permission Settings', turn ON 'Allow from this source', then return and tap 'Install Update'.",
                            isWarning = true,
                        )
                    }
                    is UpdateUiState.Incompatible -> {
                        NoticeBanner(text = uiState.reason, isWarning = true)
                    }
                    is UpdateUiState.OfflineSkipped -> {
                        NoticeBanner(text = uiState.message, isWarning = false)
                    }
                    is UpdateUiState.Error -> {
                        NoticeBanner(text = uiState.message, isWarning = true)
                    }
                    is UpdateUiState.UpToDate -> {
                        Text(
                            "You already have the latest official release installed. All learning progress and offline content remain available.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    else -> Unit
                }

                // Release notes
                if (activeManifest != null && activeManifest.releaseNotes.isNotBlank()) {
                    HorizontalDivider()
                    Text("Release Notes", style = MaterialTheme.typography.labelLarge)
                    Text(
                        activeManifest.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (activeManifest.apkSizeBytes > 0L) {
                        Text(
                            "Package size: ${DownloadStorageManager.formatBytes(activeManifest.apkSizeBytes)} · HTTPS verified",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }

                // Data preservation guarantee
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CoapEmerald.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "In-place upgrade: your account, notes, bookmarks, Qur’an progress, settings, and offline downloads are preserved automatically.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoapEmerald,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                // Version History Accordion
                val history: List<ReleaseHistoryEntry> = activeManifest?.releaseHistory.orEmpty()
                if (history.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showHistory = !showHistory }
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Version History (${history.size})", style = MaterialTheme.typography.labelLarge)
                        Icon(
                            if (showHistory) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle version history",
                        )
                    }
                    AnimatedVisibility(visible = showHistory) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            history.forEach { entry ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "v${entry.versionName} (${entry.versionCode})${if (entry.mandatory) " · Required" else ""}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        if (entry.releasedAt.isNotBlank()) {
                                            Text(entry.releasedAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                        }
                                        if (entry.releaseNotes.isNotBlank()) {
                                            Text(entry.releaseNotes, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (uiState) {
                is UpdateUiState.UpdateAvailable -> {
                    Button(
                        onClick = { onDownload(uiState.manifest) },
                        colors = ButtonDefaults.buttonColors(containerColor = CoapEmerald),
                        modifier = Modifier.testTag("update_dialog_download_btn"),
                    ) {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download Update")
                    }
                }
                is UpdateUiState.Downloading -> {
                    OutlinedButton(onClick = onCancelDownload) {
                        Text("Cancel")
                    }
                }
                is UpdateUiState.ReadyToInstall -> {
                    Button(
                        onClick = onInstallOrRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = CoapEmerald),
                        modifier = Modifier.testTag("update_dialog_install_btn"),
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install Update")
                    }
                }
                is UpdateUiState.PermissionRequired -> {
                    Button(
                        onClick = onInstallOrRequestPermission,
                        colors = ButtonDefaults.buttonColors(containerColor = CoapGold),
                    ) {
                        Text("Open Permission Settings")
                    }
                }
                is UpdateUiState.Error -> {
                    if (uiState.manifest != null) {
                        Button(onClick = { onDownload(uiState.manifest) }) {
                            Text("Retry Download")
                        }
                    } else {
                        Button(onClick = onCheckNow) {
                            Text("Retry Check")
                        }
                    }
                }
                is UpdateUiState.UpToDate, is UpdateUiState.OfflineSkipped, UpdateUiState.Idle -> {
                    Button(onClick = onCheckNow) {
                        Text("Check Again")
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            when {
                uiState is UpdateUiState.PermissionRequired -> {
                    TextButton(onClick = onRecheckPermission) {
                        Text("I Allowed It")
                    }
                }
                uiState is UpdateUiState.UpdateAvailable && !uiState.isMandatory -> {
                    TextButton(onClick = { onDismissOptional(uiState.manifest.versionCode) }) {
                        Text("Later")
                    }
                }
                !isMandatory -> {
                    TextButton(onClick = onClose) {
                        Text("Close")
                    }
                }
            }
        },
    )
}
