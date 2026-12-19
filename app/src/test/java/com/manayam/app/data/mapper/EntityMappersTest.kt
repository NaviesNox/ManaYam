package com.manayam.app.data.mapper

import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.data.local.entity.MenuAddonEntity
import com.manayam.app.data.local.entity.MenuChannelPriceEntity
import com.manayam.app.data.local.entity.MenuItemEntity
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity
import com.manayam.app.data.local.entity.OrderEntity
import com.manayam.app.data.local.entity.OrderItemEntity
import com.manayam.app.data.local.entity.OrderPaymentEntity
import com.manayam.app.data.local.entity.SalesChannelEntity
import com.manayam.app.data.local.entity.StockItemEntity
import com.manayam.app.data.mapper.EntityMappers.toDomain
import com.manayam.app.data.mapper.EntityMappers.toEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EntityMappersTest {

    @Test
    fun `sales channel normalizes code and clamps commission on entity mapping`() {
        val domain = SalesChannel(
            id = 5L,
            code = " gofood ",
            name = " GoFood ",
            type = ChannelType.ONLINE_PLATFORM,
            defaultCommissionPct = 125.0,
            colorHex = " "
        )
        val entity = domain.toEntity()

        assertEquals("GOFOOD", entity.code)
        assertEquals("GoFood", entity.name)
        assertEquals(100.0, entity.defaultCommissionPct, 0.0001)
        assertEquals("#C84B11", entity.colorHex)
        assertEquals("GOFOOD", entity.toDomain().code)
    }

    @Test
    fun `selected addons json codec round-trips snapshots and handles corrupted input safely`() {
        val addons = listOf(
            SelectedAddonSnapshot(addonId = 1L, name = "Ekstra Sambal", price = 3_000L, hppCost = 1_000L, quantity = 2),
            SelectedAddonSnapshot(addonId = null, name = "Telur Balado", price = 5_000L, hppCost = 2_500L, quantity = 1)
        )
        val json = EntityMappers.encodeSelectedAddons(addons)
        assertEquals(addons, EntityMappers.decodeSelectedAddons(json))
        assertTrue(EntityMappers.decodeSelectedAddons("broken-json").isEmpty())
        assertTrue(EntityMappers.decodeSelectedAddons("").isEmpty())
    }

    @Test
    fun `menu item and order entity mappers hydrate nested domain aggregates accurately`() {
        val stock = StockItemEntity(id = 9L, name = "Ayam Potong", unit = "potong", currentQty = 10.0, minThresholdQty = 12.0, costPerUnit = 8_500L)
        val menuEntity = MenuItemEntity(
            id = 1L,
            categoryId = 2L,
            sku = "PKT-01",
            name = "Paket Ayam Bakar",
            isPackage = true,
            packageContents = "Nasi, Ayam, Lalapan",
            basePrice = 25_000L,
            hppCost = 14_000L
        )
        val menu = menuEntity.toDomain(
            categoryName = "Paket Nasi Box",
            channelPrices = listOf(MenuChannelPriceEntity(menuItemId = 1L, channelId = 1L, channelCode = "gofood", price = 31_500L)),
            addons = listOf(MenuAddonEntity(id = 3L, menuItemId = 1L, name = "Nasi Ekstra", price = 5_000L, hppCost = 2_000L)),
            recipeLinks = listOf(MenuRecipeLinkEntity(id = 4L, menuItemId = 1L, stockItemId = 9L, quantityRequired = 1.0)),
            stockItemsById = mapOf(9L to stock)
        )

        assertEquals("Paket Nasi Box", menu.categoryName)
        assertEquals(31_500L, menu.channelPrices["GOFOOD"])
        assertEquals("Ayam Potong", menu.recipeLinks.first().stockItemName)
        assertEquals("potong", menu.recipeLinks.first().unit)
        assertTrue(stock.toDomain().isLowStock)

        val channel = SalesChannelEntity(id = 1L, code = "CATERING", name = "Catering Direct", type = ChannelType.DIRECT)
        val orderEntity = OrderEntity(
            id = 77L,
            orderNumber = "PO-20261219-001",
            orderKind = OrderKind.PRE_ORDER,
            channelId = 1L,
            orderDateMillis = 1_000L,
            grossSubtotal = 100_000L,
            deliveryFee = 15_000L,
            discountAmount = 5_000L,
            netPayoutAmount = 110_000L,
            totalEstimatedHpp = 60_000L,
            paymentStatus = PaymentStatus.DP_PARTIAL,
            paidAmount = 40_000L,
            fulfillmentStatus = FulfillmentStatus.SCHEDULED
        )
        val addonJson = EntityMappers.encodeSelectedAddons(
            listOf(SelectedAddonSnapshot(name = "Sambal", price = 2_500L, quantity = 1))
        )
        val detail = orderEntity.toDomain(
            channel = channel,
            items = listOf(
                OrderItemEntity(
                    id = 88L,
                    orderId = 77L,
                    menuItemId = 1L,
                    menuNameSnapshot = "Paket Ayam Bakar",
                    quantity = 4,
                    unitPrice = 22_500L,
                    unitHppSnapshot = 14_000L,
                    selectedAddonsJson = addonJson,
                    lineSubtotal = 100_000L,
                    lineHppTotal = 56_000L
                )
            ),
            payments = listOf(
                OrderPaymentEntity(id = 99L, orderId = 77L, amount = 40_000L, paymentMethod = "Transfer", paidAt = 1_000L)
            )
        )

        assertEquals("CATERING", detail.channelCode)
        assertEquals(110_000L, detail.totalCustomerBill)
        assertEquals(70_000L, detail.remainingBalance)
        assertEquals(50_000L, detail.estimatedGrossProfit)
        assertEquals(1, detail.items.first().selectedAddons.size)
        assertEquals(1, detail.payments.size)
    }
}
