package com.snapvault.app.data.repository

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.snapvault.app.data.local.CalendarEventEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.TimeZone

/**
 * Connects Gemini-detected dates/events to the Android device calendar.
 * Uses direct CalendarContract insertion when WRITE_CALENDAR is granted,
 * and falls back to launching a pre-filled system Calendar insert Intent.
 */
class CalendarHelper(private val context: Context) {

    fun hasCalendarWritePermission(): Boolean {
        val write = ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALENDAR)
        val read = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR)
        return write == PackageManager.PERMISSION_GRANTED && read == PackageManager.PERMISSION_GRANTED
    }

    fun insertEventDirectly(event: CalendarEventEntity): Long? {
        if (!hasCalendarWritePermission()) return null
        val calendarId = findPrimaryCalendarId() ?: return null
        val safeEndMillis = if (event.endTimeMillis > event.startTimeMillis) {
            event.endTimeMillis
        } else {
            event.startTimeMillis + 60L * 60L * 1000L
        }

        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, event.startTimeMillis)
            put(CalendarContract.Events.DTEND, safeEndMillis)
            put(CalendarContract.Events.TITLE, event.title)
            put(CalendarContract.Events.DESCRIPTION, event.description)
            put(CalendarContract.Events.EVENT_LOCATION, event.location)
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }

        return runCatching {
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            uri?.lastPathSegment?.toLongOrNull()
        }.getOrNull()
    }

    fun buildInsertCalendarIntent(event: CalendarEventEntity): Intent {
        val safeEndMillis = if (event.endTimeMillis > event.startTimeMillis) {
            event.endTimeMillis
        } else {
            event.startTimeMillis + 60L * 60L * 1000L
        }
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, event.title)
            putExtra(CalendarContract.Events.DESCRIPTION, event.description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startTimeMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, safeEndMillis)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun findPrimaryCalendarId(): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY
        )
        val writableSelection =
            "${CalendarContract.Calendars.VISIBLE} = 1 AND " +
                "${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ${CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR}"
        return runCatching {
            context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                writableSelection,
                null,
                "${CalendarContract.Calendars.IS_PRIMARY} DESC, ${CalendarContract.Calendars._ID} ASC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        }.getOrNull()
    }

    companion object {
        fun parseIsoToMillis(iso: String?): Long? {
            if (iso.isNullOrBlank()) return null
            val zone = ZoneId.systemDefault()
            return runCatching {
                OffsetDateTime.parse(iso).toInstant().toEpochMilli()
            }.recoverCatching {
                LocalDateTime.parse(iso).atZone(zone).toInstant().toEpochMilli()
            }.recoverCatching {
                LocalDate.parse(iso.take(10)).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
            }.getOrNull()
        }
    }
}
