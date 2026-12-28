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
            CalendarContract.Instances.CALENDAR_ID,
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
                val calendarId = it.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_ID)
                val title = it.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val begin = it.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val end = it.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val allDay = it.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val eventColor = it.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_COLOR)
                val calendarColor = it.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_COLOR)
                buildList {
                    while (it.moveToNext()) {
                        val color = normalizeCalendarColor(
                            if (!it.isNull(eventColor)) {
                                it.getInt(eventColor)
                            } else if (!it.isNull(calendarColor)) {
                                it.getInt(calendarColor)
                            } else {
                                null
                            },
                        )
                        add(
                            CalendarEvent(
                                id = it.getLong(eventId),
                                title = it.getString(title).orEmpty(),
                                startMillis = it.getLong(begin),
                                endMillis = it.getLong(end),
                                allDay = it.getInt(allDay) != 0,
                                color = color,
                                calendarId = it.getLong(calendarId),
                            ),
                        )
                    }
                }
            }
        } catch (exception: Exception) {
            // SecurityException if permission was revoked mid-query;
            // OEM providers can also throw on columns/selections they
            // don't support. Either way: no events, never a crash.
            Log.w(TAG, "Calendar events could not be read", exception)
            emptyList()
        }
    }

    /** All calendars on the device, for the show/hide filter. */
    fun readCalendars(): List<DeviceCalendar> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.ACCOUNT_NAME,
        )
        return try {
            val cursor = resolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " COLLATE NOCASE ASC",
            ) ?: return emptyList()
            cursor.use {
                val id = it.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
                val name = it.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
                val color = it.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
                val account = it.getColumnIndexOrThrow(CalendarContract.Calendars.ACCOUNT_NAME)
                buildList {
                    while (it.moveToNext()) {
                        add(
                            DeviceCalendar(
                                id = it.getLong(id),
                                name = it.getString(name)?.takeIf { n -> n.isNotBlank() }
                                    ?: "Calendar",
                                color = if (it.isNull(color)) {
                                    null
                                } else {
                                    normalizeCalendarColor(it.getInt(color))
                                },
                                accountName = it.getString(account),
                            ),
                        )
                    }
                }.distinctBy { it.id }
            }
        } catch (exception: Exception) {
            Log.w(TAG, "Calendars could not be read", exception)
            emptyList()
        }
    }

    fun eventUri(event: CalendarEvent) =
        ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id)

    private companion object {
        const val TAG = "CalendarEventReader"
    }
}
