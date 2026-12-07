package com.shixu.pickwords.data.importer

import android.content.Context
import android.net.Uri
import com.shixu.pickwords.data.repository.WordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImportService(
    private val context: Context,
    private val wordRepository: WordRepository
) {

    suspend fun parseFile(uri: Uri): ImportParseResult = withContext(Dispatchers.IO) {
        try {
            val name = FileIo.displayName(context, uri)
            val mime = FileIo.mimeType(context, uri)
            val content = FileIo.readText(context, uri)
            val format = ImportParser.detectFormat(name, mime, content)
            ImportParser.parse(name, content, format)
        } catch (error: Exception) {
            ImportParseResult.Failed(error.message ?: "读取文件失败")
        }
    }

    suspend fun parseWithDelimiter(
        fileName: String,
        rawText: String,
        delimiter: TxtDelimiter
    ): ImportParseResult = withContext(Dispatchers.Default) {
        ImportParser.parse(fileName, rawText, ImportFormat.TXT, delimiter)
    }

    suspend fun import(
        preview: ImportPreview,
        targetBookId: Long?,
        newBookName: String,
        newBookDescription: String
    ): ImportResult {
        val base = wordRepository.importWords(
            targetBookId = targetBookId,
            newBookName = newBookName,
            newBookDescription = newBookDescription,
            rows = preview.validRows.map {
                NewWordRow(
                    term = it.term,
                    meaning = it.meaning,
                    phonetic = it.phonetic,
                    tags = it.tags
                )
            }
        )
        return base.copy(
            skippedFileDuplicates = preview.duplicates.size,
            errorRows = preview.errors.size
        )
    }
}
