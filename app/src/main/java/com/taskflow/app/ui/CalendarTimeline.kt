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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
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
): List<CalendarEvent> {
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val events = produceState(
        initialValue = emptyList<CalendarEvent>(),
        startDate,
        endDateExclusive,
        enabled,
        zone,
    ) {
        value = emptyList()
        value = if (enabled) {
            withContext(Dispatchers.IO) {
                CalendarEventReader(context).read(startDate, endDateExclusive, zone)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = when (entry) {
                            is CalendarTimelineEntry.TaskEntry -> entry.task.timelineTimeLabel()
                            is CalendarTimelineEntry.EventEntry -> entry.event.timelineTimeLabel()
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .width(72.dp)
                            .padding(top = 16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    when (entry) {
                        is CalendarTimelineEntry.TaskEntry -> TaskCard(
                            task = entry.task,
                            onComplete = { onComplete(entry.task) },
                            onClick = { onEdit(entry.task) },
                            onDelete = { onDelete(entry.task) },
                            compact = true,
                            modifier = Modifier.weight(1f),
                        )
                        is CalendarTimelineEntry.EventEntry -> CalendarEventCard(
                            event = entry.event,
                            onClick = { onOpenEvent(entry.event) },
                            modifier = Modifier.weight(1f),
                        )
                    }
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
            contentDescription = "Calendar event: ${event.title.ifBlank { "Untitled event" }}. Opens in calendar."
        },
        shape = MaterialTheme.shapes.extraLarge,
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
                    "Calendar event · Opens in calendar",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

private fun Task.timelineTimeLabel(): String =
    if (hasDueTime && dueAt != null) {
        DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
            .format(java.time.Instant.ofEpochMilli(dueAt).atZone(ZoneId.systemDefault()))
    } else {
        "No time"
    }

private fun CalendarEvent.timelineTimeLabel(): String {
    if (allDay) return "All day"
    return DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
        .format(java.time.Instant.ofEpochMilli(startMillis).atZone(ZoneId.systemDefault()))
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
