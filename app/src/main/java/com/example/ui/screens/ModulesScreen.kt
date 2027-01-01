package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BookmarkEntity
import com.example.data.model.CoapModule
import com.example.data.model.LocalizedStrings
import com.example.data.model.ModulesCatalog
import com.example.ui.components.ArabicScriptText
import com.example.ui.components.CoapAsyncArt
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.components.PillBadge
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapTeal

@Composable
fun ModulesHubScreen(
    strings: LocalizedStrings,
    onOpenModule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val categories = remember {
        listOf("All") + ModulesCatalog.modules.map { it.category }.distinct()
    }
    val filtered = remember(query, selectedCategory) {
        ModulesCatalog.modules.filter { mod ->
            val matchesCat = selectedCategory == "All" || mod.category == selectedCategory
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                mod.title.lowercase().contains(q) ||
                mod.description.lowercase().contains(q) ||
                mod.category.lowercase().contains(q) ||
                mod.sections.any { it.title.lowercase().contains(q) }
            matchesCat && matchesQuery
        }
    }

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
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = strings.allModulesTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Complete official COAP services, education, outreach, and transparency",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(strings.searchPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("modules_search_input"),
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(filtered, key = { it.id }) { mod ->
                ModuleListCard(mod = mod, onClick = { onOpenModule(mod.id) })
            }
        }
    }
}

@Composable
private fun ModuleListCard(mod: CoapModule, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("module_card_${mod.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CoapNavy),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = mod.number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.titleMedium,
                    color = CoapGold,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = mod.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (mod.isDemoData) {
                        PillBadge(
                            text = "DEMO",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                Text(
                    text = mod.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = mod.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text("·", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ArabicScriptText(text = mod.arabicTitle, fontSizeSp = 13f, color = CoapGold)
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ModuleDetailScreen(
    moduleId: String,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: (BookmarkEntity) -> Unit,
    onOpenAtawhid: () -> Unit,
    onAskAi: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val mod = remember(moduleId) { ModulesCatalog.byId(moduleId) ?: ModulesCatalog.modules.first() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = mod.title,
            subtitle = "Module ${mod.number} · ${mod.category}",
            onBack = onBack,
            isBookmarked = isBookmarked,
            onToggleBookmark = {
                onToggleBookmark(
                    BookmarkEntity(
                        id = "module_${mod.id}",
                        type = "module",
                        title = mod.title,
                        subtitle = mod.description,
                        targetId = mod.id,
                    )
                )
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (mod.id == "new_muslim") {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10f)
                            .clip(RoundedCornerShape(20.dp)),
                    ) {
                        CoapAsyncArt(
                            resId = R.drawable.img_new_muslim_welcome,
                            contentDescription = "Welcoming sunlit courtyard archway",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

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
                                text = "MODULE ${mod.number.toString().padStart(2, '0')} · ${mod.category.uppercase()}",
                                containerColor = CoapGold.copy(alpha = 0.25f),
                                contentColor = CoapGold,
                            )
                            ArabicScriptText(text = mod.arabicTitle, color = CoapGold, fontSizeSp = 20f)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = mod.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White,
                        )
                        if (mod.keyHighlights.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(mod.keyHighlights) { tag ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!mod.noticeBanner.isNullOrBlank()) {
                item {
                    NoticeBanner(text = mod.noticeBanner, isWarning = mod.isDemoData || mod.id == "humanitarian" || mod.id == "organisation")
                }
            }

            // Sample Demo Chart exclusively for COAP GRS module (clearly marked DEMO)
            if (mod.id == "grs") {
                item {
                    GrsDemoChartCard()
                }
            }

            items(mod.sections, key = { it.id }) { sec ->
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
                            Text(
                                text = sec.title,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            if (!sec.badge.isNullOrBlank()) {
                                PillBadge(text = sec.badge)
                            }
                        }
                        if (!sec.subtitle.isNullOrBlank()) {
                            Text(
                                text = sec.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (!sec.arabicAccent.isNullOrBlank()) {
                            ArabicScriptText(
                                text = sec.arabicAccent,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSizeSp = 20f,
                            )
                        }
                        sec.body.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (!sec.externalUrl.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { openExternalUrl(context, sec.externalUrl) },
                                modifier = Modifier.testTag("open_url_${sec.id}"),
                            ) {
                                Text("Open Official Link")
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            if (mod.id == "education" || mod.id == "islam" || mod.id == "dawah") {
                item {
                    Button(
                        onClick = onOpenAtawhid,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Explore 7-Stage ATAWHID Programme")
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = {
                        onAskAi("Help me learn more about the '${mod.title}' area of COAP (${mod.description}).")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ask COAP AI About ${mod.shortTitle}")
                }
            }
        }
    }
}

@Composable
private fun GrsDemoChartCard() {
    val sampleBars = listOf(
        Triple("Da’wah", 0.72f, CoapTeal),
        Triple("Classes", 0.88f, CoapEmerald),
        Triple("Media", 0.54f, CoapGold),
        Triple("Youth", 0.65f, CoapNavy),
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Illustrative Activity Chart", style = MaterialTheme.typography.titleMedium)
                PillBadge(text = "DEMO PREVIEW")
            }
            Text(
                text = "Bars below represent layout placeholders only — NOT real COAP activity counts or live metrics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                sampleBars.forEach { (label, frac, col) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height((90 * frac).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(col),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
