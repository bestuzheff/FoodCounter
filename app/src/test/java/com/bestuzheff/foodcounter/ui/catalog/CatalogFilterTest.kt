package com.bestuzheff.foodcounter.ui.catalog

import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogFilterTest {

    private val milk = Product(
        id = 1,
        name = "Молоко",
        brand = "Домик в деревне",
        barcode = "4600000000017",
        kcal100 = 60.0,
        protein100 = 3.0,
        fat100 = 3.2,
        carbs100 = 4.7,
        source = ProductSource.MANUAL,
        createdAt = 100,
        lastUsedAt = 1000,
    )

    private val omelette = Product(
        id = 2,
        name = "Омлет",
        kcal100 = 150.0,
        protein100 = 10.0,
        fat100 = 11.0,
        carbs100 = 2.0,
        source = ProductSource.AI,
        createdAt = 300,
        lastUsedAt = 3000,
    )

    private val cheese = Product(
        id = 3,
        name = "Сыр",
        barcode = "4600000000024",
        kcal100 = 350.0,
        protein100 = 25.0,
        fat100 = 27.0,
        carbs100 = 0.0,
        source = ProductSource.OFF,
        createdAt = 200,
        lastUsedAt = null,
    )

    private val products = listOf(milk, omelette, cheese)

    @Test
    fun `search matches name brand and barcode`() {
        assertEquals(
            listOf(milk),
            filterAndSortProducts(products, "мол", CatalogFilter.ALL, CatalogSort.NAME),
        )
        assertEquals(
            listOf(milk),
            filterAndSortProducts(products, "деревне", CatalogFilter.ALL, CatalogSort.NAME),
        )
        assertEquals(
            listOf(cheese),
            filterAndSortProducts(products, "4600000000024", CatalogFilter.ALL, CatalogSort.NAME),
        )
    }

    @Test
    fun `source filters keep only matching products`() {
        assertEquals(
            listOf(omelette),
            filterAndSortProducts(products, "", CatalogFilter.AI, CatalogSort.NAME),
        )
        assertEquals(
            listOf(cheese),
            filterAndSortProducts(products, "", CatalogFilter.OFF, CatalogSort.NAME),
        )
        assertEquals(
            listOf(milk),
            filterAndSortProducts(products, "", CatalogFilter.MANUAL, CatalogSort.NAME),
        )
    }

    @Test
    fun `sorting by name and newest works`() {
        assertEquals(
            listOf(milk, omelette, cheese),
            filterAndSortProducts(products, "", CatalogFilter.ALL, CatalogSort.NAME),
        )
        assertEquals(
            listOf(omelette, cheese, milk),
            filterAndSortProducts(products, "", CatalogFilter.ALL, CatalogSort.NEWEST),
        )
    }

    @Test
    fun `recent sorting puts used products first`() {
        val result = filterAndSortProducts(products, "", CatalogFilter.ALL, CatalogSort.RECENT)
        assertEquals(listOf(omelette, milk, cheese), result)
    }
}
