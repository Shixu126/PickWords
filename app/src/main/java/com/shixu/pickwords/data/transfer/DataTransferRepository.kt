package com.shixu.pickwords.data.transfer

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.shixu.pickwords.BuildConfig
import com.shixu.pickwords.data.SettingsRepository
import com.shixu.pickwords.data.backup.BACKUP_DATA_VERSION
import com.shixu.pickwords.data.backup.BackupAnswerRecord
import com.shixu.pickwords.data.backup.BackupBook
import com.shixu.pickwords.data.backup.BackupCodec
import com.shixu.pickwords.data.backup.BackupSettings
import com.shixu.pickwords.data.backup.BackupValidator
import com.shixu.pickwords.data.backup.BackupWord
import com.shixu.pickwords.data.backup.BookExportFile
import com.shixu.pickwords.data.backup.FullBackup
import com.shixu.pickwords.data.backup.toBackupBook
import com.shixu.pickwords.data.backup.toBackupRecord
import com.shixu.pickwords.data.backup.toBackupSettings
import com.shixu.pickwords.data.backup.toBackupWord
import com.shixu.pickwords.data.importer.FileIo
import com.shixu.pickwords.data.local.AnswerRecordEntity
import com.shixu.pickwords.data.local.FavoriteWordEntity
import com.shixu.pickwords.data.local.PickWordsDatabase
import com.shixu.pickwords.data.local.WordBookEntity
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.data.profile.ProfileRepository
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.WordStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RestoreSummary(
    val books: Int,
    val words: Int,
    val records: Int
)

class BackupFormatException(message: String) : IllegalArgumentException(message)

