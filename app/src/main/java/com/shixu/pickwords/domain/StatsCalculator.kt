package com.shixu.pickwords.domain

import java.time.LocalDate
import java.time.YearMonth

data class DayStudyStat(
    val answered: Int = 0,
    val correct: Int = 0,
    val reviewed: Int = 0,
    val newLearned: Int = 0
) {
    val accuracy: Float
        get() = if (answered <= 0) 0f else correct.toFloat() / answered.toFloat()
}

data class CalendarCell(
    val date: LocalDate?,
    val stat: DayStudyStat?,
    val isToday: Boolean,
    val isFuture: Boolean
)

object StatsCalculator {

    fun accuracy(correct: Int, answered: Int): Float =
        if (answered <= 0) 0f else correct.toFloat() / answered.toFloat()

    /**
     * A day counts as a study day only when at least one answer was submitted.
     * Before the user studies today, yesterday's streak is still alive.
     */
    fun currentStreak(studyDays: Set<LocalDate>, today: LocalDate): Int {
        var cursor = when {
            today in studyDays -> today
            today.minusDays(1) in studyDays -> today.minusDays(1)
            else -> return 0
        }
        var count = 0
        while (cursor in studyDays) {
            count++
            cursor = cursor.minusDays(1)
        }
        return count
    }

    fun longestStreak(studyDays: Set<LocalDate>): Int {
        if (studyDays.isEmpty()) return 0
        val sorted = studyDays.sorted()
        var longest = 1
        var current = 1
        for (i in 1 until sorted.size) {
            current = if (sorted[i] == sorted[i - 1].plusDays(1)) current + 1 else 1
            if (current > longest) longest = current
        }
        return longest
    }

    /**
     * Generates a stable six-row (or five/six week) calendar grid with Monday
     * as the first day of the week. Missing days are represented as blank cells.
     */
    fun buildMonthCells(
        month: YearMonth,
        statsByDate: Map<LocalDate, DayStudyStat>,
        today: LocalDate = LocalDate.now()
    ): List<CalendarCell> {
        val first = month.atDay(1)
        val leading = first.dayOfWeek.value - 1
        val cells = mutableListOf<CalendarCell>()
        repeat(leading) {
            cells += CalendarCell(date = null, stat = null, isToday = false, isFuture = false)
        }
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            cells += CalendarCell(
                date = date,
                stat = statsByDate[date],
                isToday = date == today,
                isFuture = date.isAfter(today)
            )
        }
        while (cells.size % 7 != 0) {
            cells += CalendarCell(date = null, stat = null, isToday = false, isFuture = false)
        }
        return cells
    }

    fun heatLevel(answered: Int): Int = when {
        answered <= 0 -> 0
        answered <= 5 -> 1
        answered <= 15 -> 2
        answered <= 30 -> 3
        else -> 4
    }
}
