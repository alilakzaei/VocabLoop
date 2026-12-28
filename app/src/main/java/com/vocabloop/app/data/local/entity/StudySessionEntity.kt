package com.vocabloop.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "study_sessions",
    indices = [
        Index(value = ["started_at_epoch_ms"]),
        Index(value = ["session_type"])
    ]
)
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "session_type")
    val sessionType: String, // "LEARN", "REVIEW", "QUIZ"
    @ColumnInfo(name = "started_at_epoch_ms")
    val startedAtEpochMs: Long,
    @ColumnInfo(name = "ended_at_epoch_ms")
    val endedAtEpochMs: Long? = null,
    @ColumnInfo(name = "items_completed")
    val itemsCompleted: Int = 0,
    @ColumnInfo(name = "correct_count")
    val correctCount: Int = 0
)
