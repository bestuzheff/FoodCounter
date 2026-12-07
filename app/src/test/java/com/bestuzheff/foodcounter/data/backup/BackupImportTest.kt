package com.bestuzheff.foodcounter.data.backup

import com.bestuzheff.foodcounter.domain.model.ProductSource
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupImportTest {

    private fun backupProduct(name: String, source: String) = BackupProduct(
        name = name,
        kcal100 = 100.0,
        protein100 = 1.0,
        fat100 = 1.0,
        carbs100 = 1.0,
        source = source,
    )

    @Test
    fun `basic products are imported as manually added`() {
        val products = listOf(
            backupProduct("Гречка", "BASIC"),
            backupProduct("Молоко", "MANUAL"),
            backupProduct("Сыр", "basic"),
        ).map { it.toDomainProduct() }

        assertEquals(listOf("Гречка", "Молоко", "Сыр"), products.map { it.name })
        assertEquals(
            listOf(ProductSource.MANUAL, ProductSource.MANUAL, ProductSource.MANUAL),
            products.map { it.source },
        )
    }

    @Test
    fun `known sources are preserved`() {
        assertEquals(ProductSource.MANUAL, backupProduct("Продукт", "MANUAL").toDomainProduct().source)
        assertEquals(ProductSource.AI, backupProduct("Продукт", "AI").toDomainProduct().source)
        assertEquals(ProductSource.OFF, backupProduct("Продукт", "OFF").toDomainProduct().source)
    }

    @Test
    fun `unknown source safely maps to manual`() {
        assertEquals(ProductSource.MANUAL, backupProduct("Продукт", "").toDomainProduct().source)
        assertEquals(ProductSource.MANUAL, ProductSource.fromStorage(null))
    }
}
