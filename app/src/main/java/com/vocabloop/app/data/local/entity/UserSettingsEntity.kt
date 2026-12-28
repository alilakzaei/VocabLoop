package com.vocabloop.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int = 1,
    @ColumnInfo(name = "daily_new_word_target")
    val dailyNewWordTarget: Int = 5,
    @ColumnInfo(name = "default_level")
    val defaultLevel: String = "A1",
    @ColumnInfo(name = "preferred_dialect")
    val preferredDialect: String = "en-US",
    @ColumnInfo(name = "reminder_enabled")
    val reminderEnabled: Boolean = false,
    @ColumnInfo(name = "reminder_hour")
    val reminderHour: Int = 20,
    @ColumnInfo(name = "reminder_minute")
    val reminderMinute: Int = 0,
    @ColumnInfo(name = "theme_mode")
    val themeMode: String = "SYSTEM",
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long = 0L
)
