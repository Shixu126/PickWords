package com.shixu.pickwords.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SummaryModelsTest {

    @Test
    fun summaryPeriodsCalculateInclusiveRanges() {
        val end = LocalDate.of(2026, 12, 6)
        assertEquals(end, SummaryPeriod.TODAY.startDate(end))
        assertEquals(LocalDate.of(2026, 11, 30), SummaryPeriod.LAST_7_DAYS.startDate(end))
        assertEquals(LocalDate.of(2026, 11, 7), SummaryPeriod.LAST_30_DAYS.startDate(end))
        assertEquals(7, SummaryPeriod.LAST_7_DAYS.days)
    }

    @Test
    fun periodSummaryAccuracyUsesOnlyAnsweredQuestions() {
        val summary = PeriodSummary(
            period = SummaryPeriod.LAST_7_DAYS,
            startDate = LocalDate.of(2026, 11, 30),
            endDate = LocalDate.of(2026, 12, 6),
            answered = 40,
            correct = 31,
            reviewed = 12,
            newLearned = 20,
            studyDays = 5,
            daily = emptyList()
        )
        assertEquals(0.775f, summary.accuracy, 0.0001f)
    }
}
