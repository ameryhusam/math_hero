package com.example

import com.example.data.PythagorasRepository
import com.example.domain.AdaptiveQuestionEngine
import com.example.domain.FactStat
import com.example.domain.GameMode
import com.example.domain.MemoryTricksEngine
import com.example.domain.OralQuestionDeck
import com.example.domain.SpokenNumberParser
import com.example.domain.canonicalFactKey
import com.example.domain.formatMultiplicationEquation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PythagorasDomainTest {

    @Test
    fun `Arabic multiplication equations support right to left direction and layout`() {
        assertEquals(
            "\u2067٤ × ٥ = ٢٠\u2069",
            formatMultiplicationEquation(
                a = 4,
                b = 5,
                result = "٢٠",
                arabicNumeralsEnabled = true,
            ),
        )
    }

    @Test
    fun `Western multiplication equations preserve arithmetic order with RLI`() {
        assertEquals(
            "\u20674 × 5 = 20\u2069",
            formatMultiplicationEquation(
                a = 4,
                b = 5,
                result = "20",
                arabicNumeralsEnabled = false,
            ),
        )
    }

    @Test
    fun `balloon multiplication prompt omits equals and result`() {
        assertEquals(
            "\u2067٤ × ٥\u2069",
            formatMultiplicationEquation(
                a = 4,
                b = 5,
                arabicNumeralsEnabled = true,
                showEquals = false,
            ),
        )
    }


    @Test
    fun `all generated questions stay strictly within 1 to 12 tables`() {
        val engine = AdaptiveQuestionEngine(Random(42))
        var prev = engine.nextQuestion(GameMode.STAGE_1, emptyMap(), 3500L)
        repeat(300) {
            val q = engine.nextQuestion(GameMode.STAGE_3, emptyMap(), 3500L, prev)
            assertTrue(q.a in 1..12)
            assertTrue(q.b in 1..12)
            prev = q
        }
    }

    @Test
    fun `timed competition stages retain table one when training exclusion is enabled`() {
        val engine = AdaptiveQuestionEngine(Random(77))
        val page = engine.generatePage(
            size = 78,
            mode = GameMode.STAGE_3,
            statsByKey = emptyMap(),
            delayThresholdMs = 3500L,
            excludeTableOne = true,
        )

        assertEquals(78, page.size)
        assertEquals(78, page.map { it.key }.distinct().size)
        assertTrue("Timed stages must include table 1", page.any { it.a == 1 || it.b == 1 })
        (1..12).forEach { table ->
            assertTrue("Expected table $table to appear in the full timed-stage pool", page.any { it.a == table || it.b == table })
        }
    }

    @Test
    fun `adaptive engine detects weakest delayed table and prioritizes it`() {
        val engine = AdaptiveQuestionEngine(Random(7))
        val stats = mutableMapOf<String, FactStat>()
        // Make table 7 slow and error-prone, table 2 fast
        for (b in 1..12) {
            stats[canonicalFactKey(2, b)] = FactStat(2, b, attempts = 4, correctCount = 4, totalTimeMs = 4800L)
            stats[canonicalFactKey(7, b)] = FactStat(7, b, attempts = 4, correctCount = 2, wrongCount = 2, totalTimeMs = 24000L, lastWrong = true)
        }

        val weakest = engine.detectWeakestTable(stats, delayThresholdMs = 3500L)
        assertNotNull(weakest)
        assertEquals(7, weakest!!.table)

        var hitTable7 = 0
        repeat(40) {
            val q = engine.nextQuestion(GameMode.ADAPTIVE_TRAINING, stats, 3500L)
            if (q.a == 7 || q.b == 7) hitTable7++
        }
        assertTrue("Expected adaptive engine to strongly prioritize table 7, got $hitTable7/40", hitTable7 >= 25)
    }

    @Test
    fun `qualification rule blocks blank or partial stages`() {
        // 1 correct out of 10 in Stage 1 must NOT pass even though 1/1 answered was right
        assertFalse(PythagorasRepository.evaluateQualification(GameMode.STAGE_1, correctCount = 1, answeredCount = 1, passThresholdPercent = 90))
        // 0 answered must NOT pass
        assertFalse(PythagorasRepository.evaluateQualification(GameMode.STAGE_2, correctCount = 0, answeredCount = 0, passThresholdPercent = 90))
        // 9 out of 10 meets 90%
        assertTrue(PythagorasRepository.evaluateQualification(GameMode.STAGE_1, correctCount = 9, answeredCount = 10, passThresholdPercent = 90))
        // 27 out of 30 meets 90%
        assertTrue(PythagorasRepository.evaluateQualification(GameMode.STAGE_3, correctCount = 27, answeredCount = 30, passThresholdPercent = 90))
        // 26 out of 30 does not meet 90%
        assertFalse(PythagorasRepository.evaluateQualification(GameMode.STAGE_3, correctCount = 26, answeredCount = 30, passThresholdPercent = 90))

        // Oral challenge: at least 54 answers are required, and accuracy is
        // measured against all submitted answers, including attempts beyond 60.
        assertTrue(PythagorasRepository.evaluateQualification(GameMode.ORAL_CHALLENGE, correctCount = 54, answeredCount = 60, passThresholdPercent = 90))
        assertFalse(PythagorasRepository.evaluateQualification(GameMode.ORAL_CHALLENGE, correctCount = 54, answeredCount = 100, passThresholdPercent = 90))
        assertTrue(PythagorasRepository.evaluateQualification(GameMode.ORAL_CHALLENGE, correctCount = 90, answeredCount = 100, passThresholdPercent = 90))
        assertFalse(PythagorasRepository.evaluateQualification(GameMode.ORAL_CHALLENGE, correctCount = 53, answeredCount = 60, passThresholdPercent = 90))
    }

    @Test
    fun `spoken number parser handles Arabic, English, numerals, and full equations`() {
        assertEquals(56, SpokenNumberParser.parse("ستة وخمسون"))
        assertEquals(56, SpokenNumberParser.parse("ستة وخمسين"))
        assertEquals(72, SpokenNumberParser.parse("اثنين وسبعين"))
        assertEquals(56, SpokenNumberParser.parse("fifty six"))
        assertEquals(72, SpokenNumberParser.parse("seventy two"))
        assertEquals(144, SpokenNumberParser.parse("مئة وأربعة وأربعون"))
        assertEquals(48, SpokenNumberParser.parse("٤٨"))
        assertEquals(64, SpokenNumberParser.parse("sixty four"))
        assertEquals(36, SpokenNumberParser.parse("36"))
        assertEquals(56, SpokenNumberParser.parse("سبعة ضرب ثمانية يساوي ستة وخمسون"))
        assertEquals(72, SpokenNumberParser.parse("9 في 8 يساوي 72"))
        assertEquals(42, SpokenNumberParser.parse("six times seven equals forty two"))
        assertEquals(27, SpokenNumberParser.extractBestMatch(listOf("سبعة وعشرون", "اثنان وسبعون"), expectedAnswer = null))
        assertEquals(72, SpokenNumberParser.extractBestMatch(listOf("سبعة وعشرون", "اثنان وسبعون"), expectedAnswer = 72))
        assertEquals("١٢٣٤٥٦٧٨٩٠", com.example.domain.toArabicDigits("1234567890"))
    }

    @Test
    fun `readiness engine calculates handwriting-adjusted oral targets and student message`() {
        val stats = mapOf(
            canonicalFactKey(7, 8) to FactStat(7, 8, attempts = 5, correctCount = 2, wrongCount = 3, totalTimeMs = 22000L, lastWrong = true),
            canonicalFactKey(2, 3) to FactStat(2, 3, attempts = 5, correctCount = 5, wrongCount = 0, totalTimeMs = 5000L, lastWrong = false),
        )
        val report = com.example.domain.ReadinessAssessmentEngine.buildReport(
            studentName = "أحمد",
            factStats = stats,
            sessionResults = emptyList(),
            passedStages = setOf(GameMode.STAGE_1),
            handwritingMarginMs = 800L,
            delayThresholdMs = 3500L,
        )
        val target30 = report.stageEquivalents.first { it.questionCount == 30 }
        assertEquals(36, target30.oralTargetTotalSeconds)
        assertEquals(1.2f, target30.oralTargetPerQuestionSec, 0.01f)
        assertTrue(report.personalizedMessage.contains("أحمد"))
        assertTrue(7 in report.recommendedFocusTables)
    }

    @Test
    fun `memory tricks cover entire 1 to 12 matrix without blanks`() {
        for (a in 1..12) {
            for (b in 1..12) {
                val trick = MemoryTricksEngine.getTrick(a, b)
                assertTrue(trick.title.isNotBlank())
                assertTrue(trick.explanation.isNotBlank())
                assertTrue(trick.visualStep.isNotBlank())
            }
        }
    }

    @Test
    fun `training modes exclude table 1 when excludeTableOne is true and generatePage returns 10`() {
        val engine = AdaptiveQuestionEngine(Random(99))
        val trainingModes = listOf(GameMode.ADAPTIVE_TRAINING, GameMode.PRACTICE, GameMode.BALLOON_POP)
        trainingModes.forEach { mode ->
            val page = engine.generatePage(
                size = 10,
                mode = mode,
                statsByKey = emptyMap(),
                delayThresholdMs = 3500L,
                excludeTableOne = true,
            )
            assertEquals(10, page.size)
            page.forEach { q ->
                assertTrue("Expected a >= 2 in $mode, got ${q.a}", q.a in 2..12)
                assertTrue("Expected b >= 2 in $mode, got ${q.b}", q.b in 2..12)
            }
        }
    }

    @Test
    fun `table summaries compute masteryPercent reflecting coverage, accuracy, and speed`() {
        val engine = AdaptiveQuestionEngine(Random(11))

        // 1) All 12 facts of Table 3 answered accurately & very fast (1.2s) -> 100%
        val fastStats = (1..12).associate { b ->
            canonicalFactKey(3, b) to FactStat(3, b, attempts = 3, correctCount = 3, totalTimeMs = 3600L)
        }
        val fastTable3 = engine.computeTableSummaries(fastStats, delayThresholdMs = 3500L).first { it.table == 3 }
        assertEquals(100, fastTable3.masteryPercent)

        // 2) All 12 facts of Table 8 answered slowly (6.0s) with errors -> low mastery
        val slowStats = (1..12).associate { b ->
            canonicalFactKey(8, b) to FactStat(8, b, attempts = 4, correctCount = 2, wrongCount = 2, totalTimeMs = 24000L, lastWrong = true)
        }
        val slowTable8 = engine.computeTableSummaries(slowStats, delayThresholdMs = 3500L).first { it.table == 8 }
        assertTrue("Slow/error-prone table 8 should have low mastery, got ${slowTable8.masteryPercent}", slowTable8.masteryPercent in 10..45)

        // 3) Only 1 fact of Table 4 practiced quickly -> partial coverage (~8%), unseen Table 9 -> 0%
        val partialStats = mapOf(
            canonicalFactKey(4, 2) to FactStat(4, 2, attempts = 2, correctCount = 2, totalTimeMs = 2000L),
        )
        val partialSummaries = engine.computeTableSummaries(partialStats, delayThresholdMs = 3500L)
        val table4 = partialSummaries.first { it.table == 4 }
        val table9 = partialSummaries.first { it.table == 9 }
        assertTrue("Single-fact table 4 should show partial coverage (~8%), got ${table4.masteryPercent}", table4.masteryPercent in 5..12)
        assertEquals(0, table9.masteryPercent)
    }

    @Test
    fun `generatePage produces 10 distinct canonical facts without duplicates`() {
        val engine = AdaptiveQuestionEngine(Random(123))
        listOf(GameMode.STAGE_1, GameMode.STAGE_3, GameMode.ADAPTIVE_TRAINING, GameMode.PRACTICE).forEach { mode ->
            val page = engine.generatePage(
                size = 10,
                mode = mode,
                statsByKey = emptyMap(),
                delayThresholdMs = 3500L,
                excludeTableOne = true,
            )
            assertEquals(10, page.size)
            val distinctKeys = page.map { it.key }.distinct()
            assertEquals("Expected 10 distinct canonical keys in $mode", 10, distinctKeys.size)
        }
    }

    @Test
    fun `candidate answer generation stays unique and bounded for large option counts`() {
        val engine = AdaptiveQuestionEngine(Random(909))
        val answers = engine.generateCandidateAnswers(a = 12, b = 12, count = 144)

        assertEquals(144, answers.size)
        assertEquals(144, answers.distinct().size)
        assertTrue(144 in answers)
        assertTrue(answers.all { it in 1..144 })
        assertTrue(engine.generateCandidateAnswers(a = 3, b = 4, count = 0).isEmpty())
    }

    @Test
    fun `readiness improvement compares non-overlapping cohorts for short histories`() {
        fun session(id: String, accuracy: Int, averageSeconds: Float) =
            com.example.domain.SessionResult(
                id = id,
                studentName = "طالب",
                mode = GameMode.STAGE_1,
                correctCount = accuracy,
                wrongCount = 100 - accuracy,
                targetQuestions = 100,
                answeredCount = 100,
                accuracyPercent = accuracy,
                avgTimeSec = averageSeconds,
                fastestTimeSec = averageSeconds,
                slowestTimeSec = averageSeconds,
                xpEarned = 0,
                passed = false,
                timestampMs = id.toLong(),
            )

        fun improvement(sessions: List<com.example.domain.SessionResult>): Int =
            com.example.domain.ReadinessAssessmentEngine.buildReport(
                studentName = "طالب",
                factStats = emptyMap(),
                sessionResults = sessions,
                passedStages = emptySet(),
                handwritingMarginMs = 800L,
                delayThresholdMs = 3500L,
            ).improvementDeltaPercent

        // New session: 100% / 2s; previous session: 60% / 4s.
        // Accuracy gain 40 points + speed gain 10 points = 50.
        assertEquals(
            50,
            improvement(
                listOf(
                    session("2", accuracy = 100, averageSeconds = 2f),
                    session("1", accuracy = 60, averageSeconds = 4f),
                ),
            ),
        )

        // New session: 100% / 2s; older cohort averages 70% / 3.5s.
        // Accuracy gain 30 points + speed gain 8 points = 38.
        assertEquals(
            38,
            improvement(
                listOf(
                    session("3", accuracy = 100, averageSeconds = 2f),
                    session("2", accuracy = 80, averageSeconds = 3f),
                    session("1", accuracy = 60, averageSeconds = 4f),
                ),
            ),
        )
    }

    @Test
    fun `readiness engine computes per-fact and per-table speed improvement percentages`() {
        val stats = mapOf(
            canonicalFactKey(7, 8) to FactStat(
                a = 7,
                b = 8,
                attempts = 3,
                correctCount = 3,
                totalTimeMs = 10_000L,
                firstTimeMs = 5000L,
                lastTimeMs = 2000L,
            ),
            canonicalFactKey(6, 7) to FactStat(
                a = 6,
                b = 7,
                attempts = 2,
                correctCount = 2,
                totalTimeMs = 6000L,
                firstTimeMs = 4000L,
                lastTimeMs = 2000L,
            ),
        )
        val report = com.example.domain.ReadinessAssessmentEngine.buildReport(
            studentName = "نورة",
            factStats = stats,
            sessionResults = emptyList(),
            passedStages = emptySet(),
            handwritingMarginMs = 800L,
            delayThresholdMs = 3500L,
        )
        // Baseline sum: 5000 + 4000 = 9000ms; Latest sum: 2000 + 2000 = 4000ms -> (9000-4000)/9000 = 56%
        assertEquals(56, report.overallSpeedImprovementPercent)
        assertTrue(report.appImpactVerdict.contains("نعم! ساعدك التطبيق"))
        assertEquals(2, report.topImprovedFacts.size)
        assertEquals(60, report.topImprovedFacts.first().improvementPercent)

        val table7 = AdaptiveQuestionEngine(Random(1))
            .computeTableSummaries(stats, delayThresholdMs = 3500L)
            .first { it.table == 7 }
        assertEquals(56, table7.speedImprovementPercent)
    }

    @Test
    fun `remediated facts decay priority so unseen and slow facts surface`() {
        val engine = AdaptiveQuestionEngine(Random(5))
        val stats = mutableMapOf<String, FactStat>()
        // Make 2x2 have 1 historical wrong answer long ago, followed by 9 fast correct answers (90% acc, !lastWrong)
        stats[canonicalFactKey(2, 2)] = FactStat(
            a = 2,
            b = 2,
            attempts = 10,
            correctCount = 9,
            wrongCount = 1,
            totalTimeMs = 12_000L,
            lastWrong = false,
        )
        // Make 7x8 currently slow (delayed)
        stats[canonicalFactKey(7, 8)] = FactStat(
            a = 7,
            b = 8,
            attempts = 3,
            correctCount = 3,
            wrongCount = 0,
            totalTimeMs = 18_000L,
            lastWrong = false,
        )

        var slowHits = 0
        var remediatedHits = 0
        repeat(60) {
            val q = engine.nextQuestion(GameMode.ADAPTIVE_TRAINING, stats, delayThresholdMs = 3500L)
            if (q.key == "7x8") slowHits++
            if (q.key == "2x2") remediatedHits++
        }
        assertTrue("Slow fact 7x8 ($slowHits) should strongly outrank remediated 2x2 ($remediatedHits)", slowHits > remediatedHits * 2)
    }

    @Test
    fun `readiness report reaches full coverage across 66 facts when table 1 is excluded`() {
        val stats = mutableMapOf<String, FactStat>()
        for (a in 2..12) {
            for (b in a..12) {
                stats[canonicalFactKey(a, b)] = FactStat(
                    a = a,
                    b = b,
                    attempts = 3,
                    correctCount = 3,
                    wrongCount = 0,
                    totalTimeMs = 3_600L,
                    lastWrong = false,
                )
            }
        }
        val report = com.example.domain.ReadinessAssessmentEngine.buildReport(
            studentName = "بطل",
            factStats = stats,
            sessionResults = emptyList(),
            passedStages = GameMode.entries.toSet(),
            handwritingMarginMs = 800L,
            delayThresholdMs = 3500L,
            excludeTableOne = true,
        )
        assertEquals(100, report.achievementPercent)
    }
    @Test
    fun `oral question deck covers all 78 unique facts evenly before repeating`() {
        val deck = OralQuestionDeck(Random(2026))
        val questions = mutableListOf<com.example.domain.MultiplicationQuestion>()
        repeat(78) {
            questions += deck.next(questions.lastOrNull())
        }

        val canonicalKeys = questions.map { canonicalFactKey(it.a, it.b) }
        assertEquals("A complete cycle must contain each unique fact exactly once", 78, canonicalKeys.distinct().size)

        val operandOccurrences = (1..12).associateWith { factor ->
            questions.count { it.a == factor || it.b == factor }
        }
        (1..12).forEach { factor ->
            assertEquals("Each table must participate in exactly 12 unique facts", 12, operandOccurrences[factor])
        }
        val firstFactorOccurrences = (1..12).associateWith { factor ->
            questions.count { it.a == factor }
        }
        (1..12).forEach { factor ->
            assertTrue(
                "Each table should be selected as the leading factor 6 or 7 times per cycle",
                firstFactorOccurrences.getValue(factor) in 6..7,
            )
        }

        val lastQuestion = questions.last()
        val firstQuestionOfNextCycle = deck.next(lastQuestion)
        assertTrue(firstQuestionOfNextCycle.a in 1..12)
        assertTrue(firstQuestionOfNextCycle.b in 1..12)
        assertFalse(
            "A new cycle must not repeat the previous cycle's final fact immediately",
            canonicalFactKey(lastQuestion.a, lastQuestion.b) ==
                canonicalFactKey(firstQuestionOfNextCycle.a, firstQuestionOfNextCycle.b),
        )
    }

    @Test
    fun `spoken number parser handles haa variants, multi-target matching, and prefix ambiguity`() {
        assertEquals(56, SpokenNumberParser.parse("سته وخمسين"))
        assertEquals(24, SpokenNumberParser.parse("اربعه وعشرين"))
        assertEquals(48, SpokenNumberParser.parse("ثمانيه واربعين"))
        assertEquals(144, SpokenNumberParser.parse("مئه واربعه واربعين"))
        assertEquals(24, SpokenNumberParser.parse("الجواب ٢٤"))

        val targets = setOf(12, 24, 56)
        assertEquals(
            24,
            SpokenNumberParser.extractBestMatch(
                hypotheses = listOf("أربعة", "اربعه وعشرين"),
                expectedAnswers = targets,
            ),
        )
        assertEquals(
            56,
            SpokenNumberParser.extractBestMatch(
                hypotheses = listOf("سته وخمسين"),
                expectedAnswers = targets,
            ),
        )

        assertTrue(SpokenNumberParser.isAmbiguousPartialPrefix(4, setOf(4, 24)))
        assertTrue(SpokenNumberParser.isAmbiguousPartialPrefix(1, setOf(1, 12)))
        assertFalse(SpokenNumberParser.isAmbiguousPartialPrefix(4, setOf(4, 36)))
        assertFalse(SpokenNumberParser.isAmbiguousPartialPrefix(24, setOf(4, 24)))
    }

}
