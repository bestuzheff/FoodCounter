package com.bestuzheff.foodcounter.domain.model

data class Product(
    val id: Long = 0L,
    val barcode: String? = null,
    val name: String,
    val brand: String? = null,
    val kcal100: Double,
    val protein100: Double,
    val fat100: Double,
    val carbs100: Double,
    val source: ProductSource,
    val userEdited: Boolean = false,
    val aiConfidence: Double? = null,
    val sourceUrl: String? = null,
    val imageUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastUsedAt: Long? = null,
) {
    val nutrition100: Nutrition
        get() = Nutrition(kcal100, protein100, fat100, carbs100)

    fun nutritionFor(grams: Double): Nutrition = nutrition100.times(grams / 100.0)
}
