package com.bestuzheff.foodcounter.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [ProductEntity::class, DiaryEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FoodCounterDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun diaryDao(): DiaryDao
}
