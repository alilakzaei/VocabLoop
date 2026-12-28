package com.vocabloop.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vocabulary_packs",
    indices = [
        Index(value = ["date"]),
        Index(value = ["level"])
    ]
)
data class VocabularyPackEntity(
    @PrimaryKey
    @ColumnInfo(name = "pack_id")
    val packId: String,
    @ColumnInfo(name = "schema_version")
    val schemaVersion: Int,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "level")
    val level: String,
    @ColumnInfo(name = "dialect")
    val dialect: String,
    @ColumnInfo(name = "source_language")
    val sourceLanguage: String,
    @ColumnInfo(name = "translation_language")
    val translationLanguage: String,
    @ColumnInfo(name = "imported_at_epoch_ms")
    val importedAtEpochMs: Long
)
