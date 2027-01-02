package com.example.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.net.InetAddress
import java.net.URI
import java.security.MessageDigest
import java.util.Locale

/**
 * Security & compatibility verifier for self-hosted COAP Android updates.
 *
 * Guarantees:
 * - Strict HTTPS enforcement & trusted release host validation (blocking loopback/private IPs).
 * - Exact streaming SHA-256 verification with constant-time equality check.
 * - Package ID, versionCode downgrade, minSdk, and signing certificate SHA-256 matching
 *   so existing user data, Room DB, and offline downloads are never endangered.
 */
object UpdateSecurityVerifier {
    private val SHA256_HEX_REGEX = Regex("^[a-fA-F0-9]{64}$")

    fun isValidSha256Hex(raw: String): Boolean = SHA256_HEX_REGEX.matches(raw.trim())

    /**
     * Validates that a manifest or APK URL uses HTTPS, has no embedded credentials,
     * does not point to loopback/private/link-local addresses, and belongs either to
     * official GitHub release hosts or the exact admin-configured HTTPS endpoint host.
     */
    fun isTrustedUpdateUrl(
        rawUrl: String,
        additionalAllowedHost: String? = null,
    ): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return false

        if (isDisallowedHost(host)) return false

        val normalizedExtra = additionalAllowedHost?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotBlank() }
        val hostAllowed = host in OFFICIAL_UPDATE_HOSTS || (normalizedExtra != null && host == normalizedExtra)
        return hostAllowed
    }

    fun extractHostIfHttps(rawUrl: String): String? {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return null
        return if (isDisallowedHost(host)) null else host
    }

    private fun isDisallowedHost(host: String): Boolean {
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true
        // Block literal loopback/private/link-local IPv4/IPv6 ranges without performing DNS lookups.
        val ipv4Match = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$").matchEntire(host)
        if (ipv4Match != null) {
            val octets = ipv4Match.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
            if (octets.size == 4 && octets.all { it in 0..255 }) {
                val (a, b) = octets
                if (a == 127 || a == 10 || a == 0) return true
                if (a == 169 && b == 254) return true
                if (a == 172 && b in 16..31) return true
                if (a == 192 && b == 168) return true
            }
        }
        if (host == "::1" || host == "0:0:0:0:0:0:0:1" || host.startsWith("fe80:") || host.startsWith("fc") || host.startsWith("fd")) {
            return true
        }
        // Extra safety check if host happens to be a bracketed IP literal
        if (host.startsWith("[") && host.endsWith("]")) {
            val inner = host.removeSurrounding("[", "]")
            val addr = runCatching { InetAddress.getByName(inner) }.getOrNull()
            if (addr != null && (addr.isLoopbackAddress || addr.isLinkLocalAddress || addr.isSiteLocalAddress || addr.isAnyLocalAddress)) {
                return true
            }
        }
        return false
    }

    fun sha256OfFile(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun sha256OfBytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifySha256(actualHex: String, expectedHex: String): Boolean {
        val a = actualHex.trim().lowercase(Locale.US)
        val b = expectedHex.trim().lowercase(Locale.US)
        if (!isValidSha256Hex(a) || !isValidSha256Hex(b)) return false
        return MessageDigest.isEqual(a.toByteArray(Charsets.US_ASCII), b.toByteArray(Charsets.US_ASCII))
    }

    fun getInstalledVersionInfo(context: Context): InstalledAppVersion {
        val pm = context.packageManager
        val pkgName = context.packageName
        val info = getPackageInfoCompat(pm, pkgName)
        val versionCode = if (info != null) extractVersionCode(info) else 1L
        val versionName = info?.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
        val certSha = info?.let { extractPrimaryCertSha256(it) }.orEmpty()
        return InstalledAppVersion(
            packageName = pkgName,
            versionCode = versionCode,
            versionName = versionName,
            signingCertSha256 = certSha,
        )
    }

    /**
     * Checks metadata-level compatibility before download (package ID, versionCode, minSdk,
     * and optional manifest signing certificate fingerprint).
     */
    fun checkManifestCompatibility(
        installed: InstalledAppVersion,
        manifest: AppUpdateManifest,
        deviceSdkInt: Int = Build.VERSION.SDK_INT,
    ): CompatibilityResult {
        if (manifest.packageName != installed.packageName) {
            return CompatibilityResult.Incompatible(
                "Package mismatch: update is for '${manifest.packageName}', installed app is '${installed.packageName}'."
            )
        }
        if (manifest.versionCode <= installed.versionCode) {
            return CompatibilityResult.Incompatible(
                "Downgrade blocked: release versionCode ${manifest.versionCode} is not newer than installed ${installed.versionCode}."
            )
        }
        if (deviceSdkInt < manifest.minSdk) {
            return CompatibilityResult.Incompatible(
                "This update requires Android API ${manifest.minSdk}+ (this device runs API $deviceSdkInt)."
            )
        }
        if (manifest.signingCertSha256.isNotBlank() &&
            installed.signingCertSha256.isNotBlank() &&
            !verifySha256(manifest.signingCertSha256, installed.signingCertSha256)
        ) {
            return CompatibilityResult.Incompatible(
                "Signing certificate mismatch detected. This release was signed with a different key and cannot safely update your installed app without losing data."
            )
        }
        return CompatibilityResult.Compatible
    }

    /**
     * Performs deep archive inspection of a downloaded APK before launching Android's installer.
     */
    fun checkDownloadedApkCompatibility(
        context: Context,
        installed: InstalledAppVersion,
        manifest: AppUpdateManifest,
        apkFile: File,
    ): CompatibilityResult {
        if (!apkFile.exists() || apkFile.length() == 0L) {
            return CompatibilityResult.Incompatible("Downloaded APK file is missing or empty.")
        }
        val pm = context.packageManager
        val archiveInfo = getArchiveInfoCompat(pm, apkFile.absolutePath)
            ?: return CompatibilityResult.Incompatible("Downloaded file is not a valid Android APK package.")

        if (archiveInfo.packageName != installed.packageName) {
            return CompatibilityResult.Incompatible(
                "APK package ID '${archiveInfo.packageName}' does not match installed app '${installed.packageName}'."
            )
        }
        val archiveCode = extractVersionCode(archiveInfo)
        if (archiveCode <= installed.versionCode) {
            return CompatibilityResult.Incompatible(
                "APK versionCode ($archiveCode) is not newer than installed versionCode (${installed.versionCode})."
            )
        }
        if (archiveCode != manifest.versionCode) {
            return CompatibilityResult.Incompatible(
                "APK versionCode ($archiveCode) does not match manifest versionCode (${manifest.versionCode})."
            )
        }
        val archiveCert = extractPrimaryCertSha256(archiveInfo)
        if (installed.signingCertSha256.isNotBlank()) {
            if (archiveCert.isBlank()) {
                return CompatibilityResult.Incompatible(
                    "Downloaded APK has no readable signing certificate. Installation blocked for safety."
                )
            }
            if (!verifySha256(archiveCert, installed.signingCertSha256)) {
                return CompatibilityResult.Incompatible(
                    "Signing key mismatch: downloaded APK cannot update the installed app in place. Please contact COAP support."
                )
            }
        }
        return CompatibilityResult.Compatible
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun buildApkInstallIntent(context: Context, apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    @Suppress("DEPRECATION")
    private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
        }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun getArchiveInfoCompat(pm: PackageManager, apkPath: String): PackageInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            pm.getPackageArchiveInfo(apkPath, PackageManager.GET_SIGNATURES)
        }
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun extractVersionCode(info: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            info.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractPrimaryCertSha256(info: PackageInfo): String {
        val sig: Signature? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = info.signingInfo
            if (signingInfo == null) null
            else if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners.firstOrNull()
            else signingInfo.signingCertificateHistory.firstOrNull()
        } else {
            info.signatures?.firstOrNull()
        }
        return sig?.let { sha256OfBytes(it.toByteArray()) }.orEmpty()
    }
}
