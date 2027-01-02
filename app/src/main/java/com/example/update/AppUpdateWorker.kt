package com.example.update

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.CoapDatabase
import com.example.data.local.LocalPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager job checking the official HTTPS update manifest when online.
 * Never blocks app usage when offline or when no newer version is published.
 */
class AppUpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val db = CoapDatabase.getInstance(applicationContext)
        val policy = UpdatePolicyConfig.fromSettings(db.coapDao().getAdminSettingsOnce())
        if (!policy.enabled) return@withContext Result.success()

        val prefs = LocalPreferences(applicationContext)
        val repo = AppUpdateRepository(applicationContext)
        val installed = UpdateSecurityVerifier.getInstalledVersionInfo(applicationContext)

        when (val result = repo.fetchLatestManifest(policy)) {
            is ManifestFetchResult.Success -> {
                val manifest = result.manifest
                val now = System.currentTimeMillis()
                prefs.saveUpdateManifestCache(manifest.toPrettyJson(), now)
                if (manifest.versionCode > installed.versionCode &&
                    UpdateSecurityVerifier.checkManifestCompatibility(installed, manifest) is CompatibilityResult.Compatible
                ) {
                    val isMandatory = policy.isVersionMandatory(manifest, installed.versionCode)
                    maybeShowUpdateNotification(applicationContext, manifest, isMandatory)
                }
                Result.success()
            }
            is ManifestFetchResult.Failure -> Result.success() // Offline/unreachable never breaks app flow
        }
    }

    companion object {
        private const val UNIQUE_PERIODIC_NAME = "coap_periodic_update_check"
        private const val CHANNEL_ID = "coap_app_updates"
        private const val NOTIFICATION_ID = 4102

        fun schedulePeriodic(context: Context, intervalHours: Int, wifiOnly: Boolean, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(UNIQUE_PERIODIC_NAME)
                return
            }
            val safeHours = intervalHours.coerceIn(1, 168).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<AppUpdateWorker>(safeHours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        private fun maybeShowUpdateNotification(
            context: Context,
            manifest: AppUpdateManifest,
            isMandatory: Boolean,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "App Updates",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Notifications when a new verified COAP DA’WAH version is available."
                }
                manager.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_update_dialog", true)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val title = if (isMandatory) {
                "Required Update: COAP v${manifest.versionName}"
            } else {
                "COAP Update Available (v${manifest.versionName})"
            }
            val body = manifest.announcementBody.ifBlank {
                "Open COAP to download and verify the latest release safely while keeping your data."
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification) }
        }
    }
}
