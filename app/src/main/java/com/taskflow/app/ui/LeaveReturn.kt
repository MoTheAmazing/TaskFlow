package com.taskflow.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Leave/return animation for keyed list items (tasks, projects).
 *
 * `Modifier.animateItem` alone can only fade a removed item while its
 * siblings spring into place — the card itself cannot shrink, slide or
 * collapse, and a returning card (Undo) can only fade in at full
 * height. So removal is staged here instead: when an item disappears
 * from [items] its entry stays in the displayed list as a "ghost" and
 * collapses (height + scale + slight downward slide on the spatial
 * [Motion.leaveReturn] spring, alpha on the critically damped
 * [Motion.effects] spring) before it is dropped. Siblings glide up
 * with the collapsing height plus their `animateItem` placement
 * spring. If the item comes back — Undo, whether the ghost is still
 * collapsing or long gone — the same progress values retarget to 1,
 * so it expands back with spring velocity preserved: no jump, no pop,
 * and spamming complete/undo just reverses the running springs.
 *
 * Only items that previously left animate their entrance. A genuinely
 * new item (added task, created project, horizon "show all") keeps
 * the old behaviour — full height immediately, fading in while
 * siblings placement-spring aside — so first composition, tab
 * switches and the composer morph never replay an expand. Changing
 * [resetKey] (the search query) snaps the displayed list to [items]
 * with no ghosts, so filtering while typing never leaves collapsing
 * results behind. Reduced motion snaps everything.
 *
 * While an entry is leaving or returning its input is blocked and its
 * semantics are cleared: the ghost is already gone from the data, so
 * tapping it must not open the editor or re-toggle the checkbox, and
 * a returning card must not become a morph origin mid-expand. Other
 * cards stay fully interactive — completing several tasks in a row
 * collapses each independently.
 */
internal class LeaveReturnEntry<T>(
    val key: Any,
    item: T,
    spatialProgress: Float,
    alphaProgress: Float,
) {
    var item by mutableStateOf(item)
    val spatial = Animatable(spatialProgress)
    val effects = Animatable(alphaProgress)

    /** 1 while the item is in the data, 0 while it is a leaving ghost. */
    var target by mutableStateOf(1f)

    /** True only during a leave/return, not during a plain fade-in. */
    var blockInput by mutableStateOf(false)
}

internal class LeaveReturnState<T>(
    val entries: List<LeaveReturnEntry<T>>,
    /**
     * True from the start of a leave/return until shortly after it
     * settles, so callers can enable the `animateItem` placement
     * spring for the final spacing shift when a ghost is dropped (and
     * for headers/empty states swapping around it) without paying for
     * placement lag the rest of the time — Today keeps placement off
     * normally because it lags the momentum card's height spring.
     */
    val isAnimating: Boolean,
)

/** Visuals derived from the two progress values; pure for unit tests. */
internal data class LeaveReturnVisuals(
    val heightFraction: Float,
    val scale: Float,
    val translationYDp: Float,
    val alpha: Float,
)

internal fun leaveReturnVisuals(spatialProgress: Float, alphaProgress: Float): LeaveReturnVisuals =
    LeaveReturnVisuals(
        // Height may overshoot past 1 on return (spatial spring); it
        // must never report a negative height on the way out.
        heightFraction = spatialProgress.coerceAtLeast(0f),
        scale = 0.94f + 0.06f * spatialProgress.coerceIn(0f, 1.08f),
        // Sinks 10dp as it leaves, rises back as it returns.
        translationYDp = (1f - spatialProgress.coerceIn(0f, 1f)) * 10f,
        // Alpha is an effects value: clamped, never overshoots.
        alpha = alphaProgress.coerceIn(0f, 1f),
    )

/**
 * Display order: current items in data order, with leaving ghosts
 * re-inserted at the index they occupied when they left.
 */
internal fun mergeDisplayedKeys(
    itemKeys: List<Any>,
    leaving: List<Pair<Any, Int>>,
): List<Any> {
    val displayed = itemKeys.toMutableList()
    for ((key, oldIndex) in leaving.sortedBy { it.second }) {
        displayed.add(oldIndex.coerceIn(0, displayed.size), key)
    }
    return displayed
}

private class LeaveReturnHolder<T> {
    val entries: SnapshotStateList<LeaveReturnEntry<T>> = mutableStateListOf()
    val removedKeys = mutableSetOf<Any>()
    var lastItems: List<T>? = null
    var lastResetKey: Any? = null
    var initialized = false
    var isAnimating by mutableStateOf(false)
    var clearAnimatingJob: Job? = null
}

@Composable
internal fun <T> rememberLeaveReturn(
    items: List<T>,
    key: (T) -> Any,
    resetKey: Any? = null,
): LeaveReturnState<T> {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val scope = rememberCoroutineScope()
    val holder = remember { LeaveReturnHolder<T>() }
    if (!holder.initialized) {
        // Seed synchronously so the first frame already shows the
        // list at rest; later changes reconcile in the SideEffect.
        holder.initialized = true
        holder.lastItems = items
        holder.lastResetKey = resetKey
        items.forEach { item ->
            holder.entries.add(LeaveReturnEntry(key(item), item, 1f, 1f))
        }
    }
    SideEffect {
        reconcileLeaveReturn(holder, items, key, resetKey, reducedMotion, scope)
    }
    return LeaveReturnState(holder.entries.toList(), holder.isAnimating)
}

