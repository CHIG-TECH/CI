package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AtawhidCurriculum
import com.example.data.model.AtawhidLesson
import com.example.data.model.AtawhidStage
import com.example.data.model.BookmarkEntity
import com.example.data.model.LocalizedStrings
import com.example.data.model.StageProgressEntity
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.CoapAsyncArt
import com.example.ui.components.GoldOrnamentDivider
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTeal

@Composable
fun AtawhidScreen(
    strings: LocalizedStrings,
    stageProgress: List<StageProgressEntity>,
    onOpenStage: (Int) -> Unit,
    onAskAi: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stages = AtawhidCurriculum.stages
    val progressMap = remember(stageProgress) { stageProgress.associateBy { it.stageNumber } }
    val totalLessons = remember { stages.sumOf { it.lessons.size } }
    val completedLessons = remember(progressMap) {
        stages.sumOf { stage ->
            val saved = progressMap[stage.number]?.completedLessonIds.orEmpty()
                .split(",").filter { it.isNotBlank() }.toSet()
            stage.lessons.count { it.id in saved }
        }
    }
    val passedQuizzes = remember(progressMap) {
        stages.count { (progressMap[it.number]?.quizScore ?: -1) >= 2 }
    }
    val overallFraction = if (totalLessons == 0) 0f else completedLessons.toFloat() / totalLessons.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(CoapNavyDeep),
            ) {
                CoapAsyncArt(
                    resId = R.drawable.img_atawhid_banner,
                    contentDescription = "ATAW-HID sacred geometric astrolabe banner",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CoapNavyDeep.copy(alpha = 0.55f),
                                    CoapNavyDeep.copy(alpha = 0.88f),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp),
                ) {
                    PillBadge(
                        text = "7-STAGE FRAMEWORK",
                        containerColor = CoapGold.copy(alpha = 0.25f),
                        contentColor = CoapGoldBright,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = strings.atawhidTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.atawhidSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }

        // Acronym ribbon A - T - A - W - H - I - D
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(stages, key = { it.number }) { stage ->
                        val p = progressMap[stage.number]
                        val savedSet = p?.completedLessonIds.orEmpty().split(",").filter { it.isNotBlank() }.toSet()
                        val done = savedSet.size >= stage.lessons.size && (p?.quizScore ?: -1) >= 0
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenStage(stage.number) }
                                .testTag("atawhid_pill_${stage.number}"),
                            color = if (done) CoapEmerald else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (done) CoapEmerald else CoapGold.copy(alpha = 0.45f),
                            ),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(min = 52.dp)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = stage.letter,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = if (done) Color.White else CoapGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stage.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (done) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Your Local Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$completedLessons/$totalLessons lessons · $passedQuizzes/7 quizzes",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { overallFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = CoapTeal,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Saved locally on this device. Tap any stage below to study lessons, reflect, and complete its assessment.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        items(stages, key = { "stage_${it.number}" }) { stage ->
            val p = progressMap[stage.number]
            val completedIds = p?.completedLessonIds.orEmpty()
                .split(",").filter { it.isNotBlank() }.toSet()
            val lessonsDone = stage.lessons.count { it.id in completedIds }
            val quizScore = p?.quizScore ?: -1
            AtawhidStageCard(
                stage = stage,
                lessonsDone = lessonsDone,
                quizScore = quizScore,
                onClick = { onOpenStage(stage.number) },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        item {
            Spacer(Modifier.height(10.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CoapNavy),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(CoapGold.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CoapGoldBright,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Need help with ATAW-HID?",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = "Ask COAP AI to explain any stage in English, Chichewa, or Arabic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                    Button(
                        onClick = {
                            onAskAi("Please give me a beginner-friendly overview of the 7 stages of the ATAW-HID framework (Allāh, Tawheed, Ayat, Wahy, Hidayah, Itiba’a, Dawa’ah).")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoapGold,
                            contentColor = CoapNavyDeep,
                        ),
                        modifier = Modifier.testTag("atawhid_ask_ai_button"),
                    ) {
                        Text("Ask AI")
                    }
                }
            }
        }
    }
}

