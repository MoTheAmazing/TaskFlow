package com.taskflow.app.ui

/**
 * Scroll-linked collapsing greeting for Today, in the Sameer/One UI
 * large-title spirit: the big greeting shrinks into the top bar as
 * the list scrolls, the subtitle and date pill fade out early, and
 * the logo cluster crossfades to the compact greeting.
 *
 * Everything here is a pure function of one progress value (0 at
 * rest, 1 fully collapsed) so the whole motion is unit-testable and
 * perfectly reversible: progress comes straight from the list's
 * scroll offset, never from a timed animation, so reversing
 * mid-scroll, flinging, or spamming scroll just retraces the same
 * curve with no state to get stuck. Callers read progress only
 * inside `graphicsLayer`, keeping scroll frames in the draw phase.
 *
 * Geometry (dp, status-bar inset excluded): the greeting rests with
 * its top at 88 (72 top bar + 16 margin) at headlineMedium 28sp /
 * 34 line height, left edge on the shared 22 gutter. Over
 * [GREETING_COLLAPSE_DISTANCE_DP] of scroll the list carries it up
 * 56, it scales to titleLarge size (20/28) toward its top-left
 * corner, and it drifts an extra 8 up, landing with its top at 24
 * and centre at ~36 — the top bar's centre (12 padding + 24) and
 * the compact greeting's exact slot (titleLarge 26 line height
 * centred in the 48 row, same 22 gutter). The crossfade therefore
 * hands over at matching position, size and weight; the in-list
 * copy also melts into the progressive top blur on the way, while
 * the compact copy sits above the blur and stays sharp.
 *
 * Reduced motion (system animator scale 0, the same signal the blur
 * gate uses): no scale, no translation anywhere — the header,
 * subtitle, logo and compact greeting only fade, over a shorter
 * window so the swap still completes early in the scroll.
 */

/** Scroll distance over which the greeting fully collapses. */
internal const val GREETING_COLLAPSE_DISTANCE_DP = 56f

/** headlineMedium (28sp) scaled to titleLarge (20sp). */
internal const val GREETING_COLLAPSED_SCALE = 20f / 28f

/** The greeting for an hour of day, without trailing punctuation. */
internal fun greetingForHour(hour: Int): String = when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

/**
 * Collapse progress from the list's first visible item. The header
 * is item 0, so once any later item leads, the header has scrolled
 * past the collapse distance and progress is pinned at 1.
 */
internal fun greetingCollapseProgress(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffsetPx: Int,
    collapseDistancePx: Float,
): Float {
    if (collapseDistancePx <= 0f) {
        return if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffsetPx > 0) 1f else 0f
    }
    if (firstVisibleItemIndex > 0) return 1f
    return (firstVisibleItemScrollOffsetPx / collapseDistancePx).coerceIn(0f, 1f)
}

/** Smoothstep easing: zero slope at both ends, so no pop on start/settle. */
internal fun collapseSmoothStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

internal fun collapseLerp(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction.coerceIn(0f, 1f)

/** Eased 0..1 as progress crosses [start]..[end], clamped outside. */
private fun remap(progress: Float, start: Float, end: Float): Float =
    collapseSmoothStep((progress - start) / (end - start))

// ---- Large in-list greeting ----

internal fun greetingScale(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) {
        1f
    } else {
        collapseLerp(1f, GREETING_COLLAPSED_SCALE, collapseSmoothStep(progress))
    }

/** Extra upward drift so the shrunk greeting centres on the bar. */
internal fun greetingTranslationYDp(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else -8f * collapseSmoothStep(progress)

/** Stays solid while it shrinks, fades only for the bar handover. */
internal fun greetingAlpha(progress: Float, reducedMotion: Boolean): Float =
    1f - if (reducedMotion) remap(progress, 0.4f, 0.7f) else remap(progress, 0.55f, 1f)

// ---- Subtitle + date pill row ----

/** Gone by 45% of the collapse, well before the greeting lands. */
internal fun subtitleAlpha(progress: Float): Float =
    1f - remap(progress, 0f, 0.45f)

/** Slight parallax drift up toward the greeting as it fades. */
internal fun subtitleTranslationYDp(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else -6f * collapseSmoothStep(progress)

// ---- Top-bar logo cluster (leaves first) ----

internal fun topBarLogoAlpha(progress: Float, reducedMotion: Boolean): Float =
    1f - if (reducedMotion) remap(progress, 0.3f, 0.6f) else remap(progress, 0.1f, 0.5f)

internal fun topBarLogoScale(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 1f else collapseLerp(1f, 0.92f, remap(progress, 0.1f, 0.5f))

internal fun topBarLogoTranslationYDp(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else -6f * remap(progress, 0.1f, 0.5f)

// ---- Compact greeting in the bar (arrives last) ----

internal fun compactGreetingAlpha(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) remap(progress, 0.4f, 0.7f) else remap(progress, 0.5f, 1f)

/** Rises the last 10dp into the bar slot as it fades in. */
internal fun compactGreetingTranslationYDp(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 0f else collapseLerp(10f, 0f, remap(progress, 0.5f, 1f))

internal fun compactGreetingScale(progress: Float, reducedMotion: Boolean): Float =
    if (reducedMotion) 1f else collapseLerp(0.96f, 1f, remap(progress, 0.5f, 1f))
