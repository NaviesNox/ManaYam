package com.manayam.app.core.model

import kotlinx.serialization.Serializable
import kotlin.math.round

// ============================================================================
// Shared Enums
// ============================================================================

@Serializable
enum class ChannelType(val label: String) {
    ONLINE_PLATFORM("Aplikasi Ojol"),
    DIRECT("Pesan Langsung")
}

@Serializable
enum class OrderKind(val label: String) {
    DAILY_RECAP("Jualan Harian"),
    PRE_ORDER("Pesanan Nanti")
}

@Serializable
enum class PaymentStatus(val label: String) {
    UNPAID("Belum Bayar"),
    DP_PARTIAL("Baru DP"),
    PAID("Sudah Lunas")
}

@Serializable
enum class FulfillmentStatus(val label: String) {
    SCHEDULED("Dijadwalkan"),
    IN_PROGRESS("Sedang Disiapkan"),
    COMPLETED("Sudah Selesai"),
    CANCELLED("Dibatalkan")
}

@Serializable
enum class ExpenseCategory(val label: String) {
    RAW_MATERIAL("Belanja Bahan"),
    PACKAGING("Kemasan & Box"),
    GAS_UTILITY("Gas, Listrik & Air"),
    LABOR("Gaji & Upah"),
    TRANSPORT("Bensin & Ongkir"),
    OTHER("Lain-lain")
}

@Serializable
enum class StockMovementType(val label: String) {
    IN_PURCHASE("Tambah dari Belanja"),
    OUT_SALE("Terpakai Jualan"),
    ADJUSTMENT("Koreksi Stok"),
    RESTORE_VOID("Kembali (Batal)")
}

@Serializable
enum class PaperWidth(
    val widthMm: Int,
    val charsPerLine: Int,
    val label: String
) {
    MM_58(widthMm = 58, charsPerLine = 32, label = "Kertas Kecil (58mm)"),
    MM_80(widthMm = 80, charsPerLine = 48, label = "Kertas Lebar (80mm)")
}

@Serializable
enum class AppThemeMode(val label: String) {
    SYSTEM("Ikuti Pengaturan HP"),
    LIGHT("Tampilan Terang"),
    DARK("Tampilan Gelap")
}

// ============================================================================
// Channels, Menu, Add-ons & Recipes
// ============================================================================

@Serializable
data class SalesChannel(
    val id: Long = 0L,
    val code: String,
    val name: String,
    val type: ChannelType,
    val defaultCommissionPct: Double = 0.0,
    val colorHex: String = "#C84B11",
    val isActive: Boolean = true,
    val isBuiltIn: Boolean = false,
    val sortOrder: Int = 0
)

@Serializable
data class MenuCategory(
    val id: Long = 0L,
    val name: String,
    val sortOrder: Int = 0,
    val isActive: Boolean = true
)

@Serializable
data class MenuAddon(
    val id: Long = 0L,
    val menuItemId: Long = 0L,
    val name: String,
    val price: Long,
    val hppCost: Long = 0L,
    val isAvailable: Boolean = true
)

@Serializable
data class RecipeIngredientLink(
    val id: Long = 0L,
    val menuItemId: Long = 0L,
    val stockItemId: Long,
    val stockItemName: String = "",
    val unit: String = "",
    val quantityRequired: Double,
    val unitCostSnapshot: Long = 0L
)

/**
 * Represents a menu item or catering package.
 *
 * [channelPrices] maps a channel key (canonical `SalesChannel.code` such as `"GOFOOD"`,
 * with fallback lookup by `SalesChannel.id.toString()`) to its custom Rupiah selling price.
 */
