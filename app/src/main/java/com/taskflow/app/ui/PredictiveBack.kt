package com.taskflow.app.ui

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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

    /**
     * True only for the frame a predictive commit swaps the
     * destination: AnimatedContent must not run its own
     * slide/fade/scale on top of the gesture exit (that double
     * animation is what made commit feel unsmooth).
     */
    var commitSnap by mutableStateOf(false)

    /** True once a gesture commits; a cancellation then (handler
     * disabling as destination swaps) must not animate back. */
    var committing by mutableStateOf(false)

    /** Gesture progress at release; the commit exit maps
     * [commitStart, 1] onto the slide off screen. */
    var commitStart by mutableFloatStateOf(0f)

    /** True once a gesture event arrived (not button back);
     * gates the underlay so button back never flashes it. */
    var scrubbing by mutableStateOf(false)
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
 * Foreground alpha: opaque, always (except reduced motion, where
 * there is no slide and a fade is the whole exit). Fading the
 * page over the underlay in the last stretch blended both
 * pages' text into a double-text ghost — the page now slides
 * fully off screen opaque instead (see
 * [predictiveCommitTranslationFraction]).
 */
fun predictiveForegroundAlpha(progress: Float, reducedMotion: Boolean): Float {
    if (!reducedMotion) return 1f
    val t = ((progress.coerceIn(0f, 1f) - 0.65f) / 0.35f).coerceIn(0f, 1f)
    return 1f - t * t * (3f - 2f * t)
}

/**
 * Slide fraction during the commit exit: from wherever the
 * scrub left the page (elastic, max 20% of width) to fully off
 * screen (108% — past the 96% where the 0.92-scaled page's
 * trailing edge clears, shadow included), mapped over
 * [commitStart, 1] so the movement is continuous with the
 * scrub and the destination swap happens with the page gone.
 * Scrubbing itself never passes 20%, however far the finger
 * goes, so the underlay only ever peeks at the edge.
 */
fun predictiveCommitTranslationFraction(
    progress: Float,
    commitStart: Float,
    edge: Int,
    reducedMotion: Boolean,
): Float {
    if (reducedMotion) return 0f
    val direction = if (edge == BackEventCompat.EDGE_RIGHT) -1f else 1f
    val start = 0.20f * predictiveEased(commitStart)
    val span = (1f - commitStart.coerceIn(0f, 1f)).coerceAtLeast(0.001f)
    val t = ((progress.coerceIn(0f, 1f) - commitStart) / span).coerceIn(0f, 1f)
    val eased = t * t * (3f - 2f * t)
    return direction * (start + (1.08f - start) * eased)
}

/**
 * Drives [state] from the system predictive-back gesture.
 * Disabled while the composer is open: the composer has its own
 * predictive handler scrubbing its morph. A button/key back
 * completes the flow with no events, so [onBack] fires at once
 * and the normal destination transition plays, exactly as the
 * old BackHandler did.
 *
 * Release-aware commit (Sameer's releaseAware): on commit the
 * destination does NOT swap yet. Progress continues from the
 * release value to 1 on one spring seeded with the gesture's
 * velocity, the page sliding/scaling/fading over the underlay;
 * only then [onBack] swaps, with AnimatedContent suppressed for
 * that frame (commitSnap) and progress snapped back to 0 under
 * the now-identical underlay. One continuous movement, no
 * relax-back over the new page. Cancel springs back to 0 with
 * the release velocity too.
 */
@Composable
fun PredictiveBackController(
    state: PredictiveBackState,
    enabled: Boolean,
    composerVisible: State<Boolean>,
    onBack: () -> Unit,
) {
    PredictiveBackHandler(enabled = enabled && !composerVisible.value) { flow ->
        var sawEvent = false
        var lastProgress = 0f
        var lastTimeMs = 0L
        var velocity = 0f
        // Reset before activating: progress may still be 1 from
        // the previous commit's cover frames, and activating
        // first would flash alpha-0 foreground / clear underlay.
        state.progress.snapTo(0f)
        state.committing = false
        state.active = true
        try {
            flow.collect { event ->
                sawEvent = true
                state.scrubbing = true
                state.edge = event.swipeEdge
                val p = event.progress.coerceIn(0f, 1f)
                val now = System.currentTimeMillis()
                if (lastTimeMs > 0L && now > lastTimeMs) {
                    val instant = (p - lastProgress) /
                        ((now - lastTimeMs) / 1000f)
                    // Smooth: raw per-event deltas are noisy.
                    velocity = velocity * 0.6f + instant * 0.4f
                }
                lastProgress = p
                lastTimeMs = now
                state.progress.snapTo(p)
            }
            if (!sawEvent) {
                // Button/key back: no scrub happened.
                state.active = false
            state.scrubbing = false
                onBack()
                return@PredictiveBackHandler
            }
            // Commit: finish the exit over the underlay first.
            state.commitStart = state.progress.value.coerceIn(0f, 1f)
            state.committing = true
            state.progress.animateTo(
                1f,
                Motion.standard(),
                initialVelocity = velocity.coerceIn(0f, 6f),
            )
            state.commitSnap = true
            onBack()
            // Cover frames: the page has slid fully off screen
            // (opaque, no fade ghost) and the frozen underlay
            // (progress 1: dim/blur cleared) is what shows while
            // the real destination composes beneath the
            // off-screen foreground. Two frames lets the swapped
            // page (chrome, list state, calendar load) settle
            // before the transform resets and it replaces the
            // identical underlay.
            withFrameNanos { }
            withFrameNanos { }
            // Foreground transform is gated on active, so this
            // single write restores the new page at alpha 1 and
            // drops the underlay in the same recomposition.
            state.active = false
            state.scrubbing = false
            withFrameNanos { }
            state.commitSnap = false
            state.committing = false
            state.progress.snapTo(0f)
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                if (state.committing) {
                    // Handler was disabled by the destination
                    // swap itself, not a gesture cancel: do not
                    // animate progress back (that re-dims/blurs
                    // the underlay over the new page = ghost).
                    state.active = false
                    state.scrubbing = false
                    state.commitSnap = false
                    state.committing = false
                } else {
                    state.progress.animateTo(
                        0f,
                        Motion.standard(),
                        initialVelocity = velocity.coerceIn(-6f, 0f),
                    )
                    state.active = false
                    state.scrubbing = false
                }
            }
            throw cancelled
        }
    }
}
