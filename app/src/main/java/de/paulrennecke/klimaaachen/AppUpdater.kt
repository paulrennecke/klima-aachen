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
import org.json.JSONArray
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
    val apkSizeBytes: Long,
    val isPreRelease: Boolean = false
)

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val currentVersion: String,
        val release: AppReleaseInfo,
        val availablePreRelease: AppReleaseInfo? = null
    ) : UpdateCheckResult()

    data class UpToDate(
        val currentVersion: String,
        val latestTag: String?,
        val availablePreRelease: AppReleaseInfo? = null
    ) : UpdateCheckResult()

    data class NoReleaseYet(
        val currentVersion: String,
        val availablePreRelease: AppReleaseInfo? = null
    ) : UpdateCheckResult()

    data class Error(
        val message: String
    ) : UpdateCheckResult()
}

object AppUpdater {
    private const val GITHUB_OWNER = "paulrennecke"
    private const val GITHUB_REPO = "klima-aachen"
    const val REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val PRIVACY_POLICY_URL = "https://paulrennecke.github.io/klima-aachen/privacy.html"
    private const val RELEASES_LIST_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=15"
    private const val UPDATES_SUBDIR = "updates"
    private const val APK_FILENAME = "klima-aachen-update.apk"

    private data class ParsedSemVer(
        val core: List<Int>,
        val preRelease: List<String>
    )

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

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean =
        compareVersions(remoteTag, currentVersion) > 0

    /**
     * SemVer 2.0.0 comparator supporting pre-release tags:
     * e.g. 1.1.0-alpha.1 < 1.1.0-beta.1 < 1.1.0-beta.2 < 1.1.0-rc.1 < 1.1.0
     */
    fun compareVersions(a: String, b: String): Int {
        val va = parseSemVer(a)
        val vb = parseSemVer(b)
        if (va == null || vb == null) {
            return normalizeVersion(a).compareTo(normalizeVersion(b), ignoreCase = true)
        }
        val maxCore = maxOf(va.core.size, vb.core.size)
        for (i in 0 until maxCore) {
            val diff = va.core.getOrElse(i) { 0 }.compareTo(vb.core.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        // Equal core version: a normal release (no pre-release) is newer than any pre-release
        val aHasPre = va.preRelease.isNotEmpty()
        val bHasPre = vb.preRelease.isNotEmpty()
        if (!aHasPre && !bHasPre) return 0
        if (!aHasPre) return 1
        if (!bHasPre) return -1

        val minPre = minOf(va.preRelease.size, vb.preRelease.size)
        for (i in 0 until minPre) {
            val idA = va.preRelease[i]
            val idB = vb.preRelease[i]
            val numA = idA.toIntOrNull()
            val numB = idB.toIntOrNull()
            val diff = when {
                numA != null && numB != null -> numA.compareTo(numB)
                numA != null -> -1 // numeric identifiers have lower precedence than alphanumeric
                numB != null -> 1
                else -> idA.compareTo(idB, ignoreCase = true)
            }
            if (diff != 0) return diff
        }
        return va.preRelease.size.compareTo(vb.preRelease.size)
    }

    private fun parseSemVer(raw: String): ParsedSemVer? {
        val clean = normalizeVersion(raw).substringBefore('+').trim()
        if (clean.isEmpty()) return null
        val coreStr = clean.substringBefore('-').trim()
        val preStr = if ('-' in clean) clean.substringAfter('-').trim() else ""
        val core = coreStr.split('.').mapNotNull { segment ->
            segment.takeWhile { it.isDigit() }.toIntOrNull()
        }
        if (core.isEmpty()) return null
        val pre = if (preStr.isEmpty()) {
            emptyList()
        } else {
            preStr.split('.').map { it.trim() }.filter { it.isNotEmpty() }
        }
        return ParsedSemVer(core = core, preRelease = pre)
    }

    private fun parseReleaseInfo(json: JSONObject): AppReleaseInfo? {
        if (json.optBoolean("draft", false)) return null
        val tagName = json.optString("tag_name", "").trim()
        if (tagName.isEmpty()) return null
        val versionName = normalizeVersion(tagName)
        val isPreRelease = json.optBoolean("prerelease", false) || versionName.contains('-')
        val title = json.optString("name", "").trim().ifEmpty { tagName }
        val releaseNotes = json.optString("body", "").trim()
        val htmlUrl = json.optString("html_url", "$REPO_URL/releases/latest")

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
        return AppReleaseInfo(
            tagName = tagName,
            versionName = versionName,
            title = title,
            releaseNotes = releaseNotes,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkName = apkName,
            apkSizeBytes = apkSize,
            isPreRelease = isPreRelease
        )
    }

    suspend fun checkForUpdate(
        context: Context,
        includePreReleases: Boolean = KlimaStore.isIncludePreReleases(context)
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentVersion = currentVersionName(context)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(RELEASES_LIST_URL).openConnection() as HttpURLConnection).apply {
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
            val array = JSONArray(body)
            var bestStable: AppReleaseInfo? = null
            var bestAny: AppReleaseInfo? = null
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val info = parseReleaseInfo(item) ?: continue
                if (bestAny == null || compareVersions(info.tagName, bestAny.tagName) > 0) {
                    bestAny = info
                }
                if (!info.isPreRelease && (bestStable == null || compareVersions(info.tagName, bestStable.tagName) > 0)) {
                    bestStable = info
                }
            }

            if (includePreReleases) {
                val target = bestAny ?: return@withContext UpdateCheckResult.NoReleaseYet(currentVersion)
                if (isNewerVersion(target.tagName, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(currentVersion = currentVersion, release = target)
                } else {
                    UpdateCheckResult.UpToDate(currentVersion = currentVersion, latestTag = target.tagName)
                }
            } else {
                val newerBeta = bestAny?.takeIf { candidate ->
                    candidate.isPreRelease &&
                        isNewerVersion(candidate.tagName, currentVersion) &&
                        (bestStable == null || compareVersions(candidate.tagName, bestStable.tagName) > 0)
                }
                val target = bestStable
                    ?: return@withContext UpdateCheckResult.NoReleaseYet(
                        currentVersion = currentVersion,
                        availablePreRelease = newerBeta
                    )
                if (isNewerVersion(target.tagName, currentVersion)) {
                    UpdateCheckResult.UpdateAvailable(
                        currentVersion = currentVersion,
                        release = target,
                        availablePreRelease = newerBeta
                    )
                } else {
                    UpdateCheckResult.UpToDate(
                        currentVersion = currentVersion,
                        latestTag = target.tagName,
                        availablePreRelease = newerBeta
                    )
                }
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

    /** All published releases (stable and pre-releases) that ship an APK, newest first. */
    suspend fun fetchInstallableReleases(context: Context): Result<List<AppReleaseInfo>> =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL("https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=50")
                    .openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "KlimaAachen/${currentVersionName(context)}")
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            if (code == HttpURLConnection.HTTP_FORBIDDEN) "GitHub API-Limit erreicht. Bitte später erneut versuchen."
                            else "GitHub antwortet mit HTTP $code."
                        )
                    )
                }
                val array = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
                val releases = (0 until array.length())
                    .mapNotNull { array.optJSONObject(it)?.let(::parseReleaseInfo) }
                    .filter { it.apkDownloadUrl != null }
                    .sortedWith { a, b -> compareVersions(b.tagName, a.tagName) }
                Result.success(releases)
            } catch (_: java.net.UnknownHostException) {
                Result.failure(IllegalStateException("Keine Internetverbindung."))
            } catch (e: Exception) {
                Result.failure(e)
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