@Serializable
data class MenuItem(
    val id: Long = 0L,
    val categoryId: Long? = null,
    val categoryName: String = "",
    val sku: String = "",
    val name: String,
    val description: String = "",
    val isPackage: Boolean = false,
    val packageContents: String = "",
    val basePrice: Long,
    val hppCost: Long = 0L,
    val channelPrices: Map<String, Long> = emptyMap(),
    val addons: List<MenuAddon> = emptyList(),
    val recipeLinks: List<RecipeIngredientLink> = emptyList(),
    val isActive: Boolean = true,
    val updatedAt: Long = 0L
) {
    fun priceForChannel(channel: SalesChannel): Long {
        return channelPrices[channel.code]
            ?: channelPrices[channel.code.uppercase()]
            ?: channelPrices[channel.id.toString()]
            ?: basePrice
    }
}

// ============================================================================
// Inventory & Stock Movements
// ============================================================================

@Serializable
data class StockItem(
    val id: Long = 0L,
    val name: String,
    val unit: String,
    val currentQty: Double = 0.0,
    val minThresholdQty: Double = 0.0,
    val costPerUnit: Long = 0L,
    val isActive: Boolean = true,
    val updatedAt: Long = 0L
) {
    val isLowStock: Boolean
        get() = isActive && currentQty <= minThresholdQty
}

@Serializable
data class StockMovement(
    val id: Long = 0L,
    val stockItemId: Long,
    val stockItemName: String = "",
    val unit: String = "",
    val type: StockMovementType,
    val deltaQty: Double,
    val balanceAfter: Double = 0.0,
    val unitCost: Long = 0L,
    val referenceOrderId: Long? = null,
    val notes: String = "",
    val createdAt: Long = 0L
)

// ============================================================================
// Orders (Daily Recap & Pre-Order / Catering) & Payments
// ============================================================================

@Serializable
data class SelectedAddonSnapshot(
    val addonId: Long? = null,
    val name: String,
    val price: Long,
    val hppCost: Long = 0L,
    val quantity: Int = 1
) {
    val totalPrice: Long
        get() = price * quantity

    val totalHppCost: Long
        get() = hppCost * quantity
}

@Serializable
data class OrderItemDraft(
    val menuItemId: Long? = null,
    val menuNameSnapshot: String,
    val isPackageSnapshot: Boolean = false,
    val packageContentsSnapshot: String = "",
    val quantity: Int,
    val unitPrice: Long,
    val unitHppSnapshot: Long = 0L,
    val selectedAddons: List<SelectedAddonSnapshot> = emptyList(),
    val notes: String = ""
) {
    val addonsPerUnitPrice: Long
        get() = selectedAddons.sumOf { it.totalPrice }

    val addonsPerUnitHpp: Long
        get() = selectedAddons.sumOf { it.totalHppCost }

    val lineSubtotal: Long
        get() = (unitPrice + addonsPerUnitPrice) * quantity

    val lineHppTotal: Long
        get() = (unitHppSnapshot + addonsPerUnitHpp) * quantity
}

@Serializable
data class OrderItemDetail(
    val id: Long = 0L,
    val orderId: Long = 0L,
    val menuItemId: Long? = null,
    val menuNameSnapshot: String,
    val isPackageSnapshot: Boolean = false,
    val packageContentsSnapshot: String = "",
    val quantity: Int,
    val unitPrice: Long,
    val unitHppSnapshot: Long = 0L,
    val selectedAddons: List<SelectedAddonSnapshot> = emptyList(),
    val lineSubtotal: Long = (unitPrice + selectedAddons.sumOf { it.totalPrice }) * quantity,
    val lineHppTotal: Long = (unitHppSnapshot + selectedAddons.sumOf { it.totalHppCost }) * quantity,
    val notes: String = ""
)

@Serializable
data class OrderPaymentRecord(
    val id: Long = 0L,
    val orderId: Long = 0L,
    val amount: Long,
    val paymentMethod: String = "Tunai",
    val paidAt: Long,
    val notes: String = ""
)

