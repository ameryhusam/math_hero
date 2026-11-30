package com.example.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    data class Listening(val partialText: String = "", val parsedNumber: Int? = null) : VoiceUiState
    data class Recognized(val number: Int, val rawText: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
    data class Unavailable(val message: String) : VoiceUiState
}

class VoiceAnswerManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private val sessionGuard = RecognitionSessionGuard()
    private var activeSessionId = 0L
    private var currentExpectedAnswers: Set<Int> = emptySet()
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
            mainHandler.removeCallbacksAndMessages(null)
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
        startListening(
            expectedAnswers = setOfNotNull(expectedAnswer),
            continuous = continuous,
            onMatch = onMatch,
        )
    }

    fun startListening(
        expectedAnswers: Set<Int>,
        continuous: Boolean = false,
        onMatch: (Int, String) -> Unit,
    ) {
        if (!isAvailable()) {
            _voiceState.value = VoiceUiState.Unavailable(
                "خدمة التعرف الصوتي غير متوفرة على هذا الجهاز."
            )
            return
        }

        mainHandler.removeCallbacksAndMessages(null)
        currentExpectedAnswers = expectedAnswers
        onNumberMatched = onMatch
        continuousMode = continuous
        activeSessionId = sessionGuard.begin()
        resetRecognizer()
        launchSpeechRecognizerIntent(activeSessionId)
    }

    fun updateExpectedAnswer(expectedAnswer: Int?) {
        currentExpectedAnswers = setOfNotNull(expectedAnswer)
    }

    fun updateExpectedAnswers(expectedAnswers: Set<Int>) {
        currentExpectedAnswers = expectedAnswers
    }

    private fun scheduleRestart(delayMs: Long, destroyRecognizer: Boolean) {
        if (!continuousMode) return
        mainHandler.removeCallbacksAndMessages(null)
        val nextSessionId = sessionGuard.begin()
        activeSessionId = nextSessionId
        if (destroyRecognizer) {
            resetRecognizer()
        } else {
            runCatching { recognizer?.cancel() }
        }
        mainHandler.postDelayed({
            if (continuousMode && sessionGuard.isCurrent(nextSessionId)) {
                launchSpeechRecognizerIntent(nextSessionId)
            }
        }, delayMs)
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
                // Ultra-fast silence thresholds so spoken answers trigger immediately.
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 260L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 160L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 120L)
            }
            if (_voiceState.value !is VoiceUiState.Recognized && _voiceState.value !is VoiceUiState.Error) {
                _voiceState.value = VoiceUiState.Listening()
            }
            recognizer?.startListening(intent)
        }.onFailure {
            _voiceState.value = VoiceUiState.Error("تعذّر بدء الميكروفون، جارٍ إعادة المحاولة…")
            if (continuousMode) {
                scheduleRestart(delayMs = 300L, destroyRecognizer = true)
            }
        }
    }

    fun stopListening() {
        continuousMode = false
        mainHandler.removeCallbacksAndMessages(null)
        sessionGuard.invalidate()
        runCatching { recognizer?.stopListening() }
        resetRecognizer()
        _voiceState.value = VoiceUiState.Idle
    }

    fun cancel() {
        continuousMode = false
        mainHandler.removeCallbacksAndMessages(null)
        sessionGuard.invalidate()
        resetRecognizer()
        _voiceState.value = VoiceUiState.Idle
    }

    fun destroy() {
        continuousMode = false
        mainHandler.removeCallbacksAndMessages(null)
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
        if (recognizer != null) {
            recognizer?.setRecognitionListener(createListener(sessionId))
            return
        }
        recognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(createListener(sessionId))
        }
    }

    private fun createListener(sessionId: Long): RecognitionListener = object : RecognitionListener {
        private fun isActive(): Boolean = sessionGuard.isCurrent(sessionId)

        override fun onReadyForSpeech(params: Bundle?) {
            if (!isActive()) return
            if (_voiceState.value !is VoiceUiState.Listening) {
                _voiceState.value = VoiceUiState.Listening()
            }
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            if (!isActive()) return
            if (utteranceConsumed) {
                if (continuousMode) {
                    scheduleRestart(delayMs = 50L, destroyRecognizer = false)
                }
                return
            }

            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                continuousMode = false
                _voiceState.value = VoiceUiState.Error("يرجى السماح بإذن الميكروفون.")
                return
            }

            val isSilenceOrNoMatch = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
            val needsDestroy = error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ||
                error == SpeechRecognizer.ERROR_CLIENT ||
                error == SpeechRecognizer.ERROR_AUDIO
            val isNetworkError = error == SpeechRecognizer.ERROR_NETWORK ||
                error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT ||
                error == SpeechRecognizer.ERROR_SERVER

            if (continuousMode && isSilenceOrNoMatch) {
                _voiceState.value = VoiceUiState.Listening()
                scheduleRestart(delayMs = 45L, destroyRecognizer = false)
                return
            }

            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "لم نسمع رقماً واضحاً، انطق الناتج مجدداً."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "انطق الناتج الآن…"
                SpeechRecognizer.ERROR_AUDIO -> "تعذّر الوصول للصوت، جارٍ إعادة التشغيل…"
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                SpeechRecognizer.ERROR_SERVER ->
                    "تعذّر الاتصال بخدمة التعرف الصوتي (${_language.value.label})، جارٍ إعادة المحاولة…"
                else -> "جاري إعادة تنشيط الميكروفون…"
            }
            _voiceState.value = VoiceUiState.Error(message)

            if (continuousMode) {
                val retryDelay = when {
                    isNetworkError -> 650L
                    needsDestroy -> 160L
                    else -> 80L
                }
                scheduleRestart(delayMs = retryDelay, destroyRecognizer = needsDestroy)
            }
        }

        override fun onResults(results: Bundle?) {
            if (!isActive()) return
            val matches = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.toList()
                .orEmpty()
            val raw = matches.firstOrNull().orEmpty()
            if (!utteranceConsumed) {
                val parsed = SpokenNumberParser.extractBestMatch(matches, currentExpectedAnswers)
                if (parsed != null) {
                    utteranceConsumed = true
                    _voiceState.value = VoiceUiState.Recognized(parsed, raw)
                    onNumberMatched?.invoke(parsed, raw)
                } else if (!continuousMode || raw.isNotBlank()) {
                    _voiceState.value = VoiceUiState.Error(
                        if (raw.isNotBlank()) "سمعت «$raw» — انطق رقماً واضحاً" else "لم أفهم الرقم، حاول مجدداً"
                    )
                }
            }
            if (continuousMode) {
                scheduleRestart(delayMs = 45L, destroyRecognizer = false)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!isActive() || utteranceConsumed) return
            val matches = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.toList()
                .orEmpty()
            val raw = matches.firstOrNull().orEmpty()
            val parsed = SpokenNumberParser.extractBestMatch(matches, currentExpectedAnswers)
            _voiceState.value = VoiceUiState.Listening(partialText = raw, parsedNumber = parsed)

            // Instant fast-path: pop immediately as soon as an expected answer is recognized,
            // guarded against compound-number prefixes (e.g. "4" before "24") when both exist.
            if (parsed != null &&
                parsed in currentExpectedAnswers &&
                !SpokenNumberParser.isAmbiguousPartialPrefix(parsed, currentExpectedAnswers)
            ) {
                utteranceConsumed = true
                _voiceState.value = VoiceUiState.Recognized(parsed, raw)
                onNumberMatched?.invoke(parsed, raw)
                if (continuousMode) {
                    scheduleRestart(delayMs = 55L, destroyRecognizer = false)
                }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
