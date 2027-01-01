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
}
