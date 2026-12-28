package com.vocabloop.app.domain.importer

import com.vocabloop.app.domain.model.JsonParseResult
import com.vocabloop.app.domain.model.ValidatedPackImport
import com.vocabloop.app.domain.model.ValidatedWordImport
import com.vocabloop.app.domain.model.VocabularyPackJsonDto
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class VocabularyJsonParser {

    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        explicitNulls = false
    }

    fun parseAndValidate(rawJson: String): JsonParseResult {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return JsonParseResult.Error(listOf("متن JSON خالی است. لطفاً محتوای بسته واژگان را وارد یا یک فایل انتخاب کنید."))
        }

        val dto = try {
            json.decodeFromString<VocabularyPackJsonDto>(trimmed)
        } catch (e: SerializationException) {
            return JsonParseResult.Error(
                listOf(
                    "ساختار JSON معتبر نیست یا کلید ناشناخته‌ای در آن وجود دارد.",
                    "جزئیات فنی: ${e.message?.take(180) ?: "خطای نحوی JSON"}"
                )
            )
        } catch (e: IllegalArgumentException) {
            return JsonParseResult.Error(
                listOf("خواندن بسته JSON با خطا مواجه شد: ${e.message?.take(180) ?: "فرمت نامعتبر"}")
            )
        }

        val errors = mutableListOf<String>()

        if (dto.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            errors += "نسخه اسکیما (schema_version) باید برابر $SUPPORTED_SCHEMA_VERSION باشد (مقدار فعلی: ${dto.schemaVersion ?: "نامشخص"})."
        }

        val packId = dto.packId?.trim().orEmpty()
        if (packId.isEmpty()) {
            errors += "شناسه بسته (pack_id) نمی‌تواند خالی باشد."
        }

        val date = dto.date?.trim().orEmpty()
        if (!DATE_REGEX.matches(date)) {
            errors += "تاریخ بسته (date) باید با فرمت YYYY-MM-DD باشد (مثلاً 2026-12-28)."
        }

        val title = dto.title?.trim().orEmpty()
        if (title.isEmpty()) {
            errors += "عنوان بسته (title) نمی‌تواند خالی باشد."
        }

        val level = dto.level?.trim()?.uppercase().orEmpty()
        if (level !in VALID_LEVELS) {
            errors += "سطح CEFR (level) باید یکی از مقادیر A1، A2، B1، B2، C1 یا C2 باشد."
        }

        val dialect = dto.dialect?.trim().orEmpty()
        if (dialect !in VALID_DIALECTS) {
            errors += "لهجه (dialect) باید en-US یا en-GB باشد."
        }

        val sourceLanguage = dto.sourceLanguage?.trim()?.lowercase().orEmpty()
        if (sourceLanguage != "en") {
            errors += "زبان مبدا (source_language) باید برابر en باشد."
        }

        val translationLanguage = dto.translationLanguage?.trim()?.lowercase().orEmpty()
        if (translationLanguage != "fa") {
            errors += "زبان ترجمه (translation_language) باید برابر fa باشد."
        }

        val rawWords = dto.words
        if (rawWords.isNullOrEmpty()) {
            errors += "فهرست واژگان (words) خالی است یا وجود ندارد."
        }

        val validWords = mutableListOf<ValidatedWordImport>()
        val seenIds = mutableSetOf<String>()
        val duplicateIdsInJson = mutableListOf<String>()

        rawWords?.forEachIndexed { index, w ->
            val num = index + 1
            val id = w.id?.trim().orEmpty()
            val word = w.word?.trim().orEmpty()
            val pos = w.partOfSpeech?.trim().orEmpty()
            val meaningFa = w.meaningFa?.trim().orEmpty()
            val ipa = w.ipa?.trim().orEmpty()
            val pronFa = w.pronunciationFa?.trim().orEmpty()
            val ttsText = w.ttsText?.trim().orEmpty()
            val exampleEn = w.exampleEn?.trim().orEmpty()
            val exampleFa = w.exampleFa?.trim().orEmpty()
            val clozeEn = w.clozeEn?.trim().orEmpty()
            val commonPhrase = w.commonPhrase?.trim().orEmpty()
            val usageNoteFa = w.usageNoteFa?.trim().orEmpty()
            val tags = w.tags?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()

            if (id.isEmpty()) errors += "واژه شماره $num: فیلد id خالی است."
            if (word.isEmpty()) errors += "واژه شماره $num: فیلد word خالی است."
            if (pos.isEmpty()) errors += "واژه شماره $num ($word): فیلد part_of_speech خالی است."
            if (meaningFa.isEmpty()) errors += "واژه شماره $num ($word): فیلد meaning_fa خالی است."
            if (ipa.isEmpty()) errors += "واژه شماره $num ($word): فیلد ipa خالی است."
            if (pronFa.isEmpty()) errors += "واژه شماره $num ($word): فیلد pronunciation_fa خالی است."
            if (ttsText.isEmpty()) errors += "واژه شماره $num ($word): فیلد tts_text خالی است."
            if (exampleEn.isEmpty()) errors += "واژه شماره $num ($word): فیلد example_en خالی است."
            if (exampleFa.isEmpty()) errors += "واژه شماره $num ($word): فیلد example_fa خالی است."
            if (clozeEn.isEmpty() || !clozeEn.contains("___")) {
                errors += "واژه شماره $num ($word): فیلد cloze_en باید شامل جای خالی ___ باشد."
            }
            if (commonPhrase.isEmpty()) errors += "واژه شماره $num ($word): فیلد common_phrase خالی است."
            if (usageNoteFa.isEmpty()) errors += "واژه شماره $num ($word): فیلد usage_note_fa خالی است."
            if (tags.isEmpty()) errors += "واژه شماره $num ($word): حداقل یک برچسب در فیلد tags لازم است."

            if (id.isNotEmpty()) {
                if (!seenIds.add(id)) {
                    duplicateIdsInJson += id
                } else {
                    validWords += ValidatedWordImport(
                        id = id,
                        word = word,
                        partOfSpeech = pos,
                        meaningFa = meaningFa,
                        ipa = ipa,
                        pronunciationFa = pronFa,
                        ttsText = ttsText,
                        exampleEn = exampleEn,
                        exampleFa = exampleFa,
                        clozeEn = clozeEn,
                        commonPhrase = commonPhrase,
                        usageNoteFa = usageNoteFa,
                        tags = tags
                    )
                }
            }
        }

        if (errors.isNotEmpty()) {
            return JsonParseResult.Error(errors)
        }

        return JsonParseResult.Success(
            ValidatedPackImport(
                schemaVersion = SUPPORTED_SCHEMA_VERSION,
                packId = packId,
                date = date,
                title = title,
                level = level,
                dialect = dialect,
                sourceLanguage = sourceLanguage,
                translationLanguage = translationLanguage,
                words = validWords,
                duplicateIdsInJson = duplicateIdsInJson
            )
        )
    }

    companion object {
        const val SUPPORTED_SCHEMA_VERSION = 1
        private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        private val VALID_LEVELS = setOf("A1", "A2", "B1", "B2", "C1", "C2")
        private val VALID_DIALECTS = setOf("en-US", "en-GB")
    }
}
