package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GlossaryStatus
import com.example.data.model.IslamicGlossaryTermEntity
import com.example.data.model.TranslationProviderConfig
import com.example.data.model.TranslationProviderType
import com.example.data.model.TranslationRecordEntity
import com.example.data.model.TranslationStatus
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.NoticeBanner
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapError
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapTeal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslationWorkflowRecordCard(
    record: TranslationRecordEntity,
    canReview: Boolean,
    onUpdateStatus: (TranslationRecordEntity, TranslationStatus) -> Unit,
    onEdit: (TranslationRecordEntity) -> Unit,
) {
    val st = TranslationStatus.fromKey(record.status)
    val badgeColor = when (st) {
        TranslationStatus.APPROVED -> CoapEmerald
        TranslationStatus.AI_TRANSLATED, TranslationStatus.UNDER_REVIEW -> CoapGold
        TranslationStatus.REJECTED -> CoapError
        TranslationStatus.PENDING -> CoapTeal
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(record.translationKey, style = MaterialTheme.typography.labelMedium, color = CoapTeal)
                PillBadge(text = "${st.label} · v${record.version}", containerColor = badgeColor.copy(alpha = 0.16f), contentColor = badgeColor)
            }
            Text("EN: ${record.englishText.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall)
            Text("NY: ${record.chichewaText.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("AR: ${record.arabicText.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "Provider: ${record.provider} · Src: ${record.sourceLanguage.uppercase()}" +
                    if (record.reviewerInfo.isNotBlank()) " · Reviewer: ${record.reviewerInfo}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (canReview) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onEdit(record) }) { Text("Edit") }
                    TextButton(onClick = { onUpdateStatus(record, TranslationStatus.APPROVED) }) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CoapEmerald)
                        Spacer(Modifier.padding(horizontal = 2.dp))
                        Text("Approve & Publish", color = CoapEmerald)
                    }
                    TextButton(onClick = { onUpdateStatus(record, TranslationStatus.REJECTED) }) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CoapError)
                        Spacer(Modifier.padding(horizontal = 2.dp))
                        Text("Reject", color = CoapError)
                    }
                }
            }
        }
    }
}

