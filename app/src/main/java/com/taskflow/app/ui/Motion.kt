package com.taskflow.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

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
     * [effects] separately so it never overshoots. Stiffness 460
     * settles in roughly 350ms: quick enough that the Undo toast and
     * the collapse read as one event, slow enough to see the shrink.
     */
    fun <T> leaveReturn(): SpringSpec<T> =
        spring(dampingRatio = 0.75f, stiffness = 460f)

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
}
