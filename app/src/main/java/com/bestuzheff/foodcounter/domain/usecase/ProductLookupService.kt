package com.bestuzheff.foodcounter.domain.usecase

import com.bestuzheff.foodcounter.data.remote.deepseek.AiAvailability
import com.bestuzheff.foodcounter.data.remote.deepseek.AiLookupResult
import com.bestuzheff.foodcounter.data.remote.deepseek.DeepSeekProductSource
import com.bestuzheff.foodcounter.data.remote.off.OffProductSource
import com.bestuzheff.foodcounter.data.repository.ProductRepository
import com.bestuzheff.foodcounter.domain.model.Product
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

sealed interface LookupResult {
    data class Found(
        val product: Product,
        val local: Boolean,
        val notes: String? = null,
    ) : LookupResult

    data class NotFound(
        val aiAvailable: Boolean,
        val message: String? = null,
    ) : LookupResult
}

@Singleton
class ProductLookupService @Inject constructor(
    private val products: ProductRepository,
    private val offSource: OffProductSource,
    private val aiSource: DeepSeekProductSource,
) {
    suspend fun lookupByBarcode(barcode: String, allowAi: Boolean): LookupResult {
        products.findByBarcode(barcode)?.let { product ->
            products.markUsed(product.id)
            return LookupResult.Found(product = product, local = true)
        }

        val offProduct = withTimeoutOrNull(OFF_TIMEOUT_MS) {
            runCatching { offSource.lookup(barcode) }.getOrNull()
        }
        if (offProduct != null) {
            return LookupResult.Found(product = offProduct, local = false)
        }

        if (!allowAi) {
            return LookupResult.NotFound(aiAvailable = aiSource.availability() == AiAvailability.Ready)
        }

        return when (val result = aiSource.lookupByBarcode(barcode)) {
            is AiLookupResult.Found -> LookupResult.Found(
                product = result.product,
                local = false,
                notes = result.notes,
            )
            is AiLookupResult.NotFound -> LookupResult.NotFound(
                aiAvailable = true,
                message = result.message,
            )
        }
    }

    suspend fun lookupByName(name: String): LookupResult =
        when (val result = aiSource.lookupByName(name)) {
            is AiLookupResult.Found -> LookupResult.Found(
                product = result.product,
                local = false,
                notes = result.notes,
            )
            is AiLookupResult.NotFound -> LookupResult.NotFound(
                aiAvailable = true,
                message = result.message,
            )
        }

    suspend fun aiAvailability(): AiAvailability = aiSource.availability()

    private companion object {
        const val OFF_TIMEOUT_MS = 8_000L
    }
}
