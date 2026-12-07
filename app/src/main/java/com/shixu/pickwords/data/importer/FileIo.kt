package com.shixu.pickwords.data.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FileIo {
    private const val MAX_CHARS = 12_000_000
    private const val MAX_BYTES = 20L * 1024L * 1024L

    fun displayName(context: Context, uri: Uri): String {
        var name: String? = null
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) name = cursor.getString(index)
                }
            }
        return name?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "未命名文件"
    }

    private fun sizeOf(context: Context, uri: Uri): Long? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (index >= 0 && !cursor.isNull(index)) return cursor.getLong(index)
                }
            }
        return null
    }

    fun mimeType(context: Context, uri: Uri): String? = context.contentResolver.getType(uri)

    suspend fun readText(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        sizeOf(context, uri)?.let { size ->
            if (size > MAX_BYTES) throw IllegalArgumentException("文件过大（最大 20 MB）")
        }
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.bufferedReader(Charsets.UTF_8).use { reader ->
                val builder = StringBuilder()
                val buffer = CharArray(8192)
                while (true) {
                    val read = reader.read(buffer)
                    if (read < 0) break
                    builder.append(buffer, 0, read)
                    if (builder.length > MAX_CHARS) {
                        throw IllegalArgumentException("文件过大（最大 20 MB）")
                    }
                }
                builder.toString()
            }
        } ?: throw IllegalArgumentException("无法读取所选文件")
    }

    suspend fun writeText(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
            output.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
        } ?: throw IllegalArgumentException("无法写入所选文件")
    }
}
