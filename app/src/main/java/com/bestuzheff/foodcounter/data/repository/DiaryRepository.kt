package com.bestuzheff.foodcounter.data.repository

import com.bestuzheff.foodcounter.data.local.DiaryDao
import com.bestuzheff.foodcounter.data.local.DiaryEntryEntity
import com.bestuzheff.foodcounter.data.local.toDomain
import com.bestuzheff.foodcounter.data.local.toEntity
import com.bestuzheff.foodcounter.domain.model.DiaryEntry
import com.bestuzheff.foodcounter.domain.model.MealType
import com.bestuzheff.foodcounter.domain.model.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiaryRepository @Inject constructor(
    private val diaryDao: DiaryDao,
) {
    fun entriesFor(date: LocalDate): Flow<List<DiaryEntry>> =
        diaryDao.observeDay(date.toEpochDay()).map { list -> list.map { it.toDomain() } }

    fun entriesBetween(start: LocalDate, end: LocalDate): Flow<List<DiaryEntry>> =
        diaryDao.observeRange(start.toEpochDay(), end.toEpochDay())
            .map { list -> list.map { it.toDomain() } }

    suspend fun addEntry(
        product: Product,
        grams: Double,
        mealType: MealType,
        date: LocalDate,
    ): Long {
        val now = System.currentTimeMillis()
        return diaryDao.insert(
            DiaryEntryEntity(
                dateEpochDay = date.toEpochDay(),
                mealType = mealType.name,
                productId = product.id.takeIf { it > 0 },
                productName = product.name,
                grams = grams,
                kcal100 = product.kcal100,
                protein100 = product.protein100,
                fat100 = product.fat100,
                carbs100 = product.carbs100,
                createdAt = now,
                updatedAt = now,
            )
        )
    }

    suspend fun updateEntry(id: Long, grams: Double, mealType: MealType) {
        diaryDao.updateEntry(id, grams, mealType.name, System.currentTimeMillis())
    }

    suspend fun delete(id: Long) {
        diaryDao.deleteById(id)
    }

    suspend fun getAll(): List<DiaryEntry> = diaryDao.getAll().map { it.toDomain() }

    suspend fun replaceAll(entries: List<DiaryEntry>) {
        diaryDao.clear()
        if (entries.isNotEmpty()) {
            diaryDao.insertAll(entries.map { it.toEntity() })
        }
    }
}
