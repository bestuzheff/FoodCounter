package com.bestuzheff.foodcounter.data.remote.off

import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import javax.inject.Inject
import javax.inject.Singleton

interface OffApi {
    @GET("api/v2/product/{barcode}.json")
    suspend fun getProduct(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = FIELDS,
    ): Response<OffResponse>

    companion object {
        const val FIELDS =
            "code,product_name,product_name_ru,brands,nutriments,serving_size,image_front_small_url"
    }
}

@Serializable
data class OffResponse(
    val code: String? = null,
    val status: Int = 0,
    val product: OffProduct? = null,
)

@Serializable
data class OffProduct(
    @SerialName("product_name") val productName: String? = null,
    @SerialName("product_name_ru") val productNameRu: String? = null,
    val brands: String? = null,
    val nutriments: OffNutriments? = null,
    @SerialName("serving_size") val servingSize: String? = null,
    @SerialName("image_front_small_url") val imageUrl: String? = null,
)

@Serializable
data class OffNutriments(
    @SerialName("energy-kcal_100g") val energyKcal100g: Double? = null,
    @SerialName("energy-kj_100g") val energyKj100g: Double? = null,
    @SerialName("energy_100g") val energy100g: Double? = null,
    @SerialName("proteins_100g") val proteins100g: Double? = null,
    @SerialName("fat_100g") val fat100g: Double? = null,
    @SerialName("carbohydrates_100g") val carbohydrates100g: Double? = null,
)

@Singleton
class OffProductSource @Inject constructor(
    private val api: OffApi,
) {
    suspend fun lookup(barcode: String): Product? {
        val response = runCatching { api.getProduct(barcode) }.getOrNull() ?: return null
        if (!response.isSuccessful) return null
        val payload = response.body() ?: return null
        if (payload.status != 1) return null
        val off = payload.product ?: return null

        val name = off.productNameRu?.trim()?.takeIf { it.isNotEmpty() }
            ?: off.productName?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null

        val nutrients = off.nutriments ?: return null
        val kcal = nutrients.energyKcal100g
            ?: nutrients.energyKj100g?.div(4.184)
            ?: nutrients.energy100g?.div(4.184)
            ?: return null
        val protein = nutrients.proteins100g ?: return null
        val fat = nutrients.fat100g ?: return null
        val carbs = nutrients.carbohydrates100g ?: return null

        val now = System.currentTimeMillis()
        return Product(
            barcode = barcode,
            name = name,
            brand = off.brands?.trim()?.takeIf { it.isNotEmpty() },
            kcal100 = kcal,
            protein100 = protein,
            fat100 = fat,
            carbs100 = carbs,
            source = ProductSource.OFF,
            sourceUrl = "https://world.openfoodfacts.org/product/$barcode",
            imageUrl = off.imageUrl,
            createdAt = now,
            updatedAt = now,
        )
    }
}
