package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.UserPreferencesState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.coapDataStore by preferencesDataStore(name = "coap_preferences")

data class OfflineSyncPrefs(
    val lastSyncAt: Long = 0L,
    val lastSyncStatus: String = "Local-first ready",
    val wifiOnlyDownloads: Boolean = false,
    val starterPacksInitialized: Boolean = false,
)

data class UpdateCachePrefs(
    val lastCheckedAt: Long = 0L,
    val cachedManifestJson: String = "",
    val dismissedVersionCode: Long = 0L,
    val downloadedApkPath: String = "",
    val downloadedVersionCode: Long = 0L,
)

class LocalPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val TASBIH_COUNT = intPreferencesKey("tasbih_count")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_PHRASE = intPreferencesKey("tasbih_phrase")
        val LOCAL_NOTIFICATIONS = booleanPreferencesKey("local_notifications")
        val RECENT_MODULES = stringPreferencesKey("recent_modules")
        // Offline-first keys (additive, preserves existing keys)
        val LAST_SYNC_AT = longPreferencesKey("last_sync_at")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val STARTER_PACKS_INITIALIZED = booleanPreferencesKey("starter_packs_initialized")
        // Ultimate Edition dashboard & reader personalization keys (additive)
        val SHOW_DAILY_VERSE = booleanPreferencesKey("show_daily_verse")
        val SHOW_DAILY_HADITH = booleanPreferencesKey("show_daily_hadith")
        val SHOW_PRAYER_NOTICE = booleanPreferencesKey("show_prayer_notice")
        val SHOW_EVENTS_WIDGET = booleanPreferencesKey("show_events_widget")
        val ARABIC_FONT_SCALE = floatPreferencesKey("arabic_font_scale")
        val PRAYER_CALC_METHOD = stringPreferencesKey("prayer_calc_method")
        val TIMEZONE_LABEL = stringPreferencesKey("timezone_label")
        val QURAN_READING_THEME = stringPreferencesKey("quran_reading_theme")
        // App Update Management keys (additive, preserves existing keys)
        val UPDATE_LAST_CHECKED_AT = longPreferencesKey("update_last_checked_at")
        val UPDATE_CACHED_MANIFEST = stringPreferencesKey("update_cached_manifest_json")
        val UPDATE_DISMISSED_VERSION = longPreferencesKey("update_dismissed_version_code")
        val UPDATE_DOWNLOADED_APK_PATH = stringPreferencesKey("update_downloaded_apk_path")
        val UPDATE_DOWNLOADED_VERSION = longPreferencesKey("update_downloaded_version_code")
    }

    val preferences: Flow<UserPreferencesState> = context.coapDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code
        val themeKey = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.key
        val recent = prefs[Keys.RECENT_MODULES]
            .orEmpty()
            .split(",")
            .filter { it.isNotBlank() }

        UserPreferencesState(
            language = AppLanguage.fromCode(langCode),
            languageCode = langCode.lowercase(),
            themeMode = ThemeMode.entries.firstOrNull { it.key == themeKey } ?: ThemeMode.SYSTEM,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.3f),
            tasbihCount = prefs[Keys.TASBIH_COUNT] ?: 0,
            tasbihTarget = prefs[Keys.TASBIH_TARGET] ?: 33,
            tasbihPhraseIndex = prefs[Keys.TASBIH_PHRASE] ?: 0,
            localNotificationsEnabled = prefs[Keys.LOCAL_NOTIFICATIONS] ?: true,
            recentlyVisitedModuleIds = recent,
            showDailyVerse = prefs[Keys.SHOW_DAILY_VERSE] ?: true,
            showDailyHadith = prefs[Keys.SHOW_DAILY_HADITH] ?: true,
            showPrayerNotice = prefs[Keys.SHOW_PRAYER_NOTICE] ?: true,
            showEventsWidget = prefs[Keys.SHOW_EVENTS_WIDGET] ?: true,
            arabicFontScale = (prefs[Keys.ARABIC_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.6f),
            prayerCalcMethod = prefs[Keys.PRAYER_CALC_METHOD] ?: "Local Masjid Timetable (Recommended)",
            timezoneLabel = prefs[Keys.TIMEZONE_LABEL] ?: "Africa/Blantyre (CAT, UTC+2)",
            quranReadingTheme = prefs[Keys.QURAN_READING_THEME] ?: "default",
        )
    }

    val offlineSyncPrefs: Flow<OfflineSyncPrefs> = context.coapDataStore.data.map { prefs ->
        OfflineSyncPrefs(
            lastSyncAt = prefs[Keys.LAST_SYNC_AT] ?: 0L,
            lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "Local-first ready",
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
            starterPacksInitialized = prefs[Keys.STARTER_PACKS_INITIALIZED] ?: false,
        )
    }

    val updatePrefs: Flow<UpdateCachePrefs> = context.coapDataStore.data.map { prefs ->
        UpdateCachePrefs(
            lastCheckedAt = prefs[Keys.UPDATE_LAST_CHECKED_AT] ?: 0L,
            cachedManifestJson = prefs[Keys.UPDATE_CACHED_MANIFEST].orEmpty(),
            dismissedVersionCode = prefs[Keys.UPDATE_DISMISSED_VERSION] ?: 0L,
            downloadedApkPath = prefs[Keys.UPDATE_DOWNLOADED_APK_PATH].orEmpty(),
            downloadedVersionCode = prefs[Keys.UPDATE_DOWNLOADED_VERSION] ?: 0L,
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        setLanguageCode(language.code)
    }

    suspend fun setLanguageCode(code: String) {
        val clean = code.trim().lowercase().ifEmpty { AppLanguage.ENGLISH.code }
        context.coapDataStore.edit { it[Keys.LANGUAGE] = clean }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.coapDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setFontScale(scale: Float) {
        context.coapDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.3f) }
    }

    suspend fun setTasbih(count: Int, target: Int, phraseIndex: Int) {
        context.coapDataStore.edit {
            it[Keys.TASBIH_COUNT] = count
            it[Keys.TASBIH_TARGET] = target
            it[Keys.TASBIH_PHRASE] = phraseIndex
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.coapDataStore.edit { it[Keys.LOCAL_NOTIFICATIONS] = enabled }
    }

    suspend fun recordRecentModule(moduleId: String) {
        context.coapDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_MODULES]
                .orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != moduleId }
            val updated = (listOf(moduleId) + current).take(6)
            prefs[Keys.RECENT_MODULES] = updated.joinToString(",")
        }
    }

    suspend fun setLastSync(timestamp: Long, status: String) {
        context.coapDataStore.edit {
            it[Keys.LAST_SYNC_AT] = timestamp
            it[Keys.LAST_SYNC_STATUS] = status
        }
    }

    suspend fun setWifiOnlyDownloads(wifiOnly: Boolean) {
        context.coapDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = wifiOnly }
    }

    suspend fun setStarterPacksInitialized(done: Boolean) {
        context.coapDataStore.edit { it[Keys.STARTER_PACKS_INITIALIZED] = done }
    }

    suspend fun setDashboardWidgetVisibility(
        showDailyVerse: Boolean? = null,
        showDailyHadith: Boolean? = null,
        showPrayerNotice: Boolean? = null,
        showEventsWidget: Boolean? = null,
    ) {
        context.coapDataStore.edit { prefs ->
            showDailyVerse?.let { prefs[Keys.SHOW_DAILY_VERSE] = it }
            showDailyHadith?.let { prefs[Keys.SHOW_DAILY_HADITH] = it }
            showPrayerNotice?.let { prefs[Keys.SHOW_PRAYER_NOTICE] = it }
            showEventsWidget?.let { prefs[Keys.SHOW_EVENTS_WIDGET] = it }
        }
    }

    suspend fun setArabicFontScale(scale: Float) {
        context.coapDataStore.edit { it[Keys.ARABIC_FONT_SCALE] = scale.coerceIn(0.85f, 1.6f) }
    }

    suspend fun setPrayerCalcMethod(method: String) {
        context.coapDataStore.edit { it[Keys.PRAYER_CALC_METHOD] = method }
    }

    suspend fun setTimezoneLabel(label: String) {
        context.coapDataStore.edit { it[Keys.TIMEZONE_LABEL] = label }
    }

    suspend fun setQuranReadingTheme(theme: String) {
        context.coapDataStore.edit { it[Keys.QURAN_READING_THEME] = theme }
    }

    suspend fun saveUpdateManifestCache(json: String, checkedAt: Long) {
        context.coapDataStore.edit {
            it[Keys.UPDATE_CACHED_MANIFEST] = json
            it[Keys.UPDATE_LAST_CHECKED_AT] = checkedAt
        }
    }

    suspend fun saveUpdateLastChecked(checkedAt: Long) {
        context.coapDataStore.edit { it[Keys.UPDATE_LAST_CHECKED_AT] = checkedAt }
    }

    suspend fun setDismissedUpdateVersionCode(versionCode: Long) {
        context.coapDataStore.edit { it[Keys.UPDATE_DISMISSED_VERSION] = versionCode }
    }

    suspend fun saveDownloadedApkMeta(path: String, versionCode: Long) {
        context.coapDataStore.edit {
            it[Keys.UPDATE_DOWNLOADED_APK_PATH] = path
            it[Keys.UPDATE_DOWNLOADED_VERSION] = versionCode
        }
    }

    suspend fun clearAll() {
        context.coapDataStore.edit { it.clear() }
    }
}
