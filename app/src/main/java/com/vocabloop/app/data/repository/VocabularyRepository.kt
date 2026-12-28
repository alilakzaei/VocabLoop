package com.vocabloop.app.data.repository

import com.vocabloop.app.data.local.Converters
import com.vocabloop.app.data.local.VocabLoopDatabase
import com.vocabloop.app.data.local.entity.DailyProgressEntity
import com.vocabloop.app.data.local.entity.ReviewStateEntity
import com.vocabloop.app.data.local.entity.VocabularyEntity
import com.vocabloop.app.data.local.entity.VocabularyPackEntity
import com.vocabloop.app.domain.importer.VocabularyJsonParser
import com.vocabloop.app.domain.model.ImportPreview
import com.vocabloop.app.domain.model.ImportSummary
import com.vocabloop.app.domain.model.JsonParseResult
import com.vocabloop.app.domain.model.StudyDirection
import com.vocabloop.app.domain.model.VocabularyPack
import com.vocabloop.app.domain.model.VocabularyWord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class VocabularyRepository(
    private val database: VocabLoopDatabase,
    private val parser: VocabularyJsonParser = VocabularyJsonParser()
) {
    private val vocabularyDao = database.vocabularyDao()
    private val reviewDao = database.reviewDao()
    private val progressDao = database.progressDao()
    private val converters = Converters()

    fun observeAllWords(): Flow<List<VocabularyWord>> =
        vocabularyDao.observeAllWords().map { list -> list.map { it.toDomain() } }

    fun observeAllPacks(): Flow<List<VocabularyPack>> =
        vocabularyDao.observeAllPacks().map { packs ->
            packs.map { pack ->
                val count = vocabularyDao.countWordsInPack(pack.packId)
                VocabularyPack(
                    packId = pack.packId,
                    schemaVersion = pack.schemaVersion,
                    date = pack.date,
                    title = pack.title,
                    level = pack.level,
                    dialect = pack.dialect,
                    sourceLanguage = pack.sourceLanguage,
                    translationLanguage = pack.translationLanguage,
                    wordCount = count,
                    importedAtEpochMs = pack.importedAtEpochMs
                )
            }
        }

    suspend fun getNewWordsForDailySession(limit: Int): List<VocabularyWord> =
        vocabularyDao.getUnlearnedWords(limit).map { it.toDomain() }

    suspend fun getAllWordsOnce(): List<VocabularyWord> =
        vocabularyDao.getAllWordsOnce().map { it.toDomain() }

    suspend fun getLearnedWordsOnce(): List<VocabularyWord> =
        vocabularyDao.getLearnedWordsOnce().map { it.toDomain() }

    suspend fun toggleFavorite(wordId: String, currentFavorite: Boolean) {
        vocabularyDao.setFavorite(wordId, !currentFavorite)
    }

    /**
     * Marks a word as learned during the daily New Vocabulary Learning flow,
     * initializes independent FSRS review states across all 4 study directions,
     * and updates today's DailyProgressEntity.
     */
    suspend fun markWordAsLearned(
        wordId: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        vocabularyDao.setLearned(wordId, true)

        val initialStates = listOf(
            ReviewStateEntity(
                vocabularyId = wordId,
                direction = StudyDirection.EN_TO_FA.name,
                dueAtEpochMs = nowEpochMs + 10 * 60_000L // 10 minutes
            ),
            ReviewStateEntity(
                vocabularyId = wordId,
                direction = StudyDirection.FA_TO_EN.name,
                dueAtEpochMs = nowEpochMs + 4 * 3_600_000L // 4 hours
            ),
            ReviewStateEntity(
                vocabularyId = wordId,
                direction = StudyDirection.CLOZE.name,
                dueAtEpochMs = nowEpochMs + 12 * 3_600_000L // 12 hours
            ),
            ReviewStateEntity(
                vocabularyId = wordId,
                direction = StudyDirection.LISTENING.name,
                dueAtEpochMs = nowEpochMs + 24 * 3_600_000L // 24 hours
            )
        )
        reviewDao.insertReviewStatesIgnore(initialStates)

        val today = DateUtils.todayIso(nowEpochMs)
        val existing = progressDao.getDailyProgress(today) ?: DailyProgressEntity(dateIso = today)
        progressDao.upsertDailyProgress(
            existing.copy(
                newWordsLearned = existing.newWordsLearned + 1,
                updatedAtEpochMs = nowEpochMs
            )
        )
    }

    /**
     * Parses, validates, and previews a JSON vocabulary package without writing to DB.
     */
    suspend fun prepareImportPreview(rawJson: String): Result<ImportPreview> {
        return when (val parsed = parser.parseAndValidate(rawJson)) {
            is JsonParseResult.Error -> Result.failure(
                IllegalArgumentException(parsed.errorsFa.joinToString("\n• ", prefix = "• "))
            )
            is JsonParseResult.Success -> {
                val pack = parsed.pack
                val candidateIds = pack.words.map { it.id }
                val existingIds = if (candidateIds.isEmpty()) {
                    emptySet()
                } else {
                    vocabularyDao.findExistingWordIds(candidateIds).toSet()
                }
                val newWords = pack.words.filter { it.id !in existingIds }
                val packAlreadyExists = vocabularyDao.packExists(pack.packId)
                Result.success(
                    ImportPreview(
                        pack = pack,
                        newWords = newWords,
                        duplicateInDbIds = existingIds.toList(),
                        duplicateInJsonIds = pack.duplicateIdsInJson,
                        packAlreadyExists = packAlreadyExists
                    )
                )
            }
        }
    }

    /**
     * Imports validated new words transactionally while preserving all existing vocabulary
     * and FSRS review history for any duplicate IDs.
     */
    suspend fun commitImport(
        preview: ImportPreview,
        nowEpochMs: Long = System.currentTimeMillis()
    ): ImportSummary {
        val pack = preview.pack
        val packEntity = VocabularyPackEntity(
            packId = pack.packId,
            schemaVersion = pack.schemaVersion,
            date = pack.date,
            title = pack.title,
            level = pack.level,
            dialect = pack.dialect,
            sourceLanguage = pack.sourceLanguage,
            translationLanguage = pack.translationLanguage,
            importedAtEpochMs = nowEpochMs
        )

        val wordEntities = preview.newWords.mapIndexed { idx, w ->
            VocabularyEntity(
                id = w.id,
                packId = pack.packId,
                word = w.word,
                partOfSpeech = w.partOfSpeech,
                meaningFa = w.meaningFa,
                ipa = w.ipa,
                pronunciationFa = w.pronunciationFa,
                ttsText = w.ttsText,
                exampleEn = w.exampleEn,
                exampleFa = w.exampleFa,
                clozeEn = w.clozeEn,
                commonPhrase = w.commonPhrase,
                usageNoteFa = w.usageNoteFa,
                tagsJson = converters.fromStringList(w.tags),
                level = pack.level,
                dialect = pack.dialect,
                isFavorite = false,
                isLearned = false,
                createdAtEpochMs = nowEpochMs + idx
            )
        }

        val insertedCount = vocabularyDao.importPackTransactionally(packEntity, wordEntities)
        val skippedDuplicates = preview.duplicateInDbIds.size + preview.duplicateInJsonIds.size

        return ImportSummary(
            packTitle = pack.title,
            importedCount = insertedCount,
            skippedDuplicateCount = skippedDuplicates,
            preservedHistoryCount = preview.duplicateInDbIds.size
        )
    }

    fun VocabularyEntity.toDomain(): VocabularyWord = VocabularyWord(
        id = id,
        packId = packId,
        word = word,
        partOfSpeech = partOfSpeech,
        meaningFa = meaningFa,
        ipa = ipa,
        pronunciationFa = pronunciationFa,
        ttsText = ttsText,
        exampleEn = exampleEn,
        exampleFa = exampleFa,
        clozeEn = clozeEn,
        commonPhrase = commonPhrase,
        usageNoteFa = usageNoteFa,
        tags = converters.toStringList(tagsJson),
        level = level,
        dialect = dialect,
        isFavorite = isFavorite,
        isLearned = isLearned,
        createdAtEpochMs = createdAtEpochMs
    )
}
