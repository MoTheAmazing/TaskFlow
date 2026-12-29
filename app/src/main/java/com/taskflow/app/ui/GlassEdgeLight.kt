package com.taskflow.app.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Subtle glass edge light for translucent floating surfaces (the floating
 * nav pill and the top bar strip over progressive blur). Draws a whisper-thin
 * bright top-edge highlight and a soft downward inner glow so light appears
 * to catch the upper edge of the glass.
 *
 * Independent of the blur toggle, but shares the system power-save and
 * reduced-motion gates via [glassEdgeLightGate]. No API 31+ requirement
 * because it uses pure Compose gradients and clipped outline strokes.
 */

/** The user's Appearance > Glass edge light toggle, provided by TaskflowApp. */
internal val LocalGlassEdgeLightEnabled = staticCompositionLocalOf { true }

/** Theme-tuned intensities for the glass edge light effect. */
internal data class GlassEdgeLightSpec(
    val topHighlightAlpha: Float,
    val innerGlowAlpha: Float,
    val sideEdgeAlpha: Float,
    val glowHeightDp: Float,
)

/** Pure gate, split out so the three-way AND is unit-testable. */
internal fun glassEdgeLightGate(
    userEnabled: Boolean,
    powerSaveMode: Boolean,
    reducedMotion: Boolean,
): Boolean =
    userEnabled && !powerSaveMode && !reducedMotion

/**
 * Theme-tuned edge light spec:
 * - AMOLED: restrained so the top rim never glares against true black.
 * - Dark (Tide / Forest): balanced specular catch over translucent surfaces.
 * - Light: barely visible top sheen only — no side stroke and never a white border.
 */
internal fun glassEdgeLightSpec(
    isDark: Boolean,
    isAmoled: Boolean,
): GlassEdgeLightSpec = when {
    isAmoled -> GlassEdgeLightSpec(
        topHighlightAlpha = 0.14f,
        innerGlowAlpha = 0.055f,
        sideEdgeAlpha = 0.03f,
        glowHeightDp = 16f,
    )
    isDark -> GlassEdgeLightSpec(
        topHighlightAlpha = 0.22f,
        innerGlowAlpha = 0.085f,
        sideEdgeAlpha = 0.045f,
        glowHeightDp = 18f,
    )
    else -> GlassEdgeLightSpec(
        topHighlightAlpha = 0.28f,
        innerGlowAlpha = 0.05f,
        sideEdgeAlpha = 0f,
        glowHeightDp = 14f,
    )
}

internal fun isGlassEdgeLightEnabled(context: Context, userEnabled: Boolean = true): Boolean =
    glassEdgeLightGate(
        userEnabled = userEnabled,
        powerSaveMode = isPowerSaveMode(context),
        reducedMotion = isReducedMotionEnabled(context),
    )

/**
 * Why glass edge light is currently paused regardless of the toggle, for the
 * Appearance subtitle; null when it can run.
 */
internal fun glassEdgeLightUnavailableReason(context: Context): String? = when {
    isPowerSaveMode(context) ->
        "Paused while battery saver is on"
    isReducedMotionEnabled(context) ->
        "Paused while reduced motion is on"
    else -> null
}

/**
 * The gated glass edge light state for composables: reads the toggle from
 * [LocalGlassEdgeLightEnabled] and re-checks the system gates on every
 * recomposition, independently of [LocalBlurEnabled].
 */
@Composable
internal fun rememberGlassEdgeLightEnabled(): Boolean =
    isGlassEdgeLightEnabled(LocalContext.current, LocalGlassEdgeLightEnabled.current)

/**
 * Draws a subtle bright top-edge highlight + soft inner glow clipped to
 * [shape] (for the floating navigation pill).
 */
internal fun Modifier.glassEdgeLight(
    enabled: Boolean,
    shape: Shape,
    isDark: Boolean,
    isAmoled: Boolean,
    strokeWidth: Dp = 1.dp,
): Modifier {
    if (!enabled) return this
    val spec = glassEdgeLightSpec(isDark = isDark, isAmoled = isAmoled)
    return this.drawWithContent {
        drawContent()
        if (size.width <= 0f || size.height <= 0f) return@drawWithContent
        val outline = shape.createOutline(size, layoutDirection, this)
        val clipPath = Path().apply {
            when (outline) {
                is Outline.Rounded -> addRoundRect(outline.roundRect)
                is Outline.Generic -> addPath(outline.path)
                is Outline.Rectangle -> addRect(outline.rect)
            }
        }
        val highlightBase = Color.White
        val glowHeightPx = spec.glowHeightDp.dp.toPx().coerceAtMost(size.height)
        val strokePx = strokeWidth.toPx()

        clipPath(clipPath) {
            // Soft downward inner glow just beneath the upper edge.
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to highlightBase.copy(alpha = spec.innerGlowAlpha),
                        0.45f to highlightBase.copy(alpha = spec.innerGlowAlpha * 0.35f),
                        1f to Color.Transparent,
                    ),
                    startY = 0f,
                    endY = glowHeightPx,
                ),
                topLeft = Offset.Zero,
                size = Size(size.width, glowHeightPx),
            )

            // Crisp top-edge highlight fading gracefully around the shoulders.
            val cornerRadius = when (outline) {
                is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
                else -> 0f
            }
            val inset = strokePx / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to highlightBase.copy(alpha = spec.topHighlightAlpha),
                        0.28f to highlightBase.copy(alpha = spec.sideEdgeAlpha),
                        0.6f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height,
                ),
                topLeft = Offset(inset, inset),
                size = Size(
                    (size.width - strokePx).coerceAtLeast(0f),
                    (size.height - strokePx).coerceAtLeast(0f),
                ),
                cornerRadius = CornerRadius(
                    (cornerRadius - inset).coerceAtLeast(0f),
                ),
                style = Stroke(width = strokePx),
            )
        }
    }
}

/**
 * Draws a subtle feathered top-edge highlight + soft inner glow across the
 * full-width top bar strip over the progressive blur.
 */
internal fun Modifier.topBarGlassEdgeLight(
    enabled: Boolean,
    isDark: Boolean,
    isAmoled: Boolean,
    strokeWidth: Dp = 1.dp,
): Modifier {
    if (!enabled) return this
    val spec = glassEdgeLightSpec(isDark = isDark, isAmoled = isAmoled)
    return this.drawWithContent {
        drawContent()
        if (size.width <= 0f || size.height <= 0f) return@drawWithContent
        val highlightBase = Color.White
        val glowHeightPx = (spec.glowHeightDp * 1.4f).dp.toPx().coerceAtMost(size.height)
        val strokePx = strokeWidth.toPx()

        // Soft top inner wash over the translucent blur strip.
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to highlightBase.copy(alpha = spec.innerGlowAlpha * 0.85f),
                    0.5f to highlightBase.copy(alpha = spec.innerGlowAlpha * 0.25f),
                    1f to Color.Transparent,
                ),
                startY = 0f,
                endY = glowHeightPx,
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, glowHeightPx),
        )

        // Horizontally feathered top-edge glint (no harsh corner clipping).
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0f to Color.Transparent,
                    0.18f to highlightBase.copy(alpha = spec.topHighlightAlpha * 0.55f),
                    0.5f to highlightBase.copy(alpha = spec.topHighlightAlpha * 0.85f),
                    0.82f to highlightBase.copy(alpha = spec.topHighlightAlpha * 0.55f),
                    1f to Color.Transparent,
                ),
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, strokePx),
        )
    }
}
