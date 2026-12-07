package com.bestuzheff.foodcounter.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    indices = [
        Index(value = ["barcode"], unique = true),
        Index(value = ["searchName"]),
    ],
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val kcal100: Double,
    val protein100: Double,
    val fat100: Double,
    val carbs100: Double,
    val source: String,
    val userEdited: Boolean,
    val aiConfidence: Double?,
    val sourceUrl: String?,
    val imageUrl: String?,
    val searchName: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastUsedAt: Long?,
)
