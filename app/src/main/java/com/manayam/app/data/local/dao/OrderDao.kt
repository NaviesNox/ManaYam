package com.manayam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.data.local.entity.OrderEntity
import com.manayam.app.data.local.entity.OrderItemEntity
import com.manayam.app.data.local.entity.OrderPaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Query(
        """
        SELECT * FROM orders
        WHERE (:orderKind IS NULL OR orderKind = :orderKind)
          AND (:channelId IS NULL OR channelId = :channelId)
          AND (:fulfillmentStatus IS NULL OR fulfillmentStatus = :fulfillmentStatus)
          AND (:paymentStatus IS NULL OR paymentStatus = :paymentStatus)
          AND (:fromMillis IS NULL OR orderDateMillis >= :fromMillis)
          AND (:toMillis IS NULL OR orderDateMillis <= :toMillis)
        ORDER BY orderDateMillis DESC, id DESC
        """
    )
    fun observeOrders(
        orderKind: OrderKind?,
        channelId: Long?,
        fulfillmentStatus: FulfillmentStatus?,
        paymentStatus: PaymentStatus?,
        fromMillis: Long?,
        toMillis: Long?
    ): Flow<List<OrderEntity>>

    @Query(
        """
        SELECT * FROM orders
        WHERE orderKind = 'PRE_ORDER'
          AND (:includeCompleted = 1 OR (fulfillmentStatus IN ('SCHEDULED', 'IN_PROGRESS')))
          AND (:fromDueMillis IS NULL OR (scheduledDueMillis IS NOT NULL AND scheduledDueMillis >= :fromDueMillis))
          AND (:toDueMillis IS NULL OR (scheduledDueMillis IS NOT NULL AND scheduledDueMillis <= :toDueMillis))
        ORDER BY COALESCE(scheduledDueMillis, orderDateMillis) ASC, id ASC
        """
    )
    fun observeUpcomingPreOrders(
        fromDueMillis: Long?,
        toDueMillis: Long?,
        includeCompleted: Boolean
    ): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE orderDateMillis >= :startMillis AND orderDateMillis <= :endMillis ORDER BY orderDateMillis DESC")
    fun observeOrdersInRange(startMillis: Long, endMillis: Long): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE orderDateMillis >= :startMillis AND orderDateMillis <= :endMillis ORDER BY orderDateMillis DESC")
    suspend fun getOrdersInRange(startMillis: Long, endMillis: Long): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE orderKind = 'PRE_ORDER' AND fulfillmentStatus IN ('SCHEDULED', 'IN_PROGRESS') ORDER BY COALESCE(scheduledDueMillis, orderDateMillis) ASC")
    fun observeActivePreOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE orderKind = 'PRE_ORDER' AND fulfillmentStatus IN ('SCHEDULED', 'IN_PROGRESS') ORDER BY COALESCE(scheduledDueMillis, orderDateMillis) ASC")
    suspend fun getActivePreOrders(): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    fun observeOrderById(orderId: Long): Flow<OrderEntity?>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: Long): OrderEntity?

    @Query("SELECT * FROM orders ORDER BY id ASC")
    suspend fun getAllOrders(): List<OrderEntity>

    @Query("SELECT orderNumber FROM orders WHERE orderNumber LIKE :prefixPattern")
    suspend fun getOrderNumbersByPrefix(prefixPattern: String): List<String>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOrder(entity: OrderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrdersReplace(entities: List<OrderEntity>)

    @Update
    suspend fun updateOrder(entity: OrderEntity)

    @Query("DELETE FROM orders WHERE id = :orderId")
    suspend fun deleteOrder(orderId: Long)

    @Query("DELETE FROM orders")
    suspend fun deleteAllOrders()

    // Order Items
    @Query("SELECT * FROM order_items ORDER BY orderId ASC, id ASC")
    fun observeAllOrderItems(): Flow<List<OrderItemEntity>>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id ASC")
    fun observeItemsForOrder(orderId: Long): Flow<List<OrderItemEntity>>

    @Query("SELECT * FROM order_items WHERE orderId = :orderId ORDER BY id ASC")
    suspend fun getItemsForOrder(orderId: Long): List<OrderItemEntity>

    @Query("SELECT * FROM order_items WHERE orderId IN (:orderIds) ORDER BY id ASC")
    suspend fun getItemsForOrders(orderIds: List<Long>): List<OrderItemEntity>

    @Query("SELECT * FROM order_items ORDER BY id ASC")
    suspend fun getAllOrderItems(): List<OrderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItems(entities: List<OrderItemEntity>)

    @Query("DELETE FROM order_items WHERE orderId = :orderId")
    suspend fun deleteItemsForOrder(orderId: Long)

    @Query("DELETE FROM order_items")
    suspend fun deleteAllOrderItems()

    // Order Payments
    @Query("SELECT * FROM order_payments ORDER BY paidAt ASC, id ASC")
    fun observeAllOrderPayments(): Flow<List<OrderPaymentEntity>>

    @Query("SELECT * FROM order_payments WHERE orderId = :orderId ORDER BY paidAt ASC, id ASC")
    fun observePaymentsForOrder(orderId: Long): Flow<List<OrderPaymentEntity>>

    @Query("SELECT * FROM order_payments WHERE orderId = :orderId ORDER BY paidAt ASC, id ASC")
    suspend fun getPaymentsForOrder(orderId: Long): List<OrderPaymentEntity>

    @Query("SELECT * FROM order_payments ORDER BY id ASC")
    suspend fun getAllOrderPayments(): List<OrderPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(entity: OrderPaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentsReplace(entities: List<OrderPaymentEntity>)

    @Query("DELETE FROM order_payments WHERE orderId = :orderId")
    suspend fun deletePaymentsForOrder(orderId: Long)

    @Query("DELETE FROM order_payments")
    suspend fun deleteAllPayments()
}
