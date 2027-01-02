package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.LocalizedStrings
import com.example.ui.components.CoapAsyncArt
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.theme.AmiriArabicFont
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTeal
import com.example.ui.viewmodel.AiChatUiStatus
import com.example.ui.viewmodel.AiErrorKind
import com.example.ui.viewmodel.CoapAiState

@Composable
fun AiAssistantScreen(
    aiState: CoapAiState,
    strings: LocalizedStrings,
    isOnline: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSendPrompt: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onOpenAtawhid: () -> Unit,
    onOpenDuaQuran: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    var safetyExpanded by rememberSaveable { mutableStateOf(true) }
    val listState = rememberLazyListState()

    val isBusy = aiState.status is AiChatUiStatus.Loading || aiState.status is AiChatUiStatus.Streaming

    LaunchedEffect(aiState.messages.size, aiState.messages.lastOrNull()?.text?.length) {
        if (aiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(aiState.messages.size - 1)
        }
    }

    val starterPrompts: List<String> = remember(aiState.selectedLanguage) {
        when (aiState.selectedLanguage) {
            AppLanguage.ENGLISH -> listOf(
                "Explain Tawheed simply for a beginner",
                "Walk me through the 7 ATAW-HID stages",
                "How do I share Islam respectfully?",
                "Guide me through COAP modules for new Muslims",
            )
            AppLanguage.CHICHEWA -> listOf(
                "Fotokozani za Tawheed mophweka kwa woyamba",
                "Ndiuzeni magawo 7 a ATAW-HID",
                "Tingagawane bwanji za Chisilamu mwaulemu?",
                "Ndi magulu ati omwe amathandiza Musilamu watsopano?",
            )
            AppLanguage.ARABIC -> listOf(
                "اشرح مفهوم التوحيد بأسلوب مبسط للمبتدئين",
                "ما هي مراحل برنامج ATAW-HID السبع؟",
                "كيف نقدم الدعوة بالحكمة والموعظة الحسنة؟",
                "ما هي الأقسام المناسبة للمسلمين الجدد في التطبيق؟",
            )
            AppLanguage.FRENCH -> listOf(
                "Expliquez le Tawheed simplement pour un débutant",
                "Présentez les 7 étapes d’ATAW-HID",
                "Comment partager l’Islam avec sagesse et respect ?",
                "Quels modules COAP aident les nouveaux musulmans ?",
            )
            AppLanguage.PORTUGUESE -> listOf(
                "Explique o Tawheed de forma simples para iniciantes",
                "Quais são as 7 etapas do programa ATAW-HID?",
                "Como partilhar o Islão com respeito e sabedoria?",
                "Quais módulos COAP ajudam novos muçulmanos?",
            )
            AppLanguage.SWAHILI -> listOf(
                "Eleza Tawheed kwa urahisi kwa anayeanza",
                "Nieleze hatua 7 za programu ya ATAW-HID",
                "Tunawezaje kushiriki Uislamu kwa hekima?",
                "Ni sehemu zipi za COAP zinafaa kwa Waislamu wapya?",
            )
            AppLanguage.HAUSA -> listOf(
                "Bayyana Tawheed a sauƙaƙe ga mafari",
                "Menene matakai 7 na shirin ATAW-HID?",
                "Ta yaya za mu isar da Musulunci cikin hikima?",
                "Waɗanne ɓangarori na COAP suka dace da sabbin Musulmai?",
            )
            AppLanguage.URDU -> listOf(
                "ابتدائی افراد کے لیے توحید کو آسان الفاظ میں بیان کریں",
                "ATAW-HID پروگرام کے 7 مراحل کیا ہیں؟",
                "حکمت اور احترام کے ساتھ دعوت کیسے دی جائے؟",
                "نومسلموں کے لیے COAP کے کون سے ماڈیولز مفید ہیں؟",
            )
            AppLanguage.INDONESIAN -> listOf(
                "Jelaskan Tauhid secara sederhana bagi pemula",
                "Apa saja 7 tahap program ATAW-HID?",
                "Bagaimana menyampaikan Islam dengan bijaksana?",
                "Modul COAP mana yang cocok untuk mualaf?",
            )
            AppLanguage.TURKISH -> listOf(
                "Yeni başlayanlar için Tevhid’i basitçe açıklayın",
                "ATAW-HID programının 7 aşaması nelerdir?",
                "İslam’ı hikmet ve saygıyla nasıl paylaşırız?",
                "Yeni Müslümanlar için hangi COAP modülleri uygundur?",
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // Header Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(CoapNavy, CoapTeal))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CoapGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.aiTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.aiSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (aiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChat,
                            modifier = Modifier.testTag("ai_clear_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = strings.aiClear,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Multi-language selector chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(AppLanguage.entries) { lang ->
                        FilterChip(
                            selected = aiState.selectedLanguage == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.nativeName) },
                            modifier = Modifier.testTag("ai_lang_${lang.code}"),
                        )
                    }
                }
            }
        }

        // Strict Religious Safety Boundary Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { safetyExpanded = !safetyExpanded },
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = CoapGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.aiSafetyTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (safetyExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle safety notice",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
                AnimatedVisibility(visible = safetyExpanded) {
                    Text(
                        text = strings.aiSafetyBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }

        // Strict Offline Boundary (never pretends an AI response was generated offline)
        if (!isOnline) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                NoticeBanner(
                    text = "${strings.aiOfflineTitle} — ${strings.aiOfflineBody}",
                    isWarning = true,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenAtawhid,
                            label = { Text("${strings.aiLocalGuideBadge}: ATAW-HID") },
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenDuaQuran,
                            label = { Text(strings.duaQuranTitle) },
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenDownloads,
                            label = { Text(strings.downloadCentreTitle) },
                        )
                    }
                }
            }
        }

        // Chat / Welcome Content
        if (aiState.messages.isEmpty()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(CoapNavyDeep),
                    ) {
                        CoapAsyncArt(
                            resId = R.drawable.img_ai_assistant_art,
                            contentDescription = "Open manuscript beside brass lantern representing Islamic study",
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, CoapNavyDeep.copy(alpha = 0.85f))
                                    )
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = "COAP AI — Islamic Learning Assistant",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "Ask about Islam, ATAW-HID, terminology, or Da’wah preparation in any supported language.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Try a learning prompt",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                items(starterPrompts) { prompt ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !isBusy) { onSendPrompt(prompt) }
                            .testTag("ai_starter_prompt"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(aiState.messages, key = { it.id }) { msg ->
                    AiChatBubble(
                        message = msg,
                        aiBadgeText = strings.aiGeneratedBadge,
                        onCopy = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("COAP AI", msg.text))
                            Toast.makeText(context, "Copied response", Toast.LENGTH_SHORT).show()
                        },
                    )
                }

                if (aiState.status is AiChatUiStatus.Loading) {
                    item(key = "loading_indicator") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 6.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Preparing a careful response...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Transparent Error Banner (no fake responses)
        if (aiState.status is AiChatUiStatus.Error) {
            val err = aiState.status
            val errorTitle = when (err.kind) {
                AiErrorKind.OFFLINE -> strings.aiOfflineTitle
                AiErrorKind.FIREBASE_NOT_INITIALIZED -> "COAP AI Not Configured"
                AiErrorKind.APP_CHECK -> "Cloud Verification Required"
                AiErrorKind.TIMEOUT -> "Request Timed Out"
                AiErrorKind.QUOTA -> "Service Temporarily Busy"
                AiErrorKind.EMPTY_RESPONSE -> "Empty Response"
                AiErrorKind.GENERIC -> "COAP AI Unavailable"
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("ai_error_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                shape = RoundedCornerShape(14.dp),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = errorTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Text(
                                text = err.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                    if (err.kind == AiErrorKind.FIREBASE_NOT_INITIALIZED || err.kind == AiErrorKind.OFFLINE) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenAtawhid,
                                    label = { Text("ATAW-HID") },
                                    modifier = Modifier.testTag("ai_error_open_atawhid"),
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenDuaQuran,
                                    label = { Text(strings.duaQuranTitle) },
                                    modifier = Modifier.testTag("ai_error_open_quran"),
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = onDismissError,
                            modifier = Modifier.testTag("ai_dismiss_error_button"),
                        ) { Text("Dismiss") }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = onRetry,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("ai_retry_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.aiRetry)
                        }
                    }
                }
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text(strings.aiInputHint) },
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isBusy) {
                                onSendPrompt(inputText)
                                inputText = ""
                            }
                        }
                    ),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_input_field"),
                )
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !isBusy) {
                            onSendPrompt(inputText)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank() && !isBusy,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputText.isNotBlank() && !isBusy) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                        .testTag("ai_send_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = strings.aiSend,
                        tint = if (inputText.isNotBlank() && !isBusy) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun AiChatBubble(
    message: ChatMessage,
    aiBadgeText: String,
    onCopy: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp,
            ),
            color = if (message.isUser) CoapNavy else MaterialTheme.colorScheme.surface,
            border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!message.isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PillBadge(
                            text = aiBadgeText,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        if (!message.isStreaming) {
                            IconButton(
                                onClick = onCopy,
                                modifier = Modifier.testTag("ai_copy_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy response",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = message.text,
                    style = if (message.language == AppLanguage.ARABIC) {
                        MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriArabicFont)
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (message.isUser) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}
