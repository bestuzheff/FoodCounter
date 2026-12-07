package com.bestuzheff.foodcounter.data.local

import com.bestuzheff.foodcounter.domain.model.DiaryEntry
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import java.time.LocalDate
import java.util.Locale

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    barcode = barcode,
    name = name,
    brand = brand,
    kcal100 = kcal100,
    protein100 = protein100,
    fat100 = fat100,
    carbs100 = carbs100,
    source = ProductSource.fromStorage(source),
    userEdited = userEdited,
    aiConfidence = aiConfidence,
    sourceUrl = sourceUrl,
    imageUrl = imageUrl,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastUsedAt = lastUsedAt,
)

fun Product.toEntity(): ProductEntity = ProductEntity(
    id = id,
    barcode = barcode,
    name = name.trim(),
    brand = brand?.trim()?.takeIf { it.isNotEmpty() },
    kcal100 = kcal100,
    protein100 = protein100,
    fat100 = fat100,
    carbs100 = carbs100,
    source = source.name,
    userEdited = userEdited,
    aiConfidence = aiConfidence,
    sourceUrl = sourceUrl,
    imageUrl = imageUrl,
    searchName = buildSearchName(name, brand, barcode),
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastUsedAt = lastUsedAt,
)

fun buildSearchName(name: String, brand: String?, barcode: String?): String =
    listOfNotNull(name, brand, barcode)
        .joinToString(" ")
        .lowercase(Locale.ROOT)

fun DiaryEntryEntity.toDomain(): DiaryEntry = DiaryEntry(
    id = id,
    date = LocalDate.ofEpochDay(dateEpochDay),
    mealType = MealType.fromStorage(mealType),
    productId = productId,
    productName = productName,
    grams = grams,
    kcal100 = kcal100,
    protein100 = protein100,
    fat100 = fat100,
    carbs100 = carbs100,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun DiaryEntry.toEntity(): DiaryEntryEntity = DiaryEntryEntity(
    id = id,
    dateEpochDay = date.toEpochDay(),
    mealType = mealType.name,
    productId = productId,
    productName = productName,
    grams = grams,
    kcal100 = kcal100,
    protein100 = protein100,
    fat100 = fat100,
    carbs100 = carbs100,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
