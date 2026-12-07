package com.shixu.pickwords.ui.screens.books

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.SettingsRepository
import com.shixu.pickwords.data.repository.FavoritesRepository
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.data.transfer.DataTransferRepository
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.BookSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BooksUiState(
    val loading: Boolean = true,
    val books: List<BookSummary> = emptyList(),
    val query: String = "",
    val error: String? = null,
    val favoriteCount: Int = 0
)

enum class ExportKind { SINGLE_BOOK, ALL_BOOKS }

data class PendingExport(
    val kind: ExportKind,
    val bookId: Long?,
    val suggestedName: String
)

sealed interface BooksEvent {
    data class Message(val text: String) : BooksEvent
}

class BooksViewModel(container: AppContainer) : ViewModel() {
    private val wordRepository: WordRepository = container.wordRepository
    private val settingsRepository: SettingsRepository = container.settingsRepository
    private val favoritesRepository: FavoritesRepository = container.favoritesRepository
    private val transferRepository: DataTransferRepository = container.dataTransferRepository
    private val query = MutableStateFlow("")
    private val _pendingExport = MutableStateFlow<PendingExport?>(null)
    val pendingExport: StateFlow<PendingExport?> = _pendingExport
    private val _events = Channel<BooksEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<BooksUiState> = combine(
        wordRepository.observeBookSummaries(),
        query,
        favoritesRepository.observeCount()
    ) { books, search, favoriteCount ->
        val filtered = if (search.isBlank()) books else books.filter {
            it.name.contains(search.trim(), ignoreCase = true) ||
                it.description.contains(search.trim(), ignoreCase = true)
        }
        BooksUiState(
            loading = false,
            books = filtered,
            query = search,
            favoriteCount = favoriteCount
        )
    }
        .catch { error ->
            emit(BooksUiState(loading = false, error = error.message ?: "读取词书失败"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BooksUiState())

    fun setQuery(value: String) {
        query.value = value
    }

    fun createBook(name: String, description: String) {
        viewModelScope.launch {
            try {
                val book = wordRepository.createBook(name, description)
                settingsRepository.setCurrentBookId(book.id)
                _events.send(BooksEvent.Message("词书「${book.name}」已创建"))
            } catch (error: Exception) {
                _events.send(BooksEvent.Message(error.message ?: "创建词书失败"))
            }
        }
    }

    fun updateBook(bookId: Long, name: String, description: String) {
        viewModelScope.launch {
            try {
                wordRepository.updateBookInfo(bookId, name, description)
                _events.send(BooksEvent.Message("词书信息已更新"))
            } catch (error: Exception) {
                _events.send(BooksEvent.Message(error.message ?: "更新词书失败"))
            }
        }
    }

    fun deleteBook(bookId: Long) {
        viewModelScope.launch {
            try {
                val wasCurrent = settingsRepository.snapshot().currentBookId == bookId
                wordRepository.deleteBook(bookId)
                if (wasCurrent) {
                    val remaining = wordRepository.observeBooks().first()
                    settingsRepository.setCurrentBookId(remaining.firstOrNull()?.id)
                }
                _events.send(BooksEvent.Message("词书及其单词、答题记录已删除"))
            } catch (error: Exception) {
                _events.send(BooksEvent.Message(error.message ?: "删除词书失败"))
            }
        }
    }

    fun beginExportBook(book: BookSummary) {
        _pendingExport.value = PendingExport(
            kind = ExportKind.SINGLE_BOOK,
            bookId = book.bookId,
            suggestedName = "拾词-${sanitize(book.name)}-${todayStamp()}.json"
        )
    }

    fun beginExportAll() {
        _pendingExport.value = PendingExport(
            kind = ExportKind.ALL_BOOKS,
            bookId = null,
            suggestedName = "拾词-全部词书-${todayStamp()}.json"
        )
    }

    fun cancelExport() {
        _pendingExport.value = null
    }

    fun completeExport(uri: Uri) {
        val pending = _pendingExport.value ?: return
        _pendingExport.value = null
        viewModelScope.launch {
            try {
                when (pending.kind) {
                    ExportKind.SINGLE_BOOK -> {
                        val bookId = pending.bookId
                            ?: throw IllegalArgumentException("未指定词书")
                        val content = transferRepository.buildSingleBookJson(bookId)
                        transferRepository.writeExport(uri, content)
                    }
                    ExportKind.ALL_BOOKS -> {
                        val content = transferRepository.buildAllBooksJson()
                        transferRepository.writeExport(uri, content)
                    }
                }
                _events.send(BooksEvent.Message("导出完成"))
            } catch (error: Exception) {
                _events.send(BooksEvent.Message(error.message ?: "导出失败"))
            }
        }
    }

    private fun sanitize(value: String): String =
        value.replace(Regex("[/\\\\:*?\"<>|]"), "_").take(40).ifBlank { "词书" }

    private fun todayStamp(): String =
        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
}