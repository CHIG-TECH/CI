package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExerciseType
import com.example.data.model.LanguageLesson
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTeal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguageLessonRunner(
    lesson: LanguageLesson,
    onSpeak: (String, String) -> String?,
    onExit: () -> Unit,
    onFinished: (score: Int, total: Int) -> Unit,
) {
    var index by remember(lesson.id) { mutableIntStateOf(0) }
    var score by remember(lesson.id) { mutableIntStateOf(0) }
    var showSummary by remember(lesson.id) { mutableStateOf(false) }

    var selectedOption by remember(index) { mutableStateOf<String?>(null) }
    var spellingInput by remember(index) { mutableStateOf("") }
    val arrangedWords = remember(index) { mutableStateListOf<String>() }
    var matchLeftSelected by remember(index) { mutableStateOf<String?>(null) }
    val matchedPairs = remember(index) { mutableStateListOf<String>() }

    var checked by remember(index) { mutableStateOf(false) }
    var lastCorrect by remember(index) { mutableStateOf(false) }
    var ttsNote by remember(index) { mutableStateOf<String?>(null) }

    val total = lesson.exercises.size.coerceAtLeast(1)
    val exercise = lesson.exercises.getOrNull(index)

    Scaffold(
        topBar = {
            Surface(color = CoapNavyDeep) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("lesson_exit_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Exit lesson", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.title, color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Question ${minOf(index + 1, total)} of $total", color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                        }
                        PillBadge(text = "+${lesson.xpReward} XP")
                    }
                    LinearProgressIndicator(
                        progress = { if (showSummary) 1f else (index + (if (checked) 1 else 0)).toFloat() / total.toFloat() },
                        color = CoapGold,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).height(6.dp),
                    )
                }
            }
        },
    ) { padding ->
        if (showSummary || exercise == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = CoapGold, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (score * 2 >= total) "Mashallah! Lesson Complete" else "Good Effort — Keep Practicing",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text("Score: $score / $total", style = MaterialTheme.typography.titleMedium, color = CoapTeal)
                Text("Progress, XP, and streaks will be saved offline to your device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { onFinished(score, total) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                    modifier = Modifier.testTag("lesson_done_btn"),
                ) { Text("Save & Return") }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PillBadge(text = exercise.type.label, containerColor = CoapTeal.copy(alpha = 0.14f), contentColor = CoapTeal)
            Text(exercise.prompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            exercise.promptArabic?.let { ar ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ArabicScriptText(text = ar, modifier = Modifier.weight(1f))
                        if (!exercise.speakText.isNullOrBlank()) {
                            IconButton(onClick = { ttsNote = onSpeak(exercise.speakText, exercise.speakLangCode) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen", tint = CoapNavy)
                            }
                        }
                    }
                }
            }
            ttsNote?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = CoapError) }

            when (exercise.type) {
                ExerciseType.SPELLING -> {
                    OutlinedTextField(
                        value = spellingInput,
                        onValueChange = { if (!checked) spellingInput = it },
                        label = { Text("Type your answer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("lesson_spelling_input"),
                    )
                }

                ExerciseType.SENTENCE_ORDER -> {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CoapTeal),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Your sentence:", style = MaterialTheme.typography.labelSmall, color = CoapTeal)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                arrangedWords.forEach { w ->
                                    FilterChip(
                                        selected = true,
                                        onClick = { if (!checked) arrangedWords.remove(w) },
                                        label = { Text(w) },
                                    )
                                }
                                if (arrangedWords.isEmpty()) Text("Tap words below in order", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        exercise.wordBank.forEach { word ->
                            val used = word in arrangedWords
                            FilterChip(
                                selected = false,
                                enabled = !used && !checked,
                                onClick = { arrangedWords.add(word) },
                                label = { Text(word) },
                            )
                        }
                    }
                }

                ExerciseType.WORD_MATCH -> {
                    val rightChoices = remember(exercise.id) { exercise.matchPairs.map { it.answer }.shuffled() }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            exercise.matchPairs.forEach { pair ->
                                val isMatched = pair.prompt in matchedPairs
                                OutlinedButton(
                                    onClick = { if (!isMatched && !checked) matchLeftSelected = pair.prompt },
                                    border = BorderStroke(
                                        if (matchLeftSelected == pair.prompt) 2.dp else 1.dp,
                                        if (isMatched) CoapEmerald else if (matchLeftSelected == pair.prompt) CoapGold else CoapNavy,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(pair.prompt) }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rightChoices.forEach { right ->
                                val owner = exercise.matchPairs.firstOrNull { it.answer == right }
                                val isMatched = owner != null && owner.prompt in matchedPairs
                                OutlinedButton(
                                    onClick = {
                                        if (!checked && !isMatched && matchLeftSelected != null) {
                                            if (owner != null && owner.prompt == matchLeftSelected) {
                                                matchedPairs.add(owner.prompt)
                                                matchLeftSelected = null
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, if (isMatched) CoapEmerald else CoapTeal),
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(right) }
                            }
                        }
                    }
                    Text("Matched: ${matchedPairs.size}/${exercise.matchPairs.size}", style = MaterialTheme.typography.labelSmall, color = CoapTeal)
                }

                else -> {
                    exercise.options.forEach { opt ->
                        val selected = selectedOption == opt
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) CoapNavy.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CoapNavy else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { if (!checked) selectedOption = opt },
                        ) {
                            Text(opt, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                        }
                    }
                }
            }

            if (checked) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = if (lastCorrect) CoapEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(
                            if (lastCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                            contentDescription = null,
                            tint = if (lastCorrect) CoapEmerald else CoapError,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(if (lastCorrect) "Correct! Well done." else "Review this explanation:", fontWeight = FontWeight.Bold)
                            Text(exercise.explanation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (!checked) {
                val canCheck = when (exercise.type) {
                    ExerciseType.SPELLING -> spellingInput.isNotBlank()
                    ExerciseType.SENTENCE_ORDER -> arrangedWords.size == exercise.expectedOrder.size
                    ExerciseType.WORD_MATCH -> matchedPairs.size == exercise.matchPairs.size
                    else -> selectedOption != null
                }
                Button(
                    onClick = {
                        val isCorrect = when (exercise.type) {
                            ExerciseType.SPELLING -> spellingInput.trim().equals(exercise.correctAnswer.trim(), ignoreCase = true)
                            ExerciseType.SENTENCE_ORDER -> arrangedWords.toList() == exercise.expectedOrder
                            ExerciseType.WORD_MATCH -> matchedPairs.size == exercise.matchPairs.size
                            else -> selectedOption == exercise.correctAnswer
                        }
                        lastCorrect = isCorrect
                        if (isCorrect) score += 1
                        checked = true
                    },
                    enabled = canCheck,
                    colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                    modifier = Modifier.fillMaxWidth().testTag("lesson_check_btn"),
                ) { Text("Check Answer") }
            } else {
                Button(
                    onClick = {
                        if (index + 1 >= total) showSummary = true else index += 1
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoapTeal),
                    modifier = Modifier.fillMaxWidth().testTag("lesson_next_btn"),
                ) {
                    Spacer(Modifier.width(4.dp))
                    Text(if (index + 1 >= total) "View Results" else "Next Question")
                }
            }
        }
    }
}
