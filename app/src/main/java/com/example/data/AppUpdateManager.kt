package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

data class InstalledVersionInfo(
  val versionName: String,
  val versionCode: Long,
)

sealed interface UpdateCheckResult {
  data class UpdateAvailable(
    val buildNumber: Long,
    val downloadUrl: String,
    val assetSize: Long,
  ) : UpdateCheckResult

  data object UpToDate : UpdateCheckResult
  data object Offline : UpdateCheckResult
  data object Error : UpdateCheckResult
}

sealed interface UpdateDownloadResult {
  data class ReadyToInstall(val apkFile: File) : UpdateDownloadResult
  data object Offline : UpdateDownloadResult
  data object Failed : UpdateDownloadResult
}

class AppUpdateManager(
  private val context: Context,
  baseOkHttpClient: OkHttpClient,
) {
  private val checkClient: OkHttpClient by lazy {
    baseOkHttpClient.newBuilder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .build()
  }

  private val downloadClient: OkHttpClient by lazy {
    baseOkHttpClient.newBuilder()
      .followRedirects(false)
      .followSslRedirects(false)
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(30, TimeUnit.SECONDS)
      .build()
  }

  fun getInstalledVersion(): InstalledVersionInfo {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.PackageInfoFlags.of(0),
      )
    } else {
      @Suppress("DEPRECATION")
      context.packageManager.getPackageInfo(context.packageName, 0)
    }
    return InstalledVersionInfo(
      versionName = info.versionName ?: "1.0",
      versionCode = PackageInfoCompat.getLongVersionCode(info),
    )
  }

  suspend fun checkForUpdates(): UpdateCheckResult = withContext(Dispatchers.IO) {
    val installed = getInstalledVersion()
    val request = Request.Builder()
      .url(LATEST_RELEASE_URL)
      .header("Accept", "application/vnd.github+json")
      .header("User-Agent", USER_AGENT)
      .get()
      .build()

    try {
      checkClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          return@withContext UpdateCheckResult.Error
        }
        val rawBody = response.body?.string() ?: return@withContext UpdateCheckResult.Error
        val json = JSONObject(rawBody)

        val tagName = json.optString("tag_name", "").trim()
        val buildNumber = BUILD_TAG_REGEX.matchEntire(tagName)
          ?.groupValues
          ?.getOrNull(1)
          ?.toLongOrNull()
          ?: return@withContext UpdateCheckResult.Error

        val assets = json.optJSONArray("assets") ?: return@withContext UpdateCheckResult.Error
        var apkUrl: String? = null
        var apkSize = -1L
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          if (asset.optString("name") == APK_ASSET_NAME) {
            apkUrl = asset.optString("browser_download_url", "").trim()
            apkSize = asset.optLong("size", -1L)
            break
          }
        }

        val resolvedUrl = apkUrl?.toHttpUrlOrNull()
        if (resolvedUrl == null || !isAllowedGitHubHttpsUrl(resolvedUrl) || apkSize <= 0L) {
          return@withContext UpdateCheckResult.Error
        }

        if (buildNumber > installed.versionCode) {
          UpdateCheckResult.UpdateAvailable(
            buildNumber = buildNumber,
            downloadUrl = resolvedUrl.toString(),
            assetSize = apkSize,
          )
        } else {
          UpdateCheckResult.UpToDate
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: IOException) {
      UpdateCheckResult.Offline
    } catch (_: Exception) {
      UpdateCheckResult.Error
    }
  }

  suspend fun downloadUpdate(
    downloadUrl: String,
    expectedSize: Long,
    onProgress: (Float?) -> Unit,
  ): UpdateDownloadResult = withContext(Dispatchers.IO) {
    if (expectedSize <= 0L) return@withContext UpdateDownloadResult.Failed
    val initialHttpUrl = downloadUrl.toHttpUrlOrNull()
    if (initialHttpUrl == null || !isAllowedGitHubHttpsUrl(initialHttpUrl)) {
      return@withContext UpdateDownloadResult.Failed
    }

    val updatesDir = File(context.cacheDir, UPDATES_DIR_NAME).apply { mkdirs() }
    val apkFile = File(updatesDir, APK_ASSET_NAME)
    deleteQuietly(apkFile)

    var activeResponse: Response? = null
    try {
      activeResponse = executeWithValidatedRedirects(initialHttpUrl)
        ?: return@withContext UpdateDownloadResult.Failed

      if (!activeResponse.isSuccessful) {
        return@withContext UpdateDownloadResult.Failed
      }

      val body = activeResponse.body ?: return@withContext UpdateDownloadResult.Failed
      val contentLength = body.contentLength().takeIf { it > 0L } ?: expectedSize

      var bytesReadTotal = 0L
      var lastReportedBytes = 0L
      val buffer = ByteArray(16 * 1024)

      body.byteStream().use { input ->
        FileOutputStream(apkFile).use { output ->
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            bytesReadTotal += read
            if (contentLength > 0L && bytesReadTotal - lastReportedBytes >= 64 * 1024) {
              lastReportedBytes = bytesReadTotal
              onProgress((bytesReadTotal.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f))
            }
          }
          output.flush()
        }
      }

      if (!apkFile.exists() || apkFile.length() != expectedSize) {
        deleteQuietly(apkFile)
        return@withContext UpdateDownloadResult.Failed
      }

      onProgress(1f)
      UpdateDownloadResult.ReadyToInstall(apkFile)
    } catch (e: CancellationException) {
      deleteQuietly(apkFile)
      throw e
    } catch (_: IOException) {
      deleteQuietly(apkFile)
      UpdateDownloadResult.Offline
    } catch (_: Exception) {
      deleteQuietly(apkFile)
      UpdateDownloadResult.Failed
    } finally {
      activeResponse?.close()
    }
  }

  fun isDownloadedApkValid(path: String?, expectedSize: Long): File? {
    if (path.isNullOrBlank() || expectedSize <= 0L) return null
    val file = File(path)
    return if (file.exists() && file.length() == expectedSize) file else null
  }

  fun canInstallPackages(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      context.packageManager.canRequestPackageInstalls()
    } else {
      true
    }
  }

  fun createUnknownSourcesIntent(): Intent {
    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
    } else {
      Settings.ACTION_APPLICATION_DETAILS_SETTINGS
    }
    return Intent(
      action,
      Uri.parse("package:${context.packageName}"),
    ).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun createInstallApkIntent(apkFile: File): Intent {
    val contentUri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      apkFile,
    )
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(contentUri, APK_MIME_TYPE)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  private fun executeWithValidatedRedirects(startUrl: HttpUrl): Response? {
    var currentUrl = startUrl
    for (hop in 0..MAX_REDIRECT_HOPS) {
      if (!isAllowedGitHubHttpsUrl(currentUrl)) return null
      val request = Request.Builder()
        .url(currentUrl)
        .header("User-Agent", USER_AGENT)
        .get()
        .build()

      val response = downloadClient.newCall(request).execute()
      if (response.code in REDIRECT_CODES) {
        val location = response.header("Location")
        response.close()
        if (location.isNullOrBlank()) return null
        val nextUrl = currentUrl.resolve(location) ?: return null
        if (!isAllowedGitHubHttpsUrl(nextUrl)) return null
        currentUrl = nextUrl
      } else {
        return response
      }
    }
    return null
  }

  private fun isAllowedGitHubHttpsUrl(url: HttpUrl): Boolean {
    if (!url.isHttps) return false
    val host = url.host.lowercase(Locale.ROOT)
    return host == "github.com" ||
      host.endsWith(".github.com") ||
      host == "githubusercontent.com" ||
      host.endsWith(".githubusercontent.com")
  }

  private fun deleteQuietly(file: File) {
    runCatching {
      if (file.exists()) {
        file.delete()
      }
    }
  }

  private companion object {
    const val LATEST_RELEASE_URL =
      "https://api.github.com/repos/uzair5520/Journalling/releases/latest"
    const val USER_AGENT = "Journal-Android"
    const val APK_ASSET_NAME = "Journal.apk"
    const val UPDATES_DIR_NAME = "updates"
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"
    const val MAX_REDIRECT_HOPS = 6
    val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)
    val BUILD_TAG_REGEX = Regex("^build-(\\d+)$")
  }
}
