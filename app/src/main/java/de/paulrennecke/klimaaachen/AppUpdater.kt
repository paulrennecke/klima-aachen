package de.paulrennecke.klimaaachen

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val htmlUrl: String,
    val apkDownloadUrl: String?,
    val apkName: String?,
    val apkSizeBytes: Long
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val release: AppReleaseInfo
    ) : UpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val latestTag: String?
    ) : UpdateCheckResult()

    data class NoReleaseYet(
        val currentVersion: String
    ) : UpdateCheckResult()

    data class Error(
        val message: String
    ) : UpdateCheckResult()
}

object AppUpdater {
    private const val GITHUB_OWNER = "paulrennecke"
    private const val GITHUB_REPO = "klima-aachen"
    private const val RELEASES_LATEST_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    private const val UPDATES_SUBDIR = "updates"
    private const val APK_FILENAME = "klima-aachen-update.apk"

    fun currentVersionName(context: Context): String = try {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
    } catch (_: Exception) {
        "1.0"
    }

    fun normalizeVersion(raw: String): String =
        raw.trim().removePrefix("v").removePrefix("V").trim()

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseNumericVersionParts(remoteTag)
        val currentParts = parseNumericVersionParts(currentVersion)
        if (remoteParts.isEmpty() || currentParts.isEmpty()) {
            return normalizeVersion(remoteTag) != normalizeVersion(currentVersion)
        }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }

    private fun parseNumericVersionParts(raw: String): List<Int> {
        val core = normalizeVersion(raw)
            .substringBefore('-')
            .substringBefore('+')
            .trim()
        if (core.isEmpty()) return emptyList()
        return core.split('.').mapNotNull { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull()
        }
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = currentVersionName(context)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(RELEASES_LATEST_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "KlimaAachen/$currentVersion")
            }

            val code = conn.responseCode
            when (code) {
                HttpURLConnection.HTTP_NOT_FOUND -> return@withContext UpdateCheckResult.NoReleaseYet(currentVersion)
                HttpURLConnection.HTTP_FORBIDDEN -> return@withContext UpdateCheckResult.Error(
                    "GitHub API-Limit erreicht. Bitte später erneut versuchen."
                )
                !in 200..299 -> return@withContext UpdateCheckResult.Error(
                    "GitHub antwortet mit HTTP $code."
                )
            }

            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            if (tagName.isEmpty()) {
                return@withContext UpdateCheckResult.NoReleaseYet(currentVersion)
            }

            val versionName = normalizeVersion(tagName)
            val title = json.optString("name", "").trim().ifEmpty { tagName }
            val releaseNotes = json.optString("body", "").trim()
            val htmlUrl = json.optString(
                "html_url",
                "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
            )

            var apkUrl: String? = null
            var apkName: String? = null
            var apkSize = -1L
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                        apkName = name
                        apkSize = asset.optLong("size", -1L)
                        break
                    }
                }
            }

            if (isNewerVersion(tagName, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    currentVersion = currentVersion,
                    release = AppReleaseInfo(
                        tagName = tagName,
                        versionName = versionName,
                        title = title,
                        releaseNotes = releaseNotes,
                        htmlUrl = htmlUrl,
                        apkDownloadUrl = apkUrl,
                        apkName = apkName,
                        apkSizeBytes = apkSize
                    )
                )
            } else {
                UpdateCheckResult.UpToDate(
                    currentVersion = currentVersion,
                    latestTag = tagName
                )
            }
        } catch (_: java.net.UnknownHostException) {
            UpdateCheckResult.Error("Keine Internetverbindung.")
        } catch (_: java.net.SocketTimeoutException) {
            UpdateCheckResult.Error("Zeitüberschreitung bei der Update-Prüfung.")
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Unbekannter Fehler bei der Update-Prüfung.")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val downloadUrl = release.apkDownloadUrl
            ?: throw IllegalStateException("Dieses Release enthält keine APK-Datei.")

        val updatesDir = File(context.cacheDir, UPDATES_SUBDIR).apply { mkdirs() }
        updatesDir.listFiles()?.forEach { runCatching { it.delete() } }

        val tempFile = File(updatesDir, "$APK_FILENAME.tmp")
        val targetFile = File(updatesDir, APK_FILENAME)

        var currentUrl = downloadUrl
        var redirects = 0
        var conn: HttpURLConnection? = null
        try {
            while (true) {
                coroutineContext.ensureActive()
                conn?.disconnect()
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = 15000
                    readTimeout = 30000
                    setRequestProperty("User-Agent", "KlimaAachen/${currentVersionName(context)}")
                }
                val status = conn.responseCode
                if (status in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("Ungültige Weiterleitung beim Download.")
                    redirects++
                    if (redirects > 5) {
                        throw IllegalStateException("Zu viele Weiterleitungen beim Download.")
                    }
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    continue
                }
                if (status !in 200..299) {
                    throw IllegalStateException("Download fehlgeschlagen (HTTP $status).")
                }
                break
            }

            val activeConn = conn
            val contentLength = activeConn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
            var downloaded = 0L
            onProgress(0L, contentLength)

            activeConn.inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var lastReportMs = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 80L) {
                            lastReportMs = now
                            onProgress(downloaded, contentLength)
                        }
                    }
                    output.flush()
                }
            }
            onProgress(downloaded, contentLength)

            if (downloaded < 100_000L) {
                tempFile.delete()
                throw IllegalStateException("Heruntergeladene Datei ist unvollständig.")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        } catch (e: Exception) {
            runCatching { tempFile.delete() }
            throw e
        } finally {
            conn?.disconnect()
        }
    }

    fun canInstallPackages(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun openUnknownSourcesSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            "package:${context.packageName}".toUri()
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun launchApkInstaller(context: Context, apkFile: File) {
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(installIntent)
    }
}
