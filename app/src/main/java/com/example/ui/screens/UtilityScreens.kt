package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflineSyncPrefs
import com.example.data.model.AppLanguage
import com.example.data.model.AtawhidCurriculum
import com.example.data.model.BookmarkEntity
import com.example.data.model.CoapIdentity
import com.example.data.model.DownloadEntity
import com.example.data.model.DownloadStatus
import com.example.data.model.LocalizedStrings
import com.example.data.model.ModulesCatalog
import com.example.data.model.NoteEntity
import com.example.data.model.StarterContentCatalog
import com.example.data.model.StorageSummary
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesState
import com.example.i18n.I18nState
import com.example.i18n.LocalCoapI18n
import com.example.offline.DownloadStorageManager
import com.example.ui.components.CoapOfficialLogoCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.components.SettingsAppUpdatesCard
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.update.EXPECTED_PACKAGE_ID
import com.example.update.InstalledAppVersion
import com.example.update.UpdateUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    strings: LocalizedStrings,
    preferences: UserPreferencesState,
    storageSummary: StorageSummary,
    syncPrefs: OfflineSyncPrefs,
    pendingQueueCount: Int,
    i18nState: I18nState = I18nState(activeCode = preferences.languageCode),
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectLanguageCode: (String) -> Unit = { onSelectLanguage(AppLanguage.fromCode(it)) },
    onSelectTheme: (ThemeMode) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleWifiOnly: (Boolean) -> Unit,
    onOpenDownloads: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenAdminPanel: () -> Unit = {},
    onOpenPrivacyTerms: () -> Unit = {},
    installedVersion: InstalledAppVersion = InstalledAppVersion(EXPECTED_PACKAGE_ID, 1L, "1.0.0", ""),
    updateUiState: UpdateUiState = UpdateUiState.Idle,
    updateLastCheckedAt: Long = 0L,
    onCheckUpdatesNow: () -> Unit = {},
    onOpenUpdateDetails: () -> Unit = {},
    onClearCachedApk: () -> Unit = {},
    onResetData: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val i18n = LocalCoapI18n.current
    var showResetDialog by remember { mutableStateOf(false) }

    val lastSyncFormatted = remember(syncPrefs.lastSyncAt) {
        if (syncPrefs.lastSyncAt <= 0L) "Not yet"
        else SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(syncPrefs.lastSyncAt))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(title = strings.settingsTitle, onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            i18n.t("settings.language_hint"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            i18nState.languages.forEach { lang ->
                                val selected = i18nState.activeCode.equals(lang.code, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectLanguageCode(lang.code) },
                                    label = {
                                        Text(
                                            if (lang.isRtl) "${lang.nativeName} · ${i18n.t("common.rtl_badge")}"
                                            else lang.nativeName
                                        )
                                    },
                                    modifier = Modifier.testTag("settings_lang_${lang.code}"),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.themeLabel, style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onSelectTheme(mode) },
                                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                    modifier = Modifier.testTag("settings_theme_${mode.key}"),
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${strings.fontSizeLabel}: ${(preferences.fontScale * 100).toInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Slider(
                            value = preferences.fontScale,
                            onValueChange = onFontScaleChange,
                            valueRange = 0.85f..1.25f,
                        )
                    }
                }
            }

            // Offline Storage & Sync Management Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Offline Storage & Synchronisation", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${strings.storageUsedLabel}: ${DownloadStorageManager.formatBytes(storageSummary.downloadedBytes)} (${storageSummary.completedCount} files) · ${strings.freeSpaceLabel}: ${DownloadStorageManager.formatBytes(storageSummary.freeDeviceBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "${strings.lastSyncLabel}: $lastSyncFormatted (${syncPrefs.lastSyncStatus}) · ${strings.pendingQueueLabel}: $pendingQueueCount",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.wifiOnlyLabel, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = syncPrefs.wifiOnlyDownloads,
                                onCheckedChange = onToggleWifiOnly,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onOpenDownloads, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Download, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.downloadCentreTitle)
                            }
                            OutlinedButton(onClick = onSyncNow) {
                                Icon(Icons.Rounded.Sync, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Sync")
                            }
                        }
                    }
                }
            }

            item {
                SettingsAppUpdatesCard(
                    installedVersion = installedVersion,
                    uiState = updateUiState,
                    lastCheckedAt = updateLastCheckedAt,
                    onCheckNow = onCheckUpdatesNow,
                    onOpenDialog = onOpenUpdateDetails,
                    onClearInstaller = onClearCachedApk,
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Local Reminder Preferences", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "In-app reminder checklists stay on this device only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = preferences.localNotificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.privacyTitle, style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings.localStorageNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Offline downloads live strictly inside app-private Android storage with zero broad storage permissions and no plaintext passwords or credentials. COAP AI requests use Firebase AI Logic with App Check only when online.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = onOpenPrivacyTerms,
                            modifier = Modifier.fillMaxWidth().testTag("settings_privacy_terms_button"),
                        ) {
                            Text(i18n.t("nav.privacy_terms"))
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.55f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(i18n.t("nav.login"), style = MaterialTheme.typography.titleMedium)
                        Text(
                            i18n.t("settings.login_card_desc"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onOpenAdminPanel,
                            modifier = Modifier.fillMaxWidth().testTag("settings_admin_panel_button"),
                        ) {
                            Text(i18n.t("settings.login_cta"))
                        }
                    }
                }
            }

            item {
                NoticeBanner(text = CoapIdentity.STATUS_DISCLOSURE, isWarning = true)
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CoapOfficialLogoCard(
                            logoHeight = 104.dp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(strings.aboutTitle, style = MaterialTheme.typography.titleMedium)
                        Text(CoapIdentity.ORGANISATION, style = MaterialTheme.typography.bodyMedium)
                        Text("Motto: ${CoapIdentity.MOTTO}", style = MaterialTheme.typography.bodySmall, color = CoapGold)
                        Text("Founder: ${CoapIdentity.FOUNDER}", style = MaterialTheme.typography.bodySmall)
                        Text("Established: ${CoapIdentity.ESTABLISHED} · ${CoapIdentity.HEADQUARTERS}", style = MaterialTheme.typography.bodySmall)
                        Text("Email: ${CoapIdentity.EMAIL}", style = MaterialTheme.typography.bodySmall)
                        Text("WhatsApp: ${CoapIdentity.WHATSAPP_DISPLAY}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    border = BorderStroke(1.dp, CoapError),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoapError),
                    modifier = Modifier.fillMaxWidth().testTag("settings_reset_button"),
                ) {
                    Text(strings.resetData)
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Local Data?") },
            text = { Text("This will clear your local ATAW-HID progress, bookmarks, notes, saved AI history, study planner, reminders, and preferences on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetData()
                    },
                ) { Text("Reset", color = CoapError) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(i18n.t("common.cancel")) }
            },
        )
    }
}

