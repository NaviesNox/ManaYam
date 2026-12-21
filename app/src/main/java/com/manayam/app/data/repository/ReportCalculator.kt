package com.manayam.app.data.repository

import com.manayam.app.core.model.CateringMenuTotal
import com.manayam.app.core.model.CateringProductionSummary
import com.manayam.app.core.model.ChannelBreakdownItem
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderItemDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.RequiredIngredientProjection
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.TopMenuStat
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity

object ReportCalculator {

    /**
     * Computes a [FinancialReportSummary] strictly separating realized revenue/profit from
     * [FulfillmentStatus.COMPLETED] orders in `[startMillis, endMillis]` versus active
     * Pre-Order pipeline receivables (`SCHEDULED` / `IN_PROGRESS`).
     */
    fun computeFinancialReport(
        startMillis: Long,
        endMillis: Long,
        ordersInRange: List<OrderDetail>,
        activePreOrders: List<OrderDetail>,
        expensesInRange: List<ExpenseRecord>,
        channelsById: Map<Long, SalesChannel>
    ): FinancialReportSummary {
        val completedOrders = ordersInRange.filter { it.fulfillmentStatus == FulfillmentStatus.COMPLETED }
        val cancelledOrderCount = ordersInRange.count { it.fulfillmentStatus == FulfillmentStatus.CANCELLED }

        val grossSales = completedOrders.sumOf { it.grossSubtotal }
        val totalDiscounts = completedOrders.sumOf { it.discountAmount }
        val totalDeliveryFees = completedOrders.sumOf { it.deliveryFee }
        val totalPlatformFees = completedOrders.sumOf { it.platformFeeAmount }
        val netRevenue = completedOrders.sumOf { it.netPayoutAmount }
        val totalEstimatedHpp = completedOrders.sumOf { it.totalEstimatedHpp }
        val grossProfit = netRevenue - totalEstimatedHpp

        val totalExpenses = expensesInRange.sumOf { it.amount }
        val netProfit = grossProfit - totalExpenses

        val expensesByCategory: Map<ExpenseCategory, Long> = expensesInRange
            .groupBy { it.category }
            .mapValues { (_, records) -> records.sumOf { it.amount } }

        val channelBreakdown = completedOrders
            .groupBy { it.channelId }
            .map { (channelId, orders) ->
                val ch = channelsById[channelId]
                val firstOrder = orders.first()
                val chNet = orders.sumOf { it.netPayoutAmount }
                ChannelBreakdownItem(
                    channelId = channelId,
                    channelCode = ch?.code ?: firstOrder.channelCode,
                    channelName = ch?.name ?: firstOrder.channelName.ifBlank { "Asal Pesanan #$channelId" },
                    channelType = ch?.type ?: firstOrder.channelType,
                    colorHex = ch?.colorHex ?: "#C84B11",
                    completedOrderCount = orders.size,
                    grossRevenue = orders.sumOf { it.grossSubtotal },
                    platformFeeTotal = orders.sumOf { it.platformFeeAmount },
                    netRevenue = chNet,
                    shareOfNetPct = if (netRevenue > 0L) (chNet * 100.0) / netRevenue else 0.0
                )
            }
            .sortedByDescending { it.netRevenue }

        val topMenus = completedOrders
            .flatMap { it.items }
            .groupBy { item -> menuGroupingKey(item) }
            .map { (_, items) ->
                val first = items.first()
                TopMenuStat(
                    menuItemId = first.menuItemId,
                    menuName = first.menuNameSnapshot,
                    quantitySold = items.sumOf { it.quantity },
                    grossSalesAmount = items.sumOf { it.lineSubtotal },
                    estimatedHppAmount = items.sumOf { it.lineHppTotal }
                )
            }
            .sortedWith(
                compareByDescending<TopMenuStat> { it.quantitySold }
                    .thenByDescending { it.grossSalesAmount }
            )

        val validActivePreOrders = activePreOrders.filter { order ->
            order.orderKind == OrderKind.PRE_ORDER &&
                (order.fulfillmentStatus == FulfillmentStatus.SCHEDULED ||
                    order.fulfillmentStatus == FulfillmentStatus.IN_PROGRESS)
        }

        val activePreOrderCount = validActivePreOrders.size
        val activePreOrderTotalValue = validActivePreOrders.sumOf { it.totalCustomerBill }
        val activePreOrderDpReceived = validActivePreOrders.sumOf { it.paidAmount }
        val activePreOrderRemainingReceivable = validActivePreOrders.sumOf { it.remainingBalance }

        return FinancialReportSummary(
            startMillis = startMillis,
            endMillis = endMillis,
            completedOrderCount = completedOrders.size,
            cancelledOrderCount = cancelledOrderCount,
            grossSales = grossSales,
            totalDiscounts = totalDiscounts,
            totalDeliveryFees = totalDeliveryFees,
            totalPlatformFees = totalPlatformFees,
            netRevenue = netRevenue,
            totalEstimatedHpp = totalEstimatedHpp,
            grossProfit = grossProfit,
            totalExpenses = totalExpenses,
            netProfit = netProfit,
            activePreOrderCount = activePreOrderCount,
            activePreOrderTotalValue = activePreOrderTotalValue,
            activePreOrderDpReceived = activePreOrderDpReceived,
            activePreOrderRemainingReceivable = activePreOrderRemainingReceivable,
            channelBreakdown = channelBreakdown,
            topMenus = topMenus,
            expensesByCategory = expensesByCategory
        )
    }

