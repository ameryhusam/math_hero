package com.example.domain

import kotlin.math.roundToInt

enum class AppUserMode(
    val id: String,
    val arabicTitle: String,
    val arabicSubtitle: String,
) {
    STUDENT(
        id = "student",
        arabicTitle = "وضع الطالب",
        arabicSubtitle = "اختبار ذاتي وتسميع صوتي دون إظهار الإجابات",
    ),
    TEACHER(
        id = "teacher",
        arabicTitle = "وضع المعلم / المشرف",
        arabicSubtitle = "إشراف وتقييم التسميع بالتحقق من الحل وضبط شروط المسابقة دون إظهار النواتج",
    );

    companion object {
        fun fromId(id: String?): AppUserMode =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: STUDENT
    }
}

enum class GameMode(
    val id: String,
    val arabicTitle: String,
    val targetQuestions: Int?,
    val durationSeconds: Int?,
    val isOralFirstTrack: Boolean = false,
) {
    ORAL_STAGE_1(
        id = "oral_stage_1",
        arabicTitle = "الاختبار الشفهي: 10 مسائل",
        targetQuestions = 10,
        durationSeconds = 60,
        isOralFirstTrack = true,
    ),
    ORAL_STAGE_2(
        id = "oral_stage_2",
        arabicTitle = "الاختبار الشفهي: 20 مسألة",
        targetQuestions = 20,
        durationSeconds = 60,
        isOralFirstTrack = true,
    ),
    ORAL_STAGE_3(
        id = "oral_stage_3",
        arabicTitle = "الاختبار الشفهي: 30 مسألة",
        targetQuestions = 30,
        durationSeconds = 60,
        isOralFirstTrack = true,
    ),
    STAGE_1(
        id = "stage_1",
        arabicTitle = "المرحلة الأولى الكتابية (10 مسائل)",
        targetQuestions = 10,
        durationSeconds = 60,
    ),
    STAGE_2(
        id = "stage_2",
        arabicTitle = "المرحلة الثانية الكتابية (20 مسألة)",
        targetQuestions = 20,
        durationSeconds = 60,
    ),
    STAGE_3(
        id = "stage_3",
        arabicTitle = "المرحلة الثالثة الكتابية (30 مسألة)",
        targetQuestions = 30,
        durationSeconds = 60,
    ),
    ADAPTIVE_TRAINING(
        id = "adaptive_training",
        arabicTitle = "التدريب الذكي للأخطاء والبطء",
        targetQuestions = null,
        durationSeconds = null,
    ),
    BALLOON_POP(
        id = "balloon_pop",
        arabicTitle = "لعبة تفجير البالونات السريعة",
        targetQuestions = null,
        durationSeconds = 60,
    ),
    PRACTICE(
        id = "practice",
        arabicTitle = "التدريب الحر المفتوح",
        targetQuestions = null,
        durationSeconds = null,
    ),
    ORAL_CHALLENGE(
        id = "oral_challenge",
        arabicTitle = "التحدي الشفهي النهائي (5 جداول ثم أسئلة عشوائية)",
        targetQuestions = 60,
        durationSeconds = 60,
        isOralFirstTrack = true,
    );

    val isWrittenTimedStage: Boolean
        get() = this == STAGE_1 || this == STAGE_2 || this == STAGE_3

    val isTimedChallengeStage: Boolean
        get() = isWrittenTimedStage ||
            this == ORAL_STAGE_1 ||
            this == ORAL_STAGE_2 ||
            this == ORAL_STAGE_3

    companion object {
        fun fromId(id: String): GameMode =
            entries.firstOrNull { it.id == id } ?: PRACTICE
    }
}

enum class SpeedTier(val arabicLabel: String, val xpBonus: Int) {
    LIGHTNING("سرعة برق ⚡", 20),
    FAST("سريع 🚀", 15),
    DELAYED("يحتاج تسريع 🐢", 5);

    companion object {
        fun classify(responseTimeMs: Long, delayThresholdMs: Long): SpeedTier {
            val lightningCutoff = (delayThresholdMs * 0.55f).toLong().coerceAtLeast(1400L)
            return when {
                responseTimeMs <= lightningCutoff -> LIGHTNING
                responseTimeMs <= delayThresholdMs -> FAST
                else -> DELAYED
            }
        }
    }
}