@Composable
fun BookmarksScreen(
    strings: LocalizedStrings,
    bookmarks: List<BookmarkEntity>,
    onBack: () -> Unit,
    onOpenBookmark: (BookmarkEntity) -> Unit,
    onRemove: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(title = strings.bookmarksTitle, subtitle = "Saved locally on this device", onBack = onBack)
        if (bookmarks.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Text("No bookmarks yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tap the bookmark icon on any module or ATAW-HID stage to save it here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(bookmarks, key = { it.id }) { bm ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenBookmark(bm) },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                PillBadge(text = bm.type.uppercase())
                                Spacer(Modifier.height(4.dp))
                                Text(bm.title, style = MaterialTheme.typography.titleMedium)
                                Text(bm.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onRemove(bm.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Remove bookmark", tint = CoapError)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    strings: LocalizedStrings,
    downloads: List<DownloadEntity>,
    notes: List<NoteEntity>,
    onBack: () -> Unit,
    onOpenStage: (Int) -> Unit,
    onOpenModule: (String) -> Unit,
    onOpenDuaQuran: () -> Unit,
    onOpenDownloadReader: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()

    val stageHits = remember(q) {
        AtawhidCurriculum.stages.filter { s ->
            q.isEmpty() || s.title.lowercase().contains(q) ||
                s.subtitle.lowercase().contains(q) ||
                s.lessons.any { it.title.lowercase().contains(q) }
        }
    }
    val moduleHits = remember(q) {
        ModulesCatalog.modules.filter { m ->
            q.isEmpty() || m.title.lowercase().contains(q) ||
                m.description.lowercase().contains(q) ||
                m.sections.any { it.title.lowercase().contains(q) }
        }
    }
    val duaHits = remember(q) {
        StarterContentCatalog.dailyDuasAndDhikr.filter { d ->
            q.isNotEmpty() && (d.title.lowercase().contains(q) || d.englishMeaning.lowercase().contains(q) || d.chichewaNote.lowercase().contains(q))
        }
    }
    val surahHits = remember(q) {
        StarterContentCatalog.verifiedShortSurahs.filter { s ->
            q.isNotEmpty() && (s.name.lowercase().contains(q) || s.englishMeaning.lowercase().contains(q) || s.chichewaOverview.lowercase().contains(q))
        }
    }
    val downloadHits = remember(q, downloads) {
        downloads.filter { d ->
            d.status == DownloadStatus.COMPLETED && (q.isEmpty() || d.title.lowercase().contains(q) || d.description.lowercase().contains(q))
        }
    }
    val noteHits = remember(q, notes) {
        notes.filter { n ->
            q.isNotEmpty() && (n.title.lowercase().contains(q) || n.content.lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(title = "Offline Local Search", subtitle = "Searches modules, ATAW-HID, Qur’an, Du’a, downloads & notes", onBack = onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(strings.searchPlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("global_search_input"),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (downloadHits.isNotEmpty()) {
                item { Text("Downloaded Offline Files (${downloadHits.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                items(downloadHits, key = { "dh_${it.id}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenDownloadReader(item.id) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text("OFFLINE READY · ${item.language}", style = MaterialTheme.typography.labelSmall, color = CoapGold)
                        }
                    }
                }
            }
            if (surahHits.isNotEmpty() || duaHits.isNotEmpty()) {
                item { Text("Qur’an & Daily Du’a Matches", style = MaterialTheme.typography.titleSmall, color = CoapGold) }
                items(surahHits, key = { "su_${it.number}" }) { s ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDuaQuran),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Surah ${s.number}: ${s.name}", style = MaterialTheme.typography.titleMedium)
                            Text(s.englishMeaning, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
                items(duaHits, key = { "du_${it.id}" }) { d ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDuaQuran),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(d.title, style = MaterialTheme.typography.titleMedium)
                            Text(d.englishMeaning, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
            }
            if (noteHits.isNotEmpty()) {
                item { Text("Local Study Notes (${noteHits.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary) }
                items(noteHits, key = { "nt_${it.id}" }) { n ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.content, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
            }
            if (stageHits.isNotEmpty()) {
                item { Text("ATAW-HID Stages", style = MaterialTheme.typography.titleSmall, color = CoapGold) }
                items(stageHits, key = { "sh_${it.number}" }) { stage ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenStage(stage.number) },
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stage.letter, style = MaterialTheme.typography.headlineSmall, color = CoapGold)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Stage ${stage.number}: ${stage.title}", style = MaterialTheme.typography.titleMedium)
                                Text(stage.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (moduleHits.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Modules (${moduleHits.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                items(moduleHits, key = { "mh_${it.id}" }) { mod ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenModule(mod.id) },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(mod.title, style = MaterialTheme.typography.titleMedium)
                            Text(mod.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}
