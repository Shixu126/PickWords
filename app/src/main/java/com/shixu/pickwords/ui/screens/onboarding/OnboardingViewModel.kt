package com.shixu.pickwords.ui.screens.onboarding

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.profile.ProfileRepository
import com.shixu.pickwords.data.profile.UserProfile
import com.shixu.pickwords.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val profile: UserProfile = UserProfile(),
    val selectedColor: Long? = null,
    val busy: Boolean = false,
    val error: String? = null
) {
    val hasAvatar: Boolean get() = selectedColor != null || profile.avatarPath != null

    fun canFinish(nickname: String): Boolean =
        nickname.isNotBlank() && hasAvatar && !busy
}

class OnboardingViewModel(container: AppContainer) : ViewModel() {
    private val repository: ProfileRepository = container.profileRepository
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val profile = repository.snapshot()
            _uiState.value = _uiState.value.copy(
                profile = profile,
                selectedColor = if (profile.avatarPath == null) profile.avatarColor else null
            )
        }
    }

    fun chooseColor(color: Long) {
        val state = _uiState.value
        if (state.busy) return
        _uiState.value = state.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                if (state.profile.avatarPath != null) repository.removeAvatar()
                repository.setAvatarColor(color)
                _uiState.value = _uiState.value.copy(
                    profile = _uiState.value.profile.copy(
                        avatarPath = null,
                        avatarColor = color
                    ),
                    selectedColor = color,
                    busy = false
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    error = error.message ?: "设置头像失败"
                )
            }
        }
    }

    fun choosePhoto(uri: Uri) {
        val state = _uiState.value
        if (state.busy) return
        _uiState.value = state.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val updated = repository.updateAvatar(uri)
                repository.setAvatarColor(null)
                _uiState.value = _uiState.value.copy(
                    profile = updated.copy(avatarColor = null),
                    selectedColor = null,
                    busy = false
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    error = error.message ?: "头像读取失败"
                )
            }
        }
    }

    fun finish(nickname: String, agreementAccepted: Boolean) {
        val state = _uiState.value
        if (state.busy) return
        if (!state.canFinish(nickname)) {
            _uiState.value = state.copy(
                error = when {
                    nickname.isBlank() -> "请先填写昵称"
                    !state.hasAvatar -> "请先选择或设置头像"
                    else -> "请稍后再试"
                }
            )
            return
        }
        _uiState.value = state.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                repository.completeOnboarding(
                    nickname = nickname,
                    avatarColor = if (state.profile.avatarPath != null) null else state.selectedColor,
                    agreementAccepted = agreementAccepted
                )
                // MainActivity observes onboardingCompleted and swaps to the app.
                _uiState.value = _uiState.value.copy(busy = false)
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    error = error.message ?: "完成设置失败，请重试"
                )
            }
        }
    }
}