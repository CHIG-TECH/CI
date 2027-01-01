package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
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
import com.example.data.model.AppLanguage
import com.example.data.model.AtawhidCurriculum
import com.example.data.model.BookmarkEntity
import com.example.data.model.CoapIdentity
import com.example.data.model.LocalizedStrings
import com.example.data.model.ModulesCatalog
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesState
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold

@Composable
fun SettingsScreen(
    strings: LocalizedStrings,
    preferences: UserPreferencesState,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onResetData: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var showResetDialog by remember { mutableStateOf(false) }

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
                            "Selecting Arabic enables full right-to-left (RTL) layout across the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = preferences.language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = { Text(lang.nativeName) },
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
                            "COAP AI prompts are sent securely via Firebase AI Logic (App Check) to generate educational replies; no personal accounts or cloud databases are maintained.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            text = { Text("This will clear your local ATAWHID progress, bookmarks, notes, study planner, reminders, and preferences on this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetData()
                    },
                ) { Text("Reset", color = CoapError) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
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
                    "Tap the bookmark icon on any module or ATAWHID stage to save it here.",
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
    onBack: () -> Unit,
    onOpenStage: (Int) -> Unit,
    onOpenModule: (String) -> Unit,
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(title = "Search COAP", onBack = onBack)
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
            if (stageHits.isNotEmpty()) {
                item { Text("ATAWHID Stages", style = MaterialTheme.typography.titleSmall, color = CoapGold) }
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
