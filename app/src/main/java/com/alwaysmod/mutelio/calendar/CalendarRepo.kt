package com.alwaysmod.mutelio.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import com.alwaysmod.mutelio.core.TimeRules

data class CalendarEvent(val id: String, val title: String, val begin: Long, val end: Long)

object CalendarRepo {
    fun hasPermission(context: Context) =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Events on now or starting within 12 hours; all-day and declined ones are left out. Call off the main thread. */
    fun upcoming(context: Context, now: Long): List<CalendarEvent> {
        if (!hasPermission(context)) return emptyList()
        val uri = Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, now)
            ContentUris.appendId(it, now + TimeRules.WINDOW)
        }.build()
        val columns = arrayOf(Instances.EVENT_ID, Instances.TITLE, Instances.BEGIN, Instances.END)
        val where = "${Instances.ALL_DAY} = 0 AND ${Instances.VISIBLE} = 1 AND " +
            "IFNULL(${Instances.STATUS}, 0) != ${CalendarContract.Events.STATUS_CANCELED} AND " +
            "IFNULL(${Instances.SELF_ATTENDEE_STATUS}, 0) != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED}"
        val events = mutableListOf<CalendarEvent>()
        context.contentResolver.query(uri, columns, where, null, "${Instances.BEGIN} ASC")?.use { cursor ->
            while (cursor.moveToNext()) {
                val begin = cursor.getLong(2)
                val end = cursor.getLong(3)
                val title = cursor.getString(1)?.takeIf { it.isNotBlank() } ?: "Busy"
                // Outlook often leaves a called-off meeting in place and only renames it.
                val calledOff = title.startsWith("Canceled:", true) || title.startsWith("Cancelled:", true)
                if (end > now && end > begin && !calledOff) {
                    events += CalendarEvent("event:${cursor.getLong(0)}:$begin", title, begin, end)
                }
            }
        }
        return events
    }
}
