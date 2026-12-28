package com.vocabloop.app.domain.model

data class VocabularyWord(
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
    val tags: List<String>,
    val level: String,
    val dialect: String,
    val isFavorite: Boolean,
    val isLearned: Boolean,
    val createdAtEpochMs: Long
)

data class VocabularyPack(
    val packId: String,
    val schemaVersion: Int,
    val date: String,
    val title: String,
    val level: String,
    val dialect: String,
    val sourceLanguage: String,
    val translationLanguage: String,
    val wordCount: Int,
    val importedAtEpochMs: Long
)

data class ReviewCardItem(
    val reviewStateId: Long,
    val vocabulary: VocabularyWord,
    val direction: StudyDirection,
    val stability: Double,
    val difficulty: Double,
    val elapsedDays: Double,
    val scheduledDays: Double,
    val reps: Int,
    val lapses: Int,
    val state: FsrsState,
    val dueAtEpochMs: Long,
    val lastReviewEpochMs: Long?
)

data class UserSettings(
    val dailyNewWordTarget: Int = 5,
    val defaultLevel: String = "A1",
    val preferredDialect: Dialect = Dialect.EN_US,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)
