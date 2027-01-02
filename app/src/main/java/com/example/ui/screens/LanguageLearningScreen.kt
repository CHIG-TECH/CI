package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.LanguageLearningCatalog
import com.example.data.model.LanguageLesson
import com.example.data.model.LanguagePackEntity
import com.example.data.model.LanguagePackStatus
import com.example.data.model.LearningLevel
import com.example.data.model.LearningProfileEntity
import com.example.data.model.LearningProgressEntity
import com.example.i18n.I18nState
import com.example.i18n.LanguageDefinition
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTeal
import com.example.ui.viewmodel.TutorChatState
import java.util.Calendar
import java.util.Locale

private enum class LearningTab(val key: String, val tag: String) {
    COURSES("lang.tab_learn", "lang_tab_courses"),
    GLOSSARY("lang.tab_glossary", "lang_tab_glossary"),
    TUTOR("lang.tab_tutor", "lang_tab_tutor"),
    PACKS("lang.tab_packs", "lang_tab_packs"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageLearningScreen(
    i18nState: I18nState,
    isOnline: Boolean,
    profile: LearningProfileEntity,
    progressList: List<LearningProgressEntity>,
    glossary: List<IslamicGlossaryTermEntity>,
    packs: List<LanguagePackEntity>,
    tutorState: TutorChatState,
    packMessage: String?,
    onBack: () -> Unit,
    onSelectAppLanguage: (String) -> Unit,
    onCompleteLesson: (LanguageLesson, Int, Int) -> Unit,
    onUpdateGoal: (String, LearningLevel, Int) -> Unit,
    onDownloadPack: (LanguageDefinition, Map<String, String>) -> Unit,
    onClearPackMessage: () -> Unit,
    onAskTutor: (String, String, String) -> Unit,
    onRetryTutor: (String, String) -> Unit,
    onClearTutor: () -> Unit,
) {
    val i18n = LocalCoapI18n.current
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableStateOf(LearningTab.COURSES) }
    var selectedProgCode by rememberSaveable { mutableStateOf(profile.targetLanguageCode.ifBlank { "islamic_ar" }) }
    var selectedLevel by rememberSaveable { mutableStateOf(LearningLevel.fromKey(profile.level)) }
    var activeLesson by remember { mutableStateOf<LanguageLesson?>(null) }
    var showCertificateFor by remember { mutableStateOf<String?>(null) }

    // Real Android TextToSpeech for pronunciation practice (no fake audio).
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
        engine
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching { tts.stop(); tts.shutdown() }
        }
    }
    val speakHelper: (String, String) -> String? = remember(tts, ttsReady) {
        { text, langCode ->
            if (!ttsReady) {
                "Speech engine is still initializing on this device."
            } else {
                val locale = when (langCode.lowercase()) {
                    "ar", "islamic_ar" -> Locale.forLanguageTag("ar")
                    "ny" -> Locale.forLanguageTag("ny-MW")
                    else -> Locale.ENGLISH
                }
                val res = tts.setLanguage(locale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    "Voice pack for ${locale.displayLanguage} is not installed on this device."
                } else {
                    tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "coap_lang_tts")
                    null
                }
            }
        }
    }

    BackHandler {
        if (activeLesson != null) activeLesson = null else onBack()
    }

    activeLesson?.let { lesson ->
        LanguageLessonRunner(
            lesson = lesson,
            onSpeak = speakHelper,
            onExit = { activeLesson = null },
            onFinished = { score, total ->
                onCompleteLesson(lesson, score, total)
                activeLesson = null
            },
        )
        return
    }

    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }
    val activeProg = remember(selectedProgCode) {
        LanguageLearningCatalog.programmes.firstOrNull { it.code == selectedProgCode }
            ?: LanguageLearningCatalog.programmes.first()
    }
    val unlockedBadges = remember(profile.unlockedBadgesCsv) {
        profile.unlockedBadgesCsv.split(",").filter { it.isNotBlank() }.toSet()
    }
    val earnedCerts = remember(profile.earnedCertificatesCsv) {
        profile.earnedCertificatesCsv.split(",").filter { it.isNotBlank() }.toSet()
    }

    Scaffold(
        topBar = {
            Surface(color = CoapNavyDeep, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("lang_back_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Icon(Icons.Rounded.School, contentDescription = null, tint = CoapGoldBright, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = i18n.t("nav.language_centre"),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = i18n.t("lang.subtitle"),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(LearningTab.entries) { tab ->
                            FilterChip(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                label = { Text(i18n.t(tab.key)) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!packMessage.isNullOrBlank()) {
                NoticeBanner(
                    text = packMessage,
                    isWarning = packMessage.startsWith("Could not"),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onClearPackMessage) { Text("Dismiss") }
                }
            }

            when (activeTab) {
                LearningTab.COURSES -> CoursesTabContent(
                    profile = profile,
                    activeProgCode = activeProg.code,
                    selectedLevel = selectedLevel,
                    progressMap = progressMap,
                    unlockedBadges = unlockedBadges,
                    earnedCerts = earnedCerts,
                    onSelectProgramme = {
                        selectedProgCode = it
                        onUpdateGoal(it, selectedLevel, profile.dailyGoalXp)
                    },
                    onSelectLevel = {
                        selectedLevel = it
                        onUpdateGoal(activeProg.code, it, profile.dailyGoalXp)
                    },
                    onStartLesson = { activeLesson = it },
                    onViewCertificate = { showCertificateFor = it },
                )
                LearningTab.GLOSSARY -> GlossaryTabContent(
                    glossary = glossary,
                    onSpeak = speakHelper,
                )
                LearningTab.TUTOR -> AiTutorTabContent(
                    uiLanguageName = i18nState.activeLanguage.displayName,
                    uiLanguageCode = i18nState.activeCode,
                    learningTitle = "${activeProg.title} (${selectedLevel.label})",
                    isOnline = isOnline,
                    tutorState = tutorState,
                    onAsk = onAskTutor,
                    onRetry = onRetryTutor,
                    onClear = onClearTutor,
                )
                LearningTab.PACKS -> OfflinePacksTabContent(
                    i18nState = i18nState,
                    packs = packs,
                    onSelectActiveLanguage = onSelectAppLanguage,
                    onDownloadPack = onDownloadPack,
                )
            }
        }
    }

    showCertificateFor?.let { progCode ->
        val prog = LanguageLearningCatalog.programmes.firstOrNull { it.code == progCode }
        AlertDialog(
            onDismissRequest = { showCertificateFor = null },
            title = { Text("COAP Completion Certificate") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = CoapGold, modifier = Modifier.size(48.dp))
                    Text("COAP | DA’AWATUL-RUSUL", style = MaterialTheme.typography.labelLarge, color = CoapNavy)
                    Text(
                        "Awarded for completing all lessons in the ${prog?.title ?: progCode} programme.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    PillBadge(text = "Total XP: ${profile.totalXp} · Level ${LanguageLearningCatalog.levelForXp(profile.totalXp)}")
                }
            },
            confirmButton = {
                TextButton(onClick = { showCertificateFor = null }) { Text("Close") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoursesTabContent(
    profile: LearningProfileEntity,
    activeProgCode: String,
    selectedLevel: LearningLevel,
    progressMap: Map<String, LearningProgressEntity>,
    unlockedBadges: Set<String>,
    earnedCerts: Set<String>,
    onSelectProgramme: (String) -> Unit,
    onSelectLevel: (LearningLevel) -> Unit,
    onStartLesson: (LanguageLesson) -> Unit,
    onViewCertificate: (String) -> Unit,
) {
    val i18n = LocalCoapI18n.current
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val dailyChallenge = remember(dayOfYear) { LanguageLearningCatalog.dailyChallengeLesson(dayOfYear) }
    val lessons = remember(activeProgCode, selectedLevel) {
        LanguageLearningCatalog.lessonsFor(activeProgCode, selectedLevel)
    }
    val levelNumber = LanguageLearningCatalog.levelForXp(profile.totalXp)
    val goalProgress = (profile.todayXp.toFloat() / profile.dailyGoalXp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Learner Progress Hero Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CoapNavyDeep),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(CoapNavyDeep, CoapTeal)))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Level $levelNumber · ${profile.totalXp} XP", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("${i18n.t("lang.daily_goal")}: ${profile.todayXp}/${profile.dailyGoalXp} XP", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                        }
                        Surface(color = CoapGold.copy(alpha = 0.25f), shape = RoundedCornerShape(12.dp)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = CoapGoldBright, modifier = Modifier.size(18.dp))
                                Text("${profile.currentStreak}d", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { goalProgress },
                        color = CoapGoldBright,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    )
                    Text("Badges unlocked: ${unlockedBadges.size}/${LanguageLearningCatalog.badges.size} · Certificates: ${earnedCerts.size}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        // Daily Challenge
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = CoapGold)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Challenge · +${dailyChallenge.xpReward} XP", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(dailyChallenge.title, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { onStartLesson(dailyChallenge) },
                        colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                        modifier = Modifier.testTag("lang_daily_challenge_btn"),
                    ) { Text(i18n.t("lang.start_lesson")) }
                }
            }
        }

        // Programmes Selector
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(LanguageLearningCatalog.programmes, key = { it.code }) { prog ->
                    val selected = prog.code == activeProgCode
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) CoapNavy else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CoapGold else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectProgramme(prog.code) }
                            .testTag("lang_prog_${prog.code}"),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(prog.nativeTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (selected) CoapGoldBright else CoapTeal)
                            Text(prog.title, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
                            Text(prog.badge, style = MaterialTheme.typography.labelSmall, color = if (selected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Level chips + Certificate CTA
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LearningLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = { onSelectLevel(lvl) },
                        label = { Text(lvl.label) },
                        modifier = Modifier.testTag("lang_level_${lvl.key.lowercase()}"),
                    )
                }
                if (activeProgCode in earnedCerts) {
                    FilterChip(
                        selected = true,
                        onClick = { onViewCertificate(activeProgCode) },
                        label = { Text(i18n.t("lang.certificate")) },
                        leadingIcon = { Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    )
                }
            }
        }

        // Lessons for selected programme & level
        items(lessons, key = { it.id }) { lesson ->
            val prog = progressMap[lesson.id]
            val done = prog?.completed == true
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, if (done) CoapEmerald else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            if (done) Icons.Rounded.CheckCircle else Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = if (done) CoapEmerald else CoapTeal,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(lesson.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        PillBadge(text = "+${lesson.xpReward} XP")
                    }
                    if (lesson.isVerifiedSource) {
                        PillBadge(text = "Verified Source · ${lesson.sourceNote}", containerColor = CoapEmerald.copy(alpha = 0.14f), contentColor = CoapEmerald)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (prog != null) "Best: ${prog.bestScore}/${prog.totalQuestions} · Attempts: ${prog.attempts}" else "${lesson.exercises.size} interactive exercises",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = { onStartLesson(lesson) },
                            colors = ButtonDefaults.buttonColors(containerColor = if (done) CoapTeal else CoapNavy),
                            modifier = Modifier.testTag("start_lesson_${lesson.id}"),
                        ) {
                            Text(if (done) "Practice Again" else i18n.t("lang.start_lesson"))
                        }
                    }
                }
            }
        }

        // Achievement Badges strip
        item {
            Spacer(Modifier.height(4.dp))
            Text("Achievements & Badges", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageLearningCatalog.badges.forEach { badge ->
                    val unlocked = badge.id in unlockedBadges
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (unlocked) CoapGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (unlocked) CoapGold else MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = if (unlocked) CoapGold else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(badge.title, style = MaterialTheme.typography.labelMedium, fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlossaryTabContent(
    glossary: List<IslamicGlossaryTermEntity>,
    onSpeak: (String, String) -> String?,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var ttsNote by remember { mutableStateOf<String?>(null) }
    val filtered = remember(glossary, query) {
        val q = query.trim().lowercase()
        glossary.filter {
            q.isEmpty() || it.englishTerm.lowercase().contains(q) || it.chichewaTerm.lowercase().contains(q) ||
                it.englishDefinition.lowercase().contains(q) || it.canonicalArabic.contains(query.trim())
        }
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            NoticeBanner(
                text = "Canonical Arabic Islamic terminology is locked and scholar-protected. Translations convey meaning only and never alter Qur’anic Arabic text.",
                isWarning = false,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search Allah, Tawheed, Salah, Hidayah...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("glossary_search"),
            )
            ttsNote?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        }
        items(filtered, key = { it.termKey }) { term ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.45f)),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${term.englishTerm} · ${term.chichewaTerm}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = CoapEmerald, modifier = Modifier.size(14.dp))
                                Text(term.status, style = MaterialTheme.typography.labelSmall, color = CoapEmerald)
                            }
                        }
                        IconButton(onClick = { ttsNote = onSpeak(term.canonicalArabic, "ar") }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Pronounce Arabic term", tint = CoapTeal)
                        }
                    }
                    ArabicScriptText(text = term.canonicalArabic, modifier = Modifier.fillMaxWidth())
                    Text("EN: ${term.englishDefinition}", style = MaterialTheme.typography.bodySmall)
                    Text("NY: ${term.chichewaDefinition}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("AR: ${term.arabicExplanation}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Source: ${term.sourceVerification}", style = MaterialTheme.typography.labelSmall, color = CoapTeal)
                }
            }
        }
    }
}

@Composable
private fun AiTutorTabContent(
    uiLanguageName: String,
    uiLanguageCode: String,
    learningTitle: String,
    isOnline: Boolean,
    tutorState: TutorChatState,
    onAsk: (String, String, String) -> Unit,
    onRetry: (String, String) -> Unit,
    onClear: () -> Unit,
) {
    var input by rememberSaveable { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NoticeBanner(
            text = "AI Language Tutor explains $learningTitle in $uiLanguageName (your active app language). Educational guidance only — never alters Qur’anic Arabic.",
            isWarning = !isOnline,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val quick = listOf(
                "Explain the difference between Fathah and Kasrah",
                "Give me 3 polite greeting examples",
                "Quiz me on 5 basic Islamic Arabic words",
            )
            items(quick) { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onAsk(prompt, uiLanguageCode, learningTitle) },
                    label = { Text(prompt) },
                )
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(tutorState.messages, key = { it.id }) { msg ->
                Surface(
                    color = if (msg.isUser) CoapNavy else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (msg.isUser) "You" else "COAP AI Tutor",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.isUser) CoapGoldBright else CoapTeal,
                        )
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
            if (tutorState.isLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Preparing tutor explanation...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        tutorState.error?.let { err ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { onRetry(uiLanguageCode, learningTitle) }, modifier = Modifier.testTag("tutor_retry_btn")) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask grammar, vocabulary, or practice...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("tutor_input"),
            )
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        onAsk(input, uiLanguageCode, learningTitle)
                        input = ""
                    }
                },
                modifier = Modifier.testTag("tutor_send_btn"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to AI Tutor", tint = CoapNavy)
            }
            if (tutorState.messages.isNotEmpty()) {
                TextButton(onClick = onClear) { Text("Clear") }
            }
        }
    }
}

