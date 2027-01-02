package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AdminSettingEntity
import com.example.i18n.BuiltInLanguages
import com.example.i18n.TranslationRegistry
import com.example.update.AppUpdateManifest
import com.example.update.AppUpdateRepository
import com.example.update.CompatibilityResult
import com.example.update.DEFAULT_UPDATE_ENDPOINT
import com.example.update.EXPECTED_PACKAGE_ID
import com.example.update.InstalledAppVersion
import com.example.update.ManifestFetchResult
import com.example.update.ReleaseHistoryEntry
import com.example.update.UPDATE_MANIFEST_SCHEMA
import com.example.update.UpdatePolicyConfig
import com.example.update.UpdateSecurityVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateSystemTest {

    private val validSha = "a".repeat(64)
    private val otherSha = "b".repeat(64)

    private val installed = InstalledAppVersion(
        packageName = EXPECTED_PACKAGE_ID,
        versionCode = 2L,
        versionName = "1.0.2",
        signingCertSha256 = validSha,
    )

    @Test
    fun trustedUpdateUrlBlocksHttpPrivateIpsCredentialsAndUntrustedHosts() {
        assertTrue(UpdateSecurityVerifier.isTrustedUpdateUrl(DEFAULT_UPDATE_ENDPOINT))
        assertTrue(
            UpdateSecurityVerifier.isTrustedUpdateUrl(
                "https://github.com/CHIG-TECH/CI/releases/download/v1.0.3/COAP-DAWAH-v1.0.3.apk"
            )
        )
        assertTrue(
            UpdateSecurityVerifier.isTrustedUpdateUrl(
                "https://objects.githubusercontent.com/some/path.apk"
            )
        )
        assertTrue(
            UpdateSecurityVerifier.isTrustedUpdateUrl(
                "https://updates.example.org/coap/manifest.json",
                additionalAllowedHost = "updates.example.org",
            )
        )

        // Disallowed URLs
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("http://github.com/CHIG-TECH/CI/releases/latest/download/a.apk"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("https://evil.example.com/fake.apk"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("https://user:pass@github.com/a.apk"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("https://localhost/update.json"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("https://127.0.0.1/update.json"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("https://10.0.0.5/update.json"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("https://192.168.1.10/update.json"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("file:///sdcard/app.apk"))
        assertFalse(UpdateSecurityVerifier.isTrustedUpdateUrl("javascript:alert(1)"))
    }

    @Test
    fun sha256VerificationComputesExactDigestAndRejectsMismatches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val temp = File(context.cacheDir, "coap_sha_test.bin")
        temp.writeText("COAP DAWAH UPDATE TEST PAYLOAD", Charsets.UTF_8)
        try {
            val actual = UpdateSecurityVerifier.sha256OfFile(temp)
            assertTrue(UpdateSecurityVerifier.isValidSha256Hex(actual))
            assertTrue(UpdateSecurityVerifier.verifySha256(actual, actual.uppercase()))
            assertFalse(UpdateSecurityVerifier.verifySha256(actual, otherSha))
            assertFalse(UpdateSecurityVerifier.verifySha256("not-a-hash", actual))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun manifestSerializationAndStrictParsingPreserveAllFieldsAndRejectUnsafeInputs() {
        val manifest = AppUpdateManifest(
            versionCode = 5L,
            versionName = "1.0.5",
            minSupportedVersionCode = 3L,
            minSdk = 24,
            mandatory = true,
            apkUrl = "https://github.com/CHIG-TECH/CI/releases/download/v1.0.5/COAP-DAWAH-v1.0.5.apk",
            sha256 = validSha,
            apkSizeBytes = 31_000_000L,
            signingCertSha256 = validSha,
            releasedAt = "2027-01-02T12:00:00Z",
            releaseTag = "v1.0.5",
            releaseNotes = "- Improved multilingual sync",
            announcementTitle = "Important Release",
            announcementBody = "Please update for latest stability improvements.",
            releaseHistory = listOf(
                ReleaseHistoryEntry(4L, "1.0.4", "2026-12-20T00:00:00Z", "Added Language Centre", false)
            ),
        )
        val parsed = AppUpdateRepository.parseManifest(manifest.toPrettyJson())
        assertTrue(parsed is ManifestFetchResult.Success)
        val out = (parsed as ManifestFetchResult.Success).manifest
        assertEquals(UPDATE_MANIFEST_SCHEMA, out.schema)
        assertEquals(5L, out.versionCode)
        assertEquals("1.0.5", out.versionName)
        assertEquals(3L, out.minSupportedVersionCode)
        assertTrue(out.mandatory)
        assertEquals(1, out.releaseHistory.size)

        // Reject HTTP apkUrl
        val badUrlJson = manifest.copy(apkUrl = "http://github.com/a.apk").toPrettyJson()
        assertTrue(AppUpdateRepository.parseManifest(badUrlJson) is ManifestFetchResult.Failure)

        // Reject invalid SHA-256
        val badShaJson = manifest.copy(sha256 = "1234").toPrettyJson()
        assertTrue(AppUpdateRepository.parseManifest(badShaJson) is ManifestFetchResult.Failure)

        // Reject wrong schema
        val badSchemaJson = manifest.copy(schema = "unknown-v9").toPrettyJson()
        assertTrue(AppUpdateRepository.parseManifest(badSchemaJson) is ManifestFetchResult.Failure)
    }

    @Test
    fun compatibilityChecksBlockPackageMismatchDowngradeOldSdkAndSigningKeyMismatch() {
        val good = AppUpdateManifest(
            versionCode = 3L,
            versionName = "1.0.3",
            minSdk = 24,
            apkUrl = "https://github.com/CHIG-TECH/CI/releases/download/v1.0.3/app.apk",
            sha256 = validSha,
            signingCertSha256 = validSha,
        )
        assertEquals(
            CompatibilityResult.Compatible,
            UpdateSecurityVerifier.checkManifestCompatibility(installed, good, deviceSdkInt = 30),
        )

        assertTrue(
            UpdateSecurityVerifier.checkManifestCompatibility(
                installed,
                good.copy(packageName = "com.other.app"),
                deviceSdkInt = 30,
            ) is CompatibilityResult.Incompatible
        )
        assertTrue(
            UpdateSecurityVerifier.checkManifestCompatibility(
                installed,
                good.copy(versionCode = 2L),
                deviceSdkInt = 30,
            ) is CompatibilityResult.Incompatible
        )
        assertTrue(
            UpdateSecurityVerifier.checkManifestCompatibility(
                installed,
                good.copy(minSdk = 34),
                deviceSdkInt = 30,
            ) is CompatibilityResult.Incompatible
        )
        assertTrue(
            UpdateSecurityVerifier.checkManifestCompatibility(
                installed,
                good.copy(signingCertSha256 = otherSha),
                deviceSdkInt = 30,
            ) is CompatibilityResult.Incompatible
        )
    }

    @Test
    fun updatePolicyControlsMandatoryVsOptionalAndClampsInterval() {
        val policy = UpdatePolicyConfig.fromSettings(
            listOf(
                AdminSettingEntity(UpdatePolicyConfig.KEY_ENABLED, "true", "Updates", "Enabled"),
                AdminSettingEntity(UpdatePolicyConfig.KEY_INTERVAL_HOURS, "999", "Updates", "Interval"),
                AdminSettingEntity(UpdatePolicyConfig.KEY_MANDATORY_MIN_VERSION, "5", "Updates", "Min Ver"),
                AdminSettingEntity(UpdatePolicyConfig.KEY_FORCE_MANDATORY, "false", "Updates", "Force"),
                AdminSettingEntity(UpdatePolicyConfig.KEY_ANNOUNCEMENT_TITLE, "Release Ready", "Updates", "Title"),
                AdminSettingEntity(UpdatePolicyConfig.KEY_ANNOUNCEMENT_BODY, "Update now", "Updates", "Body"),
            )
        )
        assertEquals(168, policy.checkIntervalHours)
        assertEquals("Release Ready", policy.announcementTitle)
        assertEquals("Update now", policy.announcementBody)

        val optionalManifest = AppUpdateManifest(
            versionCode = 6L,
            versionName = "1.0.6",
            minSupportedVersionCode = 1L,
            mandatory = false,
            apkUrl = "https://github.com/CHIG-TECH/CI/releases/download/v1.0.6/app.apk",
            sha256 = validSha,
        )
        // Installed versionCode 2 < policy.mandatoryMinVersionCode 5 -> mandatory!
        assertTrue(policy.isVersionMandatory(optionalManifest, installedVersionCode = 2L))
        // Installed versionCode 5 >= 5 and manifest not mandatory -> optional!
        assertFalse(policy.isVersionMandatory(optionalManifest, installedVersionCode = 5L))
    }

    @Test
    fun allTenBuiltInLanguagesContainAdminUpdatesKeyWithParity() {
        val enKeys = TranslationRegistry.builtIn("en").keys
        assertTrue(enKeys.contains("admin.updates"))
        BuiltInLanguages.forEach { lang ->
            val pack = TranslationRegistry.builtIn(lang.code)
            assertEquals("Key parity mismatch for ${lang.code}", enKeys, pack.keys)
            assertFalse("Blank admin.updates in ${lang.code}", pack["admin.updates"].isNullOrBlank())
        }
    }
}
