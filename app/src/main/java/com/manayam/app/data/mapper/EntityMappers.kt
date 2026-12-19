package com.manayam.app.data.mapper

import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.MenuAddon
import com.manayam.app.core.model.MenuCategory
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderItemDetail
import com.manayam.app.core.model.OrderPaymentRecord
import com.manayam.app.core.model.RecipeIngredientLink
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.StockMovement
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
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object EntityMappers {

    private val addonJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeSelectedAddons(addons: List<SelectedAddonSnapshot>): String {
        if (addons.isEmpty()) return "[]"
        return addonJson.encodeToString(addons)
    }

    fun decodeSelectedAddons(raw: String): List<SelectedAddonSnapshot> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            addonJson.decodeFromString<List<SelectedAddonSnapshot>>(raw)
        }.getOrDefault(emptyList())
    }

    // Channels
    fun SalesChannelEntity.toDomain(): SalesChannel = SalesChannel(
        id = id,
        code = code,
        name = name,
        type = type,
        defaultCommissionPct = defaultCommissionPct,
        colorHex = colorHex,
        isActive = isActive,
        isBuiltIn = isBuiltIn,
        sortOrder = sortOrder
    )

    fun SalesChannel.toEntity(): SalesChannelEntity = SalesChannelEntity(
        id = id,
        code = code.trim().uppercase(),
        name = name.trim(),
        type = type,
        defaultCommissionPct = defaultCommissionPct.coerceIn(0.0, 100.0),
        colorHex = colorHex.trim().ifBlank { "#C84B11" },
        isActive = isActive,
        isBuiltIn = isBuiltIn,
        sortOrder = sortOrder
    )

    // Menu Categories
    fun MenuCategoryEntity.toDomain(): MenuCategory = MenuCategory(
        id = id,
        name = name,
        sortOrder = sortOrder,
        isActive = isActive
    )

    fun MenuCategory.toEntity(): MenuCategoryEntity = MenuCategoryEntity(
        id = id,
        name = name.trim(),
        sortOrder = sortOrder,
        isActive = isActive
    )

    // Add-ons
    fun MenuAddonEntity.toDomain(): MenuAddon = MenuAddon(
        id = id,
        menuItemId = menuItemId,
        name = name,
        price = price,
        hppCost = hppCost,
        isAvailable = isAvailable
    )

    fun MenuAddon.toEntity(menuItemIdOverride: Long = menuItemId): MenuAddonEntity = MenuAddonEntity(
        id = id,
        menuItemId = menuItemIdOverride,
        name = name.trim(),
        price = price.coerceAtLeast(0L),
        hppCost = hppCost.coerceAtLeast(0L),
        isAvailable = isAvailable
    )

    // Recipe Links
    fun MenuRecipeLinkEntity.toDomain(stockItem: StockItemEntity?): RecipeIngredientLink =
        RecipeIngredientLink(
            id = id,
            menuItemId = menuItemId,
            stockItemId = stockItemId,
            stockItemName = stockItem?.name.orEmpty(),
            unit = stockItem?.unit.orEmpty(),
            quantityRequired = quantityRequired,
            unitCostSnapshot = stockItem?.costPerUnit ?: 0L
        )

    // Menu Items
    fun MenuItemEntity.toDomain(
        categoryName: String,
        channelPrices: List<MenuChannelPriceEntity>,
        addons: List<MenuAddonEntity>,
        recipeLinks: List<MenuRecipeLinkEntity>,
        stockItemsById: Map<Long, StockItemEntity>
    ): MenuItem = MenuItem(
        id = id,
        categoryId = categoryId,
        categoryName = categoryName,
        sku = sku,
        name = name,
        description = description,
        isPackage = isPackage,
        packageContents = packageContents,
        basePrice = basePrice,
        hppCost = hppCost,
        channelPrices = channelPrices.associate { it.channelCode.uppercase() to it.price },
        addons = addons.map { it.toDomain() },
        recipeLinks = recipeLinks.map { it.toDomain(stockItemsById[it.stockItemId]) },
        isActive = isActive,
        updatedAt = updatedAt
    )

    // Stock Items & Movements
    fun StockItemEntity.toDomain(): StockItem = StockItem(
        id = id,
        name = name,
        unit = unit,
        currentQty = currentQty,
        minThresholdQty = minThresholdQty,
        costPerUnit = costPerUnit,
        isActive = isActive,
        updatedAt = updatedAt
    )

    fun StockItem.toEntity(updatedAtOverride: Long = updatedAt): StockItemEntity = StockItemEntity(
        id = id,
        name = name.trim(),
        unit = unit.trim(),
        currentQty = currentQty.coerceAtLeast(0.0),
        minThresholdQty = minThresholdQty.coerceAtLeast(0.0),
        costPerUnit = costPerUnit.coerceAtLeast(0L),
        isActive = isActive,
        updatedAt = updatedAtOverride
    )

    fun StockMovementEntity.toDomain(stockItem: StockItemEntity?): StockMovement = StockMovement(
        id = id,
        stockItemId = stockItemId,
        stockItemName = stockItem?.name.orEmpty(),
        unit = stockItem?.unit.orEmpty(),
        type = type,
        deltaQty = deltaQty,
        balanceAfter = balanceAfter,
        unitCost = unitCost,
        referenceOrderId = referenceOrderId,
        notes = notes,
        createdAt = createdAt
    )

    // Orders
    fun OrderItemEntity.toDomain(): OrderItemDetail = OrderItemDetail(
        id = id,
        orderId = orderId,
        menuItemId = menuItemId,
        menuNameSnapshot = menuNameSnapshot,
        isPackageSnapshot = isPackageSnapshot,
        packageContentsSnapshot = packageContentsSnapshot,
        quantity = quantity,
        unitPrice = unitPrice,
        unitHppSnapshot = unitHppSnapshot,
        selectedAddons = decodeSelectedAddons(selectedAddonsJson),
        lineSubtotal = lineSubtotal,
        lineHppTotal = lineHppTotal,
        notes = notes
    )

    fun OrderPaymentEntity.toDomain(): OrderPaymentRecord = OrderPaymentRecord(
        id = id,
        orderId = orderId,
        amount = amount,
        paymentMethod = paymentMethod,
        paidAt = paidAt,
        notes = notes
    )

    fun OrderEntity.toDomain(
        channel: SalesChannelEntity?,
        items: List<OrderItemEntity>,
        payments: List<OrderPaymentEntity>
    ): OrderDetail = OrderDetail(
        id = id,
        orderNumber = orderNumber,
        orderKind = orderKind,
        channelId = channelId,
        channelCode = channel?.code.orEmpty(),
        channelName = channel?.name.orEmpty(),
        channelType = channel?.type ?: com.manayam.app.core.model.ChannelType.DIRECT,
        externalOrderRef = externalOrderRef,
        customerName = customerName,
        customerPhone = customerPhone,
        deliveryAddress = deliveryAddress,
        orderDateMillis = orderDateMillis,
        scheduledDueMillis = scheduledDueMillis,
        grossSubtotal = grossSubtotal,
        deliveryFee = deliveryFee,
        discountAmount = discountAmount,
        platformCommissionPct = platformCommissionPct,
        platformFeeAmount = platformFeeAmount,
        isNetManualOverride = isNetManualOverride,
        netPayoutAmount = netPayoutAmount,
        totalEstimatedHpp = totalEstimatedHpp,
        paymentStatus = paymentStatus,
        paidAmount = paidAmount,
        paymentMethod = paymentMethod,
        fulfillmentStatus = fulfillmentStatus,
        stockDeducted = stockDeducted,
        notes = notes,
        createdAt = createdAt,
        updatedAt = updatedAt,
        items = items.map { it.toDomain() },
        payments = payments.map { it.toDomain() }
    )

    // Expenses
    fun ExpenseEntity.toDomain(): ExpenseRecord = ExpenseRecord(
        id = id,
        category = category,
        title = title,
        amount = amount,
        expenseDateMillis = expenseDateMillis,
        paymentMethod = paymentMethod,
        vendorName = vendorName,
        notes = notes,
        linkedStockItemId = linkedStockItemId,
        restockQty = restockQty,
        createdAt = createdAt
    )
}
