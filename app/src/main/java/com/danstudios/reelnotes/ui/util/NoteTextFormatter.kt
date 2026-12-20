package com.danstudios.reelnotes.ui.util

/**
 * Formats and localizes structured note metadata strings for UI display.
 */
object NoteTextFormatter {

    private val SERVING_UNIT_REGEX = Regex("""^\s*(\d+(?:[.,-]\d+)?)\s*(personnes?|servings?|pers\.?)\s*$""", RegexOption.IGNORE_CASE)

    fun formatServings(
        rawServings: String,
        isFrench: Boolean,
        formatTemplate: (String) -> String
    ): String {
        val trimmed = rawServings.trim()
        if (trimmed.isEmpty()) return ""

        val unitMatch = SERVING_UNIT_REGEX.find(trimmed)
        val numericStr = unitMatch?.groupValues?.get(1) ?: if (trimmed.none { it.isLetter() }) trimmed else null
        if (numericStr != null) {
            val numericVal = numericStr.replace(',', '.').toDoubleOrNull()
            if (numericVal == 1.0) {
                return if (isFrench) "1 personne" else "1 serving"
            }
            return formatTemplate(numericStr)
        }

        return trimmed
    }
}