private fun <T> reconcileLeaveReturn(
    holder: LeaveReturnHolder<T>,
    items: List<T>,
    key: (T) -> Any,
    resetKey: Any?,
    reducedMotion: Boolean,
    scope: CoroutineScope,
) {
    val reset = resetKey != holder.lastResetKey
    if (!reset && holder.lastItems == items) return
    holder.lastItems = items
    holder.lastResetKey = resetKey

    if (reset || reducedMotion) {
        // Snap: search filtering and reduced motion never stage
        // ghosts or entrances.
        holder.removedKeys.clear()
        holder.entries.clear()
        items.forEach { item ->
            holder.entries.add(LeaveReturnEntry(key(item), item, 1f, 1f))
        }
        holder.isAnimating = false
        return
    }

    val itemKeys = items.map(key)
    val byKey = holder.entries.associateBy { it.key }
    val leaving = mutableListOf<Pair<Any, Int>>()
    holder.entries.forEachIndexed { index, entry ->
        if (entry.key !in itemKeys) {
            leaving.add(entry.key to index)
            if (entry.target != 0f) {
                entry.target = 0f
                entry.blockInput = true
                animateEntry(holder, entry, scope)
            }
        }
    }
    items.forEach { item ->
        val itemKey = key(item)
        val existing = byKey[itemKey]
        when {
            existing == null -> {
                val returning = itemKey in holder.removedKeys
                val entry = LeaveReturnEntry(
                    key = itemKey,
                    item = item,
                    spatialProgress = if (returning) 0f else 1f,
                    alphaProgress = 0f,
                )
                entry.blockInput = returning
                holder.entries.add(entry)
                animateEntry(holder, entry, scope)
            }
            existing.target != 1f -> {
                // Undo caught the ghost mid-collapse: retarget the
                // running springs from wherever they are.
                existing.item = item
                existing.target = 1f
                existing.blockInput = true
                animateEntry(holder, existing, scope)
            }
            else -> existing.item = item
        }
    }
    val order = mergeDisplayedKeys(itemKeys, leaving)
    val ordered = order.mapNotNull { k -> holder.entries.firstOrNull { it.key == k } }
    if (ordered != holder.entries.toList()) {
        holder.entries.clear()
        holder.entries.addAll(ordered)
    }
}

private fun <T> animateEntry(
    holder: LeaveReturnHolder<T>,
    entry: LeaveReturnEntry<T>,
    scope: CoroutineScope,
) {
    if (entry.blockInput) {
        holder.isAnimating = true
        holder.clearAnimatingJob?.cancel()
        holder.clearAnimatingJob = null
    }
    val target = entry.target
    scope.launch {
        try {
            coroutineScope {
                // Progress tokens cut the invisible tail at 0.001;
                // the first-frame seed means a card returning from
                // fully gone (fresh Animatable at 0, no velocity to
                // preserve) is already moving on its first frame,
                // while a mid-collapse Undo keeps its exact running
                // velocity through the reversal.
                launch {
                    entry.spatial.animateProgressTo(
                        target,
                        Motion.leaveReturnProgress(leaving = target == 0f),
                        seedFirstFrame = true,
                    )
                }
                launch {
                    entry.effects.animateProgressTo(
                        target,
                        Motion.effectsProgress(leaving = target == 0f),
                        seedFirstFrame = true,
                    )
                }
            }
        } catch (e: CancellationException) {
            // Retargeted by a newer animateTo (undo/complete spam) or
            // the screen went away; the newer run owns the entry.
            return@launch
        }
        if (entry.target != target) return@launch
        entry.blockInput = false
        if (target == 0f) {
            holder.entries.remove(entry)
            holder.removedKeys.add(entry.key)
        }
        if (holder.entries.none { it.blockInput }) {
            // Keep placement springs on a beat past the drop so the
            // spacing shift and any header/empty-state swap spring
            // instead of snapping, then hand placement back.
            holder.clearAnimatingJob?.cancel()
            holder.clearAnimatingJob = scope.launch {
                delay(450)
                if (holder.entries.none { it.blockInput }) {
                    holder.isAnimating = false
                }
            }
        }
    }
}

/**
 * Wraps one list item with its leave/return visuals. [modifier]
 * carries the caller's `animateItem` placement spring; height is
 * reported as a fraction of the measured content height so siblings
 * are pushed by layout as the card collapses/expands, while scale,
 * slide and alpha ride the graphics layer (no recomposition of the
 * card itself per frame).
 */
@Composable
internal fun <T> LeaveReturnItem(
    entry: LeaveReturnEntry<T>,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val animating = entry.blockInput
    Box(
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(
                    constraints.copy(minHeight = 0, maxHeight = Int.MAX_VALUE),
                )
                val visuals = leaveReturnVisuals(entry.spatial.value, entry.effects.value)
                val height = (placeable.height * visuals.heightFraction)
                    .roundToInt()
                    .coerceAtLeast(0)
                layout(placeable.width, height) {
                    placeable.place(0, 0)
                }
            }
            // Clip only mid-animation so the card's resting shadow
            // is never sliced by its own bounds.
            .then(if (animating) Modifier.clipToBounds() else Modifier)
            .then(
                if (animating) {
                    Modifier
                        .clearAndSetSemantics {}
                        .pointerInput(entry.key) {
                            awaitEachGesture {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    event.changes.forEach { it.consume() }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                val visuals = leaveReturnVisuals(entry.spatial.value, entry.effects.value)
                alpha = visuals.alpha
                scaleX = visuals.scale
                scaleY = visuals.scale
                translationY = visuals.translationYDp.dp.toPx()
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            },
        ) {
            content()
        }
    }
}
