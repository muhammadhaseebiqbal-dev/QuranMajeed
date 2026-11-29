package com.haseeb.quranapp.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.haseeb.quranapp.data.remote.api.GitHubReleaseApiService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

data class AppUpdateInfo(
    val currentVersion: String,
    val latestVersion: String,
    val releaseTitle: String,
    val changelog: String,
    val apkDownloadUrl: String?,
    val releaseHtmlUrl: String,
    val isUpdateAvailable: Boolean
)

@Singleton
class AppUpdateManager @Inject constructor(
    private val gitHubApi: GitHubReleaseApiService,
    @ApplicationContext private val context: Context
) {
    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()

    private val _isChecking = MutableStateFlow(false)
    val isChecking: StateFlow<Boolean> = _isChecking.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Float?>(null)
    val downloadProgress: StateFlow<Float?> = _downloadProgress.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var hasCheckedThisSession = false

    fun getCurrentVersionName(): String {
        return try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    suspend fun checkForUpdates(force: Boolean = false): Result<AppUpdateInfo> {
        if (!force && hasCheckedThisSession && _updateInfo.value != null) {
            return Result.success(_updateInfo.value!!)
        }
        _isChecking.value = true
        _statusMessage.value = null
        return try {
            val release = gitHubApi.getLatestRelease()
            hasCheckedThisSession = true
            val current = getCurrentVersionName()
            val latestClean = release.tag_name.trim().removePrefix("v").removePrefix("V")
            val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
            val available = isNewerVersion(latestClean, current)

            val info = AppUpdateInfo(
                currentVersion = current,
                latestVersion = latestClean,
                releaseTitle = release.name?.takeIf { it.isNotBlank() } ?: "Quran Majeed v$latestClean",
                changelog = release.body?.takeIf { it.isNotBlank() } ?: "Bug fixes and improvements.",
                apkDownloadUrl = apkAsset?.browser_download_url,
                releaseHtmlUrl = release.html_url,
                isUpdateAvailable = available
            )
            _updateInfo.value = info
            if (force && !available) {
                _statusMessage.value = "You're already on the latest version (v$current)."
            }
            Result.success(info)
        } catch (e: Exception) {
            if (force) {
                _statusMessage.value = "Could not check updates: ${e.message ?: "Offline"}"
            }
            Result.failure(e)
        } finally {
            _isChecking.value = false
        }
    }

    suspend fun downloadAndInstallUpdate(info: AppUpdateInfo) {
        val apkUrl = info.apkDownloadUrl
        if (apkUrl.isNullOrBlank()) {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(info.releaseHtmlUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(browserIntent)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            _statusMessage.value = "Allow 'Install unknown apps' for Quran Majeed, then tap Update again."
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(permIntent)
            return
        }

        withContext(Dispatchers.IO) {
            try {
                _downloadProgress.value = 0f
                val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
                val outFile = File(updatesDir, "QuranMajeed-${info.latestVersion}.apk")
                if (outFile.exists()) outFile.delete()

                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    connect()
                }
                val total = conn.contentLength.toLong().coerceAtLeast(1L)
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buffer = ByteArray(8192)
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            downloaded += read
                            _downloadProgress.value = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        }
                    }
                }
                _downloadProgress.value = null

                val apkUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outFile
                )
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(apkUri, "application/vnd.android.package-archive")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                }
                context.startActivity(installIntent)
            } catch (e: Exception) {
                _downloadProgress.value = null
                _statusMessage.value = "Update download failed: ${e.message}"
            }
        }
    }

    fun dismissUpdateDialog() {
        _updateInfo.value = _updateInfo.value?.copy(isUpdateAvailable = false)
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    private fun isNewerVersion(latest: String, current: String): Boolean {
        val lParts = latest.split("-", "+")[0].split(".").map { it.toIntOrNull() ?: 0 }
        val cParts = current.split("-", "+")[0].split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(lParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}
