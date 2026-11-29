package com.example.domain

import kotlin.math.roundToInt

/**
 * Evaluates competition readiness, win probability, improvement delta, and paper-vs-oral
 * time equivalency (accounting for the physical handwriting time on paper exams).
 */
object ReadinessAssessmentEngine {

    private const val TOTAL_UNIQUE_FACTS = 78

    fun buildReport(
        studentName: String,
        factStats: Map<String, FactStat>,
        sessionResults: List<SessionResult>,
        passedStages: Set<GameMode>,
        handwritingMarginMs: Long,
        delayThresholdMs: Long,
        stageConfigs: List<Pair<Int, Int>> = listOf(10 to 60, 20 to 60, 30 to 60),
        excludeTableOne: Boolean = true,
    ): ReadinessReport {
        val handwritingSec = handwritingMarginMs / 1000f
        val stageEquivalents = stageConfigs.map { (count, paperSeconds) ->
            val totalMarginSec = (count * handwritingSec).roundToInt()
            val oralTargetSec = (paperSeconds - totalMarginSec).coerceAtLeast(10)
            val perQuestionOralSec = oralTargetSec.toFloat() / count.coerceAtLeast(1)
            StageEquivalentTarget(
                questionCount = count,
                paperSeconds = paperSeconds,
                oralTargetTotalSeconds = oralTargetSec,
                oralTargetPerQuestionSec = perQuestionOralSec,
            )
        }

        val minFactor = if (excludeTableOne) 2 else 1
        val totalUniqueFacts = if (excludeTableOne) 66 else TOTAL_UNIQUE_FACTS
        val practicedFacts = factStats.values.filter { it.attempts > 0 && it.a >= minFactor && it.b >= minFactor }
        val masteredOrFastCount = practicedFacts.count {
            val status = it.status(delayThresholdMs)
            status == PatternStatus.MASTERED || status == PatternStatus.FAST
        }
        val overallAccuracy = if (practicedFacts.isNotEmpty()) {
            val totalCorrect = practicedFacts.sumOf { it.correctCount }
            val totalAttempts = practicedFacts.sumOf { it.attempts }.coerceAtLeast(1)
            (totalCorrect * 100f / totalAttempts)
        } else 0f

        val oralAvgSec = if (practicedFacts.isNotEmpty()) {
            val totalMs = practicedFacts.sumOf { it.totalTimeMs }
            val totalAttempts = practicedFacts.sumOf { it.attempts }.coerceAtLeast(1)
            (totalMs.toFloat() / totalAttempts) / 1000f
        } else 0f

        val effectivePaperAvgSec = if (oralAvgSec > 0f) oralAvgSec + handwritingSec else 0f

        val coverageScore = (masteredOrFastCount.toFloat() / totalUniqueFacts).coerceIn(0f, 1f) * 55f
        val accuracyScore = (overallAccuracy / 100f).coerceIn(0f, 1f) * 25f
        val stageMilestones = listOf(
            GameMode.ORAL_STAGE_1,
            GameMode.ORAL_STAGE_2,
            GameMode.ORAL_STAGE_3,
            GameMode.STAGE_1,
            GameMode.STAGE_2,
            GameMode.STAGE_3,
            GameMode.ORAL_CHALLENGE,
        ).count { it in passedStages }
        val milestoneScore = (stageMilestones / 7f) * 20f
        val achievementPercent = if (practicedFacts.isEmpty() && sessionResults.isEmpty()) {
            0
        } else {
            (coverageScore + accuracyScore + milestoneScore).roundToInt().coerceIn(5, 100)
        }

        val stage3Target = stageConfigs.lastOrNull() ?: (30 to 60)
        val stage3PaperSecPerQ = stage3Target.second.toFloat() / stage3Target.first.coerceAtLeast(1)
        val speedReadinessRatio = if (effectivePaperAvgSec > 0f) {
            (stage3PaperSecPerQ / effectivePaperAvgSec).coerceIn(0f, 1.15f).coerceAtMost(1f)
        } else 0f
        val competitionReadinessPercent = if (practicedFacts.isEmpty()) {
            0
        } else {
            (
                (overallAccuracy / 100f) * 45f +
                    speedReadinessRatio * 35f +
                    (stageMilestones / 7f) * 20f
                ).roundToInt().coerceIn(5, 100)
        }

        val recentSessions = sessionResults.take(5)
        val recentPassRate = if (recentSessions.isNotEmpty()) {
            recentSessions.count { it.passed }.toFloat() / recentSessions.size
        } else 0f
        val winProbabilityPercent = if (practicedFacts.isEmpty() && sessionResults.isEmpty()) {
            0
        } else {
            (
                competitionReadinessPercent * 0.65f +
                    recentPassRate * 25f +
                    (if (GameMode.STAGE_3 in passedStages) 8f else 0f) +
                    (if (GameMode.ORAL_CHALLENGE in passedStages) 5f else 0f)
                ).roundToInt().coerceIn(5, 99)
        }

        val improvementDeltaPercent = computeImprovementDelta(sessionResults)

        val engine = AdaptiveQuestionEngine()
        val summaries = engine.computeTableSummaries(factStats, delayThresholdMs)
        val recommendedFocusTables = summaries
            .filter { it.table >= 2 && it.attempts > 0 }
            .sortedByDescending { summary ->
                summary.wrongCount * 3000L + summary.avgTimeMs
            }
            .filter { it.wrongCount > 0 || (it.avgTimeSec + handwritingSec) > 2.2f }
            .map { it.table }
            .take(3)
            .ifEmpty {
                summaries.filter { it.table >= 2 && it.attempts == 0 }.map { it.table }.take(3)
            }

        val displayName = studentName.trim().ifBlank { "بطل فيثاغورث" }

        val multiAttemptFacts = practicedFacts.filter {
            it.attempts >= 2 && it.firstTimeMs != null && it.lastTimeMs != null && it.firstTimeMs > 0L
        }
        val baselineSumMs = multiAttemptFacts.sumOf { it.firstTimeMs ?: 0L }
        val latestSumMs = multiAttemptFacts.sumOf { it.lastTimeMs ?: 0L }
        val overallSpeedImprovementPercent = if (baselineSumMs > 0L) {
            (((baselineSumMs - latestSumMs) * 100f) / baselineSumMs).roundToInt().coerceIn(-100, 95)
        } else 0

        val topImprovedFacts = multiAttemptFacts
            .filter { (it.firstTimeMs ?: 0L) > (it.lastTimeMs ?: 0L) }
            .sortedByDescending { (it.firstTimeMs ?: 0L) - (it.lastTimeMs ?: 0L) }
            .take(5)
            .map { stat ->
                FactImprovementHighlight(
                    a = stat.a,
                    b = stat.b,
                    firstTimeSec = (stat.firstTimeMs ?: 0L) / 1000f,
                    latestTimeSec = (stat.lastTimeMs ?: 0L) / 1000f,
                    improvementPercent = stat.speedImprovementPercent,
                )
            }

        val appImpactVerdict = when {
            practicedFacts.isEmpty() ->
                "أهلاً يا $displayName! العب جولتين الآن وسأخبرك كم أصبحت أسرع في كل جدول."
            multiAttemptFacts.isEmpty() ->
                "بداية رائعة يا $displayName! أعد التدريب مرة ثانية لنقيس كم ثانية وفّرت في كل مسألة."
            overallSpeedImprovementPercent >= 10 ->
                "نعم! ساعدك التطبيق بشكل واضح يا $displayName — أصبحت أسرع بنسبة +$overallSpeedImprovementPercent% في وقت الإجابة 🎉"
            overallSpeedImprovementPercent > 0 ->
                "تتقدم بثبات يا $displayName! تحسّن وقت إجابتك بنسبة +$overallSpeedImprovementPercent% 🚀"
            else ->
                "واصل التدريب الذكي يا $displayName لتثبيت الحفظ وتسريع وقت الإجابة على الجداول الصعبة 💪"
        }

        val personalizedMessage = when {
            practicedFacts.isEmpty() && sessionResults.isEmpty() ->
                "أهلاً يا $displayName! ابدأ بالبالونات الصوتية أو التحدي السريع لتجمع نجومك الأولى ⭐"
            overallSpeedImprovementPercent >= 10 ->
                "رائع يا $displayName! أصبحت أسرع بنسبة +$overallSpeedImprovementPercent%، وجاهزيتك للتحدي $competitionReadinessPercent% 🚀"
            improvementDeltaPercent > 0 ->
                "تحسّنت يا $displayName! ارتفع أداؤك بنسبة +$improvementDeltaPercent%، وجاهزيتك للتحدي $competitionReadinessPercent% ⭐"
            competitionReadinessPercent >= 85 ->
                "أنت نجم فيثاغورث يا $displayName! جاهزيتك للتحدي $competitionReadinessPercent% وفرصتك للفوز بالكأس $winProbabilityPercent% 🏆"
            else ->
                "بطل يا $displayName! جمعت $achievementPercent% من رحلة الإتقان وجاهزيتك $competitionReadinessPercent%."
        }

        val summaryLabel = when {
            competitionReadinessPercent >= 85 -> "مستعد للكأس 🏆"
            competitionReadinessPercent >= 65 -> "بطل متقدّم 🚀"
            competitionReadinessPercent >= 40 -> "يتطوّر بسرعة ⚡"
            practicedFacts.isEmpty() -> "بداية الرحلة 🌟"
            else -> "ينمو كل يوم 🌱"
        }

        return ReadinessReport(
            achievementPercent = achievementPercent,
            competitionReadinessPercent = competitionReadinessPercent,
            winProbabilityPercent = winProbabilityPercent,
            improvementDeltaPercent = improvementDeltaPercent,
            oralAvgSec = oralAvgSec,
            effectivePaperAvgSec = effectivePaperAvgSec,
            handwritingMarginSec = handwritingSec,
            recommendedFocusTables = recommendedFocusTables,
            stageEquivalents = stageEquivalents,
            personalizedMessage = personalizedMessage,
            readinessSummaryLabel = summaryLabel,
            overallSpeedImprovementPercent = overallSpeedImprovementPercent,
            appImpactVerdict = appImpactVerdict,
            topImprovedFacts = topImprovedFacts,
        )
    }

    private fun computeImprovementDelta(results: List<SessionResult>): Int {
        if (results.size < 2) return 0

        // Keep comparison cohorts separate. With fewer than four sessions, compare
        // the newest session against the earlier sessions instead of averaging the
        // newest and oldest sessions together (which dilutes real improvement).
        val recentCount = if (results.size < 4) 1 else 3
        val recent = results.take(recentCount)
        val older = results.drop(recentCount).take(5)
        if (older.isEmpty()) return 0
        val recentAvgAcc = recent.map { it.accuracyPercent }.average()
        val olderAvgAcc = older.map { it.accuracyPercent }.average()
        val accDelta = (recentAvgAcc - olderAvgAcc).roundToInt()
        val recentAvgTime = recent.map { it.avgTimeSec }.average()
        val olderAvgTime = older.map { it.avgTimeSec }.average()
        val speedGain = if (olderAvgTime > 0.0 && recentAvgTime < olderAvgTime) {
            ((olderAvgTime - recentAvgTime) * 5.0).roundToInt().coerceAtMost(15)
        } else 0
        return (accDelta + speedGain).coerceIn(-30, 50)
    }
}
