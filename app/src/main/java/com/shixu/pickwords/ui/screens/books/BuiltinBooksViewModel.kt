package com.shixu.pickwords.ui.screens.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.builtin.BuiltinBookAlreadyAddedException
import com.shixu.pickwords.data.builtin.BuiltinBookInfo
import com.shixu.pickwords.data.builtin.BuiltinBookRepository
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.di.AppContainer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BuiltinBooksUiState(
    val loading: Boolean = true,
    val books: List<BuiltinBookInfo> = emptyList(),
    val addedNames: Set<String> = emptySet(),
    val addingId: String? = null,
    val error: String? = null
)

sealed interface BuiltinBooksEvent {
    data class Message(val text: String) : BuiltinBooksEvent
}

class BuiltinBooksViewModel(container: AppContainer) : ViewModel() {
    private val repository: BuiltinBookRepository = container.builtinBookRepository
    private val wordRepository: WordRepository = container.wordRepository
    private data class LocalState(
        val loading: Boolean = true,
        val books: List<BuiltinBookInfo> = emptyList(),
        val addingId: String? = null,
        val error: String? = null
    )

    private val local = MutableStateFlow(LocalState())
    private val _events = Channel<BuiltinBooksEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<BuiltinBooksUiState> = combine(
        local,
        wordRepository.observeBooks()
    ) { state, books ->
        BuiltinBooksUiState(
            loading = state.loading,
            books = state.books,
            addedNames = books.map { it.name }.toSet(),
            addingId = state.addingId,
            error = state.error
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        BuiltinBooksUiState()
    )

    init {
        loadCatalog()
    }

    fun loadCatalog() {
        local.value = local.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                val books = repository.catalog()
                local.value = local.value.copy(loading = false, books = books)
            } catch (error: Exception) {
                local.value = local.value.copy(
                    loading = false,
                    error = error.message ?: "读取内置词书失败"
                )
            }
        }
    }

    fun add(book: BuiltinBookInfo) {
        if (local.value.addingId != null) return
        if (book.name in uiState.value.addedNames) return
        local.value = local.value.copy(addingId = book.id, error = null)
        viewModelScope.launch {
            try {
                val result = repository.addBook(book)
                _events.send(
                    BuiltinBooksEvent.Message(
                        "「${result.bookName}」已添加，共 ${result.importedCount} 个单词"
                    )
                )
                local.value = local.value.copy(addingId = null)
            } catch (error: BuiltinBookAlreadyAddedException) {
                _events.send(BuiltinBooksEvent.Message(error.message ?: "这本词书已经添加过了"))
                local.value = local.value.copy(addingId = null)
            } catch (error: Exception) {
                local.value = local.value.copy(
                    addingId = null,
                    error = error.message ?: "添加内置词书失败"
                )
            }
        }
    }

    fun clearError() {
        local.value = local.value.copy(error = null)
    }
}