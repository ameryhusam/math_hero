package com.example.domain

data class MemoryTrick(
    val title: String,
    val explanation: String,
    val visualStep: String,
    val tipBadge: String,
)

object MemoryTricksEngine {

    fun getTrick(a: Int, b: Int): MemoryTrick {
        val small = minOf(a, b)
        val large = maxOf(a, b)
        val product = a * b

        // Special memorable rhymes & landmarks first
        if (small == 7 && large == 8) {
            return MemoryTrick(
                title = "سرّ الأرقام المتتالية (5-6-7-8)",
                explanation = "تذكّر العد التصاعدي: 5، 6، 7، 8! الناتج \\u20667 × 8 = 56\\u2069.",
                visualStep = "\\u20667 × 8 = 56\\u2069  |  أو: \\u2066(5 × 8 = 40) + (2 × 8 = 16) = 56\\u2069",
                tipBadge = "حيلة ذهبية ⭐",
            )
        }
        if (small == 6 && large == 6) {
            return MemoryTrick(
                title = "توأم الستة السريع",
                explanation = "اضرب 6 في 5 أولاً ثم أضف 6 واحدة فقط.",
                visualStep = "(6 × 5 = 30) + 6 = 36",
                tipBadge = "مربّع متكرر",
            )
        }
        if (small == 8 && large == 8) {
            return MemoryTrick(
                title = "قفزة الـ 8 × 8",
                explanation = "تذكّر 64 أو اضرب (8 × 10 = 80) واطرح (8 × 2 = 16).",
                visualStep = "80 - 16 = 64  |  أو ضاعف 8 ثلاث مرات: 16 ← 32 ← 64",
                tipBadge = "مضاعفة سريعة",
            )
        }
        if (small == 7 && large == 7) {
            return MemoryTrick(
                title = "حفظ المربّع 7 × 7",
                explanation = "7 × 7 = 49 (أقل من 50 بواحد فقط!).",
                visualStep = "(7 × 5 = 35) + (7 × 2 = 14) = 49",
                tipBadge = "قريب من 50",
            )
        }

        // General table-specific simplification rules
        return when {
            small == 1 -> MemoryTrick(
                title = "قاعدة المرآة (الضرب في 1)",
                explanation = "أي عدد تضربه في 1 يبقى كما هو دون تغيير.",
                visualStep = "$a × $b = $product",
                tipBadge = "سهل جداً",
            )
            small == 10 || large == 10 -> {
                val other = if (a == 10) b else a
                MemoryTrick(
                    title = "قاعدة الصفر (الضرب في 10)",
                    explanation = "ضع صفراً واحداً على يمين العدد $other ليصبح $product.",
                    visualStep = "$other ← ${other}0 = $product",
                    tipBadge = "حيلة الصفر",
                )
            }
            small == 2 -> MemoryTrick(
                title = "المضاعفة (اجمع العدد مع نفسه)",
                explanation = "الضرب في 2 يعني أن تجمع $large مرتين.",
                visualStep = "$large + $large = $product",
                tipBadge = "جمع مكرر",
            )
            small == 5 || large == 5 -> {
                val other = if (a == 5) b else a
                val halfTimesTen = (other * 10) / 2
                MemoryTrick(
                    title = "نصف الضرب في 10 (جدول 5)",
                    explanation = "اضرب $other في 10 (= ${other * 10}) ثم خذ نصفه! آحاد جدول 5 دائماً 0 أو 5.",
                    visualStep = "($other × 10) ÷ 2 = ${other * 10} ÷ 2 = $halfTimesTen",
                    tipBadge = "نصف العشرة",
                )
            }
            small == 9 || large == 9 -> {
                val other = if (a == 9) b else a
                if (other <= 10) {
                    val tens = other - 1
                    val ones = 9 - tens
                    MemoryTrick(
                        title = "حيلة جدول 9 السحرية",
                        explanation = "نقص 1 من $other لتحصل على العشرات ($tens)، ثم أوجد المكمل للرقم 9 ($ones). مجموع الرقمين يساوي 9!",
                        visualStep = "العشرات: $other - 1 = $tens | الآحاد: 9 - $tens = $ones ← $product",
                        tipBadge = "سحر الـ 9 ✨",
                    )
                } else {
                    MemoryTrick(
                        title = "اضرب في 10 واطرح مرة واحدة",
                        explanation = "الضرب في 9 يعني (10 مرات ناقص مرة واحدة).",
                        visualStep = "(10 × $other = ${10 * other}) - $other = $product",
                        tipBadge = "10 - 1",
                    )
                }
            }
            small == 11 || large == 11 -> {
                val other = if (a == 11) b else a
                if (other <= 9) {
                    MemoryTrick(
                        title = "توأم جدول 11",
                        explanation = "كرّر الرقم $other مرتين جنباً إلى جنب!",
                        visualStep = "$other و $other = $product",
                        tipBadge = "تكرار الرقم",
                    )
                } else {
                    MemoryTrick(
                        title = "جزّئ الـ 11 إلى (10 + 1)",
                        explanation = "اضرب $other في 10 ثم أضف $other.",
                        visualStep = "($other × 10 = ${other * 10}) + $other = $product",
                        tipBadge = "تجزئة ذكية",
                    )
                }
            }
            small == 12 || large == 12 -> {
                val other = if (a == 12) b else a
                MemoryTrick(
                    title = "جزّئ الـ 12 إلى (10 + 2)",
                    explanation = "اضرب $other في 10 ثم أضف ضعفه ($other × 2).",
                    visualStep = "(10 × $other = ${10 * other}) + (2 × $other = ${2 * other}) = $product",
                    tipBadge = "10 + 2",
                )
            }
            small == 4 || large == 4 -> {
                val other = if (a == 4) b else a
                MemoryTrick(
                    title = "ضاعف مرتين (جدول 4)",
                    explanation = "اضرب $other × 2 (= ${other * 2}) ثم ضاعف الناتج مرة أخرى!",
                    visualStep = "$other ← ${other * 2} ← $product",
                    tipBadge = "مضاعفة ×2",
                )
            }
            small == 3 -> MemoryTrick(
                title = "ضاعف ثم أضف مرة واحدة (جدول 3)",
                explanation = "احسب ضعف $large (= ${large * 2}) ثم أضف $large واحدة.",
                visualStep = "($large × 2 = ${large * 2}) + $large = $product",
                tipBadge = "ضعف + واحد",
            )
            small == 6 || large == 6 -> {
                val other = if (a == 6) b else a
                if (other % 2 == 0 && other <= 8) {
                    MemoryTrick(
                        title = "سرّ الـ 6 مع الأعداد الزوجية",
                        explanation = "الآحاد هو نفس الرقم ($other) والعشرات هو نصفه (${other / 2})! أو احسب (5 × $other) + $other.",
                        visualStep = "(5 × $other = ${5 * other}) + $other = $product",
                        tipBadge = "حيلة الزوجي",
                    )
                } else {
                    MemoryTrick(
                        title = "ابنِ على جدول 5 السهل",
                        explanation = "تذكّر (5 × $other = ${5 * other}) ثم أضف $other واحدة فقط.",
                        visualStep = "${5 * other} + $other = $product",
                        tipBadge = "5 + 1",
                    )
                }
            }
            small == 7 || large == 7 -> {
                val other = if (a == 7) b else a
                MemoryTrick(
                    title = "جزّئ الـ 7 إلى (5 + 2)",
                    explanation = "اجمع ناتج (5 × $other) مع (2 × $other) بخطوتين سريعتين.",
                    visualStep = "(5 × $other = ${5 * other}) + (2 × $other = ${2 * other}) = $product",
                    tipBadge = "5 + 2",
                )
            }
            else -> {
                // small == 8
                val other = if (a == 8) b else a
                MemoryTrick(
                    title = "ضاعف 3 مرات أو (10 - 2)",
                    explanation = "اضرب $other × 10 (= ${other * 10}) واطرح ضعفه (${other * 2}).",
                    visualStep = "${other * 10} - ${other * 2} = $product",
                    tipBadge = "10 - 2",
                )
            }
        }
    }
}
