package com.bestuzheff.foodcounter.domain.model

import java.time.LocalTime

enum class MealType(val title: String) {
    BREAKFAST("Завтрак"),
    LUNCH("Обед"),
    DINNER("Ужин"),
    SNACK("Перекус");

    companion object {
        fun forTime(time: LocalTime): MealType = when (time.hour) {
            in 5..10 -> BREAKFAST
            in 11..15 -> LUNCH
            in 16..21 -> DINNER
            else -> SNACK
        }

        fun fromStorage(value: String?): MealType =
            entries.firstOrNull { it.name == value } ?: SNACK
    }
}