enum class PatternStatus(val arabicLabel: String) {
    UNSEEN("جديد"),
    NEEDS_WORK("يحتاج مراجعة"),
    DELAYED("بطء في التذكر"),
    FAST("سريع"),
    MASTERED("متقن ⚡"),
}

enum class QuestionReason(val arabicBadge: String) {
    STAGE_RANDOM("تحدي المسابقة"),
    PREVIOUS_ERROR("مراجعة خطأ سابق"),
    SLOW_PATTERN("تسريع نمط بطيء"),
    TABLE_FOCUS("تدريب الجدول المختار"),
    NEW_FACT("استكشاف جديد"),
}

data class MultiplicationQuestion(
    val a: Int,
    val b: Int,
    val reason: QuestionReason = QuestionReason.STAGE_RANDOM,
) {
    val answer: Int get() = a * b
    val key: String get() = canonicalFactKey(a, b)
}

fun canonicalFactKey(a: Int, b: Int): String {
    val min = minOf(a, b)
    val max = maxOf(a, b)
    return "${min}x${max}"
}

fun toArabicDigits(value: String): String {
    val sb = StringBuilder(value.length)
    for (ch in value) {
        sb.append(
            when (ch) {
                '0' -> '٠'
                '1' -> '١'
                '2' -> '٢'
                '3' -> '٣'
                '4' -> '٤'
                '5' -> '٥'
                '6' -> '٦'
                '7' -> '٧'
                '8' -> '٨'
                '9' -> '٩'
                else -> ch
            }
        )
    }
    return sb.toString()
}

data class FactStat(
    val a: Int,
    val b: Int,
    val attempts: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val totalTimeMs: Long = 0L,
    val bestTimeMs: Long? = null,
    val lastTimeMs: Long? = null,
    val lastWrong: Boolean = false,
    val firstTimeMs: Long? = null,
) {
    val key: String get() = canonicalFactKey(a, b)

    val avgTimeMs: Long
        get() = if (attempts > 0) totalTimeMs / attempts else 0L

    val avgTimeSec: Float
        get() = avgTimeMs / 1000f

    val accuracyPercent: Int
        get() = if (attempts > 0) ((correctCount * 100f) / attempts).toInt() else 0

    val speedImprovementPercent: Int
        get() {
            val first = firstTimeMs ?: return 0
            val last = lastTimeMs ?: return 0
            if (attempts < 2 || first <= 0L) return 0
            return (((first - last) * 100f) / first).roundToInt().coerceIn(-100, 95)
        }

    fun isDelayed(delayThresholdMs: Long): Boolean =
        attempts > 0 && avgTimeMs > delayThresholdMs

    fun status(delayThresholdMs: Long): PatternStatus = when {
        attempts == 0 -> PatternStatus.UNSEEN
        lastWrong || accuracyPercent < 80 -> PatternStatus.NEEDS_WORK
        avgTimeMs > delayThresholdMs -> PatternStatus.DELAYED
        avgTimeMs <= (delayThresholdMs * 0.6f).toLong().coerceAtLeast(1600L) && correctCount >= 2 ->
            PatternStatus.MASTERED
        else -> PatternStatus.FAST
    }
}

data class TableSummary(
    val table: Int,
    val attempts: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val avgTimeMs: Long,
    val status: PatternStatus,
    val masteryPercent: Int = 0,
    val speedImprovementPercent: Int = 0,
    val baselineAvgTimeMs: Long = 0L,
    val latestAvgTimeMs: Long = 0L,
) {
    val avgTimeSec: Float get() = avgTimeMs / 1000f
    val accuracyPercent: Int
        get() = if (attempts > 0) ((correctCount * 100f) / attempts).toInt() else 0
}

data class SessionAttempt(
    val a: Int,
    val b: Int,
    val userAnswer: Int?,
    val isCorrect: Boolean,
    val responseTimeMs: Long,
    val speedTier: SpeedTier,
    val usedVoice: Boolean = false,
) {
    val expectedAnswer: Int get() = a * b
    val responseTimeSec: Float get() = responseTimeMs / 1000f
}

data class DelayedFactReview(
    val a: Int,
    val b: Int,
    val responseTimeSec: Float,
    val wasWrong: Boolean,
)

