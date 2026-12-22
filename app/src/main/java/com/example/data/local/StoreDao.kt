package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StoreDao {
    @Query("SELECT * FROM products ORDER BY sku ASC")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM movements ORDER BY createdAtMillis DESC, id DESC LIMIT 50")
    fun observeMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM movements WHERE createdAtMillis >= :sinceMillis ORDER BY createdAtMillis ASC")
    fun observeMovementsSince(sinceMillis: Long): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM daily_stats WHERE id = 'today' LIMIT 1")
    fun observeDailyStats(): Flow<DailyStatsEntity?>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun getProductCount(): Int

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Query("SELECT * FROM daily_stats WHERE id = 'today' LIMIT 1")
    suspend fun getDailyStatsOnce(): DailyStatsEntity?

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovements(movements: List<StockMovementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyStats(stats: DailyStatsEntity)

    @Transaction
    suspend fun seedInitialData(
        products: List<ProductEntity>,
        movements: List<StockMovementEntity>,
        stats: DailyStatsEntity
    ) {
        if (getProductCount() == 0) {
            insertProducts(products)
            insertMovements(movements)
            upsertDailyStats(stats)
        }
    }

    @Transaction
    suspend fun recordSaleTransaction(
        updatedProducts: List<ProductEntity>,
        movements: List<StockMovementEntity>,
        updatedStats: DailyStatsEntity
    ) {
        updatedProducts.forEach { updateProduct(it) }
        insertMovements(movements)
        upsertDailyStats(updatedStats)
    }

    @Transaction
    suspend fun recordPurchaseTransaction(
        updatedProducts: List<ProductEntity>,
        movements: List<StockMovementEntity>,
        updatedStats: DailyStatsEntity
    ) {
        updatedProducts.forEach { updateProduct(it) }
        insertMovements(movements)
        upsertDailyStats(updatedStats)
    }

    @Transaction
    suspend fun updateProductTransaction(
        product: ProductEntity,
        adjustment: StockMovementEntity?
    ) {
        updateProduct(product)
        if (adjustment != null) {
            insertMovements(listOf(adjustment))
        }
    }

    @Transaction
    suspend fun addProductTransaction(
        product: ProductEntity,
        initialMovement: StockMovementEntity?
    ) {
        insertProducts(listOf(product))
        if (initialMovement != null) {
            insertMovements(listOf(initialMovement))
        }
    }
}
