package com.shixu.pickwords.domain

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsCalculatorTest {

    @Test
    fun accuracyHandlesEmptyAndNormalData() {
        assertEquals(0f, StatsCalculator.accuracy(0, 0), 0.0001f)
        assertEquals(0.75f, StatsCalculator.accuracy(3, 4), 0.0001f)
    }

    @Test
    fun currentStreakIncludesYesterdayWhenTodayHasNoAnswerYet() {
        val today = LocalDate.of(2026, 12, 6)
        val days = setOf(today.minusDays(1), today.minusDays(2), today.minusDays(3))
        assertEquals(3, StatsCalculator.currentStreak(days, today))
    }

    @Test
    fun currentStreakIsZeroWhenLastStudyWasTwoDaysAgo() {
        val today = LocalDate.of(2026, 12, 6)
        val days = setOf(today.minusDays(2), today.minusDays(3))
        assertEquals(0, StatsCalculator.currentStreak(days, today))
    }

    @Test
    fun longestStreakFindsTheLongestRun() {
        val days = setOf(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 2),
            LocalDate.of(2026, 1, 4),
            LocalDate.of(2026, 1, 5),
            LocalDate.of(2026, 1, 6)
        )
        assertEquals(3, StatsCalculator.longestStreak(days))
    }

    @Test
    fun calendarCellsStartOnMondayAndMarkFutureDays() {
        val month = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 6)
        val cells = StatsCalculator.buildMonthCells(month, emptyMap(), today)
        assertEquals(0, cells.size % 7)
        assertNull(cells.first().date) // 2026-12-01 is Tuesday
        val firstDate = cells.first { it.date != null }.date
        assertEquals(LocalDate.of(2026, 12, 1), firstDate)
        assertTrue(cells.first { it.date == today }.isToday)
        assertTrue(cells.first { it.date == LocalDate.of(2026, 12, 7) }.isFuture)
        assertEquals(31, cells.count { it.date != null })
    }

    @Test
    fun calendarIncludesRealDailyStatsOnly() {
        val month = YearMonth.of(2026, 12)
        val day = LocalDate.of(2026, 12, 4)
        val stat = DayStudyStat(answered = 12, correct = 9, reviewed = 5, newLearned = 3)
        val cells = StatsCalculator.buildMonthCells(month, mapOf(day to stat), day)
        val cell = cells.first { it.date == day }
        assertEquals(12, cell.stat?.answered)
        assertEquals(3, cell.stat?.newLearned)
        assertNull(cells.first { it.date == LocalDate.of(2026, 12, 5) }.stat)
    }

    @Test
    fun heatLevelsUseAnswerVolumeThresholds() {
        assertEquals(0, StatsCalculator.heatLevel(0))
        assertEquals(1, StatsCalculator.heatLevel(1))
        assertEquals(2, StatsCalculator.heatLevel(15))
        assertEquals(3, StatsCalculator.heatLevel(30))
        assertEquals(4, StatsCalculator.heatLevel(31))
    }
}
