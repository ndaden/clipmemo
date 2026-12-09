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
}
