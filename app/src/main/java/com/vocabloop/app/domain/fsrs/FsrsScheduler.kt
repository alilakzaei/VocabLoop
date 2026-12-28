package com.vocabloop.app.domain.fsrs

import com.vocabloop.app.domain.model.FsrsState
import com.vocabloop.app.domain.model.ReviewRating
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Documented implementation of the FSRS-4.5 (Free Spaced Repetition Scheduler v4.5) algorithm.
 *
 * Reference specification:
 * open-spaced-repetition / fsrs4anki (FSRS-4.5, 17 default parameters):
 * - Power forgetting curve: R(t, S) = (1 + FACTOR * t / S)^DECAY,
 *   where DECAY = -0.5 and FACTOR = 19.0 / 81.0 (so R(S, S) = 0.9).
 * - Interval for target retention r: I(r, S) = (S / FACTOR) * (r^(1 / DECAY) - 1).
 * - Initial stability: S_0(G) = w[G - 1] for G in {1..4}.
 * - Initial difficulty: D_0(G) = clamp(w[4] - (G - 3) * w[5], 1.0, 10.0).
 * - Next difficulty with mean reversion toward D_0(3):
 *   D'(D, G) = clamp(w[7] * D_0(3) + (1 - w[7]) * (D - w[6] * (G - 3)), 1.0, 10.0).
 * - Recall stability (Hard/Good/Easy):
 *   S'_r(D, S, R, G) = S * (exp(w[8]) * (11 - D) * S^(-w[9]) * (exp(w[10] * (1 - R)) - 1) * hardPenalty * easyBonus + 1)
 * - Forget stability (Again):
 *   S'_f(D, S, R) = w[11] * D^(-w[12]) * ((S + 1)^w[13] - 1) * exp(w[14] * (1 - R))
 */
