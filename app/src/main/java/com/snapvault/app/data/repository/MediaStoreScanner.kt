package com.snapvault.app.data.repository

import android.app.PendingIntent
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class DeviceScreenshot(
    val mediaStoreId: Long,
    val uri: Uri,
    val displayName: String,
    val dateAddedMillis: Long
)

/**
 * Reads device screenshots from Android MediaStore, encodes resized JPEGs for Gemini,
 * and handles scoped-storage move-to-trash when swiping left in the Cleaner.
 */
class MediaStoreScanner(private val context: Context) {

    suspend fun listDeviceImageFolders(): List<String> = withContext(Dispatchers.IO) {
        val folders = linkedSetOf("Screenshots")
        val projection = arrayOf(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val col = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    cursor.getString(col)?.takeIf { it.isNotBlank() }?.let { folders += it }
                }
            }
        }
        folders.toList().sorted()
    }

    suspend fun scanScreenshots(
        selectedFolders: Set<String> = setOf("Screenshots"),
        limit: Int = 80
    ): List<DeviceScreenshot> = withContext(Dispatchers.IO) {
        val results = mutableListOf<DeviceScreenshot>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.RELATIVE_PATH
        )

        val folders = selectedFolders.ifEmpty { setOf("Screenshots") }.toList()
        val placeholders = folders.joinToString(",") { "?" }
        val selection = if ("Screenshots" in folders) {
            "(${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} IN ($placeholders) OR ${MediaStore.Images.Media.RELATIVE_PATH} LIKE '%Screenshot%')"
        } else {
            "${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} IN ($placeholders)"
        }
        val selectionArgs = folders.toTypedArray()
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)

                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: "Screenshot_$id.png"
                    val dateSec = cursor.getLong(dateCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    results += DeviceScreenshot(
                        mediaStoreId = id,
                        uri = uri,
                        displayName = name,
                        dateAddedMillis = dateSec * 1000L
                    )
                }
            }
        }
        results
    }

    /**
     * Downscales a screenshot to max 1024px and encodes as JPEG base64 for fast Gemini API calls.
     */
    suspend fun encodeImageToBase64(uriString: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = uriString.toUri()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }

            val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 1024) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching null

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

    /**
     * Moves the image to Android's system Trash instead of permanently deleting it.
     * - On Android 12+ (API 31+) with MediaStore.canManageMedia(context), or Android 11+ (API 30+)
     *   with Environment.isExternalStorageManager(), trashes silently via IS_TRASHED = 1 and returns null.
     * - Otherwise on Android 11+ (API 30+), falls back to MediaStore.createTrashRequest(..., true).
     */
    fun trashScreenshot(uriString: String): PendingIntent? {
        val uri = uriString.toUri()
        val canSilentTrash =
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && MediaStore.canManageMedia(context)) ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && canSilentTrash) {
            val trashedSilently = runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_TRASHED, 1)
                }
                context.contentResolver.update(uri, values, null, null) > 0
            }.getOrDefault(false)

            if (trashedSilently) {
                return null
            }
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                MediaStore.createTrashRequest(context.contentResolver, listOf(uri), true)
            }.getOrNull()
        } else {
            null
        }
    }
}
