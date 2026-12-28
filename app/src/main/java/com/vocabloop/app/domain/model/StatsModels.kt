package com.vocabloop.app.domain.model

data class DailyActivityPoint(
    val dateIso: String,
    val labelFa: String,
    val newWordsLearned: Int,
    val reviewsCompleted: Int,
    val quizzesCompleted: Int
)

data class VocabularyGrowthPoint(
    val dateIso: String,
    val labelFa: String,
    val cumulativeLearned: Int
)

data class DashboardSummary(
    val todayDateLabel: String,
    val dailyNewWordTarget: Int,
    val learnedToday: Int,
    val newWordsAvailable: Int,
    val dueReviewCount: Int,
    val currentStreakDays: Int,
    val totalImportedWords: Int,
    val totalLearnedWords: Int,
    val masteredWords: Int
)

data class StatisticsOverview(
    val totalImportedWords: Int,
    val learningWords: Int,
    val dueReviewCount: Int,
    val masteredWords: Int,
    val forgottenWordsCount: Int,
    val totalReviewsCompleted: Int,
    val reviewAccuracyPercent: Int,
    val currentStreakDays: Int,
    val weeklyActivity: List<DailyActivityPoint>,
    val growthHistory: List<VocabularyGrowthPoint>
)
