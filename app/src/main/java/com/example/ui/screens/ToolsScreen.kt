package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.LocalizedStrings
import com.example.data.model.NoteEntity
import com.example.data.model.QuranProgressEntity
import com.example.data.model.ReminderEntity
import com.example.data.model.StepGuideItem
import com.example.data.model.StudyTaskEntity
import com.example.data.model.ToolsCatalog
import com.example.data.model.UserPreferencesState
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapTeal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ToolSection(val label: String) {
    TASBIH("Tasbih"),
    WUDU("Wudu"),
    SALAH("Salah"),
    QURAN("Qur’an Tracker"),
    ZAKAT("Zakat"),
    QUIZ("Quiz"),
    NOTES("Notes"),
    PLANNER("Planner"),
}

@Composable
fun ToolsScreen(
    strings: LocalizedStrings,
    preferences: UserPreferencesState,
    notes: List<NoteEntity>,
    quranProgress: List<QuranProgressEntity>,
    studyTasks: List<StudyTaskEntity>,
    reminders: List<ReminderEntity>,
    onIncrementTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSetTasbihTarget: (Int) -> Unit,
    onSelectTasbihPhrase: (Int) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onDeleteNote: (Int) -> Unit,
    onToggleSurah: (Int) -> Unit,
    onAddStudyTask: (String, String, Int) -> Unit,
    onToggleStudyTask: (StudyTaskEntity) -> Unit,
    onDeleteStudyTask: (Int) -> Unit,
    onAddReminder: (String, String, String, String) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTool by rememberSaveable { mutableStateOf(ToolSection.TASBIH) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)) {
                Text(
                    text = strings.toolsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Text(
                    text = "Practical companions stored locally on your device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(ToolSection.entries) { sec ->
                        FilterChip(
                            selected = selectedTool == sec,
                            onClick = { selectedTool = sec },
                            label = { Text(sec.label) },
                            modifier = Modifier.testTag("tool_chip_${sec.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (selectedTool) {
                ToolSection.TASBIH -> item {
                    TasbihCard(
                        count = preferences.tasbihCount,
                        target = preferences.tasbihTarget,
                        phraseIndex = preferences.tasbihPhraseIndex,
                        onIncrement = onIncrementTasbih,
                        onReset = onResetTasbih,
                        onSetTarget = onSetTasbihTarget,
                        onSelectPhrase = onSelectTasbihPhrase,
                    )
                }

                ToolSection.WUDU -> {
                    item { NoticeBanner(text = "Beginner guide summarizing common steps of Wudu (ablution). Consult a local teacher for detailed fiqh questions.") }
                    items(ToolsCatalog.wuduSteps, key = { "wudu_${it.step}" }) { GuideStepCard(it) }
                }

                ToolSection.SALAH -> {
                    item { NoticeBanner(text = "Introductory guide to core postures and phrases of Salah. Minor stylistic differences exist among recognized schools of thought.") }
                    items(ToolsCatalog.salahSteps, key = { "salah_${it.step}" }) { GuideStepCard(it) }
                }

                ToolSection.QURAN -> {
                    val doneMap = quranProgress.associateBy { it.surahNumber }
                    val doneCount = ToolsCatalog.starterSurahs.count { doneMap[it.number]?.isCompleted == true }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CoapNavy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Essential Surahs Tracker", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text(
                                    "$doneCount of ${ToolsCatalog.starterSurahs.size} Surahs marked read/memorized locally",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoapGoldBright,
                                )
                            }
                        }
                    }
                    items(ToolsCatalog.starterSurahs, key = { it.number }) { surah ->
                        val isDone = doneMap[surah.number]?.isCompleted == true
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleSurah(surah.number) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isDone) CoapEmerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (isDone) "Completed" else "Not completed",
                                    tint = if (isDone) CoapEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${surah.number}. ${surah.name}", style = MaterialTheme.typography.titleSmall)
                                    Text("${surah.revelationType} · ${surah.ayahs} Ayahs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                ArabicScriptText(text = surah.arabicName, fontSizeSp = 18f, color = CoapGold)
                            }
                        }
                    }
                }

                ToolSection.ZAKAT -> item { ZakatCalculatorCard() }
                ToolSection.QUIZ -> item { GeneralQuizCard() }
                ToolSection.NOTES -> {
                    item {
                        NotesComposerCard(onSave = onSaveNote)
                    }
                    if (notes.isEmpty()) {
                        item { EmptyHintCard("No personal study notes yet. Add one above — saved locally on this device.") }
                    } else {
                        items(notes, key = { it.id }) { note ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium)
                                        Spacer(Modifier.height(4.dp))
                                        Text(note.content, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = CoapError)
                                    }
                                }
                            }
                        }
                    }
                }

                ToolSection.PLANNER -> {
                    item { LocalDateNoticeCard() }
                    item { PlannerComposerCard(onAddTask = onAddStudyTask) }
                    if (studyTasks.isNotEmpty()) {
                        items(studyTasks, key = { "task_${it.id}" }) { task ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleStudyTask(task) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (task.isCompleted) CoapEmerald else MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                                        )
                                        Text("${task.dayLabel} · ${task.minutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteStudyTask(task.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete task", tint = CoapError)
                                    }
                                }
                            }
                        }
                    }
                    item { ReminderComposerCard(onAddReminder = onAddReminder) }
                    if (reminders.isNotEmpty()) {
                        items(reminders, key = { "rem_${it.id}" }) { rem ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleReminder(rem) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (rem.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (rem.isDone) CoapEmerald else CoapGold,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rem.title, style = MaterialTheme.typography.titleSmall)
                                        Text("${rem.dayGroup} · ${rem.timeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = CoapError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TasbihCard(
    count: Int,
    target: Int,
    phraseIndex: Int,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSetTarget: (Int) -> Unit,
    onSelectPhrase: (Int) -> Unit,
) {
    val view = LocalView.current
    val phrases = ToolsCatalog.tasbihPhrases
    val current = phrases[phraseIndex.coerceIn(phrases.indices)]
    val progress = if (target <= 0) 0f else (count % target).toFloat() / target.toFloat()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(phrases.indices.toList()) { idx ->
                FilterChip(
                    selected = phraseIndex == idx,
                    onClick = { onSelectPhrase(idx) },
                    label = { Text(phrases[idx].second.substringBefore(" —")) },
                )
            }
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CoapNavy),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ArabicScriptText(text = current.first, color = CoapGoldBright, fontSizeSp = 30f)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = current.second,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .size(168.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(CoapTeal, Color(0xFF0A3C49))))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onIncrement()
                        }
                        .testTag("tasbih_tap_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.displayLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "TAP TO COUNT",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoapGoldBright,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Cycle ${(count / target) + 1} · ${(count % target)}/$target",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(33, 99, 100).forEach { t ->
                        OutlinedButton(
                            onClick = { onSetTarget(t) },
                            border = BorderStroke(1.dp, if (target == t) CoapGoldBright else Color.White.copy(alpha = 0.35f)),
                        ) {
                            Text("$t", color = if (target == t) CoapGoldBright else Color.White)
                        }
                    }
                    OutlinedButton(
                        onClick = onReset,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        modifier = Modifier.testTag("tasbih_reset_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset tasbih", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Progress ${(progress * 100).toInt()}% of current cycle",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.55f),
                )
            }
        }
    }
}

