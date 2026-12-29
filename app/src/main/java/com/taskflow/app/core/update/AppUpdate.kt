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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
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

/**
 * Developer mode before the user ever long-presses the About icon: stored
 * value wins; with nothing stored, existing preview-builds users keep the
 * section visible instead of having it vanish under them, and everyone
 * else starts hidden.
 */
internal fun resolveDeveloperModeEnabled(stored: Boolean?, previewBuildsEnabled: Boolean): Boolean =
    stored ?: previewBuildsEnabled

/** Last automatic/manual check time and the version the user chose to skip. */
class UpdatePreferences(context: Context) {
    private val store = context.applicationContext.updateStore
    private val lastCheckKey = longPreferencesKey("last_update_check_ms")
    private val dismissedVersionKey = stringPreferencesKey("dismissed_update_version")
    private val previewBuildsKey = booleanPreferencesKey("preview_builds_enabled")
    private val developerModeKey = booleanPreferencesKey("developer_mode_enabled")
    private val lastPreviewCheckKey = longPreferencesKey("last_preview_check_ms")
    private val lastInstalledPreviewRunKey = intPreferencesKey("last_installed_preview_run")
    private val dismissedPreviewKey = stringPreferencesKey("dismissed_preview_tag")
    private val autoCheckKey = booleanPreferencesKey("auto_check_enabled")
    private val latestEtagKey = stringPreferencesKey("latest_release_etag")
    private val previewEtagKey = stringPreferencesKey("preview_releases_etag")

    val lastCheckMs: Flow<Long> = store.data.map { it[lastCheckKey] ?: 0L }
    val dismissedVersion: Flow<String?> = store.data.map { it[dismissedVersionKey] }

    /** Dev option: also look for preview (pre-release) builds. Default off. */
    val previewBuildsEnabled: Flow<Boolean> = store.data.map { it[previewBuildsKey] ?: false }

    /**
     * Whether the Developer options section shows in About. Hidden until
     * long-pressing the app icon there; anyone who already had preview
     * builds on keeps it visible (see [resolveDeveloperModeEnabled]).
     */
    val developerModeEnabled: Flow<Boolean> = store.data.map {
        resolveDeveloperModeEnabled(it[developerModeKey], it[previewBuildsKey] ?: false)
    }
    val lastPreviewCheckMs: Flow<Long> = store.data.map { it[lastPreviewCheckKey] ?: 0L }
    val lastInstalledPreviewRun: Flow<Int> =
        store.data.map { it[lastInstalledPreviewRunKey] ?: 0 }
    val dismissedPreviewTag: Flow<String?> = store.data.map { it[dismissedPreviewKey] }

    /** Automatic (launch) update checks. Default on; manual checks unaffected. */
    val autoCheckEnabled: Flow<Boolean> = store.data.map { it[autoCheckKey] ?: true }
    val latestEtag: Flow<String?> = store.data.map { it[latestEtagKey] }
    val previewEtag: Flow<String?> = store.data.map { it[previewEtagKey] }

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

    suspend fun setDeveloperModeEnabled(enabled: Boolean) {
        store.edit { it[developerModeKey] = enabled }
    }

    suspend fun setLastPreviewCheckMs(value: Long) {
        store.edit { it[lastPreviewCheckKey] = value }
    }

    suspend fun setDismissedPreviewTag(tag: String) {
        store.edit { it[dismissedPreviewKey] = tag }
    }

    suspend fun setAutoCheckEnabled(enabled: Boolean) {
        store.edit {
            it[autoCheckKey] = enabled
            // Turning it back on should check on next launch, not after
            // the automatic-check interval happens to elapse.
            if (enabled) {
                it[lastCheckKey] = 0L
                it[lastPreviewCheckKey] = 0L
            }
        }
    }

    suspend fun setLatestEtag(etag: String?) {
        store.edit {
            if (etag.isNullOrBlank()) it.remove(latestEtagKey) else it[latestEtagKey] = etag
        }
    }

    suspend fun setPreviewEtag(etag: String?) {
        store.edit {
            if (etag.isNullOrBlank()) it.remove(previewEtagKey) else it[previewEtagKey] = etag
        }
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

    /** Automatic check is due only when enabled and the interval elapsed. */
    fun shouldAutoCheck(enabled: Boolean, lastCheckMs: Long, nowMs: Long): Boolean =
        enabled && nowMs - lastCheckMs >= AUTO_CHECK_INTERVAL_MS

    /** Normalises a GitHub asset digest; null unless a full SHA-256 hex. */
    fun parseSha256Digest(raw: String?): String? = raw
        ?.removePrefix("sha256:")
        ?.lowercase()
        ?.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }

    /**
     * Why a download must not start, or null when it may. A release with
     * no checksum is refused outright: size alone cannot prove the APK
     * is the one GitHub published.
     */
    fun downloadBlockReason(info: UpdateInfo): String? =
        if (info.sha256 == null) {
            "This release doesn't provide a checksum, so TaskFlow won't " +
                "download it automatically. You can get it from GitHub instead."
        } else {
            null
        }

    /** Headers for a conditional request; empty when no ETag is stored. */
    fun conditionalHeaders(etag: String?): Map<String, String> =
        if (etag.isNullOrBlank()) emptyMap() else mapOf("If-None-Match" to etag)

    /** Deletes cached update APKs in [dir] except [keep]; returns count. */
    fun cleanUpdateApks(dir: File, keep: File? = null): Int {
        val files = dir.listFiles() ?: return 0
        var deleted = 0
        for (file in files) {
            if (!file.isFile || !file.name.endsWith(".apk", ignoreCase = true)) continue
            if (keep != null && file.absolutePath == keep.absolutePath) continue
            if (file.delete()) deleted++
        }
        return deleted
    }

    private fun updatesDir(context: Context) = File(context.cacheDir, "updates")

    /**
     * Removes downloaded update APKs so they don't sit in the cache
     * forever. Called on launch (after any install attempt), before a
     * new download, and when a download is cancelled or abandoned.
     * The file handed to the installer is only removed on a later
     * launch, once the installer no longer needs to read it.
     */
    suspend fun cleanUpdateCache(context: Context, keep: File? = null) {
        withContext(Dispatchers.IO) { cleanUpdateApks(updatesDir(context), keep) }
    }

    private data class FetchedJson(val body: String, val etag: String?, val fromCache: Boolean)

