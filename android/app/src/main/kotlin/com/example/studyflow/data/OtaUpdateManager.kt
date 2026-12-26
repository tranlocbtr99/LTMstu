package com.example.studyflow.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class OtaUpdateInfo(
  val isUpdateAvailable: Boolean,
  val currentVersion: String,
  val latestVersion: String,
  val versionCode: Int,
  val releaseNotes: String,
  val apkUrl: String,
  val sizeBytes: Long,
  val publishedAt: String,
)

data class OtaProgress(
  val percent: Int,
  val downloadedBytes: Long,
  val totalBytes: Long,
)

object OtaUpdateManager {
  fun compareSemver(v1: String, v2: String): Int {
    val p1 = v1.removePrefix("v").removePrefix("V").trim().split(".").map { it.toIntOrNull() ?: 0 }
    val p2 = v2.removePrefix("v").removePrefix("V").trim().split(".").map { it.toIntOrNull() ?: 0 }
    val maxLen = maxOf(p1.size, p2.size)
    for (i in 0 until maxLen) {
      val n1 = p1.getOrElse(i) { 0 }
      val n2 = p2.getOrElse(i) { 0 }
      if (n1 > n2) return 1
      if (n1 < n2) return -1
    }
    return 0
  }

  fun getCurrentVersionName(context: Context): String {
    return try {
      context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    } catch (_: Exception) {
      "1.0"
    }
  }

  fun getCurrentVersionCode(context: Context): Long {
    return try {
      PackageInfoCompat.getLongVersionCode(context.packageManager.getPackageInfo(context.packageName, 0))
    } catch (_: Exception) {
      1L
    }
  }

  suspend fun checkLatestUpdate(baseUrl: String, context: Context): OtaUpdateInfo = withContext(Dispatchers.IO) {
    val current = getCurrentVersionName(context)
    val currentCode = getCurrentVersionCode(context)
    val url = "${baseUrl.trimEnd('/')}/api/ota/latest"
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 7000
      readTimeout = 7000
    }
    try {
      val code = conn.responseCode
      if (code !in 200..299) {
        return@withContext OtaUpdateInfo(false, current, current, currentCode.toInt(), "Không thể kiểm tra cập nhật lúc này.", "", 0, "")
      }
      val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
      val latest = json.optString("version", current)
      val latestCode = json.optInt("versionCode", currentCode.toInt())
      val apkUrl = json.optString("apkUrl", "")
      val isNewer = apkUrl.isNotBlank() && (compareSemver(latest, current) > 0 || latestCode > currentCode)
      OtaUpdateInfo(
        isUpdateAvailable = isNewer,
        currentVersion = current,
        latestVersion = latest,
        versionCode = latestCode,
        releaseNotes = json.optString("releaseNotes", "Không có ghi chú phát hành."),
        apkUrl = apkUrl,
        sizeBytes = json.optLong("sizeBytes", 0L),
        publishedAt = json.optString("publishedAt", ""),
      )
    } finally {
      conn.disconnect()
    }
  }

  suspend fun downloadApk(
    context: Context,
    apkUrl: String,
    version: String,
    onProgress: (OtaProgress) -> Unit,
  ): File = withContext(Dispatchers.IO) {
    val otaDir = File(context.cacheDir, "ota").apply { mkdirs() }
    val target = File(otaDir, "studyflow-$version.apk")
    val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      instanceFollowRedirects = true
      connectTimeout = 15_000
      readTimeout = 60_000
    }
    try {
      if (conn.responseCode !in 200..299) {
        throw IllegalStateException("Tải APK thất bại (HTTP ${conn.responseCode}).")
      }
      val total = conn.contentLengthLong.coerceAtLeast(0L)
      var downloaded = 0L
      conn.inputStream.use { input ->
        target.outputStream().use { output ->
          val buffer = ByteArray(16 * 1024)
          var read: Int
          while (input.read(buffer).also { read = it } != -1) {
            output.write(buffer, 0, read)
            downloaded += read
            val pct = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 100) else 0
            onProgress(OtaProgress(pct, downloaded, total))
          }
        }
      }
      target
    } finally {
      conn.disconnect()
    }
  }

  fun installApk(context: Context, apkFile: File): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
      val settingsIntent = Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(settingsIntent)
      return false
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
    val intent = Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, "application/vnd.android.package-archive")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    return true
  }
}
