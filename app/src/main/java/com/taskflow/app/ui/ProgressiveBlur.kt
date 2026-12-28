package com.taskflow.app.ui

import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.draw.blur
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Native progressive blur (Compose 1.13 Modifier.blur builder API).
 * Uniform blur needs API 31+; progressive (spatially-varying) blur needs API 33+ and renders unblurred below that.
 *
 * Every blur in the app (floating nav translucency, composer backdrop,
 * top/bottom edge melt) goes through the one gate in [blurGate]: the
 * user's Appearance toggle AND API 31+ AND battery saver off AND
 * reduced motion off. Any one of them turns all blur off, and the
 * opaque/scrim fallbacks at each call site take over.
 */

/** The user's Appearance > Blur effects toggle, provided by TaskflowApp. */
internal val LocalBlurEnabled = staticCompositionLocalOf { true }

/** Pure gate, split out so the four-way AND is unit-testable. */
internal fun blurGate(
    userEnabled: Boolean,
    sdkInt: Int,
    powerSaveMode: Boolean,
    reducedMotion: Boolean,
): Boolean =
    userEnabled &&
        sdkInt >= Build.VERSION_CODES.S &&
        !powerSaveMode &&
        !reducedMotion

/**
 * Reduced motion = the system animator duration scale is 0 (the same
 * signal the composer morph already uses to shorten its animation).
 */
internal fun isReducedMotionEnabled(context: Context): Boolean =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ) == 0f

internal fun isPowerSaveMode(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return powerManager?.isPowerSaveMode == true
}

internal fun isBlurEnabled(context: Context, userEnabled: Boolean = true): Boolean =
    blurGate(
        userEnabled = userEnabled,
        sdkInt = Build.VERSION.SDK_INT,
        powerSaveMode = isPowerSaveMode(context),
        reducedMotion = isReducedMotionEnabled(context),
    )

/**
 * Why blur is currently unavailable regardless of the toggle, for the
 * Appearance subtitle; null when blur can actually run. Battery saver
 * is checked first as the most likely transient cause.
 */
internal fun blurUnavailableReason(context: Context): String? = when {
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ->
        "Needs Android 12 or newer"
    isPowerSaveMode(context) ->
        "Paused while battery saver is on"
    isReducedMotionEnabled(context) ->
        "Paused while reduced motion is on"
    else -> null
}

/**
 * The gated blur state for composables: reads the toggle from
 * [LocalBlurEnabled] and re-checks the system gates on every
 * recomposition, so flipping battery saver or the toggle takes
 * effect without restarting the app.
 */
@Composable
internal fun rememberBlurEnabled(): Boolean =
    isBlurEnabled(LocalContext.current, LocalBlurEnabled.current)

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

/** Height of the top bar row itself (12dp padding + 48dp buttons + 12dp). */
internal val TOP_BAR_HEIGHT = 72.dp

/** Short fade tail below the top bar so the cutoff never reads as a slice. */
internal val TOP_EDGE_TAIL = 16.dp

/**
 * The one top margin below the top bar for every main page
 * (Today/Upcoming/Projects/Done/Settings/Search): first heading (or
 * the search field) rests this far below the bar, exactly at the
 * blur strip's end (radius 0), sharp at rest.
 */
internal val PAGE_TOP_MARGIN = 16.dp

/** Top content padding: status-bar inset + [TOP_BAR_HEIGHT] + [PAGE_TOP_MARGIN]. */
@Composable
internal fun pageTopPadding(): Dp = topContentPadding(marginBelowBar = PAGE_TOP_MARGIN)

/**
 * Top content padding: status-bar inset + [TOP_BAR_HEIGHT] +
 * [marginBelowBar]. Prefer [pageTopPadding] so pages stay unified.
 */
@Composable
internal fun topContentPadding(marginBelowBar: Dp): Dp {
    val density = LocalDensity.current
    val statusBarTop = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    return statusBarTop + TOP_BAR_HEIGHT + marginBelowBar
}

/**
 * One progressive-blur spec for both screen edges: content melts as it
 * scrolls under the top bar (radius ramps up toward the status bar,
 * confined to the status-bar + top-bar strip, [topStripFraction] of the
 * content height) and, when [bottomEnabled], under the floating nav.
 * Zone confinement is the point: at rest, screen content starts below
 * the strip (see [topContentPadding]), so nothing sits blurred at rest.
 *
 * The top ramp is a gentler cousin of the bottom nav blur: the strip
 * (~112dp) is much shorter than the bottom ramp zone (~170dp), so a
 * straight mirror read harsh/less progressive. Lower 24dp max and a
 * long, gradual curve with several intermediate stops spread over the
 * whole strip (24 -> 15 -> 9 -> 4 -> 1.5 -> 0) so the melt is spread
 * out instead of concentrated near the bar's bottom edge. Radius is
 * under 2dp in the last 10% of the strip, so content resting a few dp
 * inside the fade tail (Settings) still reads sharp.
 */
