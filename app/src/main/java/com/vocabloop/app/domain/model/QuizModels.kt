package com.vocabloop.app.domain.model

enum class QuizType(val labelFa: String, val isActiveRecall: Boolean) {
    EN_TO_FA_MCQ("انگلیسی به فارسی (چهارگزینه‌ای)", false),
    FA_TO_EN_RECALL("فارسی به انگلیسی (یادآوری فعال)", true),
    FILL_IN_BLANK("تکمیل جمله (یادآوری فعال)", true),
    LISTENING_IDENTIFY("شنیداری و تشخیص واژه", true),
    CHOOSE_CORRECT_SENTENCE("انتخاب جمله انگلیسی درست", false),
    PRODUCE_SENTENCE("ساخت جمله با واژه (تولید فعال)", true)
}

data class QuizQuestion(
    val id: String,
    val type: QuizType,
    val vocabulary: VocabularyWord,
    val promptPrimary: String,
    val promptSecondary: String?,
    val options: List<String> = emptyList(),
    val correctAnswer: String,
    val direction: StudyDirection
)

data class QuizEvaluation(
    val isCorrect: Boolean,
    val userAnswer: String,
    val correctAnswer: String,
    val feedbackFa: String,
    val explanationFa: String,
    val exampleEn: String,
    val exampleFa: String
)
