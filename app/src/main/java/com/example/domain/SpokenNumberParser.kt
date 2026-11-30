package com.example.domain

/**
 * Parses spoken recognition hypotheses (Arabic words, English words, Eastern Arabic numerals,
 * Western digits, AND full spoken equations like "سبعة ضرب ثمانية يساوي ستة وخمسين")
 * into an integer answer in 1..144.
 */
object SpokenNumberParser {

    private val arabicUnits = mapOf(
        "واحد" to 1, "احد" to 1, "واحده" to 1, "وحده" to 1,
        "اثنان" to 2, "اثنين" to 2, "اتنين" to 2, "اثنتان" to 2, "ثنتين" to 2,
        "ثلاثه" to 3, "ثلاث" to 3, "تلاته" to 3, "تلات" to 3,
        "ربعه" to 4, "اربعه" to 4, "اربع" to 4,
        "خمسه" to 5, "خمس" to 5,
        "سته" to 6, "ست" to 6,
        "سبعه" to 7, "سبع" to 7,
        "ثمانيه" to 8, "ثماني" to 8, "ثمان" to 8, "تمانيه" to 8,
        "تسعه" to 9, "تسع" to 9,
        "عشره" to 10, "عشر" to 10,
        "احدعشر" to 11, "احداشر" to 11, "حداشر" to 11, "احدي عشر" to 11, "احد عشر" to 11,
        "اثنا عشر" to 12, "اثني عشر" to 12, "اتناشر" to 12, "اثنعشر" to 12, "طناشر" to 12,
        "ثلاثه عشر" to 13, "ثلاث عشر" to 13, "تلاتاشر" to 13, "تلطاشر" to 13,
        "اربعه عشر" to 14, "اربع عشر" to 14, "اربعتاشر" to 14,
        "خمسه عشر" to 15, "خمس عشر" to 15, "خمستاشر" to 15,
        "سته عشر" to 16, "ست عشر" to 16, "ستاشر" to 16,
        "سبعه عشر" to 17, "سبع عشر" to 17, "سبعتاشر" to 17,
        "ثمانيه عشر" to 18, "ثماني عشر" to 18, "تمنتاشر" to 18, "تمانتاشر" to 18,
        "تسعه عشر" to 19, "تسع عشر" to 19, "تسعتاشر" to 19,
    )

    private val arabicTens = mapOf(
        "عشرون" to 20, "عشرين" to 20,
        "ثلاثون" to 30, "ثلاثين" to 30, "تلاتين" to 30,
        "اربعون" to 40, "اربعين" to 40,
        "خمسون" to 50, "خمسين" to 50,
        "ستون" to 60, "ستين" to 60,
        "سبعون" to 70, "سبعين" to 70,
        "ثمانون" to 80, "ثمانين" to 80, "تمانين" to 80,
        "تسعون" to 90, "تسعين" to 90,
    )

    private val arabicHundreds = mapOf(
        "مائه" to 100, "مئه" to 100, "ميه" to 100,
    )

    private val englishUnits = mapOf(
        "zero" to 0, "one" to 1, "two" to 2, "three" to 3, "four" to 4,
        "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9,
        "ten" to 10, "eleven" to 11, "twelve" to 12, "thirteen" to 13,
        "fourteen" to 14, "fifteen" to 15, "sixteen" to 16, "seventeen" to 17,
        "eighteen" to 18, "nineteen" to 19,
    )

    private val englishTens = mapOf(
        "twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50,
        "sixty" to 60, "seventy" to 70, "eighty" to 80, "ninety" to 90,
    )

    private val resultSeparators = listOf(
        "يساوي", "تساوي", "الناتج", "النتيجه", "الجواب", "الاجابه", "=", "equals", "equal", "is",
    )

    fun extractBestMatch(hypotheses: List<String>, expectedAnswer: Int? = null): Int? =
        extractBestMatch(hypotheses, setOfNotNull(expectedAnswer))

    fun extractBestMatch(hypotheses: List<String>, expectedAnswers: Set<Int>): Int? {
        val parsed = hypotheses.mapNotNull { parse(it) }
        if (parsed.isEmpty()) return null
        if (expectedAnswers.isNotEmpty()) {
            parsed.firstOrNull { it in expectedAnswers }?.let { return it }
        }
        return parsed.first()
    }

    /**
     * Prevents premature partial-result triggers when a partial spoken prefix
     * (e.g., "أربعة" / 4 or "twenty" / 20) could still continue into another
     * currently expected compound answer (e.g., 24).
     */
    fun isAmbiguousPartialPrefix(candidate: Int, expectedAnswers: Set<Int>): Boolean {
        if (expectedAnswers.size <= 1) return false
        val candidateStr = candidate.toString()
        val isDigitPrefix = expectedAnswers.any { it != candidate && it.toString().startsWith(candidateStr) }
        if (isDigitPrefix) return true
        return when {
            candidate in 1..9 -> expectedAnswers.any {
                it != candidate && it > 10 && (it % 10 == candidate)
            }
            candidate in 20..90 && candidate % 10 == 0 ->
                expectedAnswers.any { it != candidate && it in (candidate + 1)..(candidate + 9) }
            candidate == 100 -> expectedAnswers.any { it in 101..144 }
            else -> false
        }
    }

