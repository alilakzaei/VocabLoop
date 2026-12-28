package com.vocabloop.app.data.backup

import com.vocabloop.app.data.local.VocabLoopDatabase
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class VocabLoopBackupPayload(
    val backupVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val packs: List<BackupPack>,
    val words: List<BackupWord>,
    val reviewStates: List<BackupReviewState>,
    val reviewHistory: List<BackupReviewHistory>,
    val dailyProgress: List<BackupDailyProgress>
)

@Serializable
data class BackupPack(
    val packId: String,
    val schemaVersion: Int,
    val date: String,
    val title: String,
    val level: String,
    val dialect: String,
    val importedAtEpochMs: Long
)

@Serializable
data class BackupWord(
    val id: String,
    val packId: String,
    val word: String,
    val partOfSpeech: String,
    val meaningFa: String,
    val ipa: String,
    val pronunciationFa: String,
    val ttsText: String,
    val exampleEn: String,
    val exampleFa: String,
    val clozeEn: String,
    val commonPhrase: String,
    val usageNoteFa: String,
    val tagsJson: String,
    val level: String,
    val dialect: String,
    val isFavorite: Boolean,
    val isLearned: Boolean
)

@Serializable
data class BackupReviewState(
    val vocabularyId: String,
    val direction: String,
    val stability: Double,
    val difficulty: Double,
    val elapsedDays: Double,
    val scheduledDays: Double,
    val reps: Int,
    val lapses: Int,
    val state: String,
    val dueAtEpochMs: Long,
    val lastReviewEpochMs: Long?
)

@Serializable
data class BackupReviewHistory(
    val vocabularyId: String,
    val direction: String,
    val rating: Int,
    val isCorrect: Boolean,
    val stabilityAfter: Double,
    val difficultyAfter: Double,
    val scheduledDaysAfter: Double,
    val source: String,
    val reviewedAtEpochMs: Long
)

@Serializable
data class BackupDailyProgress(
    val dateIso: String,
    val newWordsLearned: Int,
    val reviewsCompleted: Int,
    val quizzesCompleted: Int,
    val correctAnswers: Int,
    val totalAnswers: Int
)

class BackupManager(private val database: VocabLoopDatabase) {

    private val json = Json { prettyPrint = true }

    suspend fun exportBackupJson(nowEpochMs: Long = System.currentTimeMillis()): String {
        val packs = database.vocabularyDao().getAllPacksOnce().map {
            BackupPack(
                packId = it.packId,
                schemaVersion = it.schemaVersion,
                date = it.date,
                title = it.title,
                level = it.level,
                dialect = it.dialect,
                importedAtEpochMs = it.importedAtEpochMs
            )
        }
        val words = database.vocabularyDao().getAllWordsOnce().map {
            BackupWord(
                id = it.id,
                packId = it.packId,
                word = it.word,
                partOfSpeech = it.partOfSpeech,
                meaningFa = it.meaningFa,
                ipa = it.ipa,
                pronunciationFa = it.pronunciationFa,
                ttsText = it.ttsText,
                exampleEn = it.exampleEn,
                exampleFa = it.exampleFa,
                clozeEn = it.clozeEn,
                commonPhrase = it.commonPhrase,
                usageNoteFa = it.usageNoteFa,
                tagsJson = it.tagsJson,
                level = it.level,
                dialect = it.dialect,
                isFavorite = it.isFavorite,
                isLearned = it.isLearned
            )
        }
        val reviewStates = database.reviewDao().getAllReviewStatesOnce().map {
            BackupReviewState(
                vocabularyId = it.vocabularyId,
                direction = it.direction,
                stability = it.stability,
                difficulty = it.difficulty,
                elapsedDays = it.elapsedDays,
                scheduledDays = it.scheduledDays,
                reps = it.reps,
                lapses = it.lapses,
                state = it.state,
                dueAtEpochMs = it.dueAtEpochMs,
                lastReviewEpochMs = it.lastReviewEpochMs
            )
        }
        val history = database.reviewDao().getAllReviewHistoryOnce().map {
            BackupReviewHistory(
                vocabularyId = it.vocabularyId,
                direction = it.direction,
                rating = it.rating,
                isCorrect = it.isCorrect,
                stabilityAfter = it.stabilityAfter,
                difficultyAfter = it.difficultyAfter,
                scheduledDaysAfter = it.scheduledDaysAfter,
                source = it.source,
                reviewedAtEpochMs = it.reviewedAtEpochMs
            )
        }
        val daily = database.progressDao().getAllDailyProgressOnce().map {
            BackupDailyProgress(
                dateIso = it.dateIso,
                newWordsLearned = it.newWordsLearned,
                reviewsCompleted = it.reviewsCompleted,
                quizzesCompleted = it.quizzesCompleted,
                correctAnswers = it.correctAnswers,
                totalAnswers = it.totalAnswers
            )
        }

        val payload = VocabLoopBackupPayload(
            exportedAtEpochMs = nowEpochMs,
            packs = packs,
            words = words,
            reviewStates = reviewStates,
            reviewHistory = history,
            dailyProgress = daily
        )
        return json.encodeToString(payload)
    }
}
