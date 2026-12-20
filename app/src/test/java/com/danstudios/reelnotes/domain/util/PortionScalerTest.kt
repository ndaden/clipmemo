package com.danstudios.reelnotes.domain.util

import com.danstudios.reelnotes.domain.model.IngredientItem
import org.junit.Assert.assertEquals
import org.junit.Test

class PortionScalerTest {

    @Test
    fun `parseBaseServings handles French and English serving strings`() {
        assertEquals(4, PortionScaler.parseBaseServings("4 personnes"))
        assertEquals(2, PortionScaler.parseBaseServings("2 servings"))
        assertEquals(1, PortionScaler.parseBaseServings("1 portion"))
        assertEquals(1, PortionScaler.parseBaseServings(null))
        assertEquals(1, PortionScaler.parseBaseServings(""))
    }

    @Test
    fun `scaleIngredients scales integers fractions and upgrades 1000g or more to kg`() {
        val base = listOf(
            IngredientItem(name = "pâtes", amount = "300", unit = "g"),
            IngredientItem(name = "huile pimentée", amount = "1/2", unit = "c. à soupe"),
            IngredientItem(name = "bouillon", amount = "400", unit = "ml"),
            IngredientItem(name = "sel", amount = "", unit = "")
        )

        val scaled4x = PortionScaler.scaleIngredients(
            ingredients = base,
            baseServings = 1,
            targetServings = 4,
            useComma = true
        )

        assertEquals("1,2", scaled4x[0].amount)
        assertEquals("kg", scaled4x[0].unit)

        assertEquals("2", scaled4x[1].amount)
        assertEquals("c. à soupe", scaled4x[1].unit)

        assertEquals("1,6", scaled4x[2].amount)
        assertEquals("L", scaled4x[2].unit)

        assertEquals("", scaled4x[3].amount)
    }

    @Test
    fun `UnitConverter converts US cups oz lbs and Fahrenheit to Metric French`() {
        val flour = UnitConverter.toMetricIngredient(
            IngredientItem(name = "Farine de blé", amount = "2", unit = "cups"),
            isFrench = true
        )
        assertEquals("240", flour.amount)
        assertEquals("g", flour.unit)

        val milk = UnitConverter.toMetricIngredient(
            IngredientItem(name = "Lait", amount = "1", unit = "cup"),
            isFrench = true
        )
        assertEquals("240", milk.amount)
        assertEquals("ml", milk.unit)

        val stepText = UnitConverter.convertFahrenheitInText("Bake at 350°F for 25 minutes")
        assertEquals("Bake at 180°C for 25 minutes", stepText)
    }

    @Test
    fun `smart culinary rounding avoids awkward decimals like 1_8 egg`() {
        val base = listOf(
            IngredientItem(name = "œufs", amount = "2", unit = ""),
            IngredientItem(name = "ail", amount = "5", unit = "gousses"),
            IngredientItem(name = "oignon", amount = "1", unit = ""),
            IngredientItem(name = "farine", amount = "200", unit = "g"),
            IngredientItem(name = "huile d'olive", amount = "1", unit = "c. à soupe"),
            IngredientItem(name = "sel", amount = "1", unit = "pincée")
        )

        // Factor = 3 / 5 = 0.6 -> raw: 1.2 eggs, 3 cloves, 0.6 onion, 120 g flour, 0.6 tbsp oil, pinch unchanged
        val scaled = PortionScaler.scaleIngredients(base, baseServings = 5, targetServings = 3, useComma = true)
        assertEquals("1", scaled[0].amount)   // 1.2 eggs -> 1
        assertEquals("3", scaled[1].amount)   // 3 cloves -> 3
        assertEquals("½", scaled[2].amount)   // 0.6 onion -> ½
        assertEquals("120", scaled[3].amount) // 120 g -> 120
        assertEquals("½", scaled[4].amount)   // 0.6 tbsp -> ½
        assertEquals("1", scaled[5].amount)   // 1 pinch -> fixed

        // Factor = 9 / 5 = 1.8 -> 1 egg * 1.8 = 1.8 -> 2 eggs (never 1.8!)
        val eggs = listOf(IngredientItem(name = "oeuf", amount = "1", unit = ""))
        assertEquals("2", PortionScaler.scaleIngredients(eggs, baseServings = 5, targetServings = 9, useComma = true)[0].amount)

        // Mixed fraction formatting: 1.5 tbsp -> "1 ½"
        val oil = listOf(IngredientItem(name = "huile", amount = "1", unit = "c. à soupe"))
        assertEquals("1 ½", PortionScaler.scaleIngredients(oil, baseServings = 2, targetServings = 3, useComma = true)[0].amount)

        // Natural weight rounding: 100g * (4/3) = 133.3g -> 130g
        val sugar = listOf(IngredientItem(name = "sucre", amount = "100", unit = "g"))
        assertEquals("130", PortionScaler.scaleIngredients(sugar, baseServings = 3, targetServings = 4, useComma = true)[0].amount)
    }
}