internal fun Modifier.edgeProgressiveBlur(
    enabled: Boolean,
    topStripFraction: Float,
    bottomEnabled: Boolean,
    topMaxRadius: Dp = 24.dp,
    bottomMaxRadius: Dp = 28.dp,
): Modifier {
    if (!enabled) return this
    val top = topStripFraction.coerceIn(0.02f, 0.4f)
    val stops = mutableListOf(
        BlurStop(fraction = 0.0f, radius = topMaxRadius),
        BlurStop(fraction = top * 0.25f, radius = topMaxRadius * 0.625f),
        BlurStop(fraction = top * 0.50f, radius = topMaxRadius * 0.375f),
        BlurStop(fraction = top * 0.75f, radius = topMaxRadius * 0.167f),
        BlurStop(fraction = top * 0.90f, radius = topMaxRadius * 0.0625f),
        BlurStop(fraction = top, radius = 0.dp),
    )
    if (bottomEnabled) {
        stops += BlurStop(fraction = 0.80f, radius = 0.dp)
        stops += BlurStop(fraction = 0.91f, radius = bottomMaxRadius * 0.45f)
        stops += BlurStop(fraction = 1.0f, radius = bottomMaxRadius)
    } else {
        stops += BlurStop(fraction = 1.0f, radius = 0.dp)
    }
    return this.blur {
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(stops)
    }
}

/**
 * Bottom content padding for scrolling feeds, so the last item can scroll
 * fully clear of everything overlaid at the bottom edge:
 * floating nav top edge = nav-bar inset + 16dp margin + 68dp pill;
 * FAB top edge = 16dp Scaffold margin + 100dp bottom padding + 56dp FAB
 * = 172dp from the bottom; the progressive blur ramps over the bottom
 * 20% of the content height (~170dp on a tall phone), so 112dp left the
 * last item inside the blur. 192dp clears the FAB with 20dp breathing
 * room and sits above the blur ramp. Full-width nav needs less (content
 * is already padded by the bottom bar, blur off) but shares the constant
 * so every feed scrolls the same.
 */
internal val FEED_BOTTOM_CLEARANCE = 192.dp

/** Height of the search-results melt strip under the search field. */
internal val SEARCH_TOP_STRIP = 64.dp

/**
 * Scroll-gated top strip blur for the search results list: results melt
 * as they pass under the search field, but ONLY in proportion to how far
 * the list has actually scrolled ([gate] 0 at rest -> 1 once scrolled a
 * strip-height). At rest every stop is 0dp, so the first heading is
 * fully sharp — the blur-everywhere prototype (PR #28) blurred it at
 * rest, which is why it was parked. The modifier stays attached with
 * zero radii at rest so its structure never flips mid-scroll.
 *
 * [stripFraction] is [SEARCH_TOP_STRIP] as a fraction of the list
 * height. Callers pass enabled=false whenever the blur gate is off
 * ([rememberBlurEnabled]: toggle, battery saver, below API 31 or
 * reduced motion) and show a plain divider instead.
 */
internal fun Modifier.searchTopStripBlur(
    enabled: Boolean,
    gate: Float,
    stripFraction: Float,
    maxRadius: Dp = 24.dp,
): Modifier {
    if (!enabled) return this
    val g = gate.coerceIn(0f, 1f)
    val strip = stripFraction.coerceIn(0.01f, 0.25f)
    val max = maxRadius * g
    return this.blur {
        blurRadiusSpec = BlurRadiusSpec.verticalGradient(
            // Same long gradual curve as the top-bar melt
            // (24 -> 15 -> 9 -> 4 -> 1.5 -> 0), scaled to max:
            // the old 3-stop ramp over a 28dp strip read as a
            // blurred band under a hard black cutoff.
            listOf(
                BlurStop(fraction = 0.0f, radius = max),
                BlurStop(fraction = strip * 0.25f, radius = max * 0.625f),
                BlurStop(fraction = strip * 0.50f, radius = max * 0.375f),
                BlurStop(fraction = strip * 0.75f, radius = max * 0.167f),
                BlurStop(fraction = strip * 0.90f, radius = max * 0.0625f),
                BlurStop(fraction = strip, radius = 0.dp),
                BlurStop(fraction = 1.0f, radius = 0.dp),
            ),
        )
    }
}

/**
 * Backdrop blur for composer dropdown menus (Compose 1.13 popup window
 * blur): the sheet and page behind the menu soften so the segmented
 * cards separate without a heavy scrim. Behind the same gate as
 * every other blur ([rememberBlurEnabled]); when it is off the
 * radius is 0 with no window scrim — the composer keeps its existing
 * menu-open scrim darkening as the fallback separation.
 */
@Composable
internal fun blurredPopupProperties(): PopupProperties {
    val enabled = rememberBlurEnabled()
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

