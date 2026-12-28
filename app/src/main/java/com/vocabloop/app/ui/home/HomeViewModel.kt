package com.vocabloop.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.repository.DateUtils
import com.vocabloop.app.data.repository.StatsRepository
import com.vocabloop.app.domain.model.DashboardSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val isLoading: Boolean = true,
    val greetingFa: String = DateUtils.todayGreetingFa(),
    val summary: DashboardSummary = DashboardSummary(
        todayDateLabel = DateUtils.todayReadableLabelFa(),
        dailyNewWordTarget = 5,
        learnedToday = 0,
        newWordsAvailable = 0,
        dueReviewCount = 0,
        currentStreakDays = 0,
        totalImportedWords = 0,
        totalLearnedWords = 0,
        masteredWords = 0
    )
)

class HomeViewModel(
    statsRepository: StatsRepository
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = statsRepository.observeDashboardSummary()
        .map { summary ->
            HomeUiState(
                isLoading = false,
                greetingFa = DateUtils.todayGreetingFa(),
                summary = summary
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState()
        )

    class Factory(private val statsRepository: StatsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(statsRepository) as T
        }
    }
}
