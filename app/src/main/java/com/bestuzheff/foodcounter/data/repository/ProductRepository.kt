package com.bestuzheff.foodcounter.data.repository

import com.bestuzheff.foodcounter.data.local.ProductDao
import com.bestuzheff.foodcounter.data.local.toDomain
import com.bestuzheff.foodcounter.data.local.toEntity
import com.bestuzheff.foodcounter.domain.model.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepository @Inject constructor(
    private val productDao: ProductDao,
) {
    suspend fun findByBarcode(barcode: String): Product? =
        productDao.findByBarcode(barcode)?.toDomain()

    suspend fun findById(id: Long): Product? =
        productDao.findById(id)?.toDomain()

    fun search(query: String): Flow<List<Product>> {
        val normalized = query.trim().lowercase(Locale.ROOT)
        if (normalized.length < 2) return flowOf(emptyList())
        return productDao.search(normalized).map { list -> list.map { it.toDomain() } }
    }

    fun recent(): Flow<List<Product>> =
        productDao.recent().map { list -> list.map { it.toDomain() } }

    fun observeAll(): Flow<List<Product>> =
        productDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun save(product: Product): Long {
        val now = System.currentTimeMillis()
        val prepared = product.copy(updatedAt = now)
        if (prepared.id > 0) {
            productDao.update(prepared.toEntity())
            return prepared.id
        }
        val existing = prepared.barcode?.let { productDao.findByBarcode(it) }
        return if (existing != null) {
            productDao.update(prepared.copy(id = existing.id).toEntity())
            existing.id
        } else {
            productDao.insert(prepared.toEntity())
        }
    }

    suspend fun markUsed(id: Long) {
        if (id > 0) productDao.markUsed(id, System.currentTimeMillis())
    }

    suspend fun delete(id: Long) {
        productDao.deleteById(id)
    }

    suspend fun getAll(): List<Product> = productDao.getAll().map { it.toDomain() }

    suspend fun replaceAll(products: List<Product>) {
        productDao.clear()
        if (products.isNotEmpty()) {
            productDao.insertAll(products.map { it.toEntity() })
        }
    }
}