data class SessionResult(
    val id: String,
    val studentName: String,
    val mode: GameMode,
    val correctCount: Int,
    val wrongCount: Int,
    val targetQuestions: Int?,
    val answeredCount: Int,
    val accuracyPercent: Int,
    val avgTimeSec: Float,
    val fastestTimeSec: Float?,
    val slowestTimeSec: Float?,
    val xpEarned: Int,
    val passed: Boolean,
    val timestampMs: Long,
    val delayedFacts: List<DelayedFactReview> = emptyList(),
    val elapsedTimeSec: Float? = null,
)

enum class KnightRank(val title: String, val minXp: Int, val nextXp: Int?) {
    APPRENTICE("فارس مبتدئ", 0, 150),
    SPEED_SEEKER("فارس سريع", 150, 450),
    TABLE_CHAMPION("بطل الجداول", 450, 1000),
    PYTHAGORAS_KNIGHT("فارس فيثاغورث الذهبي", 1000, null);

    companion object {
        fun fromXp(xp: Int): KnightRank =
            entries.lastOrNull { xp >= it.minXp } ?: APPRENTICE
    }
}

enum class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
) {
    FIRST_STEP("first_step", "الخطوة الأولى", "أكمل أول جولة تدريب أو اختبار", "🌟"),
    LIGHTNING_MIND("lightning_mind", "بديهة البرق", "متوسط سرعة أقل من 1.5 ثانية في جولة", "⚡"),
    STREAK_10("streak_10", "سلسلة العشرة", "أجب 10 مسائل صحيحة متتالية", "🔥"),
    BALLOON_HUNTER("balloon_hunter", "قناص البالونات", "فجّر 15 بالونة صحيحة في جولة واحدة", "🎈"),
    ORAL_KNIGHT("oral_knight", "فارس الشفهي", "اجتز اختباراً شفهياً سريعاً", "🎙️"),
    STAGE_1_STAR("stage_1_star", "بطل 10 مسائل", "اجتز المرحلة الكتابية الأولى", "🥉"),
    STAGE_2_STAR("stage_2_star", "بطل 20 مسألة", "اجتز المرحلة الكتابية الثانية", "🥈"),
    STAGE_3_STAR("stage_3_star", "بطل 30 مسألة", "اجتز المرحلة الكتابية الثالثة", "🥇"),
    FINAL_ORAL_CROWN("final_oral_crown", "تاج فيثاغورث", "اجتز التحدي الشفهي النهائي (5 جداول/دقيقة)", "👑");

    companion object {
        fun fromId(id: String): AchievementBadge? =
            entries.firstOrNull { it.id == id }
    }
}

data class StageEquivalentTarget(
    val questionCount: Int,
    val paperSeconds: Int,
    val oralTargetTotalSeconds: Int,
    val oralTargetPerQuestionSec: Float,
)

data class DailyProgressRecord(
    val dateKey: String,
    val sessionsCount: Int = 0,
    val questionsAnswered: Int = 0,
    val correctCount: Int = 0,
    val totalTimeMs: Long = 0L,
    val xpEarned: Int = 0,
    val dailyGoalQuestions: Int = 20,
) {
    val accuracyPercent: Int
        get() = if (questionsAnswered > 0) ((correctCount * 100f) / questionsAnswered).toInt() else 0

    val avgTimeSec: Float
        get() = if (questionsAnswered > 0) (totalTimeMs.toFloat() / questionsAnswered) / 1000f else 0f

    val dailyGoalProgressPercent: Int
        get() = ((questionsAnswered * 100f) / dailyGoalQuestions.coerceAtLeast(1)).toInt().coerceIn(0, 100)
}

data class FactImprovementHighlight(
    val a: Int,
    val b: Int,
    val firstTimeSec: Float,
    val latestTimeSec: Float,
    val improvementPercent: Int,
)

data class ReadinessReport(
    val achievementPercent: Int,
    val competitionReadinessPercent: Int,
    val winProbabilityPercent: Int,
    val improvementDeltaPercent: Int,
    val oralAvgSec: Float,
    val effectivePaperAvgSec: Float,
    val handwritingMarginSec: Float,
    val recommendedFocusTables: List<Int>,
    val stageEquivalents: List<StageEquivalentTarget>,
    val personalizedMessage: String,
    val readinessSummaryLabel: String,
    val overallSpeedImprovementPercent: Int = 0,
    val appImpactVerdict: String = "",
    val topImprovedFacts: List<FactImprovementHighlight> = emptyList(),
)