@Composable
private fun AtawhidStageCard(
    stage: AtawhidStage,
    lessonsDone: Int,
    quizScore: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isComplete = lessonsDone == stage.lessons.size && quizScore >= 0
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("atawhid_stage_card_${stage.number}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isComplete) CoapEmerald.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isComplete) {
                            Brush.linearGradient(listOf(CoapEmerald, CoapTeal))
                        } else {
                            Brush.linearGradient(listOf(CoapNavy, Color(0xFF133658)))
                        }
                    )
                    .border(1.dp, CoapGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stage.letter,
                    style = MaterialTheme.typography.displayMedium,
                    color = if (isComplete) Color.White else CoapGoldBright,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Stage ${stage.number} · ${stage.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ArabicScriptText(
                        text = stage.arabicTitle,
                        fontSizeSp = 17f,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stage.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillBadge(
                        text = "$lessonsDone/${stage.lessons.size} lessons",
                        containerColor = if (lessonsDone == stage.lessons.size) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        contentColor = if (lessonsDone == stage.lessons.size) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (quizScore >= 0) {
                        PillBadge(
                            text = "Quiz $quizScore/${stage.assessment.size}",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    } else {
                        PillBadge(
                            text = "Assessment ready",
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            Icon(
                imageVector = if (isComplete) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isComplete) CoapEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AtawhidStageDetailScreen(
    stageNumber: Int,
    strings: LocalizedStrings,
    progress: StageProgressEntity?,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: (BookmarkEntity) -> Unit,
    onToggleLesson: (String) -> Unit,
    onSaveQuiz: (Int, Int) -> Unit,
    onSaveReflection: (String) -> Unit,
    onAskAi: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val stage = remember(stageNumber) {
        AtawhidCurriculum.stages.firstOrNull { it.number == stageNumber } ?: AtawhidCurriculum.stages.first()
    }
    var activeTab by rememberSaveable(stageNumber) { mutableIntStateOf(0) }
    val completedLessons = remember(progress?.completedLessonIds) {
        progress?.completedLessonIds.orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }
    var reflectionDraft by remember(stageNumber) { mutableStateOf(progress?.reflectionNotes.orEmpty()) }
    var reflectionSavedToast by remember { mutableStateOf(false) }

    LaunchedEffect(progress?.reflectionNotes) {
        if (reflectionDraft.isBlank() && !progress?.reflectionNotes.isNullOrBlank()) {
            reflectionDraft = progress?.reflectionNotes.orEmpty()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = "${stage.letter} — ${stage.title}",
            subtitle = "Stage ${stage.number} of 7 · ${stage.arabicTitle}",
            onBack = onBack,
            isBookmarked = isBookmarked,
            onToggleBookmark = {
                onToggleBookmark(
                    BookmarkEntity(
                        id = "atawhid_${stage.number}",
                        type = "atawhid",
                        title = "ATAW-HID Stage ${stage.number}: ${stage.title}",
                        subtitle = stage.subtitle,
                        targetId = stage.number.toString(),
                    )
                )
            },
        )

        val tabTitles = listOf(
            strings.lessonsTab,
            strings.examplesTab,
            strings.reflectionsTab,
            strings.assessmentTab,
        )

        PrimaryTabRow(
            selectedTabIndex = activeTab,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            tabTitles.forEachIndexed { index, title ->
                Tab(
                    selected = activeTab == index,
                    onClick = { activeTab = index },
                    text = {
                        Text(
                            text = title,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    modifier = Modifier.testTag("atawhid_detail_tab_$index"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (activeTab == 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CoapNavy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PillBadge(
                                    text = "STAGE ${stage.number} · ${stage.letter}",
                                    containerColor = CoapGold.copy(alpha = 0.25f),
                                    contentColor = CoapGoldBright,
                                )
                                ArabicScriptText(
                                    text = stage.arabicTitle,
                                    color = CoapGoldBright,
                                    fontSizeSp = 24f,
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stage.subtitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stage.overview,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.86f),
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = CoapGold, modifier = Modifier.size(18.dp))
                                Text(strings.objectivesLabel, style = MaterialTheme.typography.titleMedium)
                            }
                            stage.learningObjectives.forEach { obj ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("•", color = CoapTeal, fontWeight = FontWeight.Bold)
                                    Text(obj, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                items(stage.lessons, key = { it.id }) { lesson ->
                    LessonCard(
                        lesson = lesson,
                        isCompleted = lesson.id in completedLessons,
                        completeLabel = strings.markComplete,
                        completedLabel = strings.completed,
                        onToggleComplete = { onToggleLesson(lesson.id) },
                    )
                }

                if (stage.dawahNote != null) {
                    item {
                        NoticeBanner(text = stage.dawahNote)
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            onAskAi("Explain Stage ${stage.number} (${stage.title}) of the ATAW-HID framework with a simple beginner example and verified Qur'anic principle.")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ask COAP AI About ${stage.title}")
                    }
                }
            }

            if (activeTab == 1) {
                item {
                    Text(
                        text = "Practical Daily Examples",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = "Turn understanding of ${stage.title} into calm, consistent daily action.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(stage.practicalExamples.withIndex().toList(), key = { "ex_${it.index}" }) { (idx, example) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Text(
                                text = example,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                if (stage.dawahNote != null) {
                    item {
                        GoldOrnamentDivider(modifier = Modifier.padding(vertical = 8.dp))
                        NoticeBanner(text = stage.dawahNote)
                    }
                }
            }

            if (activeTab == 2) {
                item {
                    Text(
                        text = "Reflection Questions",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                items(stage.reflectionQuestions.withIndex().toList(), key = { "rq_${it.index}" }) { (idx, question) ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "REFLECTION ${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoapGold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(text = question, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Personal Reflection Journal (Local)", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedTextField(
                                value = reflectionDraft,
                                onValueChange = {
                                    reflectionDraft = it
                                    reflectionSavedToast = false
                                },
                                placeholder = { Text("Write your thoughts, questions, or action step...") },
                                minLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reflection_journal_input"),
                            )
                            Button(
                                onClick = {
                                    onSaveReflection(reflectionDraft)
                                    reflectionSavedToast = true
                                },
                                modifier = Modifier.align(Alignment.End),
                            ) {
                                Text("Save Locally")
                            }
                            AnimatedVisibility(visible = reflectionSavedToast) {
                                Text(
                                    text = "Saved locally on this device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoapEmerald,
                                )
                            }
                        }
                    }
                }
            }

            if (activeTab == 3) {
                item {
                    AtawhidQuizSection(
                        stage = stage,
                        bestScore = progress?.quizScore ?: -1,
                        submitLabel = strings.submitQuiz,
                        retakeLabel = strings.retakeQuiz,
                        onSaveResult = onSaveQuiz,
                    )
                }
            }
        }
    }
}

@Composable
private fun LessonCard(
    lesson: AtawhidLesson,
    isCompleted: Boolean,
    completeLabel: String,
    completedLabel: String,
    onToggleComplete: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isCompleted) CoapEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MenuBook,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!lesson.arabicKey.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ArabicScriptText(
                        text = lesson.arabicKey,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSizeSp = 21f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }
            Text(
                text = lesson.summary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
            )
            lesson.body.forEach { para ->
                Text(
                    text = para,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = lesson.referenceNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (isCompleted) {
                OutlinedButton(
                    onClick = onToggleComplete,
                    border = BorderStroke(1.dp, CoapEmerald),
                    modifier = Modifier.testTag("lesson_complete_${lesson.id}"),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = CoapEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(completedLabel, color = CoapEmerald)
                }
            } else {
                Button(
                    onClick = onToggleComplete,
                    modifier = Modifier.testTag("lesson_complete_${lesson.id}"),
                ) {
                    Icon(Icons.Rounded.RadioButtonUnchecked, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(completeLabel)
                }
            }
        }
    }
}

@Composable
private fun AtawhidQuizSection(
    stage: AtawhidStage,
    bestScore: Int,
    submitLabel: String,
    retakeLabel: String,
    onSaveResult: (Int, Int) -> Unit,
) {
    val selections = remember(stage.number) { mutableStateMapOf<String, Int>() }
    var submitted by remember(stage.number) { mutableStateOf(false) }
    val score = stage.assessment.count { selections[it.id] == it.correctIndex }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Quiz, contentDescription = null, tint = CoapGold)
                Text("Stage ${stage.number} Assessment", style = MaterialTheme.typography.headlineSmall)
            }
            if (bestScore >= 0) {
                PillBadge(text = "Best: $bestScore/${stage.assessment.size}")
            }
        }

        if (submitted) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (score == stage.assessment.size) CoapEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.tertiaryContainer,
                border = BorderStroke(
                    1.dp,
                    if (score == stage.assessment.size) CoapEmerald else CoapGold,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$score / ${stage.assessment.size}",
                        style = MaterialTheme.typography.displayMedium,
                        color = if (score == stage.assessment.size) CoapEmerald else CoapGold,
                    )
                    Text(
                        text = if (score == stage.assessment.size) {
                            "MashaAllah! Stage mastered."
                        } else {
                            "Review the explanations below and retake anytime."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        stage.assessment.forEachIndexed { qIdx, q ->
            val picked = selections[q.id]
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Q${qIdx + 1}. ${q.question}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    q.options.forEachIndexed { optIdx, option ->
                        val isSelected = picked == optIdx
                        val isRight = optIdx == q.correctIndex
                        val borderCol = when {
                            submitted && isRight -> CoapEmerald
                            submitted && isSelected && !isRight -> CoapError
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                        val bgCol = when {
                            submitted && isRight -> CoapEmerald.copy(alpha = 0.12f)
                            submitted && isSelected && !isRight -> CoapError.copy(alpha = 0.1f)
                            isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else -> Color.Transparent
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !submitted) { selections[q.id] = optIdx }
                                .testTag("quiz_opt_${q.id}_$optIdx"),
                            shape = RoundedCornerShape(12.dp),
                            color = bgCol,
                            border = BorderStroke(1.dp, borderCol),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                if (submitted && isRight) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct", tint = CoapEmerald, modifier = Modifier.size(18.dp))
                                } else if (submitted && isSelected && !isRight) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Incorrect", tint = CoapError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (submitted) {
                        Text(
                            text = q.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (!submitted) {
            Button(
                onClick = {
                    submitted = true
                    onSaveResult(score, stage.assessment.size)
                },
                enabled = selections.size == stage.assessment.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_atawhid_quiz"),
            ) {
                Text(submitLabel)
            }
        } else {
            OutlinedButton(
                onClick = {
                    selections.clear()
                    submitted = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("retake_atawhid_quiz"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(retakeLabel)
            }
        }
    }
}
