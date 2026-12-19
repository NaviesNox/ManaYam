package com.manayam.app.data.repository

import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderItemDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.model.StockItem
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportCalculatorTest {

    private val goFood = SalesChannel(id = 1L, code = "GOFOOD", name = "GoFood", type = ChannelType.ONLINE_PLATFORM, colorHex = "#EE2737")
    private val catering = SalesChannel(id = 2L, code = "CATERING", name = "Catering Direct", type = ChannelType.DIRECT, colorHex = "#B86B00")
    private val channels = mapOf(1L to goFood, 2L to catering)

    @Test
    fun `financial report strictly separates completed revenue from active pre-order dp and receivables`() {
        val completedGoFood = OrderDetail(
            id = 1L,
            orderNumber = "MY-20261219-001",
            orderKind = OrderKind.DAILY_RECAP,
            channelId = 1L,
            channelCode = "GOFOOD",
            channelName = "GoFood",
            channelType = ChannelType.ONLINE_PLATFORM,
            orderDateMillis = 1_000L,
            grossSubtotal = 200_000L,
            discountAmount = 20_000L,
            deliveryFee = 0L,
            platformCommissionPct = 20.0,
            platformFeeAmount = 36_000L,
            netPayoutAmount = 144_000L,
            totalEstimatedHpp = 90_000L,
            paymentStatus = PaymentStatus.PAID,
            paidAmount = 180_000L,
            fulfillmentStatus = FulfillmentStatus.COMPLETED,
            items = listOf(
                OrderItemDetail(
                    id = 11L,
                    orderId = 1L,
                    menuItemId = 10L,
                    menuNameSnapshot = "Ayam Bakar Madu",
                    quantity = 6,
                    unitPrice = 20_000L,
                    unitHppSnapshot = 10_000L,
                    lineSubtotal = 120_000L,
                    lineHppTotal = 60_000L
                ),
                OrderItemDetail(
                    id = 12L,
                    orderId = 1L,
                    menuItemId = 11L,
                    menuNameSnapshot = "Es Teh Manis",
                    quantity = 10,
                    unitPrice = 8_000L,
                    unitHppSnapshot = 3_000L,
                    lineSubtotal = 80_000L,
                    lineHppTotal = 30_000L
                )
            )
        )

        val cancelledOrder = completedGoFood.copy(
            id = 2L,
            orderNumber = "MY-20261219-002",
            fulfillmentStatus = FulfillmentStatus.CANCELLED
        )

        val activePreOrder1 = OrderDetail(
            id = 3L,
            orderNumber = "PO-20261219-001",
            orderKind = OrderKind.PRE_ORDER,
            channelId = 2L,
            channelCode = "CATERING",
            channelName = "Catering Direct",
            orderDateMillis = 1_500L,
            scheduledDueMillis = 50_000L,
            grossSubtotal = 1_000_000L,
            deliveryFee = 50_000L,
            discountAmount = 50_000L,
            netPayoutAmount = 1_000_000L,
            totalEstimatedHpp = 550_000L,
            paymentStatus = PaymentStatus.DP_PARTIAL,
            paidAmount = 400_000L,
            fulfillmentStatus = FulfillmentStatus.SCHEDULED
        )

        val activePreOrder2 = OrderDetail(
            id = 4L,
            orderNumber = "PO-20261219-002",
            orderKind = OrderKind.PRE_ORDER,
            channelId = 2L,
            orderDateMillis = 1_800L,
            scheduledDueMillis = 60_000L,
            grossSubtotal = 600_000L,
            netPayoutAmount = 600_000L,
            totalEstimatedHpp = 320_000L,
            paymentStatus = PaymentStatus.UNPAID,
            paidAmount = 0L,
            fulfillmentStatus = FulfillmentStatus.IN_PROGRESS
        )

        val expenses = listOf(
            ExpenseRecord(id = 1L, category = ExpenseCategory.GAS_UTILITY, title = "Gas Elpiji", amount = 22_000L, expenseDateMillis = 1_200L),
            ExpenseRecord(id = 2L, category = ExpenseCategory.PACKAGING, title = "Box Nasi", amount = 18_000L, expenseDateMillis = 1_300L)
        )

        val report = ReportCalculator.computeFinancialReport(
            startMillis = 0L,
            endMillis = 10_000L,
            ordersInRange = listOf(completedGoFood, cancelledOrder, activePreOrder1, activePreOrder2),
            activePreOrders = listOf(activePreOrder1, activePreOrder2, cancelledOrder),
            expensesInRange = expenses,
            channelsById = channels
        )

        // Realized COMPLETED metrics must NOT include active POs or cancelled order.
        assertEquals(1, report.completedOrderCount)
        assertEquals(1, report.cancelledOrderCount)
        assertEquals(200_000L, report.grossSales)
        assertEquals(20_000L, report.totalDiscounts)
        assertEquals(36_000L, report.totalPlatformFees)
        assertEquals(144_000L, report.netRevenue)
        assertEquals(90_000L, report.totalEstimatedHpp)
        assertEquals(54_000L, report.grossProfit)
        assertEquals(40_000L, report.totalExpenses)
        assertEquals(14_000L, report.netProfit)

        // Active PO pipeline metrics separated cleanly
        assertEquals(2, report.activePreOrderCount)
        assertEquals(1_600_000L, report.activePreOrderTotalValue)
        assertEquals(400_000L, report.activePreOrderDpReceived)
        assertEquals(1_200_000L, report.activePreOrderRemainingReceivable)

        // Breakdown & Top Menu
        assertEquals(1, report.channelBreakdown.size)
        assertEquals(100.0, report.channelBreakdown[0].shareOfNetPct, 0.001)
        assertEquals("Es Teh Manis", report.topMenus[0].menuName)
        assertEquals(10, report.topMenus[0].quantitySold)
        assertEquals(22_000L, report.expensesByCategory[ExpenseCategory.GAS_UTILITY])
    }

    @Test
    fun `catering production summary aggregates menu totals and computes ingredient shortages`() {
        val po1 = OrderDetail(
            id = 10L,
            orderNumber = "PO-20261220-001",
            orderKind = OrderKind.PRE_ORDER,
            channelId = 2L,
            orderDateMillis = 1_000L,
            scheduledDueMillis = 20_000L,
            grossSubtotal = 750_000L,
            netPayoutAmount = 750_000L,
            paymentStatus = PaymentStatus.DP_PARTIAL,
            fulfillmentStatus = FulfillmentStatus.SCHEDULED,
            items = listOf(
                OrderItemDetail(
                    menuItemId = 100L,
                    menuNameSnapshot = "Paket Nasi Box Ayam Bakar",
                    isPackageSnapshot = true,
                    packageContentsSnapshot = "Nasi, Ayam Bakar, Sambal",
                    quantity = 30,
                    unitPrice = 25_000L,
                    selectedAddons = listOf(SelectedAddonSnapshot(name = "Telur Balado", price = 5_000L, quantity = 1))
                )
            )
        )
        val po2 = OrderDetail(
            id = 11L,
            orderNumber = "PO-20261220-002",
            orderKind = OrderKind.PRE_ORDER,
            channelId = 2L,
            orderDateMillis = 2_000L,
            scheduledDueMillis = 25_000L,
            grossSubtotal = 500_000L,
            netPayoutAmount = 500_000L,
            paymentStatus = PaymentStatus.UNPAID,
            fulfillmentStatus = FulfillmentStatus.IN_PROGRESS,
            items = listOf(
                OrderItemDetail(
                    menuItemId = 100L,
                    menuNameSnapshot = "Paket Nasi Box Ayam Bakar",
                    isPackageSnapshot = true,
                    packageContentsSnapshot = "Nasi, Ayam Bakar, Sambal",
                    quantity = 20,
                    unitPrice = 25_000L
                )
            )
        )
        val poOutOfWindow = po1.copy(id = 12L, scheduledDueMillis = 99_999L)
        val poCompleted = po1.copy(id = 13L, fulfillmentStatus = FulfillmentStatus.COMPLETED)

        val recipes = mapOf(
            100L to listOf(
                MenuRecipeLinkEntity(id = 1L, menuItemId = 100L, stockItemId = 1L, quantityRequired = 1.0),
                MenuRecipeLinkEntity(id = 2L, menuItemId = 100L, stockItemId = 2L, quantityRequired = 0.12),
                MenuRecipeLinkEntity(id = 3L, menuItemId = 100L, stockItemId = 3L, quantityRequired = 1.0)
            )
        )
        val stocks = mapOf(
            1L to StockItem(id = 1L, name = "Ayam Potong", unit = "potong", currentQty = 35.0, costPerUnit = 8_500L),
            2L to StockItem(id = 2L, name = "Beras Premium", unit = "kg", currentQty = 4.0, costPerUnit = 15_000L),
            3L to StockItem(id = 3L, name = "Box Nasi", unit = "pcs", currentQty = 80.0, costPerUnit = 1_800L)
        )

        val summary = ReportCalculator.computeCateringProductionSummary(
            fromDueMillis = 10_000L,
            toDueMillis = 30_000L,
            preOrders = listOf(po1, po2, poOutOfWindow, poCompleted),
            recipeLinksByMenuId = recipes,
            stockItemsById = stocks
        )

        assertEquals(2, summary.scheduledOrderCount)
        assertEquals(50, summary.totalPortions)
        assertEquals(1, summary.menuTotals.size)
        assertEquals(50, summary.menuTotals[0].totalPortions)
        assertEquals(2, summary.menuTotals[0].orderCount)
        assertEquals("30x Telur Balado", summary.menuTotals[0].addonSummary)

        val ayam = summary.ingredientProjections.first { it.stockItemId == 1L }
        val beras = summary.ingredientProjections.first { it.stockItemId == 2L }
        val box = summary.ingredientProjections.first { it.stockItemId == 3L }

        // Ayam: req 50, avail 35 -> shortage 15 * 8500 = 127.500
        assertEquals(50.0, ayam.requiredQty, 0.0001)
        assertEquals(15.0, ayam.shortageQty, 0.0001)
        assertTrue(ayam.isShortage)
        assertEquals(127_500L, ayam.estimatedPurchaseCost)

        // Beras: req 6.0, avail 4.0 -> shortage 2.0 * 15000 = 30.000
        assertEquals(6.0, beras.requiredQty, 0.0001)
        assertEquals(2.0, beras.shortageQty, 0.0001)
        assertEquals(30_000L, beras.estimatedPurchaseCost)

        // Box: req 50, avail 80 -> shortage 0
        assertEquals(0.0, box.shortageQty, 0.0001)
        assertFalse(box.isShortage)
        assertEquals(0L, box.estimatedPurchaseCost)

        assertEquals(157_500L, summary.totalEstimatedShortageCost)
        // Shortages sorted first
        assertTrue(summary.ingredientProjections.first().isShortage)
        assertFalse(summary.ingredientProjections.last().isShortage)
    }
}
