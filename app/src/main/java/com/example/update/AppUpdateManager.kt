package com.example.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import java.util.Locale

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val htmlUrl: String
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object NotConfigured : UpdateState
    data object Checking : UpdateState
    data class UpToDate(val currentVersion: String) : UpdateState
    data class Available(val release: ReleaseInfo) : UpdateState
    data class Downloading(
        val release: ReleaseInfo,
        val progress: Float,
        val downloadedBytes: Long,
        val totalBytes: Long
    ) : UpdateState
    data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : UpdateState
    data class NeedsInstallPermission(val release: ReleaseInfo, val apkFile: File) : UpdateState
    data class Error(val message: String, val release: ReleaseInfo? = null) : UpdateState
}

sealed interface ApkPrecheckResult {
    data object Ok : ApkPrecheckResult
    data class SignatureMismatch(val installedShort: String, val apkShort: String) : ApkPrecheckResult
    data class VersionDowngrade(val installedCode: Long, val apkCode: Long) : ApkPrecheckResult
    data class PackageMismatch(val apkPackage: String) : ApkPrecheckResult
}

enum class InstallLaunchResult {
    LAUNCHED,
    NEEDS_PERMISSION,
    FAILED
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
private data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

object AppUpdateManager {
    private const val MAX_APK_BYTES = 150L * 1024L * 1024L
    private const val MAX_REDIRECTS = 5
    private const val UPDATE_DIR_NAME = "updates"
    private const val UPDATE_APK_NAME = "zen-planner-update.apk"

    private val REPO_SLUG_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val ALLOWED_DOWNLOAD_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com"
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun validateRepoSlug(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        if (cleaned.isEmpty() || cleaned.contains("..")) return null
        return if (REPO_SLUG_REGEX.matches(cleaned)) cleaned else null
    }

