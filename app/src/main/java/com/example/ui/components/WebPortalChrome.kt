package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.AtawhidCurriculum
import com.example.data.model.CoapIdentity
import com.example.data.model.LocalizedStrings
import com.example.data.model.ModulesCatalog
import com.example.data.model.NetworkStatus
import com.example.i18n.I18nState
import com.example.i18n.LocalCoapI18n
import com.example.ui.navigation.CoapTab
import com.example.ui.theme.CoapEmerald
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapGoldBright
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep

@Composable
fun PortalTopHeader(
    strings: LocalizedStrings,
    currentLanguage: AppLanguage,
    i18nState: I18nState = I18nState(activeCode = currentLanguage.code),
    isDarkTheme: Boolean,
    networkStatus: NetworkStatus,
    showMenuButton: Boolean,
    selectedTab: CoapTab,
    showWideNavLinks: Boolean,
    onMenuClick: () -> Unit,
    onSelectTab: (CoapTab) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectLanguageCode: (String) -> Unit = { onSelectLanguage(AppLanguage.fromCode(it)) },
    onToggleTheme: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var langExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showMenuButton) {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.testTag("portal_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = "Open portal menu",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectTab(CoapTab.HOME) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoapBrandEmblem(modifier = Modifier.size(38.dp))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "COAP",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Text(
                            text = "DA’AWATUL-RUSUL",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoapGold,
                            maxLines = 1,
                        )
                    }
                }

                if (showWideNavLinks) {
                    Spacer(Modifier.width(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TopNavLink(strings.navHome, selectedTab == CoapTab.HOME) { onSelectTab(CoapTab.HOME) }
                        TopNavLink(strings.navAtawhid, selectedTab == CoapTab.ATAWHID) { onSelectTab(CoapTab.ATAWHID) }
                        TopNavLink(strings.navAi, selectedTab == CoapTab.AI) { onSelectTab(CoapTab.AI) }
                        TopNavLink(strings.navModules, selectedTab == CoapTab.MODULES) { onSelectTab(CoapTab.MODULES) }
                        TopNavLink(strings.navTools, selectedTab == CoapTab.TOOLS) { onSelectTab(CoapTab.TOOLS) }
                    }
                }

                Spacer(Modifier.weight(1f))

                // Compact live Online/Offline status pill (tappable -> Download Centre & Sync)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenDownloads)
                        .padding(end = 6.dp)
                        .testTag("portal_network_status_pill"),
                    color = if (networkStatus.isOnline) {
                        CoapEmerald.copy(alpha = 0.14f)
                    } else {
                        CoapGold.copy(alpha = 0.2f)
                    },
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (networkStatus.isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = if (networkStatus.isOnline) strings.onlineLabel else strings.offlineLabel,
                            tint = if (networkStatus.isOnline) CoapEmerald else CoapGold,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (networkStatus.isOnline) strings.onlineLabel else strings.offlineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (networkStatus.isOnline) CoapEmerald else CoapGold,
                            maxLines = 1,
                        )
                    }
                }

                Box {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { langExpanded = true }
                            .testTag("portal_lang_button"),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = "Language",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = i18nState.activeCode.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = langExpanded,
                        onDismissRequest = { langExpanded = false },
                    ) {
                        i18nState.languages.forEach { lang ->
                            val selected = i18nState.activeCode.equals(lang.code, ignoreCase = true)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (lang.isRtl) "${lang.nativeName} (${lang.displayName}) · RTL"
                                        else "${lang.nativeName} (${lang.displayName})",
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    langExpanded = false
                                    onSelectLanguageCode(lang.code)
                                },
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.testTag("portal_theme_toggle"),
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                        tint = if (isDarkTheme) CoapGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onOpenSearch,
                    modifier = Modifier.testTag("portal_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (showWideNavLinks) {
                    IconButton(onClick = onOpenBookmarks) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = strings.bookmarksTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settingsTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun TopNavLink(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun PortalSidebarContent(
    strings: LocalizedStrings,
    selectedTab: CoapTab,
    bookmarkCount: Int,
    onSelectTab: (CoapTab) -> Unit,
    onOpenStage: (Int) -> Unit,
    onOpenModule: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenDuaQuran: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdminPanel: () -> Unit = {},
    onOpenHadith: () -> Unit = {},
    onOpenEvents: () -> Unit = {},
    onOpenCommunity: (Int) -> Unit = {},
    onOpenPrivacyTerms: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val scroll = rememberScrollState()
    val i18n = LocalCoapI18n.current

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(CoapNavyDeep)
            .verticalScroll(scroll)
            .padding(vertical = 16.dp),
    ) {
        // Brand Crest Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CoapBrandEmblem(modifier = Modifier.size(46.dp))
            Column {
                Text(
                    text = "COAP PORTAL",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = CoapIdentity.MOTTO,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoapGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        Spacer(Modifier.height(12.dp))

        SidebarSectionLabel("PORTAL")
        SidebarItem(strings.navHome, Icons.Rounded.Home, selectedTab == CoapTab.HOME) { onSelectTab(CoapTab.HOME) }
        SidebarItem(strings.navAtawhid, Icons.Rounded.Star, selectedTab == CoapTab.ATAWHID) { onSelectTab(CoapTab.ATAWHID) }
        SidebarItem(strings.navAi, Icons.Rounded.AutoAwesome, selectedTab == CoapTab.AI) { onSelectTab(CoapTab.AI) }
        SidebarItem(strings.navModules, Icons.Rounded.GridView, selectedTab == CoapTab.MODULES) { onSelectTab(CoapTab.MODULES) }
        SidebarItem(strings.navTools, Icons.Rounded.Build, selectedTab == CoapTab.TOOLS) { onSelectTab(CoapTab.TOOLS) }
        SidebarItem(strings.downloadCentreTitle, Icons.Rounded.Download, false, onOpenDownloads)
        SidebarItem(strings.duaQuranTitle, Icons.Rounded.MenuBook, false, onOpenDuaQuran)
        SidebarItem(i18n.t("nav.hadith"), Icons.Rounded.MenuBook, false, onOpenHadith)
        SidebarItem(i18n.t("nav.events"), Icons.Rounded.Star, false, onOpenEvents)
        SidebarItem(i18n.t("nav.new_muslim"), Icons.Rounded.Shield, false) { onOpenCommunity(0) }
        SidebarItem(i18n.t("nav.community"), Icons.Rounded.Home, false) { onOpenCommunity(1) }
        SidebarItem(i18n.t("nav.library"), Icons.Rounded.GridView, false) { onOpenCommunity(2) }

        Spacer(Modifier.height(14.dp))
        SidebarSectionLabel("ATAW-HID 7 STAGES")
        AtawhidCurriculum.stages.forEach { stage ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenStage(stage.number) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CoapGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stage.letter,
                        style = MaterialTheme.typography.labelMedium,
                        color = CoapGoldBright,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "${stage.number}. ${stage.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        SidebarSectionLabel("ALL 13 MODULES")
        ModulesCatalog.modules.forEach { mod ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenModule(mod.id) }
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = mod.number.toString().padStart(2, '0'),
                    style = MaterialTheme.typography.labelSmall,
                    color = CoapGoldBright.copy(alpha = 0.8f),
                )
                Text(
                    text = mod.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (mod.isDemoData) {
                    Text(
                        text = "DEMO",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoapGoldBright,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
        Spacer(Modifier.height(8.dp))

        SidebarItem("${strings.bookmarksTitle} ($bookmarkCount)", Icons.Rounded.Bookmark, false, onOpenBookmarks)
        SidebarItem(strings.settingsTitle, Icons.Rounded.Settings, false, onOpenSettings)
        SidebarItem(i18n.t("nav.privacy_terms"), Icons.Rounded.Shield, false, onOpenPrivacyTerms)
        SidebarItem(i18n.t("nav.login"), Icons.Rounded.Shield, false, onOpenAdminPanel)

        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            shape = RoundedCornerShape(12.dp),
            color = CoapNavy,
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = CoapIdentity.HEADQUARTERS,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoapGoldBright,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Emerging initiative preparing for formal registration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun SidebarSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.5f),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
private fun SidebarItem(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) CoapGold.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) CoapGoldBright else Color.White.copy(alpha = 0.75f),
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) Color.White else Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
