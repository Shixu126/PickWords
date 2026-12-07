package com.shixu.pickwords.data.backup

import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.ColorStyle
import com.shixu.pickwords.model.ThemeMode
import com.shixu.pickwords.model.WordStatus

object BackupValidator {

    fun validate(backup: FullBackup): List<String> {
        val errors = mutableListOf<String>()
        if (backup.format != BACKUP_FORMAT) {
            errors += "不是拾词备份文件"
        }
        if (backup.dataVersion != BACKUP_DATA_VERSION) {
            errors += "备份数据版本不受支持（${backup.dataVersion}）"
        }
        val bookIds = backup.books.map { it.id }.toSet()
        if (bookIds.size != backup.books.size) errors += "词书 ID 重复"
        if (backup.books.any { it.id <= 0L || it.name.isBlank() }) errors += "存在无效词书"

        val wordIds = backup.words.map { it.id }.toSet()
        if (wordIds.size != backup.words.size) errors += "单词 ID 重复"
        val wordBookById = backup.words.associate { it.id to it.bookId }
        val seenWords = mutableSetOf<String>()
        backup.words.forEach { word ->
            if (word.id <= 0L || word.bookId <= 0L) errors += "单词 ${word.term} 的 ID 无效"
            if (word.term.isBlank() || word.meaning.isBlank()) {
                errors += "存在缺少单词或释义的记录"
            }
            if (word.bookId !in bookIds) errors += "单词 ${word.term} 所属词书不存在"
            if (runCatching { WordStatus.valueOf(word.status) }.isFailure) {
                errors += "单词 ${word.term} 的状态无效"
            }
            val key = "${word.bookId}\u0000${word.term}\u0000${word.meaning}"
            if (!seenWords.add(key)) errors += "词书内存在重复单词：${word.term}"
            if (word.errorCount < 0 || word.reviewCount < 0 || word.correctCount < 0 || word.correctStreak < 0) {
                errors += "单词 ${word.term} 的学习计数无效"
            }
        }

        if (backup.favoriteWordIds.size != backup.favoriteWordIds.toSet().size) {
            errors += "重点词书 ID 重复"
        }
        if (backup.favoriteWordIds.any { it !in wordIds }) {
            errors += "重点词书包含不存在的单词"
        }

        val recordIds = backup.answerRecords.map { it.id }.toSet()
        if (recordIds.size != backup.answerRecords.size) errors += "答题记录 ID 重复"
        backup.answerRecords.forEach { record ->
            if (record.id <= 0L) errors += "存在无效答题记录 ID"
            val expectedBook = wordBookById[record.wordId]
            if (expectedBook == null) {
                errors += "答题记录对应的单词不存在"
            } else if (expectedBook != record.bookId) {
                errors += "答题记录的词书与单词不一致"
            }
            if (runCatching { AnswerMode.valueOf(record.mode) }.isFailure) {
                errors += "答题模式无效"
            }
            if (runCatching { WordStatus.valueOf(record.statusBefore) }.isFailure) {
                errors += "答题前状态无效"
            }
            if (record.answeredAt <= 0L) errors += "答题时间无效"
        }

        val settings = backup.settings
        if (settings.dailyNewLimit !in 0..500) errors += "每日新词上限超出范围"
        if (settings.dailyReviewLimit !in 0..500) errors += "每日复习上限超出范围"
        if (settings.optionCount !in 3..4) errors += "选项数量无效"
        if (ThemeMode.entries.none { it.name == settings.themeMode }) errors += "主题设置无效"
        if (ColorStyle.entries.none { it.name == settings.colorStyle }) errors += "取色方案无效"
        backup.profile?.let { profile ->
            if (profile.nickname.isBlank() || profile.nickname.length > 12) {
                errors += "昵称无效"
            }
            profile.avatarBase64?.let { encoded ->
                val bytes = runCatching { java.util.Base64.getDecoder().decode(encoded) }.getOrNull()
                if (bytes == null) errors += "头像数据格式无效"
                else if (bytes.size > 2 * 1024 * 1024) errors += "头像数据过大"
            }
        }
        return errors.distinct()
    }
}