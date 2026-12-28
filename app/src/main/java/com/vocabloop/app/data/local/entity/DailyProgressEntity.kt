package com.vocabloop.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_progress")
data class DailyProgressEntity(
    @PrimaryKey
    @ColumnInfo(name = "date_iso")
    val dateIso: String, // YYYY-MM-DD
    @ColumnInfo(name = "new_words_learned")
    val newWordsLearned: Int = 0,
    @ColumnInfo(name = "reviews_completed")
    val reviewsCompleted: Int = 0,
    @ColumnInfo(name = "quizzes_completed")
    val quizzesCompleted: Int = 0,
    @ColumnInfo(name = "correct_answers")
    val correctAnswers: Int = 0,
    @ColumnInfo(name = "total_answers")
    val totalAnswers: Int = 0,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long = 0L
)
