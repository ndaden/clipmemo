package com.danstudios.reelnotes.domain.util

import com.danstudios.reelnotes.domain.model.IngredientItem
import kotlin.math.abs
import kotlin.math.round

object PortionScaler {

    private val SERVINGS_NUMBER_REGEX = Regex("""(\d+(?:[.,]\d+)?)""")
    private val FRACTION_REGEX = Regex("""^\s*(\d+)\s*/\s*(\d+)\s*$""")
    private val MIXED_FRACTION_REGEX = Regex("""^\s*(\d+)\s+(\d+)\s*/\s*(\d+)\s*$""")
    private val RANGE_REGEX = Regex("""^\s*(\d+(?:[.,]\d+)?)\s*[-–àto]+\s*(\d+(?:[.,]\d+)?)\s*$""", RegexOption.IGNORE_CASE)

    private val UNICODE_FRACTIONS = mapOf(
        '½' to 0.5,
        '⅓' to (1.0 / 3.0),
        '⅔' to (2.0 / 3.0),
        '¼' to 0.25,
        '¾' to 0.75,
        '⅛' to 0.125
    )

    fun parseBaseServings(rawServings: String?): Int {
        if (rawServings.isNullOrBlank()) return 1
        val match = SERVINGS_NUMBER_REGEX.find(rawServings) ?: return 1
        val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 1
        return value.toInt().coerceIn(1, 50)
    }

    fun parseAmount(rawAmount: String?): Double? {
        if (rawAmount.isNullOrBlank()) return null
        var trimmed = rawAmount.trim()

        // Replace unicode fractions (e.g. "1 ½" or "½")
        for ((ch, fracVal) in UNICODE_FRACTIONS) {
            if (trimmed.contains(ch)) {
                val prefix = trimmed.substringBefore(ch).trim()
                val whole = if (prefix.isEmpty()) 0.0 else prefix.replace(',', '.').toDoubleOrNull() ?: return null
                return whole + fracVal
            }
        }

        MIXED_FRACTION_REGEX.matchEntire(trimmed)?.let { m ->
            val whole = m.groupValues[1].toDoubleOrNull() ?: return null
            val num = m.groupValues[2].toDoubleOrNull() ?: return null
            val den = m.groupValues[3].toDoubleOrNull() ?: return null
            if (den != 0.0) return whole + (num / den)
        }

        FRACTION_REGEX.matchEntire(trimmed)?.let { m ->
            val num = m.groupValues[1].toDoubleOrNull() ?: return null
            val den = m.groupValues[2].toDoubleOrNull() ?: return null
            if (den != 0.0) return num / den
        }

        return trimmed.replace(',', '.').toDoubleOrNull()
    }

    fun formatScaledNumber(value: Double, useComma: Boolean = false): String {
        if (value <= 0.0) return "0"
        val roundedInt = round(value)
        if (abs(value - roundedInt) < 0.03) {
            return roundedInt.toLong().toString()
        }

        // Friendly common culinary fractions when < 10
        val whole = value.toLong()
        val frac = value - whole
        if (whole < 10) {
            val fractionStr = when {
                abs(frac - 0.25) < 0.04 -> "1/4"
                abs(frac - 0.333) < 0.04 -> "1/3"
                abs(frac - 0.5) < 0.04 -> "1/2"
                abs(frac - 0.666) < 0.04 -> "2/3"
                abs(frac - 0.75) < 0.04 -> "3/4"
                else -> null
            }
            if (fractionStr != null && whole == 0L) {
                return fractionStr
            }
        }

        val oneDecimal = round(value * 10.0) / 10.0
        val str = if (abs(oneDecimal - round(oneDecimal)) < 0.01) {
            round(oneDecimal).toLong().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", oneDecimal)
        }
        return if (useComma) str.replace('.', ',') else str
    }

    fun scaleAmountString(rawAmount: String?, factor: Double, useComma: Boolean = false): String? {
        if (rawAmount.isNullOrBlank()) return rawAmount
        if (abs(factor - 1.0) < 0.001) return rawAmount

        val trimmed = rawAmount.trim()
        RANGE_REGEX.matchEntire(trimmed)?.let { m ->
            val low = m.groupValues[1].replace(',', '.').toDoubleOrNull()
            val high = m.groupValues[2].replace(',', '.').toDoubleOrNull()
            if (low != null && high != null) {
                return "${formatScaledNumber(low * factor, useComma)}-${formatScaledNumber(high * factor, useComma)}"
            }
        }

        val parsed = parseAmount(trimmed) ?: return rawAmount
        return formatScaledNumber(parsed * factor, useComma)
    }

    fun scaleIngredients(
        ingredients: List<IngredientItem>,
        baseServings: Int,
        targetServings: Int,
        useComma: Boolean = false
    ): List<IngredientItem> {
        val safeBase = baseServings.coerceAtLeast(1)
        val safeTarget = targetServings.coerceAtLeast(1)
        if (safeBase == safeTarget) return ingredients
        val factor = safeTarget.toDouble() / safeBase.toDouble()

        return ingredients.map { item ->
            val scaledAmount = scaleAmountString(item.amount, factor, useComma)
            // Smart unit upgrade: e.g. >= 1000 g -> kg, >= 1000 ml -> L
            val numericScaled = parseAmount(scaledAmount)
            val unitLower = item.unit?.trim()?.lowercase()
            if (numericScaled != null && numericScaled >= 1000.0 && (unitLower == "g" || unitLower == "gr")) {
                item.copy(
                    amount = formatScaledNumber(numericScaled / 1000.0, useComma),
                    unit = "kg"
                )
            } else if (numericScaled != null && numericScaled >= 1000.0 && unitLower == "ml") {
                item.copy(
                    amount = formatScaledNumber(numericScaled / 1000.0, useComma),
                    unit = "L"
                )
            } else {
                item.copy(amount = scaledAmount)
            }
        }
    }
}