class DataTransferRepository(
    private val context: Context,
    private val database: PickWordsDatabase,
    private val settingsRepository: SettingsRepository,
    private val profileRepository: ProfileRepository
) {
    private val bookDao = database.wordBookDao()
    private val wordDao = database.wordDao()
    private val answerDao = database.answerRecordDao()
    private val dailyStatDao = database.dailyStatDao()
    private val favoriteDao = database.favoriteWordDao()

    suspend fun buildFullBackupJson(): String = withContext(Dispatchers.IO) {
        val settings = settingsRepository.snapshot()
        val profile = profileRepository.backupProfile()
        val books = bookDao.getAllBooks()
        val words = wordDao.getAllWordsForBackup()
        val records = answerDao.getAllRecordsForBackup()
        val backup = FullBackup(
            exportedAt = System.currentTimeMillis(),
            appVersion = BuildConfig.VERSION_NAME,
            settings = settings.toBackupSettings(),
            profile = profile,
            books = books.map { it.toBackupBook() },
            words = words.map { it.toBackupWord() },
            answerRecords = records.map { it.toBackupRecord() },
            favoriteWordIds = favoriteDao.getFavoriteWords().map { it.id }
        )
        BackupCodec.encodeFull(backup)
    }

    suspend fun buildAllBooksJson(): String = withContext(Dispatchers.IO) {
        val books = bookDao.getAllBooks()
        val words = wordDao.getAllWordsForBackup()
        BackupCodec.encodeBooks(
            BookExportFile(
                exportedAt = System.currentTimeMillis(),
                appVersion = BuildConfig.VERSION_NAME,
                books = books.map { it.toBackupBook() },
                words = words.map { it.toBackupWord() }
            )
        )
    }

    suspend fun buildSingleBookJson(bookId: Long): String = withContext(Dispatchers.IO) {
        val book = bookDao.getBook(bookId) ?: throw IllegalArgumentException("词书不存在")
        val words = wordDao.getAllWordsInBook(bookId)
        BackupCodec.encodeBooks(
            BookExportFile(
                exportedAt = System.currentTimeMillis(),
                appVersion = BuildConfig.VERSION_NAME,
                books = listOf(book.toBackupBook()),
                words = words.map { it.toBackupWord() }
            )
        )
    }

    suspend fun writeExport(uri: Uri, content: String) {
        FileIo.writeText(context, uri, content)
    }

    suspend fun exportFullBackup(uri: Uri) {
        writeExport(uri, buildFullBackupJson())
    }

    suspend fun restoreFullBackup(uri: Uri): RestoreSummary = withContext(Dispatchers.IO) {
        val raw = try {
            FileIo.readText(context, uri)
        } catch (error: Exception) {
            throw BackupFormatException("读取备份失败：${error.message ?: "未知错误"}")
        }
        val backup = try {
            BackupCodec.decodeFull(raw)
        } catch (error: Exception) {
            throw BackupFormatException("备份格式不正确")
        }
        val errors = BackupValidator.validate(backup)
        if (errors.isNotEmpty()) {
            throw BackupFormatException(errors.take(3).joinToString("；"))
        }
        backup.profile?.let { profile ->
            try {
                profileRepository.validateBackupProfile(profile)
            } catch (error: Exception) {
                throw BackupFormatException("备份中的个人资料无效：${error.message ?: "未知错误"}")
            }
        }

        val books = backup.books.map { it.toEntity() }
        val words = backup.words.map { it.toEntity() }
        val records = backup.answerRecords.map { it.toEntity() }
        val now = System.currentTimeMillis()
        val favorites = backup.favoriteWordIds.map { wordId ->
            FavoriteWordEntity(wordId = wordId, addedAt = now)
        }

        // All validation happens before any destructive write. The transaction
        // guarantees rollback if an insert unexpectedly fails.
        try {
            database.withTransaction {
                answerDao.deleteAllRecords()
                dailyStatDao.deleteAll()
                favoriteDao.deleteAll()
                wordDao.deleteAllWords()
                bookDao.deleteAllBooks()
                if (books.isNotEmpty()) bookDao.insertBooks(books)
                if (words.isNotEmpty()) wordDao.insertWords(words)
                if (records.isNotEmpty()) answerDao.insertRecords(records)
                favorites.forEach { favoriteDao.insert(it) }
            }
        } catch (error: Exception) {
            throw BackupFormatException("恢复失败，原有数据未被替换")
        }

        val selectedBook = backup.settings.currentBookId?.takeIf { id -> books.any { it.id == id } }
            ?: books.firstOrNull()?.id
        val restoredSettings = backup.settings.toAppSettings().copy(currentBookId = selectedBook)
        try {
            settingsRepository.restoreSettings(restoredSettings)
        } catch (error: Exception) {
            throw BackupFormatException("数据已恢复，但学习设置写入失败")
        }
        backup.profile?.let { profile ->
            try {
                profileRepository.restoreProfile(profile)
            } catch (error: Exception) {
                throw BackupFormatException("数据已恢复，但个人资料恢复失败：${error.message ?: "未知错误"}")
            }
        }
        RestoreSummary(
            books = books.size,
            words = words.size,
            records = records.size
        )
    }

    private fun BackupBook.toEntity(): WordBookEntity = WordBookEntity(
        id = id,
        name = name.trim().ifEmpty { "未命名词书" }.take(80),
        description = description.take(500),
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun BackupWord.toEntity(): WordEntity = WordEntity(
        id = id,
        bookId = bookId,
        term = term.trim(),
        meaning = meaning.trim(),
        phonetic = phonetic,
        tags = tags,
        status = WordStatus.valueOf(status),
        errorCount = errorCount,
        reviewCount = reviewCount,
        correctCount = correctCount,
        correctStreak = correctStreak,
        nextReviewAt = nextReviewAt,
        lastReviewedAt = lastReviewedAt,
        firstLearnedAt = firstLearnedAt,
        createdAt = createdAt
    )

    private fun BackupAnswerRecord.toEntity(): AnswerRecordEntity = AnswerRecordEntity(
        id = id,
        wordId = wordId,
        bookId = bookId,
        isCorrect = isCorrect,
        answeredAt = answeredAt,
        mode = AnswerMode.valueOf(mode),
        statusBefore = WordStatus.valueOf(statusBefore)
    )
}