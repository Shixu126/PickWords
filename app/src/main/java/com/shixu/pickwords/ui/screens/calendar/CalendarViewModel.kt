package com.shixu.pickwords.ui.screens.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.data.repository.StatsRepository
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.domain.CalendarCell
import com.shixu.pickwords.domain.DayStudyStat
import com.shixu.pickwords.domain.StatsCalculator
import com.shixu.pickwords.model.DayActivity
import com.shixu.pickwords.model.DayDetail
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CalendarUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val month: YearMonth = YearMonth.now(),
    val today: LocalDate = DateUtils.today(),
    val cells: List<CalendarCell> = emptyList(),
    val monthAnswered: Int = 0,
    val selectedDate: LocalDate? = null,
    val dayLoading: Boolean = false,
    val dayDetail: DayDetail? = null,
    val dayError: String? = null
)

class CalendarViewModel(
    container: AppContainer,
    initialDate: String?
) : ViewModel() {
    private val repository: StatsRepository = container.statsRepository
    private val today = DateUtils.today()
    private val initial = initialDate?.takeIf { it.isNotBlank() }
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    private val month = MutableStateFlow(initial?.let(YearMonth::from) ?: YearMonth.from(today))
    private val selectedDate = MutableStateFlow(initial?.takeIf { !it.isAfter(today) })
    private val dayLoading = MutableStateFlow(false)
    private val dayDetail = MutableStateFlow<DayDetail?>(null)
    private val dayError = MutableStateFlow<String?>(null)
    private var dayJob: Job? = null

    private data class MonthData(
        val month: YearMonth,
        val activities: Map<LocalDate, DayActivity>
    )

    private val monthData = month.flatMapLatest { value ->
        val first = value.atDay(1)
        val last = value.atEndOfMonth()
        repository.observeDayActivities(first, last).map { MonthData(value, it) }
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        monthData,
        selectedDate,
        dayLoading,
        dayDetail,
        dayError
    ) { monthData, selected, loading, detail, error ->
        val stats = monthData.activities.mapValues { (_, activity) ->
            DayStudyStat(
                answered = activity.answered,
                correct = activity.correct,
                reviewed = activity.reviewed,
                newLearned = activity.newLearned
            )
        }
        CalendarUiState(
            loading = false,
            month = monthData.month,
            today = today,
            cells = StatsCalculator.buildMonthCells(monthData.month, stats, today),
            monthAnswered = monthData.activities.values.sumOf { it.answered },
            selectedDate = selected,
            dayLoading = loading,
            dayDetail = detail,
            dayError = error
        )
    }
        .catch { error ->
            emit(
                CalendarUiState(
                    loading = false,
                    error = error.message ?: "读取日历失败"
                )
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CalendarUiState())

    init {
        initial?.takeIf { !it.isAfter(today) }?.let { loadDay(it) }
    }

    fun previousMonth() {
        month.value = month.value.minusMonths(1)
        clearDay()
    }

    fun nextMonth() {
        val next = month.value.plusMonths(1)
        if (next <= YearMonth.from(today)) {
            month.value = next
            clearDay()
        }
    }

    fun goToToday() {
        month.value = YearMonth.from(today)
        selectedDate.value = today
        loadDay(today)
    }

    fun selectDate(date: LocalDate) {
        if (date.isAfter(today)) return
        month.value = YearMonth.from(date)
        selectedDate.value = date
        loadDay(date)
    }

    fun clearDay() {
        dayJob?.cancel()
        selectedDate.value = null
        dayDetail.value = null
        dayError.value = null
        dayLoading.value = false
    }

    private fun loadDay(date: LocalDate) {
        dayJob?.cancel()
        dayLoading.value = true
        dayDetail.value = null
        dayError.value = null
        dayJob = viewModelScope.launch {
            try {
                dayDetail.value = repository.getDayDetail(date)
            } catch (error: Exception) {
                dayError.value = error.message ?: "读取当天记录失败"
            } finally {
                dayLoading.value = false
            }
        }
    }
}
