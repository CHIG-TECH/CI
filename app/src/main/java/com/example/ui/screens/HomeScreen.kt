package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.AtawhidCurriculum
import com.example.data.model.CoapIdentity
import com.example.data.model.LocalizedStrings
import com.example.data.model.ModulesCatalog
import com.example.data.model.AdminAppConfig
import com.example.data.model.AdminContentEntity
import com.example.data.model.NetworkStatus
import com.example.data.model.StageProgressEntity
import com.example.data.model.ToolsCatalog
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.CoapAsyncArt
import com.example.ui.components.CoapBrandEmblem
import com.example.ui.components.CoapOfficialLogoCard
import com.example.ui.components.GoldOrnamentDivider
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.components.QuickMetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTeal
import com.example.ui.components.AppUpdateBanner
import com.example.update.EXPECTED_PACKAGE_ID
import com.example.update.InstalledAppVersion
import com.example.update.UpdatePolicyConfig
import com.example.update.UpdateUiState

@Composable
fun HomeScreen(
    strings: LocalizedStrings,
    language: AppLanguage,
    networkStatus: NetworkStatus,
    downloadedCount: Int,
    stageProgress: List<StageProgressEntity>,
    recentModuleIds: List<String>,
    bookmarkCount: Int,
    onOpenAtawhid: () -> Unit,
    onOpenStage: (Int) -> Unit,
    onOpenAi: () -> Unit,
    onOpenModules: () -> Unit,
    onOpenModule: (String) -> Unit,
    onOpenTools: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenDuaQuran: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    publishedAnnouncements: List<AdminContentEntity> = emptyList(),
    adminConfig: AdminAppConfig = AdminAppConfig(),
    onOpenHadith: () -> Unit = {},
    onOpenEvents: () -> Unit = {},
    onOpenCommunity: (Int) -> Unit = {},
    onOpenLanguageLearning: () -> Unit = {},
    showDailyVerse: Boolean = true,
    showDailyHadith: Boolean = true,
    showPrayerNotice: Boolean = true,
    showEventsWidget: Boolean = true,
    prayerCalcMethod: String = "Local Masjid Timetable (Recommended)",
    timezoneLabel: String = "Africa/Blantyre (CAT, UTC+2)",
    onUpdateDashboardPrefs: (verse: Boolean?, hadith: Boolean?, prayer: Boolean?, events: Boolean?) -> Unit = { _, _, _, _ -> },
    updateUiState: UpdateUiState = UpdateUiState.Idle,
    updatePolicy: UpdatePolicyConfig = UpdatePolicyConfig(),
    installedVersion: InstalledAppVersion = InstalledAppVersion(EXPECTED_PACKAGE_ID, 1L, "1.0.0", ""),
    onOpenUpdateDialog: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val i18n = com.example.i18n.LocalCoapI18n.current
    var showCustomizeDialog by remember { mutableStateOf(false) }
    val dayOfYear = remember { java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) }
    val dailyAyah = remember(dayOfYear) { com.example.data.model.QuranCatalog.dailyAyahForDay(dayOfYear) }
    val dailyHadith = remember(dayOfYear) { com.example.data.model.HadithAndEcosystemCatalog.dailyHadithForDay(dayOfYear) }
    var reminderIndex by rememberSaveable { mutableIntStateOf(0) }
    val reminders = ToolsCatalog.dailyReminders
    val currentReminder = reminders[reminderIndex % reminders.size]

    val totalLessons = remember { AtawhidCurriculum.stages.sumOf { it.lessons.size } }
    val completedLessons = remember(stageProgress) {
        val map = stageProgress.associateBy { it.stageNumber }
        AtawhidCurriculum.stages.sumOf { stage ->
            val set = map[stage.number]?.completedLessonIds.orEmpty()
                .split(",").filter { it.isNotBlank() }.toSet()
            stage.lessons.count { it.id in set }
        }
    }
    val nextStage = remember(stageProgress) {
        val map = stageProgress.associateBy { it.stageNumber }
        AtawhidCurriculum.stages.firstOrNull { stage ->
            val set = map[stage.number]?.completedLessonIds.orEmpty()
                .split(",").filter { it.isNotBlank() }.toSet()
            set.size < stage.lessons.size
        } ?: AtawhidCurriculum.stages.first()
    }
    val progressFraction = if (totalLessons == 0) 0f else completedLessons.toFloat() / totalLessons.toFloat()

    val coreModules = remember {
        listOf("islam", "dawah", "new_muslim", "education", "library", "contact")
            .mapNotNull { ModulesCatalog.byId(it) }
    }
    val recentModules = remember(recentModuleIds) {
        recentModuleIds.mapNotNull { ModulesCatalog.byId(it) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        // Top breathing room below persistent PortalTopHeader + friendly offline indicator
        item {
            Spacer(Modifier.height(14.dp))
            if (!networkStatus.isOnline) {
                NoticeBanner(
                    text = strings.offlineBannerBody,
                    isWarning = true,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
            if (adminConfig.maintenanceMode && adminConfig.maintenanceMessage.isNotBlank()) {
                NoticeBanner(
                    text = adminConfig.maintenanceMessage,
                    isWarning = true,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                )
            }
            AppUpdateBanner(
                uiState = updateUiState,
                policy = updatePolicy,
                installedVersion = installedVersion,
                onOpenDialog = onOpenUpdateDialog,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
            val topAnnouncement = publishedAnnouncements.firstOrNull()
            if (topAnnouncement != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        .testTag("home_live_announcement_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "ANNOUNCEMENT · ${topAnnouncement.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (topAnnouncement.body.isNotBlank()) {
                            Text(
                                text = topAnnouncement.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Full Hero Courtyard Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CoapNavyDeep),
            ) {
                CoapAsyncArt(
                    resId = R.drawable.img_hero_home,
                    contentDescription = "Serene Islamic architectural courtyard at dawn",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    CoapNavyDeep.copy(alpha = 0.9f),
                                    CoapNavyDeep.copy(alpha = 0.55f),
                                    CoapNavyDeep.copy(alpha = 0.2f),
                                )
                            )
                        ),
                )
                CoapBrandEmblem(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(54.dp),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp),
                ) {
                    Text(
                        text = strings.greeting,
                        style = MaterialTheme.typography.labelLarge,
                        color = CoapGoldBright,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.heroTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.heroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 2,
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenAtawhid,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoapGold,
                                contentColor = CoapNavyDeep,
                            ),
                            modifier = Modifier.testTag("hero_atawhid_cta"),
                        ) {
                            Text("ATAW-HID")
                        }
                        OutlinedButton(
                            onClick = onOpenAi,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.testTag("hero_ai_cta"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ask AI")
                        }
                    }
                }
            }
        }

        // Compact Metrics Strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickMetricPill(
                    label = "ATAW-HID",
                    value = "$completedLessons/$totalLessons",
                    accent = CoapGold,
                    modifier = Modifier.weight(1f),
                )
                QuickMetricPill(
                    label = "Offline Packs",
                    value = "$downloadedCount",
                    accent = CoapTeal,
                    modifier = Modifier.weight(1f).clickable(onClick = onOpenDownloads),
                )
                QuickMetricPill(
                    label = "Saved",
                    value = "$bookmarkCount",
                    accent = CoapEmerald,
                    modifier = Modifier.weight(1f).clickable(onClick = onOpenBookmarks),
                )
            }
        }

        // Daily Islamic Reminder
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        PillBadge(
                            text = strings.dailyReminderLabel,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        IconButton(
                            onClick = { reminderIndex = (reminderIndex + 1) % reminders.size },
                            modifier = Modifier.testTag("cycle_reminder_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Next reminder",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (!currentReminder.arabic.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        ArabicScriptText(
                            text = currentReminder.arabic,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSizeSp = 22f,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = currentReminder.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = currentReminder.sourceNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = CoapGold,
                    )
                }
            }
        }

        // Daily Qur'an Verse & Daily Hadith (personalizable)
        if (showDailyVerse) {
            item {
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onOpenDuaQuran)
                        .testTag("home_daily_ayah_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CoapEmerald.copy(alpha = 0.45f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PillBadge(
                            text = "${i18n.t("home.daily_ayah")} · ${dailyAyah.reference}",
                            containerColor = CoapEmerald.copy(alpha = 0.14f),
                            contentColor = CoapEmerald,
                        )
                        ArabicScriptText(text = dailyAyah.arabic, fontSizeSp = 21f, color = MaterialTheme.colorScheme.onSurface)
                        Text(dailyAyah.englishTranslation, style = MaterialTheme.typography.bodyMedium)
                        Text(dailyAyah.sourceEdition, style = MaterialTheme.typography.labelSmall, color = CoapGold)
                    }
                }
            }
        }

        if (showDailyHadith) {
            item {
                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onOpenHadith)
                        .testTag("home_daily_hadith_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.45f)),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PillBadge(
                                text = i18n.t("home.daily_hadith"),
                                containerColor = CoapGold.copy(alpha = 0.18f),
                                contentColor = CoapGold,
                            )
                            Text(dailyHadith.grade, style = MaterialTheme.typography.labelSmall, color = CoapEmerald)
                        }
                        ArabicScriptText(text = dailyHadith.arabicText, fontSizeSp = 19f, color = MaterialTheme.colorScheme.onSurface)
                        Text(dailyHadith.englishText, style = MaterialTheme.typography.bodyMedium)
                        Text(dailyHadith.verificationNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (showPrayerNotice) {
            item {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onOpenEvents)
                        .testTag("home_prayer_info_card"),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Prayer Times & Timezone Reference (Calculated / Local)", style = MaterialTheme.typography.labelLarge, color = CoapTeal)
                        Text(
                            "$prayerCalcMethod · $timezoneLabel. Tap to adjust or verify against your local masjid timetable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (showEventsWidget) {
            val nextEvent = com.example.data.model.HadithAndEcosystemCatalog.upcomingEvents.first()
            item {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable(onClick = onOpenEvents)
                        .testTag("home_events_preview_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${i18n.t("nav.events")} · ${nextEvent.hijriMonth}", style = MaterialTheme.typography.labelSmall, color = CoapGold)
                            Text(nextEvent.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(nextEvent.dateStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        // Continue ATAW-HID Learning Card
        item {
            Spacer(Modifier.height(16.dp))
            SectionHeader(
                title = strings.continueLearning,
                trailingText = "All 7 stages",
                onTrailingClick = onOpenAtawhid,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenStage(nextStage.number) }
                    .testTag("continue_atawhid_card"),
                color = CoapNavy,
                shape = RoundedCornerShape(20.dp),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(CoapGold.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = nextStage.letter,
                                style = MaterialTheme.typography.headlineLarge,
                                color = CoapGoldBright,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stage ${nextStage.number} · ${nextStage.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                            )
                            Text(
                                text = nextStage.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = CoapGoldBright,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = CoapGoldBright,
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                }
            }
        }

        // Quick Actions Grid
        item {
            Spacer(Modifier.height(20.dp))
            SectionHeader(
                title = strings.quickActions,
                trailingText = i18n.t("home.personalize"),
                onTrailingClick = { showCustomizeDialog = true },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    QuickActionTile("Qur’an 114", Icons.Rounded.MenuBook, CoapEmerald, onOpenDuaQuran)
                }
                item {
                    QuickActionTile(i18n.t("nav.language_centre"), Icons.Rounded.AutoAwesome, CoapNavy, onOpenLanguageLearning)
                }
                item {
                    QuickActionTile("Hadith", Icons.Rounded.MenuBook, CoapGold, onOpenHadith)
                }
                item {
                    QuickActionTile("Events", Icons.Rounded.GridView, CoapTeal, onOpenEvents)
                }
                item {
                    QuickActionTile("New Muslim", Icons.Rounded.Favorite, CoapEmerald) { onOpenCommunity(0) }
                }
                item {
                    QuickActionTile("Community", Icons.Rounded.Favorite, CoapNavy) { onOpenCommunity(1) }
                }
                item {
                    QuickActionTile("Library", Icons.Rounded.MenuBook, CoapTeal) { onOpenCommunity(2) }
                }
                item {
                    QuickActionTile("Downloads", Icons.Rounded.Download, CoapTeal, onOpenDownloads)
                }
                item {
                    QuickActionTile("COAP AI", Icons.Rounded.AutoAwesome, CoapGold, onOpenAi)
                }
                item {
                    QuickActionTile("Tasbih & Tools", Icons.Rounded.TouchApp, CoapNavy, onOpenTools)
                }
                item {
                    QuickActionTile("Contact", Icons.Rounded.Call, CoapTeal) { onOpenModule("contact") }
                }
            }
        }

        // Popular Core Modules
        item {
            Spacer(Modifier.height(22.dp))
            SectionHeader(
                title = strings.popularModules,
                trailingText = "See all 13",
                onTrailingClick = onOpenModules,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(coreModules, key = { it.id }) { mod ->
                    Surface(
                        modifier = Modifier
                            .width(196.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenModule(mod.id) }
                            .testTag("home_module_${mod.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PillBadge(
                                    text = mod.category,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                ArabicScriptText(text = mod.arabicTitle, fontSizeSp = 15f, color = CoapGold)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = mod.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = mod.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Recently Visited
        if (recentModules.isNotEmpty()) {
            item {
                Spacer(Modifier.height(22.dp))
                SectionHeader(
                    title = strings.recentlyVisited,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(recentModules, key = { "rec_${it.id}" }) { mod ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenModule(mod.id) },
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "${mod.number}. ${mod.shortTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }

        // Transparent Footer
        item {
            Spacer(Modifier.height(24.dp))
            GoldOrnamentDivider(modifier = Modifier.padding(horizontal = 24.dp))
            Spacer(Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CoapOfficialLogoCard(
                    logoHeight = 96.dp,
                    modifier = Modifier.widthIn(max = 260.dp).fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = CoapIdentity.ORGANISATION,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${CoapIdentity.MOTTO} · ${CoapIdentity.HEADQUARTERS}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoapGold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Founder: ${CoapIdentity.FOUNDER} · Est. ${CoapIdentity.ESTABLISHED}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showCustomizeDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text(i18n.t("home.personalize")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardToggleRow(i18n.t("home.daily_ayah"), showDailyVerse) {
                        onUpdateDashboardPrefs(it, null, null, null)
                    }
                    DashboardToggleRow(i18n.t("home.daily_hadith"), showDailyHadith) {
                        onUpdateDashboardPrefs(null, it, null, null)
                    }
                    DashboardToggleRow("Prayer & Timezone Info", showPrayerNotice) {
                        onUpdateDashboardPrefs(null, null, it, null)
                    }
                    DashboardToggleRow(i18n.t("nav.events"), showEventsWidget) {
                        onUpdateDashboardPrefs(null, null, null, it)
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { showCustomizeDialog = false }) {
                    Text(i18n.t("common.close"))
                }
            },
        )
    }
}

@Composable
private fun DashboardToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
