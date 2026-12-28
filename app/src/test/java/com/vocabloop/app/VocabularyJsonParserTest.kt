package com.vocabloop.app

import com.vocabloop.app.domain.importer.VocabularyJsonParser
import com.vocabloop.app.domain.model.JsonParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabularyJsonParserTest {

    private val parser = VocabularyJsonParser()

    private val validSampleJson = """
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

    @Test
    fun parsesValidSchemaV1PackSuccessfully() {
        val result = parser.parseAndValidate(validSampleJson)
        assertTrue(result is JsonParseResult.Success)
        val pack = (result as JsonParseResult.Success).pack
        assertEquals("2026-12-28-a1-001", pack.packId)
        assertEquals("A1", pack.level)
        assertEquals(1, pack.words.size)
        assertEquals("need", pack.words.first().word)
        assertTrue(pack.duplicateIdsInJson.isEmpty())
    }

    @Test
    fun detectsDuplicateIdsInsideSameJsonPack() {
        val dupJson = """
            {
              "schema_version": 1,
              "pack_id": "2026-12-28-a1-dup",
              "date": "2026-12-28",
              "title": "Duplicate Test",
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
                  "usage_note_fa": "برای بیان نیاز استفاده می‌شود.",
                  "tags": ["daily"]
                },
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
                  "usage_note_fa": "برای بیان نیاز استفاده می‌شود.",
                  "tags": ["daily"]
                }
              ]
            }
        """.trimIndent()

        val result = parser.parseAndValidate(dupJson)
        assertTrue(result is JsonParseResult.Success)
        val pack = (result as JsonParseResult.Success).pack
        assertEquals(1, pack.words.size)
        assertEquals(listOf("a1-need-001"), pack.duplicateIdsInJson)
    }

    @Test
    fun rejectsMalformedJsonWithPersianError() {
        val result = parser.parseAndValidate("{ invalid json")
        assertTrue(result is JsonParseResult.Error)
        val errors = (result as JsonParseResult.Error).errorsFa
        assertTrue(errors.any { it.contains("JSON") })
    }

    @Test
    fun rejectsUnsupportedSchemaVersionAndMissingClozeBlank() {
        val invalid = validSampleJson
            .replace("\"schema_version\": 1", "\"schema_version\": 2")
            .replace("I ___ some water.", "I need some water.")

        val result = parser.parseAndValidate(invalid)
        assertTrue(result is JsonParseResult.Error)
        val errors = (result as JsonParseResult.Error).errorsFa
        assertTrue(errors.any { it.contains("schema_version") })
        assertTrue(errors.any { it.contains("cloze_en") })
    }
}