    /**
     * Aggregates upcoming active catering Pre-Orders due within `[fromDueMillis, toDueMillis]`
     * into menu portion totals and raw material/packaging shortage projections.
     */
    fun computeCateringProductionSummary(
        fromDueMillis: Long,
        toDueMillis: Long,
        preOrders: List<OrderDetail>,
        recipeLinksByMenuId: Map<Long, List<MenuRecipeLinkEntity>>,
        stockItemsById: Map<Long, StockItem>
    ): CateringProductionSummary {
        val scheduledOrders = preOrders.filter { order ->
            val due = order.scheduledDueMillis ?: return@filter false
            order.orderKind == OrderKind.PRE_ORDER &&
                (order.fulfillmentStatus == FulfillmentStatus.SCHEDULED ||
                    order.fulfillmentStatus == FulfillmentStatus.IN_PROGRESS) &&
                due in fromDueMillis..toDueMillis
        }

        val totalPortions = scheduledOrders.sumOf { order -> order.items.sumOf { it.quantity } }

        val menuEntries = scheduledOrders.flatMap { order ->
            order.items.map { item -> order.id to item }
        }

        val menuTotals = menuEntries
            .groupBy { (_, item) -> menuGroupingKey(item) }
            .map { (_, entries) ->
                val sample = entries.first().second
                val addonCounts = linkedMapOf<String, Int>()
                for ((_, item) in entries) {
                    for (addon in item.selectedAddons) {
                        val totalAddonQty = addon.quantity * item.quantity
                        addonCounts[addon.name] = (addonCounts[addon.name] ?: 0) + totalAddonQty
                    }
                }
                val addonSummary = addonCounts.entries.joinToString(", ") { (name, qty) ->
                    "${qty}x $name"
                }

                CateringMenuTotal(
                    menuItemId = sample.menuItemId,
                    menuName = sample.menuNameSnapshot,
                    isPackage = sample.isPackageSnapshot,
                    packageContents = sample.packageContentsSnapshot,
                    totalPortions = entries.sumOf { it.second.quantity },
                    orderCount = entries.mapTo(mutableSetOf()) { it.first }.size,
                    addonSummary = addonSummary
                )
            }
            .sortedWith(
                compareByDescending<CateringMenuTotal> { it.totalPortions }
                    .thenBy { it.menuName }
            )

        val requiredByStockId = mutableMapOf<Long, Double>()
        for ((_, item) in menuEntries) {
            val menuId = item.menuItemId ?: continue
            val links = recipeLinksByMenuId[menuId].orEmpty()
            for (link in links) {
                val req = link.quantityRequired * item.quantity
                if (req > 0.0) {
                    requiredByStockId[link.stockItemId] =
                        (requiredByStockId[link.stockItemId] ?: 0.0) + req
                }
            }
        }

        val ingredientProjections = requiredByStockId.entries
            .mapNotNull { (stockId, requiredQty) ->
                val stock = stockItemsById[stockId] ?: return@mapNotNull null
                RequiredIngredientProjection(
                    stockItemId = stock.id,
                    stockItemName = stock.name,
                    unit = stock.unit,
                    requiredQty = requiredQty,
                    availableQty = stock.currentQty,
                    costPerUnit = stock.costPerUnit
                )
            }
            .sortedWith(
                compareByDescending<RequiredIngredientProjection> { it.isShortage }
                    .thenByDescending { it.estimatedPurchaseCost }
                    .thenBy { it.stockItemName }
            )

        return CateringProductionSummary(
            fromMillis = fromDueMillis,
            toMillis = toDueMillis,
            scheduledOrderCount = scheduledOrders.size,
            totalPortions = totalPortions,
            menuTotals = menuTotals,
            ingredientProjections = ingredientProjections
        )
    }

    private fun menuGroupingKey(item: OrderItemDetail): String {
        return item.menuItemId?.let { "id:$it" }
            ?: "name:${item.menuNameSnapshot.trim().lowercase()}"
    }
}
