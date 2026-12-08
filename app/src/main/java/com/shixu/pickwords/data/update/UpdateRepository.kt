package com.shixu.pickwords.data.update

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal object UpdateResponseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parse(body: String): UpdateRelease? {
        val dto = runCatching { json.decodeFromString<GitHubReleaseDto>(body) }.getOrNull()
            ?: return null
        if (dto.draft || dto.prerelease) return null
        val version = SemanticVersion.parse(dto.tagName) ?: return null
        val apkAssets = dto.assets.filter {
            it.name.endsWith(".apk", ignoreCase = true) && it.browserDownloadUrl.isNotBlank()
        }
        val apk = apkAssets.firstOrNull { it.name.contains("arm64", ignoreCase = true) }
            ?: apkAssets.firstOrNull()
        return UpdateRelease(
            tagName = dto.tagName,
            version = version,
            title = dto.name?.takeIf { it.isNotBlank() } ?: dto.tagName,
            notes = dto.body.orEmpty().trim().take(6000),
            publishedAt = dto.publishedAt.orEmpty(),
            releaseUrl = dto.htmlUrl.orEmpty(),
            apkUrl = apk?.browserDownloadUrl,
            apkName = apk?.name
        )
    }

    @Serializable
    private data class GitHubReleaseDto(
        @SerialName("tag_name") val tagName: String,
        val name: String? = null,
        val body: String? = null,
        @SerialName("published_at") val publishedAt: String? = null,
        @SerialName("html_url") val htmlUrl: String? = null,
        val assets: List<GitHubAssetDto> = emptyList(),
        val draft: Boolean = false,
        val prerelease: Boolean = false
    )

    @Serializable
    private data class GitHubAssetDto(
        val name: String,
        @SerialName("browser_download_url") val browserDownloadUrl: String,
        val size: Long = 0
    )
}

class UpdateRepository {
    suspend fun check(currentVersion: String): UpdateCheckResult = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val conn = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "PickWords/" + currentVersion + " (Android)")
            }
            connection = conn
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code == 404) {
                return@withContext UpdateCheckResult.Failure("GitHub 上还没有发布版本")
            }
            if (code == 403 || code == 429) {
                return@withContext UpdateCheckResult.Failure("GitHub 暂时限制了请求，请稍后再试")
            }
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Failure("检查更新失败（HTTP " + code + "）")
            }
            val release = UpdateResponseParser.parse(body)
                ?: return@withContext UpdateCheckResult.Failure("无法解析 GitHub 更新信息")
            val current = SemanticVersion.parse(currentVersion)
                ?: return@withContext UpdateCheckResult.Failure("当前版本号无法识别")
            if (release.version > current) {
                UpdateCheckResult.Available(release)
            } else {
                UpdateCheckResult.UpToDate(currentVersion)
            }
        } catch (error: IOException) {
            UpdateCheckResult.Failure("无法连接 GitHub，请检查网络后重试")
        } catch (error: Exception) {
            UpdateCheckResult.Failure("检查更新失败，请稍后重试")
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        private const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/Shixu126/PickWords/releases/latest"
    }
}