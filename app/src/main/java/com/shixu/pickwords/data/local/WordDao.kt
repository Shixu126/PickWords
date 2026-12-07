package com.shixu.pickwords.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {

    @Query("SELECT * FROM words WHERE id = :wordId")
    fun observeWord(wordId: Long): Flow<WordEntity?>

    @Query("SELECT * FROM words WHERE id = :wordId")
    suspend fun getWord(wordId: Long): WordEntity?

    @Query("SELECT * FROM words WHERE id IN (:ids)")
    suspend fun getWordsByIds(ids: List<Long>): List<WordEntity>

    @Insert
    suspend fun insertWord(word: WordEntity): Long

    @Insert
    suspend fun insertWords(words: List<WordEntity>)

    @Update
    suspend fun updateWord(word: WordEntity)

    @Update
    suspend fun updateWords(words: List<WordEntity>)

    @Query(
        """
        SELECT * FROM words
        WHERE bookId = :bookId
          AND (:query = '' OR term LIKE '%' || :query || '%' OR meaning LIKE '%' || :query || '%')
          AND (:status IS NULL OR status = :status)
        ORDER BY term COLLATE NOCASE ASC, id ASC
        """
    )
    fun observeBookWords(bookId: Long, query: String, status: String?): Flow<List<WordEntity>>

    @Query(
        """
        SELECT * FROM words
        WHERE errorCount > 0
          AND (:bookId IS NULL OR bookId = :bookId)
          AND (:status IS NULL OR status = :status)
          AND (:query = '' OR term LIKE '%' || :query || '%' OR meaning LIKE '%' || :query || '%')
        ORDER BY errorCount DESC, term COLLATE NOCASE ASC, id ASC
        """
    )
    fun observeWrongWords(bookId: Long?, query: String, status: String?): Flow<List<WordEntity>>

    @Query("SELECT COUNT(*) FROM words WHERE errorCount > 0")
    fun observeWrongCount(): Flow<Int>

    @Query(
        """
        SELECT COUNT(*) FROM words
        WHERE bookId = :bookId AND status = 'LEARNING' AND errorCount = 0
          AND (nextReviewAt IS NULL OR nextReviewAt <= :now)
        """
    )
    suspend fun countDueLearningWords(bookId: Long, now: Long): Int

    @Query("SELECT * FROM words WHERE bookId = :bookId AND status = 'NEW' ORDER BY createdAt ASC, id ASC LIMIT :limit")
    suspend fun getNewWords(bookId: Long, limit: Int): List<WordEntity>

    @Query(
        """
        SELECT * FROM words
        WHERE bookId = :bookId AND status = 'LEARNING' AND errorCount = 0
          AND (nextReviewAt IS NULL OR nextReviewAt <= :now)
        ORDER BY nextReviewAt ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getDueLearningWords(bookId: Long, now: Long, limit: Int): List<WordEntity>

    @Query(
        """
        SELECT * FROM words
        WHERE bookId = :bookId AND status != 'MASTERED'
          AND (errorCount > 0 OR (status = 'REVIEW' AND errorCount = 0))
        ORDER BY errorCount DESC,
          CASE WHEN nextReviewAt IS NULL THEN 0 ELSE nextReviewAt END ASC,
          createdAt ASC, id ASC
        LIMIT :limit
        """
    )
    suspend fun getReviewCandidates(bookId: Long, limit: Int): List<WordEntity>

    @Query(
        """
        SELECT COUNT(*) FROM words
        WHERE bookId = :bookId AND status != 'MASTERED'
          AND (errorCount > 0 OR (status = 'REVIEW' AND errorCount = 0))
        """
    )
    suspend fun countReviewCandidates(bookId: Long): Int

    @Query("SELECT * FROM words WHERE errorCount > 0 ORDER BY errorCount DESC, term COLLATE NOCASE ASC LIMIT :limit")
    fun observeTopErrorWords(limit: Int): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE bookId = :bookId ORDER BY createdAt ASC, id ASC")
    suspend fun getAllWordsInBook(bookId: Long): List<WordEntity>

    @Query("SELECT * FROM words ORDER BY bookId ASC, createdAt ASC, id ASC")
    suspend fun getAllWordsForBackup(): List<WordEntity>

    @Query("SELECT term, meaning FROM words WHERE bookId = :bookId")
    suspend fun getTermMeanings(bookId: Long): List<TermMeaningRow>

    @Query(
        """
        SELECT term, meaning FROM words
        WHERE bookId = :bookId AND id != :excludeId AND meaning != :excludeMeaning
        ORDER BY RANDOM() LIMIT :limit
        """
    )
    suspend fun randomMeaningsInBook(
        bookId: Long,
        excludeId: Long,
        excludeMeaning: String,
        limit: Int
    ): List<WordMeaningRow>

    @Query(
        """
        SELECT term, meaning FROM words
        WHERE bookId != :bookId AND meaning != :excludeMeaning
        ORDER BY RANDOM() LIMIT :limit
        """
    )
    suspend fun randomMeaningsOutsideBook(
        bookId: Long,
        excludeMeaning: String,
        limit: Int
    ): List<WordMeaningRow>

    @Query("SELECT COUNT(*) FROM words WHERE bookId = :bookId AND id != :excludeId AND term = :term AND meaning = :meaning")
    suspend fun countDuplicateForEdit(
        bookId: Long,
        excludeId: Long,
        term: String,
        meaning: String
    ): Int

    @Query("DELETE FROM words WHERE id IN (:ids)")
    suspend fun deleteWords(ids: List<Long>)

    @Query("DELETE FROM words WHERE bookId = :bookId")
    suspend fun deleteWordsInBook(bookId: Long)

    @Query("DELETE FROM words")
    suspend fun deleteAllWords()

    @Query(
        """
        UPDATE words SET
            status = 'NEW',
            errorCount = 0,
            reviewCount = 0,
            correctCount = 0,
            correctStreak = 0,
            nextReviewAt = NULL,
            lastReviewedAt = NULL,
            firstLearnedAt = NULL
        """
    )
    suspend fun resetAllProgress()

    @Query(
        """
        SELECT wb.*,
            (SELECT COUNT(*) FROM words w WHERE w.bookId = wb.id) AS totalWords,
            (SELECT COUNT(*) FROM words w WHERE w.bookId = wb.id AND w.status != 'NEW') AS learnedWords,
            (SELECT COUNT(*) FROM words w WHERE w.bookId = wb.id AND w.status = 'MASTERED') AS masteredWords,
            (SELECT COUNT(*) FROM words w WHERE w.bookId = wb.id AND w.status != 'MASTERED'
                AND (w.errorCount > 0 OR (w.status = 'REVIEW' AND w.errorCount = 0))) AS pendingReview,
            (SELECT COUNT(*) FROM words w WHERE w.bookId = wb.id AND w.status = 'NEW') AS newWords,
            (SELECT COUNT(*) FROM words w WHERE w.bookId = wb.id AND w.status = 'LEARNING'
                AND w.errorCount = 0
                AND (w.nextReviewAt IS NULL OR w.nextReviewAt <= CAST(strftime('%s','now') AS INTEGER) * 1000)) AS dueLearning,
            (SELECT COUNT(*) FROM words w WHERE w.bookId = wb.id AND w.status != 'MASTERED'
                AND w.errorCount >= 3) AS highErrorWords
        FROM word_books wb WHERE wb.id = :bookId
        """
    )
    suspend fun getBookSummary(bookId: Long): BookSummaryRow?
}