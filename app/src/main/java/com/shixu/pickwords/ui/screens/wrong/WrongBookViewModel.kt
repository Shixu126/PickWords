package com.shixu.pickwords.ui.screens.wrong

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.local.WordBookEntity
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.di.AppContainer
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

data class WrongBookUiState(
    val loading: Boolean = true,
    val books: List<WordBookEntity> = emptyList(),
    val words: List<WordEntity> = emptyList(),
    val query: String = "",
    val bookFilter: Long? = null,
    val statusFilter: WordStatus? = null,
    val selectedIds: Set<Long> = emptySet(),
    val selectionMode: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null
) {
    val allVisibleSelected: Boolean
        get() = words.isNotEmpty() && words.all { it.id in selectedIds }
}

sealed interface WrongBookEvent {
    data class Message(val text: String) : WrongBookEvent
}

class WrongBookViewModel(container: AppContainer) : ViewModel() {
    private val repository: WordRepository = container.wordRepository
    private val query = MutableStateFlow("")
    private val bookFilter = MutableStateFlow<Long?>(null)
    private val statusFilter = MutableStateFlow<WordStatus?>(null)
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val selectionMode = MutableStateFlow(false)
    private val busy = MutableStateFlow(false)
    private val _events = Channel<WrongBookEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val wordsFlow = combine(query, bookFilter, statusFilter) { q, bookId, status ->
        Triple(q, bookId, status)
    }.flatMapLatest { (q, bookId, status) ->
        repository.observeWrongWords(bookId, q, status)
    }

    private val filterState = combine(
        query,
        bookFilter,
        statusFilter,
        selectedIds,
        selectionMode,
        busy
    ) { values ->
        FilterState(
            query = values[0] as String,
            bookId = values[1] as Long?,
            status = values[2] as WordStatus?,
            selected = values[3] as Set<Long>,
            selectionMode = values[4] as Boolean,
            busy = values[5] as Boolean
        )
    }

    val uiState: StateFlow<WrongBookUiState> = combine(
        wordsFlow,
        repository.observeBooks(),
        filterState
    ) { words, books, filters ->
        WrongBookUiState(
            loading = false,
            books = books,
            words = words,
            query = filters.query,
            bookFilter = filters.bookId,
            statusFilter = filters.status,
            selectedIds = filters.selected,
            selectionMode = filters.selectionMode,
            busy = filters.busy
        )
    }
        .catch { error ->
            emit(WrongBookUiState(loading = false, error = error.message ?: "读取错词失败"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WrongBookUiState())

    private data class FilterState(
        val query: String,
        val bookId: Long?,
        val status: WordStatus?,
        val selected: Set<Long>,
        val selectionMode: Boolean,
        val busy: Boolean
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setBookFilter(bookId: Long?) {
        bookFilter.value = bookId
    }

    fun setStatusFilter(status: WordStatus?) {
        statusFilter.value = status
    }

    fun enterSelection() {
        selectionMode.value = true
    }

    fun exitSelection() {
        selectionMode.value = false
        selectedIds.value = emptySet()
    }

    fun toggleSelection(wordId: Long) {
        val current = selectedIds.value
        selectedIds.value = if (wordId in current) current - wordId else current + wordId
        selectionMode.value = true
    }

    fun selectAllVisible() {
        val visible = uiState.value.words.map { it.id }.toSet()
        selectedIds.value = if (visible.isNotEmpty() && visible.all { it in selectedIds.value }) {
            emptySet()
        } else {
            visible
        }
    }

    fun markMastered() = runBulk("已标记") { ids ->
        repository.markMastered(ids)
    }

    fun unmarkMastered() = runBulk("已取消完全学会") { ids ->
        repository.unmarkMastered(ids)
    }

    fun addToReview() = runBulk("已加入复习") { ids ->
        repository.addToReview(ids)
    }

    private fun runBulk(resultLabel: String, action: suspend (List<Long>) -> Int) {
        val ids = selectedIds.value.toList()
        if (ids.isEmpty() || busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                val changed = action(ids)
                if (changed > 0) {
                    _events.send(WrongBookEvent.Message("$resultLabel $changed 个单词"))
                    selectedIds.value = emptySet()
                    selectionMode.value = false
                } else {
                    _events.send(WrongBookEvent.Message("没有可变更的单词"))
                }
            } catch (error: Exception) {
                _events.send(WrongBookEvent.Message(error.message ?: "操作失败"))
            } finally {
                busy.value = false
            }
        }
    }
}
