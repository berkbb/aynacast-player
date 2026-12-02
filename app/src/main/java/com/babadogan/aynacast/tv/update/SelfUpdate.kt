package com.babadogan.aynacast.tv.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.babadogan.aynacast.tv.ui.AirPlaySettingsActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

/** AynaCast's GitHub repository (owner/name); every GitHub URL below derives from it. */
const val SELF_REPOSITORY = "berkbb/aynacast-player"
const val SELF_RELEASE_API_URL = "https://api.github.com/repos/$SELF_REPOSITORY/releases/latest"
const val SELF_RELEASES_PAGE = "github.com/$SELF_REPOSITORY/releases"
/** An asset's API URL is only used as a download fallback when it is under this prefix. */
const val SELF_RELEASE_ASSET_API_PREFIX = "https://api.github.com/repos/$SELF_REPOSITORY/releases/assets/"

/**
 * One release asset. [url] is the browser download URL; [apiUrl] is the asset's GitHub API URL
 * (the `url` field), kept only when it belongs to [SELF_REPOSITORY], as the download fallback.
 */
data class ReleaseApk(val name: String, val url: String, val size: Long, val sha256: String?, val apiUrl: String? = null)

/** Result of checking AynaCast's own GitHub releases. */
sealed interface UpdateCheck {
    data object Checking : UpdateCheck
    data class UpToDate(val current: String) : UpdateCheck
    /** [apk] is the release APK for this TV, or null when the release has none to install. */
    data class Available(val latest: String, val current: String, val apk: ReleaseApk?) : UpdateCheck
    /** No published release, or the repository is not public (GitHub answers 404). */
    data object Unavailable : UpdateCheck
    data object Failed : UpdateCheck
}

/** Downloading and installing a newer AynaCast over itself. */
sealed interface UpdateInstall {
    data object Idle : UpdateInstall
    data class Downloading(val percent: Int) : UpdateInstall
    /** The system installer was started; the TV shows its confirmation prompt. */
    data object WaitingForConfirmation : UpdateInstall
    data object PermissionNeeded : UpdateInstall
    data object DownloadFailed : UpdateInstall
    /** The installed app is signed with a different key: it must be uninstalled first. */
    data object SignatureConflict : UpdateInstall
    data class InstallFailed(val reason: String) : UpdateInstall
}

/** How often AynaCast quietly checks GitHub for a newer release when opened. */
enum class UpdateCheckInterval(val millis: Long) {
    OFF(0L),
    DAILY(86_400_000L),
    WEEKLY(7 * 86_400_000L);

    companion object {
        fun fromName(raw: String?): UpdateCheckInterval = entries.firstOrNull { it.name == raw } ?: OFF
    }
}

/** Scheduling helpers for optional background update checks and one-time notices. */
object UpdateSchedule {
    fun shouldCheck(interval: UpdateCheckInterval, lastCheckedMs: Long, nowMs: Long): Boolean {
        if (interval == UpdateCheckInterval.OFF) return false
        if (lastCheckedMs <= 0L || nowMs < lastCheckedMs) return true
        return nowMs - lastCheckedMs >= interval.millis
    }

    fun shouldNotify(latestVersion: String, lastNotifiedVersion: String?): Boolean =
        latestVersion.isNotBlank() && latestVersion != lastNotifiedVersion

    /**
     * True when a quiet check is done for this interval: the app is up to date, or the update it
     * found was already shown to the user. With [news] (an update not shown yet) the check is not
     * ticked off, so the notice comes back if the app stops before the user has seen it; a failed
     * check never counts.
     */
    fun countsAsChecked(result: UpdateCheck, news: Boolean): Boolean =
        result is UpdateCheck.UpToDate || (result is UpdateCheck.Available && !news)
}

/** Pure parts of the check, unit-tested. */
object SelfUpdateLogic {

    fun parseVersion(raw: String?): List<Int> {
        val match = Regex("^[vV]?(\\d+(?:\\.\\d+)*)").find(raw?.trim().orEmpty()) ?: return emptyList()
        return match.groupValues[1].split('.').map { it.toIntOrNull() ?: 0 }
    }

    fun isNewer(latest: String, current: String): Boolean {
        val a = parseVersion(latest)
        val b = parseVersion(current)
        if (a.isEmpty()) return false
        for (i in 0 until maxOf(a.size, b.size)) {
            val diff = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
            if (diff != 0) return diff > 0
        }
        return false
    }

    /**
     * The download is saved under the asset's name, which the server supplies: only a plain file
     * name will do, never one that could lead out of the cache folder.
     */
    fun isPlainFileName(name: String): Boolean =
        name.isNotBlank() && name.none { it == '/' || it == '\\' || it.code < 0x20 } && !name.startsWith(".")

