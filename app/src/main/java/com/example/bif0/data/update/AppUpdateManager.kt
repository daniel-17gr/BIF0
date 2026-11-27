package com.example.bif0.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.bif0.domain.VersionComparator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val latestVersion: String,
    val currentVersion: String,
    val releaseNotes: String,
    val apkDownloadUrl: String,
    val apkName: String,
    val apkSizeBytes: Long,
    val releasePageUrl: String
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data class UpToDate(val currentVersion: String) : AppUpdateUiState
    data class Available(val info: AppUpdateInfo) : AppUpdateUiState
    data class Downloading(val info: AppUpdateInfo, val progressPercent: Int) : AppUpdateUiState
    data class ReadyToInstall(
        val info: AppUpdateInfo,
        val apkFilePath: String,
        val needsInstallPermission: Boolean = false
    ) : AppUpdateUiState
    data class Error(val message: String) : AppUpdateUiState
}

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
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

/**
 * Checks GitHub Releases (`daniel-17gr/BIF0`) for newer versions, streams APK downloads
 * with progress into `cacheDir/updates/`, and launches the Android package installer.
 */
class AppUpdateManager(
    private val context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun getInstalledVersionName(): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0.0"
    }.getOrDefault("1.0.0")

    suspend fun checkForUpdate(force: Boolean = false): AppUpdateUiState = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force) {
            val lastCheck = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
            if (now - lastCheck < AUTO_CHECK_THROTTLE_MS) {
                return@withContext AppUpdateUiState.Idle
            }
        }

        val currentVersion = getInstalledVersionName()
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "BIF-Pulse-Android/$currentVersion")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext if (force) {
                        AppUpdateUiState.Error("Update check failed (HTTP ${response.code})")
                    } else {
                        AppUpdateUiState.Idle
                    }
                }
                val bodyString = response.body?.string().orEmpty()
                val release = json.decodeFromString<GitHubReleaseDto>(bodyString)
                prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()

                if (release.draft || release.prerelease || release.tagName.isBlank()) {
                    return@withContext if (force) {
                        AppUpdateUiState.UpToDate(currentVersion)
                    } else {
                        AppUpdateUiState.Idle
                    }
                }

                val apkAsset = release.assets.firstOrNull {
                    it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
                }

                if (apkAsset != null && VersionComparator.isNewer(release.tagName, currentVersion)) {
                    val info = AppUpdateInfo(
                        latestVersion = release.tagName.removePrefix("v").removePrefix("V"),
                        currentVersion = currentVersion,
                        releaseNotes = release.body.trim(),
                        apkDownloadUrl = apkAsset.browserDownloadUrl,
                        apkName = apkAsset.name,
                        apkSizeBytes = apkAsset.size,
                        releasePageUrl = release.htmlUrl
                    )
                    AppUpdateUiState.Available(info)
                } else if (force) {
                    AppUpdateUiState.UpToDate(currentVersion)
                } else {
                    AppUpdateUiState.Idle
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            if (force) {
                AppUpdateUiState.Error(t.localizedMessage ?: "Unable to check for updates")
            } else {
                AppUpdateUiState.Idle
            }
        }
    }

    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        updatesDir.listFiles()?.forEach { oldFile ->
            runCatching { oldFile.delete() }
        }

        val safeName = info.apkName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val tempFile = File(updatesDir, "$safeName.tmp")
        val targetFile = File(updatesDir, safeName)

        val request = Request.Builder()
            .url(info.apkDownloadUrl)
            .header("Accept", "application/octet-stream")
            .header("User-Agent", "BIF-Pulse-Android/${info.currentVersion}")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Download failed (HTTP ${response.code})")
            }
            val body = response.body ?: throw IllegalStateException("Empty download response")
            val totalBytes = body.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastReportedPct = -1

                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
        }

        if (targetFile.exists()) {
            targetFile.delete()
        }
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        onProgress(100)
        targetFile
    }

    fun launchApkInstaller(callerContext: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !callerContext.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${callerContext.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            callerContext.startActivity(settingsIntent)
            return false
        }

        val apkUri = FileProvider.getUriForFile(
            callerContext,
            "${callerContext.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        callerContext.startActivity(installIntent)
        return true
    }

    companion object {
        private const val PREFS_NAME = "bif_pulse_update_prefs"
        private const val KEY_LAST_CHECK_MS = "last_update_check_ms"
        private const val AUTO_CHECK_THROTTLE_MS = 6L * 3_600_000L
        private const val LATEST_RELEASE_API_URL =
            "https://api.github.com/repos/daniel-17gr/BIF0/releases/latest"
    }
}
