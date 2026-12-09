package com.danstudios.reelnotes.domain.util

import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.ShoppingItem
import java.text.Normalizer

object ShoppingListAggregator {

    fun normalizeIngredientKey(name: String): String {
        val clean = Normalizer.normalize(name.trim().lowercase(), Normalizer.Form.NFD)
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        // Basic singularization for French/English trailing 's' (except short words like "jus", "riz")
        return if (clean.length > 4 && clean.endsWith("s") && !clean.endsWith("us")) {
            clean.removeSuffix("s")
        } else {
            clean
        }
    }

    fun normalizeUnit(unit: String?): String {
        val u = unit?.trim()?.lowercase().orEmpty()
        return when (u) {
            "gr", "gramme", "grammes", "gram", "grams" -> "g"
            "kilogramme", "kilogrammes" -> "kg"
            "millilitre", "millilitres" -> "ml"
            "litre", "litres" -> "l"
            "cas", "c.a.s", "cuillère à soupe", "cuillères à soupe" -> "c. à soupe"
            "cac", "c.a.c", "cuillère à café", "cuillères à café" -> "c. à café"
            else -> u
        }
    }

    data class MergeResult(
        val toUpdate: List<ShoppingItem>,
        val toInsert: List<ShoppingItem>
    )

    /**
     * Merges new ingredients from a recipe into existing unchecked shopping list items.
     * Sums numeric amounts when ingredient name and normalized unit match.
     */
    fun mergeIngredients(
        existingItems: List<ShoppingItem>,
        newIngredients: List<IngredientItem>,
        sourceNoteId: Long?,
        sourceNoteTitle: String?,
        useComma: Boolean = false
    ): MergeResult {
        val uncheckedPool = existingItems.filter { !it.isChecked }.toMutableList()
        val updatedById = linkedMapOf<Long, ShoppingItem>()
        val pendingInserts = mutableListOf<ShoppingItem>()

        for (ing in newIngredients) {
            if (ing.name.isBlank() || ing.isChecked) continue
            val ingKey = normalizeIngredientKey(ing.name)
            val ingUnitNorm = normalizeUnit(ing.unit)
            val ingAmountNum = PortionScaler.parseAmount(ing.amount)

            // 1. Check against already queued inserts first
            val matchingInsertIdx = pendingInserts.indexOfFirst {
                normalizeIngredientKey(it.name) == ingKey && normalizeUnit(it.unit) == ingUnitNorm
            }
            if (matchingInsertIdx != -1) {
                val current = pendingInserts[matchingInsertIdx]
                val curNum = PortionScaler.parseAmount(current.amount)
                if (curNum != null && ingAmountNum != null) {
                    val sumStr = PortionScaler.formatScaledNumber(curNum + ingAmountNum, useComma)
                    pendingInserts[matchingInsertIdx] = current.copy(
                        amount = sumStr,
                        sourceNoteTitle = combineSourceTitles(current.sourceNoteTitle, sourceNoteTitle)
                    )
                    continue
                } else if (current.amount.isNullOrBlank() && ing.amount.isNullOrBlank()) {
                    continue
                }
            }

            // 2. Check against existing unchecked DB items
            val matchingExistingIdx = uncheckedPool.indexOfFirst {
                normalizeIngredientKey(it.name) == ingKey && normalizeUnit(it.unit) == ingUnitNorm
            }
            if (matchingExistingIdx != -1) {
                val existing = uncheckedPool[matchingExistingIdx]
                val exNum = PortionScaler.parseAmount(existing.amount)
                if (exNum != null && ingAmountNum != null) {
                    val merged = existing.copy(
                        amount = PortionScaler.formatScaledNumber(exNum + ingAmountNum, useComma),
                        sourceNoteTitle = combineSourceTitles(existing.sourceNoteTitle, sourceNoteTitle)
                    )
                    uncheckedPool[matchingExistingIdx] = merged
                    updatedById[merged.id] = merged
                    continue
                } else if (existing.amount.isNullOrBlank() && ing.amount.isNullOrBlank()) {
                    val merged = existing.copy(
                        sourceNoteTitle = combineSourceTitles(existing.sourceNoteTitle, sourceNoteTitle)
                    )
                    uncheckedPool[matchingExistingIdx] = merged
                    updatedById[merged.id] = merged
                    continue
                }
            }

            pendingInserts.add(
                ShoppingItem(
                    name = ing.name.trim(),
                    amount = ing.amount?.trim()?.takeIf { it.isNotEmpty() },
                    unit = ing.unit?.trim()?.takeIf { it.isNotEmpty() },
                    sourceNoteId = sourceNoteId,
                    sourceNoteTitle = sourceNoteTitle
                )
            )
        }

        return MergeResult(
            toUpdate = updatedById.values.toList(),
            toInsert = pendingInserts
        )
    }

    private fun combineSourceTitles(first: String?, second: String?): String? {
        if (first.isNullOrBlank()) return second
        if (second.isNullOrBlank()) return first
        val parts = first.split(" • ").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        parts.add(second.trim())
        return parts.joinToString(" • ")
    }
}
