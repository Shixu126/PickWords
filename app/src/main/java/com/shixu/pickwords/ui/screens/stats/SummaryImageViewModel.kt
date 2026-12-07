package com.shixu.pickwords.ui.screens.stats

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.profile.ProfileRepository
import com.shixu.pickwords.data.repository.StatsRepository
import com.shixu.pickwords.data.summary.GeneratedSummary
import com.shixu.pickwords.data.summary.SummaryImageGenerator
import com.shixu.pickwords.data.summary.SummaryPalette
import com.shixu.pickwords.di.AppContainer
import com.shixu.pickwords.model.SummaryPeriod
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SummaryImageUiState(
    val period: SummaryPeriod = SummaryPeriod.TODAY,
    val generating: Boolean = false,
    val image: Bitmap? = null,
    val file: File? = null,
    val error: String? = null
)

sealed interface SummaryImageEvent {
    data class Message(val text: String) : SummaryImageEvent
}

class SummaryImageViewModel(container: AppContainer) : ViewModel() {
    private val statsRepository: StatsRepository = container.statsRepository
    private val profileRepository: ProfileRepository = container.profileRepository
    private val generator: SummaryImageGenerator = container.summaryImageGenerator
    private val context = container.applicationContext

    private val _uiState = MutableStateFlow(SummaryImageUiState())
    val uiState: StateFlow<SummaryImageUiState> = _uiState.asStateFlow()
    private val _events = Channel<SummaryImageEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private var generationId = 0

    fun open(palette: SummaryPalette) {
        _uiState.value = SummaryImageUiState(period = SummaryPeriod.TODAY)
        generate(palette)
    }

    fun selectPeriod(period: SummaryPeriod, palette: SummaryPalette) {
        if (period == _uiState.value.period && _uiState.value.image != null) return
        _uiState.value = _uiState.value.copy(
            period = period,
            image = null,
            file = null,
            error = null
        )
        generate(palette)
    }

    fun generate(palette: SummaryPalette) {
        val requestedPeriod = _uiState.value.period
        val requestId = ++generationId
        _uiState.value = _uiState.value.copy(generating = true, error = null)
        viewModelScope.launch {
            try {
                val summary = statsRepository.getPeriodSummary(requestedPeriod)
                val calendar = if (requestedPeriod == SummaryPeriod.LAST_30_DAYS) {
                    statsRepository.getHeatmapDays(12, summary.endDate)
                } else {
                    emptyList()
                }
                val profile = profileRepository.snapshot()
                val avatar = profileRepository.loadAvatarBitmap()
                val generated = generator.generate(summary, calendar, profile, avatar, palette)
                if (requestId == generationId && _uiState.value.period == requestedPeriod) {
                    _uiState.value = _uiState.value.copy(
                        generating = false,
                        image = generated.bitmap,
                        file = generated.file,
                        error = null
                    )
                }
            } catch (error: Exception) {
                if (requestId == generationId) {
                    _uiState.value = _uiState.value.copy(
                        generating = false,
                        error = error.message ?: "生成学习总结图片失败"
                    )
                }
            }
        }
    }

    fun saveImage(uri: Uri) {
        val source = _uiState.value.file
        if (source == null || !source.isFile) {
            viewModelScope.launch {
                _events.send(SummaryImageEvent.Message("请先生成学习总结图片"))
            }
            return
        }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { output ->
                        source.inputStream().use { input -> input.copyTo(output) }
                    } ?: throw IllegalArgumentException("无法写入所选位置")
                }
                _events.send(SummaryImageEvent.Message("学习总结图片已保存"))
            } catch (error: Exception) {
                _events.send(SummaryImageEvent.Message(error.message ?: "保存图片失败"))
            }
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}