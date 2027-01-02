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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.data.model.AppLanguage
import com.example.data.model.DownloadStatus
import com.example.data.model.SyncStatus
import com.example.data.model.ThemeMode
import com.example.data.model.stringsFromI18n
import com.example.data.repository.CoapRepository
import com.example.i18n.I18nSettingKeys
import com.example.i18n.LocalCoapI18n
import com.example.offline.AndroidNetworkMonitor
import com.example.offline.DownloadStorageManager
import com.example.ui.components.CoapLaunchSplash
import com.example.ui.components.PortalSidebarContent
import com.example.ui.components.PortalTopHeader
import com.example.ui.navigation.CoapOverlayScreen
import com.example.ui.navigation.CoapTab
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AtawhidScreen
import com.example.ui.screens.AtawhidStageDetailScreen
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.DuaQuranOfflineScreen
import com.example.ui.screens.EventsCalendarScreen
import com.example.ui.screens.HadithCentreScreen
import com.example.ui.screens.CommunitySupportScreen
import com.example.ui.screens.LegalPrivacyScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LanguageLearningScreen
import com.example.ui.screens.ModuleDetailScreen
import com.example.ui.screens.ModulesHubScreen
import com.example.ui.screens.OfflineReaderScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.data.repository.AdminRepository
import com.example.ui.screens.ToolsScreen
import com.example.ui.screens.admin.AdminControlPanelScreen
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.theme.CoapTheme
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.example.ui.components.AppUpdateDialog
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.AppUpdateViewModel
import com.example.ui.viewmodel.CoapAiViewModel
import com.example.ui.viewmodel.CoapMainViewModel
import com.example.ui.viewmodel.LanguageLearningViewModel
import com.example.update.AppUpdateRepository
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val openUpdateFromNotification = intent?.getBooleanExtra("open_update_dialog", false) == true

        setContent {
            CoapSuperAppRoot(openUpdateOnLaunch = openUpdateFromNotification)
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
private fun CoapSuperAppRoot(openUpdateOnLaunch: Boolean = false) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val networkMonitor = remember(appContext) { AndroidNetworkMonitor(appContext) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }

    val storageManager = remember(appContext) { DownloadStorageManager(appContext) }
    val db = remember(appContext) { CoapDatabase.getInstance(appContext) }
    val repository = remember(appContext) {
        CoapRepository(
            dao = db.coapDao(),
            preferences = LocalPreferences(appContext),
            storageManager = storageManager,
            appContext = appContext,
        )
    }
    val adminRepository = remember(appContext) {
        AdminRepository(dao = db.coapDao(), storageManager = storageManager)
    }

    val mainViewModel: CoapMainViewModel = viewModel(
        factory = CoapMainViewModel.Factory(repository, networkMonitor)
    )
    val aiViewModel: CoapAiViewModel = viewModel(
        factory = CoapAiViewModel.Factory(appContext, repository, networkMonitor)
    )
    val adminViewModel: AdminViewModel = viewModel(
        factory = AdminViewModel.Factory(adminRepository, repository)
    )
    val languageLearningViewModel: LanguageLearningViewModel = viewModel(
        factory = LanguageLearningViewModel.Factory(appContext, db.coapDao(), networkMonitor)
    )
    val updatePreferences = remember(appContext) { LocalPreferences(appContext) }
    val appUpdateViewModel: AppUpdateViewModel = viewModel(
        factory = AppUpdateViewModel.Factory(
            appContext = appContext,
            repository = AppUpdateRepository(appContext),
            preferences = updatePreferences,
            connectivityProvider = networkMonitor,
        )
    )

    val prefs by mainViewModel.preferences.collectAsStateWithLifecycle()
    val adminSession by adminViewModel.session.collectAsStateWithLifecycle()
    val adminHasSuper by adminViewModel.hasSuperAdmin.collectAsStateWithLifecycle()
    val adminStats by adminViewModel.dashboardStats.collectAsStateWithLifecycle()
    val adminContent by adminViewModel.content.collectAsStateWithLifecycle()
    val adminUsers by adminViewModel.users.collectAsStateWithLifecycle()
    val adminSettings by adminViewModel.settings.collectAsStateWithLifecycle()
    val adminConfig by adminViewModel.appConfig.collectAsStateWithLifecycle()
    val adminAnnouncements by adminViewModel.publishedAnnouncements.collectAsStateWithLifecycle()
    val adminAuditLogs by adminViewModel.auditLogs.collectAsStateWithLifecycle()
    val adminFeedback by adminViewModel.feedback.collectAsStateWithLifecycle()
    val adminRecoveryCode by adminViewModel.oneTimeRecoveryCode.collectAsStateWithLifecycle()
    val adminExportedJson by adminViewModel.exportedBackupJson.collectAsStateWithLifecycle()
    val syncPrefs by mainViewModel.offlineSyncPrefs.collectAsStateWithLifecycle()
    val networkStatus by mainViewModel.networkStatus.collectAsStateWithLifecycle()
    val bookmarks by mainViewModel.bookmarks.collectAsStateWithLifecycle()
    val notes by mainViewModel.notes.collectAsStateWithLifecycle()
    val stageProgress by mainViewModel.stageProgress.collectAsStateWithLifecycle()
    val reminders by mainViewModel.reminders.collectAsStateWithLifecycle()
    val quranProgress by mainViewModel.quranProgress.collectAsStateWithLifecycle()
    val studyTasks by mainViewModel.studyTasks.collectAsStateWithLifecycle()
    val downloads by mainViewModel.downloads.collectAsStateWithLifecycle()
    val syncQueue by mainViewModel.syncQueue.collectAsStateWithLifecycle()
    val storageSummary by mainViewModel.storageSummary.collectAsStateWithLifecycle()
    val selectedTab by mainViewModel.selectedTab.collectAsStateWithLifecycle()
    val overlayStack by mainViewModel.overlayStack.collectAsStateWithLifecycle()
    val aiState by aiViewModel.state.collectAsStateWithLifecycle()
    val updateUiState by appUpdateViewModel.uiState.collectAsStateWithLifecycle()
    val showUpdateDialog by appUpdateViewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val updateLastCheckedAt by appUpdateViewModel.lastCheckedAt.collectAsStateWithLifecycle()
    val updateCachedManifest by appUpdateViewModel.cachedManifest.collectAsStateWithLifecycle()
    val updatePolicy by appUpdateViewModel.policy.collectAsStateWithLifecycle()

    LaunchedEffect(prefs.language) {
        aiViewModel.setLanguage(prefs.language)
    }
    LaunchedEffect(adminSettings) {
        appUpdateViewModel.updatePolicyFromSettings(adminSettings)
    }
    LaunchedEffect(Unit) {
        appUpdateViewModel.maybeCheckOnStartup()
        if (openUpdateOnLaunch) {
            appUpdateViewModel.openUpdateDialog()
        }
    }
    LaunchedEffect(networkStatus.isOnline) {
        appUpdateViewModel.onConnectivityChanged(networkStatus.isOnline)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        appUpdateViewModel.recheckInstallPermission()
    }

    val downloadedCount = remember(downloads) { downloads.count { it.status == DownloadStatus.COMPLETED } }
    val pendingQueueCount = remember(syncQueue) {
        syncQueue.count { it.status == SyncStatus.PENDING || it.status == SyncStatus.FAILED }
    }

    val darkTheme = when (prefs.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val i18nState = remember(prefs.languageCode, adminSettings) {
        I18nSettingKeys.buildState(prefs.languageCode, adminSettings)
    }
    val strings = remember(i18nState) { stringsFromI18n(i18nState) }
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

    var showOpeningSplash by rememberSaveable { mutableStateOf(true) }

    CompositionLocalProvider(LocalCoapI18n provides i18nState) {
    CoapTheme(
        darkTheme = darkTheme,
        isRtl = i18nState.isRtl,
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
                                i18nState = i18nState,
                                isDarkTheme = darkTheme,
                                networkStatus = networkStatus,
                                showMenuButton = !isWidePortal,
                                selectedTab = selectedTab,
                                showWideNavLinks = isWidePortal,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onSelectTab = { mainViewModel.selectTab(it) },
                                onSelectLanguage = {
                                    mainViewModel.setLanguage(it)
                                    aiViewModel.setLanguage(it)
                                },
                                onSelectLanguageCode = { code ->
                                    mainViewModel.setLanguageCode(code)
                                    aiViewModel.setLanguage(AppLanguage.fromCode(code))
                                },
                                onToggleTheme = toggleThemeQuick,
                                onOpenSearch = { mainViewModel.openOverlay(CoapOverlayScreen.Search) },
                                onOpenDownloads = { mainViewModel.openOverlay(CoapOverlayScreen.Downloads) },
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
                                    onOpenDownloads = {
                                        mainViewModel.openOverlay(CoapOverlayScreen.Downloads)
                                    },
                                    onOpenDuaQuran = {
                                        mainViewModel.openOverlay(CoapOverlayScreen.DuaQuran)
                                    },
                                    onOpenBookmarks = { mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks) },
                                    onOpenSettings = { mainViewModel.openOverlay(CoapOverlayScreen.Settings) },
                                    onOpenAdminPanel = { mainViewModel.openOverlay(CoapOverlayScreen.AdminPanel) },
                                    onOpenHadith = { mainViewModel.openOverlay(CoapOverlayScreen.HadithCentre) },
                                    onOpenEvents = { mainViewModel.openOverlay(CoapOverlayScreen.EventsCalendar) },
                                    onOpenCommunity = { tab -> mainViewModel.openOverlay(CoapOverlayScreen.CommunityHub(tab)) },
                                    onOpenPrivacyTerms = { mainViewModel.openOverlay(CoapOverlayScreen.PrivacyTerms) },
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
                                                    storageSummary = storageSummary,
                                                    syncPrefs = syncPrefs,
                                                    pendingQueueCount = pendingQueueCount,
                                                    i18nState = i18nState,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onSelectLanguage = { mainViewModel.setLanguage(it) },
                                                    onSelectLanguageCode = { code ->
                                                        mainViewModel.setLanguageCode(code)
                                                        aiViewModel.setLanguage(AppLanguage.fromCode(code))
                                                    },
                                                    onSelectTheme = { mainViewModel.setThemeMode(it) },
                                                    onFontScaleChange = { mainViewModel.setFontScale(it) },
                                                    onToggleNotifications = { mainViewModel.setNotificationsEnabled(it) },
                                                    onToggleWifiOnly = { mainViewModel.setWifiOnlyDownloads(it) },
                                                    onOpenDownloads = { mainViewModel.openOverlay(CoapOverlayScreen.Downloads) },
                                                    onSyncNow = { mainViewModel.triggerSyncNow() },
                                                    onOpenAdminPanel = { mainViewModel.openOverlay(CoapOverlayScreen.AdminPanel) },
                                                    onOpenPrivacyTerms = { mainViewModel.openOverlay(CoapOverlayScreen.PrivacyTerms) },
                                                    installedVersion = appUpdateViewModel.installedVersion,
                                                    updateUiState = updateUiState,
                                                    updateLastCheckedAt = updateLastCheckedAt,
                                                    onCheckUpdatesNow = { appUpdateViewModel.checkForUpdates(manual = true) },
                                                    onOpenUpdateDetails = { appUpdateViewModel.openUpdateDialog() },
                                                    onClearCachedApk = { appUpdateViewModel.clearCachedInstaller() },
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
                                                    downloads = downloads,
                                                    notes = notes,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onOpenStage = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.AtawhidStageDetail(it))
                                                    },
                                                    onOpenModule = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(it))
                                                    },
                                                    onOpenDuaQuran = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.DuaQuran)
                                                    },
                                                    onOpenDownloadReader = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.OfflineReader(it))
                                                    },
                                                )
                                            }

                                            CoapOverlayScreen.Downloads -> {
                                                DownloadsScreen(
                                                    strings = strings,
                                                    downloads = downloads,
                                                    storageSummary = storageSummary,
                                                    networkStatus = networkStatus,
                                                    syncPrefs = syncPrefs,
                                                    pendingQueueCount = pendingQueueCount,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onDownload = { mainViewModel.downloadResource(it) },
                                                    onPause = { mainViewModel.pauseDownload(it) },
                                                    onCancel = { mainViewModel.cancelDownload(it) },
                                                    onDelete = { mainViewModel.deleteDownload(it) },
                                                    onOpenReader = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.OfflineReader(it))
                                                    },
                                                    onCleanTempFiles = { mainViewModel.cleanTempFiles() },
                                                    onSyncNow = { mainViewModel.triggerSyncNow() },
                                                    onToggleWifiOnly = { mainViewModel.setWifiOnlyDownloads(it) },
                                                )
                                            }

                                            CoapOverlayScreen.DuaQuran -> {
                                                DuaQuranOfflineScreen(
                                                    strings = strings,
                                                    quranProgress = quranProgress,
                                                    bookmarks = bookmarks,
                                                    arabicFontScale = prefs.arabicFontScale,
                                                    readingTheme = prefs.quranReadingTheme,
                                                    onArabicFontScaleChange = { mainViewModel.setArabicFontScale(it) },
                                                    onReadingThemeChange = { mainViewModel.setQuranReadingTheme(it) },
                                                    onToggleSurahCompleted = { mainViewModel.toggleSurahCompleted(it) },
                                                    onToggleBookmark = { mainViewModel.toggleBookmark(it) },
                                                    onBack = { mainViewModel.popOverlay() },
                                                )
                                            }

                                            CoapOverlayScreen.HadithCentre -> {
                                                HadithCentreScreen(
                                                    bookmarks = bookmarks,
                                                    arabicFontScale = prefs.arabicFontScale,
                                                    onToggleBookmark = { mainViewModel.toggleBookmark(it) },
                                                    onBack = { mainViewModel.popOverlay() },
                                                )
                                            }

                                            CoapOverlayScreen.EventsCalendar -> {
                                                EventsCalendarScreen(
                                                    prayerCalcMethod = prefs.prayerCalcMethod,
                                                    timezoneLabel = prefs.timezoneLabel,
                                                    reminders = reminders,
                                                    onSelectPrayerCalcMethod = { mainViewModel.setPrayerCalcMethod(it) },
                                                    onSelectTimezone = { mainViewModel.setTimezoneLabel(it) },
                                                    onAddReminder = { t, tm, dg, c -> mainViewModel.addReminder(t, tm, dg, c) },
                                                    onBack = { mainViewModel.popOverlay() },
                                                )
                                            }

                                            is CoapOverlayScreen.CommunityHub -> {
                                                CommunitySupportScreen(
                                                    initialTab = topOverlay.initialTab,
                                                    onOpenModule = { mainViewModel.openOverlay(CoapOverlayScreen.ModuleDetail(it)) },
                                                    onOpenDownloads = { mainViewModel.openOverlay(CoapOverlayScreen.Downloads) },
                                                    onOpenDuaQuran = { mainViewModel.openOverlay(CoapOverlayScreen.DuaQuran) },
                                                    onOpenHadith = { mainViewModel.openOverlay(CoapOverlayScreen.HadithCentre) },
                                                    onBack = { mainViewModel.popOverlay() },
                                                )
                                            }

                                            CoapOverlayScreen.PrivacyTerms -> {
                                                LegalPrivacyScreen(
                                                    onBack = { mainViewModel.popOverlay() },
                                                )
                                            }

                                            CoapOverlayScreen.LanguageLearning -> {
                                                val lProfile by languageLearningViewModel.profile.collectAsStateWithLifecycle()
                                                val lProgress by languageLearningViewModel.progressList.collectAsStateWithLifecycle()
                                                val lGlossary by languageLearningViewModel.glossary.collectAsStateWithLifecycle()
                                                val lPacks by languageLearningViewModel.languagePacks.collectAsStateWithLifecycle()
                                                val lTutor by languageLearningViewModel.tutorState.collectAsStateWithLifecycle()
                                                val lPackMsg by languageLearningViewModel.packMessage.collectAsStateWithLifecycle()
                                                LanguageLearningScreen(
                                                    i18nState = i18nState,
                                                    isOnline = networkStatus.isOnline,
                                                    profile = lProfile,
                                                    progressList = lProgress,
                                                    glossary = lGlossary,
                                                    packs = lPacks,
                                                    tutorState = lTutor,
                                                    packMessage = lPackMsg,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onSelectAppLanguage = { code ->
                                                        mainViewModel.setLanguageCode(code)
                                                        aiViewModel.setLanguage(AppLanguage.fromCode(code))
                                                    },
                                                    onCompleteLesson = { lesson, score, total ->
                                                        languageLearningViewModel.recordLessonCompletion(lesson, score, total)
                                                    },
                                                    onUpdateGoal = { prog, lvl, xp ->
                                                        languageLearningViewModel.updateLearningPreferences(prog, lvl, xp)
                                                    },
                                                    onDownloadPack = { langDef, overrides ->
                                                        languageLearningViewModel.downloadLanguagePack(langDef, overrides)
                                                    },
                                                    onClearPackMessage = { languageLearningViewModel.clearPackMessage() },
                                                    onAskTutor = { q, uiLang, learnTitle ->
                                                        languageLearningViewModel.askAiTutor(q, uiLang, learnTitle)
                                                    },
                                                    onRetryTutor = { uiLang, learnTitle ->
                                                        languageLearningViewModel.retryTutor(uiLang, learnTitle)
                                                    },
                                                    onClearTutor = { languageLearningViewModel.clearTutorChat() },
                                                )
                                            }

                                            is CoapOverlayScreen.OfflineReader -> {
                                                val item = downloads.firstOrNull { it.id == topOverlay.downloadId }
                                                OfflineReaderScreen(
                                                    download = item,
                                                    onBack = { mainViewModel.popOverlay() },
                                                    readText = { path -> mainViewModel.readOfflineResourceText(path) },
                                                )
                                            }

                                            CoapOverlayScreen.AdminPanel -> {
                                                AdminControlPanelScreen(
                                                    adminViewModel = adminViewModel,
                                                    session = adminSession,
                                                    hasSuperAdmin = adminHasSuper,
                                                    stats = adminStats,
                                                    content = adminContent,
                                                    users = adminUsers,
                                                    settings = adminSettings,
                                                    auditLogs = adminAuditLogs,
                                                    networkStatus = networkStatus,
                                                    storageSummary = storageSummary,
                                                    feedback = adminFeedback,
                                                    recoveryCode = adminRecoveryCode,
                                                    exportedBackupJson = adminExportedJson,
                                                    i18nState = i18nState,
                                                    installedVersion = appUpdateViewModel.installedVersion,
                                                    onCheckUpdatesNow = { appUpdateViewModel.checkForUpdates(manual = true) },
                                                    onBack = { mainViewModel.popOverlay() },
                                                    onOpenAtawhid = {
                                                        mainViewModel.popOverlay()
                                                        mainViewModel.selectTab(CoapTab.ATAWHID)
                                                    },
                                                    onOpenDownloads = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.Downloads)
                                                    },
                                                    onOpenBookmarks = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks)
                                                    },
                                                    onOpenDuaQuran = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.DuaQuran)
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
                                                    networkStatus = networkStatus,
                                                    downloadedCount = downloadedCount,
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
                                                    onOpenDownloads = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.Downloads)
                                                    },
                                                    onOpenDuaQuran = {
                                                        mainViewModel.openOverlay(CoapOverlayScreen.DuaQuran)
                                                    },
                                                    onOpenSearch = { mainViewModel.openOverlay(CoapOverlayScreen.Search) },
                                                    onOpenBookmarks = { mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks) },
                                                    onOpenSettings = { mainViewModel.openOverlay(CoapOverlayScreen.Settings) },
                                                    publishedAnnouncements = adminAnnouncements,
                                                    adminConfig = adminConfig,
                                                    onOpenHadith = { mainViewModel.openOverlay(CoapOverlayScreen.HadithCentre) },
                                                    onOpenEvents = { mainViewModel.openOverlay(CoapOverlayScreen.EventsCalendar) },
                                                    onOpenCommunity = { tab -> mainViewModel.openOverlay(CoapOverlayScreen.CommunityHub(tab)) },
                                                    onOpenLanguageLearning = { mainViewModel.openOverlay(CoapOverlayScreen.LanguageLearning) },
                                                    showDailyVerse = prefs.showDailyVerse,
                                                    showDailyHadith = prefs.showDailyHadith,
                                                    showPrayerNotice = prefs.showPrayerNotice,
                                                    showEventsWidget = prefs.showEventsWidget,
                                                    prayerCalcMethod = prefs.prayerCalcMethod,
                                                    timezoneLabel = prefs.timezoneLabel,
                                                    onUpdateDashboardPrefs = { v, h, p, e ->
                                                        mainViewModel.setDashboardWidgetVisibility(v, h, p, e)
                                                    },
                                                    updateUiState = updateUiState,
                                                    updatePolicy = updatePolicy,
                                                    installedVersion = appUpdateViewModel.installedVersion,
                                                    onOpenUpdateDialog = { appUpdateViewModel.openUpdateDialog() },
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
                                                    isOnline = networkStatus.isOnline,
                                                    onSelectLanguage = {
                                                        aiViewModel.setLanguage(it)
                                                        mainViewModel.setLanguage(it)
                                                    },
                                                    onSendPrompt = { aiViewModel.sendPrompt(it) },
                                                    onRetry = { aiViewModel.retryLastFailedPrompt() },
                                                    onClearChat = { aiViewModel.clearChat() },
                                                    onDismissError = { aiViewModel.dismissError() },
                                                    onOpenAtawhid = { mainViewModel.selectTab(CoapTab.ATAWHID) },
                                                    onOpenDuaQuran = { mainViewModel.openOverlay(CoapOverlayScreen.DuaQuran) },
                                                    onOpenDownloads = { mainViewModel.openOverlay(CoapOverlayScreen.Downloads) },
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
                                onOpenDownloads = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.Downloads)
                                },
                                onOpenDuaQuran = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.DuaQuran)
                                },
                                onOpenBookmarks = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.Bookmarks)
                                },
                                onOpenSettings = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.Settings)
                                },
                                onOpenAdminPanel = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.AdminPanel)
                                },
                                onOpenHadith = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.HadithCentre)
                                },
                                onOpenEvents = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.EventsCalendar)
                                },
                                onOpenCommunity = { tab ->
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.CommunityHub(tab))
                                },
                                onOpenPrivacyTerms = {
                                    scope.launch { drawerState.close() }
                                    mainViewModel.openOverlay(CoapOverlayScreen.PrivacyTerms)
                                },
                            )
                        }
                    },
                ) {
                    portalContent()
                }
            }

            CoapLaunchSplash(
                visible = showOpeningSplash,
                darkTheme = darkTheme,
                onDismiss = { showOpeningSplash = false },
            )

            if (showUpdateDialog) {
                AppUpdateDialog(
                    uiState = updateUiState,
                    installedVersion = appUpdateViewModel.installedVersion,
                    policy = updatePolicy,
                    cachedManifest = updateCachedManifest,
                    onCheckNow = { appUpdateViewModel.checkForUpdates(manual = true) },
                    onDownload = { manifest -> appUpdateViewModel.downloadUpdate(manifest) },
                    onCancelDownload = { appUpdateViewModel.cancelDownload() },
                    onInstallOrRequestPermission = { appUpdateViewModel.launchInstallerOrRequestPermission(context) },
                    onRecheckPermission = { appUpdateViewModel.recheckInstallPermission() },
                    onDismissOptional = { versionCode -> appUpdateViewModel.dismissOptionalBanner(versionCode) },
                    onClose = { appUpdateViewModel.dismissUpdateDialog() },
                )
            }
        }
    }
    }
}
