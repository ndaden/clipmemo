package com.danstudios.reelnotes.domain.util

import com.danstudios.reelnotes.domain.model.IngredientItem
import kotlin.math.roundToInt

/**
 * Converts US/Imperial cooking measurements (cups, oz, lb, tbsp, tsp, °F)
 * into clean Metric / French culinary units (g, ml, c. à soupe, c. à café, °C).
 */
object UnitConverter {

    private val FAHRENHEIT_REGEX = Regex("""(\d{3})\s*(?:°\s*F|degrees?\s+fahrenheit)\b""", RegexOption.IGNORE_CASE)

    // Approximate density in grams per 1 US cup (240 ml)
    private val DRY_CUP_GRAMS: List<Pair<List<String>, Double>> = listOf(
        listOf("farine", "flour") to 120.0,
        listOf("sucre glace", "powdered sugar", "icing sugar") to 120.0,
        listOf("sucre brun", "cassonade", "brown sugar") to 210.0,
        listOf("sucre", "sugar") to 200.0,
        listOf("beurre", "butter") to 227.0,
        listOf("riz", "rice") to 185.0,
        listOf("avoine", "flocons", "oats") to 90.0,
        listOf("cacao", "cocoa") to 85.0,
        listOf("parmesan", "fromage râpé", "shredded cheese", "cheese") to 100.0,
        listOf("pépites", "chocolat", "chocolate chips") to 170.0,
        listOf("miel", "sirop", "honey", "maple") to 340.0
    )

    fun toMetricIngredient(item: IngredientItem, isFrench: Boolean = true): IngredientItem {
        val rawUnit = item.unit?.trim().orEmpty()
        if (rawUnit.isEmpty()) return item
        val amountVal = PortionScaler.parseAmount(item.amount) ?: return item
        val lowerUnit = rawUnit.lowercase()
        val lowerName = item.name.lowercase()

        return when (lowerUnit) {
            "cup", "cups", "tasse", "tasses" -> {
                val dryMatch = DRY_CUP_GRAMS.firstOrNull { (keywords, _) ->
                    keywords.any { lowerName.contains(it) }
                }
                if (dryMatch != null) {
                    val grams = roundToNearest5(amountVal * dryMatch.second)
                    item.copy(amount = grams.toString(), unit = "g")
                } else {
                    val ml = roundToNearest5(amountVal * 240.0)
                    item.copy(amount = ml.toString(), unit = "ml")
                }
            }
            "oz", "ounce", "ounces" -> {
                val grams = roundToNearest5(amountVal * 28.35)
                item.copy(amount = grams.toString(), unit = "g")
            }
            "fl oz", "fl. oz", "fluid ounce", "fluid ounces" -> {
                val ml = roundToNearest5(amountVal * 29.57)
                item.copy(amount = ml.toString(), unit = "ml")
            }
            "lb", "lbs", "pound", "pounds" -> {
                val grams = roundToNearest5(amountVal * 453.6)
                if (grams >= 1000) {
                    item.copy(
                        amount = PortionScaler.formatScaledNumber(grams / 1000.0, useComma = isFrench),
                        unit = "kg"
                    )
                } else {
                    item.copy(amount = grams.toString(), unit = "g")
                }
            }
            "tbsp", "tablespoon", "tablespoons" -> {
                if (isFrench) item.copy(unit = "c. à soupe") else item
            }
            "tsp", "teaspoon", "teaspoons" -> {
                if (isFrench) item.copy(unit = "c. à café") else item
            }
            else -> item
        }
    }

    fun convertFahrenheitInText(text: String): String {
        return FAHRENHEIT_REGEX.replace(text) { match ->
            val f = match.groupValues[1].toIntOrNull() ?: return@replace match.value
            // Standard culinary oven table first, otherwise rounded to nearest 5°C
            val cRounded = when (f) {
                300 -> 150
                325 -> 165
                350 -> 180
                375 -> 190
                400 -> 200
                425 -> 220
                450 -> 230
                else -> (((f - 32) * 5.0 / 9.0) / 5.0).roundToInt() * 5
            }
            "${cRounded}°C"
        }
    }

    private fun roundToNearest5(value: Double): Int {
        if (value < 15.0) return value.roundToInt().coerceAtLeast(1)
        return ((value / 5.0).roundToInt() * 5).coerceAtLeast(5)
    }
}
