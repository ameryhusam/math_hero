package com.example.speech

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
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

    // Debug-only timing separates speech capture from recognition-provider latency.
    private val debugLogging =
        appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private var listenStartedAtMs = 0L
    private var speechStartedAtMs = 0L
    private var speechEndedAtMs = 0L
    private var firstPartialLogged = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var busyRetry: Runnable? = null
    private var busyRetryCount = 0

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
            cancelCurrentRecognition()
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
        busyRetryCount = 0
        activeSessionId = sessionGuard.begin()

        // Reuse the recognizer between questions. Invalidate the previous generation first,
        // so callbacks already queued by Android cannot submit an answer to the new question.
        cancelCurrentRecognition()
        launchSpeechRecognizerIntent(activeSessionId)
    }

    private fun launchSpeechRecognizerIntent(sessionId: Long = activeSessionId) {
        if (!sessionGuard.isCurrent(sessionId)) return
        runCatching {
            ensureRecognizer(sessionId)
            utteranceConsumed = false
            firstPartialLogged = false
            speechStartedAtMs = 0L
            speechEndedAtMs = 0L
            listenStartedAtMs = SystemClock.elapsedRealtime()

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, _language.value.bcp47)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                // Let the selected provider use its normal endpointer defaults. Android
                // recommends leaving the silence extras unchanged in ordinary recognition.
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, false)
            }
            _voiceState.value = VoiceUiState.Listening()
            recognizer?.startListening(intent)
        }.onFailure {
            logDebug("start_failed=${it.javaClass.simpleName}")
            _voiceState.value = VoiceUiState.Error("تعذّر بدء الميكروفون، حاول مجدداً.")
        }
    }

    fun updateExpectedAnswer(expectedAnswer: Int?) {
        currentExpectedAnswer = expectedAnswer
    }

    fun stopListening() {
        continuousMode = false
        sessionGuard.invalidate()
        cancelCurrentRecognition()
        _voiceState.value = VoiceUiState.Idle
    }

    fun cancel() {
        continuousMode = false
        sessionGuard.invalidate()
        cancelCurrentRecognition()
        _voiceState.value = VoiceUiState.Idle
    }

    fun destroy() {
        continuousMode = false
        sessionGuard.invalidate()
        cancelCurrentRecognition()
        runCatching { recognizer?.destroy() }
        recognizer = null
        _voiceState.value = VoiceUiState.Idle
    }

    private fun cancelCurrentRecognition() {
        busyRetry?.let(mainHandler::removeCallbacks)
        busyRetry = null
        runCatching { recognizer?.cancel() }
    }

    private fun ensureRecognizer(sessionId: Long) {
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        }

        // Callbacks for an unfinished command retain their old listener; the session guard
        // rejects those callbacks after a question/session transition.
        recognizer?.setRecognitionListener(object : RecognitionListener {
            private fun isActive(): Boolean = sessionGuard.isCurrent(sessionId)

            override fun onReadyForSpeech(params: Bundle?) {
                if (!isActive()) return
                busyRetryCount = 0
                _voiceState.value = VoiceUiState.Listening()
            }

            override fun onBeginningOfSpeech() {
                if (!isActive()) return
                speechStartedAtMs = SystemClock.elapsedRealtime()
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                if (!isActive()) return
                speechEndedAtMs = SystemClock.elapsedRealtime()
            }

            override fun onError(error: Int) {
                if (!isActive()) return
                logDebug("recognition_error=$error")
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
                        // A short bounded retry avoids a tight loop while the service releases
                        // its previous command after a cancellation/session transition.
                        cancelCurrentRecognition()
                        if (busyRetryCount < MAX_BUSY_RETRIES) {
                            busyRetryCount += 1
                            val retry = Runnable {
                                if (sessionGuard.isCurrent(sessionId) && continuousMode) {
                                    launchSpeechRecognizerIntent(sessionId)
                                }
                            }
                            busyRetry = retry
                            mainHandler.postDelayed(
                                retry,
                                BUSY_RETRY_DELAY_MS * busyRetryCount,
                            )
                        } else {
                            continuousMode = false
                            _voiceState.value = VoiceUiState.Error(
                                "خدمة التعرف الصوتي مشغولة. اضغط الميكروفون لإعادة المحاولة."
                            )
                        }
                    } else {
                        launchSpeechRecognizerIntent(sessionId)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                if (!isActive()) return
                val now = SystemClock.elapsedRealtime()
                val afterSpeechMs = if (speechEndedAtMs > 0L) now - speechEndedAtMs else -1L
                val captureMs = if (speechStartedAtMs > 0L && speechEndedAtMs >= speechStartedAtMs) {
                    speechEndedAtMs - speechStartedAtMs
                } else {
                    -1L
                }
                logDebug("final_result_ms=${now - listenStartedAtMs} speech_capture_ms=$captureMs provider_after_speech_ms=$afterSpeechMs")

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

                if (!firstPartialLogged && raw.isNotBlank()) {
                    firstPartialLogged = true
                    logDebug("first_partial_ms=${SystemClock.elapsedRealtime() - listenStartedAtMs}")
                }

                // Partial hypotheses are display-only. They can change as the student continues
                // speaking (for example, "خمسة" may become "خمسة وعشرون").
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
    }

    private fun logDebug(message: String) {
        if (debugLogging) Log.d(TAG, message)
    }

    private companion object {
        const val TAG = "VoiceAnswerManager"
        const val BUSY_RETRY_DELAY_MS = 180L
        const val MAX_BUSY_RETRIES = 3
    }
}
