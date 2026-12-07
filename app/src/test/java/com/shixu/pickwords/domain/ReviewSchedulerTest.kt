package com.shixu.pickwords.domain

import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.WordStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewSchedulerTest {

    private val now = 1_700_000_000_000L

    private fun state(
        status: WordStatus = WordStatus.NEW,
        errorCount: Int = 0,
        reviewCount: Int = 0,
        correctCount: Int = 0,
        correctStreak: Int = 0
    ) = ReviewWordState(
        status = status,
        errorCount = errorCount,
        reviewCount = reviewCount,
        correctCount = correctCount,
        correctStreak = correctStreak,
        nextReviewAt = null,
        lastReviewedAt = null,
        firstLearnedAt = null
    )

    @Test
    fun wrongAnswerIncrementsErrorAndSchedulesTenMinutes() {
        val result = ReviewScheduler.apply(state(), false, AnswerMode.LEARN, now)
        assertEquals(1, result.errorCount)
        assertEquals(WordStatus.REVIEW, result.status)
        assertEquals(now + WRONG_RETRY_MILLIS, result.nextReviewAt)
        assertEquals(now, result.lastReviewedAt)
        assertEquals(now, result.firstLearnedAt)
    }

    @Test
    fun wrongAnswerResetsCorrectStreak() {
        val result = ReviewScheduler.apply(
            state(status = WordStatus.LEARNING, correctStreak = 5, correctCount = 5),
            isCorrect = false,
            mode = AnswerMode.LEARN,
            now = now
        )
        assertEquals(0, result.correctStreak)
        assertEquals(5, result.correctCount)
        assertEquals(WordStatus.REVIEW, result.status)
    }

    @Test
    fun correctAnswerIncrementsStreakAndCorrectCount() {
        val result = ReviewScheduler.apply(
            state(status = WordStatus.NEW),
            isCorrect = true,
            mode = AnswerMode.LEARN,
            now = now
        )
        assertEquals(1, result.correctCount)
        assertEquals(1, result.correctStreak)
        assertEquals(WordStatus.LEARNING, result.status)
        assertEquals(now + 10L * 60L * 1000L, result.nextReviewAt)
    }

    @Test
    fun correctAnswerUsesRequiredSpacedIntervals() {
        assertEquals(10L * 60L * 1000L, ReviewScheduler.intervalForCorrectStreak(1))
        assertEquals(DAY_MILLIS, ReviewScheduler.intervalForCorrectStreak(2))
        assertEquals(2L * DAY_MILLIS, ReviewScheduler.intervalForCorrectStreak(3))
        assertEquals(3L * DAY_MILLIS, ReviewScheduler.intervalForCorrectStreak(4))
        assertEquals(3L * DAY_MILLIS, ReviewScheduler.intervalForCorrectStreak(9))
    }

    @Test
    fun reviewCountOnlyIncrementsInReviewMode() {
        val learn = ReviewScheduler.apply(state(), true, AnswerMode.LEARN, now)
        val review = ReviewScheduler.apply(
            state(status = WordStatus.REVIEW, errorCount = 1, reviewCount = 3),
            true,
            AnswerMode.REVIEW,
            now
        )
        assertEquals(0, learn.reviewCount)
        assertEquals(4, review.reviewCount)
    }

    @Test
    fun answeringNeverAutomaticallyMastersAWord() {
        var current = state(status = WordStatus.REVIEW, errorCount = 1)
        repeat(10) {
            val decision = ReviewScheduler.apply(current, true, AnswerMode.REVIEW, now + it * 1000L)
            assertTrue(decision.status != WordStatus.MASTERED)
            current = current.copy(
                status = decision.status,
                errorCount = decision.errorCount,
                reviewCount = decision.reviewCount,
                correctCount = decision.correctCount,
                correctStreak = decision.correctStreak,
                nextReviewAt = decision.nextReviewAt,
                lastReviewedAt = decision.lastReviewedAt,
                firstLearnedAt = decision.firstLearnedAt
            )
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun masteredWordCannotBeChangedByAnswering() {
        ReviewScheduler.apply(
            state(status = WordStatus.MASTERED),
            isCorrect = true,
            mode = AnswerMode.REVIEW,
            now = now
        )
    }

    @Test
    fun unmasteringRestoresStatusFromHistory() {
        assertEquals(WordStatus.REVIEW, ReviewScheduler.restoredStatus(2, 7))
        assertEquals(WordStatus.LEARNING, ReviewScheduler.restoredStatus(0, 7))
        assertEquals(WordStatus.NEW, ReviewScheduler.restoredStatus(0, 0))
    }
}
