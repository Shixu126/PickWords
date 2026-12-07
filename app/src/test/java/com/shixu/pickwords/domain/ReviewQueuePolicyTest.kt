package com.shixu.pickwords.domain

import com.shixu.pickwords.model.WordStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewQueuePolicyTest {

    private fun item(
        id: Long,
        errors: Int,
        next: Long?,
        created: Long = 100L,
        status: WordStatus = WordStatus.REVIEW,
        manual: Boolean = false
    ) = ReviewSortItem(id, errors, next, created, status, manual)

    @Test
    fun reviewQueueSortsByErrorCountThenNextReviewThenCreation() {
        val sorted = ReviewQueuePolicy.sort(
            listOf(
                item(1, 2, 5_000, 20),
                item(2, 5, 9_000, 40),
                item(3, 5, 1_000, 50),
                item(4, 5, 1_000, 10),
                item(5, 1, 1_000, 1)
            )
        )
        assertEquals(listOf(4L, 3L, 2L, 1L, 5L), sorted.map { it.id })
    }

    @Test
    fun masteredWordsAreExcludedFromReview() {
        val mastered = item(9, errors = 100, next = 1, status = WordStatus.MASTERED)
        assertFalse(ReviewQueuePolicy.isEligible(mastered))
        assertTrue(ReviewQueuePolicy.sort(listOf(mastered)).isEmpty())
    }

    @Test
    fun nonErrorWordIsExcludedUnlessManuallyAdded() {
        val clean = item(1, errors = 0, next = 2)
        val manual = item(2, errors = 0, next = 2, manual = true)
        assertFalse(ReviewQueuePolicy.isEligible(clean))
        assertTrue(ReviewQueuePolicy.isEligible(manual))
        assertEquals(listOf(2L), ReviewQueuePolicy.sort(listOf(clean, manual)).map { it.id })
    }
}
