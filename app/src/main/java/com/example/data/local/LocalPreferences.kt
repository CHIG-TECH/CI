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
    }

    val preferences: Flow<UserPreferencesState> = context.coapDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code
        val themeKey = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.key
        val recent = prefs[Keys.RECENT_MODULES]
            .orEmpty()
            .split(",")
            .filter { it.isNotBlank() }

        UserPreferencesState(
            language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.ENGLISH,
            themeMode = ThemeMode.entries.firstOrNull { it.key == themeKey } ?: ThemeMode.SYSTEM,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.3f),
            tasbihCount = prefs[Keys.TASBIH_COUNT] ?: 0,
            tasbihTarget = prefs[Keys.TASBIH_TARGET] ?: 33,
            tasbihPhraseIndex = prefs[Keys.TASBIH_PHRASE] ?: 0,
            localNotificationsEnabled = prefs[Keys.LOCAL_NOTIFICATIONS] ?: true,
            recentlyVisitedModuleIds = recent,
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

    suspend fun setLanguage(language: AppLanguage) {
        context.coapDataStore.edit { it[Keys.LANGUAGE] = language.code }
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

    suspend fun clearAll() {
        context.coapDataStore.edit { it.clear() }
    }
}
