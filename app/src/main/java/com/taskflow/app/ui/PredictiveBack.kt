package com.taskflow.app.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.pow
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * Predictive back, adapted from sameerasw/android-common
 * `ui/layout/navigation.md` (UnderlayBlur + predictivePop) without
 * adopting Navigation 3: TaskFlow keeps its destination state
 * machine, and the gesture scrubs a transform on the detail page
 * over the real back-target screen rendered as an underlay.
 *
 * Sameer's numbers, kept: underlay dim 0.25 and blur 12dp clearing
 * with progress, dismissing page corners rounding to 32dp, elastic
 * slide with a small threshold boost so the page starts moving
 * immediately, both swipe edges (right edge flips direction).
 * Scale (page to 0.92, underlay from 0.96) follows his
 * gestureScale. Commit/cancel settle on Motion.standard
 * (spring 0.9/500, his transition spring too).
 */
class PredictiveBackState {
    val progress = Animatable(0f)

    /** True only while the finger is down; gates the underlay. */
    var active by mutableStateOf(false)

    /** BackEventCompat.EDGE_LEFT / EDGE_RIGHT of the gesture. */
    var edge by mutableIntStateOf(BackEventCompat.EDGE_LEFT)
}

/**
 * Elastic easing of raw gesture progress: a 0.05 threshold boost
 * (Sameer's BACK_THRESHOLD) so movement is visible at once, then a
 * power curve that travels fast early and resists near the end —
 * the page feels attached to the finger but reluctant to leave.
 */
fun predictiveEased(progress: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    if (p == 0f) return 0f
    val boosted = (0.05f + 0.95f * p).coerceIn(0f, 1f)
    return 1f - (1f - boosted).pow(1.6f)
}

/** Signed slide as a fraction of page width; edge flips sign. */
fun predictiveTranslationFraction(
    progress: Float,
    edge: Int,
    reducedMotion: Boolean,
): Float {
    if (reducedMotion) return 0f
    val direction = if (edge == BackEventCompat.EDGE_RIGHT) -1f else 1f
    return direction * 0.20f * predictiveEased(progress)
}

fun predictiveScale(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 1f else 1f - 0.08f * predictiveEased(progress)

/** Corner radius (dp) the dismissing page rounds to: 0 -> 32. */
fun predictiveCornerDp(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else 32f * predictiveEased(progress)

/** Underlay dim alpha: 0.25 at rest, clearing with progress. */
fun predictiveUnderlayDim(progress: Float): Float =
    0.25f * (1f - progress.coerceIn(0f, 1f))

/** Underlay blur radius (dp): 12 at rest, clearing with progress. */
fun predictiveUnderlayBlurDp(progress: Float): Float =
    12f * (1f - progress.coerceIn(0f, 1f))

fun predictiveUnderlayScale(progress: Float): Float =
    0.96f + 0.04f * predictiveEased(progress)

/**
 * Drives [state] from the system predictive-back gesture.
 * Disabled while the composer is open: its own BackHandler (and
 * morph/keyboard lockout) owns back there. A button/key back still
 * completes the flow with no progress, so [onBack] fires exactly
 * as the old BackHandler did. On cancel the page springs back; on
 * commit [onBack] runs and the transform relaxes while the normal
 * destination transition plays.
 */
@Composable
fun PredictiveBackController(
    state: PredictiveBackState,
    enabled: Boolean,
    composerVisible: State<Boolean>,
    onBack: () -> Unit,
) {
    PredictiveBackHandler(enabled = enabled && !composerVisible.value) { flow ->
        state.active = true
        try {
            flow.collect { event ->
                state.edge = event.swipeEdge
                state.progress.snapTo(event.progress.coerceIn(0f, 1f))
            }
            state.active = false
            onBack()
            state.progress.animateTo(0f, Motion.standard())
        } catch (cancelled: CancellationException) {
            state.active = false
            withContext(NonCancellable) {
                state.progress.animateTo(0f, Motion.standard())
            }
            throw cancelled
        }
    }
}
