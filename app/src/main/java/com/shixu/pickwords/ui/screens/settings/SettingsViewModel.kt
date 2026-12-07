package com.shixu.pickwords.ui.screens.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.SettingsRepository
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.data.transfer.DataTransferRepository
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.AppSettings
import com.shixu.pickwords.model.ColorStyle
import com.shixu.pickwords.model.ThemeMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SettingsEvent {
    data class Message(val text: String) : SettingsEvent
}

class SettingsViewModel(container: AppContainer) : ViewModel() {
    private val settingsRepository: SettingsRepository = container.settingsRepository
    private val wordRepository: WordRepository = container.wordRepository
    private val transferRepository: DataTransferRepository = container.dataTransferRepository
    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setDailyNewLimit(value: Int) {
        viewModelScope.launch {
            try {
                settingsRepository.setDailyNewLimit(value)
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "保存设置失败"))
            }
        }
    }

    fun setDailyReviewLimit(value: Int) {
        viewModelScope.launch {
            try {
                settingsRepository.setDailyReviewLimit(value)
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "保存设置失败"))
            }
        }
    }

    fun setOptionCount(value: Int) {
        viewModelScope.launch {
            try {
                settingsRepository.setOptionCount(value)
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "保存设置失败"))
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            try {
                settingsRepository.setThemeMode(mode)
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "保存外观设置失败"))
            }
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.setDynamicColor(enabled)
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "保存外观设置失败"))
            }
        }
    }

    fun setColorStyle(style: ColorStyle) {
        viewModelScope.launch {
            try {
                settingsRepository.setColorStyle(style)
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "保存取色方案失败"))
            }
        }
    }

    fun exportBackup(uri: Uri) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                transferRepository.exportFullBackup(uri)
                _events.send(SettingsEvent.Message("完整备份已导出"))
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "导出备份失败"))
            } finally {
                _busy.value = false
            }
        }
    }

    fun restoreBackup(uri: Uri) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                val summary = transferRepository.restoreFullBackup(uri)
                _events.send(
                    SettingsEvent.Message(
                        "备份已恢复：${summary.books} 本词书、${summary.words} 个单词、${summary.records} 条答题记录"
                    )
                )
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "恢复备份失败，原有数据未改变"))
            } finally {
                _busy.value = false
            }
        }
    }

    fun clearLearningRecords() {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                wordRepository.clearLearningRecords()
                _events.send(SettingsEvent.Message("学习记录已清空，单词状态和学习进度保留"))
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "清空学习记录失败"))
            } finally {
                _busy.value = false
            }
        }
    }

    fun resetLearningProgress() {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                wordRepository.resetLearningProgress()
                _events.send(SettingsEvent.Message("学习进度已重置，所有单词恢复为未学习"))
            } catch (error: Exception) {
                _events.send(SettingsEvent.Message(error.message ?: "重置学习进度失败"))
            } finally {
                _busy.value = false
            }
        }
    }
}