package com.shixu.pickwords.data.update

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.shixu.pickwords.BuildConfig
import java.io.File
import java.security.MessageDigest

object ApkVerifier {
    fun verify(context: Context, file: File): String? {
        val packageManager = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive = runCatching {
            packageManager.getPackageArchiveInfo(file.absolutePath, flags)
        }.getOrNull() ?: return "无法读取下载的安装包"
        if (archive.packageName != context.packageName) {
            return "安装包不是拾词，已取消安装"
        }
        val archiveVersion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        if (archiveVersion <= BuildConfig.VERSION_CODE.toLong()) {
            return "安装包版本不高于当前版本"
        }
        val current = runCatching {
            packageManager.getPackageInfo(context.packageName, flags)
        }.getOrNull() ?: return "无法读取当前应用签名"
        val archiveSigners = signatureHashes(archive)
        val currentSigners = signatureHashes(current)
        if (archiveSigners.isEmpty() || currentSigners.isEmpty() || archiveSigners != currentSigners) {
            return "安装包签名与当前拾词不一致，已取消安装"
        }
        return null
    }

    private fun signatureHashes(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = info.signingInfo ?: return emptySet()
            signing.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            info.signatures
        }
        return signatures.orEmpty().map { signature ->
            MessageDigest.getInstance("SHA-256")
                .digest(signature.toByteArray())
                .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
        }.toSet()
    }
}