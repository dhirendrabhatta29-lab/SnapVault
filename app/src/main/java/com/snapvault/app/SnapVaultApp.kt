package com.snapvault.app

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.snapvault.app.data.local.ApiKeyStore
import com.snapvault.app.data.local.SnapVaultDatabase
import com.snapvault.app.data.remote.GeminiApiService
import com.snapvault.app.data.remote.LinkMetadataFetcher
import com.snapvault.app.data.remote.TmdbApiService
import com.snapvault.app.data.repository.CalendarHelper
import com.snapvault.app.data.repository.MediaStoreScanner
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
            linkFetcher = LinkMetadataFetcher(),
            mediaScanner = MediaStoreScanner(this),
            calendarHelper = CalendarHelper(this)
        )
        AutoScanScheduler.syncWithPreferences(this, keyStore)
        publishDirectShareShortcut()
    }

    private fun publishDirectShareShortcut() {
        runCatching {
            val shortcut = ShortcutInfoCompat.Builder(this, "snapvault_direct_save")
                .setShortLabel("Save to SnapVault")
                .setLongLabel("Save & extract with SnapVault")
                .setIcon(IconCompat.createWithResource(this, R.mipmap.ic_launcher))
                .setCategories(setOf("com.snapvault.app.SHARE_TARGET"))
                .setLongLived(true)
                .setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_VIEW))
                .build()
            ShortcutManagerCompat.pushDynamicShortcut(this, shortcut)
        }
    }
}
