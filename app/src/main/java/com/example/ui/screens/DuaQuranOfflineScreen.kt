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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LocalizedStrings
import com.example.data.model.StarterContentCatalog
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy

@Composable
fun DuaQuranOfflineScreen(
    strings: LocalizedStrings,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = strings.duaQuranTitle,
            subtitle = strings.duaQuranSubtitle,
            onBack = onBack,
        )

        PrimaryTabRow(selectedTabIndex = activeTab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Short Surahs") },
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Daily Du’a & Dhikr") },
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                NoticeBanner(text = StarterContentCatalog.QURAN_EDITION_DISCLOSURE)
            }

            if (activeTab == 0) {
                items(StarterContentCatalog.verifiedShortSurahs, key = { it.number }) { surah ->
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
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text("${surah.number}. ${surah.name}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text("${surah.revelationType} · ${surah.ayahCount} Ayahs", style = MaterialTheme.typography.labelSmall, color = CoapGoldBright)
                                    }
                                    ArabicScriptText(text = surah.arabicName, color = CoapGoldBright, fontSizeSp = 22f)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                ArabicScriptText(
                                    text = surah.arabicText,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSizeSp = 23f,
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
            } else {
                items(StarterContentCatalog.dailyDuasAndDhikr, key = { it.id }) { dua ->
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
                            }
                            ArabicScriptText(text = dua.arabic, fontSizeSp = 23f, color = MaterialTheme.colorScheme.onSurface)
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
