package com.shixu.pickwords.model

import com.shixu.pickwords.core.DateUtils
import java.time.LocalDate

enum class SummaryPeriod(val days: Int, val label: String) {
    TODAY(1, "今天"),
    LAST_7_DAYS(7, "近 7 天"),
    LAST_30_DAYS(30, "近 30 天");

    fun startDate(endDate: LocalDate = DateUtils.today()): LocalDate =
        endDate.minusDays((days - 1).toLong())
}

data class DailyAnswerPoint(
    val date: LocalDate,
    val answered: Int,
    val correct: Int
)

data class PeriodSummary(
    val period: SummaryPeriod,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val answered: Int,
    val correct: Int,
    val reviewed: Int,
    val newLearned: Int,
    val studyDays: Int,
    val daily: List<DailyAnswerPoint>
) {
    val accuracy: Float
        get() = if (answered <= 0) 0f else correct.toFloat() / answered.toFloat()
}
