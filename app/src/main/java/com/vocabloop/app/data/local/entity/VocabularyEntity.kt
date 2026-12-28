package com.vocabloop.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vocabulary",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyPackEntity::class,
            parentColumns = ["pack_id"],
            childColumns = ["pack_id"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(value = ["pack_id"]),
        Index(value = ["word"]),
        Index(value = ["level"]),
        Index(value = ["is_favorite"]),
        Index(value = ["is_learned"])
    ]
)
data class VocabularyEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,
    @ColumnInfo(name = "pack_id")
    val packId: String,
    @ColumnInfo(name = "word")
    val word: String,
    @ColumnInfo(name = "part_of_speech")
    val partOfSpeech: String,
    @ColumnInfo(name = "meaning_fa")
    val meaningFa: String,
    @ColumnInfo(name = "ipa")
    val ipa: String,
    @ColumnInfo(name = "pronunciation_fa")
    val pronunciationFa: String,
    @ColumnInfo(name = "tts_text")
    val ttsText: String,
    @ColumnInfo(name = "example_en")
    val exampleEn: String,
    @ColumnInfo(name = "example_fa")
    val exampleFa: String,
    @ColumnInfo(name = "cloze_en")
    val clozeEn: String,
    @ColumnInfo(name = "common_phrase")
    val commonPhrase: String,
    @ColumnInfo(name = "usage_note_fa")
    val usageNoteFa: String,
    @ColumnInfo(name = "tags_json")
    val tagsJson: String,
    @ColumnInfo(name = "level")
    val level: String,
    @ColumnInfo(name = "dialect")
    val dialect: String,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean = false,
    @ColumnInfo(name = "is_learned")
    val isLearned: Boolean = false,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long
)
