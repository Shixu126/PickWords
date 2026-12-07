package com.shixu.pickwords.ui.screens.my

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.profile.ProfileRepository
import com.shixu.pickwords.data.profile.UserProfile
import com.shixu.pickwords.di.AppContainer
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyUiState(
    val profile: UserProfile = UserProfile(),
    val busy: Boolean = false,
    val error: String? = null
)

sealed interface MyEvent {
    data class Message(val text: String) : MyEvent
}

class MyViewModel(container: AppContainer) : ViewModel() {
    private val repository: ProfileRepository = container.profileRepository
    private val busy = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val _events = Channel<MyEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val uiState: StateFlow<MyUiState> = combine(repository.profile, busy, error) { profile, isBusy, err ->
        MyUiState(profile = profile, busy = isBusy, error = err)
    }
        .catch { err ->
            emit(MyUiState(error = err.message ?: "读取个人资料失败"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MyUiState())

    fun setNickname(value: String) {
        if (busy.value) return
        val nickname = value.trim()
        if (nickname.isEmpty()) {
            viewModelScope.launch { _events.send(MyEvent.Message("昵称不能为空")) }
            return
        }
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try {
                repository.setNickname(nickname)
                _events.send(MyEvent.Message("昵称已更新"))
            } catch (err: Exception) {
                _events.send(MyEvent.Message(err.message ?: "昵称更新失败"))
            } finally {
                busy.value = false
            }
        }
    }

    fun setAvatar(uri: Uri) {
        if (busy.value) return
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try {
                repository.updateAvatar(uri)
                _events.send(MyEvent.Message("头像已更新"))
            } catch (err: Exception) {
                _events.send(MyEvent.Message(err.message ?: "头像更新失败"))
            } finally {
                busy.value = false
            }
        }
    }

    fun removeAvatar() {
        if (busy.value) return
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try {
                repository.removeAvatar()
                _events.send(MyEvent.Message("头像已移除"))
            } catch (err: Exception) {
                _events.send(MyEvent.Message(err.message ?: "移除头像失败"))
            } finally {
                busy.value = false
            }
        }
    }
}
