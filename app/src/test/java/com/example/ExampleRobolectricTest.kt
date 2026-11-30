package com.example

import android.content.SharedPreferences
import com.example.data.PythagorasRepository
import com.example.domain.AppUserMode
import com.example.domain.GameMode
import com.example.domain.DelayedFactReview
import com.example.domain.SessionAttempt
import com.example.domain.SessionResult
import com.example.domain.SpeedTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM tests using an in-memory SharedPreferences fake (works completely offline without
 * requiring Robolectric Maven artifact downloads).
 */
class PythagorasRepositoryTest {

    @Test
    fun `results and student name persist across repository instances`() {
        val backingMap = mutableMapOf<String, Any?>()
        val prefs1 = InMemorySharedPreferences(backingMap)
        val repo1 = PythagorasRepository(prefs1)
        repo1.saveStudentName("سارة أحمد")

        val result = SessionResult(
            id = "res-1",
            studentName = "سارة أحمد",
            mode = GameMode.STAGE_1,
            correctCount = 9,
            wrongCount = 1,
            targetQuestions = 10,
            answeredCount = 10,
            accuracyPercent = 90,
            avgTimeSec = 2.1f,
            fastestTimeSec = 1.2f,
            slowestTimeSec = 4.6f,
            xpEarned = 180,
            passed = true,
            timestampMs = 1_700_000_000_000L,
        )
        val attempts = listOf(
            SessionAttempt(
                a = 7,
                b = 8,
                userAnswer = 56,
                isCorrect = true,
                responseTimeMs = 4600L,
                speedTier = SpeedTier.DELAYED,
            ),
        )
        repo1.recordSession(result = result, attempts = attempts, sessionMaxStreak = 9)

        // Simulate app restart reading from the same persisted map
        val repo2 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals("سارة أحمد", repo2.getStudentName())
        assertEquals(1, repo2.getSessionResults().size)
        assertEquals(90, repo2.getSessionResults().first().accuracyPercent)
        assertTrue(GameMode.STAGE_1 in repo2.getPassedStages())
        assertEquals(4600L, repo2.getFactStats()["7x8"]?.avgTimeMs)
        assertFalse(repo2.getSessionResults().first().studentName.isBlank())
    }

    @Test
    fun `custom stage counts, timers, and training flags persist and affect targetOverride`() {
        val backingMap = mutableMapOf<String, Any?>()
        val repo1 = PythagorasRepository(InMemorySharedPreferences(backingMap))

        repo1.saveStageQuestionCount(1, 15)
        repo1.saveStageDurationSeconds(1, 45)
        repo1.saveExcludeTableOneInTraining(false)
        repo1.saveTenPerPageEnabled(false)

        val repo2 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals(15, repo2.getStageQuestionCount(1))
        assertEquals(45, repo2.getStageDurationSeconds(1))
        assertEquals(15, repo2.resolveTargetQuestions(GameMode.STAGE_1))
        assertEquals(45, repo2.resolveDurationSeconds(GameMode.STAGE_1))
        assertFalse(repo2.getExcludeTableOneInTraining())
        assertFalse(repo2.getTenPerPageEnabled())

        // 14/15 = 93% >= 90% passes; 13/15 = 86% < 90% fails
        assertTrue(
            PythagorasRepository.evaluateQualification(
                mode = GameMode.STAGE_1,
                correctCount = 14,
                answeredCount = 15,
                passThresholdPercent = 90,
                targetOverride = 15,
            )
        )
        assertFalse(
            PythagorasRepository.evaluateQualification(
                mode = GameMode.STAGE_1,
                correctCount = 13,
                answeredCount = 15,
                passThresholdPercent = 90,
                targetOverride = 15,
            )
        )
    }