    fun parse(rawInput: String): Int? {
        val normalized = normalizeArabicAndDigits(rawInput)
        if (normalized.isBlank()) return null

        // If the student spoke the full equation ("7 ضرب 8 يساوي 56"), extract the RHS after separator
        val rhs = extractRightHandSideOfEquation(normalized)

        // 1. Direct digit match (take last number in case full equation was spoken like "7 x 8 56")
        val digitMatches = Regex("\\b(\\d{1,3})\\b").findAll(rhs)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .filter { it in 1..144 }
            .toList()
        if (digitMatches.isNotEmpty()) {
            return digitMatches.last()
        }

        // 2. Try Arabic word phrase parsing on RHS first
        parseArabicWords(rhs)?.takeIf { it in 1..144 }?.let { return it }

        // 3. Try English word phrase parsing on RHS
        parseEnglishWords(rhs)?.takeIf { it in 1..144 }?.let { return it }

        // Fallback: if RHS didn't yield anything, check full normalized string
        if (rhs != normalized) {
            Regex("\\b(\\d{1,3})\\b").findAll(normalized)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it in 1..144 }
                .lastOrNull()
                ?.let { return it }
        }

        return null
    }

    private fun extractRightHandSideOfEquation(normalized: String): String {
        for (sep in resultSeparators) {
            val idx = normalized.lastIndexOf(sep)
            if (idx >= 0) {
                val after = normalized.substring(idx + sep.length).trim()
                if (after.isNotBlank()) return after
            }
        }
        // Handle "7 ضرب 8 56" or "سبعة في ثمانية ستة وخمسون" without explicit "يساوي"
        val multWords = listOf("ضرب", "في", "×", "*", "times")
        for (op in multWords) {
            val idx = normalized.lastIndexOf(op)
            if (idx >= 0) {
                val afterOp = normalized.substring(idx + op.length).trim()
                val tokens = afterOp.split(" ").filter { it.isNotBlank() }
                // First token(s) after "ضرب"/"في" is the second operand; trailing tokens are the answer
                if (tokens.size >= 2) {
                    val maybeTrailing = tokens.drop(1).joinToString(" ")
                    if (maybeTrailing.isNotBlank()) {
                        // Only drop operand if trailing actually parses as a number
                        val trailingDigits = Regex("\\b(\\d{1,3})\\b").find(maybeTrailing)
                        if (trailingDigits != null || parseArabicWords(maybeTrailing) != null || parseEnglishWords(maybeTrailing) != null) {
                            return maybeTrailing
                        }
                    }
                }
            }
        }
        return normalized
    }

    private fun normalizeArabicAndDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input.lowercase()) {
            val mapped = when (ch) {
                '٠', '۰' -> '0'
                '١', '۱' -> '1'
                '٢', '۲' -> '2'
                '٣', '۳' -> '3'
                '٤', '۴' -> '4'
                '٥', '۵' -> '5'
                '٦', '۶' -> '6'
                '٧', '۷' -> '7'
                '٨', '۸' -> '8'
                '٩', '۹' -> '9'
                'أ', 'إ', 'آ' -> 'ا'
                'ى' -> 'ي'
                'ة' -> 'ه'
                '\u0640', '\u064B', '\u064C', '\u064D', '\u064E', '\u064F', '\u0650', '\u0651', '\u0652', '\u0670' -> null
                '-', ',', '،', '.' -> ' '
                else -> ch
            }
            if (mapped != null) sb.append(mapped)
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }

    private fun parseArabicWords(text: String): Int? {
        for ((phrase, value) in arabicUnits) {
            if (text == phrase) return value
        }
        val tokens = text.split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return null

        var total = 0
        var matchedAny = false
        var i = 0
        while (i < tokens.size) {
            if (i + 1 < tokens.size) {
                val pair = "${tokens[i]} ${tokens[i + 1]}".removePrefix("و")
                val teen = arabicUnits[pair]
                if (teen != null) {
                    total += teen
                    matchedAny = true
                    i += 2
                    continue
                }
            }
            val clean = tokens[i].let { if (it.startsWith("و") && it.length > 1) it.substring(1) else it }
            when {
                clean == "و" -> Unit
                arabicHundreds.containsKey(clean) -> {
                    total += arabicHundreds[clean]!!
                    matchedAny = true
                }
                arabicTens.containsKey(clean) -> {
                    total += arabicTens[clean]!!
                    matchedAny = true
                }
                arabicUnits.containsKey(clean) -> {
                    total += arabicUnits[clean]!!
                    matchedAny = true
                }
            }
            i++
        }
        return if (matchedAny && total > 0) total else null
    }

    private fun parseEnglishWords(text: String): Int? {
        val tokens = text.split(" ").filter { it.isNotBlank() && it != "and" }
        var total = 0
        var matchedAny = false
        for (token in tokens) {
            when {
                token == "hundred" -> {
                    total = if (total == 0) 100 else total * 100
                    matchedAny = true
                }
                englishTens.containsKey(token) -> {
                    total += englishTens[token]!!
                    matchedAny = true
                }
                englishUnits.containsKey(token) -> {
                    total += englishUnits[token]!!
                    matchedAny = true
                }
            }
        }
        return if (matchedAny && total > 0) total else null
    }
}
