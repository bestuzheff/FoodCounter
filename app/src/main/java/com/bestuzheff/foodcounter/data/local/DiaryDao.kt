package com.bestuzheff.foodcounter.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {

    @Query("SELECT * FROM diary_entries WHERE dateEpochDay = :epochDay ORDER BY createdAt ASC, id ASC")
    fun observeDay(epochDay: Long): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries WHERE dateEpochDay = :epochDay ORDER BY createdAt ASC, id ASC")
    suspend fun getDay(epochDay: Long): List<DiaryEntryEntity>

    @Query(
        """
        SELECT * FROM diary_entries
        WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY dateEpochDay ASC, createdAt ASC, id ASC
        """
    )
    fun observeRange(startEpochDay: Long, endEpochDay: Long): Flow<List<DiaryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entry: DiaryEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DiaryEntryEntity>)

    @Update
    suspend fun update(entry: DiaryEntryEntity)

    @Query(
        "UPDATE diary_entries SET grams = :grams, mealType = :mealType, updatedAt = :updatedAt WHERE id = :id"
    )
    suspend fun updateEntry(id: Long, grams: Double, mealType: String, updatedAt: Long)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM diary_entries")
    suspend fun clear()

    @Query("SELECT * FROM diary_entries ORDER BY dateEpochDay, createdAt, id")
    suspend fun getAll(): List<DiaryEntryEntity>
}
