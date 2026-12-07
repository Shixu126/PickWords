package com.shixu.pickwords.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.core.DateUtils
import com.shixu.pickwords.data.SettingsRepository
import com.shixu.pickwords.data.repository.StatsRepository
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.domain.StatsCalculator
import com.shixu.pickwords.domain.StudyLimits
import com.shixu.pickwords.model.AppSettings
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.model.DailyAggregate
import com.shixu.pickwords.model.RecentAnswer
import com.shixu.pickwords.di.AppContainer
import kotlin.math.min
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val error: String? = null,
    val currentBook: BookSummary? = null,
    val allBooks: List<BookSummary> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val today: DailyAggregate = DailyAggregate(),
    val streakDays: Int = 0,
    val recentAnswers: List<RecentAnswer> = emptyList(),
    val wrongWordCount: Int = 0,
    val dueLearningNow: Int = 0
) {
    val hasBooks: Boolean get() = allBooks.isNotEmpty()
    val newRemaining: Int get() = StudyLimits.remaining(settings.dailyNewLimit, today.newLearned)
    val reviewRemaining: Int get() = StudyLimits.remaining(settings.dailyReviewLimit, today.reviewed)
    val availableNewInBook: Int
        get() = min(newRemaining, currentBook?.newWords ?: 0)
    val canStartLearn: Boolean
        get() = currentBook != null && (availableNewInBook > 0 || dueLearningNow > 0)
    val canStartReview: Boolean
        get() = currentBook != null && (currentBook?.pendingReview ?: 0) > 0 && reviewRemaining > 0
}

private data class DailyPart(
    val today: DailyAggregate,
    val settings: AppSettings
)

private data class LibraryPart(
    val books: List<BookSummary>,
    val settings: AppSettings,
    val recent: List<RecentAnswer>,
    val wrongCount: Int
)

class HomeViewModel(container: AppContainer) : ViewModel() {
    private val wordRepository = container.wordRepository
    private val statsRepository = container.statsRepository
    private val settingsRepository = container.settingsRepository

    private val activeDay = MutableStateFlow(DateUtils.today())
    private val clock = MutableStateFlow(System.currentTimeMillis())

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                clock.value = System.currentTimeMillis()
                val today = DateUtils.today()
                if (activeDay.value != today) activeDay.value = today
            }
        }
        viewModelScope.launch {
            combine(
                wordRepository.observeBooks(),
                settingsRepository.settings
            ) { books, settings -> books to settings.currentBookId }
                .collect { (books, currentId) ->
                    when {
                        books.isEmpty() -> {
                            if (currentId != null) settingsRepository.setCurrentBookId(null)
                        }
                        books.none { it.id == currentId } -> {
                            settingsRepository.setCurrentBookId(books.first().id)
                        }
                    }
                }
        }
    }

    private val todayFlow = activeDay.flatMapLatest { statsRepository.observeToday(it) }

    /**
     * Room flows cannot re-emit just because wall-clock time reached a
     * nextReviewAt. This ticker keeps the due-consolidation entry available so
     * correctly learned words cannot become stuck behind a disabled button.
     */
    private val dueLearningNow = combine(
        settingsRepository.settings,
        clock
    ) { settings, _ -> settings.currentBookId }
        .mapLatest { bookId ->
            if (bookId == null) 0
            else wordRepository.countDueLearningWords(bookId, System.currentTimeMillis())
        }
        .catch { emit(0) }

    private val dailyFlow = combine(todayFlow, settingsRepository.settings) { today, settings ->
        DailyPart(today, settings)
    }

    private val libraryFlow = combine(
        wordRepository.observeBookSummaries(),
        settingsRepository.settings,
        wordRepository.observeRecentAnswers(5),
        wordRepository.observeWrongCount()
    ) { books, settings, recent, wrongCount ->
        LibraryPart(books, settings, recent, wrongCount)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        dailyFlow,
        libraryFlow,
        statsRepository.observeStudyDays(),
        activeDay,
        dueLearningNow
    ) { daily, library, days, todayDate, dueNow ->
        val current = library.books.firstOrNull { it.bookId == library.settings.currentBookId }
            ?: library.books.firstOrNull()
        HomeUiState(
            isLoading = false,
            currentBook = current,
            allBooks = library.books,
            settings = library.settings,
            today = daily.today,
            streakDays = StatsCalculator.currentStreak(days, todayDate),
            recentAnswers = library.recent,
            wrongWordCount = library.wrongCount,
            dueLearningNow = dueNow
        )
    }
        .catch { error ->
            emit(HomeUiState(isLoading = false, error = error.message ?: "读取学习数据失败"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun selectBook(bookId: Long) {
        viewModelScope.launch { settingsRepository.setCurrentBookId(bookId) }
    }
}