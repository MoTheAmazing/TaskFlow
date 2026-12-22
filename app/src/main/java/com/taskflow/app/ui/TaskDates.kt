package com.taskflow.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun isToday(timestamp: Long): Boolean =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()

internal fun formatDue(timestamp: Long, hasTime: Boolean): String {
    val dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val date = dateTime.toLocalDate()
    if (!hasTime) {
        return when (date) {
            LocalDate.now() -> "Today"
            LocalDate.now().plusDays(1) -> "Tomorrow"
            else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
        }
    }
    return when (date) {
        LocalDate.now() -> "Today, ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))}"
        LocalDate.now().plusDays(1) -> "Tomorrow, ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault()))}"
        else -> dateTime.format(DateTimeFormatter.ofPattern("EEE, d MMM · h:mm a", Locale.getDefault()))
    }
}
