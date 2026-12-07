package com.bestuzheff.foodcounter.domain.model

import java.time.LocalDate

data class DiaryEntry(
    val id: Long = 0L,
    val date: LocalDate,
    val mealType: MealType,
    val productId: Long?,
    val productName: String,
    val grams: Double,
    val kcal100: Double,
    val protein100: Double,
    val fat100: Double,
    val carbs100: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val nutrition: Nutrition
        get() = Nutrition(kcal100, protein100, fat100, carbs100).times(grams / 100.0)
}
