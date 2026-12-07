package com.shixu.pickwords.ui.screens.word

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.local.AnswerRecordEntity
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.WordStatus
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class WordDetailUiState(
    val loading: Boolean = true,
    val missing: Boolean = false,
    val word: WordEntity? = null,
    val bookName: String = "",
    val records: List<AnswerRecordEntity> = emptyList(),
    val busy: Boolean = false,
    val error: String? = null
)

sealed interface WordDetailEvent {
    data class Message(val text: String) : WordDetailEvent
    data object Saved : WordDetailEvent
    data object Deleted : WordDetailEvent
}

class WordDetailViewModel(
    container: AppContainer,
    private val wordId: Long
) : ViewModel() {
    private val repository: WordRepository = container.wordRepository
    private val _uiState = MutableStateFlow(WordDetailUiState())
    val uiState: StateFlow<WordDetailUiState> = _uiState.asStateFlow()
    private val _events = Channel<WordDetailEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val bookNames = mutableMapOf<Long, String>()

    init {
        viewModelScope.launch {
            combine(
                repository.observeWord(wordId),
                repository.observeAnswerRecords(wordId)
            ) { word, records -> word to records }
                .collect { (word, records) ->
                    if (word == null) {
                        _uiState.value = _uiState.value.copy(
                            loading = false,
                            missing = true,
                            word = null
                        )
                    } else {
                        val bookName = bookNames[word.bookId] ?: run {
                            val name = repository.getBook(word.bookId)?.name ?: "未知词书"
                            bookNames[word.bookId] = name
                            name
                        }
                        _uiState.value = _uiState.value.copy(
                            loading = false,
                            missing = false,
                            word = word,
                            bookName = bookName,
                            records = records
                        )
                    }
                }
        }
    }

    fun toggleMastered() {
        val word = _uiState.value.word ?: return
        if (_uiState.value.busy) return
        _uiState.value = _uiState.value.copy(busy = true)
        viewModelScope.launch {
            try {
                if (word.status == WordStatus.MASTERED) {
                    repository.unmarkMastered(listOf(word.id))
                    _events.send(WordDetailEvent.Message("已取消完全学会，学习状态已恢复"))
                } else {
                    repository.markMastered(listOf(word.id))
                    _events.send(WordDetailEvent.Message("已标记为完全学会"))
                }
            } catch (error: Exception) {
                _events.send(WordDetailEvent.Message(error.message ?: "操作失败，请重试"))
            } finally {
                _uiState.value = _uiState.value.copy(busy = false)
            }
        }
    }

    fun addToReview() {
        val word = _uiState.value.word ?: return
        if (_uiState.value.busy) return
        if (word.status == WordStatus.MASTERED) {
            viewModelScope.launch {
                _events.send(WordDetailEvent.Message("请先取消完全学会，再加入复习"))
            }
            return
        }
        _uiState.value = _uiState.value.copy(busy = true)
        viewModelScope.launch {
            try {
                val changed = repository.addToReview(listOf(word.id))
                _events.send(
                    WordDetailEvent.Message(
                        if (changed > 0) "已加入复习队列" else "该单词已在复习队列中"
                    )
                )
            } catch (error: Exception) {
                _events.send(WordDetailEvent.Message(error.message ?: "加入复习失败"))
            } finally {
                _uiState.value = _uiState.value.copy(busy = false)
            }
        }
    }

    fun saveWord(term: String, meaning: String, phonetic: String, tags: String) {
        val word = _uiState.value.word ?: return
        if (_uiState.value.busy) return
        _uiState.value = _uiState.value.copy(busy = true)
        viewModelScope.launch {
            try {
                repository.updateWordDetails(word.id, term, meaning, phonetic, tags)
                _events.send(WordDetailEvent.Saved)
                _events.send(WordDetailEvent.Message("单词已更新"))
            } catch (error: Exception) {
                _events.send(WordDetailEvent.Message(error.message ?: "保存失败"))
            } finally {
                _uiState.value = _uiState.value.copy(busy = false)
            }
        }
    }

    fun deleteWord() {
        val word = _uiState.value.word ?: return
        if (_uiState.value.busy) return
        _uiState.value = _uiState.value.copy(busy = true)
        viewModelScope.launch {
            try {
                repository.deleteWord(word.id)
                _events.send(WordDetailEvent.Deleted)
            } catch (error: Exception) {
                _events.send(WordDetailEvent.Message(error.message ?: "删除失败"))
                _uiState.value = _uiState.value.copy(busy = false)
            }
        }
    }
}
