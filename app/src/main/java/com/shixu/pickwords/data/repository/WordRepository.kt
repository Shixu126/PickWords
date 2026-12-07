package com.shixu.pickwords.data.repository

import androidx.room.withTransaction
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.data.importer.ImportResult
import com.shixu.pickwords.data.importer.NewWordRow
import com.shixu.pickwords.data.local.AnswerRecordEntity
import com.shixu.pickwords.data.local.BookSummaryRow
import com.shixu.pickwords.data.local.DailyStatEntity
import com.shixu.pickwords.data.local.PickWordsDatabase
import com.shixu.pickwords.data.local.WordBookEntity
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.domain.ReviewScheduler
import com.shixu.pickwords.domain.StudyLimits
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.AnswerSubmission
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.model.LearnQueue
import com.shixu.pickwords.model.RecentAnswer
import com.shixu.pickwords.model.ReviewQueue
import com.shixu.pickwords.model.WordStatus
import com.shixu.pickwords.model.WordUnavailableException
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WordRepository(database: PickWordsDatabase) {

    private val db = database
    private val bookDao = database.wordBookDao()
    private val wordDao = database.wordDao()
    private val answerDao = database.answerRecordDao()
    private val dailyStatDao = database.dailyStatDao()

    fun observeBooks(): Flow<List<WordBookEntity>> = bookDao.observeBooks()

    fun observeBook(bookId: Long): Flow<WordBookEntity?> = bookDao.observeBook(bookId)

    fun observeBookSummaries(): Flow<List<BookSummary>> =
        bookDao.observeBookSummaries().map { rows -> rows.map { it.toSummary() } }

    fun observeBookSummary(bookId: Long): Flow<BookSummary?> =
        bookDao.observeBookSummary(bookId).map { it?.toSummary() }

    fun observeBookWords(bookId: Long, query: String, status: WordStatus?): Flow<List<WordEntity>> =
        wordDao.observeBookWords(bookId, query.trim(), status?.name)

    fun observeWrongWords(bookId: Long?, query: String, status: WordStatus?): Flow<List<WordEntity>> =
        wordDao.observeWrongWords(bookId, query.trim(), status?.name)

    fun observeWrongCount(): Flow<Int> = wordDao.observeWrongCount()

    fun observeTopErrorWords(limit: Int = 10): Flow<List<WordEntity>> =
        wordDao.observeTopErrorWords(limit)

    fun observeWord(wordId: Long): Flow<WordEntity?> = wordDao.observeWord(wordId)

    fun observeAnswerRecords(wordId: Long): Flow<List<AnswerRecordEntity>> =
        answerDao.observeRecordsForWord(wordId)

    fun observeRecentAnswers(limit: Int = 6): Flow<List<RecentAnswer>> =
        answerDao.observeRecentAnswers(limit).map { list ->
            list.map { row ->
                RecentAnswer(
                    id = row.id,
                    wordId = row.wordId,
                    term = row.term,
                    meaning = row.meaning,
                    isCorrect = row.isCorrect,
                    answeredAt = row.answeredAt,
                    mode = row.mode,
                    statusBefore = row.statusBefore
                )
            }
        }

    suspend fun getWord(wordId: Long): WordEntity? = wordDao.getWord(wordId)

    suspend fun getBook(bookId: Long): WordBookEntity? = bookDao.getBook(bookId)

    suspend fun getBookSummary(bookId: Long): BookSummary? =
        wordDao.getBookSummary(bookId)?.toSummary()

    suspend fun createBook(name: String, description: String = ""): WordBookEntity {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "词书名称不能为空" }
        require(cleanName.length <= 80) { "词书名称过长" }
        val now = System.currentTimeMillis()
        val id = bookDao.insertBook(
            WordBookEntity(
                name = cleanName,
                description = description.trim().take(500),
                createdAt = now,
                updatedAt = now
            )
        )
        return bookDao.getBook(id) ?: error("词书创建失败")
    }

    suspend fun updateBookInfo(bookId: Long, name: String, description: String) {
        val book = bookDao.getBook(bookId) ?: throw IllegalArgumentException("词书不存在")
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "词书名称不能为空" }
        bookDao.updateBook(
            book.copy(
                name = cleanName,
                description = description.trim().take(500),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteBook(bookId: Long) = db.withTransaction {
        answerDao.deleteRecordsByBook(bookId)
        wordDao.deleteWordsInBook(bookId)
        bookDao.deleteBook(bookId)
    }

    suspend fun updateWordDetails(
        wordId: Long,
        term: String,
        meaning: String,
        phonetic: String,
        tags: String
    ): WordEntity = db.withTransaction {
        val word = wordDao.getWord(wordId) ?: throw IllegalArgumentException("单词不存在")
        val cleanTerm = term.trim()
        val cleanMeaning = meaning.trim()
        require(cleanTerm.isNotEmpty()) { "英文单词不能为空" }
        require(cleanMeaning.isNotEmpty()) { "中文释义不能为空" }
        val duplicate = wordDao.countDuplicateForEdit(
            bookId = word.bookId,
            excludeId = word.id,
            term = cleanTerm,
            meaning = cleanMeaning
        )
        require(duplicate == 0) { "本词书中已存在相同的单词和释义" }
        val updated = word.copy(
            term = cleanTerm.take(120),
            meaning = cleanMeaning.take(500),
            phonetic = phonetic.trim().take(120),
            tags = tags.trim().take(300)
        )
        wordDao.updateWord(updated)
        updated
    }

    suspend fun markMastered(wordIds: Collection<Long>): Int = db.withTransaction {
        updateMastered(wordIds.toSet(), true)
    }

    suspend fun unmarkMastered(wordIds: Collection<Long>): Int = db.withTransaction {
        updateMastered(wordIds.toSet(), false)
    }

    private suspend fun updateMastered(ids: Set<Long>, mastered: Boolean): Int {
        if (ids.isEmpty()) return 0
        val words = wordDao.getWordsByIds(ids.toList())
        val now = System.currentTimeMillis()
        val changed = words.mapNotNull { word ->
            if (mastered) {
                if (word.status == WordStatus.MASTERED) null
                else word.copy(status = WordStatus.MASTERED)
            } else {
                if (word.status != WordStatus.MASTERED) null
                else {
                    val restored = ReviewScheduler.restoredStatus(
                        errorCount = word.errorCount,
                        correctCount = word.correctCount
                    )
                    word.copy(
                        status = restored,
                        nextReviewAt = if (restored == WordStatus.NEW) null
                        else (word.nextReviewAt ?: now)
                    )
                }
            }
        }
        if (changed.isNotEmpty()) wordDao.updateWords(changed)
        return changed.size
    }

    suspend fun addToReview(wordIds: Collection<Long>): Int = db.withTransaction {
        val ids = wordIds.toSet()
        if (ids.isEmpty()) return@withTransaction 0
        val words = wordDao.getWordsByIds(ids.toList())
        val now = System.currentTimeMillis()
        val changed = words
            .filter { it.status != WordStatus.MASTERED }
            .map {
                it.copy(
                    status = WordStatus.REVIEW,
                    nextReviewAt = now
                )
            }
        if (changed.isNotEmpty()) wordDao.updateWords(changed)
        changed.size
    }

    suspend fun deleteWords(wordIds: Collection<Long>) = db.withTransaction {
        val ids = wordIds.toSet().toList()
        if (ids.isNotEmpty()) {
            answerDao.deleteRecordsByWordIds(ids)
            wordDao.deleteWords(ids)
        }
    }

    suspend fun deleteWord(wordId: Long) = deleteWords(listOf(wordId))

    suspend fun buildLearnQueue(
        bookId: Long,
        dailyNewLimit: Int,
        now: Long = System.currentTimeMillis()
    ): LearnQueue {
        val date = DateUtils.localDate(now)
        val start = DateUtils.startOfDay(date)
        val end = DateUtils.endOfDayExclusive(date)
        val used = answerDao.getNewLearnedCount(start, end)
        val remaining = StudyLimits.remaining(dailyNewLimit, used)
        val newWords = if (remaining > 0) wordDao.getNewWords(bookId, remaining) else emptyList()
        val dueLearning = wordDao.getDueLearningWords(bookId, now, 60)
            .filter { candidate -> newWords.none { it.id == candidate.id } }
        return LearnQueue(
            newWords = newWords,
            dueLearningWords = dueLearning,
            dailyNewLimit = dailyNewLimit,
            usedToday = used
        )
    }

    suspend fun countDueLearningWords(bookId: Long, now: Long = System.currentTimeMillis()): Int =
        wordDao.countDueLearningWords(bookId, now)

    suspend fun buildReviewQueue(
        bookId: Long,
        dailyReviewLimit: Int,
        now: Long = System.currentTimeMillis()
    ): ReviewQueue {
        val date = DateUtils.localDate(now)
        val start = DateUtils.startOfDay(date)
        val end = DateUtils.endOfDayExclusive(date)
        val used = answerDao.getReviewedCount(start, end)
        val pending = wordDao.countReviewCandidates(bookId)
        val remaining = StudyLimits.remaining(dailyReviewLimit, used)
        val words = if (remaining > 0) wordDao.getReviewCandidates(bookId, remaining) else emptyList()
        return ReviewQueue(
            words = words,
            pendingCount = pending,
            dailyReviewLimit = dailyReviewLimit,
            usedToday = used
        )
    }

    suspend fun generateOptions(word: WordEntity, optionCount: Int): List<String> {
        val wanted = optionCount.coerceIn(2, 4) - 1
        val correct = word.meaning.trim()
        val seen = linkedSetOf(normalizeMeaning(correct))
        val distractors = mutableListOf<String>()
        fun consume(candidates: List<com.shixu.pickwords.data.local.WordMeaningRow>) {
            for (candidate in candidates) {
                if (distractors.size >= wanted) break
                val value = candidate.meaning.trim()
                if (value.isBlank()) continue
                if (seen.add(normalizeMeaning(value))) distractors += value
            }
        }
        consume(wordDao.randomMeaningsInBook(word.bookId, word.id, correct, 160))
        if (distractors.size < wanted) {
            consume(wordDao.randomMeaningsOutsideBook(word.bookId, correct, 120))
        }
        return (listOf(correct) + distractors.take(wanted)).shuffled()
    }

    private fun normalizeMeaning(value: String): String =
        value.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)

    suspend fun submitAnswer(
        wordId: Long,
        isCorrect: Boolean,
        mode: AnswerMode,
        now: Long = System.currentTimeMillis()
    ): AnswerSubmission = db.withTransaction {
        val word = wordDao.getWord(wordId) ?: throw WordUnavailableException("单词已不存在")
        if (word.status == WordStatus.MASTERED) {
            throw WordUnavailableException("该单词已标记为完全学会")
        }
        val decision = ReviewScheduler.apply(
            state = com.shixu.pickwords.domain.ReviewWordState(
                status = word.status,
                errorCount = word.errorCount,
                reviewCount = word.reviewCount,
                correctCount = word.correctCount,
                correctStreak = word.correctStreak,
                nextReviewAt = word.nextReviewAt,
                lastReviewedAt = word.lastReviewedAt,
                firstLearnedAt = word.firstLearnedAt
            ),
            isCorrect = isCorrect,
            mode = mode,
            now = now
        )
        val updated = word.copy(
            status = decision.status,
            errorCount = decision.errorCount,
            reviewCount = decision.reviewCount,
            correctCount = decision.correctCount,
            correctStreak = decision.correctStreak,
            nextReviewAt = decision.nextReviewAt,
            lastReviewedAt = decision.lastReviewedAt,
            firstLearnedAt = decision.firstLearnedAt
        )
        wordDao.updateWord(updated)
        answerDao.insertRecord(
            AnswerRecordEntity(
                wordId = word.id,
                bookId = word.bookId,
                isCorrect = isCorrect,
                answeredAt = now,
                mode = mode,
                statusBefore = word.status
            )
        )
        val dateKey = DateUtils.localDate(now).toString()
        val existing = dailyStatDao.getByDate(dateKey)
            ?: DailyStatEntity(date = dateKey, newLearned = 0, reviewed = 0, answered = 0, correct = 0)
        val firstLearn = word.status == WordStatus.NEW && mode == AnswerMode.LEARN
        dailyStatDao.upsert(
            existing.copy(
                newLearned = existing.newLearned + if (firstLearn) 1 else 0,
                reviewed = existing.reviewed + if (mode == AnswerMode.REVIEW) 1 else 0,
                answered = existing.answered + 1,
                correct = existing.correct + if (isCorrect) 1 else 0
            )
        )
        AnswerSubmission(
            newStatus = decision.status,
            errorCount = decision.errorCount,
            correctStreak = decision.correctStreak,
            nextReviewAt = decision.nextReviewAt,
            wasFirstLearn = firstLearn
        )
    }

    suspend fun importWords(
        targetBookId: Long?,
        newBookName: String,
        newBookDescription: String,
        rows: List<NewWordRow>
    ): ImportResult = db.withTransaction {
        require(rows.isNotEmpty()) { "没有可导入的单词" }
        val existingBook = targetBookId?.let {
            bookDao.getBook(it) ?: throw IllegalArgumentException("目标词书不存在")
        }
        val cleanName = if (existingBook == null) {
            newBookName.trim().ifEmpty { throw IllegalArgumentException("词书名称不能为空") }
        } else {
            existingBook.name
        }
        val existingKeys = if (existingBook != null) {
            wordDao.getTermMeanings(existingBook.id).mapTo(mutableSetOf()) {
                importKey(it.term, it.meaning)
            }
        } else {
            mutableSetOf()
        }
        val now = System.currentTimeMillis()
        val toInsert = mutableListOf<WordEntity>()
        var skipped = 0
        rows.forEachIndexed { index, row ->
            val term = row.term.trim()
            val meaning = row.meaning.trim()
            if (term.isBlank() || meaning.isBlank()) return@forEachIndexed
            val key = importKey(term, meaning)
            if (!existingKeys.add(key)) {
                skipped++
            } else {
                toInsert += WordEntity(
                    bookId = existingBook?.id ?: 0L,
                    term = term,
                    meaning = meaning,
                    phonetic = row.phonetic.trim(),
                    tags = row.tags.trim(),
                    createdAt = now + index
                )
            }
        }
        if (existingBook == null && toInsert.isEmpty()) {
            throw IllegalArgumentException("没有可导入的有效单词")
        }
        val book = existingBook ?: run {
            val id = bookDao.insertBook(
                WordBookEntity(
                    name = cleanName.take(80),
                    description = newBookDescription.trim().take(500),
                    createdAt = now,
                    updatedAt = now
                )
            )
            bookDao.getBook(id) ?: error("词书创建失败")
        }
        if (existingBook != null) {
            bookDao.updateBook(book.copy(updatedAt = now))
        }
        if (toInsert.isNotEmpty()) {
            wordDao.insertWords(toInsert.map { it.copy(bookId = book.id) })
        }
        ImportResult(
            bookId = book.id,
            bookName = book.name,
            importedCount = toInsert.size,
            skippedExisting = skipped,
            skippedFileDuplicates = 0,
            errorRows = 0
        )
    }

    suspend fun getAllBooks(): List<WordBookEntity> = bookDao.getAllBooks()

    suspend fun clearLearningRecords() = db.withTransaction {
        answerDao.deleteAllRecords()
        dailyStatDao.deleteAll()
    }

    suspend fun resetLearningProgress() = db.withTransaction {
        answerDao.deleteAllRecords()
        dailyStatDao.deleteAll()
        wordDao.resetAllProgress()
    }

    private fun importKey(term: String, meaning: String): String =
        term.trim() + "\u0000" + meaning.trim()

    private fun BookSummaryRow.toSummary(): BookSummary = BookSummary(
        bookId = book.id,
        name = book.name,
        description = book.description,
        createdAt = book.createdAt,
        totalWords = totalWords,
        learnedWords = learnedWords,
        masteredWords = masteredWords,
        pendingReview = pendingReview,
        newWords = newWords,
        dueLearning = dueLearning,
        highErrorWords = highErrorWords
    )
}