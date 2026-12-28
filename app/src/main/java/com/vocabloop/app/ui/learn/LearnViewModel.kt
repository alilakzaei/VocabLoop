package com.vocabloop.app.ui.learn

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.preferences.SettingsDataStore
import com.vocabloop.app.data.repository.VocabularyRepository
import com.vocabloop.app.data.tts.PronunciationManager
import com.vocabloop.app.domain.model.VocabularyWord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LearnUiState(
    val isLoading: Boolean = true,
    val queue: List<VocabularyWord> = emptyList(),
    val currentIndex: Int = 0,
    val showMeaning: Boolean = false,
    val showExample: Boolean = false,
    val learnedInSessionCount: Int = 0,
    val dailyTarget: Int = 5,
    val isSessionFinished: Boolean = false
) {
    val currentWord: VocabularyWord?
        get() = queue.getOrNull(currentIndex)
}

class LearnViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val settingsDataStore: SettingsDataStore,
    private val pronunciationManager: PronunciationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(LearnUiState())
    val uiState: StateFlow<LearnUiState> = _uiState.asStateFlow()

    init {
        loadSession()
    }

    fun loadSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val settings = settingsDataStore.settingsFlow.first()
            pronunciationManager.setDialect(settings.preferredDialect)
            val newWords = vocabularyRepository.getNewWordsForDailySession(settings.dailyNewWordTarget)
            _uiState.value = LearnUiState(
                isLoading = false,
                queue = newWords,
                currentIndex = 0,
                showMeaning = false,
                showExample = false,
                learnedInSessionCount = 0,
                dailyTarget = settings.dailyNewWordTarget,
                isSessionFinished = false
            )
        }
    }

    fun revealMeaning() {
        _uiState.update { it.copy(showMeaning = true) }
    }

    fun revealExample() {
        _uiState.update { it.copy(showMeaning = true, showExample = true) }
    }

    fun speakCurrentWord() {
        val word = _uiState.value.currentWord ?: return
        pronunciationManager.speak(word.ttsText)
    }

    fun speakCurrentExample() {
        val word = _uiState.value.currentWord ?: return
        pronunciationManager.speak(word.exampleEn)
    }

    fun markCurrentWordAsLearned() {
        val current = _uiState.value.currentWord ?: return
        viewModelScope.launch {
            vocabularyRepository.markWordAsLearned(current.id)
            _uiState.update { state ->
                val nextIndex = state.currentIndex + 1
                val finished = nextIndex >= state.queue.size
                state.copy(
                    currentIndex = nextIndex,
                    showMeaning = false,
                    showExample = false,
                    learnedInSessionCount = state.learnedInSessionCount + 1,
                    isSessionFinished = finished
                )
            }
        }
    }

    class Factory(
        private val vocabularyRepository: VocabularyRepository,
        private val settingsDataStore: SettingsDataStore,
        private val pronunciationManager: PronunciationManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LearnViewModel(vocabularyRepository, settingsDataStore, pronunciationManager) as T
        }
    }
}
