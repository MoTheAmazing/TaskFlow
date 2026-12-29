package com.taskflow.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * The one dialog style for the whole app, replacing the stock Material
 * AlertDialogs so dialogs match the segmented Settings groups: a
 * surfaceContainerHigh shell at the extraLarge (32dp) shape, holding
 * grouped surfaceBright rows whose outer corners are concentric with
 * the shell (32 - 12dp padding = 20dp), 4dp inner corners and 2dp gaps. The title and body share the top row; dismiss and confirm
 * are their own bottom segments, confirm tinted primaryContainer (or
 * errorContainer for destructive actions).
 *
 * Behind the dialog, a tasteful blur where the platform supports it:
 * DialogProperties blurBehindRadius behind the same gate as every
 * other blur ([rememberBlurEnabled]: Appearance toggle, API 31+,
 * battery saver and reduced motion), with a light scrim. Where blur
 * is unavailable
 * the radius is 0 and the scrim deepens instead, so the dialog still
 * separates cleanly from the screen behind it.
 *
 * Behaviour matches AlertDialog: back press and outside taps call
 * [onDismissRequest]; [onDismiss] defaults to it and exists for dialogs
 * whose dismiss button does more than a bare dismissal.
 */
@Composable
internal fun TaskflowDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmLabel: String? = null,
    onConfirm: () -> Unit = {},
    confirmEnabled: Boolean = true,
    confirmDestructive: Boolean = false,
    dismissLabel: String? = null,
    onDismiss: () -> Unit = onDismissRequest,
    scrollableContent: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val blurOn = rememberBlurEnabled()
    val hasActions = confirmLabel != null || dismissLabel != null
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            blurBehindRadius = if (blurOn) 18.dp else 0.dp,
            scrimAlpha = if (blurOn) 0.18f else 0.32f,
        ),
    ) {
        Surface(
            color = colors.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                // Title + body segment. Bottom corners only round off
                // fully when there is no action row beneath it.
                Surface(
                    color = colors.surfaceBright,
                    // Concentric with the 32dp shell across its 12dp
                    // padding: 32 - 12 = 20 (was 24, which pinched
                    // the gap at the diagonal).
                    shape = RoundedCornerShape(
                        topStart = concentricRadius(32.dp, 12.dp),
                        topEnd = concentricRadius(32.dp, 12.dp),
                        bottomStart = if (hasActions) 4.dp else concentricRadius(32.dp, 12.dp),
                        bottomEnd = if (hasActions) 4.dp else concentricRadius(32.dp, 12.dp),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (scrollableContent) {
                                    Modifier
                                        .heightIn(max = 560.dp)
                                        .verticalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                },
                            )
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onSurface,
                        )
                        Spacer(Modifier.height(12.dp))
                        CompositionLocalProvider(
                            LocalContentColor provides colors.onSurfaceVariant,
                            LocalTextStyle provides MaterialTheme.typography.bodyMedium,
                        ) {
                            content()
                        }
                    }
                }
                if (hasActions) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (dismissLabel != null) {
                            DialogActionSegment(
                                label = dismissLabel,
                                onClick = onDismiss,
                                containerColor = colors.surfaceBright,
                                contentColor = colors.onSurfaceVariant,
                                shape = RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 4.dp,
                                    bottomStart = concentricRadius(32.dp, 12.dp),
                                    bottomEnd = if (confirmLabel != null) 4.dp else concentricRadius(32.dp, 12.dp),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (confirmLabel != null) {
                            DialogActionSegment(
                                label = confirmLabel,
                                onClick = onConfirm,
                                enabled = confirmEnabled,
                                containerColor = if (confirmDestructive) {
                                    colors.errorContainer
                                } else {
                                    colors.primaryContainer
                                },
                                contentColor = if (confirmDestructive) {
                                    colors.onErrorContainer
                                } else {
                                    colors.onPrimaryContainer
                                },
                                shape = RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 4.dp,
                                    bottomStart = if (dismissLabel != null) 4.dp else concentricRadius(32.dp, 12.dp),
                                    bottomEnd = concentricRadius(32.dp, 12.dp),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One bottom action segment: a full-width button wearing the segment shape. */
@Composable
private fun DialogActionSegment(
    label: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.textButtonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor.copy(alpha = 0.45f),
        ),
        modifier = modifier.height(56.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

/** Centres fixed-width dialog content (the time-picker dials). */
@Composable
internal fun DialogCenteredContent(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Concentric radius rule: a rounded surface nested inside another with
 * [padding] of inset on the corner axes keeps a constant gap to the
 * outer corner only when inner = outer - padding (floored at 0).
 */
internal fun concentricRadius(outer: Dp, padding: Dp): Dp =
    if (outer > padding) outer - padding else 0.dp

/**
 * Radius for a card nested inside a padded surface. Where the inset
 * reaches past the outer corner zone (padding >= outer radius) the
 * concentric value floors at the extraSmall card radius (12dp) instead
 * of 0: the nested card is no longer in the corner's curve, but it
 * must never be rounder than the surface holding it. This is the
 * dialog-content case: 20dp segment - 20dp content padding -> 12dp
 * nested cards (update What's-new/preview, backup Merge/Replace,
 * create-project field), matching momentum next-up's 12dp.
 */
internal fun nestedSurfaceRadius(outer: Dp, padding: Dp): Dp =
    concentricRadius(outer, padding).coerceAtLeast(12.dp)
