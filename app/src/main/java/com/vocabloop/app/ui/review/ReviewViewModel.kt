package com.vocabloop.app.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.preferences.SettingsDataStore
import com.vocabloop.app.data.repository.ReviewRepository
import com.vocabloop.app.data.tts.PronunciationManager
import com.vocabloop.app.domain.model.ReviewCardItem
import com.vocabloop.app.domain.model.ReviewRating
import com.vocabloop.app.domain.model.StudyDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewUiState(
    val isLoading: Boolean = true,
    val queue: List<ReviewCardItem> = emptyList(),
    val currentIndex: Int = 0,
    val isAnswerRevealed: Boolean = false,
    val intervalPreviews: Map<ReviewRating, String> = emptyMap(),
    val completedCount: Int = 0,
    val forgottenCount: Int = 0,
    val isSessionFinished: Boolean = false
) {
    val currentCard: ReviewCardItem?
        get() = queue.getOrNull(currentIndex)
}

class ReviewViewModel(
    private val reviewRepository: ReviewRepository,
    private val settingsDataStore: SettingsDataStore,
    private val pronunciationManager: PronunciationManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    init {
        loadDueReviews()
    }

    fun loadDueReviews() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val settings = settingsDataStore.settingsFlow.first()
            pronunciationManager.setDialect(settings.preferredDialect)
            val due = reviewRepository.getDueReviewCards()
            val firstPreviews = due.firstOrNull()?.let { reviewRepository.previewRatingIntervals(it) } ?: emptyMap()
            _uiState.value = ReviewUiState(
                isLoading = false,
                queue = due,
                currentIndex = 0,
                isAnswerRevealed = false,
                intervalPreviews = firstPreviews,
                completedCount = 0,
                forgottenCount = 0,
                isSessionFinished = false
            )
            // Automatically pronounce listening cards
            if (due.firstOrNull()?.direction == StudyDirection.LISTENING) {
                pronunciationManager.speak(due.first().vocabulary.ttsText)
            }
        }
    }

    fun revealAnswer() {
        _uiState.update { it.copy(isAnswerRevealed = true) }
    }

    fun speakCurrentWord() {
        val card = _uiState.value.currentCard ?: return
        pronunciationManager.speak(card.vocabulary.ttsText)
    }

    fun speakCurrentExample() {
        val card = _uiState.value.currentCard ?: return
        pronunciationManager.speak(card.vocabulary.exampleEn)
    }

    fun submitRating(rating: ReviewRating) {
        val current = _uiState.value.currentCard ?: return
        viewModelScope.launch {
            reviewRepository.submitReview(current, rating)
            val state = _uiState.value
            val updatedQueue = state.queue.toMutableList()
            // If forgotten, re-append to the end of the session so user reinforces it immediately
            if (rating == ReviewRating.AGAIN) {
                updatedQueue.add(current.copy(lapses = current.lapses + 1))
            }
            val nextIndex = state.currentIndex + 1
            val finished = nextIndex >= updatedQueue.size
            val nextCard = updatedQueue.getOrNull(nextIndex)
            val nextPreviews = nextCard?.let { reviewRepository.previewRatingIntervals(it) } ?: emptyMap()

            _uiState.value = state.copy(
                queue = updatedQueue,
                currentIndex = nextIndex,
                isAnswerRevealed = false,
                intervalPreviews = nextPreviews,
                completedCount = state.completedCount + 1,
                forgottenCount = state.forgottenCount + if (rating == ReviewRating.AGAIN) 1 else 0,
                isSessionFinished = finished
            )

            if (nextCard?.direction == StudyDirection.LISTENING) {
                pronunciationManager.speak(nextCard.vocabulary.ttsText)
            }
        }
    }

    class Factory(
        private val reviewRepository: ReviewRepository,
        private val settingsDataStore: SettingsDataStore,
        private val pronunciationManager: PronunciationManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReviewViewModel(reviewRepository, settingsDataStore, pronunciationManager) as T
        }
    }
}