@Serializable
data class OrderDraft(
    val id: Long? = null,
    val orderKind: OrderKind,
    val channelId: Long,
    val externalOrderRef: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val orderDateMillis: Long,
    val scheduledDueMillis: Long? = null,
    val items: List<OrderItemDraft>,
    val deliveryFee: Long = 0L,
    val discountAmount: Long = 0L,
    val platformCommissionPct: Double = 0.0,
    val manualNetPayoutOverride: Long? = null,
    val initialPaidAmount: Long = 0L,
    val paymentMethod: String = "Tunai",
    val fulfillmentStatus: FulfillmentStatus = if (orderKind == OrderKind.DAILY_RECAP) {
        FulfillmentStatus.COMPLETED
    } else {
        FulfillmentStatus.SCHEDULED
    },
    val deductStockNow: Boolean = (orderKind == OrderKind.DAILY_RECAP),
    val notes: String = ""
)

@Serializable
data class OrderDetail(
    val id: Long = 0L,
    val orderNumber: String,
    val orderKind: OrderKind,
    val channelId: Long,
    val channelCode: String = "",
    val channelName: String = "",
    val channelType: ChannelType = ChannelType.DIRECT,
    val externalOrderRef: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val orderDateMillis: Long,
    val scheduledDueMillis: Long? = null,
    val grossSubtotal: Long,
    val deliveryFee: Long = 0L,
    val discountAmount: Long = 0L,
    val platformCommissionPct: Double = 0.0,
    val platformFeeAmount: Long = 0L,
    val isNetManualOverride: Boolean = false,
    val netPayoutAmount: Long,
    val totalEstimatedHpp: Long = 0L,
    val paymentStatus: PaymentStatus,
    val paidAmount: Long = 0L,
    val paymentMethod: String = "Tunai",
    val fulfillmentStatus: FulfillmentStatus,
    val stockDeducted: Boolean = false,
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val items: List<OrderItemDetail> = emptyList(),
    val payments: List<OrderPaymentRecord> = emptyList()
) {
    val totalCustomerBill: Long
        get() = (grossSubtotal - discountAmount + deliveryFee).coerceAtLeast(0L)

    val remainingBalance: Long
        get() = (totalCustomerBill - paidAmount).coerceAtLeast(0L)

    val estimatedGrossProfit: Long
        get() = netPayoutAmount - totalEstimatedHpp
}

// ============================================================================
// Expenses
// ============================================================================

@Serializable
data class ExpenseDraft(
    val id: Long? = null,
    val category: ExpenseCategory,
    val title: String,
    val amount: Long,
    val expenseDateMillis: Long,
    val paymentMethod: String = "Tunai",
    val vendorName: String = "",
    val notes: String = "",
    val linkedStockItemId: Long? = null,
    val restockQty: Double? = null
)

@Serializable
data class ExpenseRecord(
    val id: Long = 0L,
    val category: ExpenseCategory,
    val title: String,
    val amount: Long,
    val expenseDateMillis: Long,
    val paymentMethod: String = "Tunai",
    val vendorName: String = "",
    val notes: String = "",
    val linkedStockItemId: Long? = null,
    val restockQty: Double? = null,
    val createdAt: Long = 0L
)

// ============================================================================
// Financial Reports & Catering Kitchen Production Projections
// ============================================================================

@Serializable
data class ChannelBreakdownItem(
    val channelId: Long,
    val channelCode: String,
    val channelName: String,
    val channelType: ChannelType,
    val colorHex: String = "#C84B11",
    val completedOrderCount: Int,
    val grossRevenue: Long,
    val platformFeeTotal: Long,
    val netRevenue: Long,
    val shareOfNetPct: Double = 0.0
)

@Serializable
data class TopMenuStat(
    val menuItemId: Long? = null,
    val menuName: String,
    val quantitySold: Int,
    val grossSalesAmount: Long,
    val estimatedHppAmount: Long = 0L
) {
    val estimatedGrossProfit: Long
        get() = grossSalesAmount - estimatedHppAmount
}

/**
 * Separates realized revenue/profit metrics from `FulfillmentStatus.COMPLETED` orders
 * versus active Pre-Order pipeline receivables (`SCHEDULED` / `IN_PROGRESS`).
 */
