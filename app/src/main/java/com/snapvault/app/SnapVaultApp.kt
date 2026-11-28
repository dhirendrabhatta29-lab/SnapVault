package com.snapvault.app

import android.app.Application
import com.snapvault.app.data.local.ApiKeyStore
import com.snapvault.app.data.local.SnapVaultDatabase
import com.snapvault.app.data.remote.AniListApiService
import com.snapvault.app.data.remote.GeminiApiService
import com.snapvault.app.data.remote.LinkMetadataFetcher
import com.snapvault.app.data.remote.ReelWebViewExtractor
import com.snapvault.app.data.remote.TmdbApiService
import com.snapvault.app.data.repository.CalendarHelper
import com.snapvault.app.data.repository.MediaStoreScanner
import com.snapvault.app.data.repository.ShareShortcutHelper
import com.snapvault.app.data.repository.SnapVaultRepository
import com.snapvault.app.data.worker.AutoScanScheduler

class SnapVaultApp : Application() {
    lateinit var repository: SnapVaultRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = SnapVaultDatabase.getInstance(this)
        val keyStore = ApiKeyStore(this)
        repository = SnapVaultRepository(
            context = this,
            db = db,
            apiKeyStore = keyStore,
            geminiApi = GeminiApiService.create(),
            tmdbApi = TmdbApiService.create(),
            aniListApi = AniListApiService.create(),
            linkFetcher = LinkMetadataFetcher(),
            reelExtractor = ReelWebViewExtractor(this),
            mediaScanner = MediaStoreScanner(this),
            calendarHelper = CalendarHelper(this)
        )
        AutoScanScheduler.syncWithPreferences(this, keyStore)
        ShareShortcutHelper.publishDirectShareShortcut(this)
    }
}
