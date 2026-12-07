package com.bestuzheff.foodcounter.domain.model

import kotlin.math.roundToInt

data class Nutrition(
    val kcal: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
) {
    operator fun plus(other: Nutrition): Nutrition = Nutrition(
        kcal = kcal + other.kcal,
        protein = protein + other.protein,
        fat = fat + other.fat,
        carbs = carbs + other.carbs,
    )

    fun times(factor: Double): Nutrition = Nutrition(
        kcal = kcal * factor,
        protein = protein * factor,
        fat = fat * factor,
        carbs = carbs * factor,
    )

    val kcalRounded: Int get() = kcal.roundToInt()

    companion object {
        val ZERO = Nutrition(0.0, 0.0, 0.0, 0.0)
    }
}

fun List<Nutrition>.sumNutrition(): Nutrition = fold(Nutrition.ZERO) { acc, item -> acc + item }
