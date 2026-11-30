package com.example.speech

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognitionSessionGuardTest {

    @Test
    fun `starting a new session invalidates callbacks from the previous session`() {
        val guard = RecognitionSessionGuard()

        val firstSession = guard.begin()
        assertTrue(guard.isCurrent(firstSession))

        val secondSession = guard.begin()

        assertFalse(guard.isCurrent(firstSession))
        assertTrue(guard.isCurrent(secondSession))
    }

    @Test
    fun `cancelling a session invalidates its queued callbacks`() {
        val guard = RecognitionSessionGuard()
        val session = guard.begin()

        guard.invalidate()

        assertFalse(guard.isCurrent(session))
    }
}
