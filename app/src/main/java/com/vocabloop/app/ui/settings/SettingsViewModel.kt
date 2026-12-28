package com.vocabloop.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vocabloop.app.data.repository.ReviewRepository
import com.vocabloop.app.data.repository.SettingsRepository
import com.vocabloop.app.domain.model.Dialect
import com.vocabloop.app.domain.model.ThemeMode
import com.vocabloop.app.domain.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val reviewRepository: ReviewRepository
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserSettings()
        )

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun updateDailyTarget(target: Int) {
        viewModelScope.launch {
            settingsRepository.updateDailyTarget(target)
        }
    }

    fun updateDialect(dialect: Dialect) {
        viewModelScope.launch {
            settingsRepository.updateDialect(dialect)
        }
    }

    fun updateReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.updateReminder(enabled, hour, minute)
            _statusMessage.value = if (enabled) {
                "یادآور روزانه برای ساعت %02d:%02d تنظیم شد.".format(hour, minute)
            } else {
                "یادآور روزانه غیرفعال شد."
            }
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateThemeMode(mode)
        }
    }

    fun generateBackupJson(onReady: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val json = settingsRepository.exportBackupJson()
                onReady(json)
                _statusMessage.value = "فایل پشتیبان آماده ذخیره شد."
            } catch (e: Exception) {
                _statusMessage.value = "خطا در تهیه پشتیبان: ${e.message ?: "خطای ناشناخته"}"
            }
        }
    }

    fun resetLearningProgress() {
        viewModelScope.launch {
            reviewRepository.resetAllLearningProgress()
            _statusMessage.value = "پیشرفت و تاریخچه مرورها با موفقیت بازنشانی شد. واژگان واردشده حفظ شده‌اند."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val reviewRepository: ReviewRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsRepository, reviewRepository) as T
        }
    }
}
