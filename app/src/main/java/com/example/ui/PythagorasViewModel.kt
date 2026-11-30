package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PythagorasRepository
import com.example.domain.AchievementBadge
import com.example.domain.AdaptiveQuestionEngine
import com.example.domain.OralQuestionDeck
import com.example.domain.AppUserMode
import com.example.domain.DailyProgressRecord
import com.example.domain.DelayedFactReview
import com.example.domain.FactStat
import com.example.domain.GameMode
import com.example.domain.KnightRank
import com.example.domain.MemoryTrick
import com.example.domain.MemoryTricksEngine
import com.example.domain.MultiplicationQuestion
import com.example.domain.ReadinessAssessmentEngine
import com.example.domain.ReadinessReport
import com.example.domain.SessionAttempt
import com.example.domain.SessionResult
import com.example.domain.SpeedTier
import com.example.domain.TableSummary
import com.example.domain.canonicalFactKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

private const val ORAL_CHALLENGE_DURATION_SECONDS = 60
private const val ORAL_CHALLENGE_DURATION_MS = ORAL_CHALLENGE_DURATION_SECONDS * 1000L

data class HomeUiState(
    val studentName: String = "",
    val totalXp: Int = 0,
    val knightRank: KnightRank = KnightRank.APPRENTICE,
    val bestStreak: Int = 0,
    val passedStages: Set<GameMode> = emptySet(),
    val earnedBadges: Set<AchievementBadge> = emptySet(),
    val factStats: Map<String, FactStat> = emptyMap(),
    val tableSummaries: List<TableSummary> = emptyList(),
    val weakestTable: TableSummary? = null,
    val sessionResults: List<SessionResult> = emptyList(),
    val readinessReport: ReadinessReport = ReadinessAssessmentEngine.buildReport(
        studentName = "",
        factStats = emptyMap(),
        sessionResults = emptyList(),
        passedStages = emptySet(),
        handwritingMarginMs = PythagorasRepository.DEFAULT_HANDWRITING_MARGIN_MS,
        delayThresholdMs = PythagorasRepository.DEFAULT_DELAY_THRESHOLD_MS,
    ),
    val passThresholdPercent: Int = PythagorasRepository.DEFAULT_PASS_THRESHOLD_PERCENT,
    val delayThresholdMs: Long = PythagorasRepository.DEFAULT_DELAY_THRESHOLD_MS,
    val handwritingMarginMs: Long = PythagorasRepository.DEFAULT_HANDWRITING_MARGIN_MS,
    val autoSubmitEnabled: Boolean = true,
    val arabicNumeralsEnabled: Boolean = true,
    val continuousVoiceEnabled: Boolean = true,
    val excludeTableOneInTraining: Boolean = true,
    val tenPerPageEnabled: Boolean = true,
    val balloonMaxCount: Int = PythagorasRepository.DEFAULT_BALLOON_MAX_COUNT,
    val stage1Questions: Int = 10,
    val stage1Seconds: Int = 60,
    val stage2Questions: Int = 20,
    val stage2Seconds: Int = 60,
    val stage3Questions: Int = 30,
    val stage3Seconds: Int = 60,
    val dailyProgress: List<DailyProgressRecord> = emptyList(),
    val todayProgress: DailyProgressRecord? = null,
    val userMode: AppUserMode = AppUserMode.STUDENT,
) {
    val allOralStagesPassed: Boolean
        get() = passedStages.containsAll(
            listOf(GameMode.ORAL_STAGE_1, GameMode.ORAL_STAGE_2, GameMode.ORAL_STAGE_3)
        )

    val allWrittenStagesPassed: Boolean
        get() = passedStages.containsAll(
            listOf(GameMode.STAGE_1, GameMode.STAGE_2, GameMode.STAGE_3)
        )

    val isCompetitionChampion: Boolean
        get() = allWrittenStagesPassed && passedStages.contains(GameMode.ORAL_CHALLENGE)
}

data class AnswerFeedback(
    val question: MultiplicationQuestion,
    val userAnswer: Int?,
    val isCorrect: Boolean,
    val responseTimeSec: Float,
    val speedTier: SpeedTier,
    val trick: MemoryTrick,
    val requiresAcknowledge: Boolean,
)

data class WrittenGameUiState(
    val mode: GameMode = GameMode.STAGE_1,
    val focusTable: Int? = null,
    val currentQuestion: MultiplicationQuestion = MultiplicationQuestion(2, 3),
    val pageQuestions: List<MultiplicationQuestion> = emptyList(),
    val pageAttempts: Map<Int, SessionAttempt> = emptyMap(),
    val activeSlotInPage: Int = 0,
    val pageNumber: Int = 1,
    val questionIndex: Int = 0,
    val targetQuestions: Int? = 10,
    val remainingSeconds: Int? = 60,
    val paperEquivalentTargetSeconds: Int? = null,
    val currentInput: String = "",
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val sessionXp: Int = 0,
    val liveQuestionElapsedMs: Long = 0L,
    val attempts: List<SessionAttempt> = emptyList(),
    val lastFeedback: AnswerFeedback? = null,
    val feedbackPulseId: Long = 0L,
    val showHintInGame: Boolean = false,
    val isFinished: Boolean = false,
    val result: SessionResult? = null,
)

data class OralGameUiState(
    val startTable: Int = 2,
    val isRunning: Boolean = false,
    val currentTableOffset: Int = 0,
    val currentMultiplier: Int = 1,
    val isBonusRound: Boolean = false,
    val currentTableNumber: Int? = null,
    val remainingSeconds: Int = 60,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val sessionXp: Int = 0,
    val liveFactElapsedMs: Long = 0L,
    val attempts: List<SessionAttempt> = emptyList(),
    val lastSpokenFeedback: String? = null,
    val isFinished: Boolean = false,
    val result: SessionResult? = null,
) {
    val currentTable: Int get() = currentTableNumber ?: (startTable + currentTableOffset)
    val totalFacts: Int get() = 60
    // Count completed questions, not every retry of the same spoken answer.
    // A teacher-marked wrong fact is still completed; a student's incorrect spoken
    // attempt is not, because that question remains active until answered correctly.
    val completedFacts: Int get() = attempts.count { it.isCorrect || it.userAnswer == null }
    val consecutiveTablesLabel: String
        get() = "$startTable إلى ${startTable + 4}"
}

data class BalloonItem(
    val id: Long,
    val question: MultiplicationQuestion,
    val xFraction: Float,
    val yProgress: Float,
    val colorIndex: Int,
    val spawnedAtMs: Long,
)

data class PopEffect(
    val id: Long,
    val xFraction: Float,
    val yProgress: Float,
    val isCorrect: Boolean,
    val label: String,
    val colorIndex: Int = 0,
    val recognizedAnswer: Int? = null,
    val xpGain: Int = 0,
)

data class WrongBalloonFeedback(
    val id: Long,
    val balloonId: Long,
    val spokenNumber: Int,
    val label: String,
)