    @Test
    fun `repository preserves firstTimeMs baseline and aggregates multi-day progress`() {
        val backingMap = mutableMapOf<String, Any?>()
        val repo1 = PythagorasRepository(InMemorySharedPreferences(backingMap))

        val day1Result = SessionResult(
            id = "d1",
            studentName = "عمر",
            mode = GameMode.ADAPTIVE_TRAINING,
            correctCount = 1,
            wrongCount = 0,
            targetQuestions = null,
            answeredCount = 1,
            accuracyPercent = 100,
            avgTimeSec = 5.0f,
            fastestTimeSec = 5.0f,
            slowestTimeSec = 5.0f,
            xpEarned = 20,
            passed = true,
            timestampMs = 1_700_000_000_000L,
        )
        repo1.recordSession(
            result = day1Result,
            attempts = listOf(SessionAttempt(7, 8, 56, true, responseTimeMs = 5000L, speedTier = SpeedTier.DELAYED)),
            sessionMaxStreak = 1,
            dateKey = "2026-02-01",
        )

        val day2Result = day1Result.copy(id = "d2", avgTimeSec = 2.0f, xpEarned = 35, timestampMs = 1_700_086_400_000L)
        repo1.recordSession(
            result = day2Result,
            attempts = listOf(SessionAttempt(7, 8, 56, true, responseTimeMs = 2000L, speedTier = SpeedTier.FAST)),
            sessionMaxStreak = 2,
            dateKey = "2026-02-02",
        )

        val repo2 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        val stat78 = repo2.getFactStats()["7x8"]!!
        assertEquals(5000L, stat78.firstTimeMs)
        assertEquals(2000L, stat78.lastTimeMs)
        assertEquals(60, stat78.speedImprovementPercent)

        val daily = repo2.getDailyProgress()
        assertEquals(2, daily.size)
        assertEquals("2026-02-02", daily[0].dateKey)
        assertEquals("2026-02-01", daily[1].dateKey)
        assertEquals(1, daily[0].questionsAnswered)
        assertEquals(5, daily[0].dailyGoalProgressPercent)
    }

    @Test
    fun `user mode defaults to student and persists teacher mode across restarts`() {
        val backingMap = mutableMapOf<String, Any?>()
        val repo1 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals(AppUserMode.STUDENT, repo1.getUserMode())

        repo1.saveUserMode(AppUserMode.TEACHER)
        val repo2 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals(AppUserMode.TEACHER, repo2.getUserMode())

        assertEquals(AppUserMode.STUDENT, AppUserMode.fromId("unknown"))
        assertEquals(AppUserMode.TEACHER, AppUserMode.fromId("TEACHER"))
    }

    @Test
    fun `session results keep newest session first for immediate result display`() {
        val backingMap = mutableMapOf<String, Any?>()
        val repo1 = PythagorasRepository(InMemorySharedPreferences(backingMap))

        val older = SessionResult(
            id = "old",
            studentName = "خالد",
            mode = GameMode.ORAL_STAGE_1,
            correctCount = 8,
            wrongCount = 2,
            targetQuestions = 10,
            answeredCount = 10,
            accuracyPercent = 80,
            avgTimeSec = 2.4f,
            fastestTimeSec = 1.4f,
            slowestTimeSec = 4.2f,
            xpEarned = 110,
            passed = false,
            timestampMs = 1_700_000_000_000L,
        )
        val newer = older.copy(id = "new", accuracyPercent = 100, passed = true, timestampMs = 1_700_000_060_000L)

        repo1.recordSession(older, emptyList(), sessionMaxStreak = 4)
        repo1.recordSession(newer, emptyList(), sessionMaxStreak = 10)

        val repo2 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals("new", repo2.getSessionResults().firstOrNull()?.id)
        assertEquals(2, repo2.getSessionResults().size)
    }

    @Test
    fun `oral challenge elapsed duration and delayed facts survive repository restart`() {
        val backingMap = mutableMapOf<String, Any?>()
        val repo1 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        val result = SessionResult(
            id = "oral-duration",
            studentName = "طالب",
            mode = GameMode.ORAL_CHALLENGE,
            correctCount = 56,
            wrongCount = 6,
            targetQuestions = 60,
            answeredCount = 62,
            accuracyPercent = 90,
            avgTimeSec = 0.95f,
            fastestTimeSec = 0.4f,
            slowestTimeSec = 2.2f,
            xpEarned = 120,
            passed = true,
            timestampMs = 1_700_000_000_000L,
            delayedFacts = listOf(DelayedFactReview(7, 8, 2.2f, true)),
            elapsedTimeSec = 60f,
        )

        repo1.recordSession(result, emptyList(), sessionMaxStreak = 8)
        val restored = PythagorasRepository(InMemorySharedPreferences(backingMap))
            .getSessionResults()
            .single()

        assertEquals(62, restored.answeredCount)
        assertEquals(90, restored.accuracyPercent)
        assertEquals(60f, restored.elapsedTimeSec ?: -1f, 0.001f)
        assertEquals(1, restored.delayedFacts.size)
        assertEquals("7x8", "${restored.delayedFacts.single().a}x${restored.delayedFacts.single().b}")
    }

