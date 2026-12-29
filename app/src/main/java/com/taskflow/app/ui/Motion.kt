package com.taskflow.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * Shared motion tokens, split the Material 3 Expressive way into two
 * families. Pick by *what is moving*, not by how bouncy it should feel:
 *
 * **Spatial** — position, size, scale, rotation, corner radius/shape.
 * Springs, underdamped where a little overshoot reads as life. Overshoot
 * is safe here because the value is geometry: passing the target and
 * settling back is the point.
 *
 * **Effects** — colour, alpha, blur radius, and any 0..1 progress value
 * that *drives* colour/alpha. Critically damped (dampingRatio = 1) or a
 * tween, never underdamped: overshoot on opacity/colour has nowhere to
 * go — alpha clamps at 1 (plateau, then release) and colour extrapolates
 * past its target role. Effects values must approach monotonically.
 *
 * Audit rule of thumb: if a spring's value is ever read as alpha, a
 * colour lerp fraction, or a mount/unmount threshold, it is an effects
 * spring and must not overshoot — even if it also moves geometry (see
 * [morph]). `MotionTest` pins the damping ratios so this can't regress
 * silently. No call site should build its own `spring(...)`; add a token
 * here instead so the family is explicit at the call site.
 */
object Motion {
    // ---- Spatial (may overshoot) ----

