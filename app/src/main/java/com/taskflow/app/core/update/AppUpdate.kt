package com.taskflow.app.core.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * A GitHub release offered to the user: an official release, or (dev option)
 * a preview pre-release. For previews [version] is the full tag
 * (e.g. "preview-113-abc1234") so dismissal tracking works the same way.
 */
data class UpdateInfo(
    val version: String,
    val notes: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String?,
    val isPreview: Boolean = false,
    val previewRun: Int = 0,
    val publishedAtLabel: String? = null,
)

sealed interface PreviewCheckResult {
    data class Found(val info: UpdateInfo) : PreviewCheckResult
    data class Failed(val message: String) : PreviewCheckResult
}

sealed interface UpdateCheckResult {
    data class Available(val info: UpdateInfo, val currentVersion: String) : UpdateCheckResult
    data class UpToDate(val info: UpdateInfo, val currentVersion: String) : UpdateCheckResult
    data class Failed(val message: String) : UpdateCheckResult
}

class UpdateException(message: String) : Exception(message)

private val Context.updateStore by preferencesDataStore(name = "updates")

/** Last automatic/manual check time and the version the user chose to skip. */
class UpdatePreferences(context: Context) {
    private val store = context.applicationContext.updateStore
    private val lastCheckKey = longPreferencesKey("last_update_check_ms")
    private val dismissedVersionKey = stringPreferencesKey("dismissed_update_version")
    private val previewBuildsKey = booleanPreferencesKey("preview_builds_enabled")
    private val lastPreviewCheckKey = longPreferencesKey("last_preview_check_ms")
    private val lastInstalledPreviewRunKey = intPreferencesKey("last_installed_preview_run")
    private val dismissedPreviewKey = stringPreferencesKey("dismissed_preview_tag")

    val lastCheckMs: Flow<Long> = store.data.map { it[lastCheckKey] ?: 0L }
    val dismissedVersion: Flow<String?> = store.data.map { it[dismissedVersionKey] }

    /** Dev option: also look for preview (pre-release) builds. Default off. */
    val previewBuildsEnabled: Flow<Boolean> = store.data.map { it[previewBuildsKey] ?: false }
    val lastPreviewCheckMs: Flow<Long> = store.data.map { it[lastPreviewCheckKey] ?: 0L }
    val lastInstalledPreviewRun: Flow<Int> =
        store.data.map { it[lastInstalledPreviewRunKey] ?: 0 }
    val dismissedPreviewTag: Flow<String?> = store.data.map { it[dismissedPreviewKey] }

    suspend fun setLastCheckMs(value: Long) {
        store.edit { it[lastCheckKey] = value }
    }

    suspend fun setDismissedVersion(version: String) {
        store.edit { it[dismissedVersionKey] = version }
    }

    suspend fun setPreviewBuildsEnabled(enabled: Boolean) {
        store.edit {
            it[previewBuildsKey] = enabled
            // Turning it on should prompt on next launch, not after the
            // automatic-check interval happens to elapse.
            if (enabled) it[lastPreviewCheckKey] = 0L
        }
    }

    suspend fun setLastPreviewCheckMs(value: Long) {
        store.edit { it[lastPreviewCheckKey] = value }
    }

    suspend fun setDismissedPreviewTag(tag: String) {
        store.edit { it[dismissedPreviewKey] = tag }
    }

    suspend fun setLastInstalledPreviewRun(run: Int) {
        store.edit { it[lastInstalledPreviewRunKey] = run }
    }
}

object AppUpdate {
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/MoTheAmazing/TaskFlow/releases/latest"
    private const val RELEASES_URL =
        "https://api.github.com/repos/MoTheAmazing/TaskFlow/releases?per_page=30"
    private val PREVIEW_TAG = Regex("^preview-(\\d+)-[0-9a-fA-F]+$")
    const val AUTO_CHECK_INTERVAL_MS = 24L * 60 * 60 * 1000

