package dev.omalauncher

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import dev.omalauncher.net.httpGet
import dev.omalauncher.net.openHttp
import dev.omalauncher.system.installerOf
import java.io.File
import java.io.IOException
import java.net.URL
import java.security.DigestInputStream
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

class GitHubUpdateProvider : FileProvider()

class LauncherUpdates(private val context: Context) {
    private val fromFdroid = installerOf(context) in FDROID_CLIENTS
    private val scope = MainScope()
    private var checkedAt = 0L
    private var release: Release? = null
    private var awaitingPermission: ActivityResultLauncher<IntentSenderRequest>? = null

    var available by mutableStateOf(false)
        private set
    var checking by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var version by mutableStateOf<String?>(null)
        private set

    fun check(force: Boolean = false) {
        if (fromFdroid || checking || awaitingPermission != null) return
        if (!force && System.currentTimeMillis() - checkedAt < CHECK_EVERY) return
        checking = true
        scope.launch {
            try {
                val newest = withContext(Dispatchers.IO) {
                    newerRelease(String(httpGet(RELEASES, followRedirects = false, maxBytes = 1_048_576)), BuildConfig.VERSION_NAME)
                }
                release = newest
                version = newest?.version
                available = newest != null
                checkedAt = System.currentTimeMillis()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "checking GitHub for a release failed", e)
            } finally {
                checking = false
            }
        }
    }

    fun start(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        val candidate = release ?: return check(force = true)
        if (checking || awaitingPermission != null) return
        failed = false
        if (!context.packageManager.canRequestPackageInstalls()) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.fromParts("package", context.packageName, null))
            awaitingPermission = launcher
            if (!launch(launcher, intent, 1)) {
                awaitingPermission = null
                failed = true
            }
            return
        }
        checking = true
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { download(candidate) }
                val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", file)
                @Suppress("DEPRECATION")
                val intent = Intent(Intent.ACTION_INSTALL_PACKAGE, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                failed = !launch(launcher, intent, 2)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "downloading or validating the GitHub update failed", e)
                failed = true
            } finally {
                checking = false
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun onResult(resultCode: Int) {
        val launcher = awaitingPermission ?: return
        awaitingPermission = null
        if (context.packageManager.canRequestPackageInstalls()) start(launcher)
    }

    private fun launch(launcher: ActivityResultLauncher<IntentSenderRequest>, intent: Intent, requestCode: Int): Boolean =
        runCatching {
            val pending = PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_CANCEL_CURRENT)
            launcher.launch(IntentSenderRequest.Builder(pending).build())
        }.isSuccess

    private fun download(release: Release): File {
        val folder = File(context.cacheDir, "github-updates")
        check(folder.isDirectory || folder.mkdirs())
        val partial = File(folder, "candidate.apk")
        val apk = File(folder, "update.apk")
        try {
            var url = URL(release.url)
            repeat(5) {
                if (!trustedDownload(url)) throw IOException("Untrusted update download")
                val connection = openHttp(url.toString(), readTimeout = 30_000)
                connection.instanceFollowRedirects = false
                try {
                    val code = connection.responseCode
                    if (code in REDIRECTS) {
                        val target = connection.getHeaderField("Location") ?: throw IOException("Update redirect without a destination")
                        url = URL(url, target)
                        return@repeat
                    }
                    if (code != 200) throw IOException("HTTP $code for update")
                    val digest = MessageDigest.getInstance("SHA-256")
                    var size = 0L
                    DigestInputStream(connection.inputStream, digest).use { input ->
                        partial.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                size += count
                                if (size > release.size) throw IOException("Update is larger than advertised")
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    if (size != release.size || !digest.digest().contentEquals(release.digest.chunked(2).map { it.toInt(16).toByte() }.toByteArray())) {
                        throw IOException("Update checksum mismatch")
                    }
                    verifyApk(partial, release.version)
                    if (!partial.renameTo(apk)) throw IOException("Could not save checked update")
                    return apk
                } finally {
                    connection.disconnect()
                }
            }
            throw IOException("Too many update redirects")
        } finally {
            partial.delete()
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyApk(file: File, version: String) {
        val manager = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val candidate = manager.getPackageArchiveInfo(file.absolutePath, flags) ?: throw IOException("Invalid update APK")
        val current = manager.getPackageInfo(context.packageName, flags)
        val oldSigners = current.signingInfo?.apkContentsSigners?.toSet().orEmpty()
        if (candidate.packageName != context.packageName ||
            candidate.versionName != version ||
            candidate.longVersionCode <= current.longVersionCode ||
            oldSigners.isEmpty() ||
            candidate.signingInfo?.apkContentsSigners?.toSet() != oldSigners
        ) throw IOException("Update identity, version or signature does not match")
    }

    internal data class Release(val version: String, val url: String, val size: Long, val digest: String)

    internal companion object {
        const val TAG = "LauncherUpdates"
        const val RELEASES = "https://api.github.com/repos/ViVaLaDaniel/yd-home/releases?per_page=20"
        const val CHECK_EVERY = 60 * 60_000L
        private const val MAX_APK = 200L * 1024 * 1024
        private val REDIRECTS = setOf(301, 302, 303, 307, 308)
        private val DOWNLOAD_HOSTS = setOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")
        val FDROID_CLIENTS = setOf("org.fdroid.fdroid", "org.fdroid.basic", "com.looker.droidify", "com.machiav3lli.fdroid")
        private val TAG_VERSION = Regex("""v(\d{1,8}(?:\.\d{1,8}){2})""")
        private val SHA256 = Regex("sha256:([a-fA-F0-9]{64})")

        fun trustedDownload(url: URL): Boolean =
            url.protocol == "https" && url.userInfo == null && (url.port == -1 || url.port == 443) && url.host in DOWNLOAD_HOSTS

        fun newerRelease(json: String, current: String): Release? {
            val releases = JSONArray(json)
            return (0 until releases.length()).mapNotNull { i ->
                val item = releases.optJSONObject(i) ?: return@mapNotNull null
                if (item.optBoolean("draft") || item.optBoolean("prerelease")) return@mapNotNull null
                val tag = item.optString("tag_name")
                val version = TAG_VERSION.matchEntire(tag)?.groupValues?.get(1) ?: return@mapNotNull null
                if (compareVersions(version, current) <= 0) return@mapNotNull null
                val assets = item.optJSONArray("assets") ?: return@mapNotNull null
                val name = "yd-home-$version.apk"
                val url = "https://github.com/ViVaLaDaniel/yd-home/releases/download/$tag/$name"
                (0 until assets.length()).firstNotNullOfOrNull { index ->
                    val asset = assets.optJSONObject(index) ?: return@firstNotNullOfOrNull null
                    val size = asset.optLong("size")
                    val digest = SHA256.matchEntire(asset.optString("digest"))?.groupValues?.get(1)
                    if (asset.optString("name") != name || asset.optString("state") != "uploaded" ||
                        asset.optString("browser_download_url") != url || size !in 1L..MAX_APK || digest == null
                    ) return@firstNotNullOfOrNull null
                    Release(version, url, size, digest)
                }
            }.maxWithOrNull { a, b -> compareVersions(a.version, b.version) }
        }

        fun compareVersions(a: String, b: String): Int {
            val x = a.split('.').map { it.toIntOrNull() ?: 0 }
            val y = b.split('.').map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(x.size, y.size)) {
                val c = x.getOrElse(i) { 0 }.compareTo(y.getOrElse(i) { 0 })
                if (c != 0) return c
            }
            return 0
        }
    }
}