    /** Default spatial spring: page/tab slides, expand/shrink, sheet, chevron rotation, nav pill. */
    fun <T> standard(): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = 500f)

    /**
     * Spatial but no overshoot: list placement, card resize, progress
     * width. Placement overshoot reads as items sliding past their slot,
     * so this one stays critically damped despite being spatial.
     */
    fun <T> gentle(): SpringSpec<T> =
        spring(dampingRatio = 1f, stiffness = 380f)

    /** Quick spring for small scale pops: FAB, icons, search/modal scale. */
    fun <T> snappy(): SpringSpec<T> =
        spring(dampingRatio = 0.85f, stiffness = 650f)

    /**
     * Task leave/return: height collapse/expand, card scale and slide
     * as a task leaves the list (complete/delete) or comes back
     * (Undo). Spatial, so a slight overshoot on return is the point —
     * the card expands a touch past its slot and settles. Alpha rides
     * [effects] separately so it never overshoots.
     *
     * Asymmetric on purpose: leaving is brisk (stiffness 720, settles
     * in roughly 280ms — done, gone, toast reads as one event) while
     * returning is gentler (stiffness 300, roughly 430ms) so the card
     * visibly grows back into its slot. Spring settle time scales with
     * 1/sqrt(stiffness), so those are ~20% faster / ~25% slower than
     * the old shared 460.
     */
    fun <T> leaveReturn(leaving: Boolean): SpringSpec<T> =
        spring(dampingRatio = 0.75f, stiffness = if (leaving) 720f else 300f)

    /** Bouncy scale-in for small badges/checks appearing (0.4–0.6 → 1). */
    fun <T> popIn(): SpringSpec<T> =
        spring(dampingRatio = 0.55f, stiffness = 500f)

    /** Strongest overshoot, reserved for the completion-button pop. */
    fun <T> pop(): SpringSpec<T> =
        spring(dampingRatio = 0.45f, stiffness = 500f)

    // ---- Effects (never overshoot) ----

    /**
     * Effects spring: colour/alpha that should retarget like a spring
     * (interruptible, velocity-preserving) without ever passing the
     * target. Stiffness 400 matches the old implicit `animateItem`
     * fade default this token now spells out at those call sites.
     */
    fun <T> effects(): SpringSpec<T> =
        spring(dampingRatio = 1f, stiffness = 400f)

    /**
     * Alpha paired with [leaveReturn]: same asymmetry so fade keeps
     * pace with collapse/expand (625 leaving, 256 returning, vs the
     * old shared 400 — again ~20% faster / ~25% slower in time).
     */
    fun <T> effects(leaving: Boolean): SpringSpec<T> =
        spring(dampingRatio = 1f, stiffness = if (leaving) 625f else 256f)

    /**
     * Composer morph progress: critically damped (M3 effects spring).
     * The old 0.95/450 was underdamped: progress overshot past 1 and
     * below 0, the clip rect clamped at both ends (plateau, then
     * release), and on close the overshoot crossed the sheet's
     * mount threshold twice — unmount, then a ghost remount as the
     * spring oscillated back above it. That oscillation is the spam
     * "bounce". Damping 1.0 never overshoots; stiffness 500 keeps
     * the same perceived speed. This progress drives alpha, colour
     * lerps, blur radius and mount thresholds, so it is an effects
     * value even though it also moves the sheet geometry.
     */
    fun <T> morph(): SpringSpec<T> =
        spring(dampingRatio = 1f, stiffness = 500f)

    /**
     * Alpha/colour tween; duration preserved from the original call
     * site. A tween cannot overshoot, so it satisfies the effects rule
     * the same way [effects] does — prefer it when the duration is
     * tuned against a paired spatial animation.
     */
    fun <T> fade(durationMillis: Int): TweenSpec<T> =
        tween(durationMillis, easing = FastOutSlowInEasing)

    // ---- Pixel/progress tokens with an explicit settle threshold ----
    // The generic tokens above inherit Compose's 0.01 visibility
    // threshold. On a 0..1 progress that is fine; on a pixel offset it
    // keeps the spring technically running through a long invisible
    // tail (hundredths of a pixel), delaying whatever waits on the
    // animation finishing. Pixel springs settle — and snap the last
    // fraction — within half a pixel instead.

    /** [standard] for pixel offsets (nav pill, week-strip settle). */
    fun standardPx(): SpringSpec<Float> =
        spring(dampingRatio = 0.9f, stiffness = 500f, visibilityThreshold = SETTLE_DISTANCE_PX)

    /** [morph] for the composer sheet's pixel drag offset. */
    fun sheetSettle(): SpringSpec<Float> =
        spring(dampingRatio = 1f, stiffness = 500f, visibilityThreshold = SETTLE_DISTANCE_PX)

    /** [leaveReturn] for 0..1 progress: tail cut at a thousandth. */
    fun leaveReturnProgress(leaving: Boolean): SpringSpec<Float> =
        spring(
            dampingRatio = 0.75f,
            stiffness = if (leaving) 720f else 300f,
            visibilityThreshold = SETTLE_DISTANCE_PROGRESS,
        )

    /** [effects] paired with [leaveReturnProgress], same threshold. */
    fun effectsProgress(leaving: Boolean): SpringSpec<Float> =
        spring(
            dampingRatio = 1f,
            stiffness = if (leaving) 625f else 256f,
            visibilityThreshold = SETTLE_DISTANCE_PROGRESS,
        )

    // ---- Gesture projection + settle math (pure, unit-tested) ----

    /** How far ahead a release is projected when deciding its landing. */
    const val PROJECTION_SECONDS = 0.15f

    /** Within this distance (px) at low speed, a spring is settled. */
    const val SETTLE_DISTANCE_PX = 0.5f

    /** Below this speed (px/s) the settle snap is invisible. */
    const val SETTLE_VELOCITY_PX_PER_SEC = 40f

    /** Progress (0..1) equivalents of the pixel settle thresholds. */
    const val SETTLE_DISTANCE_PROGRESS = 0.001f
    const val SETTLE_VELOCITY_PROGRESS_PER_SEC = 0.02f

    /**
     * Fraction of a spring's natural velocity scale
     * (sqrt(stiffness) * distance) seeded when a motion starts from
     * rest, so the first frame already moves instead of easing in
     * from a standstill. Small enough to read as continuity, not a
     * jump: the spring itself supplies the rest within a frame or two.
     */
    const val FIRST_FRAME_SEED_FRACTION = 0.06f

    /**
     * Where a dragged surface would land if it kept its release
     * velocity for [PROJECTION_SECONDS]. Dismiss/settle decisions use
     * this projected landing, not the raw release offset, so a short
     * fast flick dismisses and a long drag flicked back up settles.
     */
    fun projectedLanding(
        offsetPx: Float,
        velocityPxPerSec: Float,
        projectionSeconds: Float = PROJECTION_SECONDS,
    ): Float = offsetPx + velocityPxPerSec * projectionSeconds

    /** Composer sheet: dismiss when the projected landing passes [thresholdPx]. */
    fun sheetShouldDismiss(offsetPx: Float, velocityPxPerSec: Float, thresholdPx: Float): Boolean =
        projectedLanding(offsetPx, velocityPxPerSec) > thresholdPx

    /**
     * Week strip: +1 = next week, -1 = previous, 0 = stay, decided by
     * the projected landing of the swipe (drag left / flick left
     * advances). A slow drag past the threshold still changes week;
     * a short flick now does too, and a drag flicked back does not.
     */
    fun weekSwipeDirection(
        dragDistancePx: Float,
        velocityPxPerSec: Float,
        thresholdPx: Float = 72f,
    ): Int {
        val projected = projectedLanding(dragDistancePx, velocityPxPerSec)
        return when {
            projected < -thresholdPx -> 1
            projected > thresholdPx -> -1
            else -> 0
        }
    }

    /** True when snapping the remaining [distancePx] would be invisible. */
    fun isSettledPx(distancePx: Float, velocityPxPerSec: Float): Boolean =
        abs(distancePx) <= SETTLE_DISTANCE_PX &&
            abs(velocityPxPerSec) <= SETTLE_VELOCITY_PX_PER_SEC

    /** Progress-space twin of [isSettledPx]. */
    fun isSettledProgress(distance: Float, velocityPerSec: Float): Boolean =
        abs(distance) <= SETTLE_DISTANCE_PROGRESS &&
            abs(velocityPerSec) <= SETTLE_VELOCITY_PROGRESS_PER_SEC

    /**
     * The initial velocity a spring should start with so motion is
     * continuous across a handoff (finger release, mid-flight
     * retarget, cancel):
     *
     * - Moving *away* from the new target (a reversal): the current
     *   velocity is preserved exactly — the spring decelerates and
     *   comes back, never resetting to a standstill.
     * - Moving toward it: the current velocity is kept, raised to the
     *   first-frame seed when [seedFirstFrame] and it would otherwise
     *   start (nearly) still.
     * - With [capTowardVelocity], toward-target speed is capped at
     *   sqrt(stiffness) * distance, the most a critically damped
     *   spring can take without crossing past its target (the sheet
     *   must not settle up through the keyboard gap).
     */
    fun continuityVelocity(
        current: Float,
        target: Float,
        currentVelocity: Float,
        stiffness: Float,
        seedFirstFrame: Boolean = false,
        capTowardVelocity: Boolean = false,
    ): Float {
        val distance = target - current
        if (distance == 0f) return currentVelocity
        val direction = sign(distance)
        val toward = currentVelocity * direction
        if (toward < 0f) return currentVelocity
        val naturalScale = sqrt(stiffness) * abs(distance)
        var result = toward
        if (seedFirstFrame) {
            result = max(result, naturalScale * FIRST_FRAME_SEED_FRACTION)
        }
        if (capTowardVelocity) {
            result = min(result, naturalScale)
        }
        return direction * result
    }
}