    /**
     * GETs JSON with ETag revalidation: a 304 reuses the cached body
     * instead of spending rate limit / bandwidth on the same payload.
     * The caller persists body+ETag only after a successful parse, so a
     * malformed payload is never cached. Throws [UpdateException] with
     * a plain-language message on HTTP failure.
     */
    private fun fetchJson(
        url: String,
        userAgent: String,
        etag: String?,
        cacheFile: File,
        what: String,
    ): FetchedJson {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", userAgent)
            conditionalHeaders(etag).forEach { (name, value) ->
                setRequestProperty(name, value)
            }
        }
        return when (val code = connection.responseCode) {
            304 -> {
                val cached = runCatching {
                    cacheFile.takeIf { it.isFile }?.readText()
                }.getOrNull()
                when {
                    cached != null -> FetchedJson(cached, etag, fromCache = true)
                    // Cache was cleared but the ETag survived: refetch plain.
                    etag != null -> fetchJson(url, userAgent, null, cacheFile, what)
                    else -> throw UpdateException("Couldn't check for $what (GitHub returned 304).")
                }
            }
            403, 429 -> throw UpdateException(
                "GitHub is rate-limiting update checks right now. Try again in a bit.",
            )
            200 -> FetchedJson(
                body = connection.inputStream.bufferedReader().use { it.readText() },
                etag = connection.getHeaderField("ETag"),
                fromCache = false,
            )
            else -> throw UpdateException("Couldn't check for $what (GitHub returned $code).")
        }
    }

    private fun checkCacheFile(context: Context, name: String) =
        File(File(context.cacheDir, "update-check"), name)

    /** Persists a successfully parsed check payload + its ETag. */
    private fun persistCheckCache(cacheFile: File, fetched: FetchedJson) {
        if (fetched.fromCache) return
        runCatching {
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(fetched.body)
        }
    }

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
        val preferences = UpdatePreferences(context)
        try {
            val cacheFile = checkCacheFile(context, "latest.json")
            val fetched = fetchJson(
                url = LATEST_RELEASE_URL,
                userAgent = "TaskFlow/$current (Android)",
                etag = preferences.latestEtag.firstOrNull(),
                cacheFile = cacheFile,
                what = "updates",
            )
            val release = JSONObject(fetched.body)
            val version = release.optString("tag_name").removePrefix("v").trim()
            if (version.isBlank()) {
                return@withContext UpdateCheckResult.Failed("The latest release has no version tag.")
            }
            val apk = apkAsset(release)
            val downloadUrl = apk?.optString("browser_download_url").orEmpty()
            if (apk == null || downloadUrl.isBlank()) {
                return@withContext UpdateCheckResult.Failed(
                    "The latest release (v$version) has no APK to download.",
                )
            }
            val info = UpdateInfo(
                version = version,
                notes = cleanNotes(release.optString("body")),
                downloadUrl = downloadUrl,
                sizeBytes = apk.optLong("size", 0L),
                sha256 = apkDigest(apk),
            )
            // Stamp + cache only on success, same rule as preview checks:
            // a failed check retries next launch instead of going quiet
            // for a day, and a good check is never re-fetched in full.
            persistCheckCache(cacheFile, fetched)
            preferences.setLatestEtag(fetched.etag)
            preferences.setLastCheckMs(System.currentTimeMillis())
            if (isNewer(current, version)) {
                UpdateCheckResult.Available(info, current)
            } else {
                UpdateCheckResult.UpToDate(info, current)
            }
        } catch (e: UpdateException) {
            UpdateCheckResult.Failed(e.message ?: "Couldn't check for updates.")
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
            val preferences = UpdatePreferences(context)
            try {
                val cacheFile = checkCacheFile(context, "previews.json")
                val fetched = fetchJson(
                    url = RELEASES_URL,
                    userAgent = "TaskFlow/${currentVersion(context)} (Android)",
                    etag = preferences.previewEtag.firstOrNull(),
                    cacheFile = cacheFile,
                    what = "preview builds",
                )
                val releases = JSONArray(fetched.body)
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
                    // Success-only stamp + cache, mirroring check().
                    persistCheckCache(cacheFile, fetched)
                    preferences.setPreviewEtag(fetched.etag)
                    preferences.setLastPreviewCheckMs(System.currentTimeMillis())
                    PreviewCheckResult.Found(found)
                }
            } catch (e: UpdateException) {
                PreviewCheckResult.Failed(e.message ?: "Couldn't check for preview builds.")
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

    private fun apkDigest(apk: JSONObject): String? =
        parseSha256Digest(apk.optString("digest"))

    private fun formatPublishedAt(iso: String): String? = runCatching {
        val parsed = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .parse(iso) ?: return null
        java.text.SimpleDateFormat("d MMM, h:mm a", java.util.Locale.getDefault()).format(parsed)
    }.getOrNull()

    /**
     * Downloads the APK into the app cache and verifies its SHA-256 (a release
     * without a digest is refused). Throws [UpdateException] with a
     * plain-language message on any failure; failure or cancellation
     * deletes every cached update APK.
     */
    suspend fun download(
        context: Context,
        info: UpdateInfo,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        downloadBlockReason(info)?.let { throw UpdateException(it) }
        val dir = updatesDir(context).apply { mkdirs() }
        // Old update APKs never linger: each download starts clean.
        cleanUpdateApks(dir)
        val file = File(dir, if (info.isPreview) "TaskFlow-${info.version}.apk" else "TaskFlow-v${info.version}.apk")
        var connection: HttpURLConnection? = null
        // Cancelling the coroutine must also drop the socket, or a
        // blocked read would keep the download alive until timeout.
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                runCatching { connection?.disconnect() }
            }
        }
        try {
            val conn = (URL(info.downloadUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "TaskFlow/${currentVersion(context)} (Android)")
            }
            connection = conn
            if (conn.responseCode != 200) {
                throw UpdateException("Download failed (server returned ${conn.responseCode}).")
            }
            val total = if (info.sizeBytes > 0) info.sizeBytes else conn.contentLengthLong
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            conn.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        downloaded += read
                        if (total > 0) onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            currentCoroutineContext().ensureActive()
            if (info.sizeBytes > 0 && downloaded != info.sizeBytes) {
                throw UpdateException("Download was incomplete. Please try again.")
            }
            // downloadBlockReason above guarantees a digest is present.
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != info.sha256) {
                throw UpdateException(
                    "The downloaded file didn't match its checksum, so it was deleted. Please try again.",
                )
            }
            file
        } catch (e: CancellationException) {
            // Cancelled: leave no partial APK behind.
            cleanUpdateApks(dir)
            throw e
        } catch (e: UpdateException) {
            cleanUpdateApks(dir)
            throw e
        } catch (e: Exception) {
            cleanUpdateApks(dir)
            throw UpdateException("Download failed. Check your connection and try again.")
        } finally {
            cancelHandle?.dispose()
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
