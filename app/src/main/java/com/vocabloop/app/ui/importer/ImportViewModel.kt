package com.vocabloop.app.ui.importer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.repository.VocabularyRepository
import com.vocabloop.app.domain.model.ImportPreview
import com.vocabloop.app.domain.model.ImportSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImportUiState(
    val rawJsonText: String = "",
    val isValidating: Boolean = false,
    val isImporting: Boolean = false,
    val errorMessageFa: String? = null,
    val preview: ImportPreview? = null,
    val summary: ImportSummary? = null
)

class ImportViewModel(
    private val vocabularyRepository: VocabularyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    fun onJsonTextChanged(text: String) {
        _uiState.update {
            it.copy(
                rawJsonText = text,
                errorMessageFa = null,
                preview = null,
                summary = null
            )
        }
    }

    fun onFileLoaded(content: String) {
        _uiState.update {
            it.copy(
                rawJsonText = content,
                errorMessageFa = null,
                preview = null,
                summary = null
            )
        }
        validateAndPreview()
    }

    fun validateAndPreview() {
        val raw = _uiState.value.rawJsonText
        viewModelScope.launch {
            _uiState.update { it.copy(isValidating = true, errorMessageFa = null, preview = null, summary = null) }
            val result = vocabularyRepository.prepareImportPreview(raw)
            result.fold(
                onSuccess = { preview ->
                    _uiState.update {
                        it.copy(
                            isValidating = false,
                            preview = preview,
                            errorMessageFa = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isValidating = false,
                            preview = null,
                            errorMessageFa = error.message ?: "خطا در بررسی ساختار JSON"
                        )
                    }
                }
            )
        }
    }

    fun confirmImport() {
        val currentPreview = _uiState.value.preview ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessageFa = null) }
            try {
                val summary = vocabularyRepository.commitImport(currentPreview)
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        preview = null,
                        summary = summary,
                        rawJsonText = ""
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessageFa = "خطا هنگام ذخیره در دیتابیس: ${e.message ?: "خطای ناشناخته"}"
                    )
                }
            }
        }
    }

    fun clearState() {
        _uiState.value = ImportUiState()
    }

    class Factory(private val vocabularyRepository: VocabularyRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ImportViewModel(vocabularyRepository) as T
        }
    }
}
