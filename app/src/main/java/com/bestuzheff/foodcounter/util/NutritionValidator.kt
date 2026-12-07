package com.bestuzheff.foodcounter.util

import com.bestuzheff.foodcounter.domain.model.Nutrition
import kotlin.math.abs

object NutritionValidator {

    /**
     * Проверяет, что калории примерно сходятся с БЖУ.
     * Допуск намеренно широкий: 40%, потому что в реальных этикетках
     * углеводы могут включать клетчатку, а калории округляться.
     */
    fun isConsistent(nutrition: Nutrition): Boolean {
        if (nutrition.kcal < 20.0) return true
        val calculated = 4.0 * nutrition.protein + 9.0 * nutrition.fat + 4.0 * nutrition.carbs
        return abs(calculated - nutrition.kcal) / nutrition.kcal <= 0.4
    }

    fun inReasonableRange(nutrition: Nutrition): Boolean =
        nutrition.kcal in 0.0..900.0 &&
            nutrition.protein in 0.0..100.0 &&
            nutrition.fat in 0.0..100.0 &&
            nutrition.carbs in 0.0..100.0
}