    @Test
    fun `legacy session result without elapsed duration remains readable`() {
        val backingMap = mutableMapOf<String, Any?>()
        val legacyRecord = listOf(
            "legacy-oral",
            "طالب",
            GameMode.ORAL_CHALLENGE.id,
            "54",
            "6",
            "60",
            "60",
            "90",
            "1.0",
            "0.5",
            "2.0",
            "60",
            "true",
            "1700000000000",
            "7,8,2.2,true",
        ).joinToString("\u001F")
        backingMap["session_results_v2"] = legacyRecord

        val restored = PythagorasRepository(InMemorySharedPreferences(backingMap))
            .getSessionResults()
            .single()

        assertEquals("legacy-oral", restored.id)
        assertEquals(60, restored.answeredCount)
        assertEquals(1, restored.delayedFacts.size)
        assertNull(restored.elapsedTimeSec)
    }

    @Test
    fun `oral challenge qualification uses minimum volume and total answer accuracy`() {
        assertFalse(
            PythagorasRepository.evaluateQualification(
                GameMode.ORAL_CHALLENGE, 53, 53, 90
            )
        )
        assertFalse(
            PythagorasRepository.evaluateQualification(
                GameMode.ORAL_CHALLENGE, 48, 54, 90
            )
        )
        assertTrue(
            PythagorasRepository.evaluateQualification(
                GameMode.ORAL_CHALLENGE, 49, 54, 90
            )
        )
        assertTrue(
            PythagorasRepository.evaluateQualification(
                GameMode.ORAL_CHALLENGE, 56, 62, 90
            )
        )
        assertFalse(
            PythagorasRepository.evaluateQualification(
                GameMode.ORAL_CHALLENGE, 55, 62, 90
            )
        )
    }

    @Test
    fun `student evaluation history and daily records are never truncated or deleted`() {
        val backingMap = mutableMapOf<String, Any?>()
        val repo = PythagorasRepository(InMemorySharedPreferences(backingMap))

        for (i in 1..60) {
            val day = String.format(java.util.Locale.US, "2026-03-%02d", ((i - 1) % 35) + 1)
            val res = SessionResult(
                id = "sess-$i",
                studentName = "نورة",
                mode = GameMode.STAGE_1,
                correctCount = 10,
                wrongCount = 0,
                targetQuestions = 10,
                answeredCount = 10,
                accuracyPercent = 100,
                avgTimeSec = 1.8f,
                fastestTimeSec = 1.1f,
                slowestTimeSec = 2.4f,
                xpEarned = 200,
                passed = true,
                timestampMs = 1_700_000_000_000L + i * 1000L,
            )
            repo.recordSession(res, emptyList(), sessionMaxStreak = 10, dateKey = day)
        }

        val reloaded = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals(60, reloaded.getSessionResults().size)
        assertEquals(35, reloaded.getDailyProgress().size)
    }

    @Test
    fun `balloon max count defaults to 3, persists across restarts, and clamps to 1 to 5`() {
        val backingMap = mutableMapOf<String, Any?>()
        val repo1 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals(PythagorasRepository.DEFAULT_BALLOON_MAX_COUNT, repo1.getBalloonMaxCount())

        repo1.saveBalloonMaxCount(5)
        val repo2 = PythagorasRepository(InMemorySharedPreferences(backingMap))
        assertEquals(5, repo2.getBalloonMaxCount())

        repo2.saveBalloonMaxCount(0)
        assertEquals(PythagorasRepository.MIN_BALLOON_MAX_COUNT, repo2.getBalloonMaxCount())

        repo2.saveBalloonMaxCount(12)
        assertEquals(PythagorasRepository.MAX_BALLOON_MAX_COUNT, repo2.getBalloonMaxCount())
    }
}

class InMemorySharedPreferences(
    private val data: MutableMap<String, Any?> = mutableMapOf(),
) : SharedPreferences {
    override fun getAll(): MutableMap<String, *> = data.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = (data[key] as? String) ?: defValue
    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (data[key] as? Set<String>)?.toMutableSet() ?: defValues
    override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = (data[key] as? Boolean) ?: defValue
    override fun contains(key: String?): Boolean = data.containsKey(key)
    override fun edit(): SharedPreferences.Editor = EditorImpl()
    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

    private inner class EditorImpl : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private val removals = mutableSetOf<String>()
        private var clearAll = false

        override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values?.toSet() }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) removals.add(key) }
        override fun clear() = apply { clearAll = true }
        override fun commit(): Boolean {
            apply()
            return true
        }
        override fun apply() {
            if (clearAll) data.clear()
            removals.forEach { data.remove(it) }
            data.putAll(pending)
        }
    }
}
