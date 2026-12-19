package com.manayam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.data.local.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query(
        """
        SELECT * FROM expenses
        WHERE (:fromMillis IS NULL OR expenseDateMillis >= :fromMillis)
          AND (:toMillis IS NULL OR expenseDateMillis <= :toMillis)
          AND (:category IS NULL OR category = :category)
        ORDER BY expenseDateMillis DESC, id DESC
        """
    )
    fun observeExpenses(
        fromMillis: Long?,
        toMillis: Long?,
        category: ExpenseCategory?
    ): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE expenseDateMillis >= :startMillis AND expenseDateMillis <= :endMillis ORDER BY expenseDateMillis DESC")
    suspend fun getExpensesInRange(startMillis: Long, endMillis: Long): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY id ASC")
    suspend fun getAllExpenses(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<ExpenseEntity>)

    @Update
    suspend fun update(entity: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
