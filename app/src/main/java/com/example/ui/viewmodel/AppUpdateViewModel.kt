package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalPreferences
import com.example.data.model.AdminSettingEntity
import com.example.offline.ConnectivityProvider
import com.example.update.ApkDownloadResult
import com.example.update.AppUpdateManifest
import com.example.update.AppUpdateRepository
import com.example.update.AppUpdateWorker
import com.example.update.CompatibilityResult
import com.example.update.InstalledAppVersion
import com.example.update.ManifestFetchResult
import com.example.update.ReleaseHistoryEntry
import com.example.update.UpdatePolicyConfig
import com.example.update.UpdateSecurityVerifier
import com.example.update.UpdateUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

class AppUpdateViewModel(
    private val appContext: Context,
    private val repository: AppUpdateRepository,
    private val preferences: LocalPreferences,
    private val connectivityProvider: ConnectivityProvider,
) : ViewModel() {

    val installedVersion: InstalledAppVersion = UpdateSecurityVerifier.getInstalledVersionInfo(appContext)

    private val _uiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private val _showUpdateDialog = MutableStateFlow(false)
    val showUpdateDialog: StateFlow<Boolean> = _showUpdateDialog.asStateFlow()

    private val _lastCheckedAt = MutableStateFlow(0L)
    val lastCheckedAt: StateFlow<Long> = _lastCheckedAt.asStateFlow()

    private val _cachedManifest = MutableStateFlow<AppUpdateManifest?>(null)
    val cachedManifest: StateFlow<AppUpdateManifest?> = _cachedManifest.asStateFlow()

    private val _policy = MutableStateFlow(UpdatePolicyConfig())
    val policy: StateFlow<UpdatePolicyConfig> = _policy.asStateFlow()

    private var downloadJob: Job? = null
    private var previousOnline: Boolean? = null

    val releaseHistory: List<ReleaseHistoryEntry>
        get() = _cachedManifest.value?.releaseHistory.orEmpty()

    init {
        viewModelScope.launch {
            repository.cleanupObsoleteApks(installedVersion.versionCode)
            val cache = preferences.updatePrefs.first()
            _lastCheckedAt.value = cache.lastCheckedAt
            val customHost = UpdateSecurityVerifier.extractHostIfHttps(_policy.value.effectiveEndpoint)
            if (cache.cachedManifestJson.isNotBlank()) {
                when (val parsed = AppUpdateRepository.parseManifest(cache.cachedManifestJson, customHost)) {
                    is ManifestFetchResult.Success -> {
                        _cachedManifest.value = parsed.manifest
                        applyManifestToState(parsed.manifest, cache.dismissedVersionCode, cache.downloadedApkPath, cache.downloadedVersionCode)
                    }
                    is ManifestFetchResult.Failure -> Unit
                }
            }
        }
    }

    fun updatePolicyFromSettings(settings: List<AdminSettingEntity>) {
        val next = UpdatePolicyConfig.fromSettings(settings)
        val changed = next != _policy.value
        _policy.value = next
        if (changed) {
            AppUpdateWorker.schedulePeriodic(
                context = appContext,
                intervalHours = next.checkIntervalHours,
                wifiOnly = next.wifiOnly,
                enabled = next.enabled,
            )
            // Re-evaluate mandatory flag against cached manifest if admin updated policy
            val cached = _cachedManifest.value
            if (cached != null && cached.versionCode > installedVersion.versionCode) {
                viewModelScope.launch {
                    val cache = preferences.updatePrefs.first()
                    applyManifestToState(cached, cache.dismissedVersionCode, cache.downloadedApkPath, cache.downloadedVersionCode)
                }
            }
        }
    }

    fun onConnectivityChanged(isOnline: Boolean) {
        val wasOffline = previousOnline == false
        previousOnline = isOnline
        if (wasOffline && isOnline && _policy.value.enabled && _policy.value.autoCheckOnStart) {
            checkForUpdates(manual = false)
        }
    }

    fun maybeCheckOnStartup() {
        val activePolicy = _policy.value
        if (!activePolicy.enabled || !activePolicy.autoCheckOnStart) return
        AppUpdateWorker.schedulePeriodic(
            context = appContext,
            intervalHours = activePolicy.checkIntervalHours,
            wifiOnly = activePolicy.wifiOnly,
            enabled = true,
        )
        viewModelScope.launch {
            val cache = preferences.updatePrefs.first()
            val minGapMs = activePolicy.checkIntervalHours.coerceAtLeast(1) * 3_600_000L
            val now = System.currentTimeMillis()
            if (now - cache.lastCheckedAt >= minGapMs) {
                checkForUpdates(manual = false)
            }
        }
    }

    fun openUpdateDialog() {
        _showUpdateDialog.value = true
    }

    fun dismissUpdateDialog() {
        val current = _uiState.value
        val isMandatory = when (current) {
            is UpdateUiState.UpdateAvailable -> current.isMandatory
            is UpdateUiState.Downloading -> current.isMandatory
            is UpdateUiState.Verifying -> current.isMandatory
            is UpdateUiState.ReadyToInstall -> current.isMandatory
            is UpdateUiState.PermissionRequired -> current.isMandatory
            is UpdateUiState.Error -> current.isMandatory
            else -> false
        }
        if (isMandatory) return // Mandatory updates remain visible until installed or policy changes
        _showUpdateDialog.value = false
    }

    fun dismissOptionalBanner(versionCode: Long) {
        viewModelScope.launch {
            preferences.setDismissedUpdateVersionCode(versionCode)
            val current = _uiState.value
            if (current is UpdateUiState.UpdateAvailable && !current.isMandatory && current.manifest.versionCode == versionCode) {
                _uiState.value = current.copy(isDismissed = true)
            }
            _showUpdateDialog.value = false
        }
    }

    fun checkForUpdates(manual: Boolean = false) {
        val activePolicy = _policy.value
        if (!activePolicy.enabled) {
            if (manual) {
                _uiState.value = UpdateUiState.OfflineSkipped("Update checks are currently paused by the administrator.")
                _showUpdateDialog.value = true
            }
            return
        }

        val network = connectivityProvider.refreshNow()
        if (!network.isOnline) {
            if (manual) {
                _uiState.value = UpdateUiState.OfflineSkipped(
                    "You are offline. COAP continues working normally and will check automatically when connected."
                )
                _showUpdateDialog.value = true
            }
            return
        }

        if (_uiState.value is UpdateUiState.Downloading || _uiState.value is UpdateUiState.Verifying) return

        viewModelScope.launch {
            _uiState.value = UpdateUiState.Checking
            when (val result = repository.fetchLatestManifest(activePolicy)) {
                is ManifestFetchResult.Success -> {
                    val now = System.currentTimeMillis()
                    _lastCheckedAt.value = now
                    _cachedManifest.value = result.manifest
                    preferences.saveUpdateManifestCache(result.manifest.toPrettyJson(), now)
                    val cache = preferences.updatePrefs.first()
                    applyManifestToState(result.manifest, cache.dismissedVersionCode, cache.downloadedApkPath, cache.downloadedVersionCode)
                    if (manual || (_uiState.value as? UpdateUiState.UpdateAvailable)?.isMandatory == true) {
                        _showUpdateDialog.value = true
                    }
                }
                is ManifestFetchResult.Failure -> {
                    if (manual) {
                        _uiState.value = UpdateUiState.Error(result.message)
                        _showUpdateDialog.value = true
                    } else {
                        // Silent fallback when offline/not yet published — never block app usage!
                        val now = System.currentTimeMillis()
                        _lastCheckedAt.value = now
                        preferences.saveUpdateLastChecked(now)
                        _uiState.value = UpdateUiState.Idle
                    }
                }
            }
        }
    }

    fun downloadUpdate(manifest: AppUpdateManifest) {
        val network = connectivityProvider.refreshNow()
        val isMandatory = _policy.value.isVersionMandatory(manifest, installedVersion.versionCode)
        if (!network.isOnline) {
            _uiState.value = UpdateUiState.Error(
                message = "No internet connection. Reconnect to download v${manifest.versionName}.",
                manifest = manifest,
                isMandatory = isMandatory,
            )
            return
        }
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.value = UpdateUiState.Downloading(manifest, 0L, manifest.apkSizeBytes, isMandatory)
            val result = repository.downloadAndVerifyApk(
                manifest = manifest,
                policy = _policy.value,
                installed = installedVersion,
                onProgress = { downloaded, total ->
                    _uiState.value = UpdateUiState.Downloading(manifest, downloaded, total, isMandatory)
                },
                onVerifying = {
                    _uiState.value = UpdateUiState.Verifying(manifest, isMandatory)
                },
            )
            when (result) {
                is ApkDownloadResult.Verified -> {
                    preferences.saveDownloadedApkMeta(result.file.absolutePath, manifest.versionCode)
                    val canInstall = UpdateSecurityVerifier.canRequestPackageInstalls(appContext)
                    _uiState.value = if (canInstall) {
                        UpdateUiState.ReadyToInstall(manifest, result.file.absolutePath, result.sha256, isMandatory)
                    } else {
                        UpdateUiState.PermissionRequired(manifest, result.file.absolutePath, result.sha256, isMandatory)
                    }
                }
                is ApkDownloadResult.Incompatible -> {
                    _uiState.value = UpdateUiState.Incompatible(manifest, result.reason)
                }
                is ApkDownloadResult.Failure -> {
                    _uiState.value = UpdateUiState.Error(result.message, manifest, isMandatory)
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        val cached = _cachedManifest.value
        if (cached != null && cached.versionCode > installedVersion.versionCode) {
            val isMandatory = _policy.value.isVersionMandatory(cached, installedVersion.versionCode)
            _uiState.value = UpdateUiState.UpdateAvailable(cached, isMandatory = isMandatory)
        } else {
            _uiState.value = UpdateUiState.Idle
        }
    }

    fun launchInstallerOrRequestPermission(activityContext: Context) {
        val current = _uiState.value
        val (manifest, apkPath, sha256, isMandatory) = when (current) {
            is UpdateUiState.ReadyToInstall -> Quad(current.manifest, current.apkPath, current.verifiedSha256, current.isMandatory)
            is UpdateUiState.PermissionRequired -> Quad(current.manifest, current.apkPath, current.verifiedSha256, current.isMandatory)
            else -> return
        }
        val file = File(apkPath)
        if (!file.exists()) {
            _uiState.value = UpdateUiState.UpdateAvailable(manifest, isMandatory = isMandatory)
            return
        }

        if (!UpdateSecurityVerifier.canRequestPackageInstalls(activityContext)) {
            _uiState.value = UpdateUiState.PermissionRequired(manifest, apkPath, sha256, isMandatory)
            runCatching {
                activityContext.startActivity(UpdateSecurityVerifier.buildInstallPermissionIntent(activityContext))
            }
            return
        }

        // Final integrity & signature gate right before launching Android installer.
        val recheckSha = runCatching { UpdateSecurityVerifier.sha256OfFile(file) }.getOrNull().orEmpty()
        if (!UpdateSecurityVerifier.verifySha256(recheckSha, manifest.sha256)) {
            file.delete()
            _uiState.value = UpdateUiState.Error(
                "APK checksum changed unexpectedly. Re-download required.",
                manifest = manifest,
                isMandatory = isMandatory,
            )
            return
        }
        when (val compat = UpdateSecurityVerifier.checkDownloadedApkCompatibility(activityContext, installedVersion, manifest, file)) {
            is CompatibilityResult.Incompatible -> {
                file.delete()
                _uiState.value = UpdateUiState.Incompatible(manifest, compat.reason)
            }
            CompatibilityResult.Compatible -> {
                runCatching {
                    activityContext.startActivity(UpdateSecurityVerifier.buildApkInstallIntent(activityContext, file))
                }.onFailure { err ->
                    _uiState.value = UpdateUiState.Error(
                        err.localizedMessage ?: "Could not launch the Android package installer.",
                        manifest = manifest,
                        isMandatory = isMandatory,
                    )
                }
            }
        }
    }

    fun recheckInstallPermission() {
        val current = _uiState.value
        if (current is UpdateUiState.PermissionRequired && UpdateSecurityVerifier.canRequestPackageInstalls(appContext)) {
            _uiState.value = UpdateUiState.ReadyToInstall(
                current.manifest,
                current.apkPath,
                current.verifiedSha256,
                current.isMandatory,
            )
        }
    }

    fun clearCachedInstaller() {
        viewModelScope.launch {
            repository.cleanupObsoleteApks(Long.MAX_VALUE)
            preferences.saveDownloadedApkMeta("", 0L)
            val cached = _cachedManifest.value
            if (cached != null && cached.versionCode > installedVersion.versionCode) {
                val isMandatory = _policy.value.isVersionMandatory(cached, installedVersion.versionCode)
                _uiState.value = UpdateUiState.UpdateAvailable(cached, isMandatory = isMandatory)
            } else {
                _uiState.value = UpdateUiState.UpToDate(_lastCheckedAt.value)
            }
        }
    }

    private fun applyManifestToState(
        manifest: AppUpdateManifest,
        dismissedCode: Long,
        downloadedPath: String,
        downloadedCode: Long,
    ) {
        if (manifest.versionCode <= installedVersion.versionCode) {
            _uiState.value = UpdateUiState.UpToDate(_lastCheckedAt.value)
            return
        }
        when (val compat = UpdateSecurityVerifier.checkManifestCompatibility(installedVersion, manifest)) {
            is CompatibilityResult.Incompatible -> {
                _uiState.value = UpdateUiState.Incompatible(manifest, compat.reason)
                return
            }
            CompatibilityResult.Compatible -> Unit
        }
        val isMandatory = _policy.value.isVersionMandatory(manifest, installedVersion.versionCode)
        val file = if (downloadedCode == manifest.versionCode && downloadedPath.isNotBlank()) File(downloadedPath) else null
        if (file != null && file.exists() && file.length() > 0L) {
            val sha = runCatching { UpdateSecurityVerifier.sha256OfFile(file) }.getOrNull().orEmpty()
            if (UpdateSecurityVerifier.verifySha256(sha, manifest.sha256)) {
                _uiState.value = if (UpdateSecurityVerifier.canRequestPackageInstalls(appContext)) {
                    UpdateUiState.ReadyToInstall(manifest, file.absolutePath, sha, isMandatory)
                } else {
                    UpdateUiState.PermissionRequired(manifest, file.absolutePath, sha, isMandatory)
                }
                return
            }
        }
        _uiState.value = UpdateUiState.UpdateAvailable(
            manifest = manifest,
            isMandatory = isMandatory,
            isDismissed = !isMandatory && dismissedCode == manifest.versionCode,
        )
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

    class Factory(
        private val appContext: Context,
        private val repository: AppUpdateRepository,
        private val preferences: LocalPreferences,
        private val connectivityProvider: ConnectivityProvider,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppUpdateViewModel(appContext, repository, preferences, connectivityProvider) as T
        }
    }
}
