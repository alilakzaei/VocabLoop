package com.vocabloop.app.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VocabularyPackJsonDto(
    @SerialName("schema_version") val schemaVersion: Int? = null,
    @SerialName("pack_id") val packId: String? = null,
    @SerialName("date") val date: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("level") val level: String? = null,
    @SerialName("dialect") val dialect: String? = null,
    @SerialName("source_language") val sourceLanguage: String? = null,
    @SerialName("translation_language") val translationLanguage: String? = null,
    @SerialName("words") val words: List<VocabularyWordJsonDto>? = null
)

@Serializable
data class VocabularyWordJsonDto(
    @SerialName("id") val id: String? = null,
    @SerialName("word") val word: String? = null,
    @SerialName("part_of_speech") val partOfSpeech: String? = null,
    @SerialName("meaning_fa") val meaningFa: String? = null,
    @SerialName("ipa") val ipa: String? = null,
    @SerialName("pronunciation_fa") val pronunciationFa: String? = null,
    @SerialName("tts_text") val ttsText: String? = null,
    @SerialName("example_en") val exampleEn: String? = null,
    @SerialName("example_fa") val exampleFa: String? = null,
    @SerialName("cloze_en") val clozeEn: String? = null,
    @SerialName("common_phrase") val commonPhrase: String? = null,
    @SerialName("usage_note_fa") val usageNoteFa: String? = null,
    @SerialName("tags") val tags: List<String>? = null
)

data class ValidatedWordImport(
    val id: String,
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
    val tags: List<String>
)

data class ValidatedPackImport(
    val schemaVersion: Int,
    val packId: String,
    val date: String,
    val title: String,
    val level: String,
    val dialect: String,
    val sourceLanguage: String,
    val translationLanguage: String,
    val words: List<ValidatedWordImport>,
    val duplicateIdsInJson: List<String>
)

sealed interface JsonParseResult {
    data class Success(val pack: ValidatedPackImport) : JsonParseResult
    data class Error(val errorsFa: List<String>) : JsonParseResult
}

data class ImportPreview(
    val pack: ValidatedPackImport,
    val newWords: List<ValidatedWordImport>,
    val duplicateInDbIds: List<String>,
    val duplicateInJsonIds: List<String>,
    val packAlreadyExists: Boolean
)

data class ImportSummary(
    val packTitle: String,
    val importedCount: Int,
    val skippedDuplicateCount: Int,
    val preservedHistoryCount: Int
)
