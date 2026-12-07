package com.shixu.pickwords.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyLimitsTest {

    @Test
    fun newWordBudgetStopsAtTheDailyLimit() {
        assertEquals(20, StudyLimits.remaining(20, 0))
        assertEquals(0, StudyLimits.remaining(20, 20))
        assertEquals(0, StudyLimits.remaining(20, 25))
        assertTrue(StudyLimits.isNewLimitReached(20, 20))
        assertFalse(StudyLimits.isNewLimitReached(20, 19))
    }

    @Test
    fun reviewBudgetIsIndependentFromNewWordBudget() {
        val newRemaining = StudyLimits.remaining(15, 12)
        val reviewRemaining = StudyLimits.remaining(10, 9)
        assertEquals(3, newRemaining)
        assertEquals(1, reviewRemaining)
        assertFalse(StudyLimits.isReviewLimitReached(10, 9))
        assertTrue(StudyLimits.isReviewLimitReached(10, 10))
    }

    @Test
    fun zeroLimitDisablesTheCorrespondingDailyPlan() {
        assertTrue(StudyLimits.isNewLimitReached(0, 0))
        assertEquals(0, StudyLimits.remaining(0, 0))
        assertEquals(1f, StudyLimits.newProgress(0, 5), 0.0001f)
    }

    @Test
    fun progressIsClampedForDisplay() {
        assertEquals(0.5f, StudyLimits.newProgress(20, 10), 0.0001f)
        assertEquals(1f, StudyLimits.reviewProgress(10, 30), 0.0001f)
    }
}
