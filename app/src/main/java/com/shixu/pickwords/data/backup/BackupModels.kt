package com.shixu.pickwords.data.backup

import com.shixu.pickwords.data.local.AnswerRecordEntity
import com.shixu.pickwords.data.local.WordBookEntity
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.model.AppSettings
import kotlinx.serialization.Serializable

const val BACKUP_FORMAT = "pickwords-backup"
const val BOOK_EXPORT_FORMAT = "pickwords-book-export"
const val BACKUP_DATA_VERSION = 1

@Serializable
data class BackupSettings(
    val dailyNewLimit: Int = 20,
    val dailyReviewLimit: Int = 20,
    val optionCount: Int = 4,
    val themeMode: String = "SYSTEM",
    val dynamicColor: Boolean = true,
    val colorStyle: String = "FOREST",
    val currentBookId: Long? = null
) {
    fun toAppSettings(): AppSettings = AppSettings(
        dailyNewLimit = dailyNewLimit.coerceIn(0, 500),
        dailyReviewLimit = dailyReviewLimit.coerceIn(0, 500),
        optionCount = optionCount.coerceIn(3, 4),
        themeMode = com.shixu.pickwords.model.ThemeMode.entries
            .firstOrNull { it.name == themeMode } ?: com.shixu.pickwords.model.ThemeMode.SYSTEM,
        dynamicColor = dynamicColor,
        colorStyle = com.shixu.pickwords.model.ColorStyle.entries
            .firstOrNull { it.name == colorStyle } ?: com.shixu.pickwords.model.ColorStyle.FOREST,
        currentBookId = currentBookId
    )
}

@Serializable
data class BackupProfile(
    val nickname: String = "拾词者",
    val avatarBase64: String? = null,
    val avatarColor: Long? = null
)

@Serializable
data class BackupBook(
    val id: Long,
    val name: String,
    val description: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupWord(
    val id: Long,
    val bookId: Long,
    val term: String,
    val meaning: String,
    val phonetic: String = "",
    val tags: String = "",
    val status: String = "NEW",
    val errorCount: Int = 0,
    val reviewCount: Int = 0,
    val correctCount: Int = 0,
    val correctStreak: Int = 0,
    val nextReviewAt: Long? = null,
    val lastReviewedAt: Long? = null,
    val firstLearnedAt: Long? = null,
    val createdAt: Long
)

@Serializable
data class BackupAnswerRecord(
    val id: Long,
    val wordId: Long,
    val bookId: Long,
    val isCorrect: Boolean,
    val answeredAt: Long,
    val mode: String,
    val statusBefore: String = "NEW"
)

@Serializable
data class FullBackup(
    val format: String = BACKUP_FORMAT,
    val dataVersion: Int = BACKUP_DATA_VERSION,
    val exportedAt: Long,
    val appVersion: String,
    val settings: BackupSettings,
    val profile: BackupProfile? = null,
    val books: List<BackupBook>,
    val words: List<BackupWord>,
    val answerRecords: List<BackupAnswerRecord>,
    val favoriteWordIds: List<Long> = emptyList()
)

@Serializable
data class BookExportFile(
    val format: String = BOOK_EXPORT_FORMAT,
    val dataVersion: Int = BACKUP_DATA_VERSION,
    val exportedAt: Long,
    val appVersion: String,
    val books: List<BackupBook>,
    val words: List<BackupWord>
)

fun WordBookEntity.toBackupBook(): BackupBook = BackupBook(
    id = id,
    name = name,
    description = description,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun WordEntity.toBackupWord(): BackupWord = BackupWord(
    id = id,
    bookId = bookId,
    term = term,
    meaning = meaning,
    phonetic = phonetic,
    tags = tags,
    status = status.name,
    errorCount = errorCount,
    reviewCount = reviewCount,
    correctCount = correctCount,
    correctStreak = correctStreak,
    nextReviewAt = nextReviewAt,
    lastReviewedAt = lastReviewedAt,
    firstLearnedAt = firstLearnedAt,
    createdAt = createdAt
)

fun AnswerRecordEntity.toBackupRecord(): BackupAnswerRecord = BackupAnswerRecord(
    id = id,
    wordId = wordId,
    bookId = bookId,
    isCorrect = isCorrect,
    answeredAt = answeredAt,
    mode = mode.name,
    statusBefore = statusBefore.name
)

fun AppSettings.toBackupSettings(): BackupSettings = BackupSettings(
    dailyNewLimit = dailyNewLimit,
    dailyReviewLimit = dailyReviewLimit,
    optionCount = optionCount,
    themeMode = themeMode.name,
    dynamicColor = dynamicColor,
    colorStyle = colorStyle.name,
    currentBookId = currentBookId
)