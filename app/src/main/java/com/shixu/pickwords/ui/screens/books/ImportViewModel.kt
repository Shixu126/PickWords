package com.shixu.pickwords.ui.screens.books

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shixu.pickwords.data.SettingsRepository
import com.shixu.pickwords.data.importer.ImportFormat
import com.shixu.pickwords.data.importer.ImportParseResult
import com.shixu.pickwords.data.importer.ImportPreview
import com.shixu.pickwords.data.importer.ImportResult
import com.shixu.pickwords.data.importer.ImportService
import com.shixu.pickwords.data.importer.TxtDelimiter
import com.shixu.pickwords.data.local.WordBookEntity
import com.shixu.pickwords.data.repository.WordRepository
import com.shixu.pickwords.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ImportTarget {
    NEW_BOOK,
    EXISTING_BOOK
}

data class ImportUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val importing: Boolean = false,
    val fileName: String = "",
    val preview: ImportPreview? = null,
    val needsDelimiter: Boolean = false,
    val rawText: String? = null,
    val target: ImportTarget = ImportTarget.NEW_BOOK,
    val newBookName: String = "",
    val newBookDescription: String = "",
    val selectedBookId: Long? = null,
    val error: String? = null,
    val result: ImportResult? = null
) {
    val canImport: Boolean
        get() = preview != null && !importing && !loading &&
            (if (target == ImportTarget.NEW_BOOK) newBookName.isNotBlank() else selectedBookId != null)
}

class ImportViewModel(container: AppContainer) : ViewModel() {
    private val importService: ImportService = container.importService
    private val wordRepository: WordRepository = container.wordRepository
    private val settingsRepository: SettingsRepository = container.settingsRepository

    val books: StateFlow<List<WordBookEntity>> = wordRepository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    fun open() {
        _uiState.value = ImportUiState(visible = true)
    }

    fun close() {
        val state = _uiState.value
        if (state.loading || state.importing) return
        _uiState.value = ImportUiState()
    }

    fun onFileSelected(uri: Uri) {
        _uiState.value = _uiState.value.copy(
            loading = true,
            error = null,
            preview = null,
            needsDelimiter = false,
            rawText = null,
            result = null
        )
        viewModelScope.launch {
            when (val result = importService.parseFile(uri)) {
                is ImportParseResult.Ready -> applyPreview(result.preview)
                is ImportParseResult.NeedsTxtDelimiter -> {
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        fileName = result.fileName,
                        needsDelimiter = true,
                        rawText = result.rawText,
                        error = null
                    )
                }
                is ImportParseResult.Failed -> {
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        error = result.message
                    )
                }
            }
        }
    }

    fun chooseDelimiter(delimiter: TxtDelimiter) {
        val state = _uiState.value
        val raw = state.rawText ?: return
        _uiState.value = state.copy(loading = true, error = null)
        viewModelScope.launch {
            when (val result = importService.parseWithDelimiter(state.fileName, raw, delimiter)) {
                is ImportParseResult.Ready -> applyPreview(result.preview)
                is ImportParseResult.Failed -> {
                    _uiState.value = _uiState.value.copy(loading = false, error = result.message)
                }
                is ImportParseResult.NeedsTxtDelimiter -> {
                    _uiState.value = _uiState.value.copy(
                        loading = false,
                        needsDelimiter = true,
                        error = null
                    )
                }
            }
        }
    }

    private fun applyPreview(preview: ImportPreview) {
        val current = _uiState.value
        val availableBooks = books.value
        val defaultName = preview.fileName.substringBeforeLast('.').ifBlank { "导入词书" }
        _uiState.value = current.copy(
            loading = false,
            fileName = preview.fileName,
            preview = preview,
            needsDelimiter = false,
            rawText = null,
            target = ImportTarget.NEW_BOOK,
            newBookName = if (preview.format == ImportFormat.TXT) defaultName else defaultName,
            newBookDescription = "",
            selectedBookId = availableBooks.firstOrNull()?.id,
            error = null
        )
    }

    fun setTarget(target: ImportTarget) {
        val current = _uiState.value
        _uiState.value = current.copy(
            target = target,
            selectedBookId = current.selectedBookId ?: books.value.firstOrNull()?.id
        )
    }

    fun setNewBookName(value: String) {
        _uiState.value = _uiState.value.copy(newBookName = value, error = null)
    }

    fun setNewBookDescription(value: String) {
        _uiState.value = _uiState.value.copy(newBookDescription = value)
    }

    fun selectBook(bookId: Long) {
        _uiState.value = _uiState.value.copy(selectedBookId = bookId, error = null)
    }

    fun confirmImport() {
        val state = _uiState.value
        val preview = state.preview ?: return
        if (state.importing) return
        if (state.target == ImportTarget.NEW_BOOK && state.newBookName.isBlank()) {
            _uiState.value = state.copy(error = "请输入新词书名称")
            return
        }
        if (state.target == ImportTarget.EXISTING_BOOK && state.selectedBookId == null) {
            _uiState.value = state.copy(error = "请选择要追加的词书")
            return
        }
        if (preview.validRows.isEmpty()) {
            _uiState.value = state.copy(error = "没有可导入的有效单词")
            return
        }
        _uiState.value = state.copy(importing = true, error = null)
        viewModelScope.launch {
            try {
                val result = importService.import(
                    preview = preview,
                    targetBookId = if (state.target == ImportTarget.EXISTING_BOOK) state.selectedBookId else null,
                    newBookName = state.newBookName,
                    newBookDescription = state.newBookDescription
                )
                settingsRepository.setCurrentBookId(result.bookId)
                _uiState.value = _uiState.value.copy(importing = false, result = result)
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    importing = false,
                    error = error.message ?: "导入失败，未写入任何单词"
                )
            }
        }
    }
}
