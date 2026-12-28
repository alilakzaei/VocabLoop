package com.vocabloop.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vocabloop.app.domain.model.Dialect
import com.vocabloop.app.domain.model.ThemeMode
import com.vocabloop.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vocabLoopDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vocabloop_settings"
)

class SettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<UserSettings> = context.vocabLoopDataStore.data.map { prefs ->
        UserSettings(
            dailyNewWordTarget = prefs[KEY_DAILY_TARGET] ?: 5,
            defaultLevel = prefs[KEY_DEFAULT_LEVEL] ?: "A1",
            preferredDialect = Dialect.fromCode(prefs[KEY_DIALECT] ?: Dialect.EN_US.code),
            reminderEnabled = prefs[KEY_REMINDER_ENABLED] ?: false,
            reminderHour = prefs[KEY_REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[KEY_REMINDER_MINUTE] ?: 0,
            themeMode = ThemeMode.fromName(prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name)
        )
    }

    suspend fun updateDailyTarget(target: Int) {
        context.vocabLoopDataStore.edit { it[KEY_DAILY_TARGET] = target.coerceIn(1, 30) }
    }

    suspend fun updatePreferredDialect(dialect: Dialect) {
        context.vocabLoopDataStore.edit { it[KEY_DIALECT] = dialect.code }
    }

    suspend fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.vocabLoopDataStore.edit {
            it[KEY_REMINDER_ENABLED] = enabled
            it[KEY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[KEY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.vocabLoopDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    companion object {
        private val KEY_DAILY_TARGET = intPreferencesKey("daily_new_word_target")
        private val KEY_DEFAULT_LEVEL = stringPreferencesKey("default_level")
        private val KEY_DIALECT = stringPreferencesKey("preferred_dialect")
        private val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        private val KEY_REMINDER_HOUR = intPreferencesKey("reminder_hour")
        private val KEY_REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
