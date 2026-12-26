package com.taskflow.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Shared motion tokens. Spatial motion (slides, scales, sizes, placement)
 * uses springs so interruptions retarget smoothly; alpha and colour stay
 * on tweens because spring overshoot reads wrong on opacity.
 */
object Motion {
    /** Default spatial spring: page/tab slides, expand/shrink, sheet. */
    fun <T> standard(): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = 500f)

    /** Softer, no-overshoot spring: list placement, progress, blur radius. */
    fun <T> gentle(): SpringSpec<T> =
        spring(dampingRatio = 1f, stiffness = 380f)

    /** Quick spring for small scale pops: FAB, icons, search/modal scale. */
    fun <T> snappy(): SpringSpec<T> =
        spring(dampingRatio = 0.85f, stiffness = 650f)

    /**
     * Composer morph bounds: slightly more damped than standard so the
     * sheet settles into place instead of overshooting and bouncing,
     * especially when spam open/close reverses it mid-flight.
     */
    fun <T> morph(): SpringSpec<T> =
        spring(dampingRatio = 0.95f, stiffness = 450f)

    /** Alpha/colour tween; duration preserved from the original call site. */
    fun <T> fade(durationMillis: Int): TweenSpec<T> =
        tween(durationMillis, easing = FastOutSlowInEasing)
}
