package com.taskflow.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Pure interpolation helpers for the cold-start splash morph so the geometry
 * values stay clean and unit-testable.
 */
internal object SplashMorph {
    const val LOGO_SIZE_DP = 72f
    const val INITIAL_SCALE = 0.88f
    const val FINAL_SCALE = 1f
    const val INITIAL_CORNER_DP = 36f // circle (half of LOGO_SIZE_DP)
    const val FINAL_CORNER_DP = 20f // rounded square matching Tide/TaskFlow mark
    const val FADE_DURATION_MS = 280
    const val REDUCED_MOTION_FADE_MS = 160

    fun scaleFor(progress: Float): Float =
        INITIAL_SCALE + (FINAL_SCALE - INITIAL_SCALE) * progress

    fun cornerRadiusDpFor(progress: Float): Float =
        (INITIAL_CORNER_DP + (FINAL_CORNER_DP - INITIAL_CORNER_DP) * progress)
            .coerceIn(0f, INITIAL_CORNER_DP)

    fun iconScaleFor(progress: Float): Float =
        0.84f + 0.16f * progress
}

/**
 * Cold-start splash mark overlay.
 *
 * - Rendered immediately while appearance preferences load ([ready] == false)
 *   so there is no blank flash or layout jump when the real UI mounts underneath.
 * - As soon as [ready] becomes true (first content is already composed beneath
 *   it with zero delay), the logo scales and morphs in place from a circle to
 *   the rounded TaskFlow mark using [Motion.standard] (0.9 / 500) while the
 *   overlay fades smoothly into the app using [Motion.fade].
 * - Under reduced motion, the logo holds steady and only fades out.
 */
@Composable
internal fun SplashMorphOverlay(
    ready: Boolean,
    backgroundColor: Color,
    logoColor: Color,
    checkColor: Color,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }
    val morphProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(ready, reducedMotion) {
        if (!ready) return@LaunchedEffect
        if (reducedMotion) {
            overlayAlpha.animateTo(
                targetValue = 0f,
                animationSpec = Motion.fade(SplashMorph.REDUCED_MOTION_FADE_MS),
            )
            onFinished()
            return@LaunchedEffect
        }
        val morphJob = launch {
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = Motion.standard(),
            )
        }
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = Motion.fade(SplashMorph.FADE_DURATION_MS),
        )
        morphJob.join()
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value.coerceIn(0f, 1f) }
            .background(backgroundColor),
        contentAlignment = Alignment.Center,
    ) {
        val p = morphProgress.value
        val scale = if (reducedMotion) 1f else SplashMorph.scaleFor(p)
        val cornerDp = if (reducedMotion) {
            SplashMorph.FINAL_CORNER_DP
        } else {
            SplashMorph.cornerRadiusDpFor(p)
        }
        val iconScale = if (reducedMotion) 1f else SplashMorph.iconScaleFor(p)
        Box(
            modifier = Modifier
                .size(SplashMorph.LOGO_SIZE_DP.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .background(
                    color = logoColor,
                    shape = RoundedCornerShape(cornerDp.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = checkColor,
                modifier = Modifier
                    .size(38.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
            )
        }
    }
}
