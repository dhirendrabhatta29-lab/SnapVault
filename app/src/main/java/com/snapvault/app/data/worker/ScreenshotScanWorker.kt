package com.snapvault.app.data.worker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.work.*
import com.snapvault.app.SnapVaultApp
import com.snapvault.app.data.local.ApiKeyStore
import java.util.concurrent.TimeUnit

class ScreenshotScanWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SnapVaultApp ?: return Result.failure()
        val repo = app.repository

        if (!repo.apiKeyStore.isAutoScanEnabled()) return Result.success()
        if (repo.apiKeyStore.getGeminiApiKey().isBlank()) {
            repo.apiKeyStore.recordBackgroundSync("Skipped (no Gemini key)")
            return Result.success()
        }
        if (!hasMediaPermission(applicationContext)) {
            repo.apiKeyStore.recordBackgroundSync("Skipped (no media permission)")
            return Result.success()
        }

        val outcome = repo.syncAndAnalyzeScreenshots(maxToAnalyze = 10)
        return outcome.fold(
            onSuccess = { count ->
                repo.apiKeyStore.recordBackgroundSync(
                    if (count > 0) "Synced $count new item(s)" else "Up to date"
                )
                // Re-arm the instant MediaStore watcher for future screenshots
                AutoScanScheduler.armMediaWatcher(applicationContext)
                Result.success()
            },
            onFailure = { err ->
                repo.apiKeyStore.recordBackgroundSync("Error: ${err.localizedMessage ?: "Retry"}")
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        )
    }

    private fun hasMediaPermission(context: Context): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        val fullGranted = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        val partialGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        return fullGranted || partialGranted
    }
}

object AutoScanScheduler {
    private const val PERIODIC_WORK = "snapvault_periodic_screenshot_scan"
    private const val WATCHER_WORK = "snapvault_mediastore_watcher"
    private const val ONE_OFF_WORK = "snapvault_one_off_test_scan"

    fun syncWithPreferences(context: Context, store: ApiKeyStore) {
        updateSchedule(context, store.isAutoScanEnabled(), store.getAutoScanIntervalMinutes())
    }

    fun updateSchedule(context: Context, enabled: Boolean, intervalMinutes: Long) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            wm.cancelUniqueWork(PERIODIC_WORK)
            wm.cancelUniqueWork(WATCHER_WORK)
            return
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodic = PeriodicWorkRequestBuilder<ScreenshotScanWorker>(
            intervalMinutes.coerceAtLeast(15L),
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()

        wm.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, periodic)
        armMediaWatcher(context)
    }

    fun armMediaWatcher(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val watcherConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .addContentUriTrigger(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, true)
            .setTriggerContentUpdateDelay(5, TimeUnit.SECONDS)
            .setTriggerContentMaxDelay(30, TimeUnit.SECONDS)
            .build()

        val watcher = OneTimeWorkRequestBuilder<ScreenshotScanWorker>()
            .setConstraints(watcherConstraints)
            .build()

        wm.enqueueUniqueWork(WATCHER_WORK, ExistingWorkPolicy.REPLACE, watcher)
    }

    fun runNow(context: Context) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val req = OneTimeWorkRequestBuilder<ScreenshotScanWorker>()
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
        wm.enqueueUniqueWork(ONE_OFF_WORK, ExistingWorkPolicy.REPLACE, req)
    }
}
