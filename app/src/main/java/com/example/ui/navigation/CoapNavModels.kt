package com.example.ui.navigation

enum class CoapTab {
    HOME,
    ATAWHID,
    AI,
    MODULES,
    TOOLS,
}

sealed interface CoapOverlayScreen {
    data class AtawhidStageDetail(val stageNumber: Int) : CoapOverlayScreen
    data class ModuleDetail(val moduleId: String) : CoapOverlayScreen
    data object Settings : CoapOverlayScreen
    data object Bookmarks : CoapOverlayScreen
    data object Search : CoapOverlayScreen
    data object Downloads : CoapOverlayScreen
    data object DuaQuran : CoapOverlayScreen
    data class OfflineReader(val downloadId: String) : CoapOverlayScreen
    data object AdminPanel : CoapOverlayScreen
    data object HadithCentre : CoapOverlayScreen
    data object EventsCalendar : CoapOverlayScreen
    data class CommunityHub(val initialTab: Int = 0) : CoapOverlayScreen
    data object PrivacyTerms : CoapOverlayScreen
    data object LanguageLearning : CoapOverlayScreen
}