@Composable
private fun GuideStepCard(item: StepGuideItem) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(CoapNavy),
                contentAlignment = Alignment.Center,
            ) {
                Text("${item.step}", color = CoapGoldBright, style = MaterialTheme.typography.labelLarge)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                if (!item.arabicPhrase.isNullOrBlank()) {
                    ArabicScriptText(text = item.arabicPhrase, color = MaterialTheme.colorScheme.primary, fontSizeSp = 20f)
                }
                if (!item.transliteration.isNullOrBlank()) {
                    Text(item.transliteration, style = MaterialTheme.typography.labelMedium, color = CoapGold)
                }
                Text(item.instruction, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ZakatCalculatorCard() {
    var cashInput by rememberSaveable { mutableStateOf("") }
    var goldValueInput by rememberSaveable { mutableStateOf("") }
    var liabilitiesInput by rememberSaveable { mutableStateOf("") }
    var nisabInput by rememberSaveable { mutableStateOf("8500") }

    val cash = cashInput.toDoubleOrNull() ?: 0.0
    val gold = goldValueInput.toDoubleOrNull() ?: 0.0
    val liabilities = liabilitiesInput.toDoubleOrNull() ?: 0.0
    val nisab = nisabInput.toDoubleOrNull() ?: 0.0
    val netWealth = (cash + gold - liabilities).coerceAtLeast(0.0)
    val qualifies = nisab > 0 && netWealth >= nisab
    val zakatDue = if (qualifies) netWealth * 0.025 else 0.0
    val fmt = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 2 } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NoticeBanner(
            text = "Estimation tool only. Assumes standard 2.5% annual Zakat rate on net qualifying wealth held for one lunar year above your chosen Nisab threshold. Confirm local gold/silver Nisab prices and rulings with a qualified scholar.",
            isWarning = true,
        )
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = cashInput,
                    onValueChange = { cashInput = it },
                    label = { Text("Cash & Bank Savings") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("zakat_cash_input"),
                )
                OutlinedTextField(
                    value = goldValueInput,
                    onValueChange = { goldValueInput = it },
                    label = { Text("Qualifying Gold / Silver / Investments") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = liabilitiesInput,
                    onValueChange = { liabilitiesInput = it },
                    label = { Text("Immediate Eligible Debts") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = nisabInput,
                    onValueChange = { nisabInput = it },
                    label = { Text("Your Local Nisab Value (same currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (qualifies) CoapEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Net Eligible Wealth: ${fmt.format(netWealth)}", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (qualifies) "Estimated Zakat (2.5%): ${fmt.format(zakatDue)}" else "Below entered Nisab threshold — Zakat estimate: 0",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (qualifies) CoapEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeneralQuizCard() {
    val questions = ToolsCatalog.generalQuiz
    val answers = remember { mutableStateMapOf<String, Int>() }
    var submitted by remember { mutableStateOf(false) }
    val score = questions.count { answers[it.id] == it.correctIndex }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (submitted) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CoapNavy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$score / ${questions.size}", style = MaterialTheme.typography.displayMedium, color = CoapGoldBright)
                    Text("Islamic Knowledge Quick Quiz Score", style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
            }
        }
        questions.forEachIndexed { idx, q ->
            val picked = answers[q.id]
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${idx + 1}. ${q.question}", style = MaterialTheme.typography.titleSmall)
                    q.options.forEachIndexed { optIdx, opt ->
                        val isRight = optIdx == q.correctIndex
                        val isPicked = picked == optIdx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = !submitted) { answers[q.id] = optIdx },
                            color = when {
                                submitted && isRight -> CoapEmerald.copy(alpha = 0.14f)
                                submitted && isPicked && !isRight -> CoapError.copy(alpha = 0.12f)
                                isPicked -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else -> Color.Transparent
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    submitted && isRight -> CoapEmerald
                                    submitted && isPicked && !isRight -> CoapError
                                    isPicked -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                        }
                    }
                    if (submitted) {
                        Text(q.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (!submitted) {
            Button(
                onClick = { submitted = true },
                enabled = answers.size == questions.size,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Check Quiz Answers") }
        } else {
            OutlinedButton(
                onClick = {
                    answers.clear()
                    submitted = false
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Retake Quiz") }
        }
    }
}

@Composable
private fun NotesComposerCard(onSave: (String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add Personal Study Note", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("Note title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                placeholder = { Text("Key lesson, reflection, or question...") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    onSave(title, content)
                    title = ""
                    content = ""
                },
                enabled = title.isNotBlank() || content.isNotBlank(),
                modifier = Modifier.align(Alignment.End),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Note")
            }
        }
    }
}

@Composable
private fun LocalDateNoticeCard() {
    val today = remember {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CoapNavy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            PillBadge(text = "LOCAL DEVICE DATE", containerColor = CoapGold.copy(alpha = 0.25f), contentColor = CoapGoldBright)
            Spacer(Modifier.height(6.dp))
            Text(today, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(
                "Note: Islamic (Hijri) dates depend on local moon sighting and regional announcements. Always confirm Ramadan, Eid, and lunar months with your local community.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
            )
        }
    }
}

@Composable
private fun PlannerComposerCard(onAddTask: (String, String, Int) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var day by rememberSaveable { mutableStateOf("Today") }
    var mins by rememberSaveable { mutableIntStateOf(20) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Personal Study Planner", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text("e.g., Complete ATAW-HID Stage 2") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Today", "Tomorrow", "Weekend").forEach { d ->
                    FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d) })
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(10, 20, 45).forEach { m ->
                        FilterChip(selected = mins == m, onClick = { mins = m }, label = { Text("${m}m") })
                    }
                }
                Button(
                    onClick = {
                        onAddTask(title, day, mins)
                        title = ""
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Add") }
            }
        }
    }
}

@Composable
private fun ReminderComposerCard(onAddReminder: (String, String, String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("06:30") }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Local Checklist Reminder", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Morning Qur’an") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    placeholder = { Text("06:30") },
                    singleLine = true,
                    modifier = Modifier.width(96.dp),
                )
            }
            Button(
                onClick = {
                    onAddReminder(title, time, "Daily", "Study")
                    title = ""
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.align(Alignment.End),
            ) { Text("Add Reminder") }
        }
    }
}

@Composable
private fun EmptyHintCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(20.dp),
        )
    }
}