    fun currentVersion(context: Context): String = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName ?: "0"
    }.getOrDefault("0")

    /** True when [latest] is a higher version than [current]; pre-releases sort below stable. */
    fun isNewer(current: String, latest: String): Boolean {
        fun parse(value: String): Pair<List<Int>, List<String>> {
            val parts = value.trim().removePrefix("v").split("-", limit = 2)
            return parts[0].split(".").map { it.toIntOrNull() ?: 0 } to
                parts.getOrNull(1)?.split(".").orEmpty()
        }
        val (currentNumbers, currentPre) = parse(current)
        val (latestNumbers, latestPre) = parse(latest)
        for (i in 0 until maxOf(currentNumbers.size, latestNumbers.size)) {
            val c = currentNumbers.getOrElse(i) { 0 }
            val l = latestNumbers.getOrElse(i) { 0 }
            if (l != c) return l > c
        }
        // Same numbers: a stable release beats a pre-release of itself.
        if (latestPre.isEmpty() && currentPre.isNotEmpty()) return true
        if (latestPre.isNotEmpty() && currentPre.isEmpty()) return false
        return latestPre.joinToString(".") > currentPre.joinToString(".")
    }

    suspend fun check(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val current = currentVersion(context)
        try {
            val connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TaskFlow/$current (Android)")
            }
            val code = connection.responseCode
            if (code == 403 || code == 429) {
                return@withContext UpdateCheckResult.Failed(
                    "GitHub is rate-limiting update checks right now. Try again in a bit.",
                )
            }
            if (code != 200) {
                return@withContext UpdateCheckResult.Failed(
                    "Couldn't check for updates (GitHub returned $code).",
                )
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val release = JSONObject(body)
            val version = release.optString("tag_name").removePrefix("v").trim()
            if (version.isBlank()) {
                return@withContext UpdateCheckResult.Failed("The latest release has no version tag.")
            }
            val assets = release.optJSONArray("assets")
            var apk: JSONObject? = null
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        // Prefer the official TaskFlow-vX.Y.apk over any other APK asset.
                        if (apk == null || name.startsWith("TaskFlow-", ignoreCase = true)) apk = asset
                    }
                }
            }
            val downloadUrl = apk?.optString("browser_download_url").orEmpty()
            if (apk == null || downloadUrl.isBlank()) {
                return@withContext UpdateCheckResult.Failed(
                    "The latest release (v$version) has no APK to download.",
                )
            }
            val digest = apk.optString("digest")
                .removePrefix("sha256:")
                .lowercase()
                .takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
            val info = UpdateInfo(
                version = version,
                notes = cleanNotes(release.optString("body")),
                downloadUrl = downloadUrl,
                sizeBytes = apk.optLong("size", 0L),
                sha256 = digest,
            )
            UpdatePreferences(context).setLastCheckMs(System.currentTimeMillis())
            if (isNewer(current, version)) {
                UpdateCheckResult.Available(info, current)
            } else {
                UpdateCheckResult.UpToDate(info, current)
            }
        } catch (e: Exception) {
            UpdateCheckResult.Failed(
                "Couldn't check for updates. Check your connection and try again.",
            )
        }
    }


    /**
     * Dev option: newest per-build preview pre-release (tag
     * preview-<run>-<sha>; the rolling "preview" tag is ignored so the run
     * number identifies the build). Highest run number wins.
     */
    suspend fun checkPreview(context: Context): PreviewCheckResult =
        withContext(Dispatchers.IO) {
            UpdatePreferences(context).setLastPreviewCheckMs(System.currentTimeMillis())
            try {
                val connection =
                    (URL(RELEASES_URL).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 10_000
                        readTimeout = 10_000
                        setRequestProperty("Accept", "application/vnd.github+json")
                        setRequestProperty(
                            "User-Agent",
                            "TaskFlow/${currentVersion(context)} (Android)",
                        )
                    }
                val code = connection.responseCode
                if (code == 403 || code == 429) {
                    return@withContext PreviewCheckResult.Failed(
                        "GitHub is rate-limiting update checks right now. Try again in a bit.",
                    )
                }
                if (code != 200) {
                    return@withContext PreviewCheckResult.Failed(
                        "Couldn't check for preview builds (GitHub returned $code).",
                    )
                }
                val releases =
                    JSONArray(connection.inputStream.bufferedReader().use { it.readText() })
                var best: UpdateInfo? = null
                for (i in 0 until releases.length()) {
                    val release = releases.optJSONObject(i) ?: continue
                    val tag = release.optString("tag_name").trim()
                    val run = PREVIEW_TAG.matchEntire(tag)?.groupValues?.get(1)?.toIntOrNull()
                        ?: continue
                    if (best != null && run <= best.previewRun) continue
                    val apk = apkAsset(release) ?: continue
                    best = UpdateInfo(
                        version = tag,
                        notes = cleanNotes(release.optString("body")),
                        downloadUrl = apk.optString("browser_download_url"),
                        sizeBytes = apk.optLong("size", 0L),
                        sha256 = apkDigest(apk),
                        isPreview = true,
                        previewRun = run,
                        publishedAtLabel = formatPublishedAt(release.optString("published_at")),
                    )
                }
                val found = best
                if (found == null || found.downloadUrl.isBlank()) {
                    PreviewCheckResult.Failed("No preview build found.")
                } else {
                    PreviewCheckResult.Found(found)
                }
            } catch (e: Exception) {
                PreviewCheckResult.Failed(
                    "Couldn't check for preview builds. Check your connection and try again.",
                )
            }
        }

    private fun apkAsset(release: JSONObject): JSONObject? {
        val assets = release.optJSONArray("assets") ?: return null
        var apk: JSONObject? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            if (name.endsWith(".apk", ignoreCase = true)) {
                if (apk == null || name.startsWith("TaskFlow-", ignoreCase = true)) apk = asset
            }
        }
        return apk
    }

    private fun apkDigest(apk: JSONObject): String? = apk.optString("digest")
        .removePrefix("sha256:")
        .lowercase()
        .takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }

    private fun formatPublishedAt(iso: String): String? = runCatching {
        val parsed = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .parse(iso) ?: return null
        java.text.SimpleDateFormat("d MMM, h:mm a", java.util.Locale.getDefault()).format(parsed)
    }.getOrNull()

    /**
     * Downloads the APK into the app cache and verifies its SHA-256 when the
     * release provides a digest. Throws [UpdateException] with a plain-language
     * message on any failure; a failed verification deletes the file.
     */
    suspend fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, if (info.isPreview) "TaskFlow-${info.version}.apk" else "TaskFlow-v${info.version}.apk")
        try {
            val connection = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "TaskFlow/${currentVersion(context)} (Android)")
            }
            if (connection.responseCode != 200) {
                throw UpdateException("Download failed (server returned ${connection.responseCode}).")
            }
            val total = if (info.sizeBytes > 0) info.sizeBytes else connection.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (total > 0) onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            if (info.sizeBytes > 0 && downloaded != info.sizeBytes) {
                file.delete()
                throw UpdateException("Download was incomplete. Please try again.")
            }
            if (info.sha256 != null) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (actual != info.sha256) {
                    file.delete()
                    throw UpdateException(
                        "The downloaded file didn't match its checksum, so it was deleted. Please try again.",
                    )
                }
            }
            file
        } catch (e: UpdateException) {
            throw e
        } catch (e: Exception) {
            file.delete()
            throw UpdateException("Download failed. Check your connection and try again.")
        }
    }

    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun installIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun unknownSourcesIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Strips markdown down to tidy plain text for display. */
    fun cleanNotes(markdown: String): String {
        val lines = markdown.lines().map { raw ->
            var line = raw.trim()
            if (line.startsWith("![") || line.startsWith("[![")) return@map ""
            line = line.replace(Regex("^#{1,6}\\s*"), "")
            line = line.replace(Regex("\\[([^]]+)]\\([^)]*\\)"), "$1")
            line = line.replace("**", "").replace("__", "").replace("`", "")
            line = line.replace(Regex("^[-*]\\s+"), "• ")
            line
        }
        return lines
            .joinToString("\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
            .ifBlank { "No release notes." }
    }
}
