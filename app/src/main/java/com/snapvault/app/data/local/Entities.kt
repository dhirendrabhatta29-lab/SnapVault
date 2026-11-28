package com.snapvault.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SnapCategory {
    const val MOVIES = "MOVIES"
    const val SHOPPING = "SHOPPING"
    const val CHATS = "CHATS"
    const val TODOS = "TODOS"
    const val EVENTS = "EVENTS"
    const val LINKS = "LINKS"
    const val OTHER = "OTHER"

    val all = listOf(MOVIES, SHOPPING, CHATS, TODOS, EVENTS, LINKS, OTHER)
}

object ListType {
    const val SHOPPING = "SHOPPING"
    const val TODO = "TODO"
}

object LinkPlatform {
    const val INSTAGRAM = "INSTAGRAM"
    const val TIKTOK = "TIKTOK"
    const val YOUTUBE = "YOUTUBE"
    const val X = "X"
    const val WEB = "WEB"
}

/**
 * Tracks each device screenshot. Even when [isFileDeleted] becomes true
 * (after swiping left in the Cleaner), this record's AI summary and all
 * extracted movies, list items, and calendar events remain permanently saved.
 */
@Entity(tableName = "screenshots")
data class ScreenshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaStoreId: Long? = null,
    val uriString: String,
    val displayName: String,
    val dateAddedMillis: Long,
    val category: String = SnapCategory.OTHER,
    val summary: String = "",
    val extractedText: String = "",
    val tagsCsv: String = "",
    val isAnalyzed: Boolean = false,
    val isReviewedInCleaner: Boolean = false,
    val isKept: Boolean = true,
    val isFileDeleted: Boolean = false
)

object MediaType {
    const val MOVIE = "MOVIE"
    const val SERIES = "SERIES"
    const val ANIME = "ANIME"
}

/**
 * Movies, TV series & anime extracted from screenshots or shared links and enriched via TMDb / AniList.
 * Decoupled from ScreenshotEntity so deleting a screenshot never deletes the media item.
 */
@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tmdbId: Int? = null,
    val title: String,
    val mediaType: String = MediaType.MOVIE, // MOVIE, SERIES, ANIME
    val year: String = "",
    val overview: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val rating: Double = 0.0,
    val genresCsv: String = "",
    val runtimeOrEpisodes: String = "",
    val status: String = "",
    val tagline: String = "",
    val externalUrl: String = "",
    val sourceType: String = "SCREENSHOT", // "SCREENSHOT" or "LINK"
    val sourceLabel: String = "",
    val isWatched: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Extracted Shopping & To-Do items from the unified data pool.
 */
@Entity(tableName = "list_items")
data class ListItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listType: String, // ListType.SHOPPING or ListType.TODO
    val title: String,
    val details: String = "",
    val priceOrDueHint: String = "",
    val isCompleted: Boolean = false,
    val sourceType: String = "SCREENSHOT",
    val sourceLabel: String = "",
    val addedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Dates & events detected by Gemini from screenshots or shared links,
 * ready to sync to the device calendar.
 */
@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val location: String = "",
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val isSyncedToCalendar: Boolean = false,
    val deviceCalendarEventId: Long? = null,
    val sourceType: String = "SCREENSHOT",
    val sourceLabel: String = "",
    val addedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Shared links (Instagram Reels, TikTok, YouTube, articles, etc.) added to the data pool.
 */
@Entity(tableName = "saved_links")
data class SavedLinkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val description: String = "",
    val thumbnailUrl: String? = null,
    val platform: String = LinkPlatform.WEB,
    val category: String = SnapCategory.LINKS,
    val aiSummary: String = "",
    val extractedHighlightsCsv: String = "",
    val isAnalyzed: Boolean = false,
    val addedAtMillis: Long = System.currentTimeMillis()
)
