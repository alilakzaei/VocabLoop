package com.vocabloop.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vocabloop.app.data.local.VocabLoopDatabase
import com.vocabloop.app.data.repository.ReviewRepository
import com.vocabloop.app.data.repository.VocabularyRepository
import com.vocabloop.app.domain.model.ReviewRating
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VocabLoopDatabaseTest {

    private lateinit var db: VocabLoopDatabase
    private lateinit var vocabRepo: VocabularyRepository
    private lateinit var reviewRepo: ReviewRepository

    private val packJson = """
        {
          "schema_version": 1,
          "pack_id": "2026-12-28-a1-001",
          "date": "2026-12-28",
          "title": "Everyday English - Day 1",
          "level": "A1",
          "dialect": "en-US",
          "source_language": "en",
          "translation_language": "fa",
          "words": [
            {
              "id": "a1-need-001",
              "word": "need",
              "part_of_speech": "verb",
              "meaning_fa": "نیاز داشتن",
              "ipa": "/niːd/",
              "pronunciation_fa": "نید",
              "tts_text": "need",
              "example_en": "I need some water.",
              "example_fa": "من کمی آب لازم دارم.",
              "cloze_en": "I ___ some water.",
              "common_phrase": "need some help",
              "usage_note_fa": "برای بیان نیاز یا ضرورت استفاده می‌شود.",
              "tags": ["daily", "needs"]
            }
          ]
        }
    """.trimIndent()

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VocabLoopDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        vocabRepo = VocabularyRepository(db)
        reviewRepo = ReviewRepository(db, vocabRepo)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun reimportingDuplicateWordPreservesExistingReviewHistory() = runBlocking {
        val firstPreview = vocabRepo.prepareImportPreview(packJson).getOrThrow()
        val firstSummary = vocabRepo.commitImport(firstPreview, nowEpochMs = 1_000L)
        assertEquals(1, firstSummary.importedCount)

        vocabRepo.markWordAsLearned("a1-need-001", nowEpochMs = 2_000L)
        val dueCards = reviewRepo.getDueReviewCards(nowEpochMs = 100_000_000L)
        assertTrue(dueCards.isNotEmpty())
        reviewRepo.submitReview(dueCards.first(), ReviewRating.GOOD, nowEpochMs = 100_000_000L)

        val historyCountBefore = db.reviewDao().getAllReviewHistoryOnce().size
        assertEquals(1, historyCountBefore)

        // Attempt duplicate import
        val secondPreview = vocabRepo.prepareImportPreview(packJson).getOrThrow()
        assertEquals(0, secondPreview.newWords.size)
        assertEquals(listOf("a1-need-001"), secondPreview.duplicateInDbIds)

        val secondSummary = vocabRepo.commitImport(secondPreview, nowEpochMs = 200_000_000L)
        assertEquals(0, secondSummary.importedCount)
        assertEquals(1, secondSummary.preservedHistoryCount)

        // Verify review history is untouched
        val historyCountAfter = db.reviewDao().getAllReviewHistoryOnce().size
        assertEquals(1, historyCountAfter)
    }
}
