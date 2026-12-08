package com.shixu.pickwords.data.update

import java.io.File

data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int
) : Comparable<SemanticVersion> {
    override fun compareTo(other: SemanticVersion): Int =
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    companion object {
        fun parse(raw: String): SemanticVersion? {
            val cleaned = raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .substringBefore("+")
            if (cleaned.isBlank()) return null
            val parts = cleaned.split(".")
            if (parts.size !in 1..3) return null
            val numbers = parts.map { it.toIntOrNull() ?: return null }
            return SemanticVersion(
                major = numbers.getOrElse(0) { 0 },
                minor = numbers.getOrElse(1) { 0 },
                patch = numbers.getOrElse(2) { 0 }
            )
        }
    }
}

data class UpdateRelease(
    val tagName: String,
    val version: SemanticVersion,
    val title: String,
    val notes: String,
    val publishedAt: String,
    val releaseUrl: String,
    val apkUrl: String?,
    val apkName: String?
) {
    val versionName: String get() = tagName.removePrefix("v").removePrefix("V")
}

sealed interface UpdateCheckResult {
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Available(val release: UpdateRelease) : UpdateCheckResult
    data class Failure(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val downloaded: Long, val total: Long) : UpdateDownloadState
    data object Verifying : UpdateDownloadState
    data class Ready(val file: File) : UpdateDownloadState
    data class Failed(val message: String) : UpdateDownloadState
}
