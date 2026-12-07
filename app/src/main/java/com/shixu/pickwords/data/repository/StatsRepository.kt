package com.shixu.pickwords.data.repository

import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.data.local.PickWordsDatabase
import com.shixu.pickwords.model.DailyAggregate
import com.shixu.pickwords.model.DayActivity
import com.shixu.pickwords.model.DayDetail
import com.shixu.pickwords.model.DailyAnswerPoint
import com.shixu.pickwords.model.DayWord
import com.shixu.pickwords.model.HeatmapDay
import com.shixu.pickwords.model.PeriodSummary
import com.shixu.pickwords.model.SummaryPeriod
import com.shixu.pickwords.domain.StatsCalculator
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class StatsRepository(database: PickWordsDatabase) {

    private val answerDao = database.answerRecordDao()

    fun observeToday(date: LocalDate = DateUtils.today()): Flow<DailyAggregate> {
        val start = DateUtils.startOfDay(date)
        val end = DateUtils.endOfDayExclusive(date)
        return combine(
            answerDao.observeAggregate(start, end),
            answerDao.observeNewLearned(start, end)
        ) { aggregate, newLearned ->
            DailyAggregate(
                answered = aggregate.answered,
                correct = aggregate.correct,
                reviewed = aggregate.reviewed,
                newLearned = newLearned
            )
        }
    }

    fun observeDayActivities(startDate: LocalDate, endDate: LocalDate): Flow<Map<LocalDate, DayActivity>> {
        val start = DateUtils.startOfDay(startDate)
        val end = DateUtils.endOfDayExclusive(endDate)
        return combine(
            answerDao.observeDailyAggregates(start, end),
            answerDao.observeNewLearnedByDay(start, end)
        ) { aggregates, newLearned ->
            val newByDay = newLearned.associate { it.day to it.newLearned }
            val result = linkedMapOf<LocalDate, DayActivity>()
            aggregates.forEach { row ->
                val date = runCatching { LocalDate.parse(row.day) }.getOrNull() ?: return@forEach
                result[date] = DayActivity(
                    date = date,
                    answered = row.answered,
                    correct = row.correct,
                    reviewed = row.reviewed,
                    newLearned = newByDay[row.day] ?: 0
                )
            }
            // A newly learned word always produces an answer record, but keep
            // this fallback for restored or migrated databases.
            newByDay.forEach { (day, count) ->
                val date = runCatching { LocalDate.parse(day) }.getOrNull() ?: return@forEach
                if (date !in result) {
                    result[date] = DayActivity(date = date, newLearned = count)
                }
            }
            result
        }
    }

    fun observeStudyDays(): Flow<Set<LocalDate>> =
        answerDao.observeStudyDays().map { rows ->
            rows.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        }

    fun observeHeatmapDays(
        weeks: Int = 12,
        endDate: LocalDate = DateUtils.today()
    ): Flow<List<HeatmapDay>> {
        val dates = DateUtils.heatmapDates(weeks, endDate)
        return observeDayActivities(dates.first(), endDate).map { activities ->
            dates.map { date ->
                val answered = activities[date]?.answered ?: 0
                HeatmapDay(
                    date = date,
                    answered = answered,
                    level = StatsCalculator.heatLevel(answered),
                    isFuture = date.isAfter(endDate)
                )
            }
        }
    }

    suspend fun getHeatmapDays(
        weeks: Int = 12,
        endDate: LocalDate = DateUtils.today()
    ): List<HeatmapDay> = observeHeatmapDays(weeks, endDate).first()

    suspend fun getDayDetail(date: LocalDate): DayDetail {
        val start = DateUtils.startOfDay(date)
        val end = DateUtils.endOfDayExclusive(date)
        val aggregate = answerDao.getAggregate(start, end)
        val newLearned = answerDao.getNewLearnedCount(start, end)
        val words = answerDao.getDayWords(start, end).map { row ->
            DayWord(
                wordId = row.wordId,
                term = row.term,
                meaning = row.meaning,
                phonetic = row.phonetic,
                currentStatus = row.currentStatus,
                errorCount = row.errorCount,
                attempts = row.attempts,
                correct = row.correct,
                lastAnsweredAt = row.lastAnsweredAt
            )
        }
        return DayDetail(
            date = date,
            answered = aggregate.answered,
            correct = aggregate.correct,
            reviewed = aggregate.reviewed,
            newLearned = newLearned,
            words = words
        )
    }

    suspend fun getPeriodSummary(
        period: SummaryPeriod,
        endDate: LocalDate = DateUtils.today()
    ): PeriodSummary {
        val startDate = period.startDate(endDate)
        val start = DateUtils.startOfDay(startDate)
        val end = DateUtils.endOfDayExclusive(endDate)
        val aggregate = answerDao.getAggregate(start, end)
        val newLearned = answerDao.getNewLearnedCount(start, end)
        val rows = answerDao.observeDailyAggregates(start, end).first()
        val byDay = rows.associateBy { it.day }
        val daily = (0 until period.days).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            val row = byDay[date.toString()]
            DailyAnswerPoint(
                date = date,
                answered = row?.answered ?: 0,
                correct = row?.correct ?: 0
            )
        }
        return PeriodSummary(
            period = period,
            startDate = startDate,
            endDate = endDate,
            answered = aggregate.answered,
            correct = aggregate.correct,
            reviewed = aggregate.reviewed,
            newLearned = newLearned,
            studyDays = daily.count { it.answered > 0 },
            daily = daily
        )
    }

    suspend fun getTodayAggregate(date: LocalDate = DateUtils.today()): DailyAggregate {
        val start = DateUtils.startOfDay(date)
        val end = DateUtils.endOfDayExclusive(date)
        val aggregate = answerDao.getAggregate(start, end)
        return DailyAggregate(
            answered = aggregate.answered,
            correct = aggregate.correct,
            reviewed = aggregate.reviewed,
            newLearned = answerDao.getNewLearnedCount(start, end)
        )
    }

}