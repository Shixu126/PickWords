package com.shixu.pickwords.data.importer

enum class ImportFormat {
    CSV,
    JSON,
    TXT
}

enum class TxtDelimiter(val label: String) {
    EQUALS("等号 ="),
    PIPE("竖线 |"),
    TAB("制表符"),
    SPACES("连续空格")
}

data class ImportRow(
    val term: String,
    val meaning: String,
    val phonetic: String = "",
    val tags: String = "",
    val sourceLine: Int
)

data class ImportIssue(
    val line: Int,
    val reason: String,
    val raw: String = ""
)

data class ImportPreview(
    val fileName: String,
    val format: ImportFormat,
    val txtDelimiter: TxtDelimiter? = null,
    val validRows: List<ImportRow>,
    val duplicates: List<ImportIssue>,
    val errors: List<ImportIssue>,
    val totalRows: Int
)

sealed interface ImportParseResult {
    data class Ready(val preview: ImportPreview) : ImportParseResult
    data class NeedsTxtDelimiter(
        val fileName: String,
        val rawText: String,
        val detectedFormat: ImportFormat
    ) : ImportParseResult
    data class Failed(val message: String) : ImportParseResult
}

data class ImportResult(
    val bookId: Long,
    val bookName: String,
    val importedCount: Int,
    val skippedExisting: Int,
    val skippedFileDuplicates: Int,
    val errorRows: Int
)

data class NewWordRow(
    val term: String,
    val meaning: String,
    val phonetic: String = "",
    val tags: String = ""
)
