package com.vocabloop.app.data.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import com.vocabloop.app.domain.model.Dialect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class PronunciationManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false
    private var currentDialect: Dialect = Dialect.EN_US

    private val _isAvailable = MutableStateFlow(false)
    val isAvailable: StateFlow<Boolean> = _isAvailable.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            applyDialect(currentDialect)
            _isAvailable.value = true
        } else {
            isInitialized = false
            _isAvailable.value = false
        }
    }

    fun setDialect(dialect: Dialect) {
        currentDialect = dialect
        if (isInitialized) {
            applyDialect(dialect)
        }
    }

    private fun applyDialect(dialect: Dialect) {
        val locale = when (dialect) {
            Dialect.EN_US -> Locale.US
            Dialect.EN_GB -> Locale.UK
        }
        val result = tts?.setLanguage(locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.setLanguage(Locale.ENGLISH)
        }
        tts?.setSpeechRate(0.92f)
    }

    fun speak(text: String, dialectOverride: Dialect? = null) {
        if (!isInitialized || text.isBlank()) return
        if (dialectOverride != null && dialectOverride != currentDialect) {
            applyDialect(dialectOverride)
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "vocabloop_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
        _isAvailable.value = false
    }
}
