package com.snapvault.app.data.local

import android.content.Context
import com.snapvault.app.BuildConfig

enum class AppThemeStyle(val id: String, val label: String, val subtitle: String) {
    MATERIAL_EXPRESSIVE(
        id = "MATERIAL_EXPRESSIVE",
        label = "Material 3 Expressive",
        subtitle = "Vibrant tonal color, bold typography & playful rounded shapes"
    ),
    LIQUID_GLASS(
        id = "LIQUID_GLASS",
        label = "Liquid Glass",
        subtitle = "Translucent frosted surfaces, specular highlights & ambient glow"
    ),
    CLASSIC(
        id = "CLASSIC",
        label = "Classic Clean",
        subtitle = "Minimal, crisp Material 3 layout"
    );

    companion object {
        fun fromId(id: String?): AppThemeStyle =
            entries.firstOrNull { it.id == id } ?: MATERIAL_EXPRESSIVE
    }
}

enum class AppDarkMode(val id: String, val label: String) {
    SYSTEM("SYSTEM", "System"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromId(id: String?): AppDarkMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/**
 * Stores Gemini & TMDb API keys, verified status, active Gemini model,
 * background auto-scan settings, and theming preferences locally.
 */
class ApiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("snapvault_keys", Context.MODE_PRIVATE)

    fun getGeminiApiKey(): String {
        val saved = prefs.getString(KEY_GEMINI, "")?.trim().orEmpty()
        return saved.ifBlank { BuildConfig.GEMINI_API_KEY }
    }

    fun getTmdbApiKey(): String {
        val saved = prefs.getString(KEY_TMDB, "")?.trim().orEmpty()
        return saved.ifBlank { BuildConfig.TMDB_API_KEY }
    }

    fun getGeminiModel(): String =
        prefs.getString(KEY_GEMINI_MODEL, DEFAULT_GEMINI_MODEL)?.trim()
            .orEmpty()
            .ifBlank { DEFAULT_GEMINI_MODEL }

    fun setGeminiModel(model: String) {
        prefs.edit().putString(KEY_GEMINI_MODEL, model.trim()).apply()
    }

    fun isGeminiVerified(): Boolean = prefs.getBoolean(KEY_GEMINI_VERIFIED, false)
    fun isTmdbVerified(): Boolean = prefs.getBoolean(KEY_TMDB_VERIFIED, false)

    fun setGeminiVerified(verified: Boolean, model: String? = null) {
        prefs.edit().apply {
            putBoolean(KEY_GEMINI_VERIFIED, verified)
            if (!model.isNullOrBlank()) putString(KEY_GEMINI_MODEL, model.trim())
        }.apply()
    }

    fun setTmdbVerified(verified: Boolean) {
        prefs.edit().putBoolean(KEY_TMDB_VERIFIED, verified).apply()
    }

    fun saveGeminiKey(key: String) {
        val trimmed = key.trim()
        val changed = trimmed != prefs.getString(KEY_GEMINI, "")?.trim()
        prefs.edit().apply {
            putString(KEY_GEMINI, trimmed)
            if (changed) putBoolean(KEY_GEMINI_VERIFIED, false)
        }.apply()
    }

    fun saveTmdbKey(key: String) {
        val trimmed = key.trim()
        val changed = trimmed != prefs.getString(KEY_TMDB, "")?.trim()
        prefs.edit().apply {
            putString(KEY_TMDB, trimmed)
            if (changed) putBoolean(KEY_TMDB_VERIFIED, false)
        }.apply()
    }

    fun isAutoScanEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_SCAN_ENABLED, true)
    fun getAutoScanIntervalMinutes(): Long = prefs.getLong(KEY_AUTO_SCAN_INTERVAL_MIN, 60L)

    fun saveAutoScan(enabled: Boolean, intervalMinutes: Long) {
        prefs.edit()
            .putBoolean(KEY_AUTO_SCAN_ENABLED, enabled)
            .putLong(KEY_AUTO_SCAN_INTERVAL_MIN, intervalMinutes.coerceAtLeast(15L))
            .apply()
    }

    fun getThemeStyle(): AppThemeStyle =
        AppThemeStyle.fromId(prefs.getString(KEY_THEME_STYLE, AppThemeStyle.MATERIAL_EXPRESSIVE.id))

    fun setThemeStyle(style: AppThemeStyle) {
        prefs.edit().putString(KEY_THEME_STYLE, style.id).apply()
    }

    fun getDarkMode(): AppDarkMode =
        AppDarkMode.fromId(prefs.getString(KEY_DARK_MODE, AppDarkMode.SYSTEM.id))

    fun setDarkMode(mode: AppDarkMode) {
        prefs.edit().putString(KEY_DARK_MODE, mode.id).apply()
    }

    fun getScanFolders(): Set<String> =
        prefs.getStringSet(KEY_SCAN_FOLDERS, setOf("Screenshots"))?.toSet()
            ?.takeIf { it.isNotEmpty() } ?: setOf("Screenshots")

    fun setScanFolders(folders: Set<String>) {
        prefs.edit().putStringSet(KEY_SCAN_FOLDERS, folders.ifEmpty { setOf("Screenshots") }).apply()
    }

    fun getLastBackgroundSyncMillis(): Long = prefs.getLong(KEY_LAST_BG_SYNC_MILLIS, 0L)
    fun getLastBackgroundSyncStatus(): String = prefs.getString(KEY_LAST_BG_SYNC_STATUS, "Never run yet").orEmpty()
    fun recordBackgroundSync(status: String) {
        prefs.edit()
            .putLong(KEY_LAST_BG_SYNC_MILLIS, System.currentTimeMillis())
            .putString(KEY_LAST_BG_SYNC_STATUS, status)
            .apply()
    }

    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-3.5-flash-lite"

        private const val KEY_GEMINI = "gemini_api_key"
        private const val KEY_TMDB = "tmdb_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_GEMINI_VERIFIED = "gemini_verified"
        private const val KEY_TMDB_VERIFIED = "tmdb_verified"
        private const val KEY_AUTO_SCAN_ENABLED = "auto_scan_enabled"
        private const val KEY_AUTO_SCAN_INTERVAL_MIN = "auto_scan_interval_minutes"
        private const val KEY_THEME_STYLE = "theme_style"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_SCAN_FOLDERS = "scan_folders"
        private const val KEY_LAST_BG_SYNC_MILLIS = "last_bg_sync_millis"
        private const val KEY_LAST_BG_SYNC_STATUS = "last_bg_sync_status"
    }
}
