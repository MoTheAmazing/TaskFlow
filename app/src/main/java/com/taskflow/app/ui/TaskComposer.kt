package com.taskflow.app.ui

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.window.PopupProperties
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardActions
import com.taskflow.app.core.data.Priority
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.nlp.NaturalLanguageParser
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskComposer(
    task: Task?,
    initialCategory: String,
    projectOptions: List<String>,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (String, String, String, Priority, Long?, Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val parser = remember { NaturalLanguageParser() }
    val titleFocusRequester = remember { FocusRequester() }
    var text by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var description by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var category by remember(task?.id, initialCategory) { mutableStateOf(task?.category ?: initialCategory) }
    var priority by remember(task?.id) { mutableStateOf(task?.priority ?: Priority.NONE) }
    var selectedDueAt by remember(task?.id) { mutableStateOf(task?.dueAt) }
    var selectedHasDueTime by remember(task?.id) { mutableStateOf(task?.hasDueTime ?: false) }
    var manualDueOverride by remember(task?.id) { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var scheduleMenuExpanded by remember { mutableStateOf(false) }
    var projectMenuExpanded by remember(task?.id) { mutableStateOf(false) }
    var priorityMenuExpanded by remember { mutableStateOf(false) }
    val parsed = remember(text) { parser.parse(text) }
    val parsedDueAt = if (manualDueOverride) {
        selectedDueAt
    } else if (parsed.dueAt != null && text != task?.title) {
        parsed.dueAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } else {
        selectedDueAt
    }
    val parsedHasDueTime = if (manualDueOverride) {
        selectedHasDueTime
    } else if (parsed.dueAt != null && text != task?.title) {
        parsed.recognizedTime
    } else {
        task?.hasDueTime ?: selectedHasDueTime
    }
    val displayTitle = parsed.title.ifBlank { text.trim() }
    // Highlight the date/time phrase the parser consumed, in place, so it
    // doesn't read as part of the title. Only while the parsed date is the
    // one in effect (not manually overridden, not the untouched edit title).
    val highlightRanges = if (!manualDueOverride && parsed.dueAt != null && text != task?.title) {
        parsed.matchedRanges
    } else {
        emptyList()
    }
    val dateHighlight = remember(highlightRanges, colors.primary, colors.primaryContainer) {
        VisualTransformation { input ->
            val annotated = buildAnnotatedString {
                append(input.text)
                highlightRanges.forEach { range ->
                    val start = range.first.coerceIn(0, input.text.length)
                    val end = (range.last + 1).coerceIn(start, input.text.length)
                    if (end > start) {
                        addStyle(
                            SpanStyle(
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold,
                                background = colors.primaryContainer.copy(alpha = 0.65f),
                            ),
                            start,
                            end,
                        )
                    }
                }
            }
            TransformedText(annotated, OffsetMapping.Identity)
        }
    }

    // In-window sheet (not ModalBottomSheet): the composer lives in the
    // activity window, so the keyboard inset animates in the same window
    // as the sheet instead of resizing a separate dialog window, which
    // made the keyboard twitch on dismiss.
    var sheetVisible by remember(task?.id, initialCategory) { mutableStateOf(false) }
    var closing by remember(task?.id, initialCategory) { mutableStateOf(false) }
    var pendingAction by remember(task?.id, initialCategory) { mutableStateOf<(() -> Unit)?>(null) }
    val dragOffset = remember(task?.id, initialCategory) { Animatable(0f) }
    val composerScope = rememberCoroutineScope()

    // Animate out first, then run the captured action exactly once.
    // `closing` guards against double-taps / re-entrant dismissals.
    val closeSheet: (() -> Unit) -> Unit = { action ->
        if (!closing) {
            closing = true
            pendingAction = action
            sheetVisible = false
        }
    }
    val dismissSheet: () -> Unit = { closeSheet(onDismiss) }
    val saveTask: () -> Unit = {
        val finalTitle = parsed.title.ifBlank { text.trim() }
        if (finalTitle.isNotBlank() && !closing) {
            view.confirmHaptic()
            val capturedDescription = description
            val capturedCategory = category
            val capturedPriority = priority
            val capturedDueAt = parsedDueAt
            val capturedHasDueTime = parsedHasDueTime
            closeSheet {
                onSave(
                    finalTitle,
                    capturedDescription,
                    capturedCategory,
                    capturedPriority,
                    capturedDueAt,
                    capturedHasDueTime,
                )
            }
        }
    }
    val deleteTask: () -> Unit = {
        view.rejectHaptic()
        closeSheet(onDelete)
    }

    LaunchedEffect(task?.id, initialCategory) {
        sheetVisible = true
        delay(180)
        titleFocusRequester.requestFocus()
        keyboardController?.show()
    }
    // Fire the pending action once the exit animation has finished.
    // The parent keeps this composable mounted until then because
    // showComposer only flips inside the action itself.
    LaunchedEffect(closing) {
        if (closing) {
            delay(300)
            val action = pendingAction
            pendingAction = null
            if (action != null) action() else onDismiss()
        }
    }
    BackHandler(enabled = !closing) { dismissSheet() }


    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = sheetVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isBlurEnabled(LocalContext.current)) 0.20f else 0.32f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = dismissSheet,
                    ),
            )
        }
        AnimatedVisibility(
            visible = sheetVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding(),
            enter = slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it } +
                fadeIn(tween(220)),
            exit = slideOutVertically(tween(280, easing = FastOutSlowInEasing)) { it } +
                fadeOut(tween(200)),
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = colors.surface,
                contentColor = colors.onSurface,
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .offset { IntOffset(0, dragOffset.value.roundToInt()) },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Drag handle: swipe down past the threshold to dismiss.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .draggable(
                                orientation = Orientation.Vertical,
                                state = rememberDraggableState { delta ->
                                    composerScope.launch {
                                        dragOffset.snapTo(
                                            (dragOffset.value + delta).coerceAtLeast(0f),
                                        )
                                    }
                                },
                                onDragStopped = { velocity ->
                                    if (dragOffset.value > 120f || velocity > 900f) {
                                        dismissSheet()
                                    } else {
                                        dragOffset.animateTo(0f, tween(220))
                                    }
                                },
                            )
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(colors.outline.copy(alpha = 0.6f)),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Content softens as it scrolls under the drag handle.
                            .topProgressiveBlur(isBlurEnabled(LocalContext.current), maxRadius = 12.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(titleFocusRequester),
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp,
                    color = colors.onSurface,
                ),
                cursorBrush = SolidColor(colors.primary),
                visualTransformation = dateHighlight,
                minLines = 1,
                maxLines = 2,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (text.isNotBlank()) saveTask() else keyboardController?.hide()
                    },
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (text.isEmpty()) {
                            Text(
                                "What needs doing?",
                                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        }
                        innerTextField()
                    }
                },
            )
            BasicTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                minLines = 1,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (description.isEmpty()) {
                            Text(
                                "Add a note…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant.copy(alpha = 0.65f),
                            )
                        }
                        innerTextField()
                    }
                },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box {
                    val scheduleLabel = parsedDueAt?.let {
                        val local = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                        val dateLabel = when (local.toLocalDate()) {
                            LocalDate.now() -> "Today"
                            LocalDate.now().plusDays(1) -> "Tmrw"
                            else -> local.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
                        }
                        if (parsedHasDueTime) {
                            val timeLabel = local.format(
                                DateTimeFormatter.ofPattern(
                                    if (local.minute == 0) "ha" else "h:mma",
                                    Locale.getDefault(),
                                ),
                            ).lowercase(Locale.getDefault())
                            "$dateLabel $timeLabel"
                        } else {
                            dateLabel
                        }
                    } ?: "Schedule"
                    ComposerChip(
                        label = scheduleLabel,
                        width = 148.dp,
                        icon = Icons.Outlined.CalendarMonth,
                        selected = parsedDueAt != null,
                        expanded = scheduleMenuExpanded,
                        onClick = {
                            scheduleMenuExpanded = true
                        },
                    )
                    DropdownMenu(
                        expanded = scheduleMenuExpanded,
                        onDismissRequest = { scheduleMenuExpanded = false },
                        modifier = Modifier.widthIn(min = 208.dp),
                        shape = MaterialTheme.shapes.large,
                        properties = blurredPopupProperties(),
                    ) {
                        listOf(
                            "Today" to LocalDate.now(),
                            "Tomorrow" to LocalDate.now().plusDays(1),
                            "In a week" to LocalDate.now().plusWeeks(1),
                            "In a month" to LocalDate.now().plusMonths(1),
                        ).forEach { (label, date) ->
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text(label) },
                                leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                                onClick = {
                                    view.tickHaptic()
                                    selectedDueAt = LocalDateTime.of(date, LocalTime.MIDNIGHT)
                                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                    selectedHasDueTime = false
                                    manualDueOverride = true
                                    scheduleMenuExpanded = false
                                },
                            )
                        }
                        DropdownMenuItem(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            text = { Text("Choose date") },
                            leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                            onClick = {
                                scheduleMenuExpanded = false
                                showDatePicker = true
                            },
                        )
                        DropdownMenuItem(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            text = { Text(if (parsedHasDueTime) "Change time" else "Add time") },
                            leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                            onClick = {
                                scheduleMenuExpanded = false
                                val existing = if (parsedHasDueTime) {
                                    parsedDueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
                                } else {
                                    null
                                } ?: LocalTime.of(9, 0)
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute ->
                                        val date = parsedDueAt?.let {
                                            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                                        } ?: LocalDate.now()
                                        selectedDueAt = LocalDateTime.of(date, LocalTime.of(hour, minute))
                                            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                                        selectedHasDueTime = true
                                        manualDueOverride = true
                                        if (parsedDueAt == null && text.isNotBlank()) {
                                            text = "${text.trim()} today"
                                        }
                                    },
                                    existing.hour,
                                    existing.minute,
                                    false,
                                ).show()
                            },
                        )
                        if (parsedDueAt != null) {
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text("Remove schedule") },
                                leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                                onClick = {
                                    view.tickHaptic()
                                    text = displayTitle
                                    selectedDueAt = null
                                    selectedHasDueTime = false
                                    manualDueOverride = true
                                    scheduleMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                Box {
                    ComposerChip(
                        label = category,
                        width = 148.dp,
                        icon = Icons.Outlined.FolderOpen,
                        selected = category != initialCategory,
                        expanded = projectMenuExpanded,
                        onClick = {
                            projectMenuExpanded = true
                        },
                    )
                    DropdownMenu(
                        expanded = projectMenuExpanded,
                        onDismissRequest = { projectMenuExpanded = false },
                        modifier = Modifier.widthIn(min = 192.dp),
                        shape = MaterialTheme.shapes.large,
                        properties = blurredPopupProperties(),
                    ) {
                        projectOptions.forEach { project ->
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text(project) },
                                onClick = {
                                    view.tickHaptic()
                                    category = project
                                    projectMenuExpanded = false
                                },
                            )
                        }
                    }
                }
                Box {
                    val priorityDot = when (priority) {
                        Priority.NONE -> colors.outline
                        Priority.HIGH -> colors.error
                        Priority.MEDIUM -> colors.secondary
                        Priority.LOW -> colors.primary
                    }
                    ComposerChip(
                        width = 148.dp,
                        label = if (priority == Priority.NONE) {
                            "Priority"
                        } else {
                            priority.name.lowercase().replaceFirstChar { it.uppercase() }
                        },
                        dotColor = priorityDot,
                        selected = priority != Priority.NONE,
                        expanded = priorityMenuExpanded,
                        onClick = {
                            priorityMenuExpanded = true
                        },
                    )
                    DropdownMenu(
                        expanded = priorityMenuExpanded,
                        onDismissRequest = { priorityMenuExpanded = false },
                        modifier = Modifier.widthIn(min = 176.dp),
                        shape = MaterialTheme.shapes.large,
                        properties = blurredPopupProperties(),
                    ) {
                        Priority.values().forEach { option ->
                            DropdownMenuItem(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                text = { Text(option.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                onClick = {
                                    view.tickHaptic()
                                    priority = option
                                    priorityMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (task != null) {
                    IconButton(onClick = deleteTask) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = "Delete task",
                            tint = colors.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    "Enter saves",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (task != null) 2.dp else 0.dp),
                )
                Button(
                    onClick = saveTask,
                    enabled = text.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Text(
                        if (task == null) "Add task" else "Save changes",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                    }
                }
            }
        }
    }
    }

    if (showDatePicker) {
        val initialDate = parsedDueAt?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate?.atStartOfDay(ZoneId.of("UTC"))?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            properties = blurredDialogProperties(),
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                            val time = if (parsedHasDueTime) {
                                parsedDueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
                            } else {
                                null
                            } ?: LocalTime.MIDNIGHT
                            selectedDueAt = LocalDateTime.of(date, time)
                                .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                            selectedHasDueTime = parsedHasDueTime
                            manualDueOverride = true
                        }
                        showDatePicker = false
                    },
                ) { Text("Set date") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancel") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ComposerChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    dotColor: Color? = null,
    selected: Boolean = false,
    expanded: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceVariant.copy(alpha = 0.55f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurface,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary.copy(alpha = 0.5f) else colors.outline.copy(alpha = 0.5f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipBorder",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.primary,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "composerChipIconTint",
    )
    val animatedDotColor by animateColorAsState(
        targetValue = dotColor ?: Color.Transparent,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "composerChipDotColor",
    )
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "composerChipArrowRotation",
    )
    Surface(
        onClick = onClick,
        color = containerColor,
        contentColor = contentColor,
        shape = CircleShape,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .width(width)
            .height(44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(animatedDotColor),
                )
            } else if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
            }
            AnimatedContent(
                modifier = Modifier.weight(1f).height(20.dp),
                contentAlignment = Alignment.CenterStart,
                targetState = label,
                transitionSpec = {
                    (fadeIn(tween(150)) + slideInVertically(tween(190, easing = FastOutSlowInEasing)) { it / 3 })
                        .togetherWith(fadeOut(tween(110)) + slideOutVertically(tween(150)) { -it / 3 })
                },
                label = "composerChipLabel",
            ) { visibleLabel ->
                Text(
                    visibleLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = 14.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(arrowRotation),
            )
        }
    }
}
