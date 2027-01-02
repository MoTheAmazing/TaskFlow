package com.taskflow.app.ui

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskflow.app.core.data.MAX_REPEAT_INTERVAL
import com.taskflow.app.core.data.MIN_REPEAT_INTERVAL
import com.taskflow.app.core.data.Priority
import com.taskflow.app.core.data.RepeatFrequency
import com.taskflow.app.core.data.Task
import com.taskflow.app.core.data.formatRepeatLabel
import com.taskflow.app.core.data.normalizeRepeatInterval
import com.taskflow.app.core.nlp.NaturalLanguageParser
import com.taskflow.app.ui.theme.projectColors
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Schedule state after picking a repeat frequency in the composer. */
internal data class ComposerSchedulePick(
    val dueAt: Long?,
    val hasDueTime: Boolean,
    val repeatFrequency: RepeatFrequency,
    val repeatInterval: Int,
)

/**
 * Resolves a repeat-frequency pick against the schedule currently
 * shown (which may come from a live parsed phrase like "every
 * monday", not from the stored/manual fields). Turning repeat off
 * keeps the shown due date/time as a one-off instead of dropping it;
 * turning it on snapshots the shown date/time, or defaults to today
 * (date-only) when there is no date yet. The interval resets when
 * repeat goes off and is kept when switching between frequencies.
 */
internal fun composerRepeatPick(
    currentDueAt: Long?,
    currentHasDueTime: Boolean,
    currentInterval: Int,
    frequency: RepeatFrequency,
    todayStartMillis: Long,
): ComposerSchedulePick = when {
    frequency == RepeatFrequency.NONE -> ComposerSchedulePick(
        dueAt = currentDueAt,
        hasDueTime = currentDueAt != null && currentHasDueTime,
        repeatFrequency = RepeatFrequency.NONE,
        repeatInterval = 1,
    )
    currentDueAt == null -> ComposerSchedulePick(
        dueAt = todayStartMillis,
        hasDueTime = false,
        repeatFrequency = frequency,
        repeatInterval = normalizeRepeatInterval(currentInterval),
    )
    else -> ComposerSchedulePick(
        dueAt = currentDueAt,
        hasDueTime = currentHasDueTime,
        repeatFrequency = frequency,
        repeatInterval = normalizeRepeatInterval(currentInterval),
    )
}

/**
 * Retained new-task draft: dismissing the composer (scrim, back, drag)
 * keeps what was typed and restores it silently next open. Saving clears
 * it. Edit mode never touches the draft.
 */
private object ComposerDraft {
    var text: String = ""
    var description: String = ""
    var category: String? = null
    var priority: Priority = Priority.NONE
    var dueAt: Long? = null
    var hasDueTime: Boolean = false
    var repeatFrequency: RepeatFrequency = RepeatFrequency.NONE
    var repeatInterval: Int = 1
    var manualDueOverride: Boolean = false

    fun clear() {
        text = ""
        description = ""
        category = null
        priority = Priority.NONE
        dueAt = null
        hasDueTime = false
        repeatFrequency = RepeatFrequency.NONE
        repeatInterval = 1
        manualDueOverride = false
    }
}


/** Shared morph state: host (FAB/nav) and composer read one progress. */
internal class ComposerMorphState {
    val progress = Animatable(0f)
    var originRect by mutableStateOf<Rect?>(null)
    var originIsFab by mutableStateOf(true)
    // Nominal corner radius of the origin surface (FAB/card 24dp,
    // momentum next-up row 12dp) so the morph clip starts from the
    // exact corner the tapped surface was wearing.
    var originCornerRadius by mutableStateOf(24.dp)
    // Exact colour of a non-card origin (momentum next-up row);
    // morph lerps from/to it so close lands seamlessly.
    var originColor by mutableStateOf<Color?>(null)
    var fabRect by mutableStateOf<Rect?>(null)
    // Input lockout: true while a morph is animating or the IME
    // inset is still moving. FAB/scrim toggles are ignored while
    // locked (Muhammad's suggestion: FAB should not accept taps
    // until the animation is done) — spam taps simply do nothing
    // instead of reversing a half-finished keyboard/morph.
    var inputLocked by mutableStateOf(false)
}
internal val LocalComposerMorph = compositionLocalOf<ComposerMorphState?> { null }

