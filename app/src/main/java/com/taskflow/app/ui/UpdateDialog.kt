package com.taskflow.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.taskflow.app.core.update.AppUpdate
import com.taskflow.app.core.update.UpdateException
import com.taskflow.app.core.update.UpdateInfo
import com.taskflow.app.core.update.UpdatePreferences
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private sealed interface UpdatePhase {
    data object Idle : UpdatePhase
    data object Downloading : UpdatePhase
    data class NeedsPermission(val file: File) : UpdatePhase
    data class Error(val message: String) : UpdatePhase
}

/**
 * Update dialog. Release notes sit behind a "What's new" button, collapsed
 * by default. [isReinstall] is the manual up-to-date path: with the
 * preview-builds dev option ([devPreviewEnabled]) on it offers reinstalling
 * the current version to test the flow (plus the preview section when
 * [previewInfo]/[previewError] are passed); with it off it is a clean
 * "Latest version installed" notice with no reinstall/test-flow copy.
 * Tapping Later records the version/tag as dismissed so the automatic check
 * stays quiet for it; a manual check can always reopen this.
 */
@Composable
fun UpdateDialog(
    info: UpdateInfo,
    currentVersion: String,
    isReinstall: Boolean,
    onDismiss: () -> Unit,
    previewInfo: UpdateInfo? = null,
    previewError: String? = null,
    devPreviewEnabled: Boolean = false,
    lastCheckedLabel: String? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var phase by remember { mutableStateOf<UpdatePhase>(UpdatePhase.Idle) }
    var progress by remember { mutableFloatStateOf(0f) }
    var notesExpanded by remember(info.version) { mutableStateOf(false) }
    // What the download/install flow is currently acting on: the official
    // release, or the preview build if the user picked that instead.
    var target by remember { mutableStateOf(info) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    val showReinstall = isReinstall && devPreviewEnabled
    val latestInstalled = isReinstall && !devPreviewEnabled
    val showPreviewSection = devPreviewEnabled &&
        (previewInfo != null || previewError != null)

    fun install(file: File) {
        if (target.isPreview) {
            scope.launch {
                UpdatePreferences(context).setLastInstalledPreviewRun(target.previewRun)
            }
        }
        if (AppUpdate.canInstall(context)) {
            // The installer reads the APK through the FileProvider grant,
            // so it stays until the next launch cleans the update cache.
            context.startActivity(AppUpdate.installIntent(context, file))
            onDismiss()
        } else {
            phase = UpdatePhase.NeedsPermission(file)
        }
    }

    // Returning from the unknown-sources settings screen: if the user allowed
    // installs, carry straight on to the installer with the downloaded file.
    LifecycleResumeEffect(phase) {
        val pending = phase as? UpdatePhase.NeedsPermission
        if (pending != null && AppUpdate.canInstall(context)) {
            context.startActivity(AppUpdate.installIntent(context, pending.file))
            onDismiss()
        }
        onPauseOrDispose { }
    }

    fun startDownload(selected: UpdateInfo) {
        target = selected
        phase = UpdatePhase.Downloading
        progress = 0f
        downloadJob = scope.launch {
            try {
                val file = AppUpdate.download(context, selected) { progress = it }
                install(file)
            } catch (e: CancellationException) {
                // User cancelled: download() already removed the partial
                // APK; just return to idle with no error shown.
                phase = UpdatePhase.Idle
                progress = 0f
            } catch (e: UpdateException) {
                phase = UpdatePhase.Error(e.message ?: "Download failed.")
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        phase = UpdatePhase.Idle
        progress = 0f
    }

    // Leaving the dialog mid-download cancels it (and its partial APK).
    DisposableEffect(Unit) {
        onDispose { downloadJob?.cancel() }
    }

    fun dismissForNow() {
        // Abandoning a downloaded-but-not-installed APK removes it.
        if (phase is UpdatePhase.NeedsPermission) {
            scope.launch { AppUpdate.cleanUpdateCache(context) }
        }
        // Up-to-date notices dismiss nothing: there is no pending update to
        // stay quiet about.
        if (isReinstall) {
            onDismiss()
            return
        }
        scope.launch {
            val preferences = UpdatePreferences(context)
            if (info.isPreview) {
                preferences.setDismissedPreviewTag(info.version)
            } else {
                preferences.setDismissedVersion(info.version)
            }
            // Also stay quiet about this preview in automatic checks.
            previewInfo?.let { preferences.setDismissedPreviewTag(it.version) }
        }
        onDismiss()
    }

    TaskflowDialog(
        onDismissRequest = { if (phase !is UpdatePhase.Downloading) dismissForNow() },
        title = when {
            info.isPreview -> "Preview build available"
            isReinstall -> "Latest version installed"
            else -> "Update available"
        },
        confirmLabel = when (phase) {
            is UpdatePhase.Downloading -> null
            is UpdatePhase.NeedsPermission -> "Open settings"
            is UpdatePhase.Error -> "Try again"
            is UpdatePhase.Idle -> when {
                latestInstalled -> "Done"
                info.isPreview -> "Download & install preview"
                showReinstall -> "Reinstall v${info.version}"
                else -> "Download & install"
            }
        },
        onConfirm = {
            when (phase) {
                is UpdatePhase.Downloading -> Unit
                is UpdatePhase.NeedsPermission ->
                    context.startActivity(AppUpdate.unknownSourcesIntent(context))
                is UpdatePhase.Error -> startDownload(target)
                is UpdatePhase.Idle ->
                    if (latestInstalled) onDismiss() else startDownload(info)
            }
        },
        dismissLabel = when {
            phase is UpdatePhase.Downloading -> "Cancel"
            latestInstalled -> null
            isReinstall -> "Close"
            else -> "Later"
        },
        onDismiss = {
            if (phase is UpdatePhase.Downloading) cancelDownload() else dismissForNow()
        },
        scrollableContent = true,
    ) {
        Column {
                if (latestInstalled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "TaskFlow v${info.version}",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = lastCheckedLabel ?: "You're up to date",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    Text(
                        text = when {
                            info.isPreview ->
                                "Preview ${info.version}" +
                                    (info.publishedAtLabel?.let { " · $it" } ?: "") +
                                    " is available. Previews are test builds and may " +
                                    "have unfinished changes."
                            showReinstall ->
                                "TaskFlow v${info.version} is the latest version. " +
                                    "You can reinstall it to test the update flow."
                            else ->
                                "TaskFlow v${info.version} is available " +
                                    "(you have v$currentVersion)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(14.dp))
                ReleaseNotesSection(
                    notes = info.notes,
                    expanded = notesExpanded,
                    onToggle = { notesExpanded = !notesExpanded },
                )
                if (showPreviewSection) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = colors.surfaceContainerHigh,
                        // Nested in the 20dp dialog segment across 20dp
                        // padding: nestedSurfaceRadius floors at 12dp
                        // (was medium/20, as round as its container).
                        shape = RoundedCornerShape(nestedSurfaceRadius(20.dp, 20.dp)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Preview builds (dev)",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            if (previewInfo != null) {
                                Text(
                                    text = "Latest preview: ${previewInfo.version}" +
                                        (previewInfo.publishedAtLabel?.let { " · $it" } ?: "") +
                                        ". Previews are test builds and may have " +
                                        "unfinished changes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                                if (phase is UpdatePhase.Idle || phase is UpdatePhase.Error) {
                                    Spacer(Modifier.height(10.dp))
                                    Button(onClick = { startDownload(previewInfo) }) {
                                        Text("Download & install preview")
                                    }
                                }
                            } else if (previewError != null) {
                                Text(
                                    text = previewError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                when (val current = phase) {
                    is UpdatePhase.Downloading -> {
                        Spacer(Modifier.height(16.dp))
                        if (target.sizeBytes > 0) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Downloading… ${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Downloading…",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    is UpdatePhase.NeedsPermission -> {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Android needs your permission before TaskFlow can install " +
                                "updates. Allow \"Install unknown apps\" for TaskFlow, then " +
                                "come back — the download is ready to install.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    is UpdatePhase.Error -> {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = current.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.error,
                        )
                    }
                    is UpdatePhase.Idle -> Unit
                }
            }
    }
}

/** Release notes behind a button: collapsed until pressed, scrollable open. */
@Composable
private fun ReleaseNotesSection(
    notes: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = Motion.standard(),
        label = "releaseNotesChevron",
    )
    Surface(
        color = colors.surfaceContainerHigh,
        // Same nested-in-dialog rule as the preview section: 12dp.
        shape = RoundedCornerShape(nestedSurfaceRadius(20.dp, 20.dp)),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = Motion.standard(),
            ),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = "What's new",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) {
                        "Hide release notes"
                    } else {
                        "Show release notes"
                    },
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation),
                )
            }
            if (expanded) {
                HorizontalDivider(color = colors.outlineVariant)
                Column(
                    modifier = Modifier
                        .heightIn(max = 240.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                    )
                }
            }
        }
    }
}