    /** Release APKs are named AynaCastTV-v<version>-<abi>-release.apk; universal is the fallback. */
    fun selectApk(assets: List<ReleaseApk>, supportedAbis: Array<String>): ReleaseApk? {
        val apks = assets.filter { isPlainFileName(it.name) && it.name.endsWith("-release.apk") && it.url.isNotBlank() }
        return supportedAbis.asSequence()
            .mapNotNull { abi -> apks.firstOrNull { it.name.endsWith("-$abi-release.apk") } }
            .firstOrNull()
            ?: apks.firstOrNull { it.name.endsWith("-universal-release.apk") }
    }

    /** "sha256:abc…" (GitHub's asset digest) as lowercase hex, or null. */
    fun parseSha256(digest: String?): String? {
        val value = digest?.trim()?.lowercase(Locale.ROOT) ?: return null
        val hex = value.removePrefix("sha256:")
        return if (value.startsWith("sha256:") && hex.length == 64 && hex.all { it in "0123456789abcdef" }) hex else null
    }

    /** The asset's API URL when it is an asset of [SELF_REPOSITORY] over https, else null. */
    fun assetApiUrl(raw: String?): String? {
        val value = raw?.trim() ?: return null
        return if (value.startsWith(SELF_RELEASE_ASSET_API_PREFIX) && value.length > SELF_RELEASE_ASSET_API_PREFIX.length) value else null
    }

    /** The assets of a GitHub release JSON (`browser_download_url`, `size`, `digest`, API `url`). */
    fun parseAssets(release: JSONObject): List<ReleaseApk> {
        val assets = release.optJSONArray("assets") ?: return emptyList()
        return (0 until assets.length()).map { i ->
            val asset = assets.getJSONObject(i)
            ReleaseApk(
                name = asset.optString("name", ""),
                url = asset.optString("browser_download_url", ""),
                size = asset.optLong("size", 0L),
                sha256 = parseSha256(if (asset.isNull("digest")) null else asset.optString("digest", "")),
                apiUrl = assetApiUrl(if (asset.isNull("url")) null else asset.optString("url", ""))
            )
        }
    }

    fun checkFor(tag: String, current: String, apk: ReleaseApk?): UpdateCheck {
        val latest = parseVersion(tag)
        if (latest.isEmpty()) return UpdateCheck.Unavailable
        val latestName = latest.joinToString(".")
        return if (isNewer(latestName, current)) UpdateCheck.Available(latestName, current, apk) else UpdateCheck.UpToDate(current)
    }
}

/**
 * Checks GitHub for a newer AynaCast and installs it over the app with the system installer
 * (the TV asks for confirmation); the app reopens after the update.
 */
object SelfUpdater {
    private const val PREFS = "self_update"
    private const val KEY_LAST_CHECKED_MS = "last_checked_ms"
    private const val KEY_LAST_NOTIFIED_VERSION = "last_notified_version"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null
    private val downloader = ApkDownloader()

    private val _check = MutableStateFlow<UpdateCheck?>(null)
    /** Null until a check from About; set back to null when its window closes. */
    val check: StateFlow<UpdateCheck?> = _check.asStateFlow()

    private val _install = MutableStateFlow<UpdateInstall>(UpdateInstall.Idle)
    val install: StateFlow<UpdateInstall> = _install.asStateFlow()

    private val _quietAvailable = MutableStateFlow<UpdateCheck.Available?>(null)
    val quietAvailable: StateFlow<UpdateCheck.Available?> = _quietAvailable.asStateFlow()

