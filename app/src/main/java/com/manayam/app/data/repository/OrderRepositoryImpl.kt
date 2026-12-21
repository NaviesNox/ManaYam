package com.manayam.app.data.repository

import androidx.room.withTransaction
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderDraft
import com.manayam.app.core.model.OrderItemDraft
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.StockMovementType
import com.manayam.app.core.repository.OrderRepository
import com.manayam.app.core.util.CommissionCalculator
import com.manayam.app.core.util.Formatters
import com.manayam.app.data.local.ManaYamDatabase
import com.manayam.app.data.local.entity.OrderEntity
import com.manayam.app.data.local.entity.OrderItemEntity
import com.manayam.app.data.local.entity.OrderPaymentEntity
import com.manayam.app.data.local.entity.StockMovementEntity
import com.manayam.app.data.mapper.EntityMappers
import com.manayam.app.data.mapper.EntityMappers.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs

class OrderRepositoryImpl(
    private val database: ManaYamDatabase
) : OrderRepository {

    private val orderDao = database.orderDao()
    private val channelDao = database.channelDao()
    private val menuDao = database.menuDao()
    private val stockDao = database.stockDao()

    private val orderNumberDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd")

    override fun observeOrders(
        orderKind: OrderKind?,
        channelId: Long?,
        fulfillmentStatus: FulfillmentStatus?,
        paymentStatus: PaymentStatus?,
        fromMillis: Long?,
        toMillis: Long?,
        searchQuery: String
    ): Flow<List<OrderDetail>> {
        val normalizedQuery = searchQuery.trim().lowercase()
        return combine(
            orderDao.observeOrders(
                orderKind = orderKind,
                channelId = channelId,
                fulfillmentStatus = fulfillmentStatus,
                paymentStatus = paymentStatus,
                fromMillis = fromMillis,
                toMillis = toMillis
            ),
            channelDao.observeChannels(includeInactive = true),
            orderDao.observeAllOrderItems(),
            orderDao.observeAllOrderPayments()
        ) { orders, channels, allItems, allPayments ->
            val channelsById = channels.associateBy { it.id }
            val itemsByOrder = allItems.groupBy { it.orderId }
            val paymentsByOrder = allPayments.groupBy { it.orderId }

            orders.map { entity ->
                entity.toDomain(
                    channel = channelsById[entity.channelId],
                    items = itemsByOrder[entity.id].orEmpty(),
                    payments = paymentsByOrder[entity.id].orEmpty()
                )
            }.filter { order ->
                if (normalizedQuery.isEmpty()) {
                    true
                } else {
                    order.orderNumber.lowercase().contains(normalizedQuery) ||
                        order.customerName.lowercase().contains(normalizedQuery) ||
                        order.customerPhone.lowercase().contains(normalizedQuery) ||
                        order.externalOrderRef.lowercase().contains(normalizedQuery) ||
                        order.channelName.lowercase().contains(normalizedQuery) ||
                        order.notes.lowercase().contains(normalizedQuery) ||
                        order.items.any { it.menuNameSnapshot.lowercase().contains(normalizedQuery) }
                }
            }
        }
    }

    override fun observeUpcomingPreOrders(
        fromDueMillis: Long?,
        toDueMillis: Long?,
        includeCompleted: Boolean
    ): Flow<List<OrderDetail>> {
        return combine(
            orderDao.observeUpcomingPreOrders(
                fromDueMillis = fromDueMillis,
                toDueMillis = toDueMillis,
                includeCompleted = includeCompleted
            ),
            channelDao.observeChannels(includeInactive = true),
            orderDao.observeAllOrderItems(),
            orderDao.observeAllOrderPayments()
        ) { orders, channels, allItems, allPayments ->
            val channelsById = channels.associateBy { it.id }
            val itemsByOrder = allItems.groupBy { it.orderId }
            val paymentsByOrder = allPayments.groupBy { it.orderId }

            orders.map { entity ->
                entity.toDomain(
                    channel = channelsById[entity.channelId],
                    items = itemsByOrder[entity.id].orEmpty(),
                    payments = paymentsByOrder[entity.id].orEmpty()
                )
            }
        }
    }

    override fun observeOrderDetail(orderId: Long): Flow<OrderDetail?> {
        return combine(
            orderDao.observeOrderById(orderId),
            channelDao.observeChannels(includeInactive = true),
            orderDao.observeItemsForOrder(orderId),
            orderDao.observePaymentsForOrder(orderId)
        ) { order, channels, items, payments ->
            order?.let { entity ->
                val channel = channels.firstOrNull { it.id == entity.channelId }
                entity.toDomain(channel = channel, items = items, payments = payments)
            }
        }
    }

    override suspend fun getOrderById(orderId: Long): OrderDetail? {
        val entity = orderDao.getOrderById(orderId) ?: return null
        val channel = channelDao.getById(entity.channelId)
        val items = orderDao.getItemsForOrder(orderId)
        val payments = orderDao.getPaymentsForOrder(orderId)
        return entity.toDomain(channel = channel, items = items, payments = payments)
    }

    override suspend fun saveOrder(draft: OrderDraft): Long {
        require(draft.items.isNotEmpty()) { "Pilih minimal 1 menu dulu sebelum menyimpan pesanan." }
        require(draft.items.all { it.quantity > 0 }) { "Jumlah porsi harus minimal 1." }

        val now = System.currentTimeMillis()
        return database.withTransaction {
            val channel = channelDao.getById(draft.channelId)
                ?: throw IllegalArgumentException("Asal pesanan tidak ditemukan. Silakan pilih ulang asal pesanan.")

            val grossSubtotal = draft.items.sumOf { it.lineSubtotal }
            val totalEstimatedHpp = draft.items.sumOf { it.lineHppTotal }
            val commission = CommissionCalculator.calculate(
                grossSubtotal = grossSubtotal,
                commissionPct = draft.platformCommissionPct,
                discountAmount = draft.discountAmount,
                deliveryFee = draft.deliveryFee,
                manualNetOverride = draft.manualNetPayoutOverride
            )

            val existing = draft.id?.let { orderDao.getOrderById(it) }
            if (existing != null && existing.stockDeducted) {
                restoreOrderStockLocked(
                    orderId = existing.id,
                    reason = "Ubah pesanan ${existing.orderNumber}",
                    now = now
                )
            }

            val orderNumber = existing?.orderNumber ?: generateOrderNumberLocked(
                orderKind = draft.orderKind,
                orderDateMillis = draft.orderDateMillis
            )

            val shouldDeductStock = when (draft.fulfillmentStatus) {
                FulfillmentStatus.CANCELLED -> false
                FulfillmentStatus.COMPLETED -> {
                    // OrderDraft defaults deductStockNow to false for PRE_ORDER even if saved as COMPLETED.
                    if (draft.orderKind == OrderKind.PRE_ORDER) true else draft.deductStockNow
                }
                FulfillmentStatus.SCHEDULED,
                FulfillmentStatus.IN_PROGRESS -> draft.deductStockNow
            }

            val orderId: Long
            val finalPaidAmount: Long

            if (existing == null) {
                finalPaidAmount = draft.initialPaidAmount.coerceAtLeast(0L)
                val paymentStatus = CommissionCalculator.derivePaymentStatus(
                    totalBill = commission.customerTotalBill,
                    paidAmount = finalPaidAmount
                )

                val newOrder = OrderEntity(
                    orderNumber = orderNumber,
                    orderKind = draft.orderKind,
                    channelId = channel.id,
                    externalOrderRef = draft.externalOrderRef.trim(),
                    customerName = draft.customerName.trim(),
                    customerPhone = draft.customerPhone.trim(),
                    deliveryAddress = draft.deliveryAddress.trim(),
                    orderDateMillis = draft.orderDateMillis,
                    scheduledDueMillis = draft.scheduledDueMillis,
                    grossSubtotal = commission.grossSubtotal,
                    deliveryFee = commission.deliveryFee,
                    discountAmount = commission.discountAmount,
                    platformCommissionPct = commission.commissionPct,
                    platformFeeAmount = commission.platformFeeAmount,
                    isNetManualOverride = commission.isNetManualOverride,
                    netPayoutAmount = commission.netPayoutAmount,
                    totalEstimatedHpp = totalEstimatedHpp,
                    paymentStatus = paymentStatus,
                    paidAmount = finalPaidAmount,
                    paymentMethod = draft.paymentMethod.trim().ifBlank { "Tunai" },
                    fulfillmentStatus = draft.fulfillmentStatus,
                    stockDeducted = false,
                    notes = draft.notes.trim(),
                    createdAt = now,
                    updatedAt = now
                )
                orderId = orderDao.insertOrder(newOrder)

                if (finalPaidAmount > 0L) {
                    val paymentNote = if (draft.orderKind == OrderKind.PRE_ORDER && finalPaidAmount < commission.customerTotalBill) {
                        "Uang muka (DP)"
                    } else {
                        "Bayar pertama"
                    }
                    orderDao.insertPayment(
                        OrderPaymentEntity(
                            orderId = orderId,
                            amount = finalPaidAmount,
                            paymentMethod = newOrder.paymentMethod,
                            paidAt = draft.orderDateMillis,
                            notes = paymentNote
                        )
                    )
                }
            } else {
                orderId = existing.id
                val existingPayments = orderDao.getPaymentsForOrder(orderId)
                val safePaymentMethod = draft.paymentMethod.trim().ifBlank { existing.paymentMethod }
                finalPaidAmount = if (draft.orderKind == OrderKind.DAILY_RECAP) {
                    val targetPaid = resolveDailyRecapPaidAmount(
                        initialPaidAmount = draft.initialPaidAmount,
                        customerTotalBill = commission.customerTotalBill
                    )
                    val alreadyMatches = if (targetPaid == 0L) {
                        existingPayments.isEmpty()
                    } else {
                        existingPayments.size == 1 &&
                            existingPayments[0].amount == targetPaid &&
                            existingPayments[0].paymentMethod == safePaymentMethod &&
                            existingPayments[0].paidAt == draft.orderDateMillis
                    }
                    if (!alreadyMatches) {
                        orderDao.deletePaymentsForOrder(orderId)
                        if (targetPaid > 0L) {
                            orderDao.insertPayment(
                                OrderPaymentEntity(
                                    orderId = orderId,
                                    amount = targetPaid,
                                    paymentMethod = safePaymentMethod,
                                    paidAt = draft.orderDateMillis,
                                    notes = "Bayar pertama"
                                )
                            )
                        }
                    }
                    targetPaid
                } else if (existingPayments.isNotEmpty()) {
                    existingPayments.sumOf { it.amount }
                } else {
                    val initial = draft.initialPaidAmount.coerceAtLeast(0L)
                    if (initial > 0L) {
                        orderDao.insertPayment(
                            OrderPaymentEntity(
                                orderId = orderId,
                                amount = initial,
                                paymentMethod = safePaymentMethod,
                                paidAt = draft.orderDateMillis,
                                notes = if (draft.orderKind == OrderKind.PRE_ORDER && initial < commission.customerTotalBill) {
                                    "Uang muka (DP)"
                                } else {
                                    "Bayar pertama"
                                }
                            )
                        )
                    }
                    initial
                }

                val paymentStatus = CommissionCalculator.derivePaymentStatus(
                    totalBill = commission.customerTotalBill,
                    paidAmount = finalPaidAmount
                )

                val updatedOrder = existing.copy(
                    orderKind = draft.orderKind,
                    channelId = channel.id,
                    externalOrderRef = draft.externalOrderRef.trim(),
                    customerName = draft.customerName.trim(),
                    customerPhone = draft.customerPhone.trim(),
                    deliveryAddress = draft.deliveryAddress.trim(),
                    orderDateMillis = draft.orderDateMillis,
                    scheduledDueMillis = draft.scheduledDueMillis,
                    grossSubtotal = commission.grossSubtotal,
                    deliveryFee = commission.deliveryFee,
                    discountAmount = commission.discountAmount,
                    platformCommissionPct = commission.commissionPct,
                    platformFeeAmount = commission.platformFeeAmount,
                    isNetManualOverride = commission.isNetManualOverride,
                    netPayoutAmount = commission.netPayoutAmount,
                    totalEstimatedHpp = totalEstimatedHpp,
                    paymentStatus = paymentStatus,
                    paidAmount = finalPaidAmount,
                    paymentMethod = safePaymentMethod,
                    fulfillmentStatus = draft.fulfillmentStatus,
                    stockDeducted = false,
                    notes = draft.notes.trim(),
                    updatedAt = now
                )
                orderDao.updateOrder(updatedOrder)
                orderDao.deleteItemsForOrder(orderId)
            }

            val itemEntities = draft.items.map { item -> item.toEntity(orderId) }
            orderDao.insertOrderItems(itemEntities)

            if (shouldDeductStock) {
                val didDeduct = deductOrderStockLocked(
                    orderId = orderId,
                    items = itemEntities,
                    orderNumber = orderNumber,
                    now = now
                )
                if (didDeduct) {
                    val saved = orderDao.getOrderById(orderId)
                    if (saved != null) {
                        orderDao.updateOrder(saved.copy(stockDeducted = true, updatedAt = now))
                    }
                }
            }

            orderId
        }
    }

    override suspend fun recordPayment(
        orderId: Long,
        amount: Long,
        paymentMethod: String,
        paidAtMillis: Long,
        notes: String
    ): OrderDetail {
        require(amount > 0L) { "Jumlah bayar harus lebih dari Rp 0." }
        val now = System.currentTimeMillis()
        database.withTransaction {
            val existing = orderDao.getOrderById(orderId)
                ?: throw IllegalArgumentException("Pesanan tidak ditemukan. Tutup halaman ini lalu muat ulang.")
            val safeMethod = paymentMethod.trim().ifBlank { existing.paymentMethod }

            orderDao.insertPayment(
                OrderPaymentEntity(
                    orderId = orderId,
                    amount = amount,
                    paymentMethod = safeMethod,
                    paidAt = paidAtMillis,
                    notes = notes.trim()
                )
            )

            val totalPaid = orderDao.getPaymentsForOrder(orderId).sumOf { it.amount }
            val totalBill = (existing.grossSubtotal - existing.discountAmount + existing.deliveryFee)
                .coerceAtLeast(0L)
            val newStatus = CommissionCalculator.derivePaymentStatus(totalBill, totalPaid)

            orderDao.updateOrder(
                existing.copy(
                    paidAmount = totalPaid,
                    paymentStatus = newStatus,
                    paymentMethod = safeMethod,
                    updatedAt = now
                )
            )
        }
        return getOrderById(orderId)
            ?: throw IllegalStateException("Pembayaran tersimpan, tetapi gagal membuka ulang pesanan. Coba buka kembali dari daftar pesanan.")
    }

    override suspend fun updateFulfillmentStatus(
        orderId: Long,
        newStatus: FulfillmentStatus,
        deductOrRestoreStock: Boolean
    ): OrderDetail {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val existing = orderDao.getOrderById(orderId)
                ?: throw IllegalArgumentException("Pesanan tidak ditemukan. Tutup halaman ini lalu muat ulang.")

            var newStockDeducted = existing.stockDeducted
            if (deductOrRestoreStock) {
                if (newStatus == FulfillmentStatus.COMPLETED && !existing.stockDeducted) {
                    val items = orderDao.getItemsForOrder(orderId)
                    newStockDeducted = deductOrderStockLocked(
                        orderId = orderId,
                        items = items,
                        orderNumber = existing.orderNumber,
                        now = now
                    )
                } else if (newStatus != FulfillmentStatus.COMPLETED && existing.stockDeducted) {
                    restoreOrderStockLocked(
                        orderId = orderId,
                        reason = "Stok kembali dari pesanan ${existing.orderNumber} (${newStatus.label})",
                        now = now
                    )
                    newStockDeducted = false
                }
            }

            orderDao.updateOrder(
                existing.copy(
                    fulfillmentStatus = newStatus,
                    stockDeducted = newStockDeducted,
                    updatedAt = now
                )
            )
        }
        return getOrderById(orderId)
            ?: throw IllegalStateException("Status pesanan berubah, tetapi gagal membuka ulang pesanan. Coba buka kembali dari daftar pesanan.")
    }

    override suspend fun deleteOrder(orderId: Long) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val existing = orderDao.getOrderById(orderId) ?: return@withTransaction
            if (existing.stockDeducted) {
                restoreOrderStockLocked(
                    orderId = orderId,
                    reason = "Stok kembali karena pesanan ${existing.orderNumber} dihapus",
                    now = now
                )
            }
            orderDao.deleteOrder(orderId)
        }
    }

    private suspend fun generateOrderNumberLocked(
        orderKind: OrderKind,
        orderDateMillis: Long
    ): String {
        val prefix = if (orderKind == OrderKind.DAILY_RECAP) "MY" else "PO"
        val datePart = Instant.ofEpochMilli(orderDateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(orderNumberDateFormatter)
        val fullPrefix = "$prefix-$datePart-"
        val existingNumbers = orderDao.getOrderNumbersByPrefix("$fullPrefix%")
        val maxSeq = existingNumbers.mapNotNull { number ->
            number.removePrefix(fullPrefix).toIntOrNull()
        }.maxOrNull() ?: 0
        val nextSeq = maxSeq + 1
        return "$fullPrefix${nextSeq.toString().padStart(3, '0')}"
    }

    /**
     * Performs non-blocking stock deduction for all order items that have recipe links.
     * Clamps `StockItem.currentQty` to `>= 0.0` and logs only the actual deducted quantity
     * in `StockMovement.deltaQty` (noting any shortfall) so later restoration never creates
     * phantom stock.
     */
    private suspend fun deductOrderStockLocked(
        orderId: Long,
        items: List<OrderItemEntity>,
        orderNumber: String,
        now: Long
    ): Boolean {
        val qtyByMenuId = items
            .mapNotNull { item -> item.menuItemId?.let { it to item.quantity } }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, qtys) -> qtys.sum() }
        if (qtyByMenuId.isEmpty()) return false

        val recipeLinks = menuDao.getRecipeLinksForMenus(qtyByMenuId.keys.toList())
        if (recipeLinks.isEmpty()) return false

        val requiredByStockId = mutableMapOf<Long, Double>()
        for (link in recipeLinks) {
            val portions = qtyByMenuId[link.menuItemId] ?: continue
            val required = link.quantityRequired * portions
            if (required > 0.0) {
                requiredByStockId[link.stockItemId] =
                    (requiredByStockId[link.stockItemId] ?: 0.0) + required
            }
        }
        if (requiredByStockId.isEmpty()) return false

        var deductedAny = false
        for ((stockId, requestedQty) in requiredByStockId) {
            val stockItem = stockDao.getStockItemById(stockId) ?: continue
            val deduction = computeStockDeduction(
                currentQty = stockItem.currentQty,
                requestedQty = requestedQty
            )
            val movementNote = if (deduction.shortfall > STOCK_EPSILON) {
                val unitSuffix = stockItem.unit.trim().let { if (it.isNotEmpty()) " $it" else "" }
                "Terpakai jualan $orderNumber (stok kurang ${Formatters.formatQuantity(deduction.shortfall)}$unitSuffix)"
            } else {
                "Terpakai jualan $orderNumber"
            }
            stockDao.updateStockItem(
                stockItem.copy(
                    currentQty = deduction.newBalance,
                    updatedAt = now
                )
            )
            stockDao.insertMovement(
                StockMovementEntity(
                    stockItemId = stockId,
                    type = StockMovementType.OUT_SALE,
                    deltaQty = deduction.movementDelta,
                    balanceAfter = deduction.newBalance,
                    unitCost = stockItem.costPerUnit,
                    referenceOrderId = orderId,
                    notes = movementNote,
                    createdAt = now
                )
            )
            deductedAny = true
        }
        return deductedAny
    }

    private suspend fun restoreOrderStockLocked(
        orderId: Long,
        reason: String,
        now: Long
    ) {
        val orderMovements = stockDao.getMovementsForOrder(orderId)
        if (orderMovements.isEmpty()) return

        val netDeductedByStockId = mutableMapOf<Long, Double>()
        for (movement in orderMovements) {
            when (movement.type) {
                StockMovementType.OUT_SALE -> {
                    val deducted = abs(movement.deltaQty)
                    netDeductedByStockId[movement.stockItemId] =
                        (netDeductedByStockId[movement.stockItemId] ?: 0.0) + deducted
                }
                StockMovementType.RESTORE_VOID -> {
                    val restored = abs(movement.deltaQty)
                    netDeductedByStockId[movement.stockItemId] =
                        (netDeductedByStockId[movement.stockItemId] ?: 0.0) - restored
                }
                else -> Unit
            }
        }

        for ((stockId, qtyToRestore) in netDeductedByStockId) {
            if (qtyToRestore <= STOCK_EPSILON) continue
            val stockItem = stockDao.getStockItemById(stockId) ?: continue
            val newBalance = (stockItem.currentQty + qtyToRestore).coerceAtLeast(0.0)
            stockDao.updateStockItem(
                stockItem.copy(
                    currentQty = newBalance,
                    updatedAt = now
                )
            )
            stockDao.insertMovement(
                StockMovementEntity(
                    stockItemId = stockId,
                    type = StockMovementType.RESTORE_VOID,
                    deltaQty = qtyToRestore,
                    balanceAfter = newBalance,
                    unitCost = stockItem.costPerUnit,
                    referenceOrderId = orderId,
                    notes = reason,
                    createdAt = now
                )
            )
        }
    }

    private fun OrderItemDraft.toEntity(orderId: Long): OrderItemEntity = OrderItemEntity(
        orderId = orderId,
        menuItemId = menuItemId,
        menuNameSnapshot = menuNameSnapshot.trim(),
        isPackageSnapshot = isPackageSnapshot,
        packageContentsSnapshot = packageContentsSnapshot.trim(),
        quantity = quantity,
        unitPrice = unitPrice.coerceAtLeast(0L),
        unitHppSnapshot = unitHppSnapshot.coerceAtLeast(0L),
        selectedAddonsJson = EntityMappers.encodeSelectedAddons(selectedAddons),
        lineSubtotal = lineSubtotal,
        lineHppTotal = lineHppTotal,
        notes = notes.trim()
    )

    internal data class StockDeductionResult(
        val newBalance: Double,
        val actualDeducted: Double,
        val shortfall: Double,
        val movementDelta: Double
    )

    internal companion object {
        const val STOCK_EPSILON = 0.000001

        fun resolveDailyRecapPaidAmount(
            initialPaidAmount: Long,
            customerTotalBill: Long
        ): Long {
            val safeBill = customerTotalBill.coerceAtLeast(0L)
            return initialPaidAmount.coerceIn(0L, safeBill)
        }

        fun computeStockDeduction(
            currentQty: Double,
            requestedQty: Double
        ): StockDeductionResult {
            val safeRequested = requestedQty.coerceAtLeast(0.0)
            val newBalance = (currentQty - safeRequested).coerceAtLeast(0.0)
            val actualDeducted = (currentQty - newBalance).coerceAtLeast(0.0)
            val shortfall = (safeRequested - actualDeducted).coerceAtLeast(0.0)
            val movementDelta = if (actualDeducted > 0.0) -actualDeducted else 0.0
            return StockDeductionResult(
                newBalance = newBalance,
                actualDeducted = actualDeducted,
                shortfall = shortfall,
                movementDelta = movementDelta
            )
        }
    }
}
