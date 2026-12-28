package com.taskflow.app.core.calendar

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import android.util.Log
import java.time.LocalDate
import java.time.ZoneId

class CalendarEventReader(context: Context) {
    private val resolver = context.contentResolver

    fun read(startDate: LocalDate, endDateExclusive: LocalDate, zone: ZoneId): List<CalendarEvent> {
        val queryStart = startDate.minusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val queryEnd = endDateExclusive.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(queryStart.toString())
            .appendPath(queryEnd.toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_COLOR,
            CalendarContract.Instances.CALENDAR_COLOR,
            CalendarContract.Events.STATUS,
            CalendarContract.Events.SELF_ATTENDEE_STATUS,
        )
        val selection = "(${CalendarContract.Events.STATUS} IS NULL OR " +
            "${CalendarContract.Events.STATUS} != ?) AND " +
            "(${CalendarContract.Events.SELF_ATTENDEE_STATUS} IS NULL OR " +
            "${CalendarContract.Events.SELF_ATTENDEE_STATUS} != ?)"
        val selectionArgs = arrayOf(
            CalendarContract.Events.STATUS_CANCELED.toString(),
            CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED.toString(),
        )

        return try {
            val cursor = resolver.query(uri, projection, selection, selectionArgs, null)
            if (cursor == null) {
                Log.w(TAG, "Calendar provider returned no cursor")
                return emptyList()
            }
            cursor.use {
                val eventId = it.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val title = it.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val begin = it.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val end = it.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDay = it.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val eventColor = it.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_COLOR)
                val calendarColor = it.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_COLOR)
                buildList {
                    while (it.moveToNext()) {
                        val color = if (!it.isNull(eventColor)) {
                            it.getInt(eventColor)
                        } else if (!it.isNull(calendarColor)) {
                            it.getInt(calendarColor)
                        } else {
                            null
                        }
                        add(
                            CalendarEvent(
                                id = it.getLong(eventId),
                                title = it.getString(title).orEmpty(),
                                startMillis = it.getLong(begin),
                                endMillis = it.getLong(end),
                                allDay = it.getInt(allDay) != 0,
                                color = color,
                            ),
                        )
                    }
                }
            }
        } catch (exception: SecurityException) {
            Log.w(TAG, "Calendar permission is no longer available", exception)
            emptyList()
        }
    }

    fun eventUri(event: CalendarEvent) =
        ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id)

    private companion object {
        const val TAG = "CalendarEventReader"
    }
}