@Composable
fun GlossaryTermAdminCard(
    term: IslamicGlossaryTermEntity,
    canReview: Boolean,
    onEdit: (IslamicGlossaryTermEntity) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = CoapEmerald)
                    Text("${term.englishTerm} · ${term.chichewaTerm}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                PillBadge(text = term.status, containerColor = CoapEmerald.copy(alpha = 0.14f), contentColor = CoapEmerald)
            }
            ArabicScriptText(text = term.canonicalArabic, modifier = Modifier.fillMaxWidth())
            Text("EN: ${term.englishDefinition}", style = MaterialTheme.typography.bodySmall)
            Text("NY: ${term.chichewaDefinition}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Source: ${term.sourceVerification}", style = MaterialTheme.typography.labelSmall, color = CoapTeal)
            if (canReview) {
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { onEdit(term) }) { Text("Review / Edit") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TranslationProvidersAdminPanel(
    config: TranslationProviderConfig,
    canManage: Boolean,
    onSave: (TranslationProviderConfig) -> Unit,
) {
    var primary by remember(config) { mutableStateOf(config.primaryProvider) }
    var enableMs by remember(config) { mutableStateOf(config.enableMicrosoftTranslator) }
    var enableAi by remember(config) { mutableStateOf(config.enableFirebaseAiAssist) }
    var endpoint by remember(config) { mutableStateOf(config.backendProxyEndpoint) }
    var quotaText by remember(config) { mutableStateOf(config.monthlyCharQuota.toString()) }
    var requireScholar by remember(config) { mutableStateOf(config.requireScholarApprovalForIslamicTerms) }
    var autoDetect by remember(config) { mutableStateOf(config.autoDetectSourceLanguage) }
    var cacheEnabled by remember(config) { mutableStateOf(config.cacheEnabled) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, CoapTeal.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AI Translation Providers & Quotas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            NoticeBanner(
                text = "Security Rule: Paid translation API keys (Google Cloud Translation / Microsoft Translator) must NEVER be hardcoded in the APK. Configure a secure backend proxy URL backed by environment secrets. Basic app usage works offline with zero paid APIs.",
                isWarning = false,
            )
            Text("Primary Provider", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TranslationProviderType.entries.forEach { p ->
                    FilterChip(
                        selected = primary == p,
                        onClick = { if (canManage) primary = p },
                        label = { Text(p.label) },
                    )
                }
            }
            OutlinedTextField(
                value = endpoint,
                onValueChange = { if (canManage) endpoint = it },
                label = { Text("Backend Proxy URL (optional, HTTPS)") },
                placeholder = { Text("https://api.example.org/translate") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("provider_proxy_input"),
            )
            OutlinedTextField(
                value = quotaText,
                onValueChange = { if (canManage) quotaText = it.filter(Char::isDigit) },
                label = { Text("Monthly Character Quota") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Quota used: ${config.usedCharsThisMonth} / ${config.monthlyCharQuota} (${config.quotaPercentUsed}%)", style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(progress = { config.quotaPercentUsed / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp))

            ProviderToggleRow("Enable Microsoft Translator fallback", enableMs, canManage) { enableMs = it }
            ProviderToggleRow("Enable COAP AI Assist (Firebase AI Logic)", enableAi, canManage) { enableAi = it }
            ProviderToggleRow("Require Scholar Approval for Islamic Terms", requireScholar, canManage) { requireScholar = it }
            ProviderToggleRow("Auto-detect Source Language", autoDetect, canManage) { autoDetect = it }
            ProviderToggleRow("Enable Local Translation Cache", cacheEnabled, canManage) { cacheEnabled = it }

            if (canManage) {
                Button(
                    onClick = {
                        onSave(
                            config.copy(
                                primaryProvider = primary,
                                enableMicrosoftTranslator = enableMs,
                                enableFirebaseAiAssist = enableAi,
                                backendProxyEndpoint = endpoint.trim(),
                                monthlyCharQuota = quotaText.toLongOrNull()?.coerceAtLeast(1_000L) ?: 500_000L,
                                requireScholarApprovalForIslamicTerms = requireScholar,
                                autoDetectSourceLanguage = autoDetect,
                                cacheEnabled = cacheEnabled,
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                    modifier = Modifier.fillMaxWidth().testTag("save_provider_config_btn"),
                ) { Text("Save Provider Configuration") }
            }
        }
    }
}

@Composable
private fun ProviderToggleRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
fun LearningReportsAdminCard(
    completedLessons: Int,
    totalXp: Int,
    currentStreak: Int,
    earnedCertificates: Int,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("COAP Language Learning Reports (Live Local Stats)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatChip("Lessons Done", completedLessons.toString())
                StatChip("Total XP", totalXp.toString())
                StatChip("Streak", "${currentStreak}d")
                StatChip("Certificates", earnedCertificates.toString())
            }
            Text(
                "To author new courses, lessons, or exams, open the Content CMS tab and choose 'Courses, Lessons & Exams'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatChip(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CoapNavy)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EditGlossaryTermDialog(
    initial: IslamicGlossaryTermEntity,
    onDismiss: () -> Unit,
    onSave: (IslamicGlossaryTermEntity) -> Unit,
) {
    var enDef by remember(initial) { mutableStateOf(initial.englishDefinition) }
    var nyTerm by remember(initial) { mutableStateOf(initial.chichewaTerm) }
    var nyDef by remember(initial) { mutableStateOf(initial.chichewaDefinition) }
    var arExpl by remember(initial) { mutableStateOf(initial.arabicExplanation) }
    var status by remember(initial) { mutableStateOf(GlossaryStatus.fromKey(initial.status)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Glossary: ${initial.englishTerm}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Protected Arabic: ${initial.canonicalArabic}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = enDef, onValueChange = { enDef = it }, label = { Text("English Definition") }, minLines = 2)
                OutlinedTextField(value = nyTerm, onValueChange = { nyTerm = it }, label = { Text("Chichewa Term") }, singleLine = true)
                OutlinedTextField(value = nyDef, onValueChange = { nyDef = it }, label = { Text("Chichewa Definition") }, minLines = 2)
                OutlinedTextField(value = arExpl, onValueChange = { arExpl = it }, label = { Text("Arabic Explanation") }, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GlossaryStatus.entries.forEach { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.name) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(initial.copy(englishDefinition = enDef, chichewaTerm = nyTerm, chichewaDefinition = nyDef, arabicExplanation = arExpl, status = status.key))
            }) { Text("Save") }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
