package com.bestuzheff.foodcounter.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProductEntity::class, DiaryEntryEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class FoodCounterDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun diaryDao(): DiaryDao

    companion object {
        /**
         * The built-in food catalog was removed in version 1.1. Its products are not part of
         * the user's own catalog anymore, so drop every BASIC row. Diary entries keep their
         * own KБЖУ snapshot and remain intact.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM products WHERE source = 'BASIC'")
            }
        }
    }
}
