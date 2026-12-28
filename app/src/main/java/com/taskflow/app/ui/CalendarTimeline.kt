package com.taskflow.app.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taskflow.app.core.calendar.CalendarEvent
import com.taskflow.app.core.calendar.CalendarEventReader
import com.taskflow.app.core.calendar.CalendarTimelineEntry
import com.taskflow.app.core.data.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun rememberCalendarEvents(
    startDate: LocalDate,
    endDateExclusive: LocalDate,
    enabled: Boolean,
    hiddenCalendarIds: Set<Long> = emptySet(),
): List<CalendarEvent> {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    // Re-read on resume: adding/editing an event in the calendar app
    // and coming back should show it without restarting TaskFlow.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        onPauseOrDispose { }
    }
    val events = produceState(
        initialValue = emptyList<CalendarEvent>(),
        startDate,
        endDateExclusive,
        enabled,
        hiddenCalendarIds,
        zone,
        resumeTick,
    ) {
        // Keep previous events while the new range loads: resetting to
        // empty made dots/timeline flash out and back on week switches.
        value = if (enabled) {
            withContext(Dispatchers.IO) {
                CalendarEventReader(context).read(startDate, endDateExclusive, zone)
                    .filter { it.calendarId !in hiddenCalendarIds }
            }
        } else {
            emptyList()
        }
    }
    return events.value
}

@Composable
internal fun CalendarTimeline(
    entries: List<CalendarTimelineEntry>,
    onComplete: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onOpenEvent: (CalendarEvent) -> Unit,
    emptyTitle: String,
    emptyMessage: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (entries.isEmpty()) {
            EmptyState(
                icon = Icons.Rounded.CalendarMonth,
                title = emptyTitle,
                message = emptyMessage,
            )
        } else {
            entries.forEach { entry ->
                // Full-width cards; time lives inside the card (task due
                // chip / event subtitle), no side gutter.
                when (entry) {
                    is CalendarTimelineEntry.TaskEntry -> TaskCard(
                        task = entry.task,
                        onComplete = { onComplete(entry.task) },
                        onClick = { onEdit(entry.task) },
                        onDelete = { onDelete(entry.task) },
                        compact = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    is CalendarTimelineEntry.EventEntry -> CalendarEventCard(
                        event = entry.event,
                        onClick = { onOpenEvent(entry.event) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun CalendarOptInCard(onEnable: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceBright),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(22.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Connect your calendar", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Show device calendar events here. TaskFlow only reads events and never changes them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Button(
                    onClick = onEnable,
                    modifier = Modifier.padding(top = 4.dp),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text("Allow calendar access")
                }
            }
        }
    }
}

@Composable
private fun CalendarEventCard(
    event: CalendarEvent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val tint = event.color?.let(::Color) ?: colors.primary
    val background = tint.copy(alpha = 0.14f).compositeOver(colors.surfaceBright)
    Card(
        onClick = onClick,
        modifier = modifier.semantics {
            contentDescription = "Calendar event: ${event.title.ifBlank { "Untitled event" }}, ${event.timelineTimeLabel()}. Opens in calendar."
        },
        // Same large (24dp) radius as the task cards beside it in
        // the timeline; extraLarge made events look like a different
        // component family.
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    event.title.ifBlank { "Untitled event" },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${event.timelineTimeLabel()} · Calendar event",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

private fun CalendarEvent.timelineTimeLabel(): String {
    if (allDay) return "All day"
    val formatter = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    val zone = ZoneId.systemDefault()
    val startAt = java.time.Instant.ofEpochMilli(startMillis).atZone(zone)
    val endAt = java.time.Instant.ofEpochMilli(endMillis).atZone(zone)
    val start = formatter.format(startAt)
    if (endMillis <= startMillis) return start
    val end = formatter.format(endAt)
    // Multi-day events name the end day; "9:00 AM – 5:00 PM" alone
    // reads as same-day for a three-day trip.
    return if (endAt.toLocalDate() == startAt.toLocalDate()) {
        "$start – $end"
    } else {
        val dayFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
        "$start – ${dayFormatter.format(endAt)}, $end"
    }
}

internal fun openCalendarEvent(context: Context, event: CalendarEvent) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setData(CalendarEventReader(context).eventUri(event))
        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startMillis)
        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, event.endMillis)
    try {
        context.startActivity(intent)
    } catch (exception: android.content.ActivityNotFoundException) {
        Toast.makeText(context, "No calendar app is available to open this event.", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Open the default calendar app's new-event screen preset to [date]
 * (9-10am that day). ACTION_INSERT on the Events URI is the standard
 * hand-off; no calendar write permission needed, the calendar app
 * owns saving.
 */
internal fun openNewCalendarEvent(context: Context, date: LocalDate) {
    val zone = ZoneId.systemDefault()
    val begin = date.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(android.provider.CalendarContract.Events.CONTENT_URI)
        .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
        .putExtra(
            android.provider.CalendarContract.EXTRA_EVENT_END_TIME,
            begin + 60 * 60 * 1000L,
        )
    try {
        context.startActivity(intent)
    } catch (exception: android.content.ActivityNotFoundException) {
        Toast.makeText(context, "No calendar app is available to add an event.", Toast.LENGTH_SHORT).show()
    }
}
