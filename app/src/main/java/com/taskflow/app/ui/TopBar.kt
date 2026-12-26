package com.taskflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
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
    darkTheme: Boolean,
    canToggleTheme: Boolean,
    settingsPage: Boolean,
    searchPage: Boolean,
    settingsPageTitle: String = "Settings",
    projectPageTitle: String?,
    onThemeClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onBackClick: () -> Unit,
    onSearchClick: () -> Unit,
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
                (fadeIn(tween(200)) + slideInVertically(tween(240, easing = FastOutSlowInEasing)) { if (targetState != null) 8 else -8 })
                    .togetherWith(fadeOut(tween(140)) + slideOutVertically(tween(180)) { if (targetState != null) -5 else 5 })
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
                Row(
                    modifier = Modifier.padding(start = 22.dp),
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
                        "taskflow",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onBackground,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedVisibility(
            visible = !settingsPage && !searchPage && projectPageTitle == null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(130)),
        ) {
            IconButton(onClick = onSearchClick) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = colors.onSurfaceVariant, modifier = Modifier.size(24.dp))
            }
        }
        AnimatedVisibility(
            visible = !settingsPage && !searchPage && canToggleTheme,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(130)),
        ) {
            IconButton(onClick = onThemeClick) {
                AnimatedContent(
                    targetState = darkTheme,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.72f, animationSpec = tween(200)))
                            .togetherWith(fadeOut(tween(120)) + scaleOut(targetScale = 0.72f, animationSpec = tween(150)))
                    },
                    label = "themeToggleIcon",
                ) { isDark ->
                    Icon(
                        if (isDark) Icons.Rounded.LightMode else Icons.Rounded.NightsStay,
                        contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = !settingsPage && !searchPage,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(130)),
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
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.7f, animationSpec = tween(150)),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.7f, animationSpec = tween(120)),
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
