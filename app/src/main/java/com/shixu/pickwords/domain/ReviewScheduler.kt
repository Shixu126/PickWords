package com.shixu.pickwords.domain

import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.WordStatus

const val WRONG_RETRY_MILLIS: Long = 10L * 60L * 1000L
const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

data class ReviewWordState(
    val status: WordStatus,
    val errorCount: Int,
    val reviewCount: Int,
    val correctCount: Int,
    val correctStreak: Int,
    val nextReviewAt: Long?,
    val lastReviewedAt: Long?,
    val firstLearnedAt: Long?
)

data class ReviewDecision(
    val status: WordStatus,
    val errorCount: Int,
    val reviewCount: Int,
    val correctCount: Int,
    val correctStreak: Int,
    val nextReviewAt: Long?,
    val lastReviewedAt: Long,
    val firstLearnedAt: Long
)

/**
 * Single source of truth for how an answer changes word progress. It never
 * marks a word MASTERED; that transition is only available from an explicit
 * user action in the repository.
 */
object ReviewScheduler {

    fun intervalForCorrectStreak(streak: Int): Long = when {
        streak <= 1 -> 10L * 60L * 1000L
        streak == 2 -> DAY_MILLIS
        streak == 3 -> 2L * DAY_MILLIS
        else -> 3L * DAY_MILLIS
    }

    fun apply(
        state: ReviewWordState,
        isCorrect: Boolean,
        mode: AnswerMode,
        now: Long
    ): ReviewDecision {
        require(state.status != WordStatus.MASTERED) {
            "MASTERED words must not be updated by normal answering."
        }
        val reviewCount = state.reviewCount + if (mode == AnswerMode.REVIEW) 1 else 0
        val firstLearnedAt = state.firstLearnedAt ?: now

        if (!isCorrect) {
            return ReviewDecision(
                status = WordStatus.REVIEW,
                errorCount = state.errorCount + 1,
                reviewCount = reviewCount,
                correctCount = state.correctCount,
                correctStreak = 0,
                nextReviewAt = now + WRONG_RETRY_MILLIS,
                lastReviewedAt = now,
                firstLearnedAt = firstLearnedAt
            )
        }

        val newStreak = state.correctStreak + 1
        val newStatus = when (state.status) {
            WordStatus.NEW -> if (mode == AnswerMode.LEARN) WordStatus.LEARNING else WordStatus.REVIEW
            WordStatus.LEARNING -> WordStatus.LEARNING
            WordStatus.REVIEW -> {
                // A manually added word (no historical error) can graduate back
                // to LEARNING after one successful review. Error words remain in
                // REVIEW until the user explicitly masters them.
                if (state.errorCount == 0) WordStatus.LEARNING else WordStatus.REVIEW
            }
            WordStatus.MASTERED -> WordStatus.MASTERED
        }
        return ReviewDecision(
            status = newStatus,
            errorCount = state.errorCount,
            reviewCount = reviewCount,
            correctCount = state.correctCount + 1,
            correctStreak = newStreak,
            nextReviewAt = now + intervalForCorrectStreak(newStreak),
            lastReviewedAt = now,
            firstLearnedAt = firstLearnedAt
        )
    }

    /**
     * Restores a sensible non-mastered state without erasing counts or review
     * timing. Used when the user un-masters a word.
     */
    fun restoredStatus(errorCount: Int, correctCount: Int): WordStatus = when {
        errorCount > 0 -> WordStatus.REVIEW
        correctCount > 0 -> WordStatus.LEARNING
        else -> WordStatus.NEW
    }
}

data class ReviewSortItem(
    val id: Long,
    val errorCount: Int,
    val nextReviewAt: Long?,
    val createdAt: Long,
    val status: WordStatus,
    val manualReview: Boolean = false
)

object ReviewQueuePolicy {

    fun isEligible(item: ReviewSortItem): Boolean =
        item.status != WordStatus.MASTERED && (item.errorCount > 0 || item.manualReview)

    fun sort(items: List<ReviewSortItem>): List<ReviewSortItem> =
        items.filter(::isEligible).sortedWith(
            compareByDescending<ReviewSortItem> { it.errorCount }
                .thenBy { it.nextReviewAt ?: Long.MIN_VALUE }
                .thenBy { it.createdAt }
                .thenBy { it.id }
        )
}