    fun isAllowedGitHubUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            scheme == "https" && ALLOWED_DOWNLOAD_HOSTS.contains(host)
        } catch (_: Exception) {
            false
        }
    }

    fun normalizeVersion(tagOrVersion: String): String {
        return tagOrVersion.trim().removePrefix("v").removePrefix("V").substringBefore("-")
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = normalizeVersion(remoteTag).split(".").map { it.toIntOrNull() ?: 0 }
        val currentParts = normalizeVersion(currentVersion).split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            "${(bytes / 1024L).coerceAtLeast(1L)} KB"
        }
    }

    private fun isAllowedApiUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            scheme == "https" && host == "api.github.com"
        } catch (_: Exception) {
            false
        }
    }

    private fun fetchGitHubApi(initialUrl: String, currentVersion: String): Pair<Int, String> {
        var currentUrl = initialUrl
        var redirects = 0
        while (true) {
            if (!isAllowedApiUrl(currentUrl)) {
                return -1 to ""
            }
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    instanceFollowRedirects = false
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "ZenPlanner-Android/$currentVersion")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location") ?: return code to ""
                    redirects++
                    if (redirects > MAX_REDIRECTS) return code to ""
                    currentUrl = URI(currentUrl).resolve(location).toString()
                    continue
                }
                val body = try {
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                } catch (_: Exception) {
                    ""
                }
                return code to body
            } finally {
                conn?.disconnect()
            }
        }
    }

    private fun evaluateReleaseDto(
        context: Context,
        dto: GitHubReleaseDto,
        validSlug: String,
        currentVersion: String
    ): UpdateState {
        if (dto.tagName.isBlank()) {
            return UpdateState.Error(context.getString(R.string.upd_err_no_tag))
        }
        val apkAsset = dto.assets.firstOrNull {
            it.name.lowercase(Locale.US).endsWith(".apk") &&
                isAllowedGitHubUrl(it.browserDownloadUrl)
        }
        if (!isNewerVersion(dto.tagName, currentVersion)) {
            return UpdateState.UpToDate(currentVersion)
        }
        if (apkAsset == null) {
            return UpdateState.Error(
                context.getString(R.string.upd_err_no_apk, dto.tagName)
            )
        }
        val safeHtmlUrl = if (isAllowedGitHubUrl(dto.htmlUrl)) {
            dto.htmlUrl
        } else {
            "https://github.com/$validSlug/releases"
        }
        return UpdateState.Available(
            ReleaseInfo(
                tagName = dto.tagName,
                versionName = normalizeVersion(dto.tagName),
                title = dto.name?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.upd_release_fallback_title, dto.tagName),
                releaseNotes = dto.body?.trim()?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.upd_release_fallback_notes),
                apkDownloadUrl = apkAsset.browserDownloadUrl,
                apkSizeBytes = apkAsset.size,
                htmlUrl = safeHtmlUrl
            )
        )
    }

    suspend fun checkLatestRelease(
        context: Context,
        repoSlug: String,
        currentVersion: String
    ): UpdateState =
        withContext(Dispatchers.IO) {
            val validSlug = validateRepoSlug(repoSlug) ?: return@withContext UpdateState.NotConfigured
            val latestUrl = "https://api.github.com/repos/$validSlug/releases/latest"

            try {
                val (code, bodyText) = fetchGitHubApi(latestUrl, currentVersion)
                when (code) {
                    200 -> {
                        val dto = json.decodeFromString<GitHubReleaseDto>(bodyText)
                        evaluateReleaseDto(context, dto, validSlug, currentVersion)
                    }
                    404 -> {
                        // /releases/latest returns 404 both for private repos AND for public repos
                        // that only have pre-releases or no published releases yet.
                        val listUrl = "https://api.github.com/repos/$validSlug/releases?per_page=10"
                        val (listCode, listBody) = fetchGitHubApi(listUrl, currentVersion)
                        when (listCode) {
                            200 -> {
                                val releases = json.decodeFromString<List<GitHubReleaseDto>>(listBody)
                                    .filter { !it.draft && it.tagName.isNotBlank() }
                                val candidate = releases.firstOrNull { rel ->
                                    rel.assets.any {
                                        it.name.lowercase(Locale.US).endsWith(".apk") &&
                                            isAllowedGitHubUrl(it.browserDownloadUrl)
                                    }
                                } ?: releases.firstOrNull()

                                if (candidate != null) {
                                    evaluateReleaseDto(context, candidate, validSlug, currentVersion)
                                } else {
                                    UpdateState.Error(
                                        context.getString(R.string.upd_err_no_releases, validSlug)
                                    )
                                }
                            }
                            404 -> UpdateState.Error(
                                context.getString(R.string.upd_err_repo_not_found, validSlug)
                            )
                            403 -> UpdateState.Error(context.getString(R.string.upd_err_rate_limit))
                            else -> UpdateState.Error(context.getString(R.string.upd_err_http, listCode))
                        }
                    }
                    403 -> UpdateState.Error(context.getString(R.string.upd_err_rate_limit))
                    else -> UpdateState.Error(context.getString(R.string.upd_err_http, code))
                }
            } catch (_: Exception) {
                UpdateState.Error(context.getString(R.string.upd_err_network))
            }
        }

    suspend fun downloadApk(
        context: Context,
        release: ReleaseInfo,
        onProgress: (progress: Float, downloaded: Long, total: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isAllowedGitHubUrl(release.apkDownloadUrl)) {
            return@withContext Result.failure(
                IllegalArgumentException(context.getString(R.string.upd_err_invalid_url))
            )
        }

        val updatesDir = File(context.cacheDir, UPDATE_DIR_NAME).apply { mkdirs() }
        val targetFile = File(updatesDir, UPDATE_APK_NAME)
        val tempFile = File(updatesDir, "$UPDATE_APK_NAME.part")
        if (tempFile.exists()) tempFile.delete()

        var currentUrl = release.apkDownloadUrl
        var redirects = 0
        var conn: HttpURLConnection? = null

        return@withContext try {
            while (true) {
                if (!isAllowedGitHubUrl(currentUrl)) {
                    return@withContext Result.failure(
                        SecurityException(context.getString(R.string.upd_err_unsafe_redirect))
                    )
                }
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "ZenPlanner-Android")
                }

                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: return@withContext Result.failure(
                            IllegalStateException(context.getString(R.string.upd_err_missing_redirect))
                        )
                    conn.disconnect()
                    conn = null
                    redirects++
                    if (redirects > MAX_REDIRECTS) {
                        return@withContext Result.failure(
                            IllegalStateException(context.getString(R.string.upd_err_too_many_redirects))
                        )
                    }
                    currentUrl = URI(currentUrl).resolve(location).toString()
                    continue
                }

                if (code != 200) {
                    return@withContext Result.failure(
                        IllegalStateException(context.getString(R.string.upd_err_download_http, code))
                    )
                }

                val contentLength = conn.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                if (contentLength > MAX_APK_BYTES) {
                    return@withContext Result.failure(
                        IllegalStateException(context.getString(R.string.upd_err_size_limit))
                    )
                }

                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var read = input.read(buffer)
                        var firstChunkChecked = false
                        while (read != -1) {
                            if (!firstChunkChecked) {
                                if (read < 4 ||
                                    buffer[0] != 0x50.toByte() ||
                                    buffer[1] != 0x4B.toByte() ||
                                    buffer[2] != 0x03.toByte() ||
                                    buffer[3] != 0x04.toByte()
                                ) {
                                    return@withContext Result.failure(
                                        IllegalStateException(context.getString(R.string.upd_err_not_apk))
                                    )
                                }
                                firstChunkChecked = true
                            }
                            downloaded += read
                            if (downloaded > MAX_APK_BYTES) {
                                return@withContext Result.failure(
                                    IllegalStateException(context.getString(R.string.upd_err_size_limit))
                                )
                            }
                            output.write(buffer, 0, read)
                            val pct = if (contentLength > 0L) {
                                (downloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            onProgress(pct, downloaded, contentLength)
                            read = input.read(buffer)
                        }
                    }
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                return@withContext Result.success(targetFile)
            }
            @Suppress("UNREACHABLE_CODE")
            Result.failure(IllegalStateException(context.getString(R.string.upd_err_incomplete)))
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun openUnknownSourcesSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun extractSigningSha256(pkgInfo: PackageInfo?): String? {
        if (pkgInfo == null) return null
        val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signingInfo = pkgInfo.signingInfo
            val signer = signingInfo?.apkContentsSigners?.firstOrNull()
                ?: signingInfo?.signingCertificateHistory?.firstOrNull()
            signer?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        }
        val fallbackBytes = certBytes ?: run {
            @Suppress("DEPRECATION")
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        } ?: return null

        val digest = MessageDigest.getInstance("SHA-256").digest(fallbackBytes)
        return digest.joinToString("") { "%02X".format(it) }
    }

    @Suppress("DEPRECATION")
    fun getInstalledSigningShort(context: Context): String? {
        return try {
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val info = context.packageManager.getPackageInfo(context.packageName, flags)
            extractSigningSha256(info)?.take(8)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractVersionCode(pkgInfo: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    fun verifyDownloadedApk(context: Context, apkFile: File): ApkPrecheckResult {
        if (!apkFile.exists()) return ApkPrecheckResult.Ok
        return try {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val installedInfo = pm.getPackageInfo(context.packageName, flags)
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
                ?: return ApkPrecheckResult.Ok

            if (archiveInfo.packageName != context.packageName) {
                return ApkPrecheckResult.PackageMismatch(archiveInfo.packageName.orEmpty())
            }

            val installedCode = extractVersionCode(installedInfo)
            val apkCode = extractVersionCode(archiveInfo)
            if (apkCode < installedCode) {
                return ApkPrecheckResult.VersionDowngrade(installedCode, apkCode)
            }

            val installedFp = extractSigningSha256(installedInfo)
            val apkFp = extractSigningSha256(archiveInfo)
            if (installedFp != null && apkFp != null && installedFp != apkFp) {
                return ApkPrecheckResult.SignatureMismatch(
                    installedShort = installedFp.take(10),
                    apkShort = apkFp.take(10)
                )
            }
            ApkPrecheckResult.Ok
        } catch (_: Exception) {
            ApkPrecheckResult.Ok
        }
    }

    fun openReleaseInBrowser(context: Context, url: String) {
        if (!isAllowedGitHubUrl(url)) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    suspend fun launchApkInstaller(context: Context, apkFile: File): InstallLaunchResult =
        withContext(Dispatchers.IO) {
            if (!apkFile.exists()) return@withContext InstallLaunchResult.FAILED
            if (!canRequestPackageInstalls(context)) {
                return@withContext InstallLaunchResult.NEEDS_PERMISSION
            }

            // Prefer Android's PackageInstaller Session API: streams the APK into an OS-managed
            // session (preventing FileProvider URI permission loss during Play Protect scans)
            // and reports exact installation status/errors via UpdateInstallReceiver.
            var session: PackageInstaller.Session? = null
            try {
                val appContext = context.applicationContext
                val packageInstaller = appContext.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(appContext.packageName)
                    setSize(apkFile.length())
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_REQUIRED)
                    }
                }
                val sessionId = packageInstaller.createSession(params)
                session = packageInstaller.openSession(sessionId)

                FileInputStream(apkFile).use { input ->
                    session.openWrite("zen_planner_update.apk", 0, apkFile.length()).use { out ->
                        input.copyTo(out, bufferSize = 32 * 1024)
                        session.fsync(out)
                    }
                }

                val callbackIntent = Intent(appContext, UpdateInstallReceiver::class.java)
                val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val statusPendingIntent = PendingIntent.getBroadcast(
                    appContext,
                    sessionId,
                    callbackIntent,
                    piFlags
                )
                session.commit(statusPendingIntent.intentSender)
                session.close()
                session = null
                InstallLaunchResult.LAUNCHED
            } catch (_: Exception) {
                try {
                    session?.abandon()
                } catch (_: Exception) {
                }
                launchLegacyViewInstaller(context, apkFile)
            }
        }

    private fun launchLegacyViewInstaller(context: Context, apkFile: File): InstallLaunchResult {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            InstallLaunchResult.LAUNCHED
        } catch (_: Exception) {
            InstallLaunchResult.FAILED
        }
    }
}
