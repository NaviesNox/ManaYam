package com.manayam.app.core.repository

import android.net.Uri
import com.manayam.app.core.model.AppThemeMode
import com.manayam.app.core.model.BackupMetadata
import com.manayam.app.core.model.BluetoothDeviceInfo
import com.manayam.app.core.model.CateringProductionSummary
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.ExpenseDraft
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.MenuCategory
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderDraft
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaperWidth
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.StockMovement
import com.manayam.app.core.model.StockMovementType
import com.manayam.app.core.model.StoreProfile
import kotlinx.coroutines.flow.Flow
import java.io.File

interface ChannelRepository {
    fun observeChannels(includeInactive: Boolean = false): Flow<List<SalesChannel>>
    suspend fun getChannels(includeInactive: Boolean = false): List<SalesChannel>
    suspend fun getChannelById(id: Long): SalesChannel?
    suspend fun getChannelByCode(code: String): SalesChannel?
    suspend fun upsertChannel(channel: SalesChannel): Long
    suspend fun setChannelActive(id: Long, isActive: Boolean)
    suspend fun ensureDefaultChannelsSeeded()
}

interface MenuRepository {
    fun observeCategories(includeInactive: Boolean = false): Flow<List<MenuCategory>>
    suspend fun upsertCategory(category: MenuCategory): Long
    suspend fun deleteCategory(categoryId: Long)

    fun observeMenuItems(
        categoryId: Long? = null,
        query: String = "",
        includeInactive: Boolean = false
    ): Flow<List<MenuItem>>

    suspend fun getMenuItemById(id: Long): MenuItem?
    suspend fun upsertMenuItem(item: MenuItem): Long
    suspend fun setMenuItemActive(id: Long, isActive: Boolean)
    suspend fun deleteMenuItem(id: Long)
}

interface OrderRepository {
    fun observeOrders(
        orderKind: OrderKind? = null,
        channelId: Long? = null,
        fulfillmentStatus: FulfillmentStatus? = null,
        paymentStatus: PaymentStatus? = null,
        fromMillis: Long? = null,
        toMillis: Long? = null,
        searchQuery: String = ""
    ): Flow<List<OrderDetail>>

    fun observeUpcomingPreOrders(
        fromDueMillis: Long? = null,
        toDueMillis: Long? = null,
        includeCompleted: Boolean = false
    ): Flow<List<OrderDetail>>

    fun observeOrderDetail(orderId: Long): Flow<OrderDetail?>
    suspend fun getOrderById(orderId: Long): OrderDetail?
    suspend fun saveOrder(draft: OrderDraft): Long

    suspend fun recordPayment(
        orderId: Long,
        amount: Long,
        paymentMethod: String = "Tunai",
        paidAtMillis: Long = System.currentTimeMillis(),
        notes: String = ""
    ): OrderDetail

    suspend fun updateFulfillmentStatus(
        orderId: Long,
        newStatus: FulfillmentStatus,
        deductOrRestoreStock: Boolean = true
    ): OrderDetail

    suspend fun deleteOrder(orderId: Long)
}

interface InventoryRepository {
    fun observeStockItems(
        includeInactive: Boolean = false,
        lowStockOnly: Boolean = false
    ): Flow<List<StockItem>>

    fun observeLowStockCount(): Flow<Int>
    suspend fun getStockItemById(id: Long): StockItem?
    suspend fun upsertStockItem(item: StockItem): Long

    /**
     * Records a stock movement and updates `StockItem.currentQty`.
     * For [StockMovementType.IN_PURCHASE] and [StockMovementType.RESTORE_VOID], [quantity] is added;
     * for [StockMovementType.OUT_SALE], [quantity] is subtracted;
     * for [StockMovementType.ADJUSTMENT], [quantity] is applied as a signed delta.
     */
    suspend fun recordStockMovement(
        stockItemId: Long,
        type: StockMovementType,
        quantity: Double,
        unitCost: Long? = null,
        notes: String = "",
        referenceOrderId: Long? = null
    ): StockItem

