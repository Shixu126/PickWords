package com.shixu.pickwords.data.update

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ApkDownloader {
    suspend fun download(
        url: String,
        destination: File,
        onProgress: (downloaded: Long, total: Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        var currentUrl = URL(url)
        var connection: HttpURLConnection? = null
        try {
            repeat(6) {
                if (currentUrl.protocol != "https") {
                    throw IOException("更新地址不是 HTTPS")
                }
                val conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = false
                    setRequestProperty("Accept", "application/octet-stream")
                    setRequestProperty("User-Agent", "PickWords-Android-Updater")
                }
                connection = conn
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IOException("下载重定向地址缺失")
                    currentUrl = URL(currentUrl, location)
                    conn.disconnect()
                    connection = null
                    return@repeat
                }
                if (code != 200) throw IOException("下载失败（HTTP " + code + "）")
                destination.parentFile?.mkdirs()
                val total = conn.contentLengthLong
                var downloaded = 0L
                conn.inputStream.use { input ->
                    FileOutputStream(destination).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, total)
                        }
                    }
                }
                conn.disconnect()
                connection = null
                if (destination.length() <= 0L) throw IOException("下载的 APK 为空")
                return@withContext destination
            }
            throw IOException("下载重定向次数过多")
        } catch (error: Exception) {
            connection?.disconnect()
            if (destination.exists()) destination.delete()
            throw error
        }
    }
}