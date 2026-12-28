package com.taskflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun TopBar(
    settingsPage: Boolean,
    searchPage: Boolean,
    settingsPageTitle: String = "Settings",
    projectPageTitle: String?,
    onSettingsClick: () -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
    // Collapsing greeting (Today only): [compactTitle] is the same
    // greeting the large header shows, landed in the bar. Progress
    // and gate are read only inside graphicsLayer below, so scroll
    // frames never recompose the bar. The gate fades the compact
    // greeting back to the logo cluster when leaving Today.
    compactTitle: String? = null,
    collapseProgress: State<Float>? = null,
    collapseGate: State<Float>? = null,
    reducedMotion: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedContent(
            targetState = when {
                searchPage -> "Search"
                settingsPage -> settingsPageTitle
                else -> projectPageTitle
            },
            transitionSpec = {
                (fadeIn(Motion.fade(200)) + slideInVertically(Motion.standard()) { if (targetState != null) 8 else -8 })
                    .togetherWith(fadeOut(Motion.fade(140)) + slideOutVertically(Motion.standard()) { if (targetState != null) -5 else 5 })
            },
            label = "topBarTitle",
        ) { pageTitle ->
            if (pageTitle != null) {
                Row(
                    modifier = Modifier.padding(start = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(24.dp))
                    }
                    Text(pageTitle, style = MaterialTheme.typography.titleLarge, color = colors.onBackground)
                }
            } else {
                // Logo cluster and compact greeting share the left
                // slot and crossfade on scroll progress: the logo
                // leaves first (0.1-0.5), then the greeting the
                // large header shrank into lands at the same 22dp
                // gutter (0.5-1). Both transforms live in the layer
                // phase; layout never moves, so the search/settings
                // icons cannot shift mid-scroll.
                val effectiveProgress = {
                    ((collapseProgress?.value ?: 0f) * (collapseGate?.value ?: 1f))
                        .coerceIn(0f, 1f)
                }
                Box {
                    Row(
                        modifier = Modifier
                            .padding(start = 22.dp)
                            .graphicsLayer {
                                val progress = effectiveProgress()
                                alpha = topBarLogoAlpha(progress, reducedMotion)
                                val scale = topBarLogoScale(progress, reducedMotion)
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                translationY = topBarLogoTranslationYDp(progress, reducedMotion).dp.toPx()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(colors.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "TaskFlow",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.onBackground,
                        )
                    }
                    if (compactTitle != null) {
                        Text(
                            compactTitle,
                            // titleLarge (20sp SemiBold) is exactly
                            // headlineMedium scaled by 20/28, so the
                            // crossfade hands over at the same size
                            // and weight the header shrank to.
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onBackground,
                            maxLines = 1,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 22.dp)
                                // Decorative duplicate: the large
                                // greeting in the list is the one
                                // screen readers announce.
                                .clearAndSetSemantics {}
                                .graphicsLayer {
                                    val progress = effectiveProgress()
                                    alpha = compactGreetingAlpha(progress, reducedMotion)
                                    val scale = compactGreetingScale(progress, reducedMotion)
                                    scaleX = scale
                                    scaleY = scale
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    translationY = compactGreetingTranslationYDp(progress, reducedMotion).dp.toPx()
                                },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = !settingsPage && !searchPage && projectPageTitle == null,
            enter = fadeIn(Motion.fade(180)),
            exit = fadeOut(Motion.fade(130)),
        ) {
            IconButton(onClick = onSearchClick) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = colors.onSurfaceVariant, modifier = Modifier.size(24.dp))
            }
        }
        AnimatedVisibility(
            visible = !settingsPage && !searchPage,
            enter = fadeIn(Motion.fade(180)),
            exit = fadeOut(Motion.fade(130)),
        ) {
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = colors.onSurfaceVariant, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
internal fun SearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }
            .fillMaxWidth()
            .height(56.dp)
            .border(
                width = 1.5.dp,
                color = if (focused) colors.primary else Color.Transparent,
                shape = RoundedCornerShape(28.dp), // intentional: pill, half the 56dp field height
            ),
        singleLine = true,
        placeholder = { Text("Find a task or project", style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
        trailingIcon = {
            AnimatedVisibility(
                visible = value.isNotEmpty(),
                enter = fadeIn(Motion.fade(150)) + scaleIn(initialScale = 0.7f, animationSpec = Motion.snappy()),
                exit = fadeOut(Motion.fade(120)) + scaleOut(targetScale = 0.7f, animationSpec = Motion.snappy()),
            ) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, "Clear search", modifier = Modifier.size(18.dp))
                }
            }
        },
        shape = RoundedCornerShape(28.dp), // intentional: pill, half the 56dp field height
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = colors.surfaceContainerHigh,
            focusedContainerColor = colors.surfaceContainerHigh,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = Color.Transparent,
        ),
    )
}
