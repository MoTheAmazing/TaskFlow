package com.taskflow.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.taskflow.app.core.update.AppUpdate
import com.taskflow.app.core.update.UpdateException
import com.taskflow.app.core.update.UpdateInfo
import com.taskflow.app.core.update.UpdatePreferences
import java.io.File
import kotlinx.coroutines.launch

private sealed interface UpdatePhase {
    data object Idle : UpdatePhase
    data object Downloading : UpdatePhase
    data class NeedsPermission(val file: File) : UpdatePhase
    data class Error(val message: String) : UpdatePhase
}

/**
 * Shows a release's notes and drives download → verify → install.
 * [isReinstall] is the manual up-to-date path: same flow, different wording.
 * With the preview-builds dev option on, a manual check also passes
 * [previewInfo] (or [previewError]) and the dialog offers that test build
 * underneath the official status, through the same verified install flow.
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
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var phase by remember { mutableStateOf<UpdatePhase>(UpdatePhase.Idle) }
    var progress by remember { mutableFloatStateOf(0f) }
    // What the download/install flow is currently acting on: the official
    // release, or the preview build if the user picked that instead.
    var target by remember { mutableStateOf(info) }

    fun install(file: File) {
        if (target.isPreview) {
            scope.launch {
                UpdatePreferences(context).setLastInstalledPreviewRun(target.previewRun)
            }
        }
        if (AppUpdate.canInstall(context)) {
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
        scope.launch {
            try {
                val file = AppUpdate.download(context, selected) { progress = it }
                install(file)
            } catch (e: UpdateException) {
                phase = UpdatePhase.Error(e.message ?: "Download failed.")
            }
        }
    }

    fun dismissForNow() {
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

    AlertDialog(
        properties = blurredDialogProperties(),
        onDismissRequest = { if (phase !is UpdatePhase.Downloading) dismissForNow() },
        title = {
            Text(
                when {
                    info.isPreview -> "Preview build available"
                    isReinstall -> "You're up to date"
                    else -> "Update available"
                },
            )
        },
        text = {
            Column {
                Text(
                    text = when {
                        info.isPreview ->
                            "Preview ${info.version}" +
                                (info.publishedAtLabel?.let { " · $it" } ?: "") +
                                " is available. Previews are test builds and may " +
                                "have unfinished changes."
                        isReinstall ->
                            "TaskFlow v${info.version} is the latest version. " +
                                "You can reinstall it to test the update flow."
                        else ->
                            "TaskFlow v${info.version} is available (you have v$currentVersion)."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = info.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurface,
                    )
                }
                if (previewInfo != null || previewError != null) {
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                    Spacer(Modifier.height(12.dp))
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
                                ". Previews are test builds and may have unfinished changes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        if (phase is UpdatePhase.Idle || phase is UpdatePhase.Error) {
                            Spacer(Modifier.height(8.dp))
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
        },
        confirmButton = {
            when (phase) {
                is UpdatePhase.Downloading -> Unit
                is UpdatePhase.NeedsPermission -> Button(
                    onClick = { context.startActivity(AppUpdate.unknownSourcesIntent(context)) },
                ) { Text("Open settings") }
                is UpdatePhase.Error -> Button(onClick = { startDownload(target) }) {
                    Text("Try again")
                }
                is UpdatePhase.Idle -> Button(onClick = { startDownload(info) }) {
                    Text(
                        when {
                            info.isPreview -> "Download & install preview"
                            isReinstall -> "Reinstall v${info.version}"
                            else -> "Download & install"
                        },
                    )
                }
            }
        },
        dismissButton = {
            if (phase !is UpdatePhase.Downloading) {
                TextButton(onClick = { dismissForNow() }) { Text("Later") }
            }
        },
    )
}
