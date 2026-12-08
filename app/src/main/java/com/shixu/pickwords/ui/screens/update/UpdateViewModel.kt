package com.shixu.pickwords.ui.screens.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.BuildConfig
import com.shixu.pickwords.data.update.ApkDownloader
import com.shixu.pickwords.data.update.ApkVerifier
import com.shixu.pickwords.data.update.UpdateCheckResult
import com.shixu.pickwords.data.update.UpdateDownloadState
import com.shixu.pickwords.data.update.UpdateRelease
import com.shixu.pickwords.di.AppContainer
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class UpdateUiState(
    val currentVersion: String = BuildConfig.VERSION_NAME,
    val autoCheckEnabled: Boolean = false,
    val checking: Boolean = false,
    val result: UpdateCheckResult? = null,
    val download: UpdateDownloadState = UpdateDownloadState.Idle
)

class UpdateViewModel(container: AppContainer) : ViewModel() {
    private val appContext = container.applicationContext
    private val repository = container.updateRepository
    private val settingsRepository = container.settingsRepository
    private val downloader = ApkDownloader()
    private val _uiState = MutableStateFlow(UpdateUiState())
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()
    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.autoUpdateCheck.collect { enabled ->
                _uiState.update { it.copy(autoCheckEnabled = enabled) }
            }
        }
    }

    fun setAutoUpdateCheck(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoUpdateCheck(enabled) }
    }

    fun checkNow() {
        val current = _uiState.value
        if (current.checking || current.download is UpdateDownloadState.Downloading ||
            current.download is UpdateDownloadState.Verifying
        ) {
            return
        }
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    checking = true,
                    result = null,
                    download = UpdateDownloadState.Idle
                )
            }
            val result = repository.check(BuildConfig.VERSION_NAME)
            _uiState.update { it.copy(checking = false, result = result) }
        }
    }

    /**
     * Called once by the root app on launch. The network error is intentionally
     * silent here; the update screen exposes manual errors.
     */
    suspend fun checkOnLaunch(): UpdateRelease? {
        if (_uiState.value.checking) return null
        if (!settingsRepository.autoUpdateCheck.first()) return null
        _uiState.update { it.copy(checking = true) }
        val result = runCatching { repository.check(BuildConfig.VERSION_NAME) }
            .getOrElse { UpdateCheckResult.Failure("无法连接 GitHub") }
        _uiState.update { it.copy(checking = false, result = result) }
        return (result as? UpdateCheckResult.Available)?.release
    }

    fun downloadAndInstall() {
        val release = (_uiState.value.result as? UpdateCheckResult.Available)?.release ?: return
        val url = release.apkUrl
        if (url.isNullOrBlank()) {
            _uiState.update {
                it.copy(download = UpdateDownloadState.Failed("该版本没有可下载的 APK，请前往 GitHub 下载"))
            }
            return
        }
        if (downloadJob?.isActive == true) return
        downloadJob = viewModelScope.launch {
            val safeName = release.versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val directory = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val destination = File(directory, "PickWords-" + safeName + ".apk")
            if (destination.exists()) destination.delete()
            _uiState.update { it.copy(download = UpdateDownloadState.Downloading(0L, 0L)) }
            try {
                downloader.download(url, destination) { downloaded, total ->
                    _uiState.update { state ->
                        if (state.download is UpdateDownloadState.Downloading) {
                            state.copy(download = UpdateDownloadState.Downloading(downloaded, total))
                        } else {
                            state
                        }
                    }
                }
                _uiState.update { it.copy(download = UpdateDownloadState.Verifying) }
                val error = withContext(Dispatchers.IO) {
                    ApkVerifier.verify(appContext, destination)
                }
                if (error != null) {
                    destination.delete()
                    _uiState.update { it.copy(download = UpdateDownloadState.Failed(error)) }
                } else {
                    _uiState.update { it.copy(download = UpdateDownloadState.Ready(destination)) }
                }
            } catch (error: CancellationException) {
                destination.delete()
                throw error
            } catch (error: Exception) {
                destination.delete()
                _uiState.update {
                    it.copy(download = UpdateDownloadState.Failed(error.message ?: "下载更新失败"))
                }
            }
        }
    }

    fun clearDownload() {
        downloadJob?.cancel()
        _uiState.update { it.copy(download = UpdateDownloadState.Idle) }
    }
}
