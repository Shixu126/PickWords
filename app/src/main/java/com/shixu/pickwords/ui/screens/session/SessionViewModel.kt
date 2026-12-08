package com.shixu.pickwords.ui.screens.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.SettingsRepository
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.data.repository.FavoritesRepository
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.domain.StudyLimits
import com.shixu.pickwords.model.AnswerMode
import com.shixu.pickwords.model.EmptyReason
import com.shixu.pickwords.model.WordStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SessionEvent {
    data class Message(val text: String) : SessionEvent
}

data class SessionFeedback(
    val selectedOption: String,
    val isCorrect: Boolean,
    val correctMeaning: String,
    val newStatus: WordStatus,
    val errorCount: Int
)

data class SessionQuestionState(
    val preparing: Boolean,
    val currentWord: WordEntity?,
    val options: List<String>,
    val isConsolidation: Boolean
)

data class SessionUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val mode: AnswerMode = AnswerMode.LEARN,
    val bookName: String = "",
    val emptyReason: EmptyReason? = null,
    val total: Int = 0,
    val index: Int = 0,
    val currentWord: WordEntity? = null,
    val options: List<String> = emptyList(),
    val isConsolidation: Boolean = false,
    val preparingOptions: Boolean = false,
    val selectedOption: String? = null,
    val feedback: SessionFeedback? = null,
    val submitting: Boolean = false,
    val markingMastered: Boolean = false,
    val completed: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val skippedCount: Int = 0,
    val masteredCount: Int = 0,
    val dailyUsed: Int = 0,
    val dailyLimit: Int = 0,
    val isFavorite: Boolean = false,
    val favoriteBusy: Boolean = false
) {
    val answeredCount: Int get() = correctCount + wrongCount
    val isLastQuestion: Boolean get() = total > 0 && index >= total - 1
    val progress: Float get() = if (total <= 0) 0f else (index + 1f) / total
    val accuracy: Float
        get() = if (answeredCount <= 0) 0f else correctCount.toFloat() / answeredCount
    val modeTitle: String
        get() = if (mode == AnswerMode.LEARN) "学习新词" else "复习旧词"
}

class SessionViewModel(
    container: AppContainer,
    val mode: AnswerMode
) : ViewModel() {
    private val repository = container.wordRepository
    private val favoritesRepository: FavoritesRepository = container.favoritesRepository
    private val settingsRepository: SettingsRepository = container.settingsRepository
    private val _uiState = MutableStateFlow(SessionUiState(mode = mode))
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()
    private val _events = Channel<SessionEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private data class QueueItem(val word: WordEntity, val consolidation: Boolean)

    private var queue: List<QueueItem> = emptyList()
    private var optionsJob: Job? = null
    private var favoriteEpoch = 0
    private var initialized = false

    init {
        loadSession()
    }

    fun loadSession() {
        if (initialized) {
            // A retry rebuilds a safe queue from persisted data. Already saved
            // answers are never rolled back.
            optionsJob?.cancel()
        }
        initialized = true
        _uiState.value = SessionUiState(mode = mode, loading = true)
        viewModelScope.launch {
            try {
                val settings = settingsRepository.snapshot()
                val bookId = settings.currentBookId
                if (bookId == null) {
                    _uiState.value = SessionUiState(
                        mode = mode,
                        loading = false,
                        emptyReason = EmptyReason.NO_BOOK
                    )
                    return@launch
                }
                val book = repository.getBook(bookId)
                if (book == null) {
                    _uiState.value = SessionUiState(
                        mode = mode,
                        loading = false,
                        emptyReason = EmptyReason.NO_BOOK
                    )
                    return@launch
                }

                val items: List<QueueItem>
                var used: Int
                var limit: Int
                var emptyReason: EmptyReason? = null
                when (mode) {
                    AnswerMode.LEARN -> {
                        val plan = repository.buildLearnQueue(bookId, settings.dailyNewLimit)
                        used = plan.usedToday
                        limit = plan.dailyNewLimit
                        items = plan.newWords.map { QueueItem(it, false) } +
                            plan.dueLearningWords.map { QueueItem(it, true) }
                        if (items.isEmpty()) {
                            emptyReason = if (StudyLimits.remaining(plan.dailyNewLimit, plan.usedToday) == 0) {
                                EmptyReason.NEW_LIMIT_REACHED
                            } else {
                                EmptyReason.NO_WORDS
                            }
                        }
                    }
                    AnswerMode.REVIEW -> {
                        val plan = repository.buildReviewQueue(bookId, settings.dailyReviewLimit)
                        used = plan.usedToday
                        limit = plan.dailyReviewLimit
                        items = plan.words.map { QueueItem(it, false) }
                        if (items.isEmpty()) {
                            emptyReason = if (plan.pendingCount <= 0) {
                                EmptyReason.NO_WORDS
                            } else if (StudyLimits.remaining(plan.dailyReviewLimit, plan.usedToday) == 0) {
                                EmptyReason.REVIEW_LIMIT_REACHED
                            } else {
                                EmptyReason.NO_WORDS
                            }
                        }
                    }
                }

                if (items.isEmpty()) {
                    _uiState.value = SessionUiState(
                        mode = mode,
                        loading = false,
                        bookName = book.name,
                        emptyReason = emptyReason,
                        dailyUsed = used,
                        dailyLimit = limit
                    )
                    return@launch
                }

                queue = items
                _uiState.value = SessionUiState(
                    mode = mode,
                    loading = false,
                    bookName = book.name,
                    total = items.size,
                    index = 0,
                    currentWord = items.first().word,
                    isConsolidation = items.first().consolidation,
                    preparingOptions = true,
                    dailyUsed = used,
                    dailyLimit = limit
                )
                refreshFavoriteState(items.first().word.id)
                generateOptionsFor(items.first().word)
            } catch (error: Exception) {
                _uiState.value = SessionUiState(
                    mode = mode,
                    loading = false,
                    error = error.message ?: "无法开始本轮学习"
                )
            }
        }
    }

    private fun generateOptionsFor(word: WordEntity) {
        optionsJob?.cancel()
        optionsJob = viewModelScope.launch {
            try {
                val optionCount = settingsRepository.snapshot().optionCount
                val options = repository.generateOptions(word, optionCount)
                _uiState.value = _uiState.value.copy(
                    options = options,
                    preparingOptions = false
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    preparingOptions = false,
                    error = error.message ?: "无法生成选项"
                )
            }
        }
    }

    fun answer(selectedOption: String) {
        val snapshot = _uiState.value
        val word = snapshot.currentWord ?: return
        if (snapshot.loading || snapshot.completed || snapshot.preparingOptions ||
            snapshot.submitting || snapshot.markingMastered || snapshot.feedback != null
        ) {
            return
        }
        val normalizedSelected = selectedOption.trim()
        val expected = word.meaning.trim()
        val isCorrect = normalizedSelected == expected
        _uiState.value = snapshot.copy(
            submitting = true,
            selectedOption = selectedOption,
            error = null
        )
        viewModelScope.launch {
            try {
                val submission = repository.submitAnswer(
                    wordId = word.id,
                    isCorrect = isCorrect,
                    mode = mode
                )
                val current = _uiState.value
                val newUsed = when {
                    mode == AnswerMode.REVIEW -> current.dailyUsed + 1
                    submission.wasFirstLearn -> current.dailyUsed + 1
                    else -> current.dailyUsed
                }
                _uiState.value = current.copy(
                    submitting = false,
                    feedback = SessionFeedback(
                        selectedOption = selectedOption,
                        isCorrect = isCorrect,
                        correctMeaning = expected,
                        newStatus = submission.newStatus,
                        errorCount = submission.errorCount
                    ),
                    correctCount = current.correctCount + if (isCorrect) 1 else 0,
                    wrongCount = current.wrongCount + if (isCorrect) 0 else 1,
                    dailyUsed = newUsed
                )
            } catch (error: Exception) {
                // Do not fabricate a result. The user can retry by choosing
                // again, or skip this word to move on.
                _uiState.value = _uiState.value.copy(
                    submitting = false,
                    selectedOption = null,
                    error = error.message ?: "提交答案失败，请重试"
                )
            }
        }
    }

    fun markCurrentMastered() {
        val snapshot = _uiState.value
        val word = snapshot.currentWord ?: return
        val feedback = snapshot.feedback
        if (snapshot.loading || snapshot.completed || snapshot.submitting ||
            snapshot.markingMastered || snapshot.preparingOptions ||
            (feedback != null && !feedback.isCorrect)
        ) {
            return
        }
        _uiState.value = snapshot.copy(markingMastered = true, error = null)
        viewModelScope.launch {
            try {
                val changed = repository.markMastered(listOf(word.id))
                val currentIndex = snapshot.index
                val mutableQueue = queue.toMutableList()
                if (currentIndex in mutableQueue.indices &&
                    mutableQueue[currentIndex].word.id == word.id
                ) {
                    mutableQueue.removeAt(currentIndex)
                } else {
                    mutableQueue.removeAll { it.word.id == word.id }
                }
                queue = mutableQueue
                val mastered = snapshot.masteredCount + 1
                _events.send(
                    SessionEvent.Message(
                        if (changed > 0) "已标记为完全学会，本词已从本轮移除"
                        else "本词已经是完全学会状态"
                    )
                )
                if (currentIndex >= queue.size) {
                    _uiState.value = _uiState.value.copy(
                        markingMastered = false,
                        masteredCount = mastered,
                        total = queue.size,
                        index = (queue.size - 1).coerceAtLeast(0),
                        currentWord = null,
                        options = emptyList(),
                        selectedOption = null,
                        feedback = null,
                        preparingOptions = false,
                        completed = true
                    )
                } else {
                    val next = queue[currentIndex]
                    _uiState.value = _uiState.value.copy(
                        markingMastered = false,
                        masteredCount = mastered,
                        total = queue.size,
                        index = currentIndex,
                        currentWord = next.word,
                        options = emptyList(),
                        isConsolidation = next.consolidation,
                        preparingOptions = true,
                        selectedOption = null,
                        feedback = null,
                        error = null,
                        isFavorite = false,
                        favoriteBusy = false
                    )
                    refreshFavoriteState(next.word.id)
                    generateOptionsFor(next.word)
                }
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(markingMastered = false)
                _events.send(SessionEvent.Message(error.message ?: "标记完全学会失败"))
            }
        }
    }

    fun skip() {
        val snapshot = _uiState.value
        if (snapshot.loading || snapshot.completed || snapshot.submitting ||
            snapshot.markingMastered || snapshot.feedback != null || snapshot.preparingOptions
        ) {
            return
        }
        _uiState.value = snapshot.copy(
            skippedCount = snapshot.skippedCount + 1,
            error = null
        )
        advance()
    }

    fun next() {
        val snapshot = _uiState.value
        if (snapshot.feedback == null || snapshot.submitting || snapshot.markingMastered || snapshot.preparingOptions) return
        advance()
    }

    private fun advance() {
        val current = _uiState.value
        val nextIndex = current.index + 1
        if (nextIndex >= queue.size) {
            _uiState.value = current.copy(
                completed = true,
                currentWord = null,
                options = emptyList(),
                selectedOption = null,
                feedback = null,
                preparingOptions = false,
                submitting = false
            )
            return
        }
        val next = queue[nextIndex]
        _uiState.value = current.copy(
            index = nextIndex,
            currentWord = next.word,
            options = emptyList(),
            isConsolidation = next.consolidation,
            preparingOptions = true,
            selectedOption = null,
            feedback = null,
            submitting = false,
            error = null,
            isFavorite = false,
            favoriteBusy = false
        )
        refreshFavoriteState(next.word.id)
        generateOptionsFor(next.word)
    }

    fun toggleCurrentFavorite() {
        val snapshot = _uiState.value
        val word = snapshot.currentWord ?: return
        if (snapshot.favoriteBusy || snapshot.markingMastered) return
        favoriteEpoch++
        _uiState.value = snapshot.copy(favoriteBusy = true)
        viewModelScope.launch {
            try {
                val isFavorite = favoritesRepository.toggle(word.id)
                _uiState.value = _uiState.value.copy(
                    isFavorite = isFavorite,
                    favoriteBusy = false
                )
                _events.send(
                    SessionEvent.Message(
                        if (isFavorite) "已加入我的重点词书"
                        else "已从我的重点词书移除"
                    )
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(favoriteBusy = false)
                _events.send(SessionEvent.Message(error.message ?: "更新重点词书失败"))
            }
        }
    }

    private fun refreshFavoriteState(wordId: Long) {
        val epoch = ++favoriteEpoch
        viewModelScope.launch {
            runCatching { favoritesRepository.isFavorite(wordId) }.onSuccess { isFavorite ->
                if (epoch == favoriteEpoch &&
                    _uiState.value.currentWord?.id == wordId &&
                    !_uiState.value.favoriteBusy
                ) {
                    _uiState.value = _uiState.value.copy(isFavorite = isFavorite)
                }
            }
        }
    }
}