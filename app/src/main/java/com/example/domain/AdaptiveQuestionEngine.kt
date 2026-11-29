package com.example.domain

import kotlin.math.roundToInt
import kotlin.random.Random

class AdaptiveQuestionEngine(
    private val random: Random = Random.Default,
) {
    /**
     * Generates the next question, avoiding exact back-to-back repeats.
     * When [excludeTableOne] is true (default for training), starts from Table 2 (2..12)
     * so trivial 1xN facts do not dilute speed training.
     */
    fun nextQuestion(
        mode: GameMode,
        statsByKey: Map<String, FactStat>,
        delayThresholdMs: Long,
        previousQuestion: MultiplicationQuestion? = null,
        focusTable: Int? = null,
        excludeTableOne: Boolean = true,
        excludeKeys: Set<String> = emptySet(),
    ): MultiplicationQuestion {
        require(focusTable == null || focusTable in 1..12) {
            "focusTable must be null or between 1 and 12"
        }
        // The table-one preference is a training setting, not a competition rule.
        // Timed stages must preserve the full 1..12 curriculum even when training
        // sessions are configured to skip the easiest table.
        val minFactor = if (excludeTableOne && !mode.isTimedChallengeStage) 2 else 1
        if (mode.isTimedChallengeStage && focusTable == null) {
            return generateStageQuestion(
                previousQuestion = previousQuestion,
                minFactor = minFactor,
                excludeKeys = excludeKeys,
            )
        }

        val candidates = buildWeightedCandidates(
            mode = mode,
            statsByKey = statsByKey,
            delayThresholdMs = delayThresholdMs,
            previousQuestion = previousQuestion,
            focusTable = focusTable,
            minFactor = minFactor,
            excludeKeys = excludeKeys,
        ).ifEmpty {
            // If excludeKeys exhausted the pool (e.g. long single-table session), relax excludeKeys
            buildWeightedCandidates(
                mode = mode,
                statsByKey = statsByKey,
                delayThresholdMs = delayThresholdMs,
                previousQuestion = previousQuestion,
                focusTable = focusTable,
                minFactor = minFactor,
                excludeKeys = emptySet(),
            )
        }

        if (candidates.isEmpty()) {
            return generateStageQuestion(previousQuestion, minFactor, emptySet())
        }

        val totalWeight = candidates.sumOf { it.second }
        if (totalWeight <= 0) {
            val chosen = candidates[random.nextInt(candidates.size)].first
            return orientQuestion(chosen, focusTable)
        }

        var roll = random.nextInt(totalWeight)
        for ((question, weight) in candidates) {
            roll -= weight
            if (roll < 0) {
                return orientQuestion(question, focusTable)
            }
        }
        return orientQuestion(candidates.first().first, focusTable)
    }

    private fun buildWeightedCandidates(
        mode: GameMode,
        statsByKey: Map<String, FactStat>,
        delayThresholdMs: Long,
        previousQuestion: MultiplicationQuestion?,
        focusTable: Int?,
        minFactor: Int,
        excludeKeys: Set<String>,
    ): List<Pair<MultiplicationQuestion, Int>> {
        val candidates = mutableListOf<Pair<MultiplicationQuestion, Int>>()
        val aRange = if (focusTable != null) listOf(focusTable) else (minFactor..12).toList()

        for (a in aRange) {
            // When focusTable == null, iterate canonical pairs (b >= a) so non-square facts are not weighted 2x over square facts
            val bStart = if (focusTable != null) minFactor else a
            for (b in bStart..12) {
                if (previousQuestion != null &&
                    ((previousQuestion.a == a && previousQuestion.b == b) ||
                        (previousQuestion.a == b && previousQuestion.b == a))
                ) {
                    continue
                }
                val key = canonicalFactKey(a, b)
                if (key in excludeKeys) continue

                val stat = statsByKey[key]
                val (weight, reason) = scoreCandidate(
                    a = a,
                    b = b,
                    stat = stat,
                    mode = mode,
                    delayThresholdMs = delayThresholdMs,
                    focusTable = focusTable,
                )
                candidates.add(MultiplicationQuestion(a = a, b = b, reason = reason) to weight)
            }
        }
        return candidates
    }

    private fun orientQuestion(
        question: MultiplicationQuestion,
        focusTable: Int?,
    ): MultiplicationQuestion =
        if (focusTable == null && question.a != question.b && random.nextBoolean()) {
            question.copy(a = question.b, b = question.a)
        } else {
            question
        }

    fun generatePage(
        size: Int = 10,
        mode: GameMode,
        statsByKey: Map<String, FactStat>,
        delayThresholdMs: Long,
        focusTable: Int? = null,
        excludeTableOne: Boolean = true,
        initialExcludeKeys: Set<String> = emptySet(),
        initialPreviousQuestion: MultiplicationQuestion? = null,
    ): List<MultiplicationQuestion> {
        val list = mutableListOf<MultiplicationQuestion>()
        val seenKeys = initialExcludeKeys.toMutableSet()
        var prev: MultiplicationQuestion? = initialPreviousQuestion
        repeat(size) {
            val q = nextQuestion(
                mode = mode,
                statsByKey = statsByKey,
                delayThresholdMs = delayThresholdMs,
                previousQuestion = prev,
                focusTable = focusTable,
                excludeTableOne = excludeTableOne,
                excludeKeys = seenKeys,
            )
            list.add(q)
            seenKeys.add(q.key)
            prev = q
        }
        return list
    }

    private fun scoreCandidate(
        a: Int,
        b: Int,
        stat: FactStat?,
        mode: GameMode,
        delayThresholdMs: Long,
        focusTable: Int?,
    ): Pair<Int, QuestionReason> {
        if (focusTable != null) {
            val errorRate = if (stat != null && stat.attempts > 0) {
                stat.wrongCount.toFloat() / stat.attempts
            } else 0f
            val baseWeight = when {
                stat == null || stat.attempts == 0 -> 25
                stat.lastWrong -> 75
                errorRate > 0.15f -> 55
                stat.isDelayed(delayThresholdMs) -> 50
                else -> 12
            }
            val reason = when {
                stat != null && (stat.lastWrong || errorRate > 0.15f) -> QuestionReason.PREVIOUS_ERROR
                stat != null && stat.isDelayed(delayThresholdMs) -> QuestionReason.SLOW_PATTERN
                else -> QuestionReason.TABLE_FOCUS
            }
            return baseWeight to reason
        }

        if (mode == GameMode.ADAPTIVE_TRAINING || mode == GameMode.BALLOON_POP) {
            if (stat == null || stat.attempts == 0) {
                val difficultyBonus = if (a >= 3 && b >= 3) 14 else 6
                return difficultyBonus to QuestionReason.NEW_FACT
            }
            val errorRate = stat.wrongCount.toFloat() / stat.attempts.coerceAtLeast(1)
            val errorWeight = when {
                stat.lastWrong -> 240
                errorRate > 0.15f -> (errorRate * 180f).roundToInt().coerceIn(40, 180)
                else -> 0
            }
            val delayWeight = if (stat.isDelayed(delayThresholdMs)) {
                val excessSeconds = ((stat.avgTimeMs - delayThresholdMs) / 500L).toInt().coerceIn(1, 10)
                160 + excessSeconds * 15
            } else {
                0
            }

            return when {
                errorWeight >= delayWeight && errorWeight > 0 ->
                    (errorWeight + delayWeight / 2) to QuestionReason.PREVIOUS_ERROR
                delayWeight > 0 ->
                    delayWeight to QuestionReason.SLOW_PATTERN
                else -> 2 to QuestionReason.NEW_FACT
            }
        }

        val errorRate = if (stat != null && stat.attempts > 0) {
            stat.wrongCount.toFloat() / stat.attempts
        } else 0f
        return when {
            stat == null || stat.attempts == 0 -> 14 to QuestionReason.NEW_FACT
            stat.lastWrong || errorRate > 0.15f -> 28 to QuestionReason.PREVIOUS_ERROR
            stat.isDelayed(delayThresholdMs) -> 22 to QuestionReason.SLOW_PATTERN
            else -> 8 to QuestionReason.STAGE_RANDOM
        }
    }

    private fun generateStageQuestion(
        previousQuestion: MultiplicationQuestion?,
        minFactor: Int = 1,
        excludeKeys: Set<String> = emptySet(),
    ): MultiplicationQuestion {
        val pool = mutableListOf<MultiplicationQuestion>()
        for (a in minFactor..12) {
            for (b in a..12) {
                val isSameAsPrev = previousQuestion != null &&
                    ((previousQuestion.a == a && previousQuestion.b == b) ||
                        (previousQuestion.a == b && previousQuestion.b == a))
                val key = canonicalFactKey(a, b)
                if (!isSameAsPrev && key !in excludeKeys) {
                    pool.add(MultiplicationQuestion(a = a, b = b, reason = QuestionReason.STAGE_RANDOM))
                }
            }
        }
        if (pool.isNotEmpty()) {
            return orientQuestion(pool[random.nextInt(pool.size)], focusTable = null)
        }
        // Fallback when excludeKeys covered all unique facts in range: avoid back-to-back repeat
        val fallbackPool = mutableListOf<MultiplicationQuestion>()
        for (a in minFactor..12) {
            for (b in a..12) {
                val isSameAsPrev = previousQuestion != null &&
                    ((previousQuestion.a == a && previousQuestion.b == b) ||
                        (previousQuestion.a == b && previousQuestion.b == a))
                if (!isSameAsPrev) {
                    fallbackPool.add(MultiplicationQuestion(a = a, b = b, reason = QuestionReason.STAGE_RANDOM))
                }
            }
        }
        val chosen = if (fallbackPool.isNotEmpty()) {
            fallbackPool[random.nextInt(fallbackPool.size)]
        } else {
            MultiplicationQuestion(a = random.nextInt(maxOf(2, minFactor), 13), b = random.nextInt(maxOf(2, minFactor), 13))
        }
        return orientQuestion(chosen, focusTable = null)
    }

    fun computeTableSummaries(
        statsByKey: Map<String, FactStat>,
        delayThresholdMs: Long,
    ): List<TableSummary> {
        val lightningCutoff = (delayThresholdMs * 0.6f).toLong().coerceAtLeast(1600L)
        return (1..12).map { table ->
            var attempts = 0
            var correct = 0
            var wrong = 0
            var totalTime = 0L
            var hasRecentWrong = false
            var masterySum = 0f
            var baselineTotalMs = 0L
            var latestTotalMs = 0L
            var multiAttemptFacts = 0

            for (other in 1..12) {
                val stat = statsByKey[canonicalFactKey(table, other)]
                if (stat != null && stat.attempts > 0) {
                    attempts += stat.attempts
                    correct += stat.correctCount
                    wrong += stat.wrongCount
                    totalTime += stat.totalTimeMs
                    if (stat.lastWrong) hasRecentWrong = true

                    if (stat.attempts >= 2 && stat.firstTimeMs != null && stat.lastTimeMs != null && stat.firstTimeMs > 0L) {
                        baselineTotalMs += stat.firstTimeMs
                        latestTotalMs += stat.lastTimeMs
                        multiAttemptFacts++
                    }

                    val accScore = stat.correctCount.toFloat() / stat.attempts
                    if (accScore > 0f) {
                        val speedScore = when {
                            stat.avgTimeMs <= lightningCutoff -> 1.0f
                            stat.avgTimeMs <= delayThresholdMs -> 0.85f
                            else -> (delayThresholdMs.toFloat() / stat.avgTimeMs.coerceAtLeast(1L))
                                .coerceIn(0.35f, 0.7f)
                        }
                        val penalty = if (stat.lastWrong) 0.7f else 1.0f
                        masterySum += ((accScore * 0.65f + speedScore * 0.35f) * penalty).coerceIn(0f, 1f)
                    }
                }
            }

            val avgMs = if (attempts > 0) totalTime / attempts else 0L
            val accuracy = if (attempts > 0) (correct * 100f / attempts).toInt() else 0
            val masteryPercent = ((masterySum / 12f) * 100f).toInt().coerceIn(0, 100)
            val baselineAvgMs = if (multiAttemptFacts > 0) baselineTotalMs / multiAttemptFacts else 0L
            val latestAvgMs = if (multiAttemptFacts > 0) latestTotalMs / multiAttemptFacts else 0L
            val speedImpPct = if (baselineTotalMs > 0L) {
                (((baselineTotalMs - latestTotalMs) * 100f) / baselineTotalMs).roundToInt().coerceIn(-100, 95)
            } else 0
            val status = when {
                attempts == 0 -> PatternStatus.UNSEEN
                hasRecentWrong || accuracy < 80 -> PatternStatus.NEEDS_WORK
                avgMs > delayThresholdMs -> PatternStatus.DELAYED
                avgMs <= (delayThresholdMs * 0.6f).toLong().coerceAtLeast(1800L) && correct >= 6 ->
                    PatternStatus.MASTERED
                else -> PatternStatus.FAST
            }

            TableSummary(
                table = table,
                attempts = attempts,
                correctCount = correct,
                wrongCount = wrong,
                avgTimeMs = avgMs,
                status = status,
                masteryPercent = masteryPercent,
                speedImprovementPercent = speedImpPct,
                baselineAvgTimeMs = baselineAvgMs,
                latestAvgTimeMs = latestAvgMs,
            )
        }
    }

    fun detectWeakestTable(
        statsByKey: Map<String, FactStat>,
        delayThresholdMs: Long,
        excludeTableOne: Boolean = true,
    ): TableSummary? {
        return computeTableSummaries(statsByKey, delayThresholdMs)
            .filter {
                (!excludeTableOne || it.table >= 2) &&
                    it.attempts > 0 &&
                    (it.status == PatternStatus.NEEDS_WORK || it.status == PatternStatus.DELAYED)
            }
            .maxByOrNull { summary ->
                summary.wrongCount * 2000L + summary.avgTimeMs
            }
    }

    fun generateCandidateAnswers(a: Int, b: Int, count: Int = 4): List<Int> {
        require(a in 1..12 && b in 1..12) { "Question factors must be between 1 and 12" }
        if (count <= 0) return emptyList()
        val targetCount = count.coerceAtMost(144)
        val correct = a * b
        val candidates = linkedSetOf(correct)
        val nearbyOffsets = listOf(a, -a, b, -b, 1, -1, 2, -2, 10, -10)
        for (offset in nearbyOffsets.shuffled(random)) {
            if (candidates.size >= targetCount) break
            val candidate = correct + offset
            if (candidate in 1..144) {
                candidates.add(candidate)
            }
        }
        // Draw from the full valid answer domain so even unusually large requested
        // option counts terminate instead of getting trapped in a narrow +/-8 range.
        while (candidates.size < targetCount) {
            candidates.add(random.nextInt(1, 145))
        }
        return candidates.toList().shuffled(random)
    }
}
