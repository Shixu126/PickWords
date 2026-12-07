package com.shixu.pickwords.data.local

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.WordStatus

@Entity(tableName = "word_books")
data class WordBookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "words",
    foreignKeys = [
        ForeignKey(
            entity = WordBookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("bookId"),
        Index("status"),
        Index("nextReviewAt"),
        Index("errorCount"),
        Index(value = ["bookId", "term", "meaning"], unique = true)
    ]
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookId: Long,
    val term: String,
    val meaning: String,
    val phonetic: String = "",
    val tags: String = "",
    val status: WordStatus = WordStatus.NEW,
    val errorCount: Int = 0,
    val reviewCount: Int = 0,
    val correctCount: Int = 0,
    val correctStreak: Int = 0,
    val nextReviewAt: Long? = null,
    val lastReviewedAt: Long? = null,
    val firstLearnedAt: Long? = null,
    val createdAt: Long
)

@Entity(
    tableName = "answer_records",
    foreignKeys = [
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = WordBookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("wordId"),
        Index("bookId"),
        Index("answeredAt"),
        Index(value = ["answeredAt", "mode"]),
        Index(value = ["bookId", "answeredAt"])
    ]
)
data class AnswerRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val bookId: Long,
    val isCorrect: Boolean,
    val answeredAt: Long,
    val mode: AnswerMode,
    @ColumnInfo(defaultValue = "NEW") val statusBefore: WordStatus = WordStatus.NEW
)

@Entity(
    tableName = "favorite_words",
    foreignKeys = [
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        )
    ]
)
data class FavoriteWordEntity(
    @PrimaryKey val wordId: Long,
    val addedAt: Long
)

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val date: String,
    val newLearned: Int,
    val reviewed: Int,
    val answered: Int,
    val correct: Int
)

/** Query projection used by book cards and the book detail summary. */
data class BookSummaryRow(
    @Embedded val book: WordBookEntity,
    val totalWords: Int,
    val learnedWords: Int,
    val masteredWords: Int,
    val pendingReview: Int,
    val newWords: Int,
    val dueLearning: Int,
    val highErrorWords: Int
)

data class TermMeaningRow(
    val term: String,
    val meaning: String
)

data class WordMeaningRow(
    val term: String,
    val meaning: String
)

data class RecentAnswerRow(
    val id: Long,
    val wordId: Long,
    val bookId: Long,
    val term: String,
    val meaning: String,
    val isCorrect: Boolean,
    val answeredAt: Long,
    val mode: AnswerMode,
    val statusBefore: WordStatus
)

data class AggregateRow(
    val answered: Int,
    val correct: Int,
    val reviewed: Int
)

data class DayAggregateRow(
    val day: String,
    val answered: Int,
    val correct: Int,
    val reviewed: Int
)

data class NewLearnedDayRow(
    val day: String,
    val newLearned: Int
)

data class DayWordRow(
    val wordId: Long,
    val term: String,
    val meaning: String,
    val phonetic: String,
    val currentStatus: WordStatus,
    val errorCount: Int,
    val attempts: Int,
    val correct: Int,
    val lastAnsweredAt: Long
)