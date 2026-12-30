package com.example.reader

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class TtsReadAloudController(
    context: Context,
    private val onUtteranceComplete: () -> Unit
) {
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRate = 1.0f
    private var targetLanguage: SupportedLanguage = SupportedLanguage.ENGLISH

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                applyLocale(targetLanguage)
                tts?.setSpeechRate(speechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        onUtteranceComplete()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
                _isReady.value = true
            }
        }
    }

    private fun applyLocale(language: SupportedLanguage) {
        val engine = tts ?: return
        runCatching {
            val preferred = language.toLocale()
            val availability = engine.isLanguageAvailable(preferred)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = preferred
            } else {
                engine.language = Locale.getDefault()
            }
        }
    }

    fun setLanguage(language: SupportedLanguage) {
        if (targetLanguage == language) return
        targetLanguage = language
        if (_isReady.value) {
            applyLocale(language)
        }
    }

    fun setRate(rate: Float) {
        speechRate = rate.coerceIn(0.6f, 2.0f)
        tts?.setSpeechRate(speechRate)
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isBlank() || !_isReady.value) return
        val id = UUID.randomUUID().toString()
        tts?.setSpeechRate(speechRate)
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
        _isSpeaking.value = true
    }

    fun stop() {
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        _isSpeaking.value = false
        _isReady.value = false
    }
}
