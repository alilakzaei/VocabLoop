package com.vocabloop.app.ui.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.preferences.SettingsDataStore
import com.vocabloop.app.data.repository.ReviewRepository
import com.vocabloop.app.data.repository.VocabularyRepository
import com.vocabloop.app.data.tts.PronunciationManager
import com.vocabloop.app.domain.model.QuizEvaluation
import com.vocabloop.app.domain.model.QuizQuestion
import com.vocabloop.app.domain.model.QuizType
import com.vocabloop.app.domain.quiz.QuizGeneratorAndEvaluator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizUiState(
    val isLoading: Boolean = true,
    val availableWordCount: Int = 0,
    val selectedFilterType: QuizType? = null,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val userInputText: String = "",
    val currentEvaluation: QuizEvaluation? = null,
    val correctCount: Int = 0,
    val isFinished: Boolean = false
) {
    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentIndex)
}

class QuizViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val reviewRepository: ReviewRepository,
    private val settingsDataStore: SettingsDataStore,
    private val pronunciationManager: PronunciationManager,
    private val quizEngine: QuizGeneratorAndEvaluator
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    init {
        startQuiz(selectedType = null)
    }

    fun startQuiz(selectedType: QuizType? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, selectedFilterType = selectedType) }
            val settings = settingsDataStore.settingsFlow.first()
            pronunciationManager.setDialect(settings.preferredDialect)

            // Prefer learned words; if user hasn't finished learning yet, fall back to all imported words
            val learned = vocabularyRepository.getLearnedWordsOnce()
            val pool = if (learned.size >= 4) learned else vocabularyRepository.getAllWordsOnce()

            val generated = quizEngine.generateSession(pool = pool, selectedType = selectedType, maxQuestions = 8)
            _uiState.value = QuizUiState(
                isLoading = false,
                availableWordCount = pool.size,
                selectedFilterType = selectedType,
                questions = generated,
                currentIndex = 0,
                userInputText = "",
                currentEvaluation = null,
                correctCount = 0,
                isFinished = false
            )

            if (generated.firstOrNull()?.type == QuizType.LISTENING_IDENTIFY) {
                pronunciationManager.speak(generated.first().vocabulary.ttsText)
            }
        }
    }

    fun onInputChanged(value: String) {
        _uiState.update { it.copy(userInputText = value) }
    }

    fun speakCurrentWord() {
        val q = _uiState.value.currentQuestion ?: return
        pronunciationManager.speak(q.vocabulary.ttsText)
    }

    fun submitAnswer(answer: String) {
        val state = _uiState.value
        val question = state.currentQuestion ?: return
        if (state.currentEvaluation != null) return

        val evaluation = quizEngine.evaluate(question, answer)
        _uiState.update {
            it.copy(
                currentEvaluation = evaluation,
                correctCount = it.correctCount + if (evaluation.isCorrect) 1 else 0
            )
        }

        viewModelScope.launch {
            reviewRepository.recordQuizOutcome(
                vocabularyId = question.vocabulary.id,
                direction = question.direction,
                isCorrect = evaluation.isCorrect
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.questions.size) {
            _uiState.update { it.copy(isFinished = true, currentEvaluation = null) }
            return
        }
        val nextQ = state.questions[nextIndex]
        _uiState.update {
            it.copy(
                currentIndex = nextIndex,
                userInputText = "",
                currentEvaluation = null
            )
        }
        if (nextQ.type == QuizType.LISTENING_IDENTIFY) {
            pronunciationManager.speak(nextQ.vocabulary.ttsText)
        }
    }

    class Factory(
        private val vocabularyRepository: VocabularyRepository,
        private val reviewRepository: ReviewRepository,
        private val settingsDataStore: SettingsDataStore,
        private val pronunciationManager: PronunciationManager,
        private val quizEngine: QuizGeneratorAndEvaluator
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return QuizViewModel(
                vocabularyRepository,
                reviewRepository,
                settingsDataStore,
                pronunciationManager,
                quizEngine
            ) as T
        }
    }
}
