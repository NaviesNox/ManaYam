package com.manayam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.manayam.app.data.local.entity.StockItemEntity
import com.manayam.app.data.local.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StockDao {
    @Query(
        """
        SELECT * FROM stock_items
        WHERE (:includeInactive = 1 OR isActive = 1)
          AND (:lowStockOnly = 0 OR (isActive = 1 AND currentQty <= minThresholdQty))
        ORDER BY name ASC
        """
    )
    fun observeStockItems(
        includeInactive: Boolean,
        lowStockOnly: Boolean
    ): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_items ORDER BY id ASC")
    fun observeAllStockItemsRaw(): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_items ORDER BY id ASC")
    suspend fun getAllStockItems(): List<StockItemEntity>

    @Query("SELECT COUNT(*) FROM stock_items WHERE isActive = 1 AND currentQty <= minThresholdQty")
    fun observeLowStockCount(): Flow<Int>

    @Query("SELECT * FROM stock_items WHERE id = :id LIMIT 1")
    suspend fun getStockItemById(id: Long): StockItemEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStockItem(entity: StockItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockItemsReplace(entities: List<StockItemEntity>)

    @Update
    suspend fun updateStockItem(entity: StockItemEntity)

    @Query("DELETE FROM stock_items WHERE id = :id")
    suspend fun deleteStockItem(id: Long)

    @Query("DELETE FROM stock_items")
    suspend fun deleteAllStockItems()

    // Movements
    @Query(
        """
        SELECT * FROM stock_movements
        WHERE (:stockItemId IS NULL OR stockItemId = :stockItemId)
        ORDER BY createdAt DESC, id DESC
        LIMIT :limit
        """
    )
    fun observeStockMovements(stockItemId: Long?, limit: Int): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY id ASC")
    suspend fun getAllMovements(): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE referenceOrderId = :orderId ORDER BY id ASC")
    suspend fun getMovementsForOrder(orderId: Long): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(entity: StockMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovementsReplace(entities: List<StockMovementEntity>)

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAllMovements()
}
