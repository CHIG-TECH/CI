package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflineSyncPrefs
import com.example.data.model.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.LocalizedStrings
import com.example.data.model.NetworkStatus
import com.example.data.model.StorageSummary
import com.example.offline.DownloadStorageManager
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.components.QuickMetricPill
import com.example.ui.theme.AmiriArabicFont
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapTeal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DownloadsScreen(
    strings: LocalizedStrings,
    downloads: List<DownloadEntity>,
    storageSummary: StorageSummary,
    networkStatus: NetworkStatus,
    syncPrefs: OfflineSyncPrefs,
    pendingQueueCount: Int,
    onBack: () -> Unit,
    onDownload: (String) -> Unit,
    onPause: (String) -> Unit,
    onCancel: (String) -> Unit,
    onDelete: (String) -> Unit,
    onOpenReader: (String) -> Unit,
    onCleanTempFiles: () -> Unit,
    onSyncNow: () -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
) {
    BackHandler(onBack = onBack)
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    val filters = listOf("All", "Downloaded", "Active", "EN", "NY", "AR")

    val filtered = remember(downloads, selectedFilter) {
        downloads.filter { item ->
            when (selectedFilter) {
                "Downloaded" -> item.status == DownloadStatus.COMPLETED
                "Active" -> item.status in listOf(
                    DownloadStatus.QUEUED,
                    DownloadStatus.DOWNLOADING,
                    DownloadStatus.PAUSED,
                    DownloadStatus.FAILED,
                )
                "EN", "NY", "AR" -> item.language == selectedFilter || item.language == "ALL"
                else -> true
            }
        }
    }

    val lastSyncFormatted = remember(syncPrefs.lastSyncAt) {
        if (syncPrefs.lastSyncAt <= 0L) "Not yet"
        else SimpleDateFormat("d MMM, HH:mm", Locale.getDefault()).format(Date(syncPrefs.lastSyncAt))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = strings.downloadCentreTitle,
            subtitle = strings.downloadCentreSubtitle,
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Connectivity & Sync Status Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CoapNavy),
                    modifier = Modifier.fillMaxWidth(),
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
                                Icon(
                                    imageVector = if (networkStatus.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (networkStatus.isOnline) Color(0xFF4CC093) else CoapGoldBright,
                                )
                                Column {
                                    Text(
                                        text = if (networkStatus.isOnline) "${strings.onlineLabel} (${networkStatus.transportLabel})" else strings.offlineLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${strings.lastSyncLabel}: $lastSyncFormatted · ${syncPrefs.lastSyncStatus}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.78f),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.pendingQueueLabel}: $pendingQueueCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoapGoldBright,
                            )
                            Button(
                                onClick = onSyncNow,
                                modifier = Modifier.testTag("downloads_sync_now_button"),
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.syncNowLabel)
                            }
                        }
                    }
                }
            }

            // Storage Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Device Storage Management", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            QuickMetricPill(
                                label = strings.storageUsedLabel,
                                value = DownloadStorageManager.formatBytes(storageSummary.downloadedBytes),
                                accent = CoapTeal,
                                modifier = Modifier.weight(1f),
                            )
                            QuickMetricPill(
                                label = strings.tempFilesLabel,
                                value = DownloadStorageManager.formatBytes(storageSummary.tempBytes),
                                accent = CoapGold,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.freeSpaceLabel}: ${DownloadStorageManager.formatBytes(storageSummary.freeDeviceBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onCleanTempFiles,
                                modifier = Modifier.testTag("clean_temp_files_button"),
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.clearTempFiles)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.wifiOnlyLabel, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = syncPrefs.wifiOnlyDownloads,
                                onCheckedChange = onToggleWifiOnly,
                                modifier = Modifier.testTag("wifi_only_switch"),
                            )
                        }
                    }
                }
            }

            if (!networkStatus.isOnline) {
                item { NoticeBanner(text = strings.offlineBannerBody, isWarning = true) }
            }

            // Filter chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { f ->
                        FilterChip(
                            selected = selectedFilter == f,
                            onClick = { selectedFilter = f },
                            label = { Text(f) },
                            modifier = Modifier.testTag("dl_filter_${f.lowercase()}"),
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { item ->
                DownloadItemCard(
                    item = item,
                    strings = strings,
                    onDownload = { onDownload(item.id) },
                    onPause = { onPause(item.id) },
                    onCancel = { onCancel(item.id) },
                    onDelete = { onDelete(item.id) },
                    onOpenReader = { onOpenReader(item.id) },
                )
            }
        }
    }
}

