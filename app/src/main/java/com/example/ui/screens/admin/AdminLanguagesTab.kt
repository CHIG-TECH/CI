package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.TranslationProviderConfig
import com.example.data.model.TranslationProviderType
import com.example.data.model.TranslationRecordEntity
import com.example.data.model.TranslationStatus
import com.example.i18n.I18nState
import com.example.i18n.LanguageDefinition
import com.example.i18n.LocalCoapI18n
import com.example.i18n.TranslationRegistry
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapTeal

private enum class TranslationFilter { ALL, UNTRANSLATED, CUSTOMIZED }
private enum class MultilingualSubTab(val label: String, val tag: String) {
    LANGUAGES("Languages", "ml_tab_languages"),
    WORKFLOW("Workflow", "ml_tab_workflow"),
    GLOSSARY("Glossary", "ml_tab_glossary"),
    PROVIDERS("Providers", "ml_tab_providers"),
    LEARNING("Reports", "ml_tab_learning"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminLanguagesTab(
    i18nState: I18nState,
    canManage: Boolean,
    canReview: Boolean = canManage,
    translationRecords: List<TranslationRecordEntity> = emptyList(),
    glossaryTerms: List<IslamicGlossaryTermEntity> = emptyList(),
    providerConfig: TranslationProviderConfig = TranslationProviderConfig(),
    learningCompletedCount: Int = 0,
    learningTotalXp: Int = 0,
    learningStreak: Int = 0,
    learningCertCount: Int = 0,
    onAddLanguage: (code: String, displayName: String, nativeName: String, isRtl: Boolean) -> Unit,
    onRemoveLanguage: (code: String) -> Unit,
    onSetDefaultLanguage: (code: String) -> Unit,
    onPublishOverride: (langCode: String, key: String, translatedText: String) -> Unit,
    onSaveWorkflow: (key: String, en: String, ny: String, ar: String, status: TranslationStatus, provider: TranslationProviderType) -> Unit = { _, _, _, _, _, _ -> },
    onSaveGlossaryTerm: (IslamicGlossaryTermEntity) -> Unit = {},
    onSaveProviderConfig: (TranslationProviderConfig) -> Unit = {},
) {
    val i18n = LocalCoapI18n.current
    var subTab by rememberSaveable { mutableStateOf(MultilingualSubTab.LANGUAGES) }
    var editingRecord by remember { mutableStateOf<TranslationRecordEntity?>(null) }
    var editingGlossary by remember { mutableStateOf<IslamicGlossaryTermEntity?>(null) }
    var selectedCode by rememberSaveable { mutableStateOf(i18nState.activeCode) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(TranslationFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingKey by remember { mutableStateOf<String?>(null) }
    var pendingRemove by remember { mutableStateOf<LanguageDefinition?>(null) }

    val selectedLang = remember(selectedCode, i18nState.languages) {
        i18nState.languages.firstOrNull { it.code.equals(selectedCode, ignoreCase = true) }
            ?: i18nState.languages.first()
    }

    val filteredKeys = remember(selectedLang.code, searchQuery, filter, i18nState.overrides) {
        val q = searchQuery.trim().lowercase()
        TranslationRegistry.allKeys.filter { key ->
            val enText = TranslationRegistry.builtIn("en")[key].orEmpty()
            val matchesFilter = when (filter) {
                TranslationFilter.ALL -> true
                TranslationFilter.UNTRANSLATED -> i18nState.isUntranslated(selectedLang.code, key)
                TranslationFilter.CUSTOMIZED -> i18nState.isOverridden(selectedLang.code, key)
            }
            val matchesQuery = q.isEmpty() ||
                key.lowercase().contains(q) ||
                enText.lowercase().contains(q) ||
                i18nState.overrides[selectedLang.code]?.get(key)?.lowercase()?.contains(q) == true ||
                TranslationRegistry.builtIn(selectedLang.code)[key]?.lowercase()?.contains(q) == true
            matchesFilter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MultilingualSubTab.entries.forEach { tab ->
                    FilterChip(
                        selected = subTab == tab,
                        onClick = { subTab = tab },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag(tab.tag),
                    )
                }
            }
        }

        if (subTab == MultilingualSubTab.WORKFLOW) {
            items(translationRecords, key = { "wf_${it.translationKey}" }) { rec ->
                TranslationWorkflowRecordCard(
                    record = rec,
                    canReview = canReview,
                    onUpdateStatus = { r, st ->
                        onSaveWorkflow(r.translationKey, r.englishText, r.chichewaText, r.arabicText, st, TranslationProviderType.fromKey(r.provider))
                    },
                    onEdit = { editingRecord = it },
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
            return@LazyColumn
        }

        if (subTab == MultilingualSubTab.GLOSSARY) {
            items(glossaryTerms, key = { "gl_${it.termKey}" }) { term ->
                GlossaryTermAdminCard(
                    term = term,
                    canReview = canReview,
                    onEdit = { editingGlossary = it },
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
            return@LazyColumn
        }

        if (subTab == MultilingualSubTab.PROVIDERS) {
            item {
                TranslationProvidersAdminPanel(
                    config = providerConfig,
                    canManage = canManage,
                    onSave = onSaveProviderConfig,
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
            return@LazyColumn
        }

        if (subTab == MultilingualSubTab.LEARNING) {
            item {
                LearningReportsAdminCard(
                    completedLessons = learningCompletedCount,
                    totalXp = learningTotalXp,
                    currentStreak = learningStreak,
                    earnedCertificates = learningCertCount,
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
            return@LazyColumn
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = CoapTeal)
                            Column {
                                Text(i18n.t("admin.languages"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    "${i18nState.languages.size} registered · ${i18n.t("admin.default_language")}: ${i18nState.defaultCode.uppercase()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (canManage) {
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                                modifier = Modifier.testTag("admin_add_language_btn"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 2.dp))
                                Text(i18n.t("admin.add_language"))
                            }
                        }
                    }
                }
            }
        }

        items(i18nState.languages, key = { "lang_${it.code}" }) { lang ->
            val pct = i18nState.completenessPercent(lang.code)
            val isDefault = lang.code.equals(i18nState.defaultCode, ignoreCase = true)
            val isSelected = lang.code.equals(selectedLang.code, ignoreCase = true)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    else MaterialTheme.colorScheme.surface,
                ),
                border = BorderStroke(
                    if (isSelected) 1.5.dp else 1.dp,
                    if (isSelected) CoapTeal else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${lang.nativeName} · ${lang.displayName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                PillBadge(text = lang.code.uppercase())
                                if (lang.isRtl) {
                                    PillBadge(
                                        text = i18n.t("common.rtl_badge"),
                                        containerColor = CoapGold.copy(alpha = 0.22f),
                                        contentColor = CoapGold,
                                    )
                                }
                                if (isDefault) {
                                    PillBadge(
                                        text = i18n.t("common.default_badge"),
                                        containerColor = CoapEmerald.copy(alpha = 0.2f),
                                        contentColor = CoapEmerald,
                                    )
                                }
                            }
                            Text(
                                text = "${i18n.t("admin.completeness")}: $pct%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (canManage && !lang.isBuiltIn && !isDefault) {
                            IconButton(
                                onClick = { pendingRemove = lang },
                                modifier = Modifier.testTag("admin_remove_lang_${lang.code}"),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = i18n.t("common.delete"), tint = CoapError)
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        color = if (pct >= 90) CoapEmerald else CoapGold,
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedButton(
                            onClick = { selectedCode = lang.code },
                            modifier = Modifier.testTag("admin_edit_lang_${lang.code}"),
                        ) {
                            Text(if (isSelected) "Selected" else i18n.t("common.edit"))
                        }
                        if (canManage && !isDefault) {
                            OutlinedButton(
                                onClick = { onSetDefaultLanguage(lang.code) },
                                modifier = Modifier.testTag("admin_default_lang_${lang.code}"),
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 2.dp))
                                Text(i18n.t("admin.set_default"))
                            }
                        }
                    }
                }
            }
        }

        // Translation Key Editor Section
        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${selectedLang.displayName} (${selectedLang.code.uppercase()}) — ${filteredKeys.size} keys",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(i18n.t("nav.search")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("admin_lang_search"),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filter == TranslationFilter.ALL,
                        onClick = { filter = TranslationFilter.ALL },
                        label = { Text(i18n.t("admin.filter_all")) },
                        modifier = Modifier.testTag("admin_lang_filter_all"),
                    )
                    FilterChip(
                        selected = filter == TranslationFilter.UNTRANSLATED,
                        onClick = { filter = TranslationFilter.UNTRANSLATED },
                        label = { Text(i18n.t("admin.filter_untranslated")) },
                        modifier = Modifier.testTag("admin_lang_filter_untranslated"),
                    )
                    FilterChip(
                        selected = filter == TranslationFilter.CUSTOMIZED,
                        onClick = { filter = TranslationFilter.CUSTOMIZED },
                        label = { Text(i18n.t("admin.filter_overridden")) },
                        modifier = Modifier.testTag("admin_lang_filter_customized"),
                    )
                }
            }
        }

        items(filteredKeys, key = { "tr_${selectedLang.code}_$it" }) { key ->
            val enRef = TranslationRegistry.builtIn("en")[key].orEmpty()
            val overrideVal = i18nState.overrides[selectedLang.code.lowercase()]?.get(key)
            val builtInVal = TranslationRegistry.builtIn(selectedLang.code)[key]
            val isUntranslated = overrideVal.isNullOrBlank() && builtInVal.isNullOrBlank()
            val displayVal = overrideVal ?: builtInVal ?: ""

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    when {
                        !overrideVal.isNullOrBlank() -> CoapTeal
                        isUntranslated -> CoapGold.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(key, style = MaterialTheme.typography.labelMedium, color = CoapTeal)
                        when {
                            !overrideVal.isNullOrBlank() -> PillBadge(
                                text = i18n.t("admin.filter_overridden"),
                                containerColor = CoapTeal.copy(alpha = 0.16f),
                                contentColor = CoapTeal,
                            )
                            isUntranslated -> PillBadge(
                                text = i18n.t("admin.filter_untranslated"),
                                containerColor = CoapGold.copy(alpha = 0.2f),
                                contentColor = CoapGold,
                            )
                        }
                    }
                    Text("EN: $enRef", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (displayVal.isNotBlank()) displayVal else "—",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    if (canManage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { editingKey = key }) {
                                Icon(Icons.Rounded.Publish, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 2.dp))
                                Text(i18n.t("admin.publish_translations"))
                            }
                            if (!overrideVal.isNullOrBlank()) {
                                TextButton(onClick = { onPublishOverride(selectedLang.code, key, "") }) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null)
                                    Spacer(Modifier.padding(horizontal = 2.dp))
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(32.dp)) }
    }

    if (showAddDialog) {
        var code by remember { mutableStateOf("") }
        var displayName by remember { mutableStateOf("") }
        var nativeName by remember { mutableStateOf("") }
        var isRtl by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(i18n.t("admin.add_language")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("ISO Code (e.g. yo, am, so, ps)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_lang_code"),
                    )
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Language Name (English)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_lang_display"),
                    )
                    OutlinedTextField(
                        value = nativeName,
                        onValueChange = { nativeName = it },
                        label = { Text("Native Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_lang_native"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Right-to-Left (RTL)")
                        Switch(checked = isRtl, onCheckedChange = { isRtl = it })
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddLanguage(code, displayName, nativeName, isRtl)
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("add_lang_confirm"),
                ) { Text(i18n.t("common.save")) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(i18n.t("common.cancel")) }
            },
        )
    }

    editingKey?.let { key ->
        val enRef = TranslationRegistry.builtIn("en")[key].orEmpty()
        val initial = i18nState.overrides[selectedLang.code.lowercase()]?.get(key)
            ?: TranslationRegistry.builtIn(selectedLang.code)[key].orEmpty()
        var draft by remember(key, selectedLang.code) { mutableStateOf(initial) }

        AlertDialog(
            onDismissRequest = { editingKey = null },
            title = { Text("${selectedLang.displayName} · $key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("EN: $enRef", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = { Text(selectedLang.nativeName) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("edit_translation_input"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onPublishOverride(selectedLang.code, key, draft)
                        editingKey = null
                    },
                    modifier = Modifier.testTag("edit_translation_publish"),
                ) { Text(i18n.t("admin.publish_translations")) }
            },
            dismissButton = {
                TextButton(onClick = { editingKey = null }) { Text(i18n.t("common.cancel")) }
            },
        )
    }

    pendingRemove?.let { lang ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("${i18n.t("common.delete")} ${lang.displayName}?") },
            text = { Text("Remove custom language '${lang.displayName}' (${lang.code}) from the app?") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveLanguage(lang.code)
                    if (selectedCode.equals(lang.code, ignoreCase = true)) {
                        selectedCode = i18nState.defaultCode
                    }
                    pendingRemove = null
                }) { Text(i18n.t("common.delete"), color = CoapError) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(i18n.t("common.cancel")) }
            },
        )
    }

    editingRecord?.let { rec ->
        var enDraft by remember(rec) { mutableStateOf(rec.englishText) }
        var nyDraft by remember(rec) { mutableStateOf(rec.chichewaText) }
        var arDraft by remember(rec) { mutableStateOf(rec.arabicText) }
        AlertDialog(
            onDismissRequest = { editingRecord = null },
            title = { Text("Edit: ${rec.translationKey}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = enDraft, onValueChange = { enDraft = it }, label = { Text("English") })
                    OutlinedTextField(value = nyDraft, onValueChange = { nyDraft = it }, label = { Text("Chichewa") })
                    OutlinedTextField(value = arDraft, onValueChange = { arDraft = it }, label = { Text("Arabic") })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveWorkflow(
                        rec.translationKey,
                        enDraft,
                        nyDraft,
                        arDraft,
                        TranslationStatus.APPROVED,
                        TranslationProviderType.fromKey(rec.provider),
                    )
                    editingRecord = null
                }) { Text("Approve & Publish") }
            },
            dismissButton = {
                TextButton(onClick = { editingRecord = null }) { Text(i18n.t("common.cancel")) }
            },
        )
    }

    editingGlossary?.let { term ->
        EditGlossaryTermDialog(
            initial = term,
            onDismiss = { editingGlossary = null },
            onSave = {
                onSaveGlossaryTerm(it)
                editingGlossary = null
            },
        )
    }
}
