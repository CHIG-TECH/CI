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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BookmarkEntity
import com.example.data.model.LocalizedStrings
import com.example.data.model.QuranCatalog
import com.example.data.model.QuranProgressEntity
import com.example.data.model.StarterContentCatalog
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapGoldSoft
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.DarkInkPrimary
import com.example.ui.theme.InkPrimary

@Composable
fun DuaQuranOfflineScreen(
    strings: LocalizedStrings,
    quranProgress: List<QuranProgressEntity> = emptyList(),
    bookmarks: List<BookmarkEntity> = emptyList(),
    arabicFontScale: Float = 1.0f,
    readingTheme: String = "default",
    onArabicFontScaleChange: (Float) -> Unit = {},
    onReadingThemeChange: (String) -> Unit = {},
    onToggleSurahCompleted: (Int) -> Unit = {},
    onToggleBookmark: (BookmarkEntity) -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val i18n = LocalCoapI18n.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedJuz by rememberSaveable { mutableIntStateOf(0) }
    var selectedOccasion by rememberSaveable { mutableStateOf("All") }

    val completedSet = remember(quranProgress) {
        quranProgress.filter { it.isCompleted }.map { it.surahNumber }.toSet()
    }
    val bookmarkIds = remember(bookmarks) { bookmarks.map { it.id }.toSet() }

    val filteredSurahs = remember(searchQuery, selectedJuz) {
        val q = searchQuery.trim().lowercase()
        QuranCatalog.allSurahs.filter { s ->
            (selectedJuz == 0 || s.juzStart == selectedJuz) &&
                (q.isEmpty() || s.name.lowercase().contains(q) ||
                    s.englishMeaning.lowercase().contains(q) ||
                    s.arabicName.contains(q) ||
                    s.number.toString() == q)
        }
    }
    val filteredDuas = remember(selectedOccasion) {
        if (selectedOccasion == "All") StarterContentCatalog.dailyDuasAndDhikr
        else StarterContentCatalog.dailyDuasAndDhikr.filter { it.occasion == selectedOccasion }
    }

    val readerBg: Color = when (readingTheme) {
        "sepia" -> CoapGoldSoft.copy(alpha = 0.65f)
        "night" -> CoapNavyDeep
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val readerText: Color = when (readingTheme) {
        "sepia" -> InkPrimary
        "night" -> DarkInkPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val arabicSizeSp = (23f * arabicFontScale).coerceIn(19f, 36f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = strings.duaQuranTitle,
            subtitle = "${QuranCatalog.EDITION_ATTRIBUTION} · ${completedSet.size}/114 read",
            onBack = onBack,
        )

        PrimaryTabRow(selectedTabIndex = activeTab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(i18n.t("quran.tab_short")) },
                modifier = Modifier.testTag("quran_tab_short"),
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text(i18n.t("quran.tab_index")) },
                modifier = Modifier.testTag("quran_tab_index"),
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text(i18n.t("quran.tab_dua")) },
                modifier = Modifier.testTag("quran_tab_dua"),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NoticeBanner(text = StarterContentCatalog.QURAN_EDITION_DISCLOSURE)
            }

            // Reading Controls (Arabic size & theme)
            item {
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
                            Text(
                                text = "${i18n.t("quran.arabic_size")}: ${(arabicFontScale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("default" to "Default", "sepia" to "Warm", "night" to "Night").forEach { (key, label) ->
                                    FilterChip(
                                        selected = readingTheme == key,
                                        onClick = { onReadingThemeChange(key) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("quran_theme_$key"),
                                    )
                                }
                            }
                        }
                        Slider(
                            value = arabicFontScale,
                            onValueChange = onArabicFontScaleChange,
                            valueRange = 0.85f..1.55f,
                        )
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    items(StarterContentCatalog.verifiedShortSurahs, key = { "short_${it.number}" }) { surah ->
                        val isSaved = "quran_surah_${surah.number}" in bookmarkIds
                        val isDone = surah.number in completedSet
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CoapNavy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${surah.number}. ${surah.name}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                            Text("${surah.revelationType} · ${surah.ayahCount} Ayahs", style = MaterialTheme.typography.labelSmall, color = CoapGoldBright)
                                        }
                                        ArabicScriptText(text = surah.arabicName, color = CoapGoldBright, fontSizeSp = 22f)
                                        IconButton(onClick = { onToggleSurahCompleted(surah.number) }) {
                                            Icon(
                                                imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                                contentDescription = "Mark Surah read",
                                                tint = if (isDone) CoapEmerald else Color.White.copy(alpha = 0.7f),
                                            )
                                        }
                                        IconButton(onClick = {
                                            onToggleBookmark(
                                                BookmarkEntity(
                                                    id = "quran_surah_${surah.number}",
                                                    type = "quran",
                                                    title = "Surah ${surah.number}: ${surah.name}",
                                                    subtitle = "${surah.revelationType} · ${surah.ayahCount} Ayahs",
                                                    targetId = surah.number.toString(),
                                                )
                                            )
                                        }) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                                contentDescription = "Bookmark Surah",
                                                tint = if (isSaved) CoapGoldBright else Color.White.copy(alpha = 0.7f),
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = readerBg,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    ArabicScriptText(
                                        text = surah.arabicText,
                                        color = readerText,
                                        fontSizeSp = arabicSizeSp,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                                Text("English Meaning", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(surah.englishMeaning, style = MaterialTheme.typography.bodyMedium)
                                Text("Chichewa Overview", style = MaterialTheme.typography.labelMedium, color = CoapGold)
                                Text(surah.chichewaOverview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(surah.sourceNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search 114 Surahs by name or number") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("quran_surah_search"),
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedJuz == 0,
                                    onClick = { selectedJuz = 0 },
                                    label = { Text("All Juz") },
                                )
                            }
                            items((1..30).toList()) { juz ->
                                FilterChip(
                                    selected = selectedJuz == juz,
                                    onClick = { selectedJuz = juz },
                                    label = { Text("Juz $juz") },
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = "${filteredSurahs.size} Surahs · ${completedSet.size}/114 completed",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(filteredSurahs, key = { "idx_${it.number}" }) { surah ->
                        val isDone = surah.number in completedSet
                        val isSaved = "quran_surah_${surah.number}" in bookmarkIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDone) CoapEmerald.copy(alpha = 0.16f) else CoapNavy.copy(alpha = 0.08f),
                                ) {
                                    Text(
                                        text = surah.number.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isDone) CoapEmerald else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${surah.name} · ${surah.englishMeaning}", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${surah.revelationType} · ${surah.ayahCount} Ayahs · Juz ${surah.juzStart}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                ArabicScriptText(text = surah.arabicName, fontSizeSp = 19f, color = CoapGold)
                                IconButton(onClick = { onToggleSurahCompleted(surah.number) }) {
                                    Icon(
                                        imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircle,
                                        contentDescription = "Toggle read status",
                                        tint = if (isDone) CoapEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = {
                                    onToggleBookmark(
                                        BookmarkEntity(
                                            id = "quran_surah_${surah.number}",
                                            type = "quran",
                                            title = "Surah ${surah.number}: ${surah.name}",
                                            subtitle = "${surah.revelationType} · ${surah.ayahCount} Ayahs",
                                            targetId = surah.number.toString(),
                                        )
                                    )
                                }) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Bookmark Surah",
                                        tint = if (isSaved) CoapGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QuranCatalog.adhkarOccasions) { occ ->
                                FilterChip(
                                    selected = selectedOccasion == occ,
                                    onClick = { selectedOccasion = occ },
                                    label = { Text(occ) },
                                )
                            }
                        }
                    }
                    items(filteredDuas, key = { it.id }) { dua ->
                        val isSaved = "dua_${dua.id}" in bookmarkIds
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(dua.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    PillBadge(text = dua.occasion)
                                    IconButton(onClick = {
                                        onToggleBookmark(
                                            BookmarkEntity(
                                                id = "dua_${dua.id}",
                                                type = "dua",
                                                title = dua.title,
                                                subtitle = dua.sourceNote,
                                                targetId = dua.id,
                                            )
                                        )
                                    }) {
                                        Icon(
                                            imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Bookmark Du'a",
                                            tint = if (isSaved) CoapGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(shape = RoundedCornerShape(12.dp), color = readerBg, modifier = Modifier.fillMaxWidth()) {
                                    ArabicScriptText(
                                        text = dua.arabic,
                                        fontSizeSp = arabicSizeSp,
                                        color = readerText,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                                Text(dua.transliteration, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                Text(dua.englishMeaning, style = MaterialTheme.typography.bodyMedium)
                                Text("Chichewa: ${dua.chichewaNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(2.dp))
                                Text(dua.sourceNote, style = MaterialTheme.typography.labelSmall, color = CoapGold)
                            }
                        }
                    }
                }
            }
        }
    }
}
