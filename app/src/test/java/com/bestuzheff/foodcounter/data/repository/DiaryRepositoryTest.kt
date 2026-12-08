package com.bestuzheff.foodcounter.data.repository

import com.bestuzheff.foodcounter.data.local.DiaryDao
import com.bestuzheff.foodcounter.data.local.DiaryEntryEntity
import com.bestuzheff.foodcounter.domain.model.MealType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DiaryRepositoryTest {

    private class FakeDiaryDao : DiaryDao {
        var updatedId: Long? = null
        var updatedGrams: Double? = null
        var updatedMealType: String? = null

        override fun observeDay(epochDay: Long): Flow<List<DiaryEntryEntity>> = flowOf(emptyList())

        override suspend fun getDay(epochDay: Long): List<DiaryEntryEntity> = emptyList()

        override fun observeRange(
            startEpochDay: Long,
            endEpochDay: Long,
        ): Flow<List<DiaryEntryEntity>> = flowOf(emptyList())

        override suspend fun insert(entry: DiaryEntryEntity): Long = 0L

        override suspend fun insertAll(entries: List<DiaryEntryEntity>) = Unit

        override suspend fun update(entry: DiaryEntryEntity) = Unit

        override suspend fun updateEntry(
            id: Long,
            grams: Double,
            mealType: String,
            updatedAt: Long,
        ) {
            updatedId = id
            updatedGrams = grams
            updatedMealType = mealType
        }

        override suspend fun deleteById(id: Long) = Unit

        override suspend fun clear() = Unit

        override suspend fun getAll(): List<DiaryEntryEntity> = emptyList()
    }

    @Test
    fun `moving entry updates grams and meal type together`() = runTest {
        val dao = FakeDiaryDao()
        val repository = DiaryRepository(dao)

        repository.updateEntry(id = 42L, grams = 175.0, mealType = MealType.DINNER)

        assertEquals(42L, dao.updatedId)
        assertEquals(175.0, dao.updatedGrams!!, 0.001)
        assertEquals(MealType.DINNER.name, dao.updatedMealType)
    }
}
