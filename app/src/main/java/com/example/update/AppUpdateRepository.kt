package com.example.update

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

sealed interface ManifestFetchResult {
    data class Success(val manifest: AppUpdateManifest) : ManifestFetchResult
    data class Failure(val message: String) : ManifestFetchResult
}

sealed interface ApkDownloadResult {
    data class Verified(val file: File, val sha256: String) : ApkDownloadResult
    data class Incompatible(val reason: String) : ApkDownloadResult
    data class Failure(val message: String) : ApkDownloadResult
}

/**
 * Fetches official COAP release manifests over HTTPS, streams APK downloads
 * into app-private storage (`files/updates/`), enforces SHA-256 integrity,
 * and confirms package + signing-certificate compatibility before installation.
 */
class AppUpdateRepository(
    private val context: Context,
    private val client: OkHttpClient = defaultHttpClient(),
) {
    val updatesDir: File
        get() = File(context.filesDir, "updates").apply { mkdirs() }

    fun apkFileFor(versionCode: Long): File =
        File(updatesDir, "coap_update_${versionCode}.apk")

    private fun partFileFor(versionCode: Long): File =
        File(updatesDir, "coap_update_${versionCode}.apk.part")

    fun cleanupObsoleteApks(installedVersionCode: Long) {
        runCatching {
            updatesDir.listFiles()?.forEach { file ->
                val code = Regex("coap_update_(\\d+)\\.apk").find(file.name)?.groupValues?.getOrNull(1)?.toLongOrNull()
                if (file.name.endsWith(".part") || (code != null && code <= installedVersionCode)) {
                    file.delete()
                }
            }
        }
    }

    suspend fun fetchLatestManifest(policy: UpdatePolicyConfig): ManifestFetchResult = withContext(Dispatchers.IO) {
        val endpoint = policy.effectiveEndpoint
        val customHost = UpdateSecurityVerifier.extractHostIfHttps(endpoint)
        if (!UpdateSecurityVerifier.isTrustedUpdateUrl(endpoint, customHost)) {
            return@withContext ManifestFetchResult.Failure(
                "Update endpoint must use a valid public HTTPS URL."
            )
        }

        try {
            val request = Request.Builder()
                .url(endpoint)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .header("User-Agent", "COAP-DAWAH-Android-Updater")
                .build()

            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (!UpdateSecurityVerifier.isTrustedUpdateUrl(finalUrl, customHost)) {
                    return@withContext ManifestFetchResult.Failure(
                        "Update server redirected to an untrusted host. Blocked for security."
                    )
                }
                if (response.code == 404) {
                    return@withContext ManifestFetchResult.Failure(
                        "No official release manifest has been published yet at the release endpoint."
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext ManifestFetchResult.Failure(
                        "Could not check updates (HTTP ${response.code})."
                    )
                }
                val body = response.body ?: return@withContext ManifestFetchResult.Failure(
                    "Empty response received from update server."
                )
                val raw = body.string()
                if (raw.length > MAX_MANIFEST_BYTES) {
                    return@withContext ManifestFetchResult.Failure(
                        "Update manifest exceeds maximum safe size."
                    )
                }
                parseManifest(raw, customHost)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ManifestFetchResult.Failure(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach the update server right now."
            )
        }
    }

    suspend fun downloadAndVerifyApk(
        manifest: AppUpdateManifest,
        policy: UpdatePolicyConfig,
        installed: InstalledAppVersion,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        onVerifying: () -> Unit,
    ): ApkDownloadResult = withContext(Dispatchers.IO) {
        val customHost = UpdateSecurityVerifier.extractHostIfHttps(policy.effectiveEndpoint)
        if (!UpdateSecurityVerifier.isTrustedUpdateUrl(manifest.apkUrl, customHost)) {
            return@withContext ApkDownloadResult.Failure(
                "APK download URL is not on an approved HTTPS release host."
            )
        }
        val preCheck = UpdateSecurityVerifier.checkManifestCompatibility(installed, manifest)
        if (preCheck is CompatibilityResult.Incompatible) {
            return@withContext ApkDownloadResult.Incompatible(preCheck.reason)
        }

        val target = apkFileFor(manifest.versionCode)
        val part = partFileFor(manifest.versionCode)

        // Reuse an already-downloaded verified APK if it still passes checksum + compatibility checks.
        if (target.exists() && target.length() > 0L) {
            val existingSha = runCatching { UpdateSecurityVerifier.sha256OfFile(target) }.getOrNull().orEmpty()
            if (UpdateSecurityVerifier.verifySha256(existingSha, manifest.sha256)) {
                val compat = UpdateSecurityVerifier.checkDownloadedApkCompatibility(context, installed, manifest, target)
                if (compat is CompatibilityResult.Compatible) {
                    return@withContext ApkDownloadResult.Verified(target, existingSha)
                }
            }
            target.delete()
        }

        try {
            part.delete()
            val request = Request.Builder()
                .url(manifest.apkUrl)
                .header("User-Agent", "COAP-DAWAH-Android-Updater")
                .build()

            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url.toString()
                if (!UpdateSecurityVerifier.isTrustedUpdateUrl(finalUrl, customHost)) {
                    return@withContext ApkDownloadResult.Failure(
                        "APK download redirected to an untrusted host. Download cancelled."
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext ApkDownloadResult.Failure(
                        "APK download failed (HTTP ${response.code})."
                    )
                }
                val body = response.body ?: return@withContext ApkDownloadResult.Failure(
                    "Empty APK download stream."
                )
                val contentLength = body.contentLength()
                val totalExpected = when {
                    contentLength > 0L -> contentLength
                    manifest.apkSizeBytes > 0L -> manifest.apkSizeBytes
                    else -> 0L
                }
                if (totalExpected > MAX_APK_BYTES) {
                    return@withContext ApkDownloadResult.Failure(
                        "APK file exceeds the maximum permitted download size."
                    )
                }

                var downloaded = 0L
                var lastReport = 0L
                onProgress(0L, totalExpected)

                body.byteStream().use { input ->
                    FileOutputStream(part).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            downloaded += read
                            if (downloaded > MAX_APK_BYTES) {
                                throw IllegalStateException("Downloaded APK exceeded safe size limit.")
                            }
                            output.write(buffer, 0, read)
                            val now = System.currentTimeMillis()
                            if (now - lastReport >= 120L) {
                                lastReport = now
                                onProgress(downloaded, totalExpected)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(downloaded, totalExpected.coerceAtLeast(downloaded))
            }

            onVerifying()

            val actualSha = UpdateSecurityVerifier.sha256OfFile(part)
            if (!UpdateSecurityVerifier.verifySha256(actualSha, manifest.sha256)) {
                part.delete()
                return@withContext ApkDownloadResult.Failure(
                    "SHA-256 verification failed. The downloaded file was removed for your safety."
                )
            }

            if (target.exists()) target.delete()
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }

            when (val compat = UpdateSecurityVerifier.checkDownloadedApkCompatibility(context, installed, manifest, target)) {
                is CompatibilityResult.Incompatible -> {
                    target.delete()
                    ApkDownloadResult.Incompatible(compat.reason)
                }
                CompatibilityResult.Compatible -> ApkDownloadResult.Verified(target, actualSha)
            }
        } catch (e: CancellationException) {
            part.delete()
            throw e
        } catch (e: Exception) {
            part.delete()
            ApkDownloadResult.Failure(
                e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Download interrupted. Your existing app and data remain untouched."
            )
        }
    }

    companion object {
        private const val MAX_MANIFEST_BYTES = 512 * 1024
        private const val MAX_APK_BYTES = 250L * 1024L * 1024L

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(false) // Prevent HTTPS -> HTTP downgrade redirects
            .build()

        fun parseManifest(
            rawJson: String,
            additionalAllowedHost: String? = null,
        ): ManifestFetchResult {
            return runCatching {
                val obj = JSONObject(rawJson)
                val schema = obj.optString("schema", "")
                if (schema != UPDATE_MANIFEST_SCHEMA) {
                    return ManifestFetchResult.Failure("Unsupported update manifest format ('$schema').")
                }
                val packageName = obj.optString("packageName", "").trim()
                if (packageName.isBlank()) {
                    return ManifestFetchResult.Failure("Update manifest is missing packageName.")
                }
                val versionCode = obj.optLong("versionCode", -1L)
                val versionName = obj.optString("versionName", "").trim()
                if (versionCode <= 0L || versionName.isBlank()) {
                    return ManifestFetchResult.Failure("Update manifest contains invalid version metadata.")
                }
                val apkUrl = obj.optString("apkUrl", "").trim()
                if (!UpdateSecurityVerifier.isTrustedUpdateUrl(apkUrl, additionalAllowedHost)) {
                    return ManifestFetchResult.Failure("Manifest APK URL is missing or not on an approved HTTPS host.")
                }
                val sha256 = obj.optString("sha256", "").trim().lowercase()
                if (!UpdateSecurityVerifier.isValidSha256Hex(sha256)) {
                    return ManifestFetchResult.Failure("Manifest is missing a valid SHA-256 checksum.")
                }

                val historyList = mutableListOf<ReleaseHistoryEntry>()
                val histArr = obj.optJSONArray("releaseHistory")
                if (histArr != null) {
                    for (i in 0 until histArr.length().coerceAtMost(20)) {
                        val h = histArr.optJSONObject(i) ?: continue
                        val hCode = h.optLong("versionCode", 0L)
                        val hName = h.optString("versionName", "").trim()
                        if (hCode > 0L && hName.isNotBlank()) {
                            historyList += ReleaseHistoryEntry(
                                versionCode = hCode,
                                versionName = hName,
                                releasedAt = h.optString("releasedAt", "").trim(),
                                releaseNotes = h.optString("releaseNotes", "").trim(),
                                mandatory = h.optBoolean("mandatory", false),
                            )
                        }
                    }
                }

                ManifestFetchResult.Success(
                    AppUpdateManifest(
                        schema = schema,
                        packageName = packageName,
                        versionCode = versionCode,
                        versionName = versionName,
                        minSupportedVersionCode = obj.optLong("minSupportedVersionCode", 1L).coerceAtLeast(1L),
                        minSdk = obj.optInt("minSdk", 24).coerceAtLeast(1),
                        mandatory = obj.optBoolean("mandatory", false),
                        apkUrl = apkUrl,
                        sha256 = sha256,
                        apkSizeBytes = obj.optLong("apkSizeBytes", 0L).coerceAtLeast(0L),
                        signingCertSha256 = obj.optString("signingCertSha256", "").trim().lowercase(),
                        releasedAt = obj.optString("releasedAt", "").trim(),
                        releaseTag = obj.optString("releaseTag", "").trim(),
                        releaseNotes = obj.optString("releaseNotes", "").trim(),
                        announcementTitle = obj.optString("announcementTitle", "").trim(),
                        announcementBody = obj.optString("announcementBody", "").trim(),
                        releaseHistory = historyList,
                    )
                )
            }.getOrElse {
                ManifestFetchResult.Failure("Failed to parse update manifest JSON.")
            }
        }
    }
}
