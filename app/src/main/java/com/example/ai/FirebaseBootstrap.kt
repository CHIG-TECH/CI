package com.example.ai

import android.content.Context
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.google.firebase.FirebaseApp

private const val TAG = "FirebaseBootstrap"

private const val RES_GOOGLE_APP_ID = "google_app_id"
private const val RES_GOOGLE_API_KEY = "google_api_key"
private const val RES_PROJECT_ID = "project_id"

private val PLACEHOLDER_MARKERS = listOf(
    "remixed-project-id",
    "your-project-id",
    "your_project_id",
    "your_api_key",
    "placeholder",
    "changeme",
    "replace_me",
)

sealed class FirebaseInitStatus {
    data object Initialized : FirebaseInitStatus()
    data class MissingConfig(val missingKeys: List<String>, val message: String) : FirebaseInitStatus()
    data class InvalidConfig(val reason: String) : FirebaseInitStatus()
    data class Failed(val reason: String) : FirebaseInitStatus()

    val isReady: Boolean get() = this is Initialized
}

class FirebaseNotInitializedException(
    message: String,
    val status: FirebaseInitStatus,
    cause: Throwable? = null,
) : IllegalStateException(message, cause)

data class FirebaseConfigInspection(
    val googleAppId: String?,
    val googleApiKey: String?,
    val projectId: String?,
) {
    fun validate(): FirebaseInitStatus? {
        val missing = mutableListOf<String>()
        if (googleAppId.isNullOrBlank()) missing += RES_GOOGLE_APP_ID
        if (googleApiKey.isNullOrBlank()) missing += RES_GOOGLE_API_KEY
        if (projectId.isNullOrBlank()) missing += RES_PROJECT_ID

        if (missing.isNotEmpty()) {
            return FirebaseInitStatus.MissingConfig(
                missingKeys = missing,
                message = "Firebase configuration is missing (${missing.joinToString(", ")}). " +
                    "Verify that app/google-services.json is included in the build and matches package com.aistudio.coapdaawah.kzwmra.",
            )
        }

        val combined = listOfNotNull(googleAppId, googleApiKey, projectId).map { it.lowercase() }
        if (combined.any { value -> PLACEHOLDER_MARKERS.any { marker -> marker in value } }) {
            return FirebaseInitStatus.InvalidConfig(
                reason = "Firebase configuration contains placeholder values. Replace app/google-services.json with a valid project config for com.aistudio.coapdaawah.kzwmra.",
            )
        }

        if (!googleAppId!!.contains(":android:")) {
            return FirebaseInitStatus.InvalidConfig(
                reason = "The configured google_app_id is not a valid Android Firebase App ID.",
            )
        }

        return null
    }
}

/**
 * Thread-safe, idempotent Firebase initialization coordinator.
 *
 * Guarantees that:
 * 1. Firebase is initialized at most once across Application, Activity, and AI services.
 * 2. Missing or placeholder google-services.json resources never crash the app.
 * 3. Offline-first Islamic learning features continue normally without Firebase.
 */
object FirebaseBootstrap {
    @Volatile
    private var cachedStatus: FirebaseInitStatus? = null

    fun currentStatus(): FirebaseInitStatus? = cachedStatus

    fun isInitialized(context: Context): Boolean {
        val appContext = context.applicationContext ?: context
        return try {
            FirebaseApp.getApps(appContext).isNotEmpty()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to inspect FirebaseApp instances", e)
            false
        }
    }

    fun isAnyAppInitialized(): Boolean = cachedStatus is FirebaseInitStatus.Initialized

    @Synchronized
    fun ensureInitialized(context: Context): FirebaseInitStatus {
        val appContext = context.applicationContext ?: context

        // Prevent duplicate initialization if FirebaseInitProvider or an earlier caller succeeded.
        if (isInitialized(appContext)) {
            if (cachedStatus !is FirebaseInitStatus.Initialized) {
                Log.d(TAG, "Default FirebaseApp already initialized; reusing existing instance.")
            }
            return FirebaseInitStatus.Initialized.also { cachedStatus = it }
        }

        val inspection = inspectResources(appContext)
        inspection.validate()?.let { invalidStatus ->
            Log.w(TAG, "Skipping Firebase initialization: $invalidStatus")
            cachedStatus = invalidStatus
            return invalidStatus
        }

        return try {
            val initialized = FirebaseApp.initializeApp(appContext)
            if (initialized != null || isInitialized(appContext)) {
                Log.d(TAG, "FirebaseApp initialized successfully for project=${inspection.projectId}.")
                FirebaseInitStatus.Initialized
            } else {
                val status = FirebaseInitStatus.Failed(
                    reason = "FirebaseApp.initializeApp returned null despite present resources. Check google-services.json integrity.",
                )
                Log.e(TAG, status.reason)
                status
            }
        } catch (e: Exception) {
            val status = FirebaseInitStatus.Failed(
                reason = e.message ?: "Unexpected error while initializing FirebaseApp.",
            )
            Log.e(TAG, "Firebase initialization failed", e)
            status
        }.also { cachedStatus = it }
    }

    fun inspectResources(context: Context): FirebaseConfigInspection {
        return FirebaseConfigInspection(
            googleAppId = readOptionalString(context, RES_GOOGLE_APP_ID),
            googleApiKey = readOptionalString(context, RES_GOOGLE_API_KEY),
            projectId = readOptionalString(context, RES_PROJECT_ID),
        )
    }

    fun userFriendlyMessage(status: FirebaseInitStatus): String = when (status) {
        is FirebaseInitStatus.Initialized -> ""
        is FirebaseInitStatus.MissingConfig ->
            "COAP AI is unavailable because cloud services are not configured in this APK build. All offline learning features (Qur’an, Hadith, Du’a, Dhikr, ATAW-HID, and downloads) remain fully available."
        is FirebaseInitStatus.InvalidConfig ->
            "COAP AI is unavailable because this build uses an invalid cloud configuration. Please install the properly configured COAP build; offline study features remain fully available."
        is FirebaseInitStatus.Failed ->
            "COAP AI could not start cloud services right now. Please tap Retry, or continue using offline Qur’an, Hadith, Du’a, and ATAW-HID guides."
    }

    private fun readOptionalString(context: Context, name: String): String? {
        return try {
            val resId = context.resources.getIdentifier(name, "string", context.packageName)
            if (resId == 0) null else context.getString(resId).trim().takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read string resource '$name'", e)
            null
        }
    }

    @VisibleForTesting
    internal fun resetForTests() {
        cachedStatus = null
    }
}
