package com.snapvault.app.data.repository

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.snapvault.app.MainActivity
import com.snapvault.app.R

/**
 * Publishes a long-lived Direct Share shortcut ("Save to SnapVault") so Android's
 * Sharesheet surfaces SnapVault in the top Direct Share row when sharing from
 * Instagram Reels, TikTok, YouTube, or any browser.
 */
object ShareShortcutHelper {
    private const val SHORTCUT_ID = "snapvault_direct_save"
    private const val SHARE_CATEGORY = "com.snapvault.app.category.SHARE_TARGET"

    fun publishDirectShareShortcut(context: Context) {
        val appContext = context.applicationContext
        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
        }

        val shortcut = ShortcutInfoCompat.Builder(appContext, SHORTCUT_ID)
            .setShortLabel("Save to SnapVault")
            .setLongLabel("Save Reel, Link or Photo to SnapVault")
            .setIcon(IconCompat.createWithResource(appContext, R.mipmap.ic_launcher))
            .setIntent(launchIntent)
            .setLongLived(true)
            .setCategories(setOf(SHARE_CATEGORY))
            .setRank(0)
            .build()

        runCatching {
            ShortcutManagerCompat.pushDynamicShortcut(appContext, shortcut)
        }
    }
}
