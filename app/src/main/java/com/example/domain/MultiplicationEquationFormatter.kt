package com.example.domain

/**
 * Formats a multiplication expression supporting Arabic right-to-left direction and layout.
 * Uses Unicode directional isolates (RLI \u2067) so equations flow correctly in RTL Arabic interfaces.
 */
fun formatMultiplicationEquation(
    a: Int,
    b: Int,
    result: String? = null,
    arabicNumeralsEnabled: Boolean,
    showEquals: Boolean = true,
): String {
    val formatDigits: (String) -> String = if (arabicNumeralsEnabled) {
        ::toArabicDigits
    } else {
        { value -> value }
    }
    val left = formatDigits(a.toString())
    val right = formatDigits(b.toString())
    val expression = buildString {
        append(left)
        append(" × ")
        append(right)
        if (showEquals) {
            append(" =")
            result?.let {
                append(' ')
                append(it)
            }
        }
    }
    return "\u2067$expression\u2069"
}

