package com.example.update

import com.example.data.model.AdminSettingEntity
import org.json.JSONArray
import org.json.JSONObject

const val UPDATE_MANIFEST_SCHEMA = "coap-update-manifest-v1"
const val DEFAULT_UPDATE_ENDPOINT =
    "https://github.com/CHIG-TECH/CI/releases/latest/download/update-manifest.json"
const val EXPECTED_PACKAGE_ID = "com.aistudio.coapdaawah.kzwmra"

/**
 * Trusted HTTPS release hosts permitted for APK manifest & binary downloads.
 * Admins may optionally configure an explicit custom HTTPS endpoint host in settings.
 */
val OFFICIAL_UPDATE_HOSTS: Set<String> = setOf(
    "github.com",
    "objects.githubusercontent.com",
    "github-releases.githubusercontent.com",
    "release-assets.githubusercontent.com",
    "raw.githubusercontent.com",
)

data class InstalledAppVersion(
    val packageName: String,
    val versionCode: Long,
    val versionName: String,
    val signingCertSha256: String,
)

data class ReleaseHistoryEntry(
    val versionCode: Long,
    val versionName: String,
    val releasedAt: String,
    val releaseNotes: String,
    val mandatory: Boolean,
)

data class AppUpdateManifest(
    val schema: String = UPDATE_MANIFEST_SCHEMA,
    val packageName: String = EXPECTED_PACKAGE_ID,
    val versionCode: Long,
    val versionName: String,
    val minSupportedVersionCode: Long = 1L,
    val minSdk: Int = 24,
    val mandatory: Boolean = false,
    val apkUrl: String,
    val sha256: String,
    val apkSizeBytes: Long = 0L,
    val signingCertSha256: String = "",
    val releasedAt: String = "",
    val releaseTag: String = "",
    val releaseNotes: String = "",
    val announcementTitle: String = "",
    val announcementBody: String = "",
    val releaseHistory: List<ReleaseHistoryEntry> = emptyList(),
) {
    fun toPrettyJson(): String {
        val obj = JSONObject().apply {
            put("schema", schema)
            put("packageName", packageName)
            put("versionCode", versionCode)
            put("versionName", versionName)
            put("minSupportedVersionCode", minSupportedVersionCode)
            put("minSdk", minSdk)
            put("mandatory", mandatory)
            put("apkUrl", apkUrl)
            put("sha256", sha256)
            put("apkSizeBytes", apkSizeBytes)
            put("signingCertSha256", signingCertSha256)
            put("releasedAt", releasedAt)
            put("releaseTag", releaseTag)
            put("releaseNotes", releaseNotes)
            put("announcementTitle", announcementTitle)
            put("announcementBody", announcementBody)
            val arr = JSONArray()
            releaseHistory.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("versionCode", item.versionCode)
                        put("versionName", item.versionName)
                        put("releasedAt", item.releasedAt)
                        put("releaseNotes", item.releaseNotes)
                        put("mandatory", item.mandatory)
                    }
                )
            }
            put("releaseHistory", arr)
        }
        return obj.toString(2)
    }
}

data class UpdatePolicyConfig(
    val enabled: Boolean = true,
    val endpointUrl: String = DEFAULT_UPDATE_ENDPOINT,
    val autoCheckOnStart: Boolean = true,
    val checkIntervalHours: Int = 12,
    val wifiOnly: Boolean = false,
    val forceMandatory: Boolean = false,
    val mandatoryMinVersionCode: Long = 1L,
    val announcementTitle: String = "",
    val announcementBody: String = "",
) {
    val effectiveEndpoint: String
        get() = endpointUrl.trim().ifBlank { DEFAULT_UPDATE_ENDPOINT }

    fun isVersionMandatory(manifest: AppUpdateManifest, installedVersionCode: Long): Boolean {
        return manifest.mandatory ||
            forceMandatory ||
            installedVersionCode < manifest.minSupportedVersionCode ||
            installedVersionCode < mandatoryMinVersionCode
    }

    companion object {
        const val KEY_ENABLED = "update.enabled"
        const val KEY_ENDPOINT_URL = "update.endpoint_url"
        const val KEY_AUTO_CHECK = "update.auto_check_on_start"
        const val KEY_INTERVAL_HOURS = "update.check_interval_hours"
        const val KEY_WIFI_ONLY = "update.wifi_only"
        const val KEY_FORCE_MANDATORY = "update.force_mandatory"
        const val KEY_MANDATORY_MIN_VERSION = "update.mandatory_min_version"
        const val KEY_ANNOUNCEMENT_TITLE = "update.announcement_title"
        const val KEY_ANNOUNCEMENT_BODY = "update.announcement_body"

        fun fromSettings(settings: List<AdminSettingEntity>): UpdatePolicyConfig {
            val map = settings.associateBy { it.key }
            return UpdatePolicyConfig(
                enabled = map[KEY_ENABLED]?.value?.equals("false", ignoreCase = true) != true,
                endpointUrl = map[KEY_ENDPOINT_URL]?.value?.trim().orEmpty().ifBlank { DEFAULT_UPDATE_ENDPOINT },
                autoCheckOnStart = map[KEY_AUTO_CHECK]?.value?.equals("false", ignoreCase = true) != true,
                checkIntervalHours = (map[KEY_INTERVAL_HOURS]?.value?.toIntOrNull() ?: 12).coerceIn(1, 168),
                wifiOnly = map[KEY_WIFI_ONLY]?.value.equals("true", ignoreCase = true),
                forceMandatory = map[KEY_FORCE_MANDATORY]?.value.equals("true", ignoreCase = true),
                mandatoryMinVersionCode = (map[KEY_MANDATORY_MIN_VERSION]?.value?.toLongOrNull() ?: 1L).coerceAtLeast(1L),
                announcementTitle = map[KEY_ANNOUNCEMENT_TITLE]?.value?.trim().orEmpty(),
                announcementBody = map[KEY_ANNOUNCEMENT_BODY]?.value?.trim().orEmpty(),
            )
        }
    }
}

sealed interface CompatibilityResult {
    data object Compatible : CompatibilityResult
    data class Incompatible(val reason: String) : CompatibilityResult
}

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class UpToDate(val checkedAtMs: Long) : UpdateUiState
    data class OfflineSkipped(val message: String) : UpdateUiState
    data class UpdateAvailable(
        val manifest: AppUpdateManifest,
        val isMandatory: Boolean,
        val isDismissed: Boolean = false,
    ) : UpdateUiState
    data class Downloading(
        val manifest: AppUpdateManifest,
        val downloadedBytes: Long,
        val totalBytes: Long,
        val isMandatory: Boolean,
    ) : UpdateUiState {
        val progressFraction: Float
            get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }
    data class Verifying(
        val manifest: AppUpdateManifest,
        val isMandatory: Boolean,
    ) : UpdateUiState
    data class ReadyToInstall(
        val manifest: AppUpdateManifest,
        val apkPath: String,
        val verifiedSha256: String,
        val isMandatory: Boolean,
    ) : UpdateUiState
    data class PermissionRequired(
        val manifest: AppUpdateManifest,
        val apkPath: String,
        val verifiedSha256: String,
        val isMandatory: Boolean,
    ) : UpdateUiState
    data class Incompatible(
        val manifest: AppUpdateManifest?,
        val reason: String,
    ) : UpdateUiState
    data class Error(
        val message: String,
        val manifest: AppUpdateManifest? = null,
        val isMandatory: Boolean = false,
    ) : UpdateUiState
}
