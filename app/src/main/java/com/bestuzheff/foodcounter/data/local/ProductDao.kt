package com.bestuzheff.foodcounter.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): ProductEntity?

    @Query(
        """
        SELECT * FROM products
        WHERE searchName LIKE '%' || :query || '%'
        ORDER BY
            CASE WHEN lastUsedAt IS NULL THEN 1 ELSE 0 END,
            lastUsedAt DESC,
            name COLLATE NOCASE
        LIMIT 60
        """
    )
    fun search(query: String): Flow<List<ProductEntity>>

    @Query(
        """
        SELECT * FROM products
        WHERE lastUsedAt IS NOT NULL
        ORDER BY lastUsedAt DESC
        LIMIT 12
        """
    )
    fun recent(): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Query("UPDATE products SET lastUsedAt = :timestamp WHERE id = :id")
    suspend fun markUsed(id: Long, timestamp: Long)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM products")
    suspend fun clear()

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products ORDER BY id")
    suspend fun getAll(): List<ProductEntity>

    @Query("SELECT MAX(id) FROM products")
    suspend fun maxId(): Long?
}