    fun cleanCachedApks(cacheDir: File) {
        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".apk") || file.name.endsWith(".apk.part"))) {
                file.delete()
            }
        }
    }

    /** Removes update files left in the cache, but never while one is being downloaded or installed. */
    fun cleanCache(context: Context) {
        if (job?.isActive == true || _install.value !is UpdateInstall.Idle) return
        val dir = context.applicationContext.cacheDir
        scope.launch {
            // Asked again here: a download may have started since this was queued
            if (job?.isActive == true || _install.value !is UpdateInstall.Idle) return@launch
            cleanCachedApks(dir)
        }
    }

    private var quietJob: Job? = null

    fun checkQuietlyIfDue(context: Context, currentVersion: String, interval: UpdateCheckInterval) {
        if (currentVersion.isBlank() || interval == UpdateCheckInterval.OFF) return
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastChecked = prefs.getLong(KEY_LAST_CHECKED_MS, 0L)
        if (!UpdateSchedule.shouldCheck(interval, lastChecked, now)) return
        // One at a time (the screen can be created twice in a row), and not while a notice is waiting
        if (quietJob?.isActive == true || _quietAvailable.value != null) return
        quietJob = scope.launch {
            val result = runCatching { fetch(currentVersion) }.getOrNull() ?: return@launch
            val news = result is UpdateCheck.Available &&
                UpdateSchedule.shouldNotify(result.latest, prefs.getString(KEY_LAST_NOTIFIED_VERSION, null))
            // An update the user has not been shown yet is not ticked off: the notice lives in
            // memory only, and if the app is stopped first, the next start must find it again
            if (UpdateSchedule.countsAsChecked(result, news)) {
                prefs.edit().putLong(KEY_LAST_CHECKED_MS, System.currentTimeMillis()).apply()
            }
            if (news) _quietAvailable.value = result as UpdateCheck.Available
        }
    }

    /**
     * The user opened the notice. That counts as this interval's check, so closing the window
     * without installing brings the notice back after the interval, not every time the app opens.
     */
    fun openQuietUpdate(context: Context) {
        val available = _quietAvailable.value ?: return
        _quietAvailable.value = null
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(KEY_LAST_CHECKED_MS, System.currentTimeMillis()).apply()
        _install.value = UpdateInstall.Idle
        _check.value = available
    }

    fun dismissQuietUpdate(context: Context) {
        val available = _quietAvailable.value ?: return
        _quietAvailable.value = null
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_NOTIFIED_VERSION, available.latest)
            .putLong(KEY_LAST_CHECKED_MS, System.currentTimeMillis())
            .apply()
    }

    fun startCheck(currentVersion: String) {
        if (_check.value is UpdateCheck.Checking) return
        _check.value = UpdateCheck.Checking
        _install.value = UpdateInstall.Idle
        scope.launch { _check.value = runCatching { fetch(currentVersion) }.getOrElse { UpdateCheck.Failed } }
    }

    fun dismiss() {
        if (_install.value is UpdateInstall.Downloading) return
        _check.value = null
        _install.value = UpdateInstall.Idle
    }

    /** Back from the "Install unknown apps" setting with the permission: drop the stale warning. */
    fun onResume(context: Context) {
        if (_install.value is UpdateInstall.PermissionNeeded && context.packageManager.canRequestPackageInstalls()) {
            _install.value = UpdateInstall.Idle
        }
    }

    fun installUpdate(context: Context) {
        val update = _check.value as? UpdateCheck.Available ?: return
        val apk = update.apk ?: return
        val app = context.applicationContext
        if (!app.packageManager.canRequestPackageInstalls()) {
            _install.value = UpdateInstall.PermissionNeeded
            runCatching {
                app.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            return
        }
        if (job?.isActive == true) return
        job = scope.launch {
            _install.value = UpdateInstall.Downloading(0)
            val target = File(app.cacheDir, apk.name)
            val downloaded = runCatching {
                downloader.download(apk, target) { percent -> _install.value = UpdateInstall.Downloading(percent) }
            }.getOrDefault(false)
            if (!downloaded) {
                _install.value = UpdateInstall.DownloadFailed
                return@launch
            }
            _install.value = if (installApk(app, target)) UpdateInstall.WaitingForConfirmation
            else UpdateInstall.InstallFailed("")
        }
    }

    internal fun onInstallResult(status: Int, message: String?) {
        _install.value = when (status) {
            PackageInstaller.STATUS_SUCCESS -> UpdateInstall.Idle
            PackageInstaller.STATUS_FAILURE_CONFLICT -> UpdateInstall.SignatureConflict
            else -> if (message?.contains("UPDATE_INCOMPATIBLE") == true || message?.contains("signatures do not match", true) == true) {
                UpdateInstall.SignatureConflict
            } else {
                UpdateInstall.InstallFailed(message.orEmpty())
            }
        }
    }

    private fun fetch(currentVersion: String): UpdateCheck {
        val connection = (URL(SELF_RELEASE_API_URL).openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", "AynaCastTV/$currentVersion")
            setRequestProperty("Accept", "application/vnd.github+json")
            connectTimeout = 10_000
            readTimeout = 10_000
        }
        try {
            return when (connection.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    SelfUpdateLogic.checkFor(
                        json.optString("tag_name", ""), currentVersion,
                        SelfUpdateLogic.selectApk(SelfUpdateLogic.parseAssets(json), Build.SUPPORTED_ABIS)
                    )
                }
                HttpURLConnection.HTTP_NOT_FOUND -> UpdateCheck.Unavailable
                else -> UpdateCheck.Failed
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun installApk(context: Context, apk: File): Boolean {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(apk.length())
        }
        var session: PackageInstaller.Session? = null
        return try {
            val sessionId = installer.createSession(params)
            session = installer.openSession(sessionId)
            apk.inputStream().use { input ->
                session.openWrite("base.apk", 0, apk.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            RestartAfterUpdateReceiver.arm(context)
            val pendingIntent = PendingIntent.getBroadcast(
                context, sessionId, Intent(context, InstallResultReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
            )
            session.commit(pendingIntent.intentSender)
            true
        } catch (e: Exception) {
            runCatching { session?.abandon() }
            RestartAfterUpdateReceiver.disarm(context)
            false
        } finally {
            runCatching { session?.close() }
        }
    }
}

/**
 * Streams a release APK into a .part file next to the target and keeps it only when its SHA-256
 * (or size) matches the release. The first attempt uses the asset's browser download URL
 * (`github.com/…/releases/download/…`). When that fails with an I/O error or a server error
 * (HTTP 500 or more; a 404 is final) and the asset's GitHub API URL is known, the same asset is
 * fetched once more from the API with `Accept: application/octet-stream` (GitHub redirects to the
 * storage host, which HttpURLConnection follows). On 2026-11-08 GitHub's Frankfurt edge answered
 * 504 for every release download for hours while api.github.com kept working.
 *
 * [open] is injectable for unit tests; the default opens the URL over the network.
 */
internal class ApkDownloader(
    private val open: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection }
) {
    private enum class Attempt { Done, Failed, Retry }

    /** [onProgress] gets the percent (0–100) whenever it changes; restarts at 0 on the fallback. */
    fun download(apk: ReleaseApk, target: File, onProgress: (Int) -> Unit = {}): Boolean {
        val part = File(target.parentFile, target.name + ".part")
        try {
            var attempt = fetch(apk.url, null, apk, part, onProgress)
            if (attempt == Attempt.Retry && apk.apiUrl != null) {
                attempt = fetch(apk.apiUrl, "application/octet-stream", apk, part, onProgress)
            }
            if (attempt != Attempt.Done) return false
            target.delete()
            return part.renameTo(target)
        } finally {
            if (part.exists()) part.delete()
        }
    }

    private fun fetch(url: String, accept: String?, apk: ReleaseApk, part: File, onProgress: (Int) -> Unit): Attempt {
        val connection = try {
            open(URL(url)).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                if (accept != null) setRequestProperty("Accept", accept)
            }
        } catch (e: IOException) {
            return Attempt.Retry
        }
        try {
            val status = connection.responseCode
            if (status >= 500) return Attempt.Retry
            if (status != HttpURLConnection.HTTP_OK) return Attempt.Failed
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: apk.size
            val digest = MessageDigest.getInstance("SHA-256")
            var done = 0L
            var last = -1
            connection.inputStream.use { input ->
                // Opened without append: whatever a failed first attempt left in the .part file is truncated.
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        digest.update(buffer, 0, read)
                        done += read
                        val percent = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
                        if (percent != last) {
                            last = percent
                            onProgress(percent)
                        }
                    }
                }
            }
            val sha = digest.digest().joinToString("") { String.format(Locale.ROOT, "%02x", it) }
            val valid = if (apk.sha256 != null) sha == apk.sha256 else apk.size > 0 && done == apk.size
            return if (valid) Attempt.Done else Attempt.Failed
        } catch (e: IOException) {
            return Attempt.Retry
        } finally {
            connection.disconnect()
        }
    }
}

/** Not exported: only the app's own PendingIntent (handed to the system installer) reaches it. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            @Suppress("DEPRECATION")
            val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
            confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)?.let { context.startActivity(it) }
            return
        }
        if (status != PackageInstaller.STATUS_SUCCESS) RestartAfterUpdateReceiver.disarm(context)
        SelfUpdater.onInstallResult(status, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
    }
}

/** Reopens the app after it updated itself; only when the update was started in the app. */
class RestartAfterUpdateReceiver : BroadcastReceiver() {
    companion object {
        private const val PREFS = "self_update"
        private const val KEY_PENDING = "restart_after_update"

        fun arm(context: Context) = prefs(context).edit().putBoolean(KEY_PENDING, true).apply()
        fun disarm(context: Context) = prefs(context).edit().remove(KEY_PENDING).apply()
        private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        SelfUpdater.cleanCachedApks(context.cacheDir)
        if (!prefs(context).getBoolean(KEY_PENDING, false)) return
        disarm(context)
        runCatching {
            context.startActivity(Intent(context, AirPlaySettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
