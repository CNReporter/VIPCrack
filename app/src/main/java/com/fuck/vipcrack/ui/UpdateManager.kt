package com.fuck.vipcrack.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** 一次可用的更新：版本号（不带 v）、更新日志、APK 下载地址。 */
data class UpdateInfo(
    val version: String,
    val notes: String,
    val downloadUrl: String
)

/**
 * 在线更新：匿名请求 GitHub 公开仓库的 latest release，下载 APK 到应用缓存目录，
 * 并通过 FileProvider 交给系统安装器。不包含任何 token / PAT。
 */
object UpdateManager {

    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/CNReporter/VIPCrack/releases/latest"
    private const val MAX_NOTES_LENGTH = 600
    private const val UPDATE_DIR = "update"
    private const val APK_NAME = "VIPCrack-update.apk"

    suspend fun fetchLatest(): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val connection = openFollowing(LATEST_RELEASE_URL, "application/vnd.github+json")
            try {
                val code = connection.responseCode
                if (code !in 200..299) error("HTTP $code")
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val version = json.optString("tag_name").trim().removePrefix("v")
                if (version.isEmpty()) error("missing tag_name")
                val notes = shortenNotes(json.optString("body"))
                val assets = json.optJSONArray("assets")
                var url: String? = null
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name")
                        if (name.startsWith("VIPCrack-") && name.endsWith(".apk")) {
                            url = asset.optString("browser_download_url")
                            break
                        }
                    }
                }
                if (url.isNullOrBlank()) error("release has no APK asset")
                UpdateInfo(version = version, notes = notes, downloadUrl = url)
            } finally {
                connection.disconnect()
            }
        }
    }

    /** 比较语义化版本号（major.minor.patch），忽略预发布后缀。 */
    fun isNewer(latest: String, current: String): Boolean {
        val a = parseVersion(latest)
        val b = parseVersion(current)
        val count = maxOf(a.size, b.size)
        for (i in 0 until count) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    fun shortenNotes(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return "暂无更新说明"
        return if (text.length <= MAX_NOTES_LENGTH) text else text.take(MAX_NOTES_LENGTH) + "…"
    }

    /**
     * 下载到 cacheDir/update/。进度与成功回调都在主线程执行；
     * 离开页面取消协程时抛出 CancellationException，临时文件留待下次下载前清理。
     */
    suspend fun download(
        context: Context,
        url: String,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, UPDATE_DIR)
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
        dir.mkdirs()
        val target = File(dir, APK_NAME)
        val temp = File(dir, "$APK_NAME.part")
        val connection = openFollowing(url, "application/octet-stream")
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("HTTP $code")
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    var lastPercent = -1
                    while (true) {
                        ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        if (total > 0) {
                            val percent = ((done * 100) / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent) {
                                lastPercent = percent
                                withContext(Dispatchers.Main) { onProgress(percent) }
                            }
                        }
                    }
                }
            }
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            target
        } finally {
            connection.disconnect()
        }
    }

    fun canInstall(context: Context): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun permissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(
            context,
            context.packageName + ".fileprovider",
            apk
        )
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    private fun parseVersion(value: String): List<Int> =
        value.trim().removePrefix("v").substringBefore('-').split('.').map { part ->
            part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
        }

    private fun openFollowing(url: String, accept: String): HttpURLConnection {
        var current = URL(url)
        var redirects = 0
        while (true) {
            val connection = current.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "VIPCrack")
            connection.setRequestProperty("Accept", accept)
            val code = connection.responseCode
            if (code in 301..308 && redirects < 5) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) error("redirect without location")
                current = URL(location)
                redirects++
                continue
            }
            if (code in 301..308) {
                connection.disconnect()
                error("too many redirects")
            }
            return connection
        }
    }
}
