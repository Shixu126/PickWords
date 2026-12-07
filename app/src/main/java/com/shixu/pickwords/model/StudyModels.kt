package com.shixu.pickwords.model

import com.shixu.pickwords.data.local.WordEntity
import java.time.LocalDate

data class BookSummary(
    val bookId: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val totalWords: Int,
    val learnedWords: Int,
    val masteredWords: Int,
    val pendingReview: Int,
    val newWords: Int,
    val dueLearning: Int,
    val highErrorWords: Int
) {
    val progress: Float
        get() = if (totalWords <= 0) 0f else learnedWords.toFloat() / totalWords.toFloat()
}

data class DayActivity(
    val date: LocalDate,
    val answered: Int = 0,
    val correct: Int = 0,
    val reviewed: Int = 0,
    val newLearned: Int = 0
) {
    val accuracy: Float
        get() = if (answered <= 0) 0f else correct.toFloat() / answered.toFloat()
}

data class HeatmapDay(
    val date: LocalDate,
    val answered: Int,
    val level: Int,
    val isFuture: Boolean
)

data class DayWord(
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

data class DayDetail(
    val date: LocalDate,
    val answered: Int,
    val correct: Int,
    val reviewed: Int,
    val newLearned: Int,
    val words: List<DayWord>
) {
    val accuracy: Float
        get() = if (answered <= 0) 0f else correct.toFloat() / answered.toFloat()
}

data class RecentAnswer(
    val id: Long,
    val wordId: Long,
    val term: String,
    val meaning: String,
    val isCorrect: Boolean,
    val answeredAt: Long,
    val mode: AnswerMode,
    val statusBefore: WordStatus
)

data class LearnQueue(
    val newWords: List<WordEntity>,
    val dueLearningWords: List<WordEntity>,
    val dailyNewLimit: Int,
    val usedToday: Int
) {
    val totalSize: Int get() = newWords.size + dueLearningWords.size
    val remainingAllowance: Int get() = (dailyNewLimit - usedToday).coerceAtLeast(0)
}

data class ReviewQueue(
    val words: List<WordEntity>,
    val pendingCount: Int,
    val dailyReviewLimit: Int,
    val usedToday: Int
) {
    val remainingAllowance: Int get() = (dailyReviewLimit - usedToday).coerceAtLeast(0)
}

enum class EmptyReason {
    NO_BOOK,
    NO_WORDS,
    NEW_LIMIT_REACHED,
    REVIEW_LIMIT_REACHED,
    LOAD_FAILED
}

data class AnswerSubmission(
    val newStatus: WordStatus,
    val errorCount: Int,
    val correctStreak: Int,
    val nextReviewAt: Long?,
    val wasFirstLearn: Boolean
)

class WordUnavailableException(message: String) : IllegalStateException(message)