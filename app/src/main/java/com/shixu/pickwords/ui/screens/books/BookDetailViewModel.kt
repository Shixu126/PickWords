package com.shixu.pickwords.ui.screens.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.BookSummary
import com.shixu.pickwords.model.WordStatus
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BookDetailUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val book: BookSummary? = null,
    val words: List<WordEntity> = emptyList(),
    val query: String = "",
    val statusFilter: WordStatus? = null,
    val selectedIds: Set<Long> = emptySet(),
    val busy: Boolean = false
) {
    val selectionActive: Boolean get() = selectedIds.isNotEmpty()
    val allVisibleSelected: Boolean
        get() = words.isNotEmpty() && words.all { it.id in selectedIds }
}

sealed interface BookDetailEvent {
    data class Message(val text: String) : BookDetailEvent
}

class BookDetailViewModel(
    container: AppContainer,
    private val bookId: Long
) : ViewModel() {
    private val repository: WordRepository = container.wordRepository
    private val query = MutableStateFlow("")
    private val statusFilter = MutableStateFlow<WordStatus?>(null)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val busy = MutableStateFlow(false)
    private val _events = Channel<BookDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val wordsFlow = combine(query, statusFilter) { q, status -> q to status }
        .flatMapLatest { (q, status) -> repository.observeBookWords(bookId, q, status) }

    private val filterState = combine(query, statusFilter, selectedIds, busy) { q, status, selected, isBusy ->
        FilterState(q, status, selected, isBusy)
    }

    val uiState: StateFlow<BookDetailUiState> = combine(
        repository.observeBookSummary(bookId),
        wordsFlow,
        filterState
    ) { book, words, filters ->
        BookDetailUiState(
            loading = false,
            book = book,
            words = words,
            query = filters.query,
            statusFilter = filters.status,
            selectedIds = filters.selected,
            busy = filters.busy
        )
    }
        .catch { error ->
            emit(BookDetailUiState(loading = false, error = error.message ?: "读取单词失败"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookDetailUiState())

    private data class FilterState(
        val query: String,
        val status: WordStatus?,
        val selected: Set<Long>,
        val busy: Boolean
    )

    fun setQuery(value: String) {
        query.value = value
        selectedIds.value = emptySet()
    }

    fun setStatusFilter(status: WordStatus?) {
        statusFilter.value = status
        selectedIds.value = emptySet()
    }

    fun toggleSelection(wordId: Long) {
        val current = selectedIds.value
        selectedIds.value = if (wordId in current) current - wordId else current + wordId
    }

    fun selectAllVisible() {
        val visible = uiState.value.words.map { it.id }.toSet()
        selectedIds.value = if (visible.isNotEmpty() && visible.all { it in selectedIds.value }) {
            emptySet()
        } else {
            visible
        }
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun markMastered() = runBulk("标记为完全学会") { ids ->
        repository.markMastered(ids)
    }

    fun unmarkMastered() = runBulk("取消完全学会") { ids ->
        repository.unmarkMastered(ids)
    }

    fun addToReview() = runBulk("加入复习") { ids ->
        repository.addToReview(ids)
    }

    fun deleteSelected() {
        val ids = selectedIds.value.toList()
        if (ids.isEmpty() || busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                repository.deleteWords(ids)
                selectedIds.value = emptySet()
                _events.send(BookDetailEvent.Message("已删除 ${ids.size} 个单词及相关答题记录"))
            } catch (error: Exception) {
                _events.send(BookDetailEvent.Message(error.message ?: "删除失败"))
            } finally {
                busy.value = false
            }
        }
    }

    private fun runBulk(actionName: String, action: suspend (List<Long>) -> Int) {
        val ids = selectedIds.value.toList()
        if (ids.isEmpty() || busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                val changed = action(ids)
                if (changed > 0) {
                    selectedIds.value = emptySet()
                    _events.send(BookDetailEvent.Message("已将 $changed 个单词$actionName"))
                } else {
                    _events.send(BookDetailEvent.Message("没有需要变更的单词"))
                }
            } catch (error: Exception) {
                _events.send(BookDetailEvent.Message(error.message ?: "${actionName}失败"))
            } finally {
                busy.value = false
            }
        }
    }
}