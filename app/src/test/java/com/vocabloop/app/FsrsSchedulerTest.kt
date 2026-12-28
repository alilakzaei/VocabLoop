package com.vocabloop.app

import com.vocabloop.app.domain.fsrs.FsrsScheduler
import com.vocabloop.app.domain.model.FsrsState
import com.vocabloop.app.domain.model.ReviewRating
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FsrsSchedulerTest {

    private val scheduler = FsrsScheduler()
    private val baseTimeMs = 1_766_900_000_000L

    @Test
    fun forgettingCurveAtStabilityEqualsDesiredRetention() {
        val stability = 10.0
        val r = scheduler.forgettingCurve(elapsedDays = stability, stability = stability)
        assertEquals(0.9, r, 0.001)
    }

    @Test
    fun newCardSchedulesAllFourRatingsMonotonically() {
        val newCard = FsrsScheduler.CardSnapshot(state = FsrsState.NEW)

        val again = scheduler.schedule(newCard, ReviewRating.AGAIN, baseTimeMs)
        val hard = scheduler.schedule(newCard, ReviewRating.HARD, baseTimeMs)
        val good = scheduler.schedule(newCard, ReviewRating.GOOD, baseTimeMs)
        val easy = scheduler.schedule(newCard, ReviewRating.EASY, baseTimeMs)

        assertEquals(FsrsState.LEARNING, again.nextState)
        assertEquals(FsrsState.LEARNING, hard.nextState)
        assertEquals(FsrsState.LEARNING, good.nextState)
        assertEquals(FsrsState.REVIEW, easy.nextState)

        assertTrue(again.nextDueEpochMs < hard.nextDueEpochMs)
        assertTrue(hard.nextDueEpochMs < good.nextDueEpochMs)
        assertTrue(good.nextDueEpochMs < easy.nextDueEpochMs)
        assertTrue(again.nextStability < easy.nextStability)
    }

    @Test
    fun reviewCardAgainIncrementsLapsesAndDropsStability() {
        val reviewCard = FsrsScheduler.CardSnapshot(
            stability = 15.0,
            difficulty = 5.0,
            elapsedDays = 10.0,
            scheduledDays = 15.0,
            reps = 4,
            lapses = 0,
            state = FsrsState.REVIEW,
            lastReviewEpochMs = baseTimeMs - 15L * FsrsScheduler.MS_PER_DAY
        )

        val outcome = scheduler.schedule(reviewCard, ReviewRating.AGAIN, baseTimeMs)

        assertEquals(FsrsState.RELEARNING, outcome.nextState)
        assertEquals(1, outcome.nextLapses)
        assertEquals(5, outcome.nextReps)
        assertTrue("Stability must decrease on lapse", outcome.nextStability < reviewCard.stability)
        assertTrue("Difficulty must increase on lapse", outcome.nextDifficulty > reviewCard.difficulty)
    }

    @Test
    fun reviewCardGoodAndEasyGrowStabilityAndIntervals() {
        val reviewCard = FsrsScheduler.CardSnapshot(
            stability = 5.0,
            difficulty = 5.0,
            elapsedDays = 5.0,
            scheduledDays = 5.0,
            reps = 2,
            lapses = 0,
            state = FsrsState.REVIEW,
            lastReviewEpochMs = baseTimeMs - 5L * FsrsScheduler.MS_PER_DAY
        )

        val hard = scheduler.schedule(reviewCard, ReviewRating.HARD, baseTimeMs)
        val good = scheduler.schedule(reviewCard, ReviewRating.GOOD, baseTimeMs)
        val easy = scheduler.schedule(reviewCard, ReviewRating.EASY, baseTimeMs)

        assertEquals(FsrsState.REVIEW, good.nextState)
        assertTrue(good.nextStability > reviewCard.stability)
        assertTrue(easy.nextStability > good.nextStability)
        assertTrue(hard.scheduledDays <= good.scheduledDays)
        assertTrue(good.scheduledDays < easy.scheduledDays)
    }

    @Test
    fun difficultyStaysClampedWithinOneToTen() {
        var d = 1.0
        repeat(20) { d = scheduler.nextDifficulty(d, ReviewRating.EASY) }
        assertTrue(d in 1.0..10.0)

        var dHigh = 10.0
        repeat(20) { dHigh = scheduler.nextDifficulty(dHigh, ReviewRating.AGAIN) }
        assertTrue(dHigh in 1.0..10.0)
    }
}
