package com.snapvault.app.data.repository

import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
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
 * and handles scoped-storage deletion when swiping left in the Cleaner.
 */
class MediaStoreScanner(private val context: Context) {

    suspend fun listImageFolders(): List<String> = withContext(Dispatchers.IO) {
        val counts = linkedMapOf<String, Int>()
        val projection = arrayOf(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
        runCatching {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                if (bucketCol >= 0) {
                    while (cursor.moveToNext()) {
                        val bucket = cursor.getString(bucketCol)?.trim().orEmpty()
                        if (bucket.isNotBlank()) {
                            counts[bucket] = (counts[bucket] ?: 0) + 1
                        }
                    }
                }
            }
        }
        val sorted = counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> {
                it.key.equals("Screenshots", ignoreCase = true)
            }.thenByDescending { it.value }.thenBy { it.key.lowercase() })
            .map { it.key }
            .toMutableList()
        if (sorted.none { it.equals("Screenshots", ignoreCase = true) }) {
            sorted.add(0, "Screenshots")
        }
        sorted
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

        val folders = selectedFolders.map { it.trim() }.filter { it.isNotBlank() }
        val clauses = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (folders.isEmpty() || folders.any { it.equals("Screenshots", ignoreCase = true) }) {
            clauses += "${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} LIKE ?"
            clauses += "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            args += "%Screenshot%"
            args += "%Screenshot%"
        }
        folders.filterNot { it.equals("Screenshots", ignoreCase = true) }.forEach { folder ->
            clauses += "${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} = ?"
            args += folder
        }

        val selection = clauses.joinToString(" OR ")
        val selectionArgs = args.toTypedArray()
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
            val uri = Uri.parse(uriString)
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
     * On Android 11+ (API 30+), returns a PendingIntent so the system confirms file deletion.
     * On Android 8-10, deletes directly and returns null.
     */
    fun createDeleteRequestOrDeleteDirectly(uriString: String): PendingIntent? {
        val uri = Uri.parse(uriString)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
            }.getOrNull()
        } else {
            runCatching { context.contentResolver.delete(uri, null, null) }
            null
        }
    }
}