@Serializable
data class FinancialReportSummary(
    val startMillis: Long,
    val endMillis: Long,
    val completedOrderCount: Int = 0,
    val cancelledOrderCount: Int = 0,
    val grossSales: Long = 0L,
    val totalDiscounts: Long = 0L,
    val totalDeliveryFees: Long = 0L,
    val totalPlatformFees: Long = 0L,
    val netRevenue: Long = 0L,
    val totalEstimatedHpp: Long = 0L,
    val grossProfit: Long = netRevenue - totalEstimatedHpp,
    val totalExpenses: Long = 0L,
    val netProfit: Long = grossProfit - totalExpenses,
    val activePreOrderCount: Int = 0,
    val activePreOrderTotalValue: Long = 0L,
    val activePreOrderDpReceived: Long = 0L,
    val activePreOrderRemainingReceivable: Long = 0L,
    val channelBreakdown: List<ChannelBreakdownItem> = emptyList(),
    val topMenus: List<TopMenuStat> = emptyList(),
    val expensesByCategory: Map<ExpenseCategory, Long> = emptyMap()
)

@Serializable
data class CateringMenuTotal(
    val menuItemId: Long? = null,
    val menuName: String,
    val isPackage: Boolean = false,
    val packageContents: String = "",
    val totalPortions: Int,
    val orderCount: Int = 0,
    val addonSummary: String = ""
)

@Serializable
data class RequiredIngredientProjection(
    val stockItemId: Long,
    val stockItemName: String,
    val unit: String,
    val requiredQty: Double,
    val availableQty: Double,
    val costPerUnit: Long = 0L
) {
    val shortageQty: Double
        get() = (requiredQty - availableQty).coerceAtLeast(0.0)

    val isShortage: Boolean
        get() = shortageQty > 0.0

    val estimatedPurchaseCost: Long
        get() = round(shortageQty * costPerUnit).toLong()
}

@Serializable
data class CateringProductionSummary(
    val fromMillis: Long,
    val toMillis: Long,
    val scheduledOrderCount: Int = 0,
    val totalPortions: Int = 0,
    val menuTotals: List<CateringMenuTotal> = emptyList(),
    val ingredientProjections: List<RequiredIngredientProjection> = emptyList()
) {
    val totalEstimatedShortageCost: Long
        get() = ingredientProjections.sumOf { it.estimatedPurchaseCost }
}

// ============================================================================
// Store Profile, Printer, Backup & Commission Results
// ============================================================================

@Serializable
data class StoreProfile(
    val storeName: String = "ManaYam",
    val tagline: String = "Kuliner Ayam & Katering",
    val address: String = "",
    val phone: String = "",
    val bankPaymentInfo: String = "",
    val receiptFooterNote: String = "Terima kasih atas pesanan Anda!",
    val trackPaymentStatus: Boolean = true
)

@Serializable
data class PrinterConfig(
    val pairedDeviceName: String = "",
    val pairedDeviceAddress: String = "",
    val paperWidth: PaperWidth = PaperWidth.MM_58,
    val autoPrintOnSave: Boolean = false,
    val printStoreHeader: Boolean = true
) {
    val isConfigured: Boolean
        get() = pairedDeviceAddress.isNotBlank()
}

@Serializable
data class BluetoothDeviceInfo(
    val name: String,
    val address: String,
    val isBonded: Boolean = true
)

@Serializable
data class CommissionResult(
    val grossSubtotal: Long,
    val discountAmount: Long,
    val deliveryFee: Long,
    val customerTotalBill: Long,
    val commissionBaseAmount: Long,
    val commissionPct: Double,
    val estimatedCommissionFee: Long,
    val platformFeeAmount: Long,
    val calculatedNetPayout: Long,
    val netPayoutAmount: Long,
    val isNetManualOverride: Boolean
)

@Serializable
data class BackupMetadata(
    val createdAtMillis: Long,
    val appVersion: String = "1.0.0",
    val channelCount: Int = 0,
    val menuCount: Int = 0,
    val stockCount: Int = 0,
    val orderCount: Int = 0,
    val expenseCount: Int = 0
)