data class BalloonGameUiState(
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 60,
    val maxVisibleBalloons: Int = PythagorasRepository.DEFAULT_BALLOON_MAX_COUNT,
    val balloons: List<BalloonItem> = emptyList(),
    val candidateAnswers: List<Int> = emptyList(),
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val missedCount: Int = 0,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val sessionXp: Int = 0,
    val speedMultiplier: Float = 1.0f,
    val lastPopEffect: PopEffect? = null,
    val activePopEffects: List<PopEffect> = emptyList(),
    val lastWrongFeedback: WrongBalloonFeedback? = null,
    val lastHeardNumber: Int? = null,
    val lastTrickHint: String? = null,
    val attempts: List<SessionAttempt> = emptyList(),
    val isFinished: Boolean = false,
    val result: SessionResult? = null,
) {
    val activeBalloon: BalloonItem?
        get() = balloons.maxByOrNull { it.yProgress }
}

class PythagorasViewModel @JvmOverloads constructor(
    application: Application,
    internal var repository: PythagorasRepository = PythagorasRepository(application),
) : AndroidViewModel(application) {

    internal var questionEngine: AdaptiveQuestionEngine = AdaptiveQuestionEngine()
    internal var clockElapsedMs: () -> Long = { SystemClock.elapsedRealtime() }

    private val _homeState = MutableStateFlow(HomeUiState())
    val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

    private val _writtenState = MutableStateFlow(WrittenGameUiState())
    val writtenState: StateFlow<WrittenGameUiState> = _writtenState.asStateFlow()

    private val _oralState = MutableStateFlow(OralGameUiState())
    val oralState: StateFlow<OralGameUiState> = _oralState.asStateFlow()

    private val _balloonState = MutableStateFlow(BalloonGameUiState())
    val balloonState: StateFlow<BalloonGameUiState> = _balloonState.asStateFlow()

    private val _latestResult = MutableStateFlow<SessionResult?>(null)
    val latestResult: StateFlow<SessionResult?> = _latestResult.asStateFlow()

    private val _newlyUnlockedBadges = MutableStateFlow<List<AchievementBadge>>(emptyList())
    val newlyUnlockedBadges: StateFlow<List<AchievementBadge>> = _newlyUnlockedBadges.asStateFlow()

    private var writtenTimerJob: Job? = null
    private var writtenStopwatchJob: Job? = null
    private var oralTimerJob: Job? = null
    private var oralStopwatchJob: Job? = null
    private var balloonTimerJob: Job? = null
    private var balloonLoopJob: Job? = null

    private var questionPresentedAtMs: Long = 0L
    private var questionSubmitLock: Boolean = false
    private var oralPresentedAtMs: Long = 0L
    private var oralStartedAtMs: Long? = null
    private var oralDeadlineAtMs: Long? = null
    internal var oralQuestionDeck: OralQuestionDeck = OralQuestionDeck()
    private var oralSubmitLock: Boolean = false
    private var nextBalloonId: Long = 1L

    init {
        refreshHomeState()
    }

    fun refreshHomeState() {
        val stats = repository.getFactStats()
        val delayMs = repository.getDelayThresholdMs()
        val handwritingMs = repository.getHandwritingMarginMs()
        val excludeOne = repository.getExcludeTableOneInTraining()
        val passedStages = repository.getPassedStages()
        val sessionResults = repository.getSessionResults()
        val studentName = repository.getStudentName()
        val s1Q = repository.getStageQuestionCount(1)
        val s1S = repository.getStageDurationSeconds(1)
        val s2Q = repository.getStageQuestionCount(2)
        val s2S = repository.getStageDurationSeconds(2)
        val s3Q = repository.getStageQuestionCount(3)
        val s3S = repository.getStageDurationSeconds(3)
        val summaries = questionEngine.computeTableSummaries(stats, delayMs)
        val weakest = questionEngine.detectWeakestTable(stats, delayMs, excludeTableOne = excludeOne)
        val xp = repository.getTotalXp()
        val readiness = ReadinessAssessmentEngine.buildReport(
            studentName = studentName,
            factStats = stats,
            sessionResults = sessionResults,
            passedStages = passedStages,
            handwritingMarginMs = handwritingMs,
            delayThresholdMs = delayMs,
            stageConfigs = listOf(s1Q to s1S, s2Q to s2S, s3Q to s3S),
            excludeTableOne = excludeOne,
        )
        val dailyList = repository.getDailyProgress()
        val todayKey = PythagorasRepository.formatDateKey(System.currentTimeMillis())
        val todayRec = dailyList.firstOrNull { it.dateKey == todayKey }
            ?: DailyProgressRecord(dateKey = todayKey)
        val userMode = repository.getUserMode()
        if (_latestResult.value == null && sessionResults.isNotEmpty()) {
            _latestResult.value = sessionResults.first()
        }
        _homeState.value = HomeUiState(
            studentName = studentName,
            totalXp = xp,
            knightRank = KnightRank.fromXp(xp),
            bestStreak = repository.getBestStreak(),
            passedStages = passedStages,
            earnedBadges = repository.getEarnedBadges(),
            factStats = stats,
            tableSummaries = summaries,
            weakestTable = weakest,
            sessionResults = sessionResults,
            readinessReport = readiness,
            passThresholdPercent = repository.getPassThresholdPercent(),
            delayThresholdMs = delayMs,
            handwritingMarginMs = handwritingMs,
            autoSubmitEnabled = repository.getAutoSubmitEnabled(),
            arabicNumeralsEnabled = repository.getArabicNumeralsEnabled(),
            continuousVoiceEnabled = repository.getContinuousVoiceEnabled(),
            excludeTableOneInTraining = excludeOne,
            tenPerPageEnabled = repository.getTenPerPageEnabled(),
            balloonMaxCount = repository.getBalloonMaxCount(),
            stage1Questions = s1Q,
            stage1Seconds = s1S,
            stage2Questions = s2Q,
            stage2Seconds = s2S,
            stage3Questions = s3Q,
            stage3Seconds = s3S,
            dailyProgress = dailyList,
            todayProgress = todayRec,
            userMode = userMode,
        )
    }

    fun updateStudentName(name: String) {
        repository.saveStudentName(name)
        refreshHomeState()
    }

    fun updateUserMode(mode: AppUserMode) {
        repository.saveUserMode(mode)
        _homeState.update { it.copy(userMode = mode) }
    }

    fun updatePassThreshold(percent: Int) {
        repository.savePassThresholdPercent(percent)
        refreshHomeState()
    }

    fun updateDelayThresholdMs(delayMs: Long) {
        repository.saveDelayThresholdMs(delayMs)
        refreshHomeState()
    }

    fun updateHandwritingMarginMs(marginMs: Long) {
        repository.saveHandwritingMarginMs(marginMs)
        refreshHomeState()
    }

    fun updateAutoSubmitEnabled(enabled: Boolean) {
        repository.saveAutoSubmitEnabled(enabled)
        _homeState.update { it.copy(autoSubmitEnabled = enabled) }
    }

    fun updateArabicNumeralsEnabled(enabled: Boolean) {
        repository.saveArabicNumeralsEnabled(enabled)
        _homeState.update { it.copy(arabicNumeralsEnabled = enabled) }
    }

    fun updateContinuousVoiceEnabled(enabled: Boolean) {
        repository.saveContinuousVoiceEnabled(enabled)
        _homeState.update { it.copy(continuousVoiceEnabled = enabled) }
    }

    fun updateExcludeTableOneInTraining(exclude: Boolean) {
        repository.saveExcludeTableOneInTraining(exclude)
        refreshHomeState()
    }

    fun updateTenPerPageEnabled(enabled: Boolean) {
        repository.saveTenPerPageEnabled(enabled)
        _homeState.update { it.copy(tenPerPageEnabled = enabled) }
    }

    fun updateBalloonMaxCount(count: Int) {
        val clamped = count.coerceIn(
            PythagorasRepository.MIN_BALLOON_MAX_COUNT,
            PythagorasRepository.MAX_BALLOON_MAX_COUNT,
        )
        repository.saveBalloonMaxCount(clamped)
        _homeState.update { it.copy(balloonMaxCount = clamped) }
        if (_balloonState.value.isRunning && !_balloonState.value.isFinished) {
            _balloonState.update { it.copy(maxVisibleBalloons = clamped) }
        }
    }

    fun updateStageConfig(stageNumber: Int, questionCount: Int, durationSeconds: Int) {
        repository.saveStageQuestionCount(stageNumber, questionCount)
        repository.saveStageDurationSeconds(stageNumber, durationSeconds)
        refreshHomeState()
    }

    fun selectHistoryResult(result: SessionResult) {
        _latestResult.value = result
        _newlyUnlockedBadges.value = emptyList()
    }

    fun openHistoryResults() {
        refreshHomeState()
        val latest = _homeState.value.sessionResults.firstOrNull()
        if (latest != null && _latestResult.value == null) {
            _latestResult.value = latest
        }
    }

    // ==================== WRITTEN & ORAL-FIRST SPRINT GAME ====================

    fun startWrittenGame(mode: GameMode, focusTable: Int? = null) {
        stopAllTimers()
        questionSubmitLock = false
        _newlyUnlockedBadges.value = emptyList()

        val stats = repository.getFactStats()
        val delayMs = repository.getDelayThresholdMs()
        val excludeOne = repository.getExcludeTableOneInTraining()
        val handwritingSec = repository.getHandwritingMarginMs() / 1000f

        val targetQ = repository.resolveTargetQuestions(mode)
        val durationSec = repository.resolveDurationSeconds(mode)

        val initialPageSize = if (targetQ != null) minOf(10, targetQ) else 10
        val firstPage = questionEngine.generatePage(
            size = initialPageSize,
            mode = mode,
            statsByKey = stats,
            delayThresholdMs = delayMs,
            focusTable = focusTable,
            excludeTableOne = excludeOne,
        )
        val firstQuestion = firstPage.first()

        val paperEquivalentTargetSec = if (targetQ != null && durationSec != null) {
            (durationSec.toFloat() - targetQ * handwritingSec).roundToInt().coerceAtLeast(10)
        } else null

        questionPresentedAtMs = clockElapsedMs()
        _writtenState.value = WrittenGameUiState(
            mode = mode,
            focusTable = focusTable,
            currentQuestion = firstQuestion,
            pageQuestions = firstPage,
            pageAttempts = emptyMap(),
            activeSlotInPage = 0,
            pageNumber = 1,
            questionIndex = 0,
            targetQuestions = targetQ,
            remainingSeconds = durationSec,
            paperEquivalentTargetSeconds = paperEquivalentTargetSec,
            currentInput = "",
            correctCount = 0,
            wrongCount = 0,
            streak = 0,
            maxStreak = 0,
            sessionXp = 0,
            liveQuestionElapsedMs = 0L,
            attempts = emptyList(),
            lastFeedback = null,
            feedbackPulseId = 0L,
            showHintInGame = false,
            isFinished = false,
            result = null,
        )

        startWrittenStopwatch()
        durationSec?.let { seconds ->
            startWrittenCountdown(seconds)
        }
    }

    fun selectSlotInPage(slotIndex: Int) {
        val state = _writtenState.value
        if (state.isFinished || questionSubmitLock) return
        if (slotIndex !in state.pageQuestions.indices) return
        if (state.pageAttempts.containsKey(slotIndex)) return

        questionPresentedAtMs = clockElapsedMs()
        _writtenState.update {
            it.copy(
                activeSlotInPage = slotIndex,
                currentQuestion = state.pageQuestions[slotIndex],
                currentInput = "",
                liveQuestionElapsedMs = 0L,
                showHintInGame = false,
            )
        }
    }

    private fun startWrittenCountdown(initialSeconds: Int) {
        writtenTimerJob?.cancel()
        writtenTimerJob = viewModelScope.launch {
            var remaining = initialSeconds
            while (remaining > 0 && !_writtenState.value.isFinished) {
                delay(1000L)
                if (_writtenState.value.isFinished) break
                remaining -= 1
                _writtenState.update { it.copy(remainingSeconds = remaining) }
                if (remaining <= 0) {
                    finishWrittenGame()
                    break
                }
            }
        }
    }

    private fun startWrittenStopwatch() {
        writtenStopwatchJob?.cancel()
        writtenStopwatchJob = viewModelScope.launch {
            while (!_writtenState.value.isFinished) {
                delay(100L)
                val state = _writtenState.value
                if (state.isFinished) break
                val isPaused = state.lastFeedback?.requiresAcknowledge == true
                if (!isPaused) {
                    val elapsed = (clockElapsedMs() - questionPresentedAtMs).coerceAtLeast(0L)
                    _writtenState.update { it.copy(liveQuestionElapsedMs = elapsed) }
                }
            }
        }
    }

    fun appendDigit(digit: Char) {
        val state = _writtenState.value
        if (state.isFinished || questionSubmitLock) return
        if (state.lastFeedback?.requiresAcknowledge == true) return
        if (state.currentInput.length >= 3) return
        if (state.currentInput.isEmpty() && digit == '0') return

        val updated = state.currentInput + digit
        _writtenState.update { it.copy(currentInput = updated) }

        val autoSubmit = _homeState.value.autoSubmitEnabled
        val expectedDigits = state.currentQuestion.answer.toString().length
        if (autoSubmit && updated.length == expectedDigits) {
            submitWrittenAnswer(usedVoice = false)
        }
    }

    fun backspaceDigit() {
        val state = _writtenState.value
        if (state.isFinished || questionSubmitLock) return
        if (state.currentInput.isNotEmpty()) {
            _writtenState.update { it.copy(currentInput = state.currentInput.dropLast(1)) }
        }
    }

    fun clearDigits() {
        val state = _writtenState.value
        if (state.isFinished || questionSubmitLock) return
        _writtenState.update { it.copy(currentInput = "") }
    }

    fun toggleInGameHint() {
        _writtenState.update { it.copy(showHintInGame = !it.showHintInGame) }
    }

    fun submitVoiceAnswer(spokenValue: Int) {
        val state = _writtenState.value
        if (state.isFinished || questionSubmitLock) return
        if (state.lastFeedback?.requiresAcknowledge == true) return
        _writtenState.update { it.copy(currentInput = spokenValue.toString()) }
        submitWrittenAnswer(usedVoice = true)
    }

    fun submitWrittenAnswer(usedVoice: Boolean = false) {
        val state = _writtenState.value
        if (state.isFinished || questionSubmitLock) return
        if (state.lastFeedback?.requiresAcknowledge == true) return
        if (state.pageAttempts.containsKey(state.activeSlotInPage)) return
        val parsed = state.currentInput.toIntOrNull() ?: return

        questionSubmitLock = true

        val now = clockElapsedMs()
        val elapsedMs = (now - questionPresentedAtMs).coerceAtLeast(120L)
        val delayThreshold = _homeState.value.delayThresholdMs
        val question = state.currentQuestion
        val isCorrect = parsed == question.answer
        val speedTier = SpeedTier.classify(elapsedMs, delayThreshold)

        val newCorrect = state.correctCount + if (isCorrect) 1 else 0
        val newWrong = state.wrongCount + if (!isCorrect) 1 else 0
        val newStreak = if (isCorrect) state.streak + 1 else 0
        val newMaxStreak = maxOf(state.maxStreak, newStreak)
        val earnedXp = if (isCorrect) speedTier.xpBonus + (newStreak.coerceAtMost(5) * 2) else 2

        val attempt = SessionAttempt(
            a = question.a,
            b = question.b,
            userAnswer = parsed,
            isCorrect = isCorrect,
            responseTimeMs = elapsedMs,
            speedTier = speedTier,
            usedVoice = usedVoice,
        )
        val updatedAttempts = state.attempts + attempt
        val updatedPageAttempts = state.pageAttempts + (state.activeSlotInPage to attempt)
        val nextIndex = state.questionIndex + 1

        val trick = MemoryTricksEngine.getTrick(question.a, question.b)
        val shouldPauseForExplanation = !state.mode.isTimedChallengeStage &&
            (!isCorrect || speedTier == SpeedTier.DELAYED)

        val feedback = AnswerFeedback(
            question = question,
            userAnswer = parsed,
            isCorrect = isCorrect,
            responseTimeSec = elapsedMs / 1000f,
            speedTier = speedTier,
            trick = trick,
            requiresAcknowledge = shouldPauseForExplanation,
        )

        val reachedTarget = state.targetQuestions != null && nextIndex >= state.targetQuestions

        if (reachedTarget) {
            _writtenState.update {
                it.copy(
                    questionIndex = nextIndex,
                    pageAttempts = updatedPageAttempts,
                    correctCount = newCorrect,
                    wrongCount = newWrong,
                    streak = newStreak,
                    maxStreak = newMaxStreak,
                    sessionXp = it.sessionXp + earnedXp,
                    attempts = updatedAttempts,
                    currentInput = "",
                    lastFeedback = feedback,
                    feedbackPulseId = it.feedbackPulseId + 1L,
                )
            }
            finishWrittenGame()
        } else if (shouldPauseForExplanation) {
            _writtenState.update {
                it.copy(
                    questionIndex = nextIndex,
                    pageAttempts = updatedPageAttempts,
                    correctCount = newCorrect,
                    wrongCount = newWrong,
                    streak = newStreak,
                    maxStreak = newMaxStreak,
                    sessionXp = it.sessionXp + earnedXp,
                    attempts = updatedAttempts,
                    currentInput = "",
                    lastFeedback = feedback,
                    feedbackPulseId = it.feedbackPulseId + 1L,
                    showHintInGame = false,
                )
            }
        } else {
            advanceToNextWrittenQuestion(
                nextIndex = nextIndex,
                newCorrect = newCorrect,
                newWrong = newWrong,
                newStreak = newStreak,
                newMaxStreak = newMaxStreak,
                earnedXp = earnedXp,
                updatedAttempts = updatedAttempts,
                updatedPageAttempts = updatedPageAttempts,
                feedback = feedback,
            )
        }
    }

    fun continueAfterTrick() {
        val state = _writtenState.value
        if (state.isFinished) return
        advanceToNextWrittenQuestion(
            nextIndex = state.questionIndex,
            newCorrect = state.correctCount,
            newWrong = state.wrongCount,
            newStreak = state.streak,
            newMaxStreak = state.maxStreak,
            earnedXp = 0,
            updatedAttempts = state.attempts,
            updatedPageAttempts = state.pageAttempts,
            feedback = null,
        )
    }

    private fun advanceToNextWrittenQuestion(
        nextIndex: Int,
        newCorrect: Int,
        newWrong: Int,
        newStreak: Int,
        newMaxStreak: Int,
        earnedXp: Int,
        updatedAttempts: List<SessionAttempt>,
        updatedPageAttempts: Map<Int, SessionAttempt>,
        feedback: AnswerFeedback?,
    ) {
        val state = _writtenState.value
        val stats = repository.getFactStats()
        val delayMs = _homeState.value.delayThresholdMs
        val excludeOne = _homeState.value.excludeTableOneInTraining

        // Find next unanswered slot on the current 10-question page
        val nextUnansweredSlot = (0 until state.pageQuestions.size).firstOrNull { slot ->
            slot > state.activeSlotInPage && !updatedPageAttempts.containsKey(slot)
        } ?: (0 until state.pageQuestions.size).firstOrNull { slot ->
            !updatedPageAttempts.containsKey(slot)
        }

        val nextPageQuestions: List<MultiplicationQuestion>
        val nextPageAttempts: Map<Int, SessionAttempt>
        val nextActiveSlot: Int
        val nextPageNumber: Int

        if (nextUnansweredSlot != null) {
            nextPageQuestions = state.pageQuestions
            nextPageAttempts = updatedPageAttempts
            nextActiveSlot = nextUnansweredSlot
            nextPageNumber = state.pageNumber
        } else {
            val remainingCount = state.targetQuestions?.let { (it - nextIndex).coerceAtLeast(0) } ?: 10
            val nextPageSize = minOf(10, remainingCount).coerceAtLeast(1)
            val priorKeys = if (state.focusTable == null && state.targetQuestions != null) {
                updatedAttempts.map { canonicalFactKey(it.a, it.b) }.toSet()
            } else {
                updatedAttempts.takeLast(8).map { canonicalFactKey(it.a, it.b) }.toSet()
            }
            nextPageQuestions = questionEngine.generatePage(
                size = nextPageSize,
                mode = state.mode,
                statsByKey = stats,
                delayThresholdMs = delayMs,
                focusTable = state.focusTable,
                excludeTableOne = excludeOne,
                initialExcludeKeys = priorKeys,
                initialPreviousQuestion = state.currentQuestion,
            )
            nextPageAttempts = emptyMap()
            nextActiveSlot = 0
            nextPageNumber = state.pageNumber + 1
        }

        val nextQuestion = nextPageQuestions[nextActiveSlot]
        questionPresentedAtMs = clockElapsedMs()
        questionSubmitLock = false

        _writtenState.update {
            it.copy(
                currentQuestion = nextQuestion,
                pageQuestions = nextPageQuestions,
                pageAttempts = nextPageAttempts,
                activeSlotInPage = nextActiveSlot,
                pageNumber = nextPageNumber,
                questionIndex = nextIndex,
                correctCount = newCorrect,
                wrongCount = newWrong,
                streak = newStreak,
                maxStreak = newMaxStreak,
                sessionXp = it.sessionXp + earnedXp,
                attempts = updatedAttempts,
                currentInput = "",
                liveQuestionElapsedMs = 0L,
                lastFeedback = feedback,
                feedbackPulseId = if (feedback != null) it.feedbackPulseId + 1L else it.feedbackPulseId,
                showHintInGame = false,
            )
        }
    }

    fun finishWrittenGame() {
        val state = _writtenState.value
        if (state.isFinished) return

        writtenTimerJob?.cancel()
        writtenStopwatchJob?.cancel()
        questionSubmitLock = true

        val attempts = state.attempts
        val answeredCount = attempts.size
        val correct = state.correctCount
        val wrong = state.wrongCount
        val target = state.targetQuestions

        val denominator = target ?: answeredCount.coerceAtLeast(1)
        val accuracyPercent = if (answeredCount == 0) 0 else ((correct * 100f) / denominator).toInt()

        val avgTimeSec = if (attempts.isNotEmpty()) {
            (attempts.sumOf { it.responseTimeMs }.toFloat() / attempts.size) / 1000f
        } else 0f
        val fastest = attempts.minOfOrNull { it.responseTimeSec }
        val slowest = attempts.maxOfOrNull { it.responseTimeSec }

        val passThreshold = _homeState.value.passThresholdPercent
        val passed = PythagorasRepository.evaluateQualification(
            mode = state.mode,
            correctCount = correct,
            answeredCount = answeredCount,
            passThresholdPercent = passThreshold,
            targetOverride = target,
        )

        val delayThreshold = _homeState.value.delayThresholdMs
        val delayedFacts = attempts
            .filter { !it.isCorrect || it.responseTimeMs > delayThreshold }
            .distinctBy { "${minOf(it.a, it.b)}x${maxOf(it.a, it.b)}" }
            .sortedByDescending { (if (it.isCorrect) 0f else 10f) + it.responseTimeSec }
            .take(8)
            .map {
                DelayedFactReview(
                    a = it.a,
                    b = it.b,
                    responseTimeSec = it.responseTimeSec,
                    wasWrong = !it.isCorrect,
                )
            }

        val sessionResult = SessionResult(
            id = UUID.randomUUID().toString(),
            studentName = _homeState.value.studentName,
            mode = state.mode,
            correctCount = correct,
            wrongCount = wrong,
            targetQuestions = target,
            answeredCount = answeredCount,
            accuracyPercent = accuracyPercent,
            avgTimeSec = avgTimeSec,
            fastestTimeSec = fastest,
            slowestTimeSec = slowest,
            xpEarned = state.sessionXp + if (passed) 40 else 0,
            passed = passed,
            timestampMs = System.currentTimeMillis(),
            delayedFacts = delayedFacts,
        )

        if (answeredCount > 0 || state.mode.isTimedChallengeStage) {
            val unlocked = repository.recordSession(
                result = sessionResult,
                attempts = attempts,
                sessionMaxStreak = state.maxStreak,
            )
            _newlyUnlockedBadges.value = unlocked
            refreshHomeState()
        }

        _latestResult.value = sessionResult
        _writtenState.update {
            it.copy(
                isFinished = true,
                result = sessionResult,
            )
        }
    }

    // ==================== FINAL ORAL CHALLENGE (60 FIXED FACTS, THEN RANDOM UNTIL 60s) ====================

    fun prepareOralChallenge(startTable: Int = 2) {
        stopAllTimers()
        val safeStart = startTable.coerceIn(1, 8)
        oralSubmitLock = false
        oralStartedAtMs = null
        oralDeadlineAtMs = null
        oralQuestionDeck.reset()
        _newlyUnlockedBadges.value = emptyList()
        _oralState.value = OralGameUiState(
            startTable = safeStart,
            isRunning = false,
            currentTableOffset = 0,
            currentMultiplier = 1,
            isBonusRound = false,
            currentTableNumber = null,
            remainingSeconds = 60,
            correctCount = 0,
            wrongCount = 0,
            streak = 0,
            maxStreak = 0,
            sessionXp = 0,
            liveFactElapsedMs = 0L,
            attempts = emptyList(),
            lastSpokenFeedback = null,
            isFinished = false,
            result = null,
        )
    }

    fun startOralChallenge() {
        val current = _oralState.value
        prepareOralChallenge(current.startTable)
        val startedAt = clockElapsedMs()
        oralStartedAtMs = startedAt
        oralDeadlineAtMs = startedAt + ORAL_CHALLENGE_DURATION_MS
        oralPresentedAtMs = startedAt
        _oralState.update { it.copy(isRunning = true, remainingSeconds = ORAL_CHALLENGE_DURATION_SECONDS) }

        oralTimerJob?.cancel()
        oralTimerJob = viewModelScope.launch {
            while (!_oralState.value.isFinished && _oralState.value.isRunning) {
                val deadline = oralDeadlineAtMs ?: break
                val remainingMs = (deadline - clockElapsedMs()).coerceAtLeast(0L)
                if (remainingMs == 0L) {
                    finishOralChallenge()
                    break
                }
                val remainingSeconds = ((remainingMs + 999L) / 1000L).toInt()
                _oralState.update { it.copy(remainingSeconds = remainingSeconds) }
                delay(minOf(1000L, remainingMs))
                if (clockElapsedMs() >= deadline) {
                    finishOralChallenge()
                    break
                }
            }
        }

        oralStopwatchJob?.cancel()
        oralStopwatchJob = viewModelScope.launch {
            while (!_oralState.value.isFinished && _oralState.value.isRunning) {
                delay(100L)
                if (finishOralChallengeIfDeadlineReached()) break
                val elapsed = (clockElapsedMs() - oralPresentedAtMs).coerceAtLeast(0L)
                _oralState.update { it.copy(liveFactElapsedMs = elapsed) }
            }
        }
    }

    fun recordOralVoiceAnswer(spokenValue: Int) {
        submitOralStudentAnswer(answer = spokenValue, usedVoice = true)
    }

    fun submitOralStudentAnswer(answer: Int, usedVoice: Boolean = false) {
        val state = _oralState.value
        if (!state.isRunning || state.isFinished || oralSubmitLock) return
        if (finishOralChallengeIfDeadlineReached()) return
        val expected = state.currentTable * state.currentMultiplier
        val isCorrect = answer == expected
        gradeOralFact(
            isCorrect = isCorrect,
            spokenValue = answer,
            usedVoice = usedVoice,
            feedbackText = if (isCorrect) "✓ $answer صحيح!" else "✗ إجابة غير صحيحة، حاول مجدداً",
            advanceQuestion = isCorrect || !usedVoice,
        )
    }

    fun markOralFactWrong() {
        gradeOralFact(
            isCorrect = false,
            spokenValue = null,
            usedVoice = false,
            feedbackText = "✗ تردد / خطأ",
        )
    }

    private fun gradeOralFact(
        isCorrect: Boolean,
        spokenValue: Int? = null,
        usedVoice: Boolean = false,
        feedbackText: String? = null,
        advanceQuestion: Boolean = true,
    ) {
        val state = _oralState.value
        if (!state.isRunning || state.isFinished || oralSubmitLock) return
        if (finishOralChallengeIfDeadlineReached()) return
        oralSubmitLock = true

        val elapsedMs = (clockElapsedMs() - oralPresentedAtMs).coerceAtLeast(150L)
        val delayThreshold = _homeState.value.delayThresholdMs
        val speedTier = SpeedTier.classify(elapsedMs, delayThreshold)
        val table = state.currentTable
        val multiplier = state.currentMultiplier

        val newCorrect = state.correctCount + if (isCorrect) 1 else 0
        val newWrong = state.wrongCount + if (!isCorrect) 1 else 0
        val newStreak = if (isCorrect) state.streak + 1 else 0
        val newMaxStreak = maxOf(state.maxStreak, newStreak)
        val xp = if (isCorrect) speedTier.xpBonus else 2

        val attempt = SessionAttempt(
            a = table,
            b = multiplier,
            userAnswer = spokenValue ?: if (isCorrect) table * multiplier else null,
            isCorrect = isCorrect,
            responseTimeMs = elapsedMs,
            speedTier = speedTier,
            usedVoice = usedVoice,
        )
        val updatedAttempts = state.attempts + attempt

        val completedInitialTables = advanceQuestion && !state.isBonusRound &&
            state.currentTableOffset == 4 && state.currentMultiplier == 12
        val nextQuestion = when {
            !advanceQuestion -> MultiplicationQuestion(table, multiplier)
            state.isBonusRound || completedInitialTables ->
                oralQuestionDeck.next(MultiplicationQuestion(table, multiplier))
            state.currentMultiplier < 12 ->
                MultiplicationQuestion(state.currentTable, state.currentMultiplier + 1)
            else ->
                MultiplicationQuestion(state.currentTable + 1, 1)
        }
        oralPresentedAtMs = clockElapsedMs()
        oralSubmitLock = false
        _oralState.update {
            it.copy(
                currentTableOffset = if (state.isBonusRound || completedInitialTables) state.currentTableOffset else nextQuestion.a - state.startTable,
                currentMultiplier = nextQuestion.b,
                currentTableNumber = if (state.isBonusRound || completedInitialTables) nextQuestion.a else null,
                isBonusRound = state.isBonusRound || completedInitialTables,
                correctCount = newCorrect,
                wrongCount = newWrong,
                streak = newStreak,
                maxStreak = newMaxStreak,
                sessionXp = it.sessionXp + xp,
                liveFactElapsedMs = 0L,
                attempts = updatedAttempts,
                lastSpokenFeedback = feedbackText,
            )
        }
    }

    private fun finishOralChallengeIfDeadlineReached(): Boolean {
        val deadline = oralDeadlineAtMs ?: return false
        if (clockElapsedMs() < deadline) return false
        finishOralChallenge()
        return true
    }

    fun finishOralChallenge() {
        val state = _oralState.value
        if (state.isFinished) return

        oralSubmitLock = true
        oralTimerJob?.cancel()
        oralStopwatchJob?.cancel()

        val attempts = state.attempts
        val answered = attempts.size
        val correct = state.correctCount
        val wrong = state.wrongCount
        // Accuracy is based on attempted answers; the 60-question target is not its denominator.
        val accuracyPercent = if (answered == 0) 0 else ((correct * 100f) / answered).toInt()
        // Total challenge duration must use the start timestamp, not the current
        // question timestamp (which is reset after every accepted answer).
        // The timed challenge is capped at one minute. If the main thread is
        // dispatched late, do not let scheduler delay distort the per-minute score.
        val elapsedTimeSec = oralStartedAtMs?.let { startedAt ->
            (clockElapsedMs() - startedAt)
                .coerceIn(0L, ORAL_CHALLENGE_DURATION_MS) / 1000f
        } ?: 0f
        val avgTimeSec = if (attempts.isNotEmpty()) {
            (attempts.sumOf { it.responseTimeMs }.toFloat() / attempts.size) / 1000f
        } else 0f

        val passed = PythagorasRepository.evaluateQualification(
            mode = GameMode.ORAL_CHALLENGE,
            correctCount = correct,
            answeredCount = answered,
            passThresholdPercent = _homeState.value.passThresholdPercent,
        )

        val delayThreshold = _homeState.value.delayThresholdMs
        val delayedFacts = attempts
            .filter { !it.isCorrect || it.responseTimeMs > delayThreshold }
            .distinctBy { "${minOf(it.a, it.b)}x${maxOf(it.a, it.b)}" }
            .take(8)
            .map {
                DelayedFactReview(
                    a = it.a,
                    b = it.b,
                    responseTimeSec = it.responseTimeSec,
                    wasWrong = !it.isCorrect,
                )
            }

        val result = SessionResult(
            id = UUID.randomUUID().toString(),
            studentName = _homeState.value.studentName,
            mode = GameMode.ORAL_CHALLENGE,
            correctCount = correct,
            wrongCount = wrong,
            targetQuestions = 60,
            answeredCount = answered,
            accuracyPercent = accuracyPercent,
            avgTimeSec = avgTimeSec,
            fastestTimeSec = attempts.minOfOrNull { it.responseTimeSec },
            slowestTimeSec = attempts.maxOfOrNull { it.responseTimeSec },
            xpEarned = state.sessionXp + if (passed) 60 else 0,
            passed = passed,
            timestampMs = System.currentTimeMillis(),
            delayedFacts = delayedFacts,
            elapsedTimeSec = elapsedTimeSec,
        )

        if (answered > 0) {
            val unlocked = repository.recordSession(
                result = result,
                attempts = attempts,
                sessionMaxStreak = state.maxStreak,
            )
            _newlyUnlockedBadges.value = unlocked
            refreshHomeState()
        }

        _latestResult.value = result
        val deadlineReached = oralDeadlineAtMs?.let { clockElapsedMs() >= it } == true
        _oralState.update {
            it.copy(
                isRunning = false,
                isFinished = true,
                remainingSeconds = if (deadlineReached) 0 else it.remainingSeconds,
                result = result,
            )
        }
    }

    // ==================== BALLOON POP SPEED GAME ====================

    fun startBalloonGame() {
        stopAllTimers()
        _newlyUnlockedBadges.value = emptyList()
        val maxBalloons = repository.getBalloonMaxCount()
        val initialBalloons = mutableListOf<BalloonItem>()
        repeat(maxBalloons) { idx ->
            val prevQ = initialBalloons.lastOrNull()?.question
            val lane = pickBalloonLane(initialBalloons, maxBalloons, idx)
            initialBalloons.add(
                spawnBalloon(
                    previousQuestion = prevQ,
                    index = idx,
                    activeExcludeKeys = initialBalloons.map { it.question.key }.toSet(),
                    activeExcludeAnswers = initialBalloons.map { it.question.answer }.toSet(),
                    laneFraction = lane,
                    initialYProgress = 0.02f + idx * 0.045f,
                )
            )
        }
        val leadBalloon = initialBalloons.maxByOrNull { it.yProgress } ?: initialBalloons.first()
        val candidates = questionEngine.generateCandidateAnswers(
            leadBalloon.question.a,
            leadBalloon.question.b,
        )
        _balloonState.value = BalloonGameUiState(
            isRunning = true,
            remainingSeconds = 60,
            maxVisibleBalloons = maxBalloons,
            balloons = initialBalloons,
            candidateAnswers = candidates,
            correctCount = 0,
            wrongCount = 0,
            missedCount = 0,
            streak = 0,
            maxStreak = 0,
            sessionXp = 0,
            speedMultiplier = 1.0f,
            lastPopEffect = null,
            activePopEffects = emptyList(),
            lastWrongFeedback = null,
            lastHeardNumber = null,
            lastTrickHint = null,
            attempts = emptyList(),
            isFinished = false,
            result = null,
        )

        balloonTimerJob = viewModelScope.launch {
            var remaining = 60
            while (remaining > 0 && !_balloonState.value.isFinished && _balloonState.value.isRunning) {
                delay(1000L)
                if (_balloonState.value.isFinished || !_balloonState.value.isRunning) break
                remaining -= 1
                _balloonState.update { it.copy(remainingSeconds = remaining) }
                if (remaining <= 0) {
                    finishBalloonGame()
                    break
                }
            }
        }

        balloonLoopJob = viewModelScope.launch {
            while (!_balloonState.value.isFinished && _balloonState.value.isRunning) {
                delay(50L)
                tickBalloons()
            }
        }
    }

    private fun lanesForCount(maxCount: Int): List<Float> = when (maxCount.coerceIn(1, 5)) {
        1 -> listOf(0.50f)
        2 -> listOf(0.28f, 0.72f)
        3 -> listOf(0.20f, 0.50f, 0.80f)
        4 -> listOf(0.15f, 0.38f, 0.62f, 0.85f)
        else -> listOf(0.12f, 0.31f, 0.50f, 0.69f, 0.88f)
    }

    private fun pickBalloonLane(
        existing: List<BalloonItem>,
        maxCount: Int,
        fallbackIndex: Int,
    ): Float {
        val lanes = lanesForCount(maxCount)
        val occupiedLowLanes = existing
            .filter { it.yProgress < 0.28f }
            .map { it.xFraction }
        val freeLane = lanes.firstOrNull { lane ->
            occupiedLowLanes.none { kotlin.math.abs(it - lane) < 0.12f }
        }
        return freeLane ?: lanes[fallbackIndex.mod(lanes.size)]
    }

    private fun spawnBalloon(
        previousQuestion: MultiplicationQuestion?,
        index: Int,
        activeExcludeKeys: Set<String> = emptySet(),
        activeExcludeAnswers: Set<Int> = emptySet(),
        laneFraction: Float? = null,
        initialYProgress: Float = 0.02f,
    ): BalloonItem {
        val excludedKeys = activeExcludeKeys.toMutableSet()
        val stats = repository.getFactStats()
        val delayThreshold = _homeState.value.delayThresholdMs
        var selected: MultiplicationQuestion? = null

        // Retry with excluded fact keys so two visible balloons can never share a result.
        var attempts = 0
        while (attempts < 144 && selected == null) {
            attempts += 1
            val candidate = questionEngine.nextQuestion(
                mode = GameMode.BALLOON_POP,
                statsByKey = stats,
                delayThresholdMs = delayThreshold,
                previousQuestion = previousQuestion,
                excludeTableOne = _homeState.value.excludeTableOneInTraining,
                excludeKeys = excludedKeys,
            )
            if (candidate.answer !in activeExcludeAnswers) {
                selected = candidate
                break
            }
            excludedKeys.add(candidate.key)
        }

        // Deterministic fallback guarantees uniqueness if weighted sampling exhausts retries.
        val minFactor = if (_homeState.value.excludeTableOneInTraining) 2 else 1
        if (selected == null) {
            selected = (minFactor..12).asSequence()
                .flatMap { a -> (a..12).asSequence().map { b -> MultiplicationQuestion(a, b) } }
                .firstOrNull { it.answer !in activeExcludeAnswers && it.key !in activeExcludeKeys }
                ?: (1..12).asSequence()
                    .flatMap { a -> (a..12).asSequence().map { b -> MultiplicationQuestion(a, b) } }
                    .firstOrNull { it.answer !in activeExcludeAnswers }
        }
        val question = requireNotNull(selected) { "No balloon question with a unique visible result is available." }
        val defaultLanes = listOf(0.22f, 0.50f, 0.78f)
        val xLane = laneFraction ?: defaultLanes[index % defaultLanes.size]
        return BalloonItem(
            id = nextBalloonId++,
            question = question,
            xFraction = xLane,
            yProgress = initialYProgress,
            colorIndex = (nextBalloonId % 5).toInt(),
            spawnedAtMs = clockElapsedMs(),
        )
    }

    internal fun tickBalloons() {
        val state = _balloonState.value
        if (!state.isRunning || state.isFinished) return

        val step = 0.0062f * state.speedMultiplier
        val moved = state.balloons.map { it.copy(yProgress = it.yProgress + step) }
        val escaped = moved.filter { it.yProgress >= 1.0f }
        val remaining = moved.filter { it.yProgress < 1.0f }.toMutableList()

        var newWrong = state.wrongCount
        var newMissed = state.missedCount
        var newStreak = state.streak
        var newSpeed = state.speedMultiplier
        var newTrickHint = state.lastTrickHint
        val updatedAttempts = state.attempts.toMutableList()

        if (escaped.isNotEmpty()) {
            val delayThreshold = _homeState.value.delayThresholdMs
            escaped.forEach { b ->
                val elapsed = (clockElapsedMs() - b.spawnedAtMs).coerceAtLeast(1000L)
                updatedAttempts.add(
                    SessionAttempt(
                        a = b.question.a,
                        b = b.question.b,
                        userAnswer = null,
                        isCorrect = false,
                        responseTimeMs = elapsed,
                        speedTier = SpeedTier.classify(elapsed, delayThreshold),
                    )
                )
                val trick = MemoryTricksEngine.getTrick(b.question.a, b.question.b)
                newTrickHint = "${b.question.a}×${b.question.b} — راجع: ${trick.title}"
            }
            newWrong += escaped.size
            newMissed += escaped.size
            newStreak = 0
            newSpeed = (newSpeed - 0.14f).coerceAtLeast(0.75f)
        }

        val maxBalloons = state.maxVisibleBalloons.coerceIn(
            PythagorasRepository.MIN_BALLOON_MAX_COUNT,
            PythagorasRepository.MAX_BALLOON_MAX_COUNT,
        )
        var spawnBatchOffset = 0
        while (remaining.size < maxBalloons) {
            val prevQ = remaining.lastOrNull()?.question ?: escaped.lastOrNull()?.question
            val activeKeys = remaining.map { it.question.key }.toSet()
            val activeAnswers = remaining.map { it.question.answer }.toSet()
            val lane = pickBalloonLane(remaining, maxBalloons, nextBalloonId.toInt() + spawnBatchOffset)
            remaining.add(
                spawnBalloon(
                    previousQuestion = prevQ,
                    index = nextBalloonId.toInt(),
                    activeExcludeKeys = activeKeys,
                    activeExcludeAnswers = activeAnswers,
                    laneFraction = lane,
                    initialYProgress = 0.02f + spawnBatchOffset * 0.04f,
                )
            )
            spawnBatchOffset++
        }

        val oldActiveId = state.activeBalloon?.id
        val newActive = remaining.maxByOrNull { it.yProgress }
        val newCandidates = if (newActive != null && (newActive.id != oldActiveId || state.candidateAnswers.isEmpty())) {
            questionEngine.generateCandidateAnswers(newActive.question.a, newActive.question.b)
        } else {
            state.candidateAnswers
        }

        _balloonState.update {
            it.copy(
                balloons = remaining,
                candidateAnswers = newCandidates,
                wrongCount = newWrong,
                missedCount = newMissed,
                streak = newStreak,
                speedMultiplier = newSpeed,
                lastTrickHint = newTrickHint,
                attempts = updatedAttempts,
            )
        }
    }

    fun submitBalloonAnswer(answer: Int, usedVoice: Boolean = true) {
        val state = _balloonState.value
        if (!state.isRunning || state.isFinished) return
        val active = state.activeBalloon ?: return
        // Pop the highest matching balloon on screen (prioritize activeBalloon, fallback to any floating balloon)
        val matchedBalloon = if (active.question.answer == answer) {
            active
        } else {
            state.balloons
                .filter { it.question.answer == answer }
                .maxByOrNull { it.yProgress }
        }
        val target = matchedBalloon ?: active

        val now = clockElapsedMs()
        val elapsedMs = (now - target.spawnedAtMs).coerceAtLeast(150L)
        val delayThreshold = _homeState.value.delayThresholdMs
        val speedTier = SpeedTier.classify(elapsedMs, delayThreshold)
        val isCorrect = matchedBalloon != null

        val attempt = SessionAttempt(
            a = target.question.a,
            b = target.question.b,
            userAnswer = answer,
            isCorrect = isCorrect,
            responseTimeMs = elapsedMs,
            speedTier = speedTier,
            usedVoice = usedVoice,
        )
        val updatedAttempts = state.attempts + attempt
        val totalCorrectAfter = state.correctCount + if (isCorrect) 1 else 0
        val runningAccuracy = totalCorrectAfter.toFloat() / updatedAttempts.size.coerceAtLeast(1)

        if (isCorrect) {
            val newStreak = state.streak + 1
            val newMaxStreak = maxOf(state.maxStreak, newStreak)
            val xpGain = speedTier.xpBonus + (newStreak.coerceAtMost(5) * 2)
            val accuracyBoost = when {
                runningAccuracy >= 0.90f -> 0.08f
                runningAccuracy >= 0.75f -> 0.04f
                else -> 0.0f
            }
            val speedDelta = (if (speedTier == SpeedTier.LIGHTNING) 0.12f else 0.07f) + accuracyBoost
            val nextSpeed = (state.speedMultiplier + speedDelta).coerceAtMost(2.35f)

            val remaining = state.balloons.filterNot { it.id == target.id }.toMutableList()
            val maxBalloons = state.maxVisibleBalloons.coerceIn(
                PythagorasRepository.MIN_BALLOON_MAX_COUNT,
                PythagorasRepository.MAX_BALLOON_MAX_COUNT,
            )
            var spawnBatchOffset = 0
            while (remaining.size < maxBalloons) {
                val prevQ = remaining.lastOrNull()?.question ?: target.question
                val lane = pickBalloonLane(remaining, maxBalloons, nextBalloonId.toInt() + spawnBatchOffset)
                remaining.add(
                    spawnBalloon(
                        previousQuestion = prevQ,
                        index = nextBalloonId.toInt(),
                        activeExcludeKeys = remaining.map { it.question.key }.toSet() + target.question.key,
                        activeExcludeAnswers = remaining.map { it.question.answer }.toSet(),
                        laneFraction = lane,
                        initialYProgress = 0.02f + spawnBatchOffset * 0.04f,
                    )
                )
                spawnBatchOffset++
            }
            val nextActive = remaining.maxByOrNull { it.yProgress }!!
            val nextCandidates = questionEngine.generateCandidateAnswers(
                nextActive.question.a,
                nextActive.question.b,
            )

            val popEffect = PopEffect(
                id = nextBalloonId++,
                xFraction = target.xFraction,
                yProgress = target.yProgress,
                isCorrect = true,
                label = "✓ $answer • +$xpGain XP 💥",
                colorIndex = target.colorIndex,
                recognizedAnswer = answer,
                xpGain = xpGain,
            )

            _balloonState.update {
                it.copy(
                    balloons = remaining,
                    candidateAnswers = nextCandidates,
                    correctCount = totalCorrectAfter,
                    streak = newStreak,
                    maxStreak = newMaxStreak,
                    sessionXp = it.sessionXp + xpGain,
                    speedMultiplier = nextSpeed,
                    lastPopEffect = popEffect,
                    activePopEffects = (it.activePopEffects + popEffect).takeLast(5),
                    lastWrongFeedback = null,
                    lastHeardNumber = answer,
                    lastTrickHint = null,
                    attempts = updatedAttempts,
                )
            }
        } else {
            val trick = MemoryTricksEngine.getTrick(target.question.a, target.question.b)
            val accuracyPenalty = if (runningAccuracy < 0.65f) 0.20f else 0.14f
            val nextSpeed = (state.speedMultiplier - accuracyPenalty).coerceAtLeast(0.75f)
            val wrongEffectId = nextBalloonId++
            val wrongFeedback = WrongBalloonFeedback(
                id = wrongEffectId,
                balloonId = target.id,
                spokenNumber = answer,
                label = "✗ سمعت $answer",
            )
            val popEffect = PopEffect(
                id = wrongEffectId,
                xFraction = target.xFraction,
                yProgress = target.yProgress,
                isCorrect = false,
                label = "✗ سمعت $answer — حاول مجدداً!",
                colorIndex = target.colorIndex,
                recognizedAnswer = answer,
            )
            _balloonState.update {
                it.copy(
                    wrongCount = it.wrongCount + 1,
                    streak = 0,
                    speedMultiplier = nextSpeed,
                    lastPopEffect = popEffect,
                    lastWrongFeedback = wrongFeedback,
                    lastHeardNumber = answer,
                    lastTrickHint = "${target.question.a}×${target.question.b} — تذكّر: ${trick.title}",
                    attempts = updatedAttempts,
                )
            }
        }
    }

    fun finishBalloonGame() {
        val state = _balloonState.value
        if (state.isFinished) return

        balloonTimerJob?.cancel()
        balloonLoopJob?.cancel()

        val attempts = state.attempts
        val answered = attempts.size
        val correct = state.correctCount
        val wrong = state.wrongCount
        val accuracyPercent = if (answered == 0) 0 else ((correct * 100f) / answered).toInt()
        val avgTimeSec = if (attempts.isNotEmpty()) {
            (attempts.sumOf { it.responseTimeMs }.toFloat() / attempts.size) / 1000f
        } else 0f

        val passed = correct >= 10 && accuracyPercent >= _homeState.value.passThresholdPercent
        val delayThreshold = _homeState.value.delayThresholdMs
        val delayedFacts = attempts
            .filter { !it.isCorrect || it.responseTimeMs > delayThreshold }
            .distinctBy { "${minOf(it.a, it.b)}x${maxOf(it.a, it.b)}" }
            .take(8)
            .map {
                DelayedFactReview(
                    a = it.a,
                    b = it.b,
                    responseTimeSec = it.responseTimeSec,
                    wasWrong = !it.isCorrect,
                )
            }

        val result = SessionResult(
            id = UUID.randomUUID().toString(),
            studentName = _homeState.value.studentName,
            mode = GameMode.BALLOON_POP,
            correctCount = correct,
            wrongCount = wrong,
            targetQuestions = null,
            answeredCount = answered,
            accuracyPercent = accuracyPercent,
            avgTimeSec = avgTimeSec,
            fastestTimeSec = attempts.minOfOrNull { it.responseTimeSec },
            slowestTimeSec = attempts.maxOfOrNull { it.responseTimeSec },
            xpEarned = state.sessionXp + if (passed) 30 else 0,
            passed = passed,
            timestampMs = System.currentTimeMillis(),
            delayedFacts = delayedFacts,
        )

        if (answered > 0) {
            val unlocked = repository.recordSession(
                result = result,
                attempts = attempts,
                sessionMaxStreak = state.maxStreak,
            )
            _newlyUnlockedBadges.value = unlocked
            refreshHomeState()
        }

        _latestResult.value = result
        _balloonState.update {
            it.copy(
                isRunning = false,
                isFinished = true,
                result = result,
            )
        }
    }

    fun stopAllTimers() {
        writtenTimerJob?.cancel()
        writtenStopwatchJob?.cancel()
        oralTimerJob?.cancel()
        oralStopwatchJob?.cancel()
        balloonTimerJob?.cancel()
        balloonLoopJob?.cancel()
    }

    override fun onCleared() {
        stopAllTimers()
        super.onCleared()
    }
}
