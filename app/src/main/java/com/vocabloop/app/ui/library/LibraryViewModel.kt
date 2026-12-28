package com.vocabloop.app.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.local.entity.ReviewStateEntity
import com.vocabloop.app.data.repository.ReviewRepository
import com.vocabloop.app.data.repository.VocabularyRepository
import com.vocabloop.app.data.tts.PronunciationManager
import com.vocabloop.app.domain.model.VocabularyPack
import com.vocabloop.app.domain.model.VocabularyWord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LibraryTabFilter(val labelFa: String) {
    ALL("همه واژه‌ها"),
    FAVORITES("علاقه‌مندی‌ها"),
    DIFFICULT("واژه‌های دشوار"),
    PACKS("بسته‌های واردشده")
}

data class LibraryUiState(
    val searchQuery: String = "",
    val activeFilter: LibraryTabFilter = LibraryTabFilter.ALL,
    val selectedLevel: String? = null,
    val selectedTag: String? = null,
    val selectedPackId: String? = null,
    val words: List<VocabularyWord> = emptyList(),
    val allLevels: List<String> = emptyList(),
    val allTags: List<String> = emptyList(),
    val packs: List<VocabularyPack> = emptyList(),
    val difficultWordIds: Set<String> = emptySet(),
    val selectedWord: VocabularyWord? = null,
    val selectedWordReviewStates: List<ReviewStateEntity> = emptyList()
)

private data class LibraryFilterParams(
    val searchQuery: String = "",
    val activeFilter: LibraryTabFilter = LibraryTabFilter.ALL,
    val selectedLevel: String? = null,
    val selectedTag: String? = null,
    val selectedPackId: String? = null,
    val selectedWord: VocabularyWord? = null,
    val selectedWordReviewStates: List<ReviewStateEntity> = emptyList()
)

class LibraryViewModel(
    private val vocabularyRepository: VocabularyRepository,
    private val reviewRepository: ReviewRepository,
    private val pronunciationManager: PronunciationManager
) : ViewModel() {

    private val filterParams = MutableStateFlow(LibraryFilterParams())

    val uiState: StateFlow<LibraryUiState> = combine(
        vocabularyRepository.observeAllWords(),
        vocabularyRepository.observeAllPacks(),
        reviewRepository.observeDifficultWordIds(),
        filterParams
    ) { allWords, allPacks, difficultIds, params ->
        val difficultSet = difficultIds.toSet()
        val query = params.searchQuery.trim().lowercase()

        val filtered = allWords.filter { w ->
            val matchesQuery = query.isEmpty() ||
                w.word.lowercase().contains(query) ||
                w.meaningFa.lowercase().contains(query) ||
                w.commonPhrase.lowercase().contains(query)

            val matchesTab = when (params.activeFilter) {
                LibraryTabFilter.ALL -> true
                LibraryTabFilter.FAVORITES -> w.isFavorite
                LibraryTabFilter.DIFFICULT -> w.id in difficultSet
                LibraryTabFilter.PACKS -> true
            }

            val matchesLevel = params.selectedLevel == null || w.level == params.selectedLevel
            val matchesTag = params.selectedTag == null || params.selectedTag in w.tags
            val matchesPack = params.selectedPackId == null || w.packId == params.selectedPackId

            matchesQuery && matchesTab && matchesLevel && matchesTag && matchesPack
        }

        val freshSelectedWord = params.selectedWord?.let { sel ->
            allWords.firstOrNull { it.id == sel.id } ?: sel
        }

        LibraryUiState(
            searchQuery = params.searchQuery,
            activeFilter = params.activeFilter,
            selectedLevel = params.selectedLevel,
            selectedTag = params.selectedTag,
            selectedPackId = params.selectedPackId,
            words = filtered,
            allLevels = allWords.map { it.level }.distinct().sorted(),
            allTags = allWords.flatMap { it.tags }.distinct().sorted(),
            packs = allPacks,
            difficultWordIds = difficultSet,
            selectedWord = freshSelectedWord,
            selectedWordReviewStates = params.selectedWordReviewStates
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    fun onSearchChanged(query: String) {
        filterParams.update { it.copy(searchQuery = query) }
    }

    fun onFilterSelected(filter: LibraryTabFilter) {
        filterParams.update { it.copy(activeFilter = filter, selectedPackId = null) }
    }

    fun onLevelSelected(level: String?) {
        filterParams.update { it.copy(selectedLevel = if (it.selectedLevel == level) null else level) }
    }

    fun onTagSelected(tag: String?) {
        filterParams.update { it.copy(selectedTag = if (it.selectedTag == tag) null else tag) }
    }

    fun openPackWords(packId: String) {
        filterParams.update {
            it.copy(
                activeFilter = LibraryTabFilter.ALL,
                selectedPackId = packId
            )
        }
    }

    fun clearPackFilter() {
        filterParams.update { it.copy(selectedPackId = null) }
    }

    fun toggleFavorite(word: VocabularyWord) {
        viewModelScope.launch {
            vocabularyRepository.toggleFavorite(word.id, word.isFavorite)
        }
    }

    fun openWordDetail(word: VocabularyWord) {
        viewModelScope.launch {
            val states = reviewRepository.getReviewStatesForWord(word.id)
            filterParams.update {
                it.copy(selectedWord = word, selectedWordReviewStates = states)
            }
        }
    }

    fun dismissWordDetail() {
        filterParams.update {
            it.copy(selectedWord = null, selectedWordReviewStates = emptyList())
        }
    }

    fun speak(text: String) {
        pronunciationManager.speak(text)
    }

    class Factory(
        private val vocabularyRepository: VocabularyRepository,
        private val reviewRepository: ReviewRepository,
        private val pronunciationManager: PronunciationManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LibraryViewModel(vocabularyRepository, reviewRepository, pronunciationManager) as T
        }
    }
}