    /**
     * Sets a stock item's quantity directly to [actualQty] (stock opname) and logs an
     * [StockMovementType.ADJUSTMENT] movement for the delta.
     */
    suspend fun adjustStockToActual(
        stockItemId: Long,
        actualQty: Double,
        notes: String = ""
    ): StockItem

    fun observeStockMovements(
        stockItemId: Long? = null,
        limit: Int = 100
    ): Flow<List<StockMovement>>

    suspend fun deleteStockItem(id: Long)
}

interface ExpenseRepository {
    fun observeExpenses(
        fromMillis: Long? = null,
        toMillis: Long? = null,
        category: ExpenseCategory? = null,
        searchQuery: String = ""
    ): Flow<List<ExpenseRecord>>

    suspend fun getExpenseById(id: Long): ExpenseRecord?
    suspend fun saveExpense(draft: ExpenseDraft): Long
    suspend fun deleteExpense(expenseId: Long)
}

interface ReportRepository {
    fun observeFinancialReport(startMillis: Long, endMillis: Long): Flow<FinancialReportSummary>
    suspend fun getFinancialReport(startMillis: Long, endMillis: Long): FinancialReportSummary

    fun observeCateringProductionSummary(
        fromDueMillis: Long,
        toDueMillis: Long
    ): Flow<CateringProductionSummary>

    suspend fun getCateringProductionSummary(
        fromDueMillis: Long,
        toDueMillis: Long
    ): CateringProductionSummary
}

interface BackupRepository {
    suspend fun exportBackupJson(): String
    suspend fun exportBackupToFile(): File
    suspend fun importBackupJson(
        jsonPayload: String,
        clearExisting: Boolean = true
    ): Result<BackupMetadata>
}

interface PreferencesRepository {
    val storeProfile: Flow<StoreProfile>
    val printerConfig: Flow<PrinterConfig>
    val themeMode: Flow<AppThemeMode>
    val hasCompletedOnboarding: Flow<Boolean>

    suspend fun getStoreProfile(): StoreProfile
    suspend fun updateStoreProfile(profile: StoreProfile)
    suspend fun getPrinterConfig(): PrinterConfig
    suspend fun updatePrinterConfig(config: PrinterConfig)
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setOnboardingCompleted(completed: Boolean = true)
}

interface DocumentExportService {
    suspend fun generateOrderInvoicePdf(order: OrderDetail, storeProfile: StoreProfile): File
    suspend fun generateFinancialReportPdf(
        report: FinancialReportSummary,
        storeProfile: StoreProfile
    ): File

    suspend fun exportOrdersCsv(
        orders: List<OrderDetail>,
        startMillis: Long,
        endMillis: Long
    ): File

    suspend fun exportExpensesCsv(
        expenses: List<ExpenseRecord>,
        startMillis: Long,
        endMillis: Long
    ): File

    suspend fun exportFinancialReportCsv(
        report: FinancialReportSummary,
        orders: List<OrderDetail>,
        expenses: List<ExpenseRecord>
    ): File

    fun buildWhatsAppInvoiceMessage(order: OrderDetail, storeProfile: StoreProfile): String
    fun getShareableUri(file: File): Uri
}

interface ThermalPrinterService {
    fun isBluetoothSupported(): Boolean
    fun isBluetoothEnabled(): Boolean
    fun hasBluetoothPermissions(): Boolean
    suspend fun getBondedPrinters(): Result<List<BluetoothDeviceInfo>>

    suspend fun printOrderReceipt(
        order: OrderDetail,
        storeProfile: StoreProfile,
        config: PrinterConfig
    ): Result<Unit>

    suspend fun printKitchenTicket(
        order: OrderDetail,
        config: PrinterConfig
    ): Result<Unit>

    suspend fun printDailySummary(
        report: FinancialReportSummary,
        storeProfile: StoreProfile,
        config: PrinterConfig
    ): Result<Unit>

    suspend fun printTestPage(
        storeProfile: StoreProfile,
        config: PrinterConfig
    ): Result<Unit>

    fun formatReceiptPreviewText(
        order: OrderDetail,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth = PaperWidth.MM_58
    ): String
}
