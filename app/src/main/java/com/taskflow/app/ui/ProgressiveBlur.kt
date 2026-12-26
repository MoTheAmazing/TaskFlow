package com.taskflow.app.ui

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties

/**
 * Native progressive blur (Compose 1.13 Modifier.blur builder API).
 * Uniform blur needs API 31+; progressive (spatially-varying) blur needs API 33+ and renders unblurred below that. Skipped in battery saver.
 */
internal fun isBlurEnabled(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return powerManager?.isPowerSaveMode != true
}

/**
 * Progressive blur that ramps up toward the bottom edge, so content
 * softens as it scrolls under the floating navigation pill.
 */
internal fun Modifier.bottomProgressiveBlur(enabled: Boolean, maxRadius: Dp = 28.dp): Modifier {
    if (!enabled) return this
    return this.blur {
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(
            listOf(
                BlurStop(fraction = 0.0f, radius = 0.dp),
                BlurStop(fraction = 0.80f, radius = 0.dp),
                BlurStop(fraction = 0.91f, radius = maxRadius * 0.45f),
                BlurStop(fraction = 1.0f, radius = maxRadius),
            ),
        )
    }
}

/**
 * Progressive blur at the top and/or bottom edges of a content area, so
 * items melt as they scroll under the header / floating nav. Chrome
 * (top bar, search field) lives outside the blurred area and stays sharp.
 */
internal fun Modifier.edgeProgressiveBlur(
    enabled: Boolean,
    top: Boolean = true,
    bottom: Boolean = true,
    topRadius: Dp = 20.dp,
    bottomRadius: Dp = 28.dp,
): Modifier {
    if (!enabled || (!top && !bottom)) return this
    return this.blur {
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(
            listOf(
                BlurStop(fraction = 0.0f, radius = if (top) topRadius else 0.dp),
                BlurStop(fraction = 0.045f, radius = if (top) topRadius * 0.45f else 0.dp),
                BlurStop(fraction = 0.10f, radius = 0.dp),
                BlurStop(fraction = 0.80f, radius = 0.dp),
                BlurStop(fraction = 0.91f, radius = if (bottom) bottomRadius * 0.45f else 0.dp),
                BlurStop(fraction = 1.0f, radius = if (bottom) bottomRadius else 0.dp),
            ),
        )
    }
}

/** Top-edge-only variant, e.g. search results under the search field. */
internal fun Modifier.topProgressiveBlur(enabled: Boolean, maxRadius: Dp = 20.dp): Modifier =
    edgeProgressiveBlur(enabled, top = true, bottom = false, topRadius = maxRadius)

/**
 * Dialog window blur (Compose 1.13): whole screen behind the dialog
 * blurs, so the dim scrim can be lighter. Below API 31 / in battery
 * saver the blur is skipped by the platform and the scrim stays at the
 * usual strength so separation is never lost.
 */
@Composable
internal fun blurredDialogProperties(): DialogProperties {
    val enabled = isBlurEnabled(LocalContext.current)
    return DialogProperties(
        blurBehindRadius = if (enabled) 18.dp else 0.dp,
        scrimAlpha = if (enabled) 0.18f else 0.32f,
    )
}

/** Popup (dropdown menu) variant: gentler, menus are small. */
@Composable
internal fun blurredPopupProperties(): PopupProperties {
    val enabled = isBlurEnabled(LocalContext.current)
    return PopupProperties(
        focusable = false,
        blurBehindRadius = if (enabled) 12.dp else 0.dp,
        scrimAlpha = if (enabled) 0.08f else 0f,
    )
}

/** Uniform blur for the page behind the composer sheet. */
internal fun Modifier.uniformBlur(enabled: Boolean, radius: Dp): Modifier {
    if (!enabled || radius <= 0.dp) return this
    return this.blur(radius)
}
