package com.bestuzheff.foodcounter.domain.model

import com.bestuzheff.foodcounter.util.NutritionValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class NutritionTest {

    private val product = Product(
        name = "Тест",
        kcal100 = 100.0,
        protein100 = 10.0,
        fat100 = 5.0,
        carbs100 = 3.0,
        source = ProductSource.MANUAL,
    )

    @Test
    fun `calculates nutrition for portion`() {
        val nutrition = product.nutritionFor(150.0)
        assertEquals(150.0, nutrition.kcal, 0.001)
        assertEquals(15.0, nutrition.protein, 0.001)
        assertEquals(7.5, nutrition.fat, 0.001)
        assertEquals(4.5, nutrition.carbs, 0.001)
    }

    @Test
    fun `sums nutrition`() {
        val total = listOf(
            product.nutritionFor(100.0),
            product.nutritionFor(50.0),
        ).sumNutrition()
        assertEquals(150.0, total.kcal, 0.001)
        assertEquals(15.0, total.protein, 0.001)
    }

    @Test
    fun `rejects wildly inconsistent macros`() {
        assertFalse(
            NutritionValidator.isConsistent(
                Nutrition(kcal = 500.0, protein = 1.0, fat = 1.0, carbs = 1.0)
            )
        )
        assertTrue(
            NutritionValidator.isConsistent(
                Nutrition(kcal = 100.0, protein = 10.0, fat = 5.0, carbs = 3.0)
            )
        )
    }

    @Test
    fun `validates reasonable ranges`() {
        assertTrue(
            NutritionValidator.inReasonableRange(
                Nutrition(kcal = 100.0, protein = 10.0, fat = 5.0, carbs = 3.0)
            )
        )
        assertFalse(
            NutritionValidator.inReasonableRange(
                Nutrition(kcal = 100.0, protein = 120.0, fat = 5.0, carbs = 3.0)
            )
        )
    }

    @Test
    fun `meal defaults by time of day`() {
        assertEquals(MealType.BREAKFAST, MealType.forTime(LocalTime.of(8, 0)))
        assertEquals(MealType.LUNCH, MealType.forTime(LocalTime.of(13, 0)))
        assertEquals(MealType.DINNER, MealType.forTime(LocalTime.of(19, 0)))
        assertEquals(MealType.SNACK, MealType.forTime(LocalTime.of(23, 30)))
        assertEquals(MealType.SNACK, MealType.forTime(LocalTime.of(3, 0)))
    }
}
