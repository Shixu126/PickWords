package com.shixu.pickwords.data.importer

import java.util.Locale
import kotlin.math.max
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Offline parsers for the three supported word-book formats. Parsing is kept
 * independent from Android so it can be thoroughly unit tested.
 */
object ImportParser {

    private val headerTerms = setOf("term", "word", "单词", "英文", "词汇")
    private val headerMeanings = setOf("meaning", "释义", "中文", "翻译", "中文释义")
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    fun detectFormat(fileName: String, mimeType: String?, content: String): ImportFormat {
        val lower = fileName.lowercase(Locale.ROOT)
        when {
            lower.endsWith(".csv") -> return ImportFormat.CSV
            lower.endsWith(".json") -> return ImportFormat.JSON
            lower.endsWith(".txt") -> return ImportFormat.TXT
        }
        when (mimeType?.lowercase(Locale.ROOT)) {
            "text/csv", "text/comma-separated-values" -> return ImportFormat.CSV
            "application/json" -> return ImportFormat.JSON
        }
        val trimmed = content.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) return ImportFormat.JSON
        val sampleLines = trimmed.lineSequence().filter { it.isNotBlank() }.take(5).toList()
        if (sampleLines.isNotEmpty() &&
            sampleLines.all { it.contains(",") } &&
            sampleLines.none { it.contains("\t") || it.contains("|") || it.contains(" = ") }
        ) {
            return ImportFormat.CSV
        }
        return ImportFormat.TXT
    }

    fun parse(
        fileName: String,
        content: String,
        format: ImportFormat,
        txtDelimiter: TxtDelimiter? = null
    ): ImportParseResult {
        val clean = content.removePrefix("\uFEFF").replace("\u0000", "")
        if (clean.isBlank()) return ImportParseResult.Failed("文件内容为空")
        return when (format) {
            ImportFormat.CSV -> parseCsv(fileName, clean)
            ImportFormat.JSON -> parseJson(fileName, clean)
            ImportFormat.TXT -> parseTxt(fileName, clean, txtDelimiter)
        }
    }

    private fun parseCsv(fileName: String, text: String): ImportParseResult {
        val parsed = parseCsvRecords(text)
        return buildPreviewFromRows(
            fileName = fileName,
            format = ImportFormat.CSV,
            delimiter = null,
            rawRows = parsed.records,
            initialErrors = parsed.errors
        )
    }

    private data class CsvRecord(val fields: List<String>, val line: Int, val raw: String)

    private data class CsvResult(
        val records: List<CsvRecord>,
        val errors: List<ImportIssue>
    )

    /**
     * State-machine CSV parser. It handles quoted fields, escaped quotes,
     * embedded commas/newlines, CRLF, and UTF-8 BOM. It intentionally reports
     * malformed input rather than silently importing a split-on-comma guess.
     */
    private fun parseCsvRecords(text: String): CsvResult {
        val records = mutableListOf<CsvRecord>()
        val errors = mutableListOf<ImportIssue>()
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        val raw = StringBuilder()
        var inQuotes = false
        var line = 1
        var rowStartLine = 1
        var hadQuotes = false
        var malformed = false
        var i = 0

        fun finishField() {
            fields += field.toString()
            field.clear()
            hadQuotes = false
        }

        fun finishRow() {
            if (inQuotes) return
            finishField()
            val nonBlank = fields.any { it.isNotBlank() }
            if (nonBlank) {
                if (malformed) {
                    errors += ImportIssue(
                        line = rowStartLine,
                        reason = "引号格式不正确",
                        raw = raw.toString().trim().take(240)
                    )
                } else {
                    records += CsvRecord(fields.toList(), rowStartLine, raw.toString().trim().take(240))
                }
            }
            fields.clear()
            field.clear()
            raw.clear()
            malformed = false
            hadQuotes = false
            rowStartLine = line + 1
        }

        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                when (c) {
                    '"' -> {
                        if (i + 1 < text.length && text[i + 1] == '"') {
                            field.append('"')
                            raw.append("\"\"")
                            i += 2
                        } else {
                            inQuotes = false
                            raw.append('"')
                            i++
                        }
                    }
                    '\r' -> {
                        if (i + 1 < text.length && text[i + 1] == '\n') i++
                        field.append('\n')
                        raw.append('\n')
                        line++
                        i++
                    }
                    '\n' -> {
                        field.append('\n')
                        raw.append('\n')
                        line++
                        i++
                    }
                    else -> {
                        field.append(c)
                        raw.append(c)
                        i++
                    }
                }
            } else {
                when (c) {
                    '"' -> {
                        if (field.isEmpty() && !hadQuotes) {
                            inQuotes = true
                            hadQuotes = true
                            raw.append('"')
                        } else {
                            malformed = true
                            field.append('"')
                            raw.append('"')
                        }
                        i++
                    }
                    ',' -> {
                        finishField()
                        raw.append(',')
                        i++
                    }
                    '\r', '\n' -> {
                        if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                        finishRow()
                        line++
                        i++
                    }
                    else -> {
                        field.append(c)
                        raw.append(c)
                        i++
                    }
                }
            }
        }

        if (inQuotes) {
            errors += ImportIssue(
                line = rowStartLine,
                reason = "引号未闭合",
                raw = raw.toString().trim().take(240)
            )
        } else {
            finishField()
            if (fields.any { it.isNotBlank() }) {
                if (malformed) {
                    errors += ImportIssue(
                        line = rowStartLine,
                        reason = "引号格式不正确",
                        raw = raw.toString().trim().take(240)
                    )
                } else {
                    records += CsvRecord(fields.toList(), rowStartLine, raw.toString().trim().take(240))
                }
            }
        }
        return CsvResult(records, errors)
    }

    private fun parseJson(fileName: String, text: String): ImportParseResult {
        val root = try {
            json.parseToJsonElement(text)
        } catch (error: Exception) {
            return ImportParseResult.Failed("JSON 解析失败：${error.message ?: "格式不正确"}")
        }
        if (root !is JsonArray) {
            return ImportParseResult.Failed("JSON 根节点必须是对象数组")
        }
        val rows = mutableListOf<ImportRow>()
        val errors = mutableListOf<ImportIssue>()
        root.forEachIndexed { index, element ->
            if (element !is JsonObject) {
                errors += ImportIssue(index + 1, "第 ${index + 1} 个元素不是对象", element.toString().take(240))
                return@forEachIndexed
            }
            val raw = element.toString().take(240)
            // Accept the common dictionary aliases in addition to PickWords'
            // own format. This keeps real-world exports like word/pos/frq
            // dictionaries importable without a manual conversion step.
            val term = firstStringField(
                element,
                "term", "word", "english", "en", "单词", "英文", "词汇"
            )
            val meaning = firstStringField(
                element,
                "meaning", "meaning_simple", "translation", "chinese",
                "释义", "中文", "中文释义", "翻译"
            )
            var issue: String? = null
            var phonetic = ""
            var tags = ""
            when {
                term.isNullOrBlank() -> issue = "缺少单词（term/word）"
                meaning.isNullOrBlank() -> issue = "缺少释义（meaning）"
            }
            val rawTags = element["tags"] ?: element["tag"]
            if (issue == null && rawTags != null) {
                when (rawTags) {
                    is JsonPrimitive -> {
                        if (!rawTags.isString) issue = "tags 必须是字符串或字符串数组"
                        else tags = rawTags.content
                    }
                    is JsonArray -> {
                        val parts = rawTags.map { it as? JsonPrimitive }
                        if (parts.any { it == null || !it.isString }) {
                            issue = "tags 数组只能包含字符串"
                        } else {
                            tags = parts.joinToString(",") { it!!.content }
                        }
                    }
                    else -> issue = "tags 必须是字符串或字符串数组"
                }
            }
            if (issue == null && tags.isBlank()) {
                // pos is useful metadata in dictionary exports; show it as the
                // word's tag instead of treating the object as malformed.
                tags = firstStringField(element, "pos", "part_of_speech", "词性").orEmpty()
            }
            val rawPhonetic = element["phonetic"] ?: element["ipa"]
                ?: element["pronunciation"] ?: element["音标"]
            if (issue == null && rawPhonetic != null) {
                if (rawPhonetic !is JsonPrimitive || !rawPhonetic.isString) {
                    issue = "phonetic 必须是字符串"
                } else {
                    phonetic = rawPhonetic.content
                }
            }
            if (issue != null) {
                errors += ImportIssue(index + 1, issue, raw)
            } else {
                rows += ImportRow(
                    term = term.orEmpty(),
                    meaning = meaning.orEmpty(),
                    phonetic = phonetic,
                    tags = tags,
                    sourceLine = index + 1
                )
            }
        }
        return buildPreviewFromRows(
            fileName = fileName,
            format = ImportFormat.JSON,
            delimiter = null,
            rawRows = rows.map { CsvRecord(listOf(it.term, it.meaning, it.phonetic, it.tags), it.sourceLine, "") },
            initialErrors = errors
        )
    }

    private fun parseTxt(
        fileName: String,
        text: String,
        delimiter: TxtDelimiter?
    ): ImportParseResult {
        val numbered = text.lines()
            .mapIndexedNotNull { index, line -> if (line.isBlank()) null else line to (index + 1) }
        if (numbered.isEmpty()) return ImportParseResult.Failed("文件内容为空")
        val chosen = delimiter ?: detectTxtDelimiter(numbered.map { it.first })
            ?: return ImportParseResult.NeedsTxtDelimiter(fileName, text, ImportFormat.TXT)

        val records = mutableListOf<CsvRecord>()
        val errors = mutableListOf<ImportIssue>()
        numbered.forEach { (line, number) ->
            val split = splitTxtLine(line, chosen)
            if (split == null || split.first.isBlank() || split.second.isBlank()) {
                errors += ImportIssue(number, "无法按「${chosen.label}」拆出单词和释义", line.take(240))
            } else {
                records += CsvRecord(
                    fields = listOf(split.first, split.second),
                    line = number,
                    raw = line.take(240)
                )
            }
        }
        return buildPreviewFromRows(
            fileName = fileName,
            format = ImportFormat.TXT,
            delimiter = chosen,
            rawRows = records,
            initialErrors = errors
        )
    }

    private fun detectTxtDelimiter(lines: List<String>): TxtDelimiter? {
        if (lines.isEmpty()) return null
        val candidates = listOf(
            TxtDelimiter.TAB to lines.count { splitTxtLine(it, TxtDelimiter.TAB) != null },
            TxtDelimiter.EQUALS to lines.count { splitTxtLine(it, TxtDelimiter.EQUALS) != null },
            TxtDelimiter.PIPE to lines.count { splitTxtLine(it, TxtDelimiter.PIPE) != null },
            TxtDelimiter.SPACES to lines.count { splitTxtLine(it, TxtDelimiter.SPACES) != null }
        )
        val best = candidates.maxByOrNull { it.second } ?: return null
        if (best.second <= 0) return null
        val threshold = max(1, (lines.size * 0.5).toInt())
        return if (best.second >= threshold) best.first else null
    }

    private fun splitTxtLine(line: String, delimiter: TxtDelimiter): Pair<String, String>? {
        val index = when (delimiter) {
            TxtDelimiter.TAB -> line.indexOf('\t')
            TxtDelimiter.EQUALS -> line.indexOf('=')
            TxtDelimiter.PIPE -> line.indexOf('|')
            TxtDelimiter.SPACES -> Regex("\\s{2,}").find(line)?.range?.first ?: -1
        }
        if (index < 0) return null
        val separatorEnd = when (delimiter) {
            TxtDelimiter.SPACES -> {
                val match = Regex("\\s{2,}").find(line) ?: return null
                match.range.last + 1
            }
            else -> index + 1
        }
        val left = line.substring(0, index).trim()
        val right = line.substring(separatorEnd).trim()
        return if (left.isBlank() || right.isBlank()) null else left to right
    }

    private fun buildPreviewFromRows(
        fileName: String,
        format: ImportFormat,
        delimiter: TxtDelimiter?,
        rawRows: List<CsvRecord>,
        initialErrors: List<ImportIssue>
    ): ImportParseResult {
        val validRows = mutableListOf<ImportRow>()
        val duplicates = mutableListOf<ImportIssue>()
        val errors = initialErrors.toMutableList()
        val seen = mutableMapOf<String, Int>()
        var headerSkipped = false
        var dataRows = 0

        rawRows.forEach { record ->
            val fields = record.fields
            val term = fields.getOrNull(0)?.trim().orEmpty()
            val meaning = fields.getOrNull(1)?.trim().orEmpty()
            if (!headerSkipped && dataRows == 0 && isHeader(term, meaning)) {
                headerSkipped = true
                return@forEach
            }
            dataRows++
            if (term.isBlank() || meaning.isBlank()) {
                errors += ImportIssue(record.line, "单词和释义不能为空", record.raw)
                return@forEach
            }
            if (fields.size > 4) {
                errors += ImportIssue(record.line, "字段过多（最多 4 列）", record.raw)
                return@forEach
            }
            val phonetic = fields.getOrNull(2)?.trim().orEmpty()
            val tags = fields.getOrNull(3)?.trim().orEmpty()
            val key = dedupeKey(term, meaning)
            val previousLine = seen[key]
            if (previousLine != null) {
                val unit = if (format == ImportFormat.JSON) "项" else "行"
                duplicates += ImportIssue(record.line, "与第 ${previousLine} ${unit}重复", record.raw)
                return@forEach
            }
            seen[key] = record.line
            validRows += ImportRow(
                term = term,
                meaning = meaning,
                phonetic = phonetic,
                tags = tags,
                sourceLine = record.line
            )
        }

        // Every non-header row is classified exactly once as valid, duplicate
        // or error. Never add the initial error count on top of raw rows again:
        // that made a 2820-row JSON report 5640 rows and inflated CSV/TXT
        // previews with every invalid line counted twice.
        val totalRows = validRows.size + duplicates.size + errors.size
        return ImportParseResult.Ready(
            ImportPreview(
                fileName = fileName,
                format = format,
                txtDelimiter = delimiter,
                validRows = validRows,
                duplicates = duplicates,
                errors = errors,
                totalRows = totalRows
            )
        )
    }

    private fun isHeader(term: String, meaning: String): Boolean =
        term.lowercase(Locale.ROOT) in headerTerms &&
            meaning.lowercase(Locale.ROOT) in headerMeanings

    private fun dedupeKey(term: String, meaning: String): String =
        term.trim() + "\u0000" + meaning.trim()

    private fun firstStringField(obj: JsonObject, vararg keys: String): String? {
        for (key in keys) {
            val value = obj[key] ?: continue
            val primitive = value as? JsonPrimitive ?: continue
            if (primitive.isString) {
                val content = primitive.content
                if (content.isNotBlank()) return content
            }
        }
        return null
    }

}