package com.example.core

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

private const val TAG = "NovaVoiceAssistant"

class NovaVoiceAssistant(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    private var pendingText: String? = null
    private var pendingArabic: Boolean = false
    private var pendingId: String? = null

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    _isReady.value = true
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                            _speakingId.value = utteranceId
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            _speakingId.value = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _speakingId.value = null
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            _speakingId.value = null
                        }
                    })
                    val queued = pendingText
                    if (!queued.isNullOrBlank()) {
                        val queuedAr = pendingArabic
                        val queuedId = pendingId
                        pendingText = null
                        pendingId = null
                        speak(queued, queuedAr, queuedId)
                    }
                } else {
                    Log.w(TAG, "TextToSpeech initialization failed with status: $status")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to initialize TextToSpeech", e)
        }
    }

    fun speak(rawText: String, isArabic: Boolean, utteranceId: String? = null) {
        val clean = sanitizeForSpeech(rawText)
        if (clean.isBlank()) return

        if (!_isReady.value || tts == null) {
            pendingText = clean
            pendingArabic = isArabic
            pendingId = utteranceId
            return
        }

        try {
            val engine = tts ?: return
            val targetLocale = if (isArabic) Locale.forLanguageTag("ar") else Locale.US
            val langResult = engine.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                if (isArabic) {
                    engine.setLanguage(Locale.forLanguageTag("ar-SA"))
                } else {
                    engine.setLanguage(Locale.getDefault())
                }
            }
            engine.setSpeechRate(if (isArabic) 0.98f else 1.02f)
            engine.setPitch(1.03f)

            val id = utteranceId ?: "nova_${System.currentTimeMillis()}"
            _isSpeaking.value = true
            _speakingId.value = id
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, id)
        } catch (e: Exception) {
            Log.w(TAG, "TextToSpeech speak failed", e)
            _isSpeaking.value = false
            _speakingId.value = null
        }
    }

    fun stop() {
        pendingText = null
        pendingId = null
        try {
            tts?.stop()
        } catch (_: Exception) {
        } finally {
            _isSpeaking.value = false
            _speakingId.value = null
        }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            _isReady.value = false
        }
    }

    private fun sanitizeForSpeech(text: String): String {
        return text
            .replace(Regex("[*#`~_]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1500)
    }
}
