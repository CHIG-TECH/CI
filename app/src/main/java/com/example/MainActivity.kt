package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.local.CoapDatabase
import com.example.data.local.LocalPreferences
import com.example.data.model.ThemeMode
import com.example.data.model.stringsFor
import com.example.data.repository.CoapRepository
import com.example.ui.components.PortalSidebarContent
import com.example.ui.components.PortalTopHeader
import com.example.ui.navigation.CoapOverlayScreen
import com.example.ui.navigation.CoapTab
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AtawhidScreen
import com.example.ui.screens.AtawhidStageDetailScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ModuleDetailScreen
import com.example.ui.screens.ModulesHubScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTheme
import com.example.ui.viewmodel.CoapAiViewModel
import com.example.ui.viewmodel.CoapMainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            CoapSuperAppRoot()
        }
    }
}

private data class NavItem(
    val tab: CoapTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
private fun CoapSuperAppRoot() {
    val context = LocalContext.current
    val repository = remember(context) {
        val db = CoapDatabase.getInstance(context)
        CoapRepository(db.coapDao(), LocalPreferences(context))
    }

    val mainViewModel: CoapMainViewModel = viewModel(factory = CoapMainViewModel.Factory(repository))
    val aiViewModel: CoapAiViewModel = viewModel()

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val bookmarks by mainViewModel.bookmarks.collectAsStateWithLifecycle()
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()
    val stageProgress by mainViewModel.stageProgress.collectAsStateWithLifecycle()
    val reminders by mainViewModel.reminders.collectAsStateWithLifecycle()
    val quranProgress by mainViewModel.quranProgress.collectAsStateWithLifecycle()
    val studyTasks by mainViewModel.studyTasks.collectAsStateWithLifecycle()
    val selectedTab by mainViewModel.selectedTab.collectAsStateWithLifecycle()
    val overlayStack by mainViewModel.overlayStack.collectAsStateWithLifecycle()
    val aiState by aiViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(prefs.language) {
        aiViewModel.setLanguage(prefs.language)
    }

    val darkTheme = when (prefs.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val strings = remember(prefs.language) { stringsFor(prefs.language) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val navItems = remember(strings) {
        listOf(
            NavItem(CoapTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
            NavItem(CoapTab.ATAWHID, strings.navAtawhid, Icons.Rounded.Star, Icons.Outlined.StarOutline, "nav_atawhid"),
            NavItem(CoapTab.AI, strings.navAi, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
            NavItem(CoapTab.MODULES, strings.navModules, Icons.Rounded.GridView, Icons.Outlined.GridView, "nav_modules"),
            NavItem(CoapTab.TOOLS, strings.navTools, Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
        )
    }

    val askAiAndNavigate: (String) -> Unit = { prompt ->
        aiViewModel.setLanguage(prefs.language)
        mainViewModel.selectTab(CoapTab.AI)
        aiViewModel.sendPrompt(prompt)
    }

    val toggleThemeQuick: () -> Unit = {
        mainViewModel.setThemeMode(if (darkTheme) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    CoapTheme(
        darkTheme = darkTheme,
        isRtl = prefs.language.isRtl,
        fontScale = prefs.fontScale,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWidePortal = maxWidth >= 700.dp
            val topOverlay = overlayStack.lastOrNull()

            val portalContent: @Composable () -> Unit = {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!isWidePortal && topOverlay == null) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                            ) {
                                navItems.forEach { item ->
                                    val selected = selectedTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { mainViewModel.selectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        modifier = Modifier.testTag(item.testTag),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (topOverlay == null) {
                            PortalTopHeader(
                                strings = strings,
                                currentLanguage = prefs.language,
                                isDarkTheme = darkTheme,
                                showMenuButton = !isWidePortal,
                                selectedTab = selectedTab,
                                showWideNavLinks = isWidePortal,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onSelectTab = { mainViewModel.selectTab(it) },
                                onSelectLanguage = {
                                    mainViewModel.setLanguage(it)
                                    aiViewModel.setLanguage(it)
                                },
                                onToggleTheme = toggleThemeQuick,
                                onOpenSearch = { mainViewModel.openOverlay(CoapOverlayScreen.Search) },
                                onOpenBookmarks = { mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks) },
                                onOpenSettings = { mainViewModel.openOverlay(CoapOverlayScreen.Settings) },
                            )
                        }

                        Row(modifier = Modifier.weight(1f).fillMaxSize()) {
                            if (isWidePortal) {
                                PortalSidebarContent(
                                    strings = strings,
                                    selectedTab = selectedTab,
                                    bookmarkCount = bookmarks.size,
                                    onSelectTab = { mainViewModel.selectTab(it) },
                                    onOpenStage = {
                                        mainViewModel.openOverlay(CoapOverlayScreen.AtawhidStageDetail(it))
                                    },
                                    onOpenModule = {
                                        mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(it))
                                    },
                                    onOpenBookmarks = { mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks) },
                                    onOpenSettings = { mainViewModel.openOverlay(CoapOverlayScreen.Settings) },
                                    modifier = Modifier.width(260.dp).fillMaxHeight(),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 1160.dp),
                                ) {
                                    if (topOverlay != null) {
                                        when (topOverlay) {
                                            is CoapOverlayScreen.AtawhidStageDetail -> {
                                                val prog = stageProgress.firstOrNull { it.stageNumber == topOverlay.stageNumber }
                                                val isSaved = bookmarks.any { it.id == "atawhid_${topOverlay.stageNumber}" }
                                                AtawhidStageDetailScreen(
                                                    stageNumber = topOverlay.stageNumber,
                                                    strings = strings,
                                                    progress = prog,
                                                    isBookmarked = isSaved,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onToggleBookmark = { mainViewModel.toggleBookmark(it) },
                                                    onToggleLesson = { lessonId ->
                                                        mainViewModel.toggleLessonComplete(topOverlay.stageNumber, lessonId)
                                                    },
                                                    onSaveQuiz = { score, total ->
                                                        mainViewModel.saveQuizResult(topOverlay.stageNumber, score, total)
                                                    },
                                                    onSaveReflection = { text ->
                                                        mainViewModel.saveReflection(topOverlay.stageNumber, text)
                                                    },
                                                    onAskAi = askAiAndNavigate,
                                                )
                                            }

                                            is CoapOverlayScreen.ModuleDetail -> {
                                                val isSaved = bookmarks.any { it.id == "module_${topOverlay.moduleId}" }
                                                ModuleDetailScreen(
                                                    moduleId = topOverlay.moduleId,
                                                    isBookmarked = isSaved,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onToggleBookmark = { mainViewModel.toggleBookmark(it) },
                                                    onOpenAtawhid = { mainViewModel.selectTab(CoapTab.ATAWHID) },
                                                    onAskAi = askAiAndNavigate,
                                                )
                                            }

                                            CoapOverlayScreen.Settings -> {
                                                SettingsScreen(
                                                    strings = strings,
                                                    preferences = prefs,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onSelectLanguage = { mainViewModel.setLanguage(it) },
                                                    onSelectTheme = { mainViewModel.setThemeMode(it) },
                                                    onFontScaleChange = { mainViewModel.setFontScale(it) },
                                                    onToggleNotifications = { mainViewModel.setNotificationsEnabled(it) },
                                                    onResetData = { mainViewModel.resetAllData() },
                                                )
                                            }

                                            CoapOverlayScreen.Bookmarks -> {
                                                BookmarksScreen(
                                                    strings = strings,
                                                    bookmarks = bookmarks,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onOpenBookmark = { bm ->
                                                        when (bm.type) {
                                                            "atawhid" -> bm.targetId.toIntOrNull()?.let {
                                                                mainViewModel.openOverlay(CoapOverlayScreen.AtawhidStageDetail(it))
                                                            }
                                                            "module" -> mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(bm.targetId))
                                                        }
                                                    },
                                                    onRemove = { mainViewModel.removeBookmark(it) },
                                                )
                                            }

                                            CoapOverlayScreen.Search -> {
                                                SearchScreen(
                                                    strings = strings,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onOpenStage = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.AtawhidStageDetail(it))
                                                    },
                                                    onOpenModule = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(it))
                                                    },
                                                )
                                            }
                                        }
                                    } else {
                                        Crossfade(targetState = selectedTab, label = "coap_tab_crossfade") { tab ->
                                            when (tab) {
                                                CoapTab.HOME -> HomeScreen(
                                                    strings = strings,
                                                    language = prefs.language,
                                                    stageProgress = stageProgress,
                                                    recentModuleIds = prefs.recentlyVisitedModuleIds,
                                                    bookmarkCount = bookmarks.size,
                                                    onOpenAtawhid = { mainViewModel.selectTab(CoapTab.ATAWHID) },
                                                    onOpenStage = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.AtawhidStageDetail(it))
                                                    },
                                                    onOpenAi = { mainViewModel.selectTab(CoapTab.AI) },
                                                    onOpenModules = { mainViewModel.selectTab(CoapTab.MODULES) },
                                                    onOpenModule = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(it))
                                                    },
                                                    onOpenTools = { mainViewModel.selectTab(CoapTab.TOOLS) },
                                                    onOpenSearch = { mainViewModel.openOverlay(CoapOverlayScreen.Search) },
                                                    onOpenBookmarks = { mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks) },
                                                    onOpenSettings = { mainViewModel.openOverlay(CoapOverlayScreen.Settings) },
                                                )

                                                CoapTab.ATAWHID -> AtawhidScreen(
                                                    strings = strings,
                                                    stageProgress = stageProgress,
                                                    onOpenStage = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.AtawhidStageDetail(it))
                                                    },
                                                    onAskAi = askAiAndNavigate,
                                                )

                                                CoapTab.AI -> AiAssistantScreen(
                                                    aiState = aiState,
                                                    strings = strings,
                                                    onSelectLanguage = {
                                                        aiViewModel.setLanguage(it)
                                                        mainViewModel.setLanguage(it)
                                                    },
                                                    onSendPrompt = { aiViewModel.sendPrompt(it) },
                                                    onClearChat = { aiViewModel.clearChat() },
                                                    onDismissError = { aiViewModel.dismissError() },
                                                )

                                                CoapTab.MODULES -> ModulesHubScreen(
                                                    strings = strings,
                                                    onOpenModule = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(it))
                                                    },
                                                )

                                                CoapTab.TOOLS -> ToolsScreen(
                                                    strings = strings,
                                                    preferences = prefs,
                                                    notes = notes,
                                                    quranProgress = quranProgress,
                                                    studyTasks = studyTasks,
                                                    reminders = reminders,
                                                    onIncrementTasbih = { mainViewModel.incrementTasbih() },
                                                    onResetTasbih = { mainViewModel.resetTasbih() },
                                                    onSetTasbihTarget = { mainViewModel.setTasbihTarget(it) },
                                                    onSelectTasbihPhrase = { mainViewModel.selectTasbihPhrase(it) },
                                                    onSaveNote = { t, c -> mainViewModel.saveNote(t, c) },
                                                    onDeleteNote = { mainViewModel.deleteNote(it) },
                                                    onToggleSurah = { mainViewModel.toggleSurahCompleted(it) },
                                                    onAddStudyTask = { t, d, m -> mainViewModel.addStudyTask(t, d, m) },
                                                    onToggleStudyTask = { mainViewModel.toggleStudyTaskDone(it) },
                                                    onDeleteStudyTask = { mainViewModel.deleteStudyTask(it) },
                                                    onAddReminder = { t, tm, dg, c -> mainViewModel.addReminder(t, tm, dg, c) },
                                                    onToggleReminder = { mainViewModel.toggleReminderDone(it) },
                                                    onDeleteReminder = { mainViewModel.deleteReminder(it) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isWidePortal) {
                portalContent()
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = CoapNavyDeep,
                            modifier = Modifier.width(288.dp),
                        ) {
                            PortalSidebarContent(
                                strings = strings,
                                selectedTab = selectedTab,
                                bookmarkCount = bookmarks.size,
                                onSelectTab = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.selectTab(it)
                                },
                                onOpenStage = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.AtawhidStageDetail(it))
                                },
                                onOpenModule = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(it))
                                },
                                onOpenBookmarks = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks)
                                },
                                onOpenSettings = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.Settings)
                                },
                            )
                        }
                    },
                ) {
                    portalContent()
                }
            }
        }
    }
}
