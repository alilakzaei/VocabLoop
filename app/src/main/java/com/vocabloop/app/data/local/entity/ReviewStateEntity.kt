package com.vocabloop.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "review_states",
    foreignKeys = [
        ForeignKey(
            entity = VocabularyEntity::class,
            parentColumns = ["id"],
            childColumns = ["vocabulary_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["vocabulary_id", "direction"], unique = true),
        Index(value = ["due_at_epoch_ms"]),
        Index(value = ["state"]),
        Index(value = ["lapses"])
    ]
)
data class ReviewStateEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "vocabulary_id")
    val vocabularyId: String,
    @ColumnInfo(name = "direction")
    val direction: String,
    @ColumnInfo(name = "stability")
    val stability: Double = 0.0,
    @ColumnInfo(name = "difficulty")
    val difficulty: Double = 5.0,
    @ColumnInfo(name = "elapsed_days")
    val elapsedDays: Double = 0.0,
    @ColumnInfo(name = "scheduled_days")
    val scheduledDays: Double = 0.0,
    @ColumnInfo(name = "reps")
    val reps: Int = 0,
    @ColumnInfo(name = "lapses")
    val lapses: Int = 0,
    @ColumnInfo(name = "state")
    val state: String = "NEW",
    @ColumnInfo(name = "due_at_epoch_ms")
    val dueAtEpochMs: Long,
    @ColumnInfo(name = "last_review_epoch_ms")
    val lastReviewEpochMs: Long? = null
)
