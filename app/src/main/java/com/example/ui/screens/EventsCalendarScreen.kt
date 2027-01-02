package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.HadithAndEcosystemCatalog
import com.example.data.model.ReminderEntity
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapTeal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventsCalendarScreen(
    prayerCalcMethod: String,
    timezoneLabel: String,
    reminders: List<ReminderEntity>,
    onSelectPrayerCalcMethod: (String) -> Unit,
    onSelectTimezone: (String) -> Unit,
    onAddReminder: (title: String, timeLabel: String, dayGroup: String, category: String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val i18n = LocalCoapI18n.current
    val existingTitles = remember(reminders) { reminders.map { it.title }.toSet() }
    var feedback by remember { mutableStateOf<String?>(null) }

    val timezones = remember {
        listOf(
            "Africa/Blantyre (CAT, UTC+2)",
            "UTC (Universal)",
            "Asia/Riyadh (AST, UTC+3)",
            "Africa/Nairobi (EAT, UTC+3)",
            "Africa/Lagos (WAT, UTC+1)",
            "Europe/London (GMT/BST)",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = i18n.t("nav.events"),
            subtitle = "Hijri months, seasonal guides & local reminders",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                NoticeBanner(
                    text = "Important: Hijri dates for Ramadan, Eid, and Hajj may vary by 1–2 days from calculated estimates. Always confirm with official local moon-sighting announcements and your masjid timetable.",
                    isWarning = true,
                )
            }

            if (feedback != null) {
                item {
                    NoticeBanner(text = feedback.orEmpty())
                }
            }

            // Prayer Calculation & Timezone Settings
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = CoapTeal)
                            Text("Prayer Calculation & Timezone Info", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "Method: $prayerCalcMethod · Always cross-check with your local masjid timetable.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HadithAndEcosystemCatalog.prayerCalcMethods.forEach { method ->
                                FilterChip(
                                    selected = prayerCalcMethod == method,
                                    onClick = { onSelectPrayerCalcMethod(method) },
                                    label = { Text(method) },
                                )
                            }
                        }
                        Text("Local Timezone Display", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            timezones.forEach { tz ->
                                FilterChip(
                                    selected = timezoneLabel == tz,
                                    onClick = { onSelectTimezone(tz) },
                                    label = { Text(tz) },
                                )
                            }
                        }
                    }
                }
            }

            // Hijri 12-Month Reference
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Islamic (Hijri) 12-Month Overview", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HadithAndEcosystemCatalog.hijriMonths.forEach { month ->
                                PillBadge(text = month)
                            }
                        }
                    }
                }
            }

            item {
                Text("Upcoming Events & Study Reminders", style = MaterialTheme.typography.titleMedium)
            }

            items(HadithAndEcosystemCatalog.upcomingEvents, key = { it.id }) { event ->
                val isAdded = event.title in existingTitles
                val isOfficial = event.dateStatus.contains("Official", ignoreCase = true)
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("event_card_${event.id}"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PillBadge(
                                text = event.hijriMonth,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            PillBadge(
                                text = if (isOfficial) "Official Announcement" else "Calculated Estimate",
                                containerColor = if (isOfficial) CoapGold.copy(alpha = 0.2f) else CoapEmerald.copy(alpha = 0.14f),
                                contentColor = if (isOfficial) CoapGold else CoapEmerald,
                            )
                        }
                        Text(event.title, style = MaterialTheme.typography.titleMedium)
                        Text(event.description, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${event.guidanceNote} (Timezone: $timezoneLabel)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (isAdded) {
                            OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Saved in Local Reminders")
                            }
                        } else {
                            Button(
                                onClick = {
                                    onAddReminder(event.title, event.defaultTimeLabel, event.hijriMonth, event.category)
                                    feedback = "Added '${event.title}' to your local reminders."
                                },
                                modifier = Modifier.fillMaxWidth().testTag("event_remind_${event.id}"),
                            ) {
                                Icon(Icons.Rounded.AddAlert, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Local Reminder (${event.defaultTimeLabel})")
                            }
                        }
                    }
                }
            }
        }
    }
}
