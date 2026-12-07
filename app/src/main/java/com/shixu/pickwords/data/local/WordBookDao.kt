package com.shixu.pickwords.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordBookDao {

    @Query("SELECT * FROM word_books ORDER BY createdAt ASC, id ASC")
    fun observeBooks(): Flow<List<WordBookEntity>>

    @Query("SELECT * FROM word_books WHERE id = :bookId")
    fun observeBook(bookId: Long): Flow<WordBookEntity?>

    @Query("SELECT * FROM word_books WHERE id = :bookId")
    suspend fun getBook(bookId: Long): WordBookEntity?

    @Query("SELECT * FROM word_books WHERE name = :name LIMIT 1")
    suspend fun findBookByName(name: String): WordBookEntity?

    @Query("SELECT * FROM word_books ORDER BY createdAt ASC, id ASC")
    suspend fun getAllBooks(): List<WordBookEntity>

    @Insert
    suspend fun insertBook(book: WordBookEntity): Long

    @Insert
    suspend fun insertBooks(books: List<WordBookEntity>)

    @Update
    suspend fun updateBook(book: WordBookEntity)

    @Query("DELETE FROM word_books WHERE id = :bookId")
    suspend fun deleteBook(bookId: Long)

    @Query("DELETE FROM word_books")
    suspend fun deleteAllBooks()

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
        FROM word_books wb
        ORDER BY wb.createdAt ASC, wb.id ASC
        """
    )
    fun observeBookSummaries(): Flow<List<BookSummaryRow>>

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
        FROM word_books wb
        WHERE wb.id = :bookId
        """
    )
    fun observeBookSummary(bookId: Long): Flow<BookSummaryRow?>
}