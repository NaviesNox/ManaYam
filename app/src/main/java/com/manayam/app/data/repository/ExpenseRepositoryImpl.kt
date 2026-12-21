package com.manayam.app.data.repository

import androidx.room.withTransaction
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.ExpenseDraft
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.StockMovementType
import com.manayam.app.core.repository.ExpenseRepository
import com.manayam.app.data.local.ManaYamDatabase
import com.manayam.app.data.local.entity.ExpenseEntity
import com.manayam.app.data.local.entity.StockMovementEntity
import com.manayam.app.data.mapper.EntityMappers.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.round

class ExpenseRepositoryImpl(
    private val database: ManaYamDatabase
) : ExpenseRepository {

    private val expenseDao = database.expenseDao()
    private val stockDao = database.stockDao()

    override fun observeExpenses(
        fromMillis: Long?,
        toMillis: Long?,
        category: ExpenseCategory?,
        searchQuery: String
    ): Flow<List<ExpenseRecord>> {
        val normalizedQuery = searchQuery.trim().lowercase()
        return expenseDao.observeExpenses(fromMillis, toMillis, category).map { list ->
            list.map { it.toDomain() }.filter { record ->
                if (normalizedQuery.isEmpty()) {
                    true
                } else {
                    record.title.lowercase().contains(normalizedQuery) ||
                        record.vendorName.lowercase().contains(normalizedQuery) ||
                        record.notes.lowercase().contains(normalizedQuery) ||
                        record.category.label.lowercase().contains(normalizedQuery)
                }
            }
        }
    }

    override suspend fun getExpenseById(id: Long): ExpenseRecord? {
        return expenseDao.getById(id)?.toDomain()
    }

    override suspend fun saveExpense(draft: ExpenseDraft): Long {
        val trimmedTitle = draft.title.trim()
        require(trimmedTitle.isNotBlank()) { "Nama pengeluaran wajib diisi dulu. Misalnya: Belanja ayam." }
        require(draft.amount >= 0L) { "Jumlah uang pengeluaran tidak boleh kurang dari Rp 0." }

        val now = System.currentTimeMillis()
        val normalizedStockId = draft.linkedStockItemId
        val normalizedRestockQty = if (normalizedStockId != null) {
            draft.restockQty?.takeIf { it > 0.0 }
        } else {
            null
        }

        return database.withTransaction {
            val existing = draft.id?.let { expenseDao.getById(it) }
            if (existing != null) {
                reverseExpenseStockLocked(existing, "Perubahan catatan belanja: ${existing.title}", now)
            }

            val expenseEntity = ExpenseEntity(
                id = existing?.id ?: 0L,
                category = draft.category,
                title = trimmedTitle,
                amount = draft.amount,
                expenseDateMillis = draft.expenseDateMillis,
                paymentMethod = draft.paymentMethod.trim().ifBlank { "Tunai" },
                vendorName = draft.vendorName.trim(),
                notes = draft.notes.trim(),
                linkedStockItemId = normalizedStockId,
                restockQty = normalizedRestockQty,
                createdAt = existing?.createdAt ?: now
            )

            val expenseId = if (existing == null) {
                expenseDao.insert(expenseEntity)
            } else {
                expenseDao.update(expenseEntity)
                existing.id
            }

            if (normalizedStockId != null && normalizedRestockQty != null && normalizedRestockQty > 0.0) {
                val stockItem = stockDao.getStockItemById(normalizedStockId)
                if (stockItem != null) {
                    val computedUnitCost = if (draft.amount > 0L) {
                        round(draft.amount.toDouble() / normalizedRestockQty).toLong()
                    } else {
                        stockItem.costPerUnit
                    }
                    val newQty = (stockItem.currentQty + normalizedRestockQty).coerceAtLeast(0.0)
                    stockDao.updateStockItem(
                        stockItem.copy(
                            currentQty = newQty,
                            costPerUnit = if (computedUnitCost > 0L) computedUnitCost else stockItem.costPerUnit,
                            updatedAt = now
                        )
                    )
                    stockDao.insertMovement(
                        StockMovementEntity(
                            stockItemId = normalizedStockId,
                            type = StockMovementType.IN_PURCHASE,
                            deltaQty = normalizedRestockQty,
                            balanceAfter = newQty,
                            unitCost = computedUnitCost.coerceAtLeast(0L),
                            referenceExpenseId = expenseId,
                            notes = "Belanja: $trimmedTitle",
                            createdAt = draft.expenseDateMillis
                        )
                    )
                }
            }

            expenseId
        }
    }

    override suspend fun deleteExpense(expenseId: Long) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val existing = expenseDao.getById(expenseId) ?: return@withTransaction
            reverseExpenseStockLocked(existing, "Hapus catatan belanja: ${existing.title}", now)
            expenseDao.deleteById(expenseId)
        }
    }

    private suspend fun reverseExpenseStockLocked(
        expense: ExpenseEntity,
        note: String,
        now: Long
    ) {
        val stockId = expense.linkedStockItemId ?: return
        val restockQty = expense.restockQty ?: return
        if (restockQty <= 0.0) return

        val stockItem = stockDao.getStockItemById(stockId) ?: return
        val newQty = (stockItem.currentQty - restockQty).coerceAtLeast(0.0)
        stockDao.updateStockItem(
            stockItem.copy(
                currentQty = newQty,
                updatedAt = now
            )
        )
        stockDao.insertMovement(
            StockMovementEntity(
                stockItemId = stockId,
                type = StockMovementType.ADJUSTMENT,
                deltaQty = -restockQty,
                balanceAfter = newQty,
                unitCost = stockItem.costPerUnit,
                referenceExpenseId = expense.id,
                notes = note,
                createdAt = now
            )
        )
    }
}
