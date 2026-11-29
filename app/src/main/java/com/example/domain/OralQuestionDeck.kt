package com.example.domain

import kotlin.random.Random

/**
 * A shuffled deck of the 78 unique multiplication facts from tables 1..12.
 *
 * Each canonical fact appears once per cycle. Operand order is randomized when
 * the fact is drawn. A new cycle starts only after all facts have been used,
 * and the previous fact is moved away from the next draw to avoid a boundary repeat.
 */
class OralQuestionDeck(
    private val random: Random = Random.Default,
) {
    private var remaining: MutableList<Pair<Int, Int>> = mutableListOf()

    fun reset() {
        remaining = createShuffledDeck()
    }

    fun next(previous: MultiplicationQuestion? = null): MultiplicationQuestion {
        if (remaining.isEmpty()) {
            remaining = createShuffledDeck()
        }

        if (previous != null && remaining.size > 1) {
            val previousKey = canonicalFactKey(previous.a, previous.b)
            val firstMatchingIndex = remaining.indexOfFirst { (a, b) ->
                canonicalFactKey(a, b) == previousKey
            }
            if (firstMatchingIndex == 0) {
                val replacementIndex = 1
                val first = remaining[0]
                remaining[0] = remaining[replacementIndex]
                remaining[replacementIndex] = first
            }
        }

        val (a, b) = remaining.removeAt(0)
        return MultiplicationQuestion(a = a, b = b, reason = QuestionReason.STAGE_RANDOM)
    }

    private fun createShuffledDeck(): MutableList<Pair<Int, Int>> {
        // A randomized round-robin orientation gives every table 6 or 7
        // appearances as the first factor, while preserving all 78 unique facts.
        val ring = (1..12).shuffled(random)
        val position = IntArray(13)
        ring.forEachIndexed { index, table -> position[table] = index }

        val orientedFacts = (1..12).flatMap { a ->
            (a..12).map { b ->
                if (a == b) {
                    a to b
                } else {
                    val from = position[a]
                    val to = position[b]
                    val distance = (to - from + 12) % 12
                    val first = when {
                        distance in 1..5 -> a
                        distance in 7..11 -> b
                        from < 6 -> a
                        else -> b
                    }
                    if (first == a) a to b else b to a
                }
            }
        }
        return orientedFacts.shuffled(random).toMutableList()
    }
}