@Composable
private fun OfflinePacksTabContent(
    i18nState: I18nState,
    packs: List<LanguagePackEntity>,
    onSelectActiveLanguage: (String) -> Unit,
    onDownloadPack: (LanguageDefinition, Map<String, String>) -> Unit,
) {
    val packMap = remember(packs) { packs.associateBy { it.languageCode.lowercase() } }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            NoticeBanner(
                text = "Download offline language packs to app-private storage so interface strings and the Islamic glossary switch instantaneously without internet.",
                isWarning = false,
            )
        }
        items(i18nState.languages, key = { it.code }) { lang ->
            val pack = packMap[lang.code.lowercase()]
            val isActive = i18nState.activeCode.equals(lang.code, ignoreCase = true)
            val status = LanguagePackStatus.fromKey(pack?.status)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) CoapTeal else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = if (isActive) CoapTeal else CoapNavy)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${lang.nativeName} · ${lang.displayName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${status.label} · v${pack?.version ?: 1} · ${pack?.entryCount ?: 0} entries" +
                                if (lang.isRtl) " · RTL" else " · LTR",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!isActive) {
                        OutlinedButton(onClick = { onSelectActiveLanguage(lang.code) }) { Text("Use") }
                    }
                    IconButton(
                        onClick = {
                            onDownloadPack(lang, i18nState.overrides[lang.code.lowercase()].orEmpty())
                        },
                        modifier = Modifier.testTag("download_pack_${lang.code}"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Save offline language pack", tint = CoapNavy)
                    }
                }
            }
        }
    }
}
