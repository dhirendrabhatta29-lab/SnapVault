package com.snapvault.app.data.worker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.work.*
import com.snapvault.app.SnapVaultApp
import com.snapvault.app.data.local.ApiKeyStore
import java.util.concurrent.TimeUnit

/**
 * Periodically scans the device Screenshots folder in the background, runs Gemini
 * extraction + TMDb movie enrichment, and updates the local Room database so new
 * movies, lists, and events are ready next time you open SnapVault.
 */
class ScreenshotScanWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SnapVaultApp ?: return Result.failure()
        val repo = app.repository

        if (!repo.apiKeyStore.isAutoScanEnabled()) return Result.success()
        if (repo.apiKeyStore.getGeminiApiKey().isBlank()) return Result.success()
        if (!hasMediaPermission(applicationContext)) return Result.success()

        return repo.syncAndAnalyzeScreenshots(maxToAnalyze = 10).fold(
            onSuccess = { Result.success() },
            onFailure = { if (runAttemptCount < 3) Result.retry() else Result.failure() }
        )
    }

    private fun hasMediaPermission(context: Context): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }
}

object AutoScanScheduler {
    private const val UNIQUE_WORK_NAME = "snapvault_periodic_screenshot_scan"

    fun syncWithPreferences(context: Context, store: ApiKeyStore) {
        updateSchedule(
            context = context,
            enabled = store.isAutoScanEnabled(),
            intervalMinutes = store.getAutoScanIntervalMinutes()
        )
    }

    fun updateSchedule(context: Context, enabled: Boolean, intervalMinutes: Long) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val safeMinutes = intervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<ScreenshotScanWorker>(
            safeMinutes,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