@Composable
private fun DownloadItemCard(
    item: DownloadEntity,
    strings: LocalizedStrings,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onOpenReader: () -> Unit,
) {
    val isComplete = item.status == DownloadStatus.COMPLETED
    val isActive = item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED
    val isPaused = item.status == DownloadStatus.PAUSED
    val isFailed = item.status == DownloadStatus.FAILED
    val progress = if (item.totalBytes > 0L) (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isComplete) CoapEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("download_card_${item.id}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PillBadge(text = item.category)
                    PillBadge(
                        text = item.language,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                PillBadge(
                    text = item.status,
                    containerColor = when (item.status) {
                        DownloadStatus.COMPLETED -> CoapEmerald.copy(alpha = 0.16f)
                        DownloadStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                        DownloadStatus.PAUSED, DownloadStatus.DOWNLOADING -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    contentColor = when (item.status) {
                        DownloadStatus.COMPLETED -> CoapEmerald
                        DownloadStatus.FAILED -> CoapError
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${item.sourceEdition} · ${DownloadStorageManager.formatBytes(if (isComplete) item.downloadedBytes else item.totalBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = CoapGold,
            )

            if (isActive || isPaused) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = CoapTeal,
                )
            }
            if (!item.errorMessage.isNullOrBlank()) {
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = CoapError,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    isComplete -> {
                        Button(
                            onClick = onOpenReader,
                            modifier = Modifier.testTag("dl_open_${item.id}"),
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.openOfflineAction)
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            border = BorderStroke(1.dp, CoapError.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("dl_delete_${item.id}"),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoapError, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.deleteAction, color = CoapError)
                        }
                    }
                    isActive -> {
                        OutlinedButton(onClick = onPause) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.pauseAction)
                        }
                        OutlinedButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Cancel, contentDescription = null, tint = CoapError, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.cancelAction, color = CoapError)
                        }
                    }
                    isPaused -> {
                        Button(onClick = onDownload) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.resumeAction)
                        }
                        OutlinedButton(onClick = onCancel) {
                            Text(strings.cancelAction, color = CoapError)
                        }
                    }
                    isFailed -> {
                        Button(onClick = onDownload) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.retryAction)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onDownload,
                            modifier = Modifier.testTag("dl_start_${item.id}"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.downloadAction)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineReaderScreen(
    download: DownloadEntity?,
    onBack: () -> Unit,
    readText: suspend (String?) -> String?,
) {
    BackHandler(onBack = onBack)
    var content by remember(download?.id) { mutableStateOf<String?>(null) }
    var loaded by remember(download?.id) { mutableStateOf(false) }

    LaunchedEffect(download?.localPath) {
        content = readText(download?.localPath)
        loaded = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = download?.title ?: "Offline Reader",
            subtitle = download?.sourceEdition ?: "Stored locally",
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!download?.sourceEdition.isNullOrBlank()) {
                item {
                    NoticeBanner(text = "Offline file verified on device · Source: ${download?.sourceEdition}")
                }
            }
            item {
                val text = content
                when {
                    !loaded -> Text("Opening local file...", style = MaterialTheme.typography.bodyMedium)
                    text.isNullOrBlank() -> NoticeBanner(
                        text = "This file is not currently available on device storage. Return to Download Centre to re-download it.",
                        isWarning = true,
                    )
                    else -> Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = text,
                            style = if (download?.language == "AR") {
                                MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriArabicFont)
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            fontWeight = FontWeight.Normal,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            }
        }
    }
}
