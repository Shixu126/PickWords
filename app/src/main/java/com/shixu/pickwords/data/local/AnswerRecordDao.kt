package com.shixu.pickwords.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AnswerRecordDao {

    @Insert
    suspend fun insertRecord(record: AnswerRecordEntity): Long

    @Insert
    suspend fun insertRecords(records: List<AnswerRecordEntity>)

    @Query("SELECT * FROM answer_records WHERE wordId = :wordId ORDER BY answeredAt DESC, id DESC")
    fun observeRecordsForWord(wordId: Long): Flow<List<AnswerRecordEntity>>

    @Query("SELECT * FROM answer_records ORDER BY answeredAt ASC, id ASC")
    suspend fun getAllRecordsForBackup(): List<AnswerRecordEntity>

    @Query(
        """
        SELECT ar.id AS id, ar.wordId AS wordId, ar.bookId AS bookId,
               w.term AS term, w.meaning AS meaning,
               ar.isCorrect AS isCorrect, ar.answeredAt AS answeredAt,
               ar.mode AS mode, ar.statusBefore AS statusBefore
        FROM answer_records ar
        INNER JOIN words w ON w.id = ar.wordId
        ORDER BY ar.answeredAt DESC, ar.id DESC
        LIMIT :limit
        """
    )
    fun observeRecentAnswers(limit: Int): Flow<List<RecentAnswerRow>>

    @Query(
        """
        SELECT COUNT(*) AS answered,
               COALESCE(SUM(CASE WHEN isCorrect = 1 THEN 1 ELSE 0 END), 0) AS correct,
               COALESCE(SUM(CASE WHEN mode = 'REVIEW' THEN 1 ELSE 0 END), 0) AS reviewed
        FROM answer_records
        WHERE answeredAt >= :start AND answeredAt < :end
        """
    )
    fun observeAggregate(start: Long, end: Long): Flow<AggregateRow>

    @Query(
        """
        SELECT COUNT(*) AS answered,
               COALESCE(SUM(CASE WHEN isCorrect = 1 THEN 1 ELSE 0 END), 0) AS correct,
               COALESCE(SUM(CASE WHEN mode = 'REVIEW' THEN 1 ELSE 0 END), 0) AS reviewed
        FROM answer_records
        WHERE answeredAt >= :start AND answeredAt < :end
        """
    )
    suspend fun getAggregate(start: Long, end: Long): AggregateRow

    @Query(
        """
        SELECT COUNT(DISTINCT wordId) AS newLearned
        FROM answer_records
        WHERE mode = 'LEARN' AND statusBefore = 'NEW'
          AND answeredAt >= :start AND answeredAt < :end
        """
    )
    fun observeNewLearned(start: Long, end: Long): Flow<Int>

    @Query(
        """
        SELECT COUNT(DISTINCT wordId)
        FROM answer_records
        WHERE mode = 'LEARN' AND statusBefore = 'NEW'
          AND answeredAt >= :start AND answeredAt < :end
        """
    )
    suspend fun getNewLearnedCount(start: Long, end: Long): Int

    @Query(
        """
        SELECT COUNT(*)
        FROM answer_records
        WHERE mode = 'REVIEW' AND answeredAt >= :start AND answeredAt < :end
        """
    )
    suspend fun getReviewedCount(start: Long, end: Long): Int

    @Query(
        """
        SELECT strftime('%Y-%m-%d', answeredAt / 1000, 'unixepoch', 'localtime') AS day,
               COUNT(*) AS answered,
               COALESCE(SUM(CASE WHEN isCorrect = 1 THEN 1 ELSE 0 END), 0) AS correct,
               COALESCE(SUM(CASE WHEN mode = 'REVIEW' THEN 1 ELSE 0 END), 0) AS reviewed
        FROM answer_records
        WHERE answeredAt >= :start AND answeredAt < :end
        GROUP BY day ORDER BY day ASC
        """
    )
    fun observeDailyAggregates(start: Long, end: Long): Flow<List<DayAggregateRow>>

    @Query(
        """
        SELECT strftime('%Y-%m-%d', answeredAt / 1000, 'unixepoch', 'localtime') AS day,
               COUNT(DISTINCT wordId) AS newLearned
        FROM answer_records
        WHERE mode = 'LEARN' AND statusBefore = 'NEW'
          AND answeredAt >= :start AND answeredAt < :end
        GROUP BY day ORDER BY day ASC
        """
    )
    fun observeNewLearnedByDay(start: Long, end: Long): Flow<List<NewLearnedDayRow>>

    @Query(
        """
        SELECT DISTINCT strftime('%Y-%m-%d', answeredAt / 1000, 'unixepoch', 'localtime') AS day
        FROM answer_records
        ORDER BY day DESC
        """
    )
    fun observeStudyDays(): Flow<List<String>>

    @Query(
        """
        SELECT w.id AS wordId, w.term AS term, w.meaning AS meaning, w.phonetic AS phonetic,
               w.status AS currentStatus, w.errorCount AS errorCount,
               COUNT(ar.id) AS attempts,
               COALESCE(SUM(CASE WHEN ar.isCorrect = 1 THEN 1 ELSE 0 END), 0) AS correct,
               MAX(ar.answeredAt) AS lastAnsweredAt
        FROM answer_records ar
        INNER JOIN words w ON w.id = ar.wordId
        WHERE ar.answeredAt >= :start AND ar.answeredAt < :end
        GROUP BY w.id
        ORDER BY lastAnsweredAt DESC
        """
    )
    suspend fun getDayWords(start: Long, end: Long): List<DayWordRow>

    @Query("DELETE FROM answer_records WHERE bookId = :bookId")
    suspend fun deleteRecordsByBook(bookId: Long)

    @Query("DELETE FROM answer_records WHERE wordId IN (:wordIds)")
    suspend fun deleteRecordsByWordIds(wordIds: List<Long>)

    @Query("DELETE FROM answer_records")
    suspend fun deleteAllRecords()

    @Query("SELECT COUNT(*) FROM answer_records")
    suspend fun countAll(): Int
}