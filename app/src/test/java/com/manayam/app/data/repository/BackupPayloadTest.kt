package com.manayam.app.data.repository

import com.manayam.app.core.model.AppThemeMode
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaperWidth
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.StockMovementType
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.data.local.entity.ExpenseEntity
import com.manayam.app.data.local.entity.MenuAddonEntity
import com.manayam.app.data.local.entity.MenuCategoryEntity
import com.manayam.app.data.local.entity.MenuChannelPriceEntity
import com.manayam.app.data.local.entity.MenuItemEntity
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity
import com.manayam.app.data.local.entity.OrderEntity
import com.manayam.app.data.local.entity.OrderItemEntity
import com.manayam.app.data.local.entity.OrderPaymentEntity
import com.manayam.app.data.local.entity.SalesChannelEntity
import com.manayam.app.data.local.entity.StockItemEntity
import com.manayam.app.data.local.entity.StockMovementEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPayloadTest {

    @Test
    fun `backup json round-trip preserves all entities and preferences`() {
        val original = ManaYamBackupPayload(
            schemaVersion = ManaYamBackupPayload.CURRENT_SCHEMA_VERSION,
            createdAtMillis = 1_766_127_000_000L,
            appVersion = "1.0.0",
            channels = listOf(
                SalesChannelEntity(
                    id = 1L,
                    code = "GOFOOD",
                    name = "GoFood",
                    type = ChannelType.ONLINE_PLATFORM,
                    defaultCommissionPct = 20.0,
                    colorHex = "#EE2737",
                    isActive = true,
                    isBuiltIn = true,
                    sortOrder = 0
                )
            ),
            categories = listOf(MenuCategoryEntity(id = 2L, name = "Paket Nasi Box", sortOrder = 0)),
            menuItems = listOf(
                MenuItemEntity(
                    id = 10L,
                    categoryId = 2L,
                    sku = "PKT-ABM",
                    name = "Paket Ayam Bakar Madu",
                    isPackage = true,
                    packageContents = "Nasi, Ayam Bakar Madu, Sambal",
                    basePrice = 25_000L,
                    hppCost = 14_500L,
                    updatedAt = 1_766_127_000_000L
                )
            ),
            menuChannelPrices = listOf(
                MenuChannelPriceEntity(id = 1L, menuItemId = 10L, channelId = 1L, channelCode = "GOFOOD", price = 31_500L)
            ),
            menuAddons = listOf(
                MenuAddonEntity(id = 3L, menuItemId = 10L, name = "Ekstra Sambal", price = 3_000L, hppCost = 1_000L)
            ),
            stockItems = listOf(
                StockItemEntity(id = 5L, name = "Ayam Potong", unit = "potong", currentQty = 42.5, minThresholdQty = 15.0, costPerUnit = 8_500L)
            ),
            menuRecipeLinks = listOf(
                MenuRecipeLinkEntity(id = 7L, menuItemId = 10L, stockItemId = 5L, quantityRequired = 1.0)
            ),
            stockMovements = listOf(
                StockMovementEntity(id = 8L, stockItemId = 5L, type = StockMovementType.IN_PURCHASE, deltaQty = 20.0, balanceAfter = 42.5, unitCost = 8_500L, referenceExpenseId = 9L, notes = "Restock pasar", createdAt = 1_766_127_000_000L)
            ),
            orders = listOf(
                OrderEntity(
                    id = 20L,
                    orderNumber = "PO-20261219-001",
                    orderKind = OrderKind.PRE_ORDER,
                    channelId = 1L,
                    customerName = "Bu Sari",
                    orderDateMillis = 1_766_127_000_000L,
                    scheduledDueMillis = 1_766_300_000_000L,
                    grossSubtotal = 500_000L,
                    deliveryFee = 20_000L,
                    discountAmount = 10_000L,
                    platformCommissionPct = 0.0,
                    platformFeeAmount = 0L,
                    netPayoutAmount = 510_000L,
                    totalEstimatedHpp = 290_000L,
                    paymentStatus = PaymentStatus.DP_PARTIAL,
                    paidAmount = 200_000L,
                    fulfillmentStatus = FulfillmentStatus.SCHEDULED
                )
            ),
            orderItems = listOf(
                OrderItemEntity(
                    id = 21L,
                    orderId = 20L,
                    menuItemId = 10L,
                    menuNameSnapshot = "Paket Ayam Bakar Madu",
                    isPackageSnapshot = true,
                    packageContentsSnapshot = "Nasi, Ayam Bakar Madu, Sambal",
                    quantity = 20,
                    unitPrice = 25_000L,
                    unitHppSnapshot = 14_500L,
                    selectedAddonsJson = "[]",
                    lineSubtotal = 500_000L,
                    lineHppTotal = 290_000L
                )
            ),
            orderPayments = listOf(
                OrderPaymentEntity(id = 22L, orderId = 20L, amount = 200_000L, paymentMethod = "Transfer BCA", paidAt = 1_766_127_000_000L, notes = "DP 40%")
            ),
            expenses = listOf(
                ExpenseEntity(id = 9L, category = ExpenseCategory.RAW_MATERIAL, title = "Belanja Ayam", amount = 170_000L, expenseDateMillis = 1_766_127_000_000L, linkedStockItemId = 5L, restockQty = 20.0)
            ),
            storeProfile = StoreProfile(storeName = "ManaYam Pusat", phone = "081234567890", bankPaymentInfo = "BCA 1234567890"),
            printerConfig = PrinterConfig(pairedDeviceName = "RPP02N", pairedDeviceAddress = "00:11:22:33:44:55", paperWidth = PaperWidth.MM_80, autoPrintOnSave = true),
            themeMode = AppThemeMode.DARK
        )

        val encoded = BackupJsonCodec.encode(original)
        val decodedResult = BackupJsonCodec.decodeAndValidate(encoded)

        assertTrue(decodedResult.isSuccess)
        assertEquals(original, decodedResult.getOrThrow())
    }

    @Test
    fun `invalid backup payloads fail validation cleanly`() {
        assertTrue(BackupJsonCodec.decodeAndValidate("").isFailure)
        assertTrue(BackupJsonCodec.decodeAndValidate("{}").isFailure)
        assertTrue(BackupJsonCodec.decodeAndValidate("not-json").isFailure)

        val futureSchemaJson = """
            {
                "schemaVersion": 99,
                "createdAtMillis": 1766127000000
            }
        """.trimIndent()
        assertTrue(BackupJsonCodec.decodeAndValidate(futureSchemaJson).isFailure)

        val zeroSchemaJson = """
            {
                "schemaVersion": 0,
                "createdAtMillis": 1766127000000
            }
        """.trimIndent()
        assertTrue(BackupJsonCodec.decodeAndValidate(zeroSchemaJson).isFailure)

        val badTimestampJson = """
            {
                "schemaVersion": 1,
                "createdAtMillis": 0
            }
        """.trimIndent()
        assertTrue(BackupJsonCodec.decodeAndValidate(badTimestampJson).isFailure)
    }
}
