package com.example

import com.example.speech.RecognitionSessionGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognitionSessionGuardTest {
    @Test
    fun `old session callbacks are rejected after next session starts`() {
        val guard = RecognitionSessionGuard()
        val oldSession = guard.begin()
        val newSession = guard.begin()

        assertFalse(guard.isCurrent(oldSession))
        assertTrue(guard.isCurrent(newSession))
    }

    @Test
    fun `callbacks are rejected after cancellation even before another session starts`() {
        val guard = RecognitionSessionGuard()
        val session = guard.begin()

        guard.invalidate()

        assertFalse(guard.isCurrent(session))
    }
}
