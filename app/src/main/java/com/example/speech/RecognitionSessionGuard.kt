package com.example.speech

/**
 * Rejects callbacks belonging to an invalidated recognition session.
 * A new token is issued for every start/restart; cancel/stop invalidates
 * all callbacks already queued by Android SpeechRecognizer.
 */
internal class RecognitionSessionGuard {
    private var generation: Long = 0L

    fun begin(): Long = ++generation

    fun invalidate() {
        generation++
    }

    fun isCurrent(sessionId: Long): Boolean = sessionId == generation
}
