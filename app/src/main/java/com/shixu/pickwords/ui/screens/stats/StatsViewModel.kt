package com.shixu.pickwords.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.data.repository.StatsRepository
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.domain.StatsCalculator
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.model.DailyAggregate
import com.shixu.pickwords.model.DayActivity
import com.shixu.pickwords.model.HeatmapDay
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class TrendPoint(
    val date: LocalDate,
    val answered: Int,
    val correct: Int
)

data class StatsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val today: DailyAggregate = DailyAggregate(),
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val periodDays: Int = 7,
    val trend: List<TrendPoint> = emptyList(),
    val heatmapDays: List<HeatmapDay> = emptyList(),
    val books: List<BookSummary> = emptyList(),
    val topErrors: List<WordEntity> = emptyList()
)

class StatsViewModel(container: AppContainer) : ViewModel() {
    private val statsRepository: StatsRepository = container.statsRepository
    private val wordRepository: WordRepository = container.wordRepository

    private val today: LocalDate = DateUtils.today()
    private val periodDays = MutableStateFlow(7)

    private val todayFlow = statsRepository.observeToday(today)
    private val studyDaysFlow = statsRepository.observeStudyDays()
    private val booksFlow = wordRepository.observeBookSummaries()
    private val topErrorsFlow = wordRepository.observeTopErrorWords(10)

    private data class BaseData(
        val today: DailyAggregate,
        val studyDays: Set<LocalDate>,
        val books: List<BookSummary>
    )

    private val baseFlow = combine(todayFlow, studyDaysFlow, booksFlow) { todayStat, days, books ->
        BaseData(todayStat, days, books)
    }

    private data class TrendData(val days: Int, val points: List<TrendPoint>)

    private val trendFlow = periodDays.flatMapLatest { days ->
        val start = today.minusDays((days - 1).toLong())
        statsRepository.observeDayActivities(start, today).map { activities ->
            val points = (0 until days).map { offset ->
                val date = start.plusDays(offset.toLong())
                val activity = activities[date]
                TrendPoint(
                    date = date,
                    answered = activity?.answered ?: 0,
                    correct = activity?.correct ?: 0
                )
            }
            TrendData(days, points)
        }
    }

    private val heatmapFlow = statsRepository.observeHeatmapDays(12, today)

    val uiState: StateFlow<StatsUiState> = combine(
        baseFlow,
        trendFlow,
        heatmapFlow,
        topErrorsFlow
    ) { base, trend, heatmap, top ->
        StatsUiState(
            loading = false,
            today = base.today,
            currentStreak = StatsCalculator.currentStreak(base.studyDays, today),
            longestStreak = StatsCalculator.longestStreak(base.studyDays),
            periodDays = trend.days,
            trend = trend.points,
            heatmapDays = heatmap,
            books = base.books,
            topErrors = top
        )
    }
        .catch { error ->
            emit(StatsUiState(loading = false, error = error.message ?: "读取统计数据失败"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    fun setPeriod(days: Int) {
        if (days == 7 || days == 30) periodDays.value = days
    }
}