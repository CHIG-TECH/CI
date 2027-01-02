package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import com.example.data.model.BookmarkEntity
import com.example.data.model.HadithAndEcosystemCatalog
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold

@Composable
fun HadithCentreScreen(
    bookmarks: List<BookmarkEntity>,
    arabicFontScale: Float = 1.0f,
    onToggleBookmark: (BookmarkEntity) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val i18n = LocalCoapI18n.current
    var selectedCollection by rememberSaveable { mutableStateOf("all") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }
    var showArabic by rememberSaveable { mutableStateOf(true) }

    val bookmarkIds = remember(bookmarks) { bookmarks.map { it.id }.toSet() }
    val filtered = remember(selectedCollection, selectedCategory, query) {
        val q = query.trim().lowercase()
        HadithAndEcosystemCatalog.verifiedHadiths.filter { h ->
            (selectedCollection == "all" || h.collectionId == selectedCollection) &&
                (selectedCategory == "All" || h.category == selectedCategory) &&
                (q.isEmpty() || h.englishText.lowercase().contains(q) ||
                    h.collectionName.lowercase().contains(q) ||
                    h.category.lowercase().contains(q) ||
                    h.chichewaNote.lowercase().contains(q) ||
                    h.briefExplanation.lowercase().contains(q))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = i18n.t("nav.hadith"),
            subtitle = "6 canonical collections · Verified offline references",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NoticeBanner(text = HadithAndEcosystemCatalog.HADITH_SOURCE_DISCLOSURE)
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search narrations, topics, or collections") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hadith_search_input"),
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCollection == "all",
                            onClick = { selectedCollection = "all" },
                            label = { Text("All 6 Books") },
                        )
                    }
                    items(HadithAndEcosystemCatalog.sixCanonicalCollections, key = { it.id }) { col ->
                        FilterChip(
                            selected = selectedCollection == col.id,
                            onClick = { selectedCollection = col.id },
                            label = { Text(col.name) },
                            modifier = Modifier.testTag("hadith_col_${col.id}"),
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(HadithAndEcosystemCatalog.hadithCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${filtered.size} curated narrations",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Arabic Script", style = MaterialTheme.typography.labelMedium)
                        Switch(checked = showArabic, onCheckedChange = { showArabic = it })
                    }
                }
            }

            items(filtered, key = { it.id }) { entry ->
                val isSaved = "hadith_${entry.id}" in bookmarkIds
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("hadith_card_${entry.id}"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.collectionName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Text(entry.reference, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            PillBadge(
                                text = entry.grade,
                                containerColor = CoapEmerald.copy(alpha = 0.14f),
                                contentColor = CoapEmerald,
                            )
                            IconButton(
                                onClick = {
                                    onToggleBookmark(
                                        BookmarkEntity(
                                            id = "hadith_${entry.id}",
                                            type = "hadith",
                                            title = "${entry.collectionName} (${entry.reference})",
                                            subtitle = entry.englishText.take(90),
                                            targetId = entry.id,
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("hadith_bm_${entry.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "Bookmark Hadith",
                                    tint = if (isSaved) CoapGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (showArabic) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ArabicScriptText(
                                    text = entry.arabicText,
                                    fontSizeSp = (21f * arabicFontScale).coerceIn(18f, 34f),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        Text(entry.englishText, style = MaterialTheme.typography.bodyLarge)
                        Text("Chichewa: ${entry.chichewaNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Explanation: ${entry.briefExplanation}", style = MaterialTheme.typography.bodySmall)
                        Text(entry.verificationNote, style = MaterialTheme.typography.labelSmall, color = CoapGold)
                    }
                }
            }
        }
    }
}