/**
 * [Animatable.animateTo] for pixel offsets with velocity continuity:
 * a finger-release velocity is handed into the spring instead of
 * starting from rest, a mid-flight retarget keeps the running
 * velocity, and an already-settled offset (within
 * [Motion.SETTLE_DISTANCE_PX] at low speed) snaps instead of running
 * an invisible tail. See [Motion.continuityVelocity] for the rules.
 */
internal suspend fun Animatable<Float, AnimationVector1D>.animatePxTo(
    targetValue: Float,
    animationSpec: SpringSpec<Float>,
    releaseVelocity: Float? = null,
    seedFirstFrame: Boolean = false,
    capTowardVelocity: Boolean = false,
) {
    val startVelocity = releaseVelocity ?: velocity
    if (Motion.isSettledPx(targetValue - value, startVelocity)) {
        snapTo(targetValue)
        return
    }
    animateTo(
        targetValue,
        animationSpec,
        initialVelocity = Motion.continuityVelocity(
            current = value,
            target = targetValue,
            currentVelocity = startVelocity,
            stiffness = animationSpec.stiffness,
            seedFirstFrame = seedFirstFrame,
            capTowardVelocity = capTowardVelocity,
        ),
    )
}

/** Progress-space (0..1) twin of [animatePxTo]. */
internal suspend fun Animatable<Float, AnimationVector1D>.animateProgressTo(
    targetValue: Float,
    animationSpec: SpringSpec<Float>,
    releaseVelocity: Float? = null,
    seedFirstFrame: Boolean = false,
) {
    val startVelocity = releaseVelocity ?: velocity
    if (Motion.isSettledProgress(targetValue - value, startVelocity)) {
        snapTo(targetValue)
        return
    }
    animateTo(
        targetValue,
        animationSpec,
        initialVelocity = Motion.continuityVelocity(
            current = value,
            target = targetValue,
            currentVelocity = startVelocity,
            stiffness = animationSpec.stiffness,
            seedFirstFrame = seedFirstFrame,
        ),
    )
}
