package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.domain.SpokenNumberParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SpeechLanguage(val bcp47: String, val label: String) {
    ARABIC("ar-SA", "عربي"),
    ENGLISH("en-US", "EN"),
}

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data class Listening(val partialText: String = "") : VoiceUiState
    data class Recognized(val number: Int, val rawText: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
    data class Unavailable(val message: String) : VoiceUiState
}

class VoiceAnswerManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null
    private val sessionGuard = RecognitionSessionGuard()
    private var activeSessionId = 0L
    private var currentExpectedAnswer: Int? = null
    private var onNumberMatched: ((Int, String) -> Unit)? = null
    private var utteranceConsumed = false
    private var continuousMode = false

    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _language = MutableStateFlow(SpeechLanguage.ARABIC)
    val language: StateFlow<SpeechLanguage> = _language.asStateFlow()

    fun isAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun toggleLanguage() {
        _language.value = if (_language.value == SpeechLanguage.ARABIC) {
            SpeechLanguage.ENGLISH
        } else {
            SpeechLanguage.ARABIC
        }
        if (continuousMode) {
            activeSessionId = sessionGuard.begin()
            resetRecognizer()
            launchSpeechRecognizerIntent(activeSessionId)
        }
    }

    fun startListening(
        expectedAnswer: Int?,
        continuous: Boolean = false,
        onMatch: (Int, String) -> Unit,
    ) {
        if (!isAvailable()) {
            _voiceState.value = VoiceUiState.Unavailable(
                "خدمة التعرف الصوتي غير متوفرة على هذا الجهاز."
            )
            return
        }

        currentExpectedAnswer = expectedAnswer
        onNumberMatched = onMatch
        continuousMode = continuous
        activeSessionId = sessionGuard.begin()
        resetRecognizer()
        launchSpeechRecognizerIntent(activeSessionId)
    }

    private fun launchSpeechRecognizerIntent(sessionId: Long = activeSessionId) {
        if (!sessionGuard.isCurrent(sessionId)) return
        runCatching {
            ensureRecognizer(sessionId)
            utteranceConsumed = false
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, _language.value.bcp47)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                // Allow the recognition provider to use its online Arabic/English model
                // when an offline language pack is not installed.
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
                // Leave enough silence for compound Arabic number phrases (e.g. "ستة وخمسون").
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 800L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 600L)
            }
            _voiceState.value = VoiceUiState.Listening()
            recognizer?.startListening(intent)
        }.onFailure {
            _voiceState.value = VoiceUiState.Error("تعذّر بدء الميكروفون، حاول مجدداً.")
        }
    }

    fun updateExpectedAnswer(expectedAnswer: Int?) {
        currentExpectedAnswer = expectedAnswer
    }

    fun stopListening() {
        continuousMode = false
        sessionGuard.invalidate()
        runCatching { recognizer?.stopListening() }
        resetRecognizer()
        _voiceState.value = VoiceUiState.Idle
    }

    fun cancel() {
        continuousMode = false
        sessionGuard.invalidate()
        resetRecognizer()
        _voiceState.value = VoiceUiState.Idle
    }

    fun destroy() {
        continuousMode = false
        sessionGuard.invalidate()
        resetRecognizer()
        _voiceState.value = VoiceUiState.Idle
    }

    private fun resetRecognizer() {
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun ensureRecognizer(sessionId: Long) {
        if (recognizer != null) return
        recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                private fun isActive(): Boolean = sessionGuard.isCurrent(sessionId)
                override fun onReadyForSpeech(params: Bundle?) {
                    if (!isActive()) return
                    _voiceState.value = VoiceUiState.Listening()
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) = Unit

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    if (!isActive()) return
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "لم نسمع رقماً واضحاً، انطق الناتج مجدداً."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انطق الناتج الآن…"
                        SpeechRecognizer.ERROR_AUDIO -> "تعذّر الوصول للصوت."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يرجى السماح بإذن الميكروفون."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "تعذّر الاتصال بخدمة التعرف الصوتي. تحقق من الإنترنت أو تثبيت حزمة اللغة " + _language.value.label + "."
                        else -> "تعذّر التعرف على الصوت، جارٍ إعادة الاستماع…"
                    }
                    _voiceState.value = VoiceUiState.Error(message)
                    val isRecoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                        error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                    if (continuousMode && isRecoverable) {
                        if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                            runCatching { recognizer?.cancel() }
                        }
                        launchSpeechRecognizerIntent(sessionId)
                    }
                }

                override fun onResults(results: Bundle?) {
                    if (!isActive()) return
                    val matches = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.toList()
                        .orEmpty()
                    val parsed = SpokenNumberParser.extractBestMatch(matches, currentExpectedAnswer)
                    val raw = matches.firstOrNull().orEmpty()
                    if (!utteranceConsumed) {
                        if (parsed != null) {
                            utteranceConsumed = true
                            _voiceState.value = VoiceUiState.Recognized(parsed, raw)
                            onNumberMatched?.invoke(parsed, raw)
                        } else {
                            _voiceState.value = VoiceUiState.Error(
                                if (raw.isNotBlank()) "سمعت «$raw» — انطق رقماً واضحاً" else "لم أفهم الرقم، حاول مجدداً"
                            )
                        }
                    }
                    if (continuousMode) {
                        launchSpeechRecognizerIntent(sessionId)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!isActive()) return
                    val matches = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.toList()
                        .orEmpty()
                    val raw = matches.firstOrNull().orEmpty()
                    _voiceState.value = VoiceUiState.Listening(partialText = raw)

                    // Instant fast-path if partial transcript already matches expected answer unambiguously
                    val expected = currentExpectedAnswer
                    if (expected != null && !utteranceConsumed) {
                        val parsed = SpokenNumberParser.extractBestMatch(matches, expected)
                        if (parsed == expected) {
                            utteranceConsumed = true
                            _voiceState.value = VoiceUiState.Recognized(parsed, raw)
                            onNumberMatched?.invoke(parsed, raw)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
    }
}
