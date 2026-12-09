package com.danstudios.reelnotes.domain.util

import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.ShoppingItem
import com.danstudios.reelnotes.domain.model.StepItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StepTimerAndShoppingAggregatorTest {

    @Test
    fun `StepTimerDetector extracts minutes seconds and combined hours`() {
        val t1 = StepTimerDetector.detectTimers("Faire cuire les pâtes pendant 10 min dans l'eau bouillante.")
        assertEquals(1, t1.size)
        assertEquals(600, t1[0].totalSeconds)
        assertEquals("10:00", t1[0].displayLabel)

        val t2 = StepTimerDetector.detectTimers("Maintenir la planche pendant 45 secondes puis repos 30s.")
        assertEquals(2, t2.size)
        assertEquals(45, t2[0].totalSeconds)
        assertEquals(30, t2[1].totalSeconds)

        val t3 = StepTimerDetector.detectTimers("Laisser reposer la pâte 1h30 au frais.")
        assertEquals(1, t3.size)
        assertEquals(5400, t3[0].totalSeconds)
        assertEquals("1:30:00", t3[0].displayLabel)
    }

    @Test
    fun `ShoppingListAggregator sums matching ingredients and ignores checked ones`() {
        val existing = listOf(
            ShoppingItem(id = 10L, name = "Pâtes", amount = "200", unit = "g", sourceNoteTitle = "Recette A")
        )
        val incoming = listOf(
            IngredientItem(name = "pâtes", amount = "300", unit = "gr", isChecked = false),
            IngredientItem(name = "ail", amount = "2", unit = "gousses", isChecked = false),
            IngredientItem(name = "sel", amount = "1", unit = "pincée", isChecked = true)
        )

        val result = ShoppingListAggregator.mergeIngredients(
            existingItems = existing,
            newIngredients = incoming,
            sourceNoteId = 2L,
            sourceNoteTitle = "Recette B"
        )

        assertEquals(1, result.toUpdate.size)
        assertEquals("500", result.toUpdate[0].amount)
        assertEquals("Recette A • Recette B", result.toUpdate[0].sourceNoteTitle)

        assertEquals(1, result.toInsert.size)
        assertEquals("ail", result.toInsert[0].name)
    }

    @Test
    fun `TravelPlaceDetector extracts structured Google Maps places from travel reels`() {
        val caption = "Top 3 adresses incontournables à Rome : 1. Trattoria Da Enzo al 29 (Trastevere) pour leurs pâtes carbonara. 2. Sant Eustachio Il Caffè (Panthéon) pour l'espresso."
        val places = TravelPlaceDetector.enrichPlacesIfMissing(
            category = NoteCategory.TRAVEL,
            title = "Top 3 adresses incontournables à Rome",
            rawCaption = caption,
            steps = listOf(StepItem(1, "Visiter la Trattoria Da Enzo al 29")),
            keyTakeaways = emptyList(),
            existingPlaces = emptyList()
        )
        assertEquals(2, places.size)
        assertEquals("Trattoria Da Enzo al 29", places[0].name)
        assertTrue(places[0].addressOrQuery?.contains("Rome") == true)
    }
}
