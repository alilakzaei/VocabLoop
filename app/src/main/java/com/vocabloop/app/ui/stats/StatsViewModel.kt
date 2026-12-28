package com.vocabloop.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.repository.StatsRepository
import com.vocabloop.app.domain.model.StatisticsOverview
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class StatsViewModel(
    statsRepository: StatsRepository
) : ViewModel() {

    val uiState: StateFlow<StatisticsOverview> = statsRepository.observeStatisticsOverview()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = StatisticsOverview(
                totalImportedWords = 0,
                learningWords = 0,
                dueReviewCount = 0,
                masteredWords = 0,
                forgottenWordsCount = 0,
                totalReviewsCompleted = 0,
                reviewAccuracyPercent = 0,
                currentStreakDays = 0,
                weeklyActivity = emptyList(),
                growthHistory = emptyList()
            )
        )

    class Factory(private val statsRepository: StatsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatsViewModel(statsRepository) as T
        }
    }
}
