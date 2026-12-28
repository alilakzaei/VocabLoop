package com.vocabloop.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "review_history",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyEntity::class,
            parentColumns = ["id"],
            childColumns = ["vocabulary_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vocabulary_id"]),
        Index(value = ["reviewed_at_epoch_ms"]),
        Index(value = ["source"])
    ]
)
data class ReviewHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "vocabulary_id")
    val vocabularyId: String,
    @ColumnInfo(name = "direction")
    val direction: String,
    @ColumnInfo(name = "rating")
    val rating: Int,
    @ColumnInfo(name = "is_correct")
    val isCorrect: Boolean,
    @ColumnInfo(name = "stability_after")
    val stabilityAfter: Double,
    @ColumnInfo(name = "difficulty_after")
    val difficultyAfter: Double,
    @ColumnInfo(name = "scheduled_days_after")
    val scheduledDaysAfter: Double,
    @ColumnInfo(name = "source")
    val source: String, // "FSRS_REVIEW" or "QUIZ"
    @ColumnInfo(name = "reviewed_at_epoch_ms")
    val reviewedAtEpochMs: Long
)
