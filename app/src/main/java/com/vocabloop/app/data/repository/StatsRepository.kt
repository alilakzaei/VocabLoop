package com.vocabloop.app.data.repository

import com.vocabloop.app.data.local.VocabLoopDatabase
import com.vocabloop.app.data.local.entity.DailyProgressEntity
import com.vocabloop.app.data.local.entity.ReviewStateEntity
import com.vocabloop.app.data.preferences.SettingsDataStore
import com.vocabloop.app.domain.model.DailyActivityPoint
import com.vocabloop.app.domain.model.DashboardSummary
import com.vocabloop.app.domain.model.FsrsState
import com.vocabloop.app.domain.model.StatisticsOverview
import com.vocabloop.app.domain.model.StudyDirection
import com.vocabloop.app.domain.model.VocabularyGrowthPoint
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class StatsRepository(
    private val database: VocabLoopDatabase,
    private val settingsDataStore: SettingsDataStore
) {
    private val vocabularyDao = database.vocabularyDao()
    private val reviewDao = database.reviewDao()
    private val progressDao = database.progressDao()

    fun observeDashboardSummary(): Flow<DashboardSummary> {
        return combine(
            settingsDataStore.settingsFlow,
            vocabularyDao.observeTotalWordCount(),
            vocabularyDao.observeLearnedWordCount(),
            reviewDao.observeAllReviewStates(),
            progressDao.observeAllDailyProgress()
        ) { settings, totalWords, learnedWords, reviewStates, allProgress ->
            val now = System.currentTimeMillis()
            val today = DateUtils.todayIso(now)
            val todayProgress = allProgress.firstOrNull { it.dateIso == today }
            val dueCount = reviewStates.count { it.dueAtEpochMs <= now }
            val mastered = countMasteredWords(reviewStates)
            val streak = DateUtils.calculateStreakDays(allProgress, now)

            DashboardSummary(
                todayDateLabel = DateUtils.todayReadableLabelFa(now),
                dailyNewWordTarget = settings.dailyNewWordTarget,
                learnedToday = todayProgress?.newWordsLearned ?: 0,
                newWordsAvailable = (totalWords - learnedWords).coerceAtLeast(0),
                dueReviewCount = dueCount,
                currentStreakDays = streak,
                totalImportedWords = totalWords,
                totalLearnedWords = learnedWords,
                masteredWords = mastered
            )
        }
    }

    fun observeStatisticsOverview(): Flow<StatisticsOverview> {
        return combine(
            vocabularyDao.observeTotalWordCount(),
            vocabularyDao.observeLearnedWordCount(),
            reviewDao.observeAllReviewStates(),
            reviewDao.observeAllReviewHistory(),
            progressDao.observeAllDailyProgress()
        ) { totalWords, learnedWords, reviewStates, history, allProgress ->
            val now = System.currentTimeMillis()
            val dueCount = reviewStates.count { it.dueAtEpochMs <= now }
            val mastered = countMasteredWords(reviewStates)
            val learningWords = (learnedWords - mastered).coerceAtLeast(0)
            val forgottenWords = reviewStates
                .filter { it.lapses > 0 || it.state == FsrsState.RELEARNING.name }
                .map { it.vocabularyId }
                .distinct()
                .size

            val totalReviews = history.size
            val correctReviews = history.count { it.isCorrect }
            val accuracy = if (totalReviews == 0) 0 else (correctReviews * 100) / totalReviews
            val streak = DateUtils.calculateStreakDays(allProgress, now)

            val progressMap = allProgress.associateBy { it.dateIso }
            val weekly = (6 downTo 0).map { daysAgo ->
                val dateIso = DateUtils.isoDaysAgo(daysAgo, now)
                val entry = progressMap[dateIso]
                DailyActivityPoint(
                    dateIso = dateIso,
                    labelFa = DateUtils.shortWeekdayFa(dateIso),
                    newWordsLearned = entry?.newWordsLearned ?: 0,
                    reviewsCompleted = entry?.reviewsCompleted ?: 0,
                    quizzesCompleted = entry?.quizzesCompleted ?: 0
                )
            }

            val growth = buildGrowthHistory(allProgress, now)

            StatisticsOverview(
                totalImportedWords = totalWords,
                learningWords = learningWords,
                dueReviewCount = dueCount,
                masteredWords = mastered,
                forgottenWordsCount = forgottenWords,
                totalReviewsCompleted = totalReviews,
                reviewAccuracyPercent = accuracy,
                currentStreakDays = streak,
                weeklyActivity = weekly,
                growthHistory = growth
            )
        }
    }

    /**
     * Strict mastery criterion: a word is only considered mastered when at least 2 distinct
     * study directions—including at least one Active Recall direction (FA_TO_EN, CLOZE, or LISTENING)—
     * have reached REVIEW state with stability >= 21 days and reps >= 3.
     * Opening a learning card never inflates mastery statistics.
     */
    fun countMasteredWords(reviewStates: List<ReviewStateEntity>): Int {
        return reviewStates
            .groupBy { it.vocabularyId }
            .count { (_, statesForWord) ->
                val strongStates = statesForWord.filter { st ->
                    st.state == FsrsState.REVIEW.name &&
                        st.stability >= MASTERY_STABILITY_DAYS &&
                        st.reps >= MASTERY_MIN_REPS
                }
                val hasActiveRecallMastery = strongStates.any { st ->
                    StudyDirection.fromName(st.direction).isActiveRecall
                }
                strongStates.size >= 2 && hasActiveRecallMastery
            }
    }

    private fun buildGrowthHistory(
        allProgress: List<DailyProgressEntity>,
        nowEpochMs: Long
    ): List<VocabularyGrowthPoint> {
        val sorted = allProgress.sortedBy { it.dateIso }
        val progressByDate = sorted.associateBy { it.dateIso }
        val sevenDaysAgo = DateUtils.isoDaysAgo(6, nowEpochMs)
        var runningTotal = sorted
            .filter { it.dateIso < sevenDaysAgo }
            .sumOf { it.newWordsLearned }

        return (6 downTo 0).map { daysAgo ->
            val dateIso = DateUtils.isoDaysAgo(daysAgo, nowEpochMs)
            runningTotal += progressByDate[dateIso]?.newWordsLearned ?: 0
            VocabularyGrowthPoint(
                dateIso = dateIso,
                labelFa = DateUtils.shortWeekdayFa(dateIso),
                cumulativeLearned = runningTotal
            )
        }
    }

    companion object {
        const val MASTERY_STABILITY_DAYS = 21.0
        const val MASTERY_MIN_REPS = 3
    }
}
