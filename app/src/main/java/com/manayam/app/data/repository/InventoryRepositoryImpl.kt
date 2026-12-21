package com.manayam.app.data.repository

import androidx.room.withTransaction
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.StockMovement
import com.manayam.app.core.model.StockMovementType
import com.manayam.app.core.repository.InventoryRepository
import com.manayam.app.data.local.ManaYamDatabase
import com.manayam.app.data.local.entity.StockMovementEntity
import com.manayam.app.data.mapper.EntityMappers.toDomain
import com.manayam.app.data.mapper.EntityMappers.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlin.math.abs

class InventoryRepositoryImpl(
    private val database: ManaYamDatabase
) : InventoryRepository {

    private val stockDao = database.stockDao()

    override fun observeStockItems(
        includeInactive: Boolean,
        lowStockOnly: Boolean
    ): Flow<List<StockItem>> {
        return stockDao.observeStockItems(includeInactive, lowStockOnly).map { list ->
            list.map { it.toDomain() }
        }
    }

    override fun observeLowStockCount(): Flow<Int> {
        return stockDao.observeLowStockCount()
    }

    override suspend fun getStockItemById(id: Long): StockItem? {
        return stockDao.getStockItemById(id)?.toDomain()
    }

    override suspend fun upsertStockItem(item: StockItem): Long {
        val now = System.currentTimeMillis()
        val entity = item.toEntity(updatedAtOverride = now)
        require(entity.name.isNotBlank()) { "Nama bahan atau kemasan wajib diisi dulu." }
        require(entity.unit.isNotBlank()) { "Satuan bahan wajib diisi dulu (contoh: kg, potong, buah)." }
        return if (entity.id == 0L) {
            stockDao.insertStockItem(entity)
        } else {
            stockDao.updateStockItem(entity)
            entity.id
        }
    }

    override suspend fun recordStockMovement(
        stockItemId: Long,
        type: StockMovementType,
        quantity: Double,
        unitCost: Long?,
        notes: String,
        referenceOrderId: Long?
    ): StockItem {
        val now = System.currentTimeMillis()
        return database.withTransaction {
            val existing = stockDao.getStockItemById(stockItemId)
                ?: throw IllegalArgumentException("Bahan ini tidak ditemukan. Tutup halaman ini lalu coba lagi.")

            val delta = when (type) {
                StockMovementType.IN_PURCHASE,
                StockMovementType.RESTORE_VOID -> abs(quantity)
                StockMovementType.OUT_SALE -> -abs(quantity)
                StockMovementType.ADJUSTMENT -> quantity
            }

            // Non-blocking deduction: clamp balance safely to >= 0.0 while logging requested delta.
            val newQty = (existing.currentQty + delta).coerceAtLeast(0.0)
            val resolvedUnitCost = if (type == StockMovementType.IN_PURCHASE && unitCost != null && unitCost > 0L) {
                unitCost
            } else {
                existing.costPerUnit
            }

            val updatedItem = existing.copy(
                currentQty = newQty,
                costPerUnit = resolvedUnitCost,
                updatedAt = now
            )
            stockDao.updateStockItem(updatedItem)

            stockDao.insertMovement(
                StockMovementEntity(
                    stockItemId = stockItemId,
                    type = type,
                    deltaQty = delta,
                    balanceAfter = newQty,
                    unitCost = unitCost?.coerceAtLeast(0L) ?: existing.costPerUnit,
                    referenceOrderId = referenceOrderId,
                    notes = notes.trim(),
                    createdAt = now
                )
            )

            updatedItem.toDomain()
        }
    }

    override suspend fun adjustStockToActual(
        stockItemId: Long,
        actualQty: Double,
        notes: String
    ): StockItem {
        val now = System.currentTimeMillis()
        val safeActual = actualQty.coerceAtLeast(0.0)
        return database.withTransaction {
            val existing = stockDao.getStockItemById(stockItemId)
                ?: throw IllegalArgumentException("Bahan ini tidak ditemukan. Tutup halaman ini lalu coba lagi.")

            val delta = safeActual - existing.currentQty
            val updatedItem = existing.copy(
                currentQty = safeActual,
                updatedAt = now
            )
            stockDao.updateStockItem(updatedItem)

            stockDao.insertMovement(
                StockMovementEntity(
                    stockItemId = stockItemId,
                    type = StockMovementType.ADJUSTMENT,
                    deltaQty = delta,
                    balanceAfter = safeActual,
                    unitCost = existing.costPerUnit,
                    notes = notes.trim().ifBlank { "Cek stok langsung" },
                    createdAt = now
                )
            )

            updatedItem.toDomain()
        }
    }

    override fun observeStockMovements(
        stockItemId: Long?,
        limit: Int
    ): Flow<List<StockMovement>> {
        val safeLimit = limit.coerceIn(1, 500)
        return combine(
            stockDao.observeStockMovements(stockItemId, safeLimit),
            stockDao.observeAllStockItemsRaw()
        ) { movements, stockItems ->
            val stockById = stockItems.associateBy { it.id }
            movements.map { it.toDomain(stockById[it.stockItemId]) }
        }
    }

    override suspend fun deleteStockItem(id: Long) {
        stockDao.deleteStockItem(id)
    }
}
