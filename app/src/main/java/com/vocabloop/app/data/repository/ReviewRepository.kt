package com.vocabloop.app.data.repository

import com.vocabloop.app.data.local.VocabLoopDatabase
import com.vocabloop.app.data.local.entity.DailyProgressEntity
import com.vocabloop.app.data.local.entity.ReviewHistoryEntity
import com.vocabloop.app.data.local.entity.ReviewStateEntity
import com.vocabloop.app.domain.fsrs.FsrsScheduler
import com.vocabloop.app.domain.model.FsrsState
import com.vocabloop.app.domain.model.ReviewCardItem
import com.vocabloop.app.domain.model.ReviewRating
import com.vocabloop.app.domain.model.StudyDirection
import kotlinx.coroutines.flow.Flow

class ReviewRepository(
    private val database: VocabLoopDatabase,
    private val vocabularyRepository: VocabularyRepository,
    private val fsrsScheduler: FsrsScheduler = FsrsScheduler()
) {
    private val reviewDao = database.reviewDao()
    private val vocabularyDao = database.vocabularyDao()
    private val progressDao = database.progressDao()

    fun observeDifficultWordIds(): Flow<List<String>> = reviewDao.observeDifficultWordIds()

    suspend fun getReviewStatesForWord(wordId: String): List<ReviewStateEntity> =
        reviewDao.getReviewStatesForWord(wordId)

    suspend fun getDueReviewCards(
        nowEpochMs: Long = System.currentTimeMillis(),
        limit: Int = 40
    ): List<ReviewCardItem> {
        val dueStates = reviewDao.getDueReviewStates(nowEpochMs, limit)
        if (dueStates.isEmpty()) return emptyList()

        val result = mutableListOf<ReviewCardItem>()
        for (state in dueStates) {
            val wordEntity = vocabularyDao.getWordById(state.vocabularyId) ?: continue
            val word = with(vocabularyRepository) { wordEntity.toDomain() }
            result += ReviewCardItem(
                reviewStateId = state.id,
                vocabulary = word,
                direction = StudyDirection.fromName(state.direction),
                stability = state.stability,
                difficulty = state.difficulty,
                elapsedDays = state.elapsedDays,
                scheduledDays = state.scheduledDays,
                reps = state.reps,
                lapses = state.lapses,
                state = FsrsState.fromName(state.state),
                dueAtEpochMs = state.dueAtEpochMs,
                lastReviewEpochMs = state.lastReviewEpochMs
            )
        }
        return result
    }

    fun previewRatingIntervals(
        item: ReviewCardItem,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Map<ReviewRating, String> {
        val snapshot = FsrsScheduler.CardSnapshot(
            stability = item.stability,
            difficulty = item.difficulty,
            elapsedDays = item.elapsedDays,
            scheduledDays = item.scheduledDays,
            reps = item.reps,
            lapses = item.lapses,
            state = item.state,
            lastReviewEpochMs = item.lastReviewEpochMs
        )
        return fsrsScheduler.previewIntervals(snapshot, nowEpochMs)
    }

    suspend fun submitReview(
        item: ReviewCardItem,
        rating: ReviewRating,
        nowEpochMs: Long = System.currentTimeMillis()
    ): FsrsScheduler.ScheduleOutcome {
        val snapshot = FsrsScheduler.CardSnapshot(
            stability = item.stability,
            difficulty = item.difficulty,
            elapsedDays = item.elapsedDays,
            scheduledDays = item.scheduledDays,
            reps = item.reps,
            lapses = item.lapses,
            state = item.state,
            lastReviewEpochMs = item.lastReviewEpochMs
        )
        val outcome = fsrsScheduler.schedule(snapshot, rating, nowEpochMs)

        val updatedState = ReviewStateEntity(
            id = item.reviewStateId,
            vocabularyId = item.vocabulary.id,
            direction = item.direction.name,
            stability = outcome.nextStability,
            difficulty = outcome.nextDifficulty,
            elapsedDays = outcome.elapsedDays,
            scheduledDays = outcome.scheduledDays,
            reps = outcome.nextReps,
            lapses = outcome.nextLapses,
            state = outcome.nextState.name,
            dueAtEpochMs = outcome.nextDueEpochMs,
            lastReviewEpochMs = nowEpochMs
        )
        reviewDao.updateReviewState(updatedState)

        val isCorrect = rating != ReviewRating.AGAIN
        reviewDao.insertReviewHistory(
            ReviewHistoryEntity(
                vocabularyId = item.vocabulary.id,
                direction = item.direction.name,
                rating = rating.value,
                isCorrect = isCorrect,
                stabilityAfter = outcome.nextStability,
                difficultyAfter = outcome.nextDifficulty,
                scheduledDaysAfter = outcome.scheduledDays,
                source = "FSRS_REVIEW",
                reviewedAtEpochMs = nowEpochMs
            )
        )

        val today = DateUtils.todayIso(nowEpochMs)
        val existing = progressDao.getDailyProgress(today) ?: DailyProgressEntity(dateIso = today)
        progressDao.upsertDailyProgress(
            existing.copy(
                reviewsCompleted = existing.reviewsCompleted + 1,
                correctAnswers = existing.correctAnswers + if (isCorrect) 1 else 0,
                totalAnswers = existing.totalAnswers + 1,
                updatedAtEpochMs = nowEpochMs
            )
        )
        return outcome
    }

    suspend fun recordQuizOutcome(
        vocabularyId: String,
        direction: StudyDirection,
        isCorrect: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val existingState = reviewDao.getReviewState(vocabularyId, direction.name)
        val rating = if (isCorrect) ReviewRating.GOOD else ReviewRating.AGAIN

        var stabilityAfter = existingState?.stability ?: 0.0
        var difficultyAfter = existingState?.difficulty ?: 5.0
        var scheduledDaysAfter = existingState?.scheduledDays ?: 0.0

        if (existingState != null) {
            val snapshot = FsrsScheduler.CardSnapshot(
                stability = existingState.stability,
                difficulty = existingState.difficulty,
                elapsedDays = existingState.elapsedDays,
                scheduledDays = existingState.scheduledDays,
                reps = existingState.reps,
                lapses = existingState.lapses,
                state = FsrsState.fromName(existingState.state),
                lastReviewEpochMs = existingState.lastReviewEpochMs
            )
            val outcome = fsrsScheduler.schedule(snapshot, rating, nowEpochMs)
            stabilityAfter = outcome.nextStability
            difficultyAfter = outcome.nextDifficulty
            scheduledDaysAfter = outcome.scheduledDays
            reviewDao.updateReviewState(
                existingState.copy(
                    stability = outcome.nextStability,
                    difficulty = outcome.nextDifficulty,
                    elapsedDays = outcome.elapsedDays,
                    scheduledDays = outcome.scheduledDays,
                    reps = outcome.nextReps,
                    lapses = outcome.nextLapses,
                    state = outcome.nextState.name,
                    dueAtEpochMs = outcome.nextDueEpochMs,
                    lastReviewEpochMs = nowEpochMs
                )
            )
        }

        reviewDao.insertReviewHistory(
            ReviewHistoryEntity(
                vocabularyId = vocabularyId,
                direction = direction.name,
                rating = rating.value,
                isCorrect = isCorrect,
                stabilityAfter = stabilityAfter,
                difficultyAfter = difficultyAfter,
                scheduledDaysAfter = scheduledDaysAfter,
                source = "QUIZ",
                reviewedAtEpochMs = nowEpochMs
            )
        )

        val today = DateUtils.todayIso(nowEpochMs)
        val existing = progressDao.getDailyProgress(today) ?: DailyProgressEntity(dateIso = today)
        progressDao.upsertDailyProgress(
            existing.copy(
                quizzesCompleted = existing.quizzesCompleted + 1,
                correctAnswers = existing.correctAnswers + if (isCorrect) 1 else 0,
                totalAnswers = existing.totalAnswers + 1,
                updatedAtEpochMs = nowEpochMs
            )
        )
    }

    suspend fun resetAllLearningProgress() {
        reviewDao.deleteAllReviewStates()
        reviewDao.deleteAllReviewHistory()
        progressDao.deleteAllDailyProgress()
        progressDao.deleteAllStudySessions()
        vocabularyDao.resetAllLearnedFlags()
    }
}
