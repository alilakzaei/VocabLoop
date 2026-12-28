package com.vocabloop.app.data.repository

import android.content.Context
import com.vocabloop.app.data.backup.BackupManager
import com.vocabloop.app.data.local.VocabLoopDatabase
import com.vocabloop.app.data.local.entity.UserSettingsEntity
import com.vocabloop.app.data.preferences.SettingsDataStore
import com.vocabloop.app.data.tts.PronunciationManager
import com.vocabloop.app.domain.model.Dialect
import com.vocabloop.app.domain.model.ThemeMode
import com.vocabloop.app.domain.model.UserSettings
import com.vocabloop.app.worker.DailyReminderWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SettingsRepository(
    private val context: Context,
    private val dataStore: SettingsDataStore,
    private val database: VocabLoopDatabase,
    private val pronunciationManager: PronunciationManager,
    private val backupManager: BackupManager
) {
    val settingsFlow: Flow<UserSettings> = dataStore.settingsFlow

    suspend fun updateDailyTarget(target: Int) {
        dataStore.updateDailyTarget(target)
        syncToRoom()
    }

    suspend fun updateDialect(dialect: Dialect) {
        dataStore.updatePreferredDialect(dialect)
        pronunciationManager.setDialect(dialect)
        syncToRoom()
    }

    suspend fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        dataStore.updateReminder(enabled, hour, minute)
        if (enabled) {
            DailyReminderWorker.scheduleDailyReminder(context, hour, minute)
        } else {
            DailyReminderWorker.cancelDailyReminder(context)
        }
        syncToRoom()
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        dataStore.updateThemeMode(mode)
        syncToRoom()
    }

    suspend fun exportBackupJson(): String = backupManager.exportBackupJson()

    private suspend fun syncToRoom() {
        val current = dataStore.settingsFlow.first()
        database.progressDao().upsertUserSettings(
            UserSettingsEntity(
                id = 1,
                dailyNewWordTarget = current.dailyNewWordTarget,
                defaultLevel = current.defaultLevel,
                preferredDialect = current.preferredDialect.code,
                reminderEnabled = current.reminderEnabled,
                reminderHour = current.reminderHour,
                reminderMinute = current.reminderMinute,
                themeMode = current.themeMode.name,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }
}
