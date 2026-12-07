package com.bestuzheff.foodcounter.domain.model

data class Goals(
    val kcal: Int? = null,
    val protein: Double? = null,
    val fat: Double? = null,
    val carbs: Double? = null,
) {
    val isSet: Boolean
        get() = kcal != null || protein != null || fat != null || carbs != null

    val hasCalories: Boolean get() = kcal != null
}
