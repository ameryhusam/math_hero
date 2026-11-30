package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.AchievementBadge
import com.example.domain.AppUserMode
import com.example.domain.DailyProgressRecord
import com.example.domain.DelayedFactReview
import com.example.domain.FactStat
import com.example.domain.GameMode
import com.example.domain.SessionAttempt
import com.example.domain.SessionResult
import com.example.domain.canonicalFactKey
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

class PythagorasRepository(
    private val prefs: SharedPreferences,
) {
    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    fun getStudentName(): String =
        prefs.getString(KEY_STUDENT_NAME, "") ?: ""

    fun saveStudentName(name: String) {
        prefs.edit().putString(KEY_STUDENT_NAME, name.trim()).apply()
    }

    fun getUserMode(): AppUserMode =
        AppUserMode.fromId(prefs.getString(KEY_USER_MODE, AppUserMode.STUDENT.id))

    fun saveUserMode(mode: AppUserMode) {
        prefs.edit().putString(KEY_USER_MODE, mode.id).apply()
    }

    fun getPassThresholdPercent(): Int =
        prefs.getInt(KEY_PASS_THRESHOLD, DEFAULT_PASS_THRESHOLD_PERCENT).coerceIn(50, 100)

    fun savePassThresholdPercent(percent: Int) {
        prefs.edit().putInt(KEY_PASS_THRESHOLD, percent.coerceIn(50, 100)).apply()
    }

    fun getDelayThresholdMs(): Long =
        prefs.getLong(KEY_DELAY_THRESHOLD_MS, DEFAULT_DELAY_THRESHOLD_MS).coerceIn(1500L, 8000L)

    fun saveDelayThresholdMs(delayMs: Long) {
        prefs.edit().putLong(KEY_DELAY_THRESHOLD_MS, delayMs.coerceIn(1500L, 8000L)).apply()
    }

    fun getHandwritingMarginMs(): Long =
        prefs.getLong(KEY_HANDWRITING_MARGIN_MS, DEFAULT_HANDWRITING_MARGIN_MS).coerceIn(400L, 1500L)

    fun saveHandwritingMarginMs(marginMs: Long) {
        prefs.edit().putLong(KEY_HANDWRITING_MARGIN_MS, marginMs.coerceIn(400L, 1500L)).apply()
    }

    fun getAutoSubmitEnabled(): Boolean =
        prefs.getBoolean(KEY_AUTO_SUBMIT, true)

    fun saveAutoSubmitEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SUBMIT, enabled).apply()
    }

    fun getArabicNumeralsEnabled(): Boolean =
        prefs.getBoolean(KEY_ARABIC_NUMERALS, true)

    fun saveArabicNumeralsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ARABIC_NUMERALS, enabled).apply()
    }

    fun getContinuousVoiceEnabled(): Boolean =
        prefs.getBoolean(KEY_CONTINUOUS_VOICE, true)

    fun saveContinuousVoiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONTINUOUS_VOICE, enabled).apply()
    }

    fun getExcludeTableOneInTraining(): Boolean =
        prefs.getBoolean(KEY_EXCLUDE_TABLE_ONE, true)

    fun saveExcludeTableOneInTraining(exclude: Boolean) {
        prefs.edit().putBoolean(KEY_EXCLUDE_TABLE_ONE, exclude).apply()
    }

    fun getTenPerPageEnabled(): Boolean =
        prefs.getBoolean(KEY_TEN_PER_PAGE, true)

    fun saveTenPerPageEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TEN_PER_PAGE, enabled).apply()
    }

    fun getBalloonMaxCount(): Int =
        prefs.getInt(KEY_BALLOON_MAX_COUNT, DEFAULT_BALLOON_MAX_COUNT)
            .coerceIn(MIN_BALLOON_MAX_COUNT, MAX_BALLOON_MAX_COUNT)

    fun saveBalloonMaxCount(count: Int) {
        prefs.edit().putInt(
            KEY_BALLOON_MAX_COUNT,
            count.coerceIn(MIN_BALLOON_MAX_COUNT, MAX_BALLOON_MAX_COUNT),
        ).apply()
    }

    fun getStageQuestionCount(stageNumber: Int): Int = when (stageNumber) {
        1 -> prefs.getInt(KEY_STAGE_1_Q, 10).coerceIn(5, 40)
        2 -> prefs.getInt(KEY_STAGE_2_Q, 20).coerceIn(10, 50)
        3 -> prefs.getInt(KEY_STAGE_3_Q, 30).coerceIn(15, 60)
        else -> 10
    }

    fun saveStageQuestionCount(stageNumber: Int, count: Int) {
        val key = when (stageNumber) {
            1 -> KEY_STAGE_1_Q
            2 -> KEY_STAGE_2_Q
            3 -> KEY_STAGE_3_Q
            else -> return
        }
        prefs.edit().putInt(key, count.coerceIn(5, 60)).apply()
    }

    fun getStageDurationSeconds(stageNumber: Int): Int = when (stageNumber) {
        1 -> prefs.getInt(KEY_STAGE_1_SEC, 60).coerceIn(20, 180)
        2 -> prefs.getInt(KEY_STAGE_2_SEC, 60).coerceIn(20, 180)
        3 -> prefs.getInt(KEY_STAGE_3_SEC, 60).coerceIn(20, 180)
        else -> 60
    }

    fun saveStageDurationSeconds(stageNumber: Int, seconds: Int) {
        val key = when (stageNumber) {
            1 -> KEY_STAGE_1_SEC
            2 -> KEY_STAGE_2_SEC
            3 -> KEY_STAGE_3_SEC
            else -> return
        }
        prefs.edit().putInt(key, seconds.coerceIn(20, 180)).apply()
    }

    fun resolveTargetQuestions(mode: GameMode): Int? = when (mode) {
        GameMode.STAGE_1, GameMode.ORAL_STAGE_1 -> getStageQuestionCount(1)
        GameMode.STAGE_2, GameMode.ORAL_STAGE_2 -> getStageQuestionCount(2)
        GameMode.STAGE_3, GameMode.ORAL_STAGE_3 -> getStageQuestionCount(3)
        else -> mode.targetQuestions
    }

    fun resolveDurationSeconds(mode: GameMode): Int? = when (mode) {
        GameMode.STAGE_1, GameMode.ORAL_STAGE_1 -> getStageDurationSeconds(1)
        GameMode.STAGE_2, GameMode.ORAL_STAGE_2 -> getStageDurationSeconds(2)
        GameMode.STAGE_3, GameMode.ORAL_STAGE_3 -> getStageDurationSeconds(3)
        else -> mode.durationSeconds
    }

    fun getTotalXp(): Int = prefs.getInt(KEY_TOTAL_XP, 0)

    fun getBestStreak(): Int = prefs.getInt(KEY_BEST_STREAK, 0)

    fun getPassedStages(): Set<GameMode> {
        val raw = prefs.getStringSet(KEY_PASSED_STAGES, emptySet()) ?: emptySet()
        return raw.map { GameMode.fromId(it) }.toSet()
    }

    fun getEarnedBadges(): Set<AchievementBadge> {
        val raw = prefs.getStringSet(KEY_EARNED_BADGES, emptySet()) ?: emptySet()
        return raw.mapNotNull { AchievementBadge.fromId(it) }.toSet()
    }

    fun getFactStats(): Map<String, FactStat> {
        val raw = prefs.getString(KEY_FACT_STATS_V2, null) ?: return emptyMap()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val map = mutableMapOf<String, FactStat>()
            raw.split(RECORD_SEP).filter { it.isNotBlank() }.forEach { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size >= 10) {
                    val key = parts[0]
                    map[key] = FactStat(
                        a = parts[1].toInt(),
                        b = parts[2].toInt(),
                        attempts = parts[3].toInt(),
                        correctCount = parts[4].toInt(),
                        wrongCount = parts[5].toInt(),
                        totalTimeMs = parts[6].toLong(),
                        bestTimeMs = parts[7].toLongOrNull(),
                        lastTimeMs = parts[8].toLongOrNull(),
                        lastWrong = parts[9].toBooleanStrictOrNull() ?: false,
                        firstTimeMs = parts.getOrNull(10)?.toLongOrNull() ?: parts[8].toLongOrNull(),
                    )
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun getDailyProgress(): List<DailyProgressRecord> {
        val raw = prefs.getString(KEY_DAILY_PROGRESS_V1, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            raw.split(RECORD_SEP).filter { it.isNotBlank() }.mapNotNull { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size < 6) return@mapNotNull null
                DailyProgressRecord(
                    dateKey = parts[0],
                    sessionsCount = parts[1].toInt(),
                    questionsAnswered = parts[2].toInt(),
                    correctCount = parts[3].toInt(),
                    totalTimeMs = parts[4].toLong(),
                    xpEarned = parts[5].toInt(),
                )
            }.sortedByDescending { it.dateKey }
        }.getOrDefault(emptyList())
    }

    fun getSessionResults(): List<SessionResult> {
        val raw = prefs.getString(KEY_SESSION_RESULTS_V2, null) ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            raw.split(RECORD_SEP).filter { it.isNotBlank() }.mapNotNull { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size < 15) return@mapNotNull null
                val delayedRaw = parts[14]
                val delayedFacts = if (delayedRaw.isBlank()) {
                    emptyList()
                } else {
                    delayedRaw.split(SUB_RECORD_SEP).filter { it.isNotBlank() }.mapNotNull { d ->
                        val dp = d.split(SUB_FIELD_SEP)
                        if (dp.size >= 4) {
                            DelayedFactReview(
                                a = dp[0].toInt(),
                                b = dp[1].toInt(),
                                responseTimeSec = dp[2].toFloat(),
                                wasWrong = dp[3].toBooleanStrictOrNull() ?: false,
                            )
                        } else null
                    }
                }
                SessionResult(
                    id = unescape(parts[0]),
                    studentName = unescape(parts[1]),
                    mode = GameMode.fromId(parts[2]),
                    correctCount = parts[3].toInt(),
                    wrongCount = parts[4].toInt(),
                    targetQuestions = parts[5].toIntOrNull(),
                    answeredCount = parts[6].toInt(),
                    accuracyPercent = parts[7].toInt(),
                    avgTimeSec = parts[8].toFloat(),
                    fastestTimeSec = parts[9].toFloatOrNull(),
                    slowestTimeSec = parts[10].toFloatOrNull(),
                    xpEarned = parts[11].toInt(),
                    passed = parts[12].toBooleanStrictOrNull() ?: false,
                    timestampMs = parts[13].toLong(),
                    delayedFacts = delayedFacts,
                    elapsedTimeSec = parts.getOrNull(15)?.toFloatOrNull(),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun recordSession(
        result: SessionResult,
        attempts: List<SessionAttempt>,
        sessionMaxStreak: Int,
        dateKey: String = formatDateKey(result.timestampMs),
    ): List<AchievementBadge> {
        val currentStats = getFactStats().toMutableMap()
        for (attempt in attempts) {
            val key = canonicalFactKey(attempt.a, attempt.b)
            val prev = currentStats[key] ?: FactStat(
                a = minOf(attempt.a, attempt.b),
                b = maxOf(attempt.a, attempt.b),
            )
            val updatedBest = if (attempt.isCorrect) {
                listOfNotNull(prev.bestTimeMs, attempt.responseTimeMs).minOrNull()
            } else {
                prev.bestTimeMs
            }
            currentStats[key] = prev.copy(
                attempts = prev.attempts + 1,
                correctCount = prev.correctCount + if (attempt.isCorrect) 1 else 0,
                wrongCount = prev.wrongCount + if (!attempt.isCorrect) 1 else 0,
                totalTimeMs = prev.totalTimeMs + attempt.responseTimeMs,
                bestTimeMs = updatedBest,
                lastTimeMs = attempt.responseTimeMs,
                lastWrong = !attempt.isCorrect,
                firstTimeMs = prev.firstTimeMs ?: attempt.responseTimeMs,
            )
        }

        val serializedStats = currentStats.entries.joinToString(RECORD_SEP) { (key, stat) ->
            listOf(
                key,
                stat.a.toString(),
                stat.b.toString(),
                stat.attempts.toString(),
                stat.correctCount.toString(),
                stat.wrongCount.toString(),
                stat.totalTimeMs.toString(),
                stat.bestTimeMs?.toString() ?: "",
                stat.lastTimeMs?.toString() ?: "",
                stat.lastWrong.toString(),
                stat.firstTimeMs?.toString() ?: "",
            ).joinToString(FIELD_SEP)
        }

        val dailyMap = getDailyProgress().associateBy { it.dateKey }.toMutableMap()
        val prevDaily = dailyMap[dateKey] ?: DailyProgressRecord(dateKey = dateKey)
        val sessionTimeMs = attempts.sumOf { it.responseTimeMs }
        dailyMap[dateKey] = prevDaily.copy(
            sessionsCount = prevDaily.sessionsCount + 1,
            questionsAnswered = prevDaily.questionsAnswered + attempts.size,
            correctCount = prevDaily.correctCount + result.correctCount,
            totalTimeMs = prevDaily.totalTimeMs + sessionTimeMs,
            xpEarned = prevDaily.xpEarned + result.xpEarned,
        )
        val serializedDaily = dailyMap.values
            .sortedByDescending { it.dateKey }
            .joinToString(RECORD_SEP) { d ->
                listOf(
                    d.dateKey,
                    d.sessionsCount.toString(),
                    d.questionsAnswered.toString(),
                    d.correctCount.toString(),
                    d.totalTimeMs.toString(),
                    d.xpEarned.toString(),
                ).joinToString(FIELD_SEP)
            }

        val updatedResults = listOf(result) + getSessionResults()
        val serializedResults = updatedResults.joinToString(RECORD_SEP) { item ->
            val delayedSerialized = item.delayedFacts.joinToString(SUB_RECORD_SEP) { d ->
                listOf(
                    d.a.toString(),
                    d.b.toString(),
                    d.responseTimeSec.toString(),
                    d.wasWrong.toString(),
                ).joinToString(SUB_FIELD_SEP)
            }
            listOf(
                escape(item.id),
                escape(item.studentName),
                item.mode.id,
                item.correctCount.toString(),
                item.wrongCount.toString(),
                item.targetQuestions?.toString() ?: "",
                item.answeredCount.toString(),
                item.accuracyPercent.toString(),
                item.avgTimeSec.toString(),
                item.fastestTimeSec?.toString() ?: "",
                item.slowestTimeSec?.toString() ?: "",
                item.xpEarned.toString(),
                item.passed.toString(),
                item.timestampMs.toString(),
                delayedSerialized,
                item.elapsedTimeSec?.toString() ?: "",
            ).joinToString(FIELD_SEP)
        }

        val updatedPassed = getPassedStages().toMutableSet()
        if (result.passed) {
            updatedPassed.add(result.mode)
        }

        val previousBadges = getEarnedBadges()
        val updatedBadges = previousBadges.toMutableSet()
        if (result.answeredCount > 0) updatedBadges.add(AchievementBadge.FIRST_STEP)
        if (result.answeredCount >= 5 && result.avgTimeSec > 0f && result.avgTimeSec <= 1.5f && result.accuracyPercent >= 80) {
            updatedBadges.add(AchievementBadge.LIGHTNING_MIND)
        }
        if (sessionMaxStreak >= 10) updatedBadges.add(AchievementBadge.STREAK_10)
        if (result.mode == GameMode.BALLOON_POP && result.correctCount >= 15) {
            updatedBadges.add(AchievementBadge.BALLOON_HUNTER)
        }
        if (result.passed && result.mode.isOralFirstTrack && result.mode != GameMode.ORAL_CHALLENGE) {
            updatedBadges.add(AchievementBadge.ORAL_KNIGHT)
        }
        if (GameMode.STAGE_1 in updatedPassed) updatedBadges.add(AchievementBadge.STAGE_1_STAR)
        if (GameMode.STAGE_2 in updatedPassed) updatedBadges.add(AchievementBadge.STAGE_2_STAR)
        if (GameMode.STAGE_3 in updatedPassed) updatedBadges.add(AchievementBadge.STAGE_3_STAR)
        if (GameMode.ORAL_CHALLENGE in updatedPassed) updatedBadges.add(AchievementBadge.FINAL_ORAL_CROWN)

        prefs.edit()
            .putString(KEY_FACT_STATS_V2, serializedStats)
            .putString(KEY_DAILY_PROGRESS_V1, serializedDaily)
            .putString(KEY_SESSION_RESULTS_V2, serializedResults)
            .putInt(KEY_TOTAL_XP, getTotalXp() + result.xpEarned)
            .putInt(KEY_BEST_STREAK, maxOf(getBestStreak(), sessionMaxStreak))
            .putStringSet(KEY_PASSED_STAGES, updatedPassed.map { it.id }.toSet())
            .putStringSet(KEY_EARNED_BADGES, updatedBadges.map { it.id }.toSet())
            .apply()

        return (updatedBadges - previousBadges).toList()
    }

    private fun escape(value: String): String =
        value
            .replace("%", "%25")
            .replace(RECORD_SEP, "%1E")
            .replace(FIELD_SEP, "%1F")

    private fun unescape(value: String): String =
        value
            .replace("%1F", FIELD_SEP)
            .replace("%1E", RECORD_SEP)
            .replace("%25", "%")

    companion object {
        const val PREFS_NAME = "pythagoras_prefs"
        const val DEFAULT_PASS_THRESHOLD_PERCENT = 90
        const val DEFAULT_DELAY_THRESHOLD_MS = 3500L
        const val DEFAULT_HANDWRITING_MARGIN_MS = 800L
        const val DEFAULT_BALLOON_MAX_COUNT = 3
        const val MIN_BALLOON_MAX_COUNT = 1
        const val MAX_BALLOON_MAX_COUNT = 5
        private const val RECORD_SEP = "\u001E"
        private const val FIELD_SEP = "\u001F"
        private const val SUB_RECORD_SEP = ";"
        private const val SUB_FIELD_SEP = ","

        private const val KEY_STUDENT_NAME = "student_name"
        private const val KEY_USER_MODE = "app_user_mode"
        private const val KEY_PASS_THRESHOLD = "pass_threshold_percent"
        private const val KEY_DELAY_THRESHOLD_MS = "delay_threshold_ms"
        private const val KEY_HANDWRITING_MARGIN_MS = "handwriting_margin_ms"
        private const val KEY_AUTO_SUBMIT = "auto_submit_enabled"
        private const val KEY_ARABIC_NUMERALS = "arabic_numerals_enabled"
        private const val KEY_CONTINUOUS_VOICE = "continuous_voice_enabled"
        private const val KEY_EXCLUDE_TABLE_ONE = "exclude_table_one_in_training"
        private const val KEY_TEN_PER_PAGE = "ten_per_page_enabled"
        private const val KEY_BALLOON_MAX_COUNT = "balloon_max_count"
        private const val KEY_STAGE_1_Q = "stage_1_questions"
        private const val KEY_STAGE_2_Q = "stage_2_questions"
        private const val KEY_STAGE_3_Q = "stage_3_questions"
        private const val KEY_STAGE_1_SEC = "stage_1_seconds"
        private const val KEY_STAGE_2_SEC = "stage_2_seconds"
        private const val KEY_STAGE_3_SEC = "stage_3_seconds"
        private const val KEY_FACT_STATS_V2 = "fact_stats_v2"
        private const val KEY_DAILY_PROGRESS_V1 = "daily_progress_v1"
        private const val KEY_SESSION_RESULTS_V2 = "session_results_v2"
        private const val KEY_TOTAL_XP = "total_xp"
        private const val KEY_BEST_STREAK = "best_streak"
        private const val KEY_PASSED_STAGES = "passed_stages"
        private const val KEY_EARNED_BADGES = "earned_badges"

        fun formatDateKey(timestampMs: Long): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Date(timestampMs))
        }

        fun evaluateQualification(
            mode: GameMode,
            correctCount: Int,
            answeredCount: Int,
            passThresholdPercent: Int,
            targetOverride: Int? = null,
        ): Boolean {
            if (answeredCount <= 0 || correctCount <= 0) return false
            val target = targetOverride ?: mode.targetQuestions
                ?: return (correctCount * 100 / answeredCount) >= passThresholdPercent
            val minRequiredCorrect = ceil(target * passThresholdPercent / 100.0).toInt()

            // The oral challenge is time-based: retain the minimum volume needed
            // to make the 60-question target meaningful, then judge accuracy over
            // every answer actually submitted (including answers beyond 60).
            if (mode == GameMode.ORAL_CHALLENGE) {
                return answeredCount >= minRequiredCorrect &&
                    (correctCount * 100 / answeredCount) >= passThresholdPercent
            }
            return answeredCount >= minRequiredCorrect && correctCount >= minRequiredCorrect
        }
    }
}
