package com.danstudios.reelnotes.domain.util

import com.danstudios.reelnotes.domain.model.IngredientItem
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

object PortionScaler {

    enum class RoundingKind {
        INDIVISIBLE,
        HALF_UNIT,
        SPOON,
        WEIGHT_VOLUME,
        FIXED,
        DEFAULT
    }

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

    private val FIXED_KEYWORDS = listOf(
        "pincée", "pincee", "pinch", "trait", "dash", "drizzle", "filet",
        "selon le goût", "selon le gout", "au goût", "au gout", "to taste",
        "quelques", "some", "qb", "qsp"
    )

    private val SPOON_KEYWORDS = listOf(
        "c. à soupe", "c. a soupe", "c.à.s", "càs", "cas", "cuillère à soupe", "cuillere a soupe",
        "c. à café", "c. a cafe", "c.à.c", "càc", "cac", "cuillère à café", "cuillere a cafe",
        "cuillère", "cuillere", "tbsp", "tablespoon", "tsp", "teaspoon"
    )

    private val INDIVISIBLE_UNIT_KEYWORDS = listOf(
        "gousse", "clove", "sachet", "packet", "boîte", "boite", "can", "conserve",
        "pot", "tranche", "slice", "feuille", "sheet", "boule", "ball", "cube", "brin", "sprig"
    )

    private val INDIVISIBLE_NAME_KEYWORDS = listOf(
        "oeuf", "œuf", "egg", "yaourt", "yogurt", "gousse d'ail", "gousses d'ail", "garlic clove",
        "sachet", "bouillon cube", "cube de bouillon"
    )

    private val HALF_UNIT_NAME_KEYWORDS = listOf(
        "oignon", "onion", "échalote", "echalote", "shallot",
        "citron", "lemon", "lime", "orange", "pomme", "apple",
        "poire", "pear", "banane", "banana", "avocat", "avocado",
        "tomate", "tomato", "carotte", "carrot", "courgette", "zucchini",
        "aubergine", "eggplant", "poivron", "bell pepper", "concombre", "cucumber"
    )

    fun classifyIngredient(item: IngredientItem): RoundingKind {
        val unitLower = item.unit?.trim()?.lowercase().orEmpty()
        val nameLower = item.name.trim().lowercase()
        val amountLower = item.amount?.trim()?.lowercase().orEmpty()

        if (FIXED_KEYWORDS.any { unitLower.contains(it) || amountLower.contains(it) }) {
            return RoundingKind.FIXED
        }
        if (SPOON_KEYWORDS.any { unitLower.contains(it) }) {
            return RoundingKind.SPOON
        }
        if (unitLower == "g" || unitLower == "gr" || unitLower == "gramme" || unitLower == "grammes" ||
            unitLower == "gram" || unitLower == "grams" || unitLower == "ml" || unitLower == "cl"
        ) {
            return RoundingKind.WEIGHT_VOLUME
        }
        if (INDIVISIBLE_UNIT_KEYWORDS.any { unitLower.contains(it) }) {
            return RoundingKind.INDIVISIBLE
        }
        if (INDIVISIBLE_NAME_KEYWORDS.any { nameLower.contains(it) }) {
            return RoundingKind.INDIVISIBLE
        }
        if (HALF_UNIT_NAME_KEYWORDS.any { nameLower.contains(it) }) {
            return RoundingKind.HALF_UNIT
        }
        return RoundingKind.DEFAULT
    }

    fun parseBaseServings(rawServings: String?): Int {
        if (rawServings.isNullOrBlank()) return 1
        val match = SERVINGS_NUMBER_REGEX.find(rawServings) ?: return 1
        val value = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 1
        return value.toInt().coerceIn(1, 50)
    }

    fun parseAmount(rawAmount: String?): Double? {
        if (rawAmount.isNullOrBlank()) return null
        val trimmed = rawAmount.trim()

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

        // Friendly culinary fractions (including mixed fractions like "1 ½" or "2 ¼")
        val whole = value.toLong()
        val frac = value - whole
        if (whole < 10) {
            val unicodeFrac = when {
                abs(frac - 0.25) < 0.05 -> "¼"
                abs(frac - 0.333) < 0.05 -> "⅓"
                abs(frac - 0.5) < 0.05 -> "½"
                abs(frac - 0.666) < 0.05 -> "⅔"
                abs(frac - 0.75) < 0.05 -> "¾"
                else -> null
            }
            if (unicodeFrac != null) {
                return if (whole == 0L) unicodeFrac else "$whole $unicodeFrac"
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

    private fun applyCulinaryRounding(value: Double, kind: RoundingKind, useComma: Boolean): String {
        if (value <= 0.0) return "0"
        return when (kind) {
            RoundingKind.INDIVISIBLE -> {
                val rounded = max(1L, round(value).toLong())
                rounded.toString()
            }
            RoundingKind.HALF_UNIT -> {
                val roundedHalf = max(0.5, round(value * 2.0) / 2.0)
                formatScaledNumber(roundedHalf, useComma)
            }
            RoundingKind.SPOON -> {
                val roundedQuarter = max(0.25, round(value * 4.0) / 4.0)
                formatScaledNumber(roundedQuarter, useComma)
            }
            RoundingKind.WEIGHT_VOLUME -> {
                val rounded = when {
                    value < 20.0 -> max(1.0, round(value))
                    value <= 100.0 -> round(value / 5.0) * 5.0
                    else -> round(value / 10.0) * 10.0
                }
                rounded.toLong().toString()
            }
            RoundingKind.FIXED -> formatScaledNumber(value, useComma)
            RoundingKind.DEFAULT -> formatScaledNumber(value, useComma)
        }
    }

    fun scaleAmountString(
        rawAmount: String?,
        factor: Double,
        useComma: Boolean = false,
        kind: RoundingKind = RoundingKind.DEFAULT
    ): String? {
        if (rawAmount.isNullOrBlank()) return rawAmount
        if (abs(factor - 1.0) < 0.001 || kind == RoundingKind.FIXED) return rawAmount

        val trimmed = rawAmount.trim()
        RANGE_REGEX.matchEntire(trimmed)?.let { m ->
            val low = m.groupValues[1].replace(',', '.').toDoubleOrNull()
            val high = m.groupValues[2].replace(',', '.').toDoubleOrNull()
            if (low != null && high != null) {
                return "${applyCulinaryRounding(low * factor, kind, useComma)}-${applyCulinaryRounding(high * factor, kind, useComma)}"
            }
        }

        val parsed = parseAmount(trimmed) ?: return rawAmount
        return applyCulinaryRounding(parsed * factor, kind, useComma)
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
            val kind = classifyIngredient(item)
            if (kind == RoundingKind.FIXED) return@map item

            val rawNum = parseAmount(item.amount)
            val unitLower = item.unit?.trim()?.lowercase()
            if (rawNum != null) {
                val rawScaled = rawNum * factor
                // Smart unit upgrade: e.g. >= 1000 g -> kg, >= 1000 ml -> L
                if (rawScaled >= 1000.0 && (unitLower == "g" || unitLower == "gr")) {
                    return@map item.copy(
                        amount = formatScaledNumber(rawScaled / 1000.0, useComma),
                        unit = "kg"
                    )
                } else if (rawScaled >= 1000.0 && unitLower == "ml") {
                    return@map item.copy(
                        amount = formatScaledNumber(rawScaled / 1000.0, useComma),
                        unit = "L"
                    )
                }
            }

            val scaledAmount = scaleAmountString(item.amount, factor, useComma, kind)
            item.copy(amount = scaledAmount)
        }
    }
}
