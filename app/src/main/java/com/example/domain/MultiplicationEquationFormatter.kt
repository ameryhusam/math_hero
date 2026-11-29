package com.example.domain

/**
 * Formats a multiplication expression as an LTR-isolated run.
 *
 * Arabic screens are RTL, but arithmetic notation must retain the conventional
 * operand order: ٤ × ٥ = ٢٠. Unicode directional isolates prevent the surrounding
 * RTL paragraph from moving the result to the beginning of the expression.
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
    return "\u2066$expression\u2069"
}
