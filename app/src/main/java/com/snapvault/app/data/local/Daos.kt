package com.snapvault.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScreenshotDao {
    @Query("SELECT * FROM screenshots ORDER BY dateAddedMillis DESC")
    fun observeAll(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE isFileDeleted = 0 ORDER BY dateAddedMillis DESC")
    fun observeActiveGallery(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE isFileDeleted = 0 AND isReviewedInCleaner = 0 ORDER BY dateAddedMillis DESC")
    fun observeCleanerQueue(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE isAnalyzed = 0 AND isFileDeleted = 0 ORDER BY dateAddedMillis DESC")
    suspend fun getUnanalyzed(): List<ScreenshotEntity>

    @Query("SELECT * FROM screenshots WHERE mediaStoreId = :mediaStoreId LIMIT 1")
    suspend fun findByMediaStoreId(mediaStoreId: Long): ScreenshotEntity?

    @Query("SELECT * FROM screenshots WHERE uriString = :uri LIMIT 1")
    suspend fun findByUri(uri: String): ScreenshotEntity?

    @Query("SELECT * FROM screenshots WHERE displayName = :displayName LIMIT 1")
    suspend fun findByDisplayName(displayName: String): ScreenshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScreenshotEntity): Long

    @Update
    suspend fun update(item: ScreenshotEntity)

    @Query("UPDATE screenshots SET isReviewedInCleaner = 1, isKept = 1 WHERE id = :id")
    suspend fun markKept(id: Long)

    @Query("UPDATE screenshots SET isReviewedInCleaner = 1, isKept = 0, isFileDeleted = 1 WHERE id = :id")
    suspend fun markFileDeletedKeepData(id: Long)

    @Query("UPDATE screenshots SET isReviewedInCleaner = 0 WHERE id = :id")
    suspend fun undoCleanerReview(id: Long)

    @Query("DELETE FROM screenshots WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM screenshots WHERE isFileDeleted = 1")
    suspend fun clearAllTrashed()
}

@Dao
interface MovieDao {
    @Query("SELECT * FROM movies ORDER BY isWatched ASC, addedAtMillis DESC")
    fun observeAll(): Flow<List<MovieEntity>>

    @Query("SELECT * FROM movies WHERE LOWER(title) = LOWER(:title) LIMIT 1")
    suspend fun findByTitle(title: String): MovieEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(movie: MovieEntity): Long

    @Query("UPDATE movies SET isWatched = :watched WHERE id = :id")
    suspend fun setWatched(id: Long, watched: Boolean)

    @Query("DELETE FROM movies WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ListItemDao {
    @Query("SELECT * FROM list_items ORDER BY isCompleted ASC, addedAtMillis DESC")
    fun observeAll(): Flow<List<ListItemEntity>>

    @Query("SELECT * FROM list_items WHERE listType = :type ORDER BY isCompleted ASC, addedAtMillis DESC")
    fun observeByType(type: String): Flow<List<ListItemEntity>>

    @Query("SELECT * FROM list_items WHERE listType = :type ORDER BY isCompleted ASC, addedAtMillis DESC")
    suspend fun getByType(type: String): List<ListItemEntity>

    @Query("SELECT * FROM list_items WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): ListItemEntity?

    @Query("SELECT COUNT(*) FROM list_items WHERE imageUrl = :imageUrl AND id != :excludeId")
    suspend fun countByImageUrl(imageUrl: String, excludeId: Long): Int

    @Query("SELECT * FROM list_items WHERE listType = :type AND LOWER(title) = LOWER(:title) LIMIT 1")
    suspend fun findDuplicate(type: String, title: String): ListItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ListItemEntity): Long

    @Query("UPDATE list_items SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("UPDATE list_items SET imageUrl = :imageUrl WHERE id = :id")
    suspend fun updateImageUrl(id: Long, imageUrl: String?)

    @Query("DELETE FROM list_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY startTimeMillis ASC")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE LOWER(title) = LOWER(:title) AND startTimeMillis = :startMillis LIMIT 1")
    suspend fun findDuplicate(title: String, startMillis: Long): CalendarEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: CalendarEventEntity): Long

    @Query("UPDATE calendar_events SET isSyncedToCalendar = 1, deviceCalendarEventId = :deviceEventId WHERE id = :id")
    suspend fun markSynced(id: Long, deviceEventId: Long?)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SavedLinkDao {
    @Query("SELECT * FROM saved_links ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<SavedLinkEntity>>

    @Query("SELECT * FROM saved_links WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): SavedLinkEntity?

    @Query("SELECT * FROM saved_links WHERE title = :title LIMIT 1")
    suspend fun findByTitle(title: String): SavedLinkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(link: SavedLinkEntity): Long

    @Update
    suspend fun update(link: SavedLinkEntity)

    @Query("DELETE FROM saved_links WHERE id = :id")
    suspend fun deleteById(id: Long)
}
