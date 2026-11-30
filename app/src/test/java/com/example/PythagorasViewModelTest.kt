package com.example

import android.app.Application
import com.example.data.PythagorasRepository
import com.example.domain.GameMode
import com.example.domain.canonicalFactKey
import kotlin.random.Random
import com.example.ui.PythagorasViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Ignore
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.junit.Test

@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class PythagorasViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): PythagorasViewModel {
        val repo = PythagorasRepository(InMemorySharedPreferences())
        return PythagorasViewModel(Application(), repo).apply {
            clockElapsedMs = { 1_000L }
            updateAutoSubmitEnabled(false)
        }
    }

    @Test
    fun `stage 1 completes after 10 answers and rejects late submissions`() {
        val vm = createViewModel()
        var fakeTimeMs = 10_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.startWrittenGame(GameMode.STAGE_1)
        assertEquals(10, vm.writtenState.value.targetQuestions)
        assertEquals(60, vm.writtenState.value.remainingSeconds)

        repeat(10) {
            fakeTimeMs += 1500L
            val expected = vm.writtenState.value.currentQuestion.answer
            expected.toString().forEach { ch -> vm.appendDigit(ch) }
            vm.submitWrittenAnswer(usedVoice = false)
        }

        val finishedState = vm.writtenState.value
        assertTrue(finishedState.isFinished)
        assertEquals(10, finishedState.correctCount)
        assertEquals(0, finishedState.wrongCount)
        assertTrue(finishedState.result?.passed == true)

        // Late submission after completion must be ignored
        vm.appendDigit('5')
        vm.submitWrittenAnswer(usedVoice = false)
        assertEquals(10, vm.writtenState.value.correctCount)
        assertEquals(10, vm.writtenState.value.attempts.size)
        vm.stopAllTimers()
    }

    @Test
    fun `stage 2 and stage 3 enforce 20 and 30 question limits in 60s`() {
        val vm = createViewModel()
        var fakeTimeMs = 1_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.startWrittenGame(GameMode.STAGE_2)
        assertEquals(20, vm.writtenState.value.targetQuestions)
        assertEquals(60, vm.writtenState.value.remainingSeconds)
        repeat(20) {
            fakeTimeMs += 1000L
            vm.submitVoiceAnswer(vm.writtenState.value.currentQuestion.answer)
        }
        assertTrue(vm.writtenState.value.isFinished)
        assertEquals(20, vm.writtenState.value.correctCount)

        vm.startWrittenGame(GameMode.STAGE_3)
        assertEquals(30, vm.writtenState.value.targetQuestions)
        assertEquals(60, vm.writtenState.value.remainingSeconds)
        repeat(30) {
            fakeTimeMs += 1000L
            vm.submitVoiceAnswer(vm.writtenState.value.currentQuestion.answer)
        }
        assertTrue(vm.writtenState.value.isFinished)
        assertEquals(30, vm.writtenState.value.correctCount)
        vm.stopAllTimers()
    }

    @Test
    fun `finishing stage 1 with blank answers does not grant qualification`() {
        val vm = createViewModel()
        vm.startWrittenGame(GameMode.STAGE_1)
        vm.finishWrittenGame()

        val result = vm.writtenState.value.result!!
        assertFalse(result.passed)
        assertEquals(0, result.accuracyPercent)
        vm.stopAllTimers()
    }

    @Test
    fun `oral challenge switches to random tables after 60 sequential facts and continues`() {
        val vm = createViewModel()
        var fakeTimeMs = 5_000L
        vm.clockElapsedMs = { fakeTimeMs }
        vm.oralQuestionDeck = com.example.domain.OralQuestionDeck(Random(2026))

        vm.prepareOralChallenge(startTable = 3)
        vm.startOralChallenge()

        // Opening phase: tables 3, 4, 5, 6, 7 in order (60 facts).
        assertEquals(3, vm.oralState.value.currentTable)
        assertEquals(1, vm.oralState.value.currentMultiplier)

        repeat(60) { index ->
            fakeTimeMs += 500L
            val expectedTable = 3 + (index / 12)
            val expectedMul = 1 + (index % 12)
            assertEquals(expectedTable, vm.oralState.value.currentTable)
            assertEquals(expectedMul, vm.oralState.value.currentMultiplier)
            vm.submitOralStudentAnswer(expectedTable * expectedMul, usedVoice = true)
        }

        assertFalse(vm.oralState.value.isFinished)
        assertTrue(vm.oralState.value.isBonusRound)
        assertEquals(60, vm.oralState.value.completedFacts)
        // Random phase draws valid facts across the complete 1..12 matrix.
        val firstRandom = vm.oralState.value.currentTable to vm.oralState.value.currentMultiplier
        assertTrue(firstRandom.first in 1..12)
        assertTrue(firstRandom.second in 1..12)

        fakeTimeMs += 500L
        vm.submitOralStudentAnswer(0, usedVoice = true)
        assertEquals(1, vm.oralState.value.wrongCount)
        assertEquals(61, vm.oralState.value.attempts.size)
        // A recognized but incorrect spoken answer is recorded, but the same fact remains active.
        assertEquals(firstRandom.first, vm.oralState.value.currentTable)
        assertEquals(firstRandom.second, vm.oralState.value.currentMultiplier)

        fakeTimeMs += 500L
        vm.submitOralStudentAnswer(firstRandom.first * firstRandom.second, usedVoice = true)
        assertEquals(62, vm.oralState.value.attempts.size)
        assertEquals(61, vm.oralState.value.correctCount)
        assertEquals(1, vm.oralState.value.wrongCount)

        val secondRandom = vm.oralState.value.currentTable to vm.oralState.value.currentMultiplier
        assertTrue(secondRandom.first in 1..12)
        assertTrue(secondRandom.second in 1..12)
        assertFalse(
            "The shuffled bonus deck must not repeat a multiplication fact within one cycle",
            canonicalFactKey(firstRandom.first, firstRandom.second) ==
                canonicalFactKey(secondRandom.first, secondRandom.second),
        )

        fakeTimeMs += 500L
        vm.submitOralStudentAnswer(secondRandom.first * secondRandom.second, usedVoice = true)
        assertEquals(63, vm.oralState.value.attempts.size)
        assertEquals(62, vm.oralState.value.correctCount)
        assertEquals(1, vm.oralState.value.wrongCount)
        assertFalse(vm.oralState.value.isFinished)

        // The one-minute timer, not the 60-fact opening phase, ends the challenge.
        vm.finishOralChallenge()
        assertTrue(vm.oralState.value.isFinished)
        assertEquals(63, vm.oralState.value.result?.answeredCount)
        assertEquals(98, vm.oralState.value.result?.accuracyPercent)
        assertTrue(vm.oralState.value.result?.passed == true)
        // 63 attempts at 500 ms each span 31.5 seconds.
        assertEquals(31.5f, vm.oralState.value.result?.elapsedTimeSec ?: -1f, 0.01f)
        vm.stopAllTimers()
    }


    @Test
    fun `oral voice wrong answer retries same fact and correct answer advances`() {
        val vm = createViewModel()
        var fakeTimeMs = 2_000L
        vm.clockElapsedMs = { fakeTimeMs }
        vm.prepareOralChallenge(startTable = 6)
        vm.startOralChallenge()

        val firstFact = vm.oralState.value.currentTable to vm.oralState.value.currentMultiplier
        fakeTimeMs += 700L
        vm.recordOralVoiceAnswer(999)

        assertEquals(1, vm.oralState.value.wrongCount)
        assertEquals(0, vm.oralState.value.completedFacts)
        assertEquals(firstFact.first, vm.oralState.value.currentTable)
        assertEquals(firstFact.second, vm.oralState.value.currentMultiplier)

        fakeTimeMs += 700L
        vm.recordOralVoiceAnswer(firstFact.first * firstFact.second)

        assertEquals(1, vm.oralState.value.correctCount)
        assertEquals(1, vm.oralState.value.wrongCount)
        assertEquals(2, vm.oralState.value.attempts.size)
        assertEquals(1, vm.oralState.value.completedFacts)
        assertEquals(firstFact.second + 1, vm.oralState.value.currentMultiplier)
        vm.stopAllTimers()
    }

    @Test
    fun `oral challenge accepts just before deadline and rejects at and after deadline`() {
        val vm = createViewModel()
        var fakeTimeMs = 10_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.prepareOralChallenge(startTable = 2)
        vm.startOralChallenge()

        fakeTimeMs += 59_999L
        vm.submitOralStudentAnswer(2, usedVoice = false)
        assertEquals(1, vm.oralState.value.attempts.size)
        assertFalse(vm.oralState.value.isFinished)

        fakeTimeMs += 1L
        vm.recordOralVoiceAnswer(6)
        assertTrue(vm.oralState.value.isFinished)
        assertEquals(0, vm.oralState.value.remainingSeconds)
        assertEquals(1, vm.oralState.value.attempts.size)
        assertEquals(60f, vm.oralState.value.result?.elapsedTimeSec ?: -1f, 0.001f)

        vm.finishOralChallenge()
        fakeTimeMs += 1L
        vm.submitOralStudentAnswer(8, usedVoice = false)
        vm.markOralFactWrong()
        assertEquals(1, vm.repository.getSessionResults().size)
        assertEquals(1, vm.oralState.value.result?.answeredCount)
        vm.stopAllTimers()
    }

    @Test
    fun `oral result duration is capped when finalization is dispatched late`() {
        val vm = createViewModel()
        var fakeTimeMs = 30_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.prepareOralChallenge(startTable = 2)
        vm.startOralChallenge()
        fakeTimeMs += 60_500L

        vm.finishOralChallenge()

        assertTrue(vm.oralState.value.isFinished)
        assertEquals(0, vm.oralState.value.remainingSeconds)
        assertEquals(60f, vm.oralState.value.result?.elapsedTimeSec ?: -1f, 0.001f)
        vm.stopAllTimers()
    }

    @Test
    fun `oral teacher wrong mark at deadline is not counted as an attempt`() {
        val vm = createViewModel()
        var fakeTimeMs = 20_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.prepareOralChallenge(startTable = 5)
        vm.startOralChallenge()
        fakeTimeMs += 60_000L

        vm.markOralFactWrong()

        assertTrue(vm.oralState.value.isFinished)
        assertTrue(vm.oralState.value.attempts.isEmpty())
        assertEquals(0, vm.oralState.value.result?.answeredCount)
        assertTrue(vm.repository.getSessionResults().isEmpty())
        vm.stopAllTimers()
    }

    @Test
    fun `oral grading marks correct only when solution matches and hides expected answer`() {
        val vm = createViewModel()
        var fakeTimeMs = 5_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.prepareOralChallenge(startTable = 4)
        vm.startOralChallenge()

        // Current fact is 4 x 1 = 4; submit wrong answer 9
        fakeTimeMs += 500L
        vm.submitOralStudentAnswer(9, usedVoice = false)
        assertEquals(0, vm.oralState.value.correctCount)
        assertEquals(1, vm.oralState.value.wrongCount)
        val fb = vm.oralState.value.lastSpokenFeedback.orEmpty()
        assertFalse(fb.contains("4"))

        // Next fact is 4 x 2 = 8; mark teacher wrong/hesitation
        fakeTimeMs += 500L
        vm.markOralFactWrong()
        assertEquals(0, vm.oralState.value.correctCount)
        assertEquals(2, vm.oralState.value.wrongCount)
        assertFalse(vm.oralState.value.lastSpokenFeedback.orEmpty().contains("8"))

        // Next fact is 4 x 3 = 12; submit exact correct answer 12
        fakeTimeMs += 500L
        vm.submitOralStudentAnswer(12, usedVoice = true)
        assertEquals(1, vm.oralState.value.correctCount)
        assertEquals(2, vm.oralState.value.wrongCount)
        vm.stopAllTimers()
    }

    @Test
    fun `balloon pop adapts speed dynamically, respects balloon count, shows wrong feedback, and unlocks badges`() {
        val vm = createViewModel()
        var fakeTimeMs = 1_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.updateBalloonMaxCount(4)
        vm.startBalloonGame()
        assertEquals(4, vm.balloonState.value.maxVisibleBalloons)
        assertEquals(4, vm.balloonState.value.balloons.size)

        // Capture the initial game speed before advancing the simulation ticks.
        val initialSpeed = vm.balloonState.value.speedMultiplier
        assertEquals(1.0f, initialSpeed, 0.01f)

        // Visible balloons must never share the same numeric result.
        repeat(60) {
            vm.tickBalloons()
            val visibleResults = vm.balloonState.value.balloons.map { it.question.answer }
            assertEquals(visibleResults.size, visibleResults.distinct().size)
        }

        val initialVisible = vm.balloonState.value.balloons
        if (initialVisible.size > 1) {
            val nonActive = initialVisible.first { it.id != vm.balloonState.value.activeBalloon?.id }
            vm.submitBalloonAnswer(nonActive.question.answer, usedVoice = true)
            val matchedAttempt = vm.balloonState.value.attempts.last()
            assertEquals(
                nonActive.question.key,
                com.example.domain.canonicalFactKey(matchedAttempt.a, matchedAttempt.b),
            )
            assertTrue(matchedAttempt.isCorrect)
            assertTrue(vm.balloonState.value.activePopEffects.isNotEmpty())
            val remainingResults = vm.balloonState.value.balloons.map { it.question.answer }
            assertEquals(remainingResults.size, remainingResults.distinct().size)
        }

        // Answer 15 balloons quickly via voice -> speed should increase, usedVoice=true, unlock BALLOON_HUNTER
        repeat(15) {
            fakeTimeMs += 800L
            val active = vm.balloonState.value.activeBalloon!!
            vm.submitBalloonAnswer(active.question.answer, usedVoice = true)
        }
        assertTrue(vm.balloonState.value.speedMultiplier > initialSpeed)
        assertTrue(vm.balloonState.value.correctCount >= 15)
        assertTrue(vm.balloonState.value.attempts.all { it.usedVoice })

        // Live-changing balloon count to 5 spawns a 5th balloon with unique answer
        vm.updateBalloonMaxCount(5)
        assertEquals(5, vm.balloonState.value.maxVisibleBalloons)
        assertEquals(5, vm.balloonState.value.balloons.size)

        // Wrong spoken answer reduces speed gently, targets active balloon with feedback, and never reveals answer
        val highSpeed = vm.balloonState.value.speedMultiplier
        val activeBalloon = vm.balloonState.value.activeBalloon!!
        val wrongSpoken = activeBalloon.question.answer + 1000
        vm.submitBalloonAnswer(wrongSpoken, usedVoice = true)
        assertTrue(vm.balloonState.value.speedMultiplier < highSpeed)
        assertEquals(activeBalloon.id, vm.balloonState.value.lastWrongFeedback?.balloonId)
        assertEquals(wrongSpoken, vm.balloonState.value.lastWrongFeedback?.spokenNumber)
        assertFalse(vm.balloonState.value.lastTrickHint.orEmpty().contains("=${activeBalloon.question.answer}"))

        vm.finishBalloonGame()
        assertTrue(vm.balloonState.value.isFinished)
        val badges = vm.homeState.value.earnedBadges
        assertTrue(com.example.domain.AchievementBadge.FIRST_STEP in badges)
        assertTrue(com.example.domain.AchievementBadge.BALLOON_HUNTER in badges)
        vm.stopAllTimers()
    }

    @Test
    fun `custom stage config propagates to written game and qualification`() {
        val vm = createViewModel()
        var fakeTimeMs = 1_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.updateStageConfig(stageNumber = 1, questionCount = 12, durationSeconds = 45)
        vm.startWrittenGame(GameMode.STAGE_1)

        assertEquals(12, vm.writtenState.value.targetQuestions)
        assertEquals(45, vm.writtenState.value.remainingSeconds)
        assertEquals(10, vm.writtenState.value.pageQuestions.size)

        repeat(12) {
            fakeTimeMs += 900L
            vm.submitVoiceAnswer(vm.writtenState.value.currentQuestion.answer)
        }

        val finished = vm.writtenState.value
        assertTrue(finished.isFinished)
        assertEquals(12, finished.correctCount)
        assertEquals(12, finished.result?.targetQuestions)
        assertTrue(finished.result?.passed == true)
        vm.stopAllTimers()
    }

    @Test
    fun `ten-per-page sheet supports out-of-order slot selection and advances to page 2`() {
        val vm = createViewModel()
        var fakeTimeMs = 2_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.startWrittenGame(GameMode.STAGE_2)
        val initial = vm.writtenState.value
        assertEquals(1, initial.pageNumber)
        assertEquals(10, initial.pageQuestions.size)
        assertEquals(0, initial.activeSlotInPage)

        // Jump to slot 4 and answer it first
        vm.selectSlotInPage(4)
        assertEquals(4, vm.writtenState.value.activeSlotInPage)
        fakeTimeMs += 800L
        val slot4Answer = vm.writtenState.value.pageQuestions[4].answer
        vm.submitVoiceAnswer(slot4Answer)

        // Slot 4 is now answered; trying to re-select slot 4 must be ignored
        val activeAfterSlot4 = vm.writtenState.value.activeSlotInPage
        assertTrue(vm.writtenState.value.pageAttempts.containsKey(4))
        vm.selectSlotInPage(4)
        assertEquals(activeAfterSlot4, vm.writtenState.value.activeSlotInPage)

        // Answer the remaining 9 slots on Page 1 -> should advance to Page 2
        repeat(9) {
            fakeTimeMs += 800L
            vm.submitVoiceAnswer(vm.writtenState.value.currentQuestion.answer)
        }

        val page2State = vm.writtenState.value
        assertFalse(page2State.isFinished)
        assertEquals(2, page2State.pageNumber)
        assertEquals(0, page2State.activeSlotInPage)
        assertEquals(10, page2State.pageQuestions.size)
        assertTrue(page2State.pageAttempts.isEmpty())
        assertEquals(10, page2State.correctCount)
        vm.stopAllTimers()
    }

    @Test
    fun `stage 3 produces 30 unique facts across 3 pages without cross-page duplicates`() {
        val vm = createViewModel()
        var fakeTimeMs = 1_000L
        vm.clockElapsedMs = { fakeTimeMs }

        vm.startWrittenGame(GameMode.STAGE_3)
        repeat(30) {
            fakeTimeMs += 800L
            vm.submitVoiceAnswer(vm.writtenState.value.currentQuestion.answer)
        }

        val finished = vm.writtenState.value
        assertTrue(finished.isFinished)
        assertEquals(30, finished.attempts.size)
        val distinctKeys = finished.attempts.map { com.example.domain.canonicalFactKey(it.a, it.b) }.distinct()
        assertEquals(30, distinctKeys.size)
        vm.stopAllTimers()
    }
}