private fun morphFraction(p: Float, start: Float, end: Float): Float {
    // Smoothstep easing: staggered content/colour/corner changes ease
    // in and out instead of starting/stopping abruptly at the window
    // edges, which read as kinks in the morph.
    val t = ((p - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun TaskComposer(
    visibleState: State<Boolean>,
    task: Task?,
    initialCategory: String,
    // Shortcut/deep-link prefill, applied once per prefillRequestId
    // in new-task mode only. Prefilling never saves: the user still
    // reviews and taps Add task (or dismisses, keeping the draft).
    prefillTitle: String? = null,
    prefillCategory: String? = null,
    prefillDate: String? = null,
    prefillPriority: Priority? = null,
    prefillRequestId: Long = 0L,
    projectOptions: List<String>,
    onDismiss: () -> Unit,
    // FAB tap semantics, for re-open taps intercepted by the
    // scrim/gate during exit (they sit above the real FAB).
    onReopen: () -> Unit = {},
    onDelete: () -> Unit,
    onSave: (String, String, String, Priority, Long?, Boolean, RepeatFrequency, Int) -> Unit,
) {
    val visible by visibleState
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    // Fields stay focusable through the exit slide (so a spam re-open
    // keeps focus + keyboard), then become non-focusable once fully
    // closed. Without this the hidden title field kept focus forever
    // and Android restored the IME whenever the app regained window
    // focus — keyboard appearing out of nowhere on return to the app.
    var fieldsFocusable by remember { mutableStateOf(false) }
    var titleFocused by remember { mutableStateOf(false) }
    val parser = remember { NaturalLanguageParser() }
    val titleFocusRequester = remember { FocusRequester() }
    val descriptionFocusRequester = remember { FocusRequester() }
    val isNew = task == null

    var text by rememberSaveable(task?.id) {
        mutableStateOf(task?.title ?: ComposerDraft.text)
    }
    var description by rememberSaveable(task?.id) {
        mutableStateOf(task?.description ?: ComposerDraft.description)
    }
    var category by rememberSaveable(task?.id, initialCategory) {
        mutableStateOf(task?.category ?: ComposerDraft.category ?: initialCategory)
    }
    var priority by rememberSaveable(task?.id) {
        mutableStateOf(task?.priority ?: ComposerDraft.priority)
    }
    var selectedDueAt by rememberSaveable(task?.id) {
        mutableStateOf(task?.dueAt ?: ComposerDraft.dueAt)
    }
    var selectedHasDueTime by rememberSaveable(task?.id) {
        mutableStateOf(task?.hasDueTime ?: ComposerDraft.hasDueTime)
    }
    var selectedRepeatFrequency by rememberSaveable(task?.id) {
        mutableStateOf(task?.repeatFrequency ?: ComposerDraft.repeatFrequency)
    }
    var selectedRepeatInterval by rememberSaveable(task?.id) {
        mutableStateOf(task?.repeatInterval ?: ComposerDraft.repeatInterval)
    }
    var manualDueOverride by rememberSaveable(task?.id) {
        mutableStateOf(if (isNew) ComposerDraft.manualDueOverride else false)
    }
    var noteExpanded by rememberSaveable(task?.id) {
        mutableStateOf(description.isNotBlank())
    }
    // A plain New task shortcut carries no title, so a retained
    // draft survives it; only an explicit prefill replaces the text.
    LaunchedEffect(prefillRequestId) {
        if (prefillRequestId == 0L || !isNew) return@LaunchedEffect
        prefillTitle?.takeIf { it.isNotBlank() }?.let { title ->
            text = title
            ComposerDraft.text = title
        }
        prefillCategory?.takeIf { it.isNotBlank() }?.let { project ->
            category = project
            ComposerDraft.category = project
        }
        prefillPriority?.let {
            priority = it
            ComposerDraft.priority = it
        }
        // Date param: ISO date/datetime, or natural language
        // ("tomorrow 5pm") via the same NLP parser as typed titles.
        // Applied as a manual pick so it wins over title parsing;
        // still only a prefill — saving needs the Add task tap.
        prefillDate?.takeIf { it.isNotBlank() }?.let { raw ->
            val zone = ZoneId.systemDefault()
            val iso = runCatching {
                LocalDateTime.parse(raw.trim())
            }.getOrNull() ?: runCatching {
                LocalDate.parse(raw.trim()).atStartOfDay()
            }.getOrNull()
            val parsedDate = iso ?: parser.parse("task $raw").dueAt
            if (parsedDate != null) {
                val hasTime = iso?.let { it.toLocalTime() != java.time.LocalTime.MIDNIGHT }
                    ?: parser.parse("task $raw").recognizedTime
                selectedDueAt = parsedDate.atZone(zone).toInstant().toEpochMilli()
                selectedHasDueTime = hasTime
                manualDueOverride = true
                ComposerDraft.dueAt = selectedDueAt
                ComposerDraft.hasDueTime = hasTime
                ComposerDraft.manualDueOverride = true
            }
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var scheduleMenuExpanded by remember { mutableStateOf(false) }
    var scheduleTimeMode by remember { mutableStateOf(false) }
    var scheduleRepeatMode by remember { mutableStateOf(false) }
    var projectMenuExpanded by remember { mutableStateOf(false) }
    var priorityMenuExpanded by remember { mutableStateOf(false) }
    val anyMenuOpen = scheduleMenuExpanded || projectMenuExpanded || priorityMenuExpanded

    val parsed = remember(text) { parser.parse(text) }
    // The parser only drives the schedule while its phrase is live:
    // untouched edit titles keep their stored due date, manual picks win
    // until the user types again (last action wins).
    val parseLive = !manualDueOverride && parsed.dueAt != null && text != task?.title
    val effectiveDueAt = if (parseLive) {
        parsed.dueAt!!.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } else {
        selectedDueAt
    }
    val effectiveHasDueTime = if (parseLive) parsed.recognizedTime else selectedHasDueTime
    val effectiveRepeatFrequency = if (effectiveDueAt == null) {
        RepeatFrequency.NONE
    } else if (parseLive && parsed.repeatFrequency != RepeatFrequency.NONE) {
        parsed.repeatFrequency
    } else {
        selectedRepeatFrequency
    }
    val effectiveRepeatInterval = if (effectiveRepeatFrequency == RepeatFrequency.NONE) {
        1
    } else if (parseLive && parsed.repeatFrequency != RepeatFrequency.NONE) {
        parsed.repeatInterval
    } else {
        normalizeRepeatInterval(selectedRepeatInterval)
    }
    val finalTitle = if (parseLive) parsed.title else text.trim()
    val canSave = finalTitle.isNotBlank()
    val highlightRanges = if (parseLive) parsed.matchedRanges else emptyList()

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
                                background = colors.primaryContainer,
                                textDecoration = TextDecoration.Underline,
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
    var titleLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    // In-window sheet (not ModalBottomSheet): keyboard inset animates in
    // the same window as the sheet, avoiding the dismiss twitch.
    //
    // ONE Animatable drives morph progress (0 = origin, 1 = sheet).
    // Re-opening mid-exit reverses the same spring from wherever it
    // is, keeping velocity. Sheet unmounts only fully closed.
    val morphState = LocalComposerMorph.current
    val sheetProgress = morphState?.progress ?: remember { Animatable(0f) }
    var morphOrigin by remember { mutableStateOf<Rect?>(null) }
    var morphFromFab by remember { mutableStateOf(true) }
    var morphOriginCornerRadius by remember { mutableStateOf(24.dp) }
    var morphOriginColor by remember { mutableStateOf<Color?>(null) }
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    // REDO (overnight): ime-anchored layout + clip morph. The sheet
    // is laid out once at final size, anchored above the keyboard by
    // imePadding(), so its bottom edge IS the current IME top every
    // frame by construction. Only drawing animates: a clip rect
    // lerps origin (FAB/card) -> sheet bounds, colour/content fade
    // in. No predicted IME height, no target rect, no grace window:
    // those caused the blue flash, gap above keyboard, keyboard
    // closing late, and run-to-run inconsistency.
    var sheetBounds by remember { mutableStateOf<Rect?>(null) }
    var dragJob by remember { mutableStateOf<Job?>(null) }
    val dragOffset = remember { Animatable(0f) }
    // Downward fling velocity (progress/sec, negative) captured at
    // drag release and handed into the morph spring by the driver
    // below, so a flick-dismiss leaves at finger speed instead of
    // restarting the exit from a standstill. Consumed (reset to 0)
    // by the close branch; other close paths never set it.
    var dragDismissVelocity by remember { mutableStateOf(0f) }
    val composerScope = rememberCoroutineScope()
    val dragThresholdPx = with(density) { 72.dp.toPx() }
    var dragTickFired by remember { mutableStateOf(false) }

    fun retainDraft() {
        if (!isNew) return
        ComposerDraft.text = text
        ComposerDraft.description = description
        ComposerDraft.category = category
        ComposerDraft.priority = priority
        ComposerDraft.dueAt = selectedDueAt
        ComposerDraft.hasDueTime = selectedHasDueTime
        ComposerDraft.repeatFrequency = selectedRepeatFrequency
        ComposerDraft.repeatInterval = selectedRepeatInterval
        ComposerDraft.manualDueOverride = manualDueOverride
    }

    // Close intent is reported immediately; the host flips `visible` and
    // the progress spring runs the exit. No fixed dismiss timer.
    val closeSheet: (() -> Unit) -> Unit = { action ->
        if (visible) action()
    }
    val dismissSheet: () -> Unit = {
        retainDraft()
        closeSheet(onDismiss)
    }
    val saveTask: () -> Unit = {
        if (canSave && visible) {
            view.confirmHaptic()
            if (isNew) ComposerDraft.clear()
            val capturedDescription = description.trim()
            val capturedCategory = category
            val capturedPriority = priority
            val capturedDueAt = effectiveDueAt
            val capturedHasDueTime = effectiveHasDueTime
            val capturedRepeatFrequency = if (capturedDueAt == null) RepeatFrequency.NONE else effectiveRepeatFrequency
            val capturedRepeatInterval = normalizeRepeatInterval(effectiveRepeatInterval)
            val capturedTitle = finalTitle
            closeSheet {
                onSave(
                    capturedTitle,
                    capturedDescription,
                    capturedCategory,
                    capturedPriority,
                    capturedDueAt,
                    capturedHasDueTime,
                    capturedRepeatFrequency,
                    capturedRepeatInterval,
                )
            }
        }
    }
    val deleteTask: () -> Unit = {
        view.rejectHaptic()
        closeSheet(onDelete)
    }

    fun applyManualDue(dueAt: Long?, hasTime: Boolean) {
        selectedDueAt = dueAt
        selectedHasDueTime = hasTime
        if (dueAt == null) {
            selectedRepeatFrequency = RepeatFrequency.NONE
            selectedRepeatInterval = 1
        }
        manualDueOverride = true
    }

    fun clearSchedule() {
        // Strip a live parsed phrase from the title so it doesn't
        // immediately re-parse; manual schedules leave the title alone.
        if (parseLive) text = parsed.title
        applyManualDue(null, false)
    }

    fun pickRepeatFrequency(frequency: RepeatFrequency) {
        val pick = composerRepeatPick(
            currentDueAt = effectiveDueAt,
            currentHasDueTime = effectiveHasDueTime,
            currentInterval = selectedRepeatInterval,
            frequency = frequency,
            todayStartMillis = LocalDate.now()
                .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
        selectedDueAt = pick.dueAt
        selectedHasDueTime = pick.hasDueTime
        selectedRepeatFrequency = pick.repeatFrequency
        selectedRepeatInterval = pick.repeatInterval
        manualDueOverride = true
    }

    fun pickRepeatInterval(interval: Int) {
        selectedRepeatInterval = normalizeRepeatInterval(interval)
        // Snapshot live parsed date/repeat if user tweaks the interval directly.
        if (parseLive) {
            selectedDueAt = effectiveDueAt
            selectedHasDueTime = effectiveHasDueTime
            selectedRepeatFrequency = effectiveRepeatFrequency
        }
        manualDueOverride = true
    }

    fun pickDate(date: LocalDate) {
        val existingTime = if (effectiveHasDueTime) {
            effectiveDueAt?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
            }
        } else {
            null
        }
        val time = existingTime ?: LocalTime.MIDNIGHT
        // Preserve a live parsed repeat when the user manually adjusts the date.
        if (parseLive && parsed.repeatFrequency != RepeatFrequency.NONE) {
            selectedRepeatFrequency = parsed.repeatFrequency
            selectedRepeatInterval = parsed.repeatInterval
        }
        applyManualDue(
            LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            existingTime != null,
        )
    }

    fun pickTime(time: LocalTime?) {
        val date = effectiveDueAt?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        } ?: LocalDate.now()
        if (parseLive && parsed.repeatFrequency != RepeatFrequency.NONE) {
            selectedRepeatFrequency = parsed.repeatFrequency
            selectedRepeatInterval = parsed.repeatInterval
        }
        if (time == null) {
            // Clear time only, keep the date.
            applyManualDue(
                LocalDateTime.of(date, LocalTime.MIDNIGHT)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                false,
            )
        } else {
            applyManualDue(
                LocalDateTime.of(date, time)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                true,
            )
        }
    }

    // Single driver, never cancels on toggle: each flip launches
    // animateTo into the same scope; the Animatable mutex interrupts
    // the previous run carrying velocity into the reversal.
    //
    // Keyboard is decoupled from spam. Hiding/showing the IME on
    // every toggle restarted the system IME animation each tap, and
    // imePadding relayouted the sheet bottom up/down against the
    // reversing clip morph — the OG spam bounce. So a close only
    // *schedules* the keyboard hide: it fires when progress falls
    // below 0.25 (sheet mostly gone, ~120ms into a normal close)
    // or after 160ms, whichever first, and a re-open before then
    // cancels it — during spam the keyboard/focus never move at
    // all. A normal close still reads as keyboard-leaves-with-
    // popup (starts ~120ms in, not the old 350ms+grace linger),
    // and focus is cleared exactly when the hide actually fires,
    // so a settled-closed composer never regains the IME.
    var keyboardJob by remember { mutableStateOf<Job?>(null) }
    // True once a scheduled hide actually fired; a re-open after
    // that must show() again even if the IME is still descending
    // (bottom inset > 0), or the sheet opens keyboardless.
    var keyboardHideFired by remember { mutableStateOf(false) }
    val imeInsets = WindowInsets.ime
    val imeTargetInsets = WindowInsets.imeAnimationTarget
    val visibleState = rememberUpdatedState(visible)
    // Frozen bottom anchor (px), null = follow the real IME inset.
    // Muhammad pinpointed the spam bounce: re-opening while the
    // keyboard is in the last bit of its hide animation. imePadding
    // then reverses direction mid-morph, dragging the sheet bottom
    // (and sheetBounds, hence the clip origin) down then back up —
    // the jump. So once a full IME height is known, the sheet
    // bottom is pinned to that cached height for the whole
    // close/re-open cycle and the keyboard catches up underneath
    // it; we re-sync to the real inset only when settled open
    // (real inset back at the cached height, so no visible step)
    // or settled closed (zero-size sheet). First ever open has no
    // cache and follows the real inset as before.
    var cachedImeHeightPx by remember { mutableStateOf(0) }
    var frozenImeAnchorPx by remember { mutableStateOf<Int?>(null) }
    var anchorJob by remember { mutableStateOf<Job?>(null) }
    var lockJob by remember { mutableStateOf<Job?>(null) }
    // Cache the full IME height while settled open (also tracks
    // keyboard resizes, e.g. emoji panel, while open).
    LaunchedEffect(Unit) {
        snapshotFlow {
            Triple(
                visibleState.value,
                sheetProgress.value >= 0.999f,
                imeInsets.getBottom(density),
            )
        }.collect { (vis, settled, imeBottom) ->
            if (vis && settled && imeBottom > 0) {
                cachedImeHeightPx = imeBottom
            }
        }
    }
    val dismissState = rememberUpdatedState(dismissSheet)
    val onReopenState = rememberUpdatedState(onReopen)
    LaunchedEffect(Unit) {
        snapshotFlow { visibleState.value }.collect { vis ->
            // Lock FAB/scrim toggles until this transition is fully
            // done: morph settled AND keyboard inset settled
            // (ime == imeAnimationTarget; while the keyboard is
            // still rising/descending they differ). 2s cap is a
            // stuck failsafe only — the old 700ms cap could expire
            // mid-animation on a slow keyboard, letting a spam tap
            // reverse a half-finished transition (rare bugged edit
            // morph). Minimum 500ms hold too: ime == target is
            // briefly true before the keyboard even starts moving
            // (hide is scheduled ~160ms into close), so settling
            // alone can unlock too early. The initiating tap
            // already happened, so a normal single open/close is
            // unaffected; drag dismiss, save, delete and back are
            // not gated by this lock.
            lockJob?.cancel()
            // Cold start emits vis=false already settled: no lock.
            val alreadySettledClosed = !vis &&
                sheetProgress.value <= 0.001f &&
                imeInsets.getBottom(density) == 0
            if (!alreadySettledClosed) {
            morphState?.inputLocked = true
            val lockStartMs = System.currentTimeMillis()
            lockJob = launch {
                withTimeoutOrNull(2000L) {
                    snapshotFlow {
                        val p = sheetProgress.value
                        val morphSettled =
                            if (vis) p >= 0.999f else p <= 0.001f
                        morphSettled &&
                            imeInsets.getBottom(density) ==
                            imeTargetInsets.getBottom(density)
                    }.first { it }
                }
                // Minimum hold (see above).
                val elapsed = System.currentTimeMillis() - lockStartMs
                if (elapsed < 500L) delay(500L - elapsed)
                morphState?.inputLocked = false
            }
            }
            if (vis) {
                // Capture origin only near closed; mid-flight
                // re-open keeps the same origin (no teleport).
                // Origin frozen for the whole session: captured
                // once, cleared only after a settled close. The
                // old <0.05 recapture could grab a FAB rect that
                // had shifted (nav drop / keyboard) mid-spam and
                // teleport the clip rect.
                if (morphOrigin == null || sheetProgress.value < 0.05f) {
                    morphOrigin = morphState?.originRect ?: morphState?.fabRect
                    morphFromFab = morphState?.originIsFab ?: true
                    morphOriginCornerRadius = morphState?.originCornerRadius ?: 24.dp
                    morphOriginColor = morphState?.originColor
                }
                // Pin the sheet bottom at the cached full IME
                // height (if known) so a keyboard still descending
                // from the last close — or reversing back up —
                // cannot drag the morph. Re-sync once settled open
                // AND the real inset is back at the cached height;
                // timeout covers a keyboard that comes back at a
                // different height (or not at all).
                anchorJob?.cancel()
                if (cachedImeHeightPx > 0) {
                    frozenImeAnchorPx = cachedImeHeightPx
                    val target = cachedImeHeightPx
                    anchorJob = launch {
                        withTimeoutOrNull(800L) {
                            snapshotFlow {
                                sheetProgress.value >= 0.999f &&
                                    imeInsets.getBottom(density) >= target - 2
                            }.first { it }
                        }
                        if (visibleState.value) {
                            frozenImeAnchorPx = null
                        }
                    }
                }
                // Cancel any pending keyboard hide: spam re-open
                // keeps keyboard + focus exactly where they are.
                keyboardJob?.cancel()
                keyboardJob = null
                fieldsFocusable = true
                dragJob?.cancel()
                dragJob = launch { dragOffset.animatePxTo(0f, Motion.sheetSettle()) }
                launch {
                    withFrameNanos { }
                    if (!visibleState.value) return@launch
                    if (!titleFocused) {
                        runCatching { titleFocusRequester.requestFocus() }
                    }
                    // Only show if actually down (settled close or
                    // manual dismiss); calling show() on an up /
                    // mid-animation IME retargets its animation.
                    if (keyboardHideFired ||
                        imeInsets.getBottom(density) == 0
                    ) {
                        keyboardHideFired = false
                        keyboardController?.show()
                    }
                }
                launch {
                    sheetProgress.animateTo(
                        1f,
                        if (reducedMotion) tween(120) else Motion.morph(),
                    )
                }
            } else {
                // Freeze the anchor for the exit too: the keyboard
                // descends underneath a sheet whose bottom stays
                // put, so a mid-hide re-open (above) never sees the
                // anchor move. Keyboard hide timing is unchanged.
                anchorJob?.cancel()
                if (cachedImeHeightPx > 0) {
                    frozenImeAnchorPx = cachedImeHeightPx
                }
                dragJob?.cancel()
                // Menus are NOT reset here: collapsing an expanded
                // footer pill (animateContentSize) shrinks the sheet
                // height mid-exit, so the morph target jumps while
                // it is reversing — a visible bounce on spam. Reset
                // after the exit settles, below.
                // Schedule (don't fire) the keyboard hide — see
                // driver comment. Re-open cancels this job.
                keyboardJob?.cancel()
                keyboardJob = launch {
                    withTimeoutOrNull(160L) {
                        snapshotFlow { sheetProgress.value }
                            .first { it < 0.25f }
                    }
                    if (!visibleState.value) {
                        keyboardHideFired = true
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                        fieldsFocusable = false
                    }
                }
                launch {
                    // Hand any drag-release fling into the exit spring
                    // (see dragDismissVelocity); with no fling this is
                    // exactly the running velocity, so a mid-open
                    // reversal stays continuous as before.
                    val flingVelocity = dragDismissVelocity
                    dragDismissVelocity = 0f
                    sheetProgress.animateTo(
                        0f,
                        if (reducedMotion) tween(120) else Motion.morph(),
                        initialVelocity = sheetProgress.velocity + flingVelocity,
                    )
                    if (!visibleState.value) {
                        dragOffset.snapTo(0f)
                        morphOrigin = null
                        // Settled closed: sheet is zero-size, safe
                        // to follow the real inset again. A re-open
                        // before the keyboard finishes hiding
                        // re-freezes at the cached height on open.
                        frozenImeAnchorPx = null
                        scheduleMenuExpanded = false
                        projectMenuExpanded = false
                        priorityMenuExpanded = false
                    }
                }
            }
        }
    }
    BackHandler(enabled = visible) { dismissSheet() }

    val blurOn = rememberBlurEnabled()
    val baseScrim = if (blurOn) 0.20f else 0.32f
    // Menu separation is this animated scrim deepening only. The
    // popup window blurBehind/scrim used before applied to the
    // whole window behind the menu — including the sheet itself —
    // and snapped off on selection, flashing the popup shade.
    val menuScrim by animateFloatAsState(
        targetValue = if (anyMenuOpen) baseScrim + 0.10f else baseScrim,
        animationSpec = Motion.fade(200),
        label = "composerMenuScrim",
    )
    // Scrim alpha is computed in the draw phase below (progress read
    // there does not recompose the sheet every frame).

    // Schedule chip pops when a parsed date lands. Springs to the pop
    // and back on one Animatable instead of snapTo(1.08): the snap
    // teleported the scale and killed any running velocity, so a
    // second date landing mid-pop jumped. Retargeting keeps velocity.
    val scheduleChipScale = remember { Animatable(1f) }
    LaunchedEffect(effectiveDueAt) {
        if (effectiveDueAt != null) {
            scheduleChipScale.animateTo(1.08f, Motion.snappy())
            scheduleChipScale.animateTo(1f, Motion.standard())
        }
    }

    Box(modifier = Modifier.fillMaxSize().zIndex(1f)) {
        // Scrim: alpha follows sheet progress. Its tap handler lives
        // for the whole morph (symmetric open/exit), decided per
        // event in the pointer phase — the old clickable was removed
        // the instant close started, while the sheet gate kept
        // consuming, so fast FAB re-open taps were intercepted
        // until the exit settled and spam timing went irregular.
        // Routing: settled closed passes through to FAB/feed;
        // visible tap dismisses; exit tap is consumed as a no-op
        // EXCEPT in FAB bounds, which re-opens immediately.
        var scrimBounds by remember { mutableStateOf<Rect?>(null) }
        // CRITICAL: only attach the scrim pointer handler while the
        // morph is active. A full-screen pointerInput sibling on top
        // of the feed hit-tests first even when it never consumes,
        // so an always-attached handler (preview-188) blocked every
        // tap/swipe in the app while settled closed. Derived
        // boolean flips only on the crossing, not per frame.
        val scrimActive by remember {
            derivedStateOf {
                visibleState.value || sheetProgress.value > 0.001f
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val dragFraction =
                        (dragOffset.value / (dragThresholdPx * 4f)).coerceIn(0f, 1f)
                    val alpha = menuScrim * sheetProgress.value.coerceIn(0f, 1f) *
                        (1f - dragFraction * 0.7f)
                    drawRect(Color.Black.copy(alpha = alpha))
                }
                .onGloballyPositioned { scrimBounds = it.boundsInRoot() }
                .then(
                    if (!scrimActive) Modifier
                    else Modifier.pointerInput(Unit) {
                        // detectTapGestures, not a hand-rolled
                        // awaitPointerEvent loop: the manual loop
                        // (preview-188/189) never delivered a
                        // dismiss on blur-area taps. Tap position
                        // decides: FAB bounds during exit re-opens,
                        // any other tap while visible dismisses.
                        // Sheet sits above scrim, so sheet taps
                        // never reach here.
                        detectTapGestures { offset ->
                            val rootPos = offset + Offset(
                                scrimBounds?.left ?: 0f,
                                scrimBounds?.top ?: 0f,
                            )
                            val inFab = morphState?.fabRect
                                ?.contains(rootPos) == true
                            when {
                                // Locked: transition still running,
                                // ignore toggle taps entirely.
                                morphState?.inputLocked == true ->
                                    Unit
                                inFab && !visibleState.value ->
                                    onReopenState.value()
                                visibleState.value ->
                                    dismissState.value()
                                else -> Unit
                            }
                        }
                    },
                ),
        )
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val rootHeightPx = with(density) { maxHeight.toPx() }
            // Morph clip rect in sheet-local coords. Target is the
            // sheet's real laid-out bounds (ime-anchored, so it rides
            // the keyboard); origin is the FAB/card rect captured at
            // open. Read only in draw/offset lambdas: no recomposition
            // per frame, no predicted keyboard height anywhere.
            fun morphLocalRect(progress: Float, w: Float, h: Float): Rect {
                val target = Rect(0f, 0f, w, h)
                val bounds = sheetBounds
                val origin = morphOrigin?.takeIf {
                    it.width > 0f && it.height > 0f && bounds != null
                }?.translate(-bounds!!.left, -bounds.top)
                    ?: target.translate(0f, h)
                val p = progress.coerceIn(0f, 1f)
                fun lerpF(a: Float, b: Float) = a + (b - a) * p
                return Rect(
                    lerpF(origin.left, target.left),
                    lerpF(origin.top, target.top),
                    lerpF(origin.right, target.right),
                    lerpF(origin.bottom, target.bottom),
                )
            }
            // Sheet is ALWAYS composed. Mounting/unmounting at a
            // progress threshold remeasured content, reset scroll/
            // focus and — with an underdamped spring crossing the
            // threshold twice — remounted a ghost sheet after
            // close. Closed, it draws nothing (draw gate below),
            // clears semantics, fields are non-focusable and the
            // input gate passes touches through.
            val settledClosed by remember {
                derivedStateOf {
                    !visibleState.value && sheetProgress.value <= 0.001f
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    // Settled closed: zero size, so the invisible
                    // sheet neither draws, hit-tests nor blocks the
                    // FAB/feed — without unmounting (state, scroll
                    // and focus survive for the next open). The
                    // derived boolean only flips on the crossing,
                    // so this is not a per-frame layout read.
                    .layout { measurable, constraints ->
                        if (settledClosed) {
                            layout(0, 0) {}
                        } else {
                            val placeable = measurable.measure(constraints)
                            layout(placeable.width, placeable.height) {
                                placeable.place(0, 0)
                            }
                        }
                    }
                    // Bottom edge = IME top by construction when
                    // following the real inset. While frozen, the
                    // bottom is pinned at the cached full IME
                    // height instead (see frozenImeAnchorPx) so a
                    // reversing keyboard cannot drag the morph;
                    // the two are equal at freeze/re-sync moments,
                    // so switching branches never steps.
                    .then(
                        frozenImeAnchorPx?.let { anchorPx ->
                            Modifier.padding(
                                bottom = with(density) { anchorPx.toDp() },
                            )
                        } ?: Modifier.imePadding(),
                    )
                    .onGloballyPositioned { sheetBounds = it.boundsInRoot() }
                    .graphicsLayer {
                        translationY = dragOffset.value
                    }
                    .drawWithContent {
                        val p = sheetProgress.value.coerceIn(0f, 1f)
                        // Settled closed: draw nothing at all. The
                        // clip rect at p=0 is the FAB rect filled
                        // primary — a FAB clone ghost.
                        if (p <= 0.001f) return@drawWithContent
                        val rect = morphLocalRect(p, size.width, size.height)
                        val cornerFraction = morphFraction(p, 0f, 0.6f)
                        val originCorner = morphOriginCornerRadius.toPx()
                        val maxCorner = min(rect.width, rect.height) / 2f
                        val topCorner = (originCorner +
                            (32.dp.toPx() - originCorner) * cornerFraction)
                            .coerceAtMost(maxCorner)
                        val bottomCorner = (originCorner * (1f - cornerFraction))
                            .coerceAtMost(maxCorner)
                        // Normal circular-arc corners, matching the
                        // FAB/card and the sheet's 32dp top corners,
                        // so the clip never pops mid-morph.
                        fun morphPath(r: Rect) = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = r,
                                    topLeft = CornerRadius(topCorner),
                                    topRight = CornerRadius(topCorner),
                                    bottomRight = CornerRadius(bottomCorner),
                                    bottomLeft = CornerRadius(bottomCorner),
                                ),
                            )
                        }
                        // Soft fake shadow following the morph rect
                        // (graphicsLayer elevation would shadow the
                        // full sheet bounds, not the clipped shape).
                        drawPath(
                            morphPath(rect.translate(0f, 6.dp.toPx())),
                            Color.Black.copy(alpha = 0.18f * p),
                        )
                        // Colour settles fast (0-18%): the sheet is
                        // surface-coloured almost immediately, so no
                        // blue flash/blob while geometry catches up.
                        // Sheet matches task-card colour (surface).
                        // Momentum origin lerps from/to its row
                        // colour; card origin already is surface.
                        // Non-FAB origins fade the surface out over
                        // the last 15% so the row/card text beneath
                        // crossfades in instead of popping at p=0.
                        val sheetColor = lerp(
                            when {
                                morphFromFab -> colors.primary
                                morphOriginColor != null -> morphOriginColor!!
                                else -> colors.surface
                            },
                            colors.surface,
                            morphFraction(p, 0f, 0.35f),
                        )
                        drawPath(
                            morphPath(rect),
                            if (morphFromFab) sheetColor else sheetColor.copy(
                                alpha = (p / 0.15f).coerceIn(0f, 1f),
                            ),
                        )
                        clipPath(morphPath(rect)) { this@drawWithContent.drawContent() }
                    }
                    .then(
                        if (visible) Modifier else Modifier.clearAndSetSemantics {},
                    ),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(
                                max = minOf(
                                    640.dp,
                                    with(density) { (rootHeightPx * 0.9f).toDp() },
                                ),
                            )
                            .graphicsLayer {
                                val f = morphFraction(
                                    sheetProgress.value, 0.15f, 0.45f,
                                )
                                alpha = f
                                translationY = (1f - f) * 8.dp.toPx()
                            },
                    ) {
                        // 48dp header zone under the overlaid handle; the
                        // whole zone drags, not just the handle strip.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .draggable(
                                    enabled = visible,
                                    orientation = Orientation.Vertical,
                                    state = rememberDraggableState { delta ->
                                        composerScope.launch {
                                            val next = (dragOffset.value + delta).coerceAtLeast(0f)
                                            dragOffset.snapTo(next)
                                            if (next > dragThresholdPx && !dragTickFired) {
                                                dragTickFired = true
                                                view.tickHaptic()
                                            }
                                            if (next <= dragThresholdPx) dragTickFired = false
                                        }
                                    },
                                    onDragStarted = {
                                        // Re-grabbing mid-settle: the
                                        // finger takes over from the
                                        // offset as it stands; the settle
                                        // spring must not fight the drag.
                                        dragJob?.cancel()
                                        dragJob = null
                                    },
                                    onDragStopped = { velocity ->
                                        dragTickFired = false
                                        // Decide from the projected
                                        // landing (offset + velocity *
                                        // 0.15s), not offset or speed
                                        // alone: a short fast flick
                                        // dismisses, a long drag flicked
                                        // back up settles.
                                        if (Motion.sheetShouldDismiss(
                                                dragOffset.value,
                                                velocity,
                                                dragThresholdPx,
                                            )
                                        ) {
                                            // Convert the fling to
                                            // progress/sec for the morph
                                            // spring (downward only: an
                                            // upward flick that still
                                            // dismisses on offset must not
                                            // push the exit back open).
                                            val sheetHeightPx =
                                                sheetBounds?.height ?: (dragThresholdPx * 4f)
                                            dragDismissVelocity =
                                                if (velocity > 0f && sheetHeightPx > 0f) {
                                                    -(velocity / sheetHeightPx)
                                                        .coerceIn(0f, 4f)
                                                } else {
                                                    0f
                                                }
                                            // Progress + keyboard hide
                                            // close it; drag translation
                                            // stays frozen, driver resets
                                            // it after exit / on re-open.
                                            dismissSheet()
                                        } else {
                                            dragJob?.cancel()
                                            dragJob = composerScope.launch {
                                                // Release velocity seeds
                                                // the settle spring (capped
                                                // so it cannot cross up
                                                // through the keyboard gap);
                                                // a cancelled drag arrives
                                                // here with ~0 velocity and
                                                // settles the same way.
                                                dragOffset.animatePxTo(
                                                    0f,
                                                    Motion.sheetSettle(),
                                                    // Capped: a wild tracker
                                                    // spike must not dive the
                                                    // sheet before it settles.
                                                    releaseVelocity =
                                                        velocity.coerceIn(-1200f, 1200f),
                                                    seedFirstFrame = true,
                                                    capTowardVelocity = true,
                                                )
                                            }
                                        }
                                    },
                                ),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                        ) {
                            if (!isNew) {
                                Text(
                                    "Edit task",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                                )
                            }
                            // Filled title field. Concentric in the
                            // sheet: 32dp top corners - 20dp horizontal
                            // inset = 12dp = extraSmall (was medium/20;
                            // the note field below matches).
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.extraSmall)
                                    .background(colors.surfaceBright)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                BasicTextField(
                                    value = text,
                                    onValueChange = { newText ->
                                        // Typing after a manual pick
                                        // re-arms the parser: last
                                        // action wins.
                                        if (manualDueOverride && newText != text) {
                                            manualDueOverride = false
                                        }
                                        text = newText
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(titleFocusRequester)
                                        .onFocusChanged { titleFocused = it.isFocused }
                                        .focusProperties { canFocus = fieldsFocusable }
                                        .semantics { contentDescription = "Task title" }
                                        .pointerInput(highlightRanges) {
                                            if (highlightRanges.isEmpty()) return@pointerInput
                                            detectTapGestures { position ->
                                                val layout = titleLayout ?: return@detectTapGestures
                                                val offset = layout.getOffsetForPosition(position)
                                                if (highlightRanges.any { offset in it }) {
                                                    // Tap the highlight to
                                                    // un-parse: keep the
                                                    // words, drop the date.
                                                    view.tickHaptic()
                                                    applyManualDue(null, false)
                                                }
                                            }
                                        },
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        color = colors.onSurface,
                                    ),
                                    cursorBrush = SolidColor(colors.primary),
                                    visualTransformation = dateHighlight,
                                    onTextLayout = { titleLayout = it },
                                    minLines = 1,
                                    maxLines = 2,
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences,
                                        imeAction = ImeAction.Done,
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (canSave) saveTask() else keyboardController?.hide()
                                        },
                                    ),
                                    decorationBox = { innerTextField ->
                                        Box {
                                            if (text.isEmpty()) {
                                                Text(
                                                    "What needs doing?",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = colors.onSurfaceVariant,
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                )
                            }
                            // Ghost note row: calm until needed.
                            AnimatedVisibility(
                                visible = !noteExpanded,
                                enter = fadeIn(Motion.fade(160)) + expandVertically(
                                    Motion.standard(),
                                ),
                                exit = fadeOut(Motion.fade(120)) + shrinkVertically(
                                    Motion.standard(),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        // 48dp minimum touch target; the
                                        // padded row alone measured ~44dp.
                                        .heightIn(min = 48.dp)
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .clickable {
                                            noteExpanded = true
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .semantics { contentDescription = "Add a note" },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Notes,
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        "Add a note",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                            }
                            AnimatedVisibility(
                                visible = noteExpanded,
                                enter = fadeIn(Motion.fade(180)) + expandVertically(
                                    Motion.standard(),
                                ),
                                exit = fadeOut(Motion.fade(120)) + shrinkVertically(
                                    Motion.standard(),
                                ),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .clip(MaterialTheme.shapes.extraSmall)
                                        .background(colors.surfaceBright)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .animateContentSize(
                                            Motion.standard(),
                                        ),
                                ) {
                                    BasicTextField(
                                        value = description,
                                        onValueChange = { description = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(descriptionFocusRequester)
                                            .focusProperties { canFocus = fieldsFocusable }
                                            .semantics { contentDescription = "Task note" },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.onSurface,
                                        ),
                                        cursorBrush = SolidColor(colors.primary),
                                        minLines = 1,
                                        maxLines = 4,
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Sentences,
                                            imeAction = ImeAction.Default,
                                        ),
                                        decorationBox = { innerTextField ->
                                            Box {
                                                if (description.isEmpty()) {
                                                    Text(
                                                        "Add a note…",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.onSurfaceVariant,
                                                    )
                                                }
                                                innerTextField()
                                            }
                                        },
                                    )
                                }
                                LaunchedEffect(noteExpanded) {
                                    if (visible && noteExpanded && description.isEmpty()) {
                                        delay(120)
                                        descriptionFocusRequester.requestFocus()
                                        keyboardController?.show()
                                    }
                                }
                            }
                        }
                        // Pinned footer / icon toolbar, outside the scroll
                        // area. TickTick-style icon buttons with visible
                        // state (filled containers, schedule value pill)
                        // instead of the old chip row: one row, shorter
                        // sheet, nothing truncates.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = morphFraction(
                                        sheetProgress.value, 0.15f, 0.45f,
                                    )
                                }
                                // Frozen anchor: derive the nav-bar
                                // remainder from the cached IME
                                // height, not the live inset — as
                                // the keyboard descends below the
                                // nav bar, exclude(ime) would grow
                                // this padding and stretch the
                                // sheet mid-exit/re-open.
                                .then(
                                    frozenImeAnchorPx?.let { anchorPx ->
                                        Modifier.padding(
                                            bottom = with(density) {
                                                (
                                                    WindowInsets.navigationBars
                                                        .getBottom(density) -
                                                        anchorPx
                                                    ).coerceAtLeast(0).toDp()
                                            },
                                        )
                                    } ?: Modifier.windowInsetsPadding(
                                        WindowInsets.navigationBars
                                            .exclude(WindowInsets.ime),
                                    ),
                                )
                                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (!isNew) {
                                IconButton(
                                    onClick = deleteTask,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .semantics { contentDescription = "Delete task" },
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = null,
                                        tint = colors.error,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = scheduleChipScale.value
                                        scaleY = scheduleChipScale.value
                                    },
                            ) {
                                ComposerToolbarButton(
                                    icon = Icons.Rounded.CalendarMonth,
                                    // Date is the key state, so it expands
                                    // into a labelled pill — in edit mode
                                    // the delete button takes that space,
                                    // so it stays a filled icon there.
                                    label = if (isNew && effectiveDueAt != null) {
                                        scheduleChipLabel(
                                            effectiveDueAt,
                                            effectiveHasDueTime,
                                            effectiveRepeatFrequency,
                                            effectiveRepeatInterval,
                                        )
                                    } else {
                                        null
                                    },
                                    isSet = effectiveDueAt != null,
                                    containerColor = if (effectiveDueAt != null) {
                                        colors.primaryContainer
                                    } else {
                                        Color.Transparent
                                    },
                                    contentColor = if (effectiveDueAt != null) {
                                        colors.onPrimaryContainer
                                    } else {
                                        colors.onSurfaceVariant
                                    },
                                    contentDescription = "Schedule",
                                    stateDescription = if (effectiveDueAt != null) {
                                        scheduleChipLabel(
                                            effectiveDueAt,
                                            effectiveHasDueTime,
                                            effectiveRepeatFrequency,
                                            effectiveRepeatInterval,
                                        )
                                    } else {
                                        "No date"
                                    },
                                    onClick = {
                                        view.tickHaptic()
                                        scheduleTimeMode = false
                                        scheduleRepeatMode = false
                                        scheduleMenuExpanded = true
                                    },
                                    onLongClick = if (effectiveDueAt != null) {
                                        {
                                            view.tickHaptic()
                                            clearSchedule()
                                        }
                                    } else {
                                        null
                                    },
                                )
                                ScheduleMenu(
                                    expanded = scheduleMenuExpanded,
                                    timeMode = scheduleTimeMode,
                                    repeatMode = scheduleRepeatMode,
                                    effectiveDueAt = effectiveDueAt,
                                    effectiveHasDueTime = effectiveHasDueTime,
                                    repeatFrequency = effectiveRepeatFrequency,
                                    repeatInterval = effectiveRepeatInterval,
                                    onDismiss = {
                                        scheduleMenuExpanded = false
                                        scheduleTimeMode = false
                                        scheduleRepeatMode = false
                                    },
                                    onPickDate = { date ->
                                        view.tickHaptic()
                                        pickDate(date)
                                        scheduleMenuExpanded = false
                                    },
                                    onNoDate = {
                                        view.tickHaptic()
                                        clearSchedule()
                                        scheduleMenuExpanded = false
                                    },
                                    onChooseDate = {
                                        scheduleMenuExpanded = false
                                        showDatePicker = true
                                    },
                                    onTimeMode = {
                                        scheduleRepeatMode = false
                                        scheduleTimeMode = true
                                    },
                                    onRepeatMode = {
                                        scheduleTimeMode = false
                                        scheduleRepeatMode = true
                                    },
                                    onBackToDates = {
                                        scheduleTimeMode = false
                                        scheduleRepeatMode = false
                                    },
                                    onPickTime = { time ->
                                        view.tickHaptic()
                                        pickTime(time)
                                        scheduleMenuExpanded = false
                                        scheduleTimeMode = false
                                    },
                                    onCustomTime = {
                                        scheduleMenuExpanded = false
                                        scheduleTimeMode = false
                                        showTimePicker = true
                                    },
                                    onPickRepeatFrequency = { frequency ->
                                        view.tickHaptic()
                                        pickRepeatFrequency(frequency)
                                        if (frequency == RepeatFrequency.NONE) {
                                            scheduleRepeatMode = false
                                            scheduleMenuExpanded = false
                                        }
                                    },
                                    onPickRepeatInterval = { interval ->
                                        view.tickHaptic()
                                        pickRepeatInterval(interval)
                                    },
                                )
                            }
                            Box {
                                val pastel = projectColors(category, colors.background)
                                ComposerToolbarButton(
                                    icon = Icons.Rounded.Folder,
                                    // Name shows only when it cannot squeeze
                                    // anything: short name, no schedule
                                    // label competing, no delete button.
                                    // Otherwise pastel identity carries it
                                    // and the menu checkmark names it.
                                    label = if (isNew && effectiveDueAt == null && category.length <= 10) {
                                        category
                                    } else {
                                        null
                                    },
                                    isSet = true,
                                    containerColor = pastel.container,
                                    contentColor = pastel.content,
                                    contentDescription = "Project",
                                    stateDescription = category,
                                    onClick = {
                                        view.tickHaptic()
                                        projectMenuExpanded = true
                                    },
                                    onLongClick = null,
                                )
                                SegmentedMenu(
                                    expanded = projectMenuExpanded,
                                    onDismiss = { projectMenuExpanded = false },
                                ) {
                                    projectOptions.forEachIndexed { index, project ->
                                        val projectPastel =
                                            projectColors(project, colors.background)
                                        SegmentedMenuItem(
                                            position = menuPosition(index, projectOptions.size),
                                            label = project,
                                            dotColor = projectPastel.content,
                                            selected = project == category,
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
                                ComposerToolbarButton(
                                    icon = Icons.Rounded.Flag,
                                    label = null,
                                    isSet = priority != Priority.NONE,
                                    containerColor = priorityContainerColor(priority),
                                    contentColor = priorityContentColor(priority),
                                    contentDescription = "Priority",
                                    stateDescription = if (priority == Priority.NONE) {
                                        "No priority"
                                    } else {
                                        priorityLabel(priority)
                                    },
                                    onClick = {
                                        view.tickHaptic()
                                        priorityMenuExpanded = true
                                    },
                                    onLongClick = if (priority != Priority.NONE) {
                                        {
                                            view.tickHaptic()
                                            priority = Priority.NONE
                                        }
                                    } else {
                                        null
                                    },
                                )
                                SegmentedMenu(
                                    expanded = priorityMenuExpanded,
                                    onDismiss = { priorityMenuExpanded = false },
                                ) {
                                    listOf(
                                        Priority.HIGH,
                                        Priority.MEDIUM,
                                        Priority.LOW,
                                        Priority.NONE,
                                    ).forEachIndexed { index, option ->
                                        SegmentedMenuItem(
                                            position = menuPosition(index, 4),
                                            label = priorityLabel(option),
                                            dotColor = priorityDotColor(option),
                                            selected = option == priority,
                                            onClick = {
                                                view.tickHaptic()
                                                priority = option
                                                priorityMenuExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f).widthIn(min = 8.dp))
                            Button(
                                onClick = saveTask,
                                enabled = canSave,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    disabledContainerColor = colors.surfaceVariant,
                                    disabledContentColor = colors.onSurfaceVariant,
                                ),
                                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                                // Never shrink: fixed minimum width fits
                                // "Save changes" on one line; the schedule
                                // pill ellipsises before this compresses.
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .widthIn(min = 152.dp),
                            ) {
                                Text(
                                    if (isNew) "Add task" else "Save changes",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                    // Overlaid handle + content fade beneath it.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(48.dp)
                            .graphicsLayer {
                                alpha = morphFraction(
                                    sheetProgress.value, 0.3f, 0.6f,
                                )
                            }
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        colors.surface,
                                        colors.surface.copy(alpha = 0f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(colors.outlineVariant),
                        )
                    }
                    if (morphFromFab) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.onPrimary,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset {
                                    val b = sheetBounds
                                    val rect = if (b != null) {
                                        morphLocalRect(
                                            sheetProgress.value,
                                            b.width,
                                            b.height,
                                        )
                                    } else {
                                        Rect.Zero
                                    }
                                    IntOffset(
                                        (rect.center.x - 13.dp.toPx()).roundToInt(),
                                        (rect.center.y - 13.dp.toPx()).roundToInt(),
                                    )
                                }
                                .size(26.dp)
                                .graphicsLayer {
                                    val iconFraction = morphFraction(
                                        sheetProgress.value, 0f, 0.2f,
                                    )
                                    alpha = 1f - iconFraction
                                    rotationZ = 45f * iconFraction
                                    scaleX = 1f - 0.2f * iconFraction
                                    scaleY = 1f - 0.2f * iconFraction
                                },
                        )
                    }
                    // Clip transforms don't gate hit-testing: while
                    // morphing IN, invisible footer buttons must not
                    // be tappable through the small clip rect — that
                    // is the gate's only blocking job. It must never
                    // block toggle taps: the sheet bounds overlap
                    // the FAB, and consuming every event during exit
                    // (the old !visible branch) intercepted fast FAB
                    // re-open taps until the exit settled. So during
                    // exit it consumes nothing except a tap in FAB
                    // bounds, which it turns into an immediate
                    // re-open; a FAB-bounds tap while morphing in
                    // toggles closed. Settled open passes everything
                    // (footer/Add button safe), settled closed is
                    // zero-size with no area.
                    var gateBounds by remember {
                        mutableStateOf<Rect?>(null)
                    }
                    // CRITICAL: only attach the gate handler while
                    // morphing in or exiting. The gate is the
                    // topmost sibling over the sheet content, so an
                    // always-attached pointerInput hit-tests first
                    // and starves everything below it even when it
                    // consumes nothing — preview-189 settled-open
                    // drag handle (and content) received no
                    // touches at all, so swipe-down dismiss died.
                    // Derived boolean flips only on crossings.
                    val gateActive by remember {
                        derivedStateOf {
                            val p = sheetProgress.value
                            (visibleState.value && p > 0.001f && p <= 0.85f) ||
                                (!visibleState.value && p > 0.001f)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .onGloballyPositioned {
                                gateBounds = it.boundsInRoot()
                            }
                            .then(
                                if (!gateActive) Modifier
                                else Modifier.pointerInput(Unit) {
                                awaitPointerEventScope {
                                    var downRoot: Offset? = null
                                    var downInFab = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val p = sheetProgress.value
                                        val morphingIn =
                                            visibleState.value &&
                                                p > 0.001f && p <= 0.85f
                                        val exiting =
                                            !visibleState.value && p > 0.001f
                                        if (!morphingIn && !exiting) {
                                            downRoot = null
                                            continue
                                        }
                                        val change =
                                            event.changes.firstOrNull()
                                                ?: continue
                                        val rootPos = change.position +
                                            Offset(
                                                gateBounds?.left ?: 0f,
                                                gateBounds?.top ?: 0f,
                                            )
                                        val inFab = morphState?.fabRect
                                            ?.contains(rootPos) == true
                                        if (!morphingIn && !inFab) {
                                            // Exit, outside FAB: pass
                                            // through to scrim/FAB.
                                            downRoot = null
                                            continue
                                        }
                                        event.changes.forEach {
                                            it.consume()
                                        }
                                        if (inFab) {
                                            if (change.changedToDown()) {
                                                downRoot = rootPos
                                                downInFab = true
                                            } else if (
                                                change.changedToUp()
                                            ) {
                                                val down = downRoot
                                                if (downInFab &&
                                                    down != null &&
                                                    (rootPos - down)
                                                        .getDistance() <
                                                    48.dp.toPx()
                                                ) {
                                                    if (morphState
                                                            ?.inputLocked ==
                                                        true
                                                    ) {
                                                        // Locked: ignore.
                                                    } else if (
                                                        visibleState.value
                                                    ) {
                                                        dismissState.value()
                                                    } else {
                                                        onReopenState.value()
                                                    }
                                                }
                                                downRoot = null
                                                downInFab = false
                                            }
                                        }
                                    }
                                }
                                },
                            ),
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val initialDate = effectiveDueAt?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
        }
        val todayUtcMillis = LocalDate.now()
            .atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialDate
                ?.atStartOfDay(ZoneId.of("UTC"))?.toInstant()?.toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis >= todayUtcMillis

                override fun isSelectableYear(year: Int): Boolean =
                    year >= LocalDate.now().year
            },
        )
        // Same segmented/blur dialog as every other dialog (PR #48
        // style) instead of the stock DatePickerDialog shell. The
        // calendar itself is still Material's DatePicker, recoloured
        // transparent so it sits on the dialog's surfaceBright segment
        // rather than painting its own container over it, and its
        // built-in "Select date" title is dropped because the dialog
        // title already says it (the selected-date headline stays).
        val closeDatePicker: () -> Unit = {
            showDatePicker = false
            titleFocusRequester.requestFocus()
            keyboardController?.show()
        }
        TaskflowDialog(
            onDismissRequest = closeDatePicker,
            title = "Set date",
            confirmLabel = "Set date",
            confirmEnabled = datePickerState.selectedDateMillis != null,
            onConfirm = {
                datePickerState.selectedDateMillis?.let { millis ->
                    val date = Instant.ofEpochMilli(millis)
                        .atZone(ZoneId.of("UTC")).toLocalDate()
                    view.tickHaptic()
                    pickDate(date)
                }
                closeDatePicker()
            },
            dismissLabel = "Cancel",
            onDismiss = closeDatePicker,
        ) {
            DialogCenteredContent {
                DatePicker(
                    state = datePickerState,
                    title = null,
                    showModeToggle = false,
                    colors = DatePickerDefaults.colors(
                        containerColor = Color.Transparent,
                    ),
                )
            }
        }
    }

    if (showTimePicker) {
        val existing = if (effectiveHasDueTime) {
            effectiveDueAt?.let {
                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
            }
        } else {
            null
        } ?: LocalTime.of(9, 0)
        val timePickerState = rememberTimePickerState(
            initialHour = existing.hour,
            initialMinute = existing.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
        TaskflowDialog(
            onDismissRequest = {
                showTimePicker = false
                titleFocusRequester.requestFocus()
                keyboardController?.show()
            },
            title = "Set time",
            confirmLabel = "Set time",
            onConfirm = {
                view.tickHaptic()
                pickTime(LocalTime.of(timePickerState.hour, timePickerState.minute))
                showTimePicker = false
                titleFocusRequester.requestFocus()
                keyboardController?.show()
            },
            dismissLabel = "Cancel",
            onDismiss = {
                showTimePicker = false
                titleFocusRequester.requestFocus()
                keyboardController?.show()
            },
        ) {
            DialogCenteredContent {
                TimePicker(state = timePickerState)
            }
        }
    }
}

private fun priorityLabel(priority: Priority): String = when (priority) {
    Priority.NONE -> "None"
    Priority.LOW -> "Low"
    Priority.MEDIUM -> "Medium"
    Priority.HIGH -> "High"
}

@Composable
private fun priorityDotColor(priority: Priority): Color {
    val colors = MaterialTheme.colorScheme
    // Unified with task-card priority treatment (Low is neutral, not blue).
    return when (priority) {
        Priority.NONE -> colors.outline
        Priority.HIGH -> colors.error
        Priority.MEDIUM -> colors.secondary
        Priority.LOW -> colors.onSurfaceVariant
    }
}

private fun scheduleChipLabel(
    dueAt: Long?,
    hasDueTime: Boolean,
    repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    repeatInterval: Int = 1,
): String {
    if (dueAt == null) return "Schedule"
    val local = Instant.ofEpochMilli(dueAt).atZone(ZoneId.systemDefault())
    val dateLabel = when (local.toLocalDate()) {
        LocalDate.now() -> "Today"
        LocalDate.now().plusDays(1) -> "Tmrw"
        else -> local.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
    val base = if (!hasDueTime) {
        dateLabel
    } else {
        val timeLabel = local.format(
            DateTimeFormatter.ofPattern(
                if (local.minute == 0) "ha" else "h:mma",
                Locale.getDefault(),
            ),
        ).lowercase(Locale.getDefault())
        "$dateLabel $timeLabel"
    }
    return if (repeatFrequency != RepeatFrequency.NONE) {
        "$base · ${formatRepeatLabel(repeatFrequency, repeatInterval)}"
    } else {
        base
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ComposerToolbarButton(
    icon: ImageVector,
    label: String?,
    isSet: Boolean,
    containerColor: Color,
    contentColor: Color,
    contentDescription: String,
    stateDescription: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val animatedContainer by animateColorAsState(
        targetValue = containerColor,
        animationSpec = Motion.fade(220),
        label = "composerToolbarContainer",
    )
    val animatedContent by animateColorAsState(
        targetValue = contentColor,
        animationSpec = Motion.fade(220),
        label = "composerToolbarContent",
    )
    Box(
        modifier = modifier
            .height(48.dp)
            .widthIn(min = 48.dp)
            .animateContentSize(Motion.standard())
            .clip(CircleShape)
            .background(animatedContainer)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .semantics {
                this.contentDescription = contentDescription
                this.stateDescription = stateDescription
            }
            .padding(horizontal = if (label != null) 14.dp else 0.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = animatedContent,
                modifier = Modifier.size(22.dp),
            )
            if (label != null) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = 16.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = animatedContent,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun priorityContainerColor(priority: Priority): Color {
    val colors = MaterialTheme.colorScheme
    // Same containers as the task-card priority mark.
    return when (priority) {
        Priority.NONE -> Color.Transparent
        Priority.HIGH -> colors.errorContainer
        Priority.MEDIUM -> colors.secondaryContainer
        Priority.LOW -> colors.surfaceVariant
    }
}

@Composable
private fun priorityContentColor(priority: Priority): Color {
    val colors = MaterialTheme.colorScheme
    return when (priority) {
        Priority.NONE -> colors.onSurfaceVariant
        Priority.HIGH -> colors.onErrorContainer
        Priority.MEDIUM -> colors.onSecondaryContainer
        Priority.LOW -> colors.onSurfaceVariant
    }
}

/**
 * Sameer-style segmented menu: transparent popup, items are segmented cards (16dp outer / 4dp inner corners)
 * with 2dp gaps. Focusable=false keeps the keyboard up behind it.
 */
@Composable
private fun SegmentedMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .widthIn(min = 232.dp, max = 280.dp)
            .background(Color.Transparent),
        shape = MaterialTheme.shapes.small,
        containerColor = Color.Transparent,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        properties = androidx.compose.ui.window.PopupProperties(focusable = false),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 2.dp),
        ) {
            content()
        }
    }
}

/** Position in a segmented menu group: 16dp outer, 4dp inner corners. */
private enum class MenuItemPosition { SINGLE, FIRST, MIDDLE, LAST }

private fun menuPosition(index: Int, count: Int): MenuItemPosition = when {
    count <= 1 -> MenuItemPosition.SINGLE
    index == 0 -> MenuItemPosition.FIRST
    index == count - 1 -> MenuItemPosition.LAST
    else -> MenuItemPosition.MIDDLE
}

private fun menuItemShape(position: MenuItemPosition) = when (position) {
    MenuItemPosition.SINGLE -> RoundedCornerShape(16.dp)
    MenuItemPosition.FIRST -> RoundedCornerShape(
        topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp,
    )
    MenuItemPosition.MIDDLE -> RoundedCornerShape(4.dp)
    MenuItemPosition.LAST -> RoundedCornerShape(
        topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp,
    )
}

@Composable
private fun SegmentedMenuItem(
    label: String,
    position: MenuItemPosition = MenuItemPosition.SINGLE,
    onClick: () -> Unit,
    selected: Boolean = false,
    dotColor: Color? = null,
    icon: ImageVector? = null,
    trailing: String? = null,
    destructive: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = if (destructive) colors.error else colors.onSurface
    Surface(
        onClick = onClick,
        // Segmented group geometry (16 outer / 4 inner), matching
        // Settings groups; every item was small/16 on all corners.
        shape = menuItemShape(position),
        color = colors.surfaceContainerHigh,
        contentColor = contentColor,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics {
                contentDescription = label
                if (selected) stateDescription = "Selected"
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            } else if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (destructive) colors.error else colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (trailing != null) {
                Text(
                    trailing,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ScheduleMenu(
    expanded: Boolean,
    timeMode: Boolean,
    repeatMode: Boolean,
    effectiveDueAt: Long?,
    effectiveHasDueTime: Boolean,
    repeatFrequency: RepeatFrequency,
    repeatInterval: Int,
    onDismiss: () -> Unit,
    onPickDate: (LocalDate) -> Unit,
    onNoDate: () -> Unit,
    onChooseDate: () -> Unit,
    onTimeMode: () -> Unit,
    onRepeatMode: () -> Unit,
    onBackToDates: () -> Unit,
    onPickTime: (LocalTime?) -> Unit,
    onCustomTime: () -> Unit,
    onPickRepeatFrequency: (RepeatFrequency) -> Unit,
    onPickRepeatInterval: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val selectedDate = effectiveDueAt?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
    }
    val selectedTime = if (effectiveHasDueTime) {
        effectiveDueAt?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
        }
    } else {
        null
    }
    val dateFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
    fun trailing(date: LocalDate): String = date.format(dateFormatter)

    SegmentedMenu(expanded = expanded, onDismiss = onDismiss) {
        when {
            timeMode -> {
                SegmentedMenuItem(
                    position = MenuItemPosition.FIRST,
                    label = "Back",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = onBackToDates,
                )
                listOf(
                    "Morning" to LocalTime.of(9, 0),
                    "Afternoon" to LocalTime.of(15, 0),
                    "Evening" to LocalTime.of(18, 0),
                ).forEachIndexed { _, (label, time) ->
                    SegmentedMenuItem(
                        position = MenuItemPosition.MIDDLE,
                        label = label,
                        icon = Icons.Rounded.Schedule,
                        trailing = time.format(
                            DateTimeFormatter.ofPattern("ha", Locale.getDefault()),
                        ).lowercase(Locale.getDefault()),
                        selected = selectedTime == time,
                        onClick = { onPickTime(time) },
                    )
                }
                SegmentedMenuItem(
                    position = MenuItemPosition.LAST,
                    label = "Custom time…",
                    icon = Icons.Rounded.Schedule,
                    onClick = onCustomTime,
                )
                if (effectiveHasDueTime) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedMenuItem(
                        label = "Clear time",
                        icon = Icons.Rounded.Close,
                        destructive = true,
                        onClick = { onPickTime(null) },
                    )
                }
            }
            repeatMode -> {
                SegmentedMenuItem(
                    position = MenuItemPosition.FIRST,
                    label = "Back",
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    onClick = onBackToDates,
                )
                val options = listOf(
                    RepeatFrequency.NONE to "None",
                    RepeatFrequency.DAILY to "Daily",
                    RepeatFrequency.WEEKLY to "Weekly",
                    RepeatFrequency.MONTHLY to "Monthly",
                    RepeatFrequency.YEARLY to "Yearly",
                )
                options.forEachIndexed { index, (option, label) ->
                    val isLast = index == options.lastIndex && repeatFrequency == RepeatFrequency.NONE
                    SegmentedMenuItem(
                        position = if (isLast) MenuItemPosition.LAST else MenuItemPosition.MIDDLE,
                        label = label,
                        icon = Icons.Rounded.Repeat,
                        selected = repeatFrequency == option,
                        onClick = { onPickRepeatFrequency(option) },
                    )
                }
                if (repeatFrequency != RepeatFrequency.NONE) {
                    val safeInterval = normalizeRepeatInterval(repeatInterval)
                    val unitLabel = when (repeatFrequency) {
                        RepeatFrequency.NONE -> ""
                        RepeatFrequency.DAILY -> if (safeInterval == 1) "day" else "days"
                        RepeatFrequency.WEEKLY -> if (safeInterval == 1) "week" else "weeks"
                        RepeatFrequency.MONTHLY -> if (safeInterval == 1) "month" else "months"
                        RepeatFrequency.YEARLY -> if (safeInterval == 1) "year" else "years"
                    }
                    Surface(
                        shape = menuItemShape(MenuItemPosition.LAST),
                        color = colors.surfaceContainerHigh,
                        contentColor = colors.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = {
                                    onPickRepeatInterval(
                                        (safeInterval - 1).coerceAtLeast(MIN_REPEAT_INTERVAL),
                                    )
                                },
                                enabled = safeInterval > MIN_REPEAT_INTERVAL,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Remove,
                                    contentDescription = "Decrease repeat interval",
                                    tint = if (safeInterval > MIN_REPEAT_INTERVAL) {
                                        colors.primary
                                    } else {
                                        colors.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                "Every $safeInterval $unitLabel",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            IconButton(
                                onClick = {
                                    onPickRepeatInterval(
                                        (safeInterval + 1).coerceAtMost(MAX_REPEAT_INTERVAL),
                                    )
                                },
                                enabled = safeInterval < MAX_REPEAT_INTERVAL,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Add,
                                    contentDescription = "Increase repeat interval",
                                    tint = if (safeInterval < MAX_REPEAT_INTERVAL) {
                                        colors.primary
                                    } else {
                                        colors.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                val weekend = today.with(DayOfWeek.SATURDAY).let {
                    if (it.isBefore(today)) it.plusWeeks(1) else it
                }
                listOf(
                    "Today" to today,
                    "Tomorrow" to today.plusDays(1),
                    "This Weekend" to weekend,
                    "Next Week" to today.plusWeeks(1),
                ).forEachIndexed { index, (label, date) ->
                    SegmentedMenuItem(
                        position = if (index == 0) MenuItemPosition.FIRST else MenuItemPosition.MIDDLE,
                        label = label,
                        icon = Icons.Rounded.CalendarMonth,
                        trailing = trailing(date),
                        selected = selectedDate == date,
                        onClick = { onPickDate(date) },
                    )
                }
                SegmentedMenuItem(
                    position = MenuItemPosition.MIDDLE,
                    label = "Choose date…",
                    icon = Icons.Rounded.CalendarMonth,
                    onClick = onChooseDate,
                )
                SegmentedMenuItem(
                    position = MenuItemPosition.MIDDLE,
                    label = if (effectiveHasDueTime) "Change time" else "Add time",
                    icon = Icons.Rounded.Schedule,
                    trailing = selectedTime?.format(
                        DateTimeFormatter.ofPattern("h:mma", Locale.getDefault()),
                    )?.lowercase(Locale.getDefault()),
                    onClick = onTimeMode,
                )
                SegmentedMenuItem(
                    position = MenuItemPosition.LAST,
                    label = "Repeat",
                    icon = Icons.Rounded.Repeat,
                    trailing = if (repeatFrequency != RepeatFrequency.NONE) {
                        formatRepeatLabel(repeatFrequency, repeatInterval)
                    } else {
                        null
                    },
                    selected = repeatFrequency != RepeatFrequency.NONE,
                    onClick = onRepeatMode,
                )
                if (effectiveDueAt != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SegmentedMenuItem(
                        label = "No date",
                        icon = Icons.Rounded.Close,
                        destructive = true,
                        onClick = onNoDate,
                    )
                }
            }
        }
    }
}
