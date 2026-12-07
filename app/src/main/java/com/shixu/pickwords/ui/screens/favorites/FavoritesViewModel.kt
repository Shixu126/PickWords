package com.shixu.pickwords.ui.screens.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.repository.FavoritesRepository
import com.shixu.pickwords.data.local.WordEntity
import com.shixu.pickwords.di.AppContainer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val words: List<WordEntity> = emptyList(),
    val query: String = "",
    val totalCount: Int = 0,
    val loading: Boolean = true
)

sealed interface FavoritesEvent {
    data class Message(val text: String) : FavoritesEvent
}

class FavoritesViewModel(container: AppContainer) : ViewModel() {
    private val repository: FavoritesRepository = container.favoritesRepository
    private val query = MutableStateFlow("")
    private val _events = Channel<FavoritesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<FavoritesUiState> = combine(
        repository.observeFavoriteWords(),
        query
    ) { words, search ->
        val filtered = if (search.isBlank()) words else words.filter {
            it.term.contains(search.trim(), ignoreCase = true) ||
                it.meaning.contains(search.trim(), ignoreCase = true)
        }
        FavoritesUiState(
            words = filtered,
            query = search,
            totalCount = words.size,
            loading = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        FavoritesUiState()
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun remove(word: WordEntity) {
        viewModelScope.launch {
            try {
                repository.remove(word.id)
                _events.send(FavoritesEvent.Message("「${word.term}」已移出我的重点词书"))
            } catch (error: Exception) {
                _events.send(FavoritesEvent.Message(error.message ?: "移出重点词书失败"))
            }
        }
    }
}
