package com.bestuzheff.foodcounter.data.local

import android.content.Context
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BasicFoodDto(
    val name: String,
    val category: String = "",
    val aliases: List<String> = emptyList(),
    val kcal: Double,
    val protein: Double,
    val fat: Double,
    val carbs: Double,
)

@Singleton
class BasicFoodSeeder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val productDao: ProductDao,
    private val json: Json,
) {
    suspend fun seedIfNeeded() {
        if (productDao.countBasic() > 0) return
        val foods = runCatching {
            context.assets.open(ASSET_NAME).bufferedReader().use { reader ->
                json.decodeFromString<List<BasicFoodDto>>(reader.readText())
            }
        }.getOrElse { return }

        val now = System.currentTimeMillis()
        val entities = foods.map { food ->
            val searchName = buildString {
                append(food.name)
                if (food.aliases.isNotEmpty()) {
                    append(' ')
                    append(food.aliases.joinToString(" "))
                }
                if (food.category.isNotBlank()) {
                    append(' ')
                    append(food.category)
                }
            }.lowercase(Locale.ROOT)

            ProductEntity(
                id = 0,
                barcode = null,
                name = food.name,
                brand = null,
                kcal100 = food.kcal,
                protein100 = food.protein,
                fat100 = food.fat,
                carbs100 = food.carbs,
                source = ProductSource.BASIC.name,
                userEdited = false,
                aiConfidence = null,
                sourceUrl = null,
                imageUrl = null,
                searchName = searchName,
                createdAt = now,
                updatedAt = now,
                lastUsedAt = null,
            )
        }
        if (entities.isNotEmpty()) {
            productDao.insertAll(entities)
        }
    }

    private companion object {
        const val ASSET_NAME = "basic_foods.json"
    }
}
