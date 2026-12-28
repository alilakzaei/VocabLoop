package com.vocabloop.app

import com.vocabloop.app.domain.model.QuizType
import com.vocabloop.app.domain.model.VocabularyWord
import com.vocabloop.app.domain.quiz.QuizGeneratorAndEvaluator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizEvaluatorTest {

    private val engine = QuizGeneratorAndEvaluator(Random(42))

    private val sampleWord = VocabularyWord(
        id = "a1-need-001",
        packId = "p1",
        word = "need",
        partOfSpeech = "verb",
        meaningFa = "نیاز داشتن",
        ipa = "/niːd/",
        pronunciationFa = "نید",
        ttsText = "need",
        exampleEn = "I need some water.",
        exampleFa = "من کمی آب لازم دارم.",
        clozeEn = "I ___ some water.",
        commonPhrase = "need some help",
        usageNoteFa = "برای بیان نیاز یا ضرورت استفاده می‌شود.",
        tags = listOf("daily"),
        level = "A1",
        dialect = "en-US",
        isFavorite = false,
        isLearned = true,
        createdAtEpochMs = 1000L
    )

    @Test
    fun activeRecallAcceptsCaseInsensitiveAndTrimmedWord() {
        val questions = engine.generateSession(listOf(sampleWord), selectedType = QuizType.FA_TO_EN_RECALL, maxQuestions = 1)
        val eval = engine.evaluate(questions.first(), "  NEED. ")
        assertTrue(eval.isCorrect)
    }

    @Test
    fun sentenceProductionValidatesTargetWordAndMinimumLength() {
        val questions = engine.generateSession(listOf(sampleWord), selectedType = QuizType.PRODUCE_SENTENCE, maxQuestions = 1)
        val q = questions.first()

        assertTrue(engine.evaluate(q, "I really need a cup of tea.").isCorrect)
        assertTrue(engine.evaluate(q, "She needed help yesterday.").isCorrect)
        assertFalse(engine.evaluate(q, "need water").isCorrect)
        assertFalse(engine.evaluate(q, "I want some coffee today.").isCorrect)
    }
}
