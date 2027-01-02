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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CoapIdentity
import com.example.data.model.HadithAndEcosystemCatalog
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapTeal

@Composable
fun CommunitySupportScreen(
    initialTab: Int = 0, // 0 = New Muslim, 1 = Community & Q&A, 2 = Library & Media
    onOpenModule: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenDuaQuran: () -> Unit,
    onOpenHadith: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val i18n = LocalCoapI18n.current
    var activeTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var flaggedIds by remember { mutableStateOf(emptySet<String>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = when (activeTab) {
                0 -> i18n.t("nav.new_muslim")
                1 -> i18n.t("nav.community")
                else -> i18n.t("nav.library")
            },
            subtitle = "Safe, welcoming & offline-friendly guidance",
            onBack = onBack,
        )

        PrimaryTabRow(selectedTabIndex = activeTab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("New Muslim") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Community") })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Library & Media") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        NoticeBanner(
                            text = "Privacy & Welcome Guarantee: Learning is completely voluntary and private. No personal details are shared without your explicit choice.",
                        )
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, CoapEmerald.copy(alpha = 0.45f)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillBadge(text = "FIRST STEP", containerColor = CoapEmerald.copy(alpha = 0.14f), contentColor = CoapEmerald)
                                Text("The Shahadah (Testimony of Faith)", style = MaterialTheme.typography.titleMedium)
                                ArabicScriptText(
                                    text = "أَشْهَدُ أَنْ لَا إِلَٰهَ إِلَّا اللَّهُ وَأَشْهَدُ أَنَّ مُحَمَّدًا رَسُولُ اللَّهِ",
                                    fontSizeSp = 22f,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "Ash-hadu an la ilaha illallah, wa ash-hadu anna Muhammadan Rasulullah.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    "I bear witness that there is no deity worthy of worship except Allāh, and I bear witness that Muhammad is the Messenger of Allāh.",
                                    style = MaterialTheme.typography.bodyMedium,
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
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Gentle First-Steps Checklist", style = MaterialTheme.typography.titleMedium)
                                HadithAndEcosystemCatalog.newMuslimChecklist.forEach { step ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CoapEmerald)
                                        Text(step, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onOpenModule("new_muslim") }, modifier = Modifier.weight(1f)) {
                                        Text("Open Full Guide")
                                    }
                                    OutlinedButton(onClick = onOpenDownloads, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Rounded.Download, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Offline Pack")
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Private Support Contact", style = MaterialTheme.typography.titleSmall)
                                Text("Email: ${CoapIdentity.EMAIL}", style = MaterialTheme.typography.bodySmall)
                                Text("WhatsApp: ${CoapIdentity.WHATSAPP_DISPLAY}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        NoticeBanner(
                            text = "Offline-Safe Mode: Live multi-user chat requires an online cloud backend (not connected). You can still browse verified Q&A, study group notes, guidelines, and flag content locally for review.",
                            isWarning = true,
                        )
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = CoapTeal)
                                    Text("Community Etiquette & Safety Guidelines", style = MaterialTheme.typography.titleMedium)
                                }
                                HadithAndEcosystemCatalog.communityGuidelines.forEach { rule ->
                                    Text("• $rule", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    items(HadithAndEcosystemCatalog.communityFaqs, key = { it.id }) { post ->
                        val isFlagged = post.id in flaggedIds
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PillBadge(text = post.category)
                                    Text(post.authorLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(post.title, style = MaterialTheme.typography.titleMedium)
                                Text(post.body, style = MaterialTheme.typography.bodyMedium)
                                Text(post.answerNote, style = MaterialTheme.typography.labelSmall, color = CoapGold)
                                OutlinedButton(
                                    onClick = {
                                        flaggedIds = if (isFlagged) flaggedIds - post.id else flaggedIds + post.id
                                    },
                                    modifier = Modifier.testTag("community_flag_${post.id}"),
                                ) {
                                    Icon(Icons.Rounded.Flag, contentDescription = null, tint = if (isFlagged) CoapError else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isFlagged) "Flagged Locally for Review" else "Report / Flag for Review")
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(onClick = onOpenDuaQuran, modifier = Modifier.weight(1f)) { Text("Qur’an Centre") }
                            OutlinedButton(onClick = onOpenHadith, modifier = Modifier.weight(1f)) { Text("Hadith Centre") }
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(onClick = onOpenDownloads, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Open Offline Downloads & Readers")
                        }
                    }
                    item {
                        Text("Categorized Islamic Library", style = MaterialTheme.typography.titleMedium)
                    }
                    items(HadithAndEcosystemCatalog.libraryCategories, key = { it.id }) { cat ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenModule(cat.linkedModuleId) },
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(cat.title, style = MaterialTheme.typography.titleMedium)
                                        ArabicScriptText(text = cat.arabicTitle, fontSizeSp = 15f, color = CoapGold)
                                    }
                                    Text(cat.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Official Media & Channels", style = MaterialTheme.typography.titleMedium)
                                Text("YouTube: ${CoapIdentity.YOUTUBE_URL}", style = MaterialTheme.typography.bodySmall)
                                Text("Facebook: ${CoapIdentity.FACEBOOK_URL}", style = MaterialTheme.typography.bodySmall)
                                Text("TikTok: ${CoapIdentity.TIKTOK_URL}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