class FsrsScheduler(
    private val weights: DoubleArray = DEFAULT_WEIGHTS_V4_5,
    private val desiredRetention: Double = 0.9,
    private val maximumIntervalDays: Int = 36500
) {
    init {
        require(weights.size == 17) { "FSRS-4.5 requires exactly 17 parameters." }
        require(desiredRetention in 0.7..0.99) { "Desired retention must be between 0.7 and 0.99." }
    }

    data class CardSnapshot(
        val stability: Double = 0.0,
        val difficulty: Double = 0.0,
        val elapsedDays: Double = 0.0,
        val scheduledDays: Double = 0.0,
        val reps: Int = 0,
        val lapses: Int = 0,
        val state: FsrsState = FsrsState.NEW,
        val lastReviewEpochMs: Long? = null
    )

    data class ScheduleOutcome(
        val nextStability: Double,
        val nextDifficulty: Double,
        val elapsedDays: Double,
        val scheduledDays: Double,
        val nextReps: Int,
        val nextLapses: Int,
        val nextState: FsrsState,
        val nextDueEpochMs: Long,
        val retrievability: Double
    )

    fun schedule(
        card: CardSnapshot,
        rating: ReviewRating,
        nowEpochMs: Long
    ): ScheduleOutcome {
        val elapsedDays = if (card.lastReviewEpochMs == null || card.state == FsrsState.NEW) {
            0.0
        } else {
            max(0.0, (nowEpochMs - card.lastReviewEpochMs).toDouble() / MS_PER_DAY)
        }

        if (card.state == FsrsState.NEW) {
            val initS = initStability(rating)
            val initD = initDifficulty(rating)
            return when (rating) {
                ReviewRating.AGAIN -> {
                    // Re-show in 1 minute (short learning step)
                    val delayMs = 60_000L
                    ScheduleOutcome(
                        nextStability = initS,
                        nextDifficulty = initD,
                        elapsedDays = 0.0,
                        scheduledDays = delayMs.toDouble() / MS_PER_DAY,
                        nextReps = 1,
                        nextLapses = card.lapses,
                        nextState = FsrsState.LEARNING,
                        nextDueEpochMs = nowEpochMs + delayMs,
                        retrievability = 1.0
                    )
                }
                ReviewRating.HARD -> {
                    val delayMs = 5 * 60_000L
                    ScheduleOutcome(
                        nextStability = initS,
                        nextDifficulty = initD,
                        elapsedDays = 0.0,
                        scheduledDays = delayMs.toDouble() / MS_PER_DAY,
                        nextReps = 1,
                        nextLapses = card.lapses,
                        nextState = FsrsState.LEARNING,
                        nextDueEpochMs = nowEpochMs + delayMs,
                        retrievability = 1.0
                    )
                }
                ReviewRating.GOOD -> {
                    val delayMs = 10 * 60_000L
                    ScheduleOutcome(
                        nextStability = initS,
                        nextDifficulty = initD,
                        elapsedDays = 0.0,
                        scheduledDays = delayMs.toDouble() / MS_PER_DAY,
                        nextReps = 1,
                        nextLapses = card.lapses,
                        nextState = FsrsState.LEARNING,
                        nextDueEpochMs = nowEpochMs + delayMs,
                        retrievability = 1.0
                    )
                }
                ReviewRating.EASY -> {
                    val intervalDays = nextInterval(initS)
                    ScheduleOutcome(
                        nextStability = initS,
                        nextDifficulty = initD,
                        elapsedDays = 0.0,
                        scheduledDays = intervalDays.toDouble(),
                        nextReps = 1,
                        nextLapses = card.lapses,
                        nextState = FsrsState.REVIEW,
                        nextDueEpochMs = nowEpochMs + intervalDays * MS_PER_DAY,
                        retrievability = 1.0
                    )
                }
            }
        }

        if (card.state == FsrsState.LEARNING || card.state == FsrsState.RELEARNING) {
            val currentS = max(MIN_STABILITY, card.stability)
            val currentD = clampDifficulty(card.difficulty)
            val r = forgettingCurve(elapsedDays, currentS)
            val nextD = nextDifficulty(currentD, rating)

            return when (rating) {
                ReviewRating.AGAIN -> {
                    val delayMs = 5 * 60_000L
                    val nextS = if (card.state == FsrsState.RELEARNING) {
                        min(currentS, nextForgetStability(currentD, currentS, r))
                    } else {
                        initStability(ReviewRating.AGAIN)
                    }
                    ScheduleOutcome(
                        nextStability = max(MIN_STABILITY, nextS),
                        nextDifficulty = nextD,
                        elapsedDays = elapsedDays,
                        scheduledDays = delayMs.toDouble() / MS_PER_DAY,
                        nextReps = card.reps + 1,
                        nextLapses = card.lapses,
                        nextState = card.state,
                        nextDueEpochMs = nowEpochMs + delayMs,
                        retrievability = r
                    )
                }
                ReviewRating.HARD -> {
                    val delayMs = 10 * 60_000L
                    ScheduleOutcome(
                        nextStability = currentS,
                        nextDifficulty = nextD,
                        elapsedDays = elapsedDays,
                        scheduledDays = delayMs.toDouble() / MS_PER_DAY,
                        nextReps = card.reps + 1,
                        nextLapses = card.lapses,
                        nextState = card.state,
                        nextDueEpochMs = nowEpochMs + delayMs,
                        retrievability = r
                    )
                }
                ReviewRating.GOOD -> {
                    val intervalDays = nextInterval(currentS)
                    ScheduleOutcome(
                        nextStability = currentS,
                        nextDifficulty = nextD,
                        elapsedDays = elapsedDays,
                        scheduledDays = intervalDays.toDouble(),
                        nextReps = card.reps + 1,
                        nextLapses = card.lapses,
                        nextState = FsrsState.REVIEW,
                        nextDueEpochMs = nowEpochMs + intervalDays * MS_PER_DAY,
                        retrievability = r
                    )
                }
                ReviewRating.EASY -> {
                    val goodInterval = nextInterval(currentS)
                    val easyS = nextRecallStability(currentD, currentS, r, ReviewRating.EASY)
                    val easyInterval = max(nextInterval(easyS), goodInterval + 1)
                    ScheduleOutcome(
                        nextStability = easyS,
                        nextDifficulty = nextD,
                        elapsedDays = elapsedDays,
                        scheduledDays = easyInterval.toDouble(),
                        nextReps = card.reps + 1,
                        nextLapses = card.lapses,
                        nextState = FsrsState.REVIEW,
                        nextDueEpochMs = nowEpochMs + easyInterval * MS_PER_DAY,
                        retrievability = r
                    )
                }
            }
        }

        // REVIEW state
        val currentS = max(MIN_STABILITY, card.stability)
        val currentD = clampDifficulty(card.difficulty)
        val r = forgettingCurve(elapsedDays, currentS)
        val nextD = nextDifficulty(currentD, rating)

        return when (rating) {
            ReviewRating.AGAIN -> {
                val forgetS = min(currentS, nextForgetStability(currentD, currentS, r))
                val delayMs = 5 * 60_000L
                ScheduleOutcome(
                    nextStability = max(MIN_STABILITY, forgetS),
                    nextDifficulty = nextD,
                    elapsedDays = elapsedDays,
                    scheduledDays = delayMs.toDouble() / MS_PER_DAY,
                    nextReps = card.reps + 1,
                    nextLapses = card.lapses + 1,
                    nextState = FsrsState.RELEARNING,
                    nextDueEpochMs = nowEpochMs + delayMs,
                    retrievability = r
                )
            }
            ReviewRating.HARD -> {
                val hardS = nextRecallStability(currentD, currentS, r, ReviewRating.HARD)
                val goodS = nextRecallStability(currentD, currentS, r, ReviewRating.GOOD)
                val hardInterval = min(nextInterval(hardS), nextInterval(goodS))
                ScheduleOutcome(
                    nextStability = hardS,
                    nextDifficulty = nextD,
                    elapsedDays = elapsedDays,
                    scheduledDays = hardInterval.toDouble(),
                    nextReps = card.reps + 1,
                    nextLapses = card.lapses,
                    nextState = FsrsState.REVIEW,
                    nextDueEpochMs = nowEpochMs + hardInterval * MS_PER_DAY,
                    retrievability = r
                )
            }
            ReviewRating.GOOD -> {
                val hardS = nextRecallStability(currentD, currentS, r, ReviewRating.HARD)
                val goodS = nextRecallStability(currentD, currentS, r, ReviewRating.GOOD)
                val hardInterval = nextInterval(hardS)
                val goodInterval = max(nextInterval(goodS), hardInterval + 1)
                ScheduleOutcome(
                    nextStability = goodS,
                    nextDifficulty = nextD,
                    elapsedDays = elapsedDays,
                    scheduledDays = goodInterval.toDouble(),
                    nextReps = card.reps + 1,
                    nextLapses = card.lapses,
                    nextState = FsrsState.REVIEW,
                    nextDueEpochMs = nowEpochMs + goodInterval * MS_PER_DAY,
                    retrievability = r
                )
            }
            ReviewRating.EASY -> {
                val goodS = nextRecallStability(currentD, currentS, r, ReviewRating.GOOD)
                val easyS = nextRecallStability(currentD, currentS, r, ReviewRating.EASY)
                val goodInterval = nextInterval(goodS)
                val easyInterval = max(nextInterval(easyS), goodInterval + 1)
                ScheduleOutcome(
                    nextStability = easyS,
                    nextDifficulty = nextD,
                    elapsedDays = elapsedDays,
                    scheduledDays = easyInterval.toDouble(),
                    nextReps = card.reps + 1,
                    nextLapses = card.lapses,
                    nextState = FsrsState.REVIEW,
                    nextDueEpochMs = nowEpochMs + easyInterval * MS_PER_DAY,
                    retrievability = r
                )
            }
        }
    }

    fun previewIntervals(card: CardSnapshot, nowEpochMs: Long): Map<ReviewRating, String> {
        return ReviewRating.entries.associateWith { rating ->
            val outcome = schedule(card, rating, nowEpochMs)
            formatIntervalFa(outcome.nextDueEpochMs - nowEpochMs)
        }
    }

    fun forgettingCurve(elapsedDays: Double, stability: Double): Double {
        if (stability <= 0.0) return 0.0
        return (1.0 + FACTOR * elapsedDays / stability).pow(DECAY)
    }

    fun initStability(rating: ReviewRating): Double =
        max(MIN_STABILITY, weights[rating.value - 1])

    fun initDifficulty(rating: ReviewRating): Double =
        clampDifficulty(weights[4] - (rating.value - 3) * weights[5])

    fun nextDifficulty(currentDifficulty: Double, rating: ReviewRating): Double {
        val delta = -weights[6] * (rating.value - 3)
        val nextD = currentDifficulty + delta
        val meanReverted = weights[7] * initDifficulty(ReviewRating.GOOD) + (1.0 - weights[7]) * nextD
        return clampDifficulty(meanReverted)
    }

    fun nextRecallStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
        rating: ReviewRating
    ): Double {
        val hardPenalty = if (rating == ReviewRating.HARD) weights[15] else 1.0
        val easyBonus = if (rating == ReviewRating.EASY) weights[16] else 1.0
        val factor = exp(weights[8]) *
            (11.0 - difficulty) *
            stability.pow(-weights[9]) *
            (exp(weights[10] * (1.0 - retrievability)) - 1.0) *
            hardPenalty *
            easyBonus + 1.0
        return max(MIN_STABILITY, stability * factor)
    }

    fun nextForgetStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double
    ): Double {
        val result = weights[11] *
            difficulty.pow(-weights[12]) *
            ((stability + 1.0).pow(weights[13]) - 1.0) *
            exp(weights[14] * (1.0 - retrievability))
        return max(MIN_STABILITY, result)
    }

    fun nextInterval(stability: Double): Int {
        val raw = (stability / FACTOR) * (desiredRetention.pow(1.0 / DECAY) - 1.0)
        return raw.roundToInt().coerceIn(1, maximumIntervalDays)
    }

    private fun clampDifficulty(value: Double): Double = value.coerceIn(1.0, 10.0)

    companion object {
        const val VERSION = "FSRS-4.5"
        const val MS_PER_DAY = 86_400_000L
        const val DECAY = -0.5
        const val FACTOR = 19.0 / 81.0
        const val MIN_STABILITY = 0.1

        /**
         * Official FSRS-4.5 default weights (17 parameters).
         */
        val DEFAULT_WEIGHTS_V4_5 = doubleArrayOf(
            0.4872, 1.4003, 3.7145, 13.8206,
            5.1618, 1.2298, 0.8975, 0.031,
            1.6474, 0.1367, 1.0461,
            2.1072, 0.0793, 0.3246, 1.587,
            0.2272, 2.8755
        )

        fun formatIntervalFa(durationMs: Long): String {
            val minutes = max(1L, durationMs / 60_000L)
            return when {
                minutes < 60L -> "$minutes دقیقه"
                minutes < 24L * 60L -> "${minutes / 60L} ساعت"
                minutes < 30L * 24L * 60L -> "${(minutes / (24L * 60L)).coerceAtLeast(1)} روز"
                minutes < 365L * 24L * 60L -> "${(minutes / (30L * 24L * 60L)).coerceAtLeast(1)} ماه"
                else -> "${(minutes / (365L * 24L * 60L)).coerceAtLeast(1)} سال"
            }
        }
    }
}
