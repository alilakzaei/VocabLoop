package com.vocabloop.app.domain.quiz

import com.vocabloop.app.domain.model.QuizEvaluation
import com.vocabloop.app.domain.model.QuizQuestion
import com.vocabloop.app.domain.model.QuizType
import com.vocabloop.app.domain.model.StudyDirection
import com.vocabloop.app.domain.model.VocabularyWord
import kotlin.random.Random

class QuizGeneratorAndEvaluator(
    private val random: Random = Random.Default
) {
    fun generateSession(
        pool: List<VocabularyWord>,
        selectedType: QuizType? = null,
        maxQuestions: Int = 8
    ): List<QuizQuestion> {
        if (pool.isEmpty()) return emptyList()
        val shuffled = pool.shuffled(random).take(maxQuestions)
        val types = if (selectedType != null) {
            listOf(selectedType)
        } else {
            // Ensure strong mix of Active Recall and contextual exercises
            listOf(
                QuizType.FA_TO_EN_RECALL,
                QuizType.FILL_IN_BLANK,
                QuizType.LISTENING_IDENTIFY,
                QuizType.EN_TO_FA_MCQ,
                QuizType.CHOOSE_CORRECT_SENTENCE,
                QuizType.PRODUCE_SENTENCE
            )
        }

        return shuffled.mapIndexed { index, word ->
            val type = types[index % types.size]
            buildQuestion(word, pool, type, index)
        }
    }

    private fun buildQuestion(
        target: VocabularyWord,
        pool: List<VocabularyWord>,
        type: QuizType,
        index: Int
    ): QuizQuestion {
        val others = pool.filter { it.id != target.id }.shuffled(random)

        return when (type) {
            QuizType.EN_TO_FA_MCQ -> {
                val distractors = others.map { it.meaningFa }.distinct().take(3)
                val options = (distractors + target.meaningFa).distinct().shuffled(random)
                QuizQuestion(
                    id = "${target.id}-mcq-$index",
                    type = type,
                    vocabulary = target,
                    promptPrimary = target.word,
                    promptSecondary = "${target.partOfSpeech} • ${target.ipa}",
                    options = options,
                    correctAnswer = target.meaningFa,
                    direction = StudyDirection.EN_TO_FA
                )
            }
            QuizType.FA_TO_EN_RECALL -> {
                QuizQuestion(
                    id = "${target.id}-recall-$index",
                    type = type,
                    vocabulary = target,
                    promptPrimary = target.meaningFa,
                    promptSecondary = "نقش دستوری: ${target.partOfSpeech} • راهنمای تلفظ: ${target.pronunciationFa}",
                    options = emptyList(),
                    correctAnswer = target.word,
                    direction = StudyDirection.FA_TO_EN
                )
            }
            QuizType.FILL_IN_BLANK -> {
                QuizQuestion(
                    id = "${target.id}-cloze-$index",
                    type = type,
                    vocabulary = target,
                    promptPrimary = target.clozeEn,
                    promptSecondary = target.exampleFa,
                    options = emptyList(),
                    correctAnswer = target.word,
                    direction = StudyDirection.CLOZE
                )
            }
            QuizType.LISTENING_IDENTIFY -> {
                QuizQuestion(
                    id = "${target.id}-listen-$index",
                    type = type,
                    vocabulary = target,
                    promptPrimary = "به تلفظ گوش دهید و واژه انگلیسی را بنویسید",
                    promptSecondary = "تلفظ فونتیک: ${target.ipa}",
                    options = emptyList(),
                    correctAnswer = target.word,
                    direction = StudyDirection.LISTENING
                )
            }
            QuizType.CHOOSE_CORRECT_SENTENCE -> {
                val fakeSentences = others.take(3).map { other ->
                    // Replace the other word's cloze blank with target.word to create an unnatural/incorrect distractor
                    other.clozeEn.replace("___", target.word)
                }.filter { !it.equals(target.exampleEn, ignoreCase = true) }

                val options = (fakeSentences + target.exampleEn).distinct().shuffled(random)
                QuizQuestion(
                    id = "${target.id}-sent-$index",
                    type = type,
                    vocabulary = target,
                    promptPrimary = target.word,
                    promptSecondary = "معنی: ${target.meaningFa} — کدام جمله انگلیسی طبیعی و درست است؟",
                    options = options,
                    correctAnswer = target.exampleEn,
                    direction = StudyDirection.CLOZE
                )
            }
            QuizType.PRODUCE_SENTENCE -> {
                QuizQuestion(
                    id = "${target.id}-prod-$index",
                    type = type,
                    vocabulary = target,
                    promptPrimary = target.word,
                    promptSecondary = "معنی: ${target.meaningFa} • عبارت رایج: ${target.commonPhrase}",
                    options = emptyList(),
                    correctAnswer = target.exampleEn,
                    direction = StudyDirection.FA_TO_EN
                )
            }
        }
    }

    fun evaluate(question: QuizQuestion, userAnswerRaw: String): QuizEvaluation {
        val cleaned = userAnswerRaw.trim()
        val vocab = question.vocabulary

        val isCorrect = when (question.type) {
            QuizType.EN_TO_FA_MCQ,
            QuizType.CHOOSE_CORRECT_SENTENCE -> {
                cleaned == question.correctAnswer.trim()
            }
            QuizType.FA_TO_EN_RECALL,
            QuizType.FILL_IN_BLANK,
            QuizType.LISTENING_IDENTIFY -> {
                normalizeEnglish(cleaned) == normalizeEnglish(question.correctAnswer)
            }
            QuizType.PRODUCE_SENTENCE -> {
                evaluateSentenceProduction(cleaned, vocab.word)
            }
        }

        val feedbackFa = when {
            question.type == QuizType.PRODUCE_SENTENCE && isCorrect ->
                "آفرین! واژه «${vocab.word}» را در یک جمله انگلیسی ساختارمند به کار بردید. جمله خود را با مثال استاندارد زیر مقایسه کنید."
            question.type == QuizType.PRODUCE_SENTENCE && !isCorrect ->
                "جمله شما باید حداقل ۳ کلمه انگلیسی داشته باشد و شامل واژه «${vocab.word}» (یا شکل صرف‌شده آن) باشد."
            isCorrect ->
                "پاسخ شما کاملاً درست است!"
            else ->
                "پاسخ درست: ${question.correctAnswer}"
        }

        return QuizEvaluation(
            isCorrect = isCorrect,
            userAnswer = cleaned,
            correctAnswer = question.correctAnswer,
            feedbackFa = feedbackFa,
            explanationFa = vocab.usageNoteFa,
            exampleEn = vocab.exampleEn,
            exampleFa = vocab.exampleFa
        )
    }

    private fun evaluateSentenceProduction(sentence: String, targetWord: String): Boolean {
        val tokens = sentence
            .lowercase()
            .replace(Regex("[^a-z'\\s-]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        if (tokens.size < 3) return false
        val base = targetWord.trim().lowercase()
        // Support exact word or basic English inflections (s, es, ed, ing, d)
        return tokens.any { token ->
            token == base ||
                token == "${base}s" ||
                token == "${base}es" ||
                token == "${base}ed" ||
                token == "${base}d" ||
                token == "${base}ing" ||
                (base.endsWith("e") && token == "${base.dropLast(1)}ing")
        }
    }

    private fun normalizeEnglish(text: String): String =
        text.trim()
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trimEnd('.', '!', '?')
}
