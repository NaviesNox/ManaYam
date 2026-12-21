package com.manayam.app.ui.recap

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.manayam.app.core.model.CommissionResult
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.MenuCategory
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderDraft
import com.manayam.app.core.model.OrderItemDraft
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.repository.ChannelRepository
import com.manayam.app.core.repository.DocumentExportService
import com.manayam.app.core.repository.InventoryRepository
import com.manayam.app.core.repository.MenuRepository
import com.manayam.app.core.repository.OrderRepository
import com.manayam.app.core.repository.PreferencesRepository
import com.manayam.app.core.repository.ThermalPrinterService
import com.manayam.app.core.util.CommissionCalculator
import com.manayam.app.core.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

val RECAP_PAYMENT_METHODS = listOf("Transfer Bank", "Tunai", "QRIS", "Saldo Platform")

data class RecapCartLine(
    val lineKey: String = UUID.randomUUID().toString(),
    val menuItemId: Long? = null,
    val menuName: String,
    val isPackage: Boolean = false,
    val packageContents: String = "",
    val unitPrice: Long,
    val unitHpp: Long = 0L,
    val quantity: Int = 1,
    val selectedAddons: List<SelectedAddonSnapshot> = emptyList(),
    val notes: String = ""
) {
    val isPlainLine: Boolean
        get() = selectedAddons.isEmpty() && notes.isBlank()

    val lineSubtotal: Long
        get() = (unitPrice + selectedAddons.sumOf { it.totalPrice }) * quantity

    val lineHppTotal: Long
        get() = (unitHpp + selectedAddons.sumOf { it.totalHppCost }) * quantity

    fun toOrderItemDraft(): OrderItemDraft = OrderItemDraft(
        menuItemId = menuItemId,
        menuNameSnapshot = menuName,
        isPackageSnapshot = isPackage,
        packageContentsSnapshot = packageContents,
        quantity = quantity,
        unitPrice = unitPrice,
        unitHppSnapshot = unitHpp,
        selectedAddons = selectedAddons,
        notes = notes
    )
}

data class RecapStockWarning(
    val stockItemId: Long,
    val stockItemName: String,
    val unit: String,
    val neededQty: Double,
    val availableQty: Double,
    val isInsufficient: Boolean
)

data class SharePdfPayload(
    val uri: Uri,
    val caption: String,
    val customerPhone: String
)

data class QuickRecapUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val editOrderId: Long? = null,
    val editOrderNumber: String = "",
    val channels: List<SalesChannel> = emptyList(),
    val selectedChannelId: Long? = null,
    val categories: List<MenuCategory> = emptyList(),
    val selectedCategoryId: Long? = null,
    val searchQuery: String = "",
    val menuItems: List<MenuItem> = emptyList(),
    val stockItems: List<StockItem> = emptyList(),
    val cartLines: List<RecapCartLine> = emptyList(),
    val orderDateMillis: Long = System.currentTimeMillis(),
    val externalOrderRef: String = "",
    val customerName: String = "",
    val paymentMethod: String = "Saldo Platform",
    val initialPaymentStatus: PaymentStatus = PaymentStatus.PAID,
    val dpAmountText: String = "",
    val discountText: String = "",
    val deliveryFeeText: String = "",
    val commissionPctOverride: Double? = null,
    val manualNetOverrideText: String = "",
    val notes: String = "",
    val storeProfile: StoreProfile = StoreProfile(),
    val printerConfig: PrinterConfig = PrinterConfig(),
    val savedConfirmationOrder: OrderDetail? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val selectedChannel: SalesChannel?
        get() = channels.firstOrNull { it.id == selectedChannelId } ?: channels.firstOrNull()

    val filteredMenuItems: List<MenuItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return menuItems.filter { item ->
                val catOk = selectedCategoryId == null || item.categoryId == selectedCategoryId
                val queryOk = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.sku.lowercase().contains(q) ||
                    item.categoryName.lowercase().contains(q)
                catOk && queryOk
            }
        }

    val totalItemCount: Int
        get() = cartLines.sumOf { it.quantity }

    val grossSubtotal: Long
        get() = cartLines.sumOf { it.lineSubtotal }

    val discountAmount: Long
        get() = Formatters.parseRupiahDigits(discountText)

    val deliveryFee: Long
        get() = Formatters.parseRupiahDigits(deliveryFeeText)

    val activeCommissionPct: Double
        get() = commissionPctOverride ?: (selectedChannel?.defaultCommissionPct ?: 0.0)

    val manualNetOverrideAmount: Long?
        get() = manualNetOverrideText.takeIf { it.any(Char::isDigit) }
            ?.let { Formatters.parseRupiahDigits(it) }

    val commissionResult: CommissionResult
        get() = CommissionCalculator.calculate(
            grossSubtotal = grossSubtotal,
            commissionPct = activeCommissionPct,
            discountAmount = discountAmount,
            deliveryFee = deliveryFee,
            manualNetOverride = manualNetOverrideAmount
        )

    val totalEstimatedHpp: Long
        get() = cartLines.sumOf { it.lineHppTotal }

    val estimatedGrossProfit: Long
        get() = commissionResult.netPayoutAmount - totalEstimatedHpp

    val resolvedInitialPaidAmount: Long
        get() = if (!storeProfile.trackPaymentStatus) {
            commissionResult.customerTotalBill
        } else when (initialPaymentStatus) {
            PaymentStatus.UNPAID -> 0L
            PaymentStatus.DP_PARTIAL -> Formatters.parseRupiahDigits(dpAmountText)
                .coerceIn(0L, commissionResult.customerTotalBill)
            PaymentStatus.PAID -> commissionResult.customerTotalBill
        }

    val stockWarnings: List<RecapStockWarning>
        get() {
            if (cartLines.isEmpty() || stockItems.isEmpty()) return emptyList()
            val stockMap = stockItems.associateBy { it.id }
            val menuMap = menuItems.associateBy { it.id }
            val neededByStock = mutableMapOf<Long, Double>()
            cartLines.forEach { line ->
                val menu = line.menuItemId?.let { menuMap[it] } ?: return@forEach
                menu.recipeLinks.forEach { link ->
                    val current = neededByStock[link.stockItemId] ?: 0.0
                    neededByStock[link.stockItemId] = current + (link.quantityRequired * line.quantity)
                }
            }
            return neededByStock.mapNotNull { (stockId, needed) ->
                val stock = stockMap[stockId] ?: return@mapNotNull null
                val insufficient = stock.currentQty < needed
                if (insufficient || stock.isLowStock) {
                    RecapStockWarning(
                        stockItemId = stock.id,
                        stockItemName = stock.name,
                        unit = stock.unit,
                        neededQty = needed,
                        availableQty = stock.currentQty,
                        isInsufficient = insufficient
                    )
                } else {
                    null
                }
            }.sortedWith(compareByDescending<RecapStockWarning> { it.isInsufficient }.thenBy { it.stockItemName })
        }

    fun totalQtyForMenu(menuItemId: Long): Int =
        cartLines.filter { it.menuItemId == menuItemId }.sumOf { it.quantity }

    fun plainQtyForMenu(menuItemId: Long): Int =
        cartLines.firstOrNull { it.menuItemId == menuItemId && it.isPlainLine }?.quantity ?: 0
}

enum class SalesDateFilter(val label: String) {
    TODAY("Hari Ini"),
    LAST_7_DAYS("7 Hari"),
    THIS_MONTH("Bulan Ini"),
    ALL("Semua")
}

private data class HistoryFilterState(
    val dateFilter: SalesDateFilter = SalesDateFilter.TODAY,
    val channelId: Long? = null,
    val searchQuery: String = ""
)

data class SalesHistoryUiState(
    val isLoading: Boolean = true,
    val dateFilter: SalesDateFilter = SalesDateFilter.TODAY,
    val selectedChannelId: Long? = null,
    val searchQuery: String = "",
    val channels: List<SalesChannel> = emptyList(),
    val orders: List<OrderDetail> = emptyList(),
    val storeProfile: StoreProfile = StoreProfile(),
    val printerConfig: PrinterConfig = PrinterConfig(),
    val selectedOrder: OrderDetail? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val totalOrders: Int get() = orders.size
    val totalNetRevenue: Long
        get() = orders.filter { it.fulfillmentStatus != FulfillmentStatus.CANCELLED }
            .sumOf { it.netPayoutAmount }
    val totalEstimatedProfit: Long
        get() = orders.filter { it.fulfillmentStatus != FulfillmentStatus.CANCELLED }
            .sumOf { it.estimatedGrossProfit }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RecapViewModel(
    private val channelRepository: ChannelRepository,
    private val menuRepository: MenuRepository,
    private val orderRepository: OrderRepository,
    private val inventoryRepository: InventoryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val documentExportService: DocumentExportService,
    private val thermalPrinterService: ThermalPrinterService
) : ViewModel() {

    private val _recapState = MutableStateFlow(QuickRecapUiState())
    val recapState: StateFlow<QuickRecapUiState> = _recapState.asStateFlow()

    private val historyFilter = MutableStateFlow(HistoryFilterState())
    private val historySelectedOrder = MutableStateFlow<OrderDetail?>(null)
    private val historyFeedback = MutableStateFlow<String?>(null)
    private val historyError = MutableStateFlow<String?>(null)

    private var loadedEditOrderId: Long? = null
    private var hasInitializedForSession: Boolean = false

    val historyState: StateFlow<SalesHistoryUiState> = historyFilter
        .flatMapLatest { filter ->
            val (fromMillis, toMillis) = resolveHistoryRange(filter.dateFilter)
            combine(
                channelRepository.observeChannels(includeInactive = false),
                orderRepository.observeOrders(
                    orderKind = null,
                    channelId = filter.channelId,
                    fromMillis = fromMillis,
                    toMillis = toMillis,
                    searchQuery = filter.searchQuery
                ),
                preferencesRepository.storeProfile,
                preferencesRepository.printerConfig,
                combine(historySelectedOrder, historyFeedback, historyError) { sel, fb, err ->
                    Triple(sel, fb, err)
                }
            ) { channels, rawOrders, profile, printer, (selected, fb, err) ->
                val completedOrRecap = rawOrders
                    .filter {
                        it.orderKind == OrderKind.DAILY_RECAP ||
                            it.fulfillmentStatus == FulfillmentStatus.COMPLETED
                    }
                    .sortedByDescending { it.orderDateMillis }
                val refreshedSelected = selected?.let { current ->
                    completedOrRecap.firstOrNull { it.id == current.id } ?: current
                }
                SalesHistoryUiState(
                    isLoading = false,
                    dateFilter = filter.dateFilter,
                    selectedChannelId = filter.channelId,
                    searchQuery = filter.searchQuery,
                    channels = channels,
                    orders = completedOrRecap,
                    storeProfile = profile,
                    printerConfig = printer,
                    selectedOrder = refreshedSelected,
                    feedbackMessage = fb,
                    errorMessage = err
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SalesHistoryUiState()
        )

    init {
        viewModelScope.launch {
            combine(
                channelRepository.observeChannels(includeInactive = false),
                menuRepository.observeCategories(includeInactive = false),
                menuRepository.observeMenuItems(includeInactive = false),
                inventoryRepository.observeStockItems(includeInactive = false),
                combine(
                    preferencesRepository.storeProfile,
                    preferencesRepository.printerConfig
                ) { profile, printer -> profile to printer }
            ) { channels, categories, menus, stocks, (profile, printer) ->
                RecapReferenceData(channels, categories, menus, stocks, profile, printer)
            }.collect { ref ->
                _recapState.update { state ->
                    val defaultChannel = state.selectedChannelId?.takeIf { id ->
                        ref.channels.any { it.id == id }
                    } ?: ref.channels.firstOrNull()?.id
                    val defaultPayment = if (state.editOrderId == null && state.selectedChannelId == null) {
                        defaultPaymentMethodFor(ref.channels.firstOrNull { it.id == defaultChannel })
                    } else {
                        state.paymentMethod
                    }
                    state.copy(
                        isLoading = false,
                        channels = ref.channels,
                        selectedChannelId = defaultChannel,
                        categories = ref.categories,
                        menuItems = ref.menus,
                        stockItems = ref.stocks,
                        storeProfile = ref.profile,
                        printerConfig = ref.printer,
                        paymentMethod = defaultPayment
                    )
                }
            }
        }
    }

    private data class RecapReferenceData(
        val channels: List<SalesChannel>,
        val categories: List<MenuCategory>,
        val menus: List<MenuItem>,
        val stocks: List<StockItem>,
        val profile: StoreProfile,
        val printer: PrinterConfig
    )

    fun prepareOrderSession(editOrderId: Long?) {
        if (editOrderId == null) {
            if (loadedEditOrderId != null) {
                resetDraft()
            }
            hasInitializedForSession = true
            return
        }
        if (hasInitializedForSession && loadedEditOrderId == editOrderId) return
        loadedEditOrderId = editOrderId
        hasInitializedForSession = true
        viewModelScope.launch {
            val order = orderRepository.getOrderById(editOrderId)
            if (order == null) {
                _recapState.update { it.copy(errorMessage = "Catatan jualan tidak ditemukan.") }
                return@launch
            }
            val lines = order.items.map { item ->
                RecapCartLine(
                    menuItemId = item.menuItemId,
                    menuName = item.menuNameSnapshot,
                    isPackage = item.isPackageSnapshot,
                    packageContents = item.packageContentsSnapshot,
                    unitPrice = item.unitPrice,
                    unitHpp = item.unitHppSnapshot,
                    quantity = item.quantity,
                    selectedAddons = item.selectedAddons,
                    notes = item.notes
                )
            }
            _recapState.update { state ->
                state.copy(
                    editOrderId = order.id,
                    editOrderNumber = order.orderNumber,
                    selectedChannelId = order.channelId,
                    cartLines = lines,
                    orderDateMillis = order.orderDateMillis,
                    externalOrderRef = order.externalOrderRef,
                    customerName = order.customerName,
                    paymentMethod = order.paymentMethod.ifBlank { "Tunai" },
                    initialPaymentStatus = order.paymentStatus,
                    dpAmountText = if (order.paymentStatus == PaymentStatus.DP_PARTIAL && order.paidAmount > 0L) {
                        order.paidAmount.toString()
                    } else {
                        ""
                    },
                    discountText = order.discountAmount.takeIf { it > 0L }?.toString().orEmpty(),
                    deliveryFeeText = order.deliveryFee.takeIf { it > 0L }?.toString().orEmpty(),
                    commissionPctOverride = order.platformCommissionPct,
                    manualNetOverrideText = if (order.isNetManualOverride) {
                        order.netPayoutAmount.toString()
                    } else {
                        ""
                    },
                    notes = order.notes,
                    savedConfirmationOrder = null,
                    errorMessage = null
                )
            }
        }
    }

    fun resetDraft() {
        loadedEditOrderId = null
        _recapState.update { state ->
            val firstChannel = state.channels.firstOrNull()
            state.copy(
                editOrderId = null,
                editOrderNumber = "",
                selectedChannelId = firstChannel?.id,
                selectedCategoryId = null,
                searchQuery = "",
                cartLines = emptyList(),
                orderDateMillis = System.currentTimeMillis(),
                externalOrderRef = "",
                customerName = "",
                paymentMethod = defaultPaymentMethodFor(firstChannel),
                initialPaymentStatus = PaymentStatus.PAID,
                dpAmountText = "",
                discountText = "",
                deliveryFeeText = "",
                commissionPctOverride = null,
                manualNetOverrideText = "",
                notes = "",
                savedConfirmationOrder = null,
                errorMessage = null
            )
        }
    }

    fun selectChannel(channel: SalesChannel) {
        _recapState.update { state ->
            val menuById = state.menuItems.associateBy { it.id }
            val repricedCart = state.cartLines.map { line ->
                val menu = line.menuItemId?.let { menuById[it] }
                if (menu != null) {
                    line.copy(unitPrice = menu.priceForChannel(channel))
                } else {
                    line
                }
            }
            val changedChannel = state.selectedChannelId != channel.id
            state.copy(
                selectedChannelId = channel.id,
                cartLines = repricedCart,
                commissionPctOverride = if (changedChannel) channel.defaultCommissionPct else state.commissionPctOverride,
                manualNetOverrideText = if (changedChannel) "" else state.manualNetOverrideText,
                paymentMethod = if (changedChannel && state.editOrderId == null) {
                    defaultPaymentMethodFor(channel)
                } else {
                    state.paymentMethod
                }
            )
        }
    }

    fun selectCategory(categoryId: Long?) {
        _recapState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun updateSearchQuery(query: String) {
        _recapState.update { it.copy(searchQuery = query) }
    }

    fun incrementPlainMenu(menuItem: MenuItem) {
        val channel = _recapState.value.selectedChannel ?: return
        val unitPrice = menuItem.priceForChannel(channel)
        _recapState.update { state ->
            val idx = state.cartLines.indexOfFirst { it.menuItemId == menuItem.id && it.isPlainLine }
            val updated = if (idx >= 0) {
                state.cartLines.toMutableList().apply {
                    val existing = this[idx]
                    this[idx] = existing.copy(
                        quantity = existing.quantity + 1,
                        unitPrice = unitPrice
                    )
                }
            } else {
                state.cartLines + RecapCartLine(
                    menuItemId = menuItem.id,
                    menuName = menuItem.name,
                    isPackage = menuItem.isPackage,
                    packageContents = menuItem.packageContents,
                    unitPrice = unitPrice,
                    unitHpp = menuItem.hppCost,
                    quantity = 1
                )
            }
            state.copy(cartLines = updated, errorMessage = null)
        }
    }

    fun decrementPlainMenu(menuItem: MenuItem) {
        _recapState.update { state ->
            val plainIdx = state.cartLines.indexOfFirst { it.menuItemId == menuItem.id && it.isPlainLine }
            val targetIdx = if (plainIdx >= 0) {
                plainIdx
            } else {
                state.cartLines.indexOfLast { it.menuItemId == menuItem.id }
            }
            if (targetIdx < 0) return@update state
            val updated = state.cartLines.toMutableList().apply {
                val existing = this[targetIdx]
                if (existing.quantity <= 1) removeAt(targetIdx)
                else this[targetIdx] = existing.copy(quantity = existing.quantity - 1)
            }
            state.copy(cartLines = updated)
        }
    }

    fun addCustomizedLine(
        menuItem: MenuItem,
        quantity: Int,
        selectedAddons: List<SelectedAddonSnapshot>,
        notes: String
    ) {
        val channel = _recapState.value.selectedChannel ?: return
        val safeQty = quantity.coerceAtLeast(1)
        val unitPrice = menuItem.priceForChannel(channel)
        val cleanedNotes = notes.trim()
        _recapState.update { state ->
            val matchIdx = state.cartLines.indexOfFirst {
                it.menuItemId == menuItem.id &&
                    it.notes == cleanedNotes &&
                    it.selectedAddons == selectedAddons
            }
            val updated = if (matchIdx >= 0) {
                state.cartLines.toMutableList().apply {
                    val existing = this[matchIdx]
                    this[matchIdx] = existing.copy(quantity = existing.quantity + safeQty)
                }
            } else {
                state.cartLines + RecapCartLine(
                    menuItemId = menuItem.id,
                    menuName = menuItem.name,
                    isPackage = menuItem.isPackage,
                    packageContents = menuItem.packageContents,
                    unitPrice = unitPrice,
                    unitHpp = menuItem.hppCost,
                    quantity = safeQty,
                    selectedAddons = selectedAddons,
                    notes = cleanedNotes
                )
            }
            state.copy(cartLines = updated, errorMessage = null)
        }
    }

    fun updateCartLineQuantity(lineKey: String, newQty: Int) {
        _recapState.update { state ->
            val updated = if (newQty <= 0) {
                state.cartLines.filterNot { it.lineKey == lineKey }
            } else {
                state.cartLines.map { line ->
                    if (line.lineKey == lineKey) line.copy(quantity = newQty) else line
                }
            }
            state.copy(cartLines = updated)
        }
    }

    fun removeCartLine(lineKey: String) {
        _recapState.update { state ->
            state.copy(cartLines = state.cartLines.filterNot { it.lineKey == lineKey })
        }
    }

    fun updateDiscountText(raw: String) {
        _recapState.update { it.copy(discountText = raw.filter(Char::isDigit)) }
    }

    fun updateDeliveryFeeText(raw: String) {
        _recapState.update { it.copy(deliveryFeeText = raw.filter(Char::isDigit)) }
    }

    fun updateExternalOrderRef(value: String) {
        _recapState.update { it.copy(externalOrderRef = value) }
    }

    fun updateCustomerName(value: String) {
        _recapState.update { it.copy(customerName = value) }
    }

    fun updatePaymentMethod(method: String) {
        _recapState.update { it.copy(paymentMethod = method) }
    }

    fun updateInitialPaymentStatus(status: PaymentStatus) {
        _recapState.update { it.copy(initialPaymentStatus = status, errorMessage = null) }
    }

    fun updateDpAmount(raw: String) {
        _recapState.update { it.copy(dpAmountText = raw.filter(Char::isDigit), errorMessage = null) }
    }

    fun updateNotes(value: String) {
        _recapState.update { it.copy(notes = value) }
    }

    fun updateManualNetOverride(raw: String) {
        _recapState.update { it.copy(manualNetOverrideText = raw.filter(Char::isDigit)) }
    }

    fun resetManualNetOverride() {
        _recapState.update { it.copy(manualNetOverrideText = "") }
    }

    fun saveRecap() {
        val snapshot = _recapState.value
        val channel = snapshot.selectedChannel
        if (channel == null) {
            _recapState.update { it.copy(errorMessage = "Pilih asal pesanan terlebih dahulu.") }
            return
        }
        if (snapshot.cartLines.isEmpty()) {
            _recapState.update { it.copy(errorMessage = "Pilih minimal 1 menu dulu ya.") }
            return
        }
        if (snapshot.storeProfile.trackPaymentStatus &&
            snapshot.initialPaymentStatus == PaymentStatus.DP_PARTIAL &&
            Formatters.parseRupiahDigits(snapshot.dpAmountText) <= 0L
        ) {
            _recapState.update { it.copy(errorMessage = "Isi jumlah uang muka (DP) dulu, atau pilih Belum Bayar / Sudah Lunas.") }
            return
        }
        if (snapshot.isSaving) return

        viewModelScope.launch {
            _recapState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                val commission = snapshot.commissionResult
                val draft = OrderDraft(
                    id = snapshot.editOrderId,
                    orderKind = OrderKind.DAILY_RECAP,
                    channelId = channel.id,
                    externalOrderRef = snapshot.externalOrderRef.trim(),
                    customerName = snapshot.customerName.trim(),
                    orderDateMillis = snapshot.orderDateMillis,
                    items = snapshot.cartLines.map { it.toOrderItemDraft() },
                    deliveryFee = snapshot.deliveryFee,
                    discountAmount = snapshot.discountAmount,
                    platformCommissionPct = snapshot.activeCommissionPct,
                    manualNetPayoutOverride = snapshot.manualNetOverrideAmount,
                    initialPaidAmount = snapshot.resolvedInitialPaidAmount,
                    paymentMethod = snapshot.paymentMethod,
                    fulfillmentStatus = FulfillmentStatus.COMPLETED,
                    deductStockNow = true,
                    notes = snapshot.notes.trim()
                )
                val savedId = orderRepository.saveOrder(draft)
                orderRepository.getOrderById(savedId)
            }.onSuccess { savedOrder ->
                _recapState.update {
                    it.copy(
                        isSaving = false,
                        savedConfirmationOrder = savedOrder,
                        feedbackMessage = if (snapshot.editOrderId != null) {
                            "Perubahan jualan berhasil disimpan."
                        } else {
                            "Jualan berhasil disimpan."
                        }
                    )
                }
            }.onFailure { err ->
                _recapState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Belum berhasil menyimpan jualan. Coba lagi ya."
                    )
                }
            }
        }
    }

    fun dismissSavedConfirmation(startFresh: Boolean) {
        if (startFresh) {
            resetDraft()
        } else {
            _recapState.update { it.copy(savedConfirmationOrder = null) }
        }
    }

    fun clearRecapMessages() {
        _recapState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    // ========================================================================
    // History Actions
    // ========================================================================

    fun setHistoryDateFilter(filter: SalesDateFilter) {
        historyFilter.update { it.copy(dateFilter = filter) }
    }

    fun setHistoryChannelFilter(channelId: Long?) {
        historyFilter.update { it.copy(channelId = channelId) }
    }

    fun setHistorySearchQuery(query: String) {
        historyFilter.update { it.copy(searchQuery = query) }
    }

    fun selectHistoryOrder(order: OrderDetail?) {
        historySelectedOrder.value = order
    }

    fun deleteOrder(orderId: Long, fromHistory: Boolean = true) {
        viewModelScope.launch {
            runCatching {
                orderRepository.deleteOrder(orderId)
            }.onSuccess {
                if (fromHistory) {
                    if (historySelectedOrder.value?.id == orderId) {
                        historySelectedOrder.value = null
                    }
                    historyFeedback.value = "Catatan jualan sudah dihapus."
                }
            }.onFailure { err ->
                if (fromHistory) {
                    historyError.value = err.message ?: "Belum berhasil menghapus catatan. Coba lagi ya."
                }
            }
        }
    }

    fun clearHistoryMessages() {
        historyFeedback.value = null
        historyError.value = null
    }

    // ========================================================================
    // Export & Thermal Print Helpers
    // ========================================================================

    fun printOrderReceipt(order: OrderDetail, fromHistory: Boolean = false) {
        viewModelScope.launch {
            val profile = preferencesRepository.getStoreProfile()
            val config = preferencesRepository.getPrinterConfig()
            val result = thermalPrinterService.printOrderReceipt(order, profile, config)
            result.onSuccess {
                if (fromHistory) historyFeedback.value = "Struk sudah dikirim ke printer."
                else _recapState.update { it.copy(feedbackMessage = "Struk sudah dikirim ke printer.") }
            }.onFailure { err ->
                val msg = err.message ?: "Belum berhasil mencetak struk. Cek sambungan printer Bluetooth ya."
                if (fromHistory) historyError.value = msg
                else _recapState.update { it.copy(errorMessage = msg) }
            }
        }
    }

    fun prepareInvoicePdfShare(
        order: OrderDetail,
        fromHistory: Boolean = false,
        onReady: (SharePdfPayload) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val profile = preferencesRepository.getStoreProfile()
                val file = documentExportService.generateOrderInvoicePdf(order, profile)
                val uri = documentExportService.getShareableUri(file)
                val caption = documentExportService.buildWhatsAppInvoiceMessage(order, profile)
                SharePdfPayload(uri = uri, caption = caption, customerPhone = order.customerPhone)
            }.onSuccess(onReady)
                .onFailure { err ->
                    val msg = err.message ?: "Belum berhasil membuat dokumen PDF nota."
                    if (fromHistory) historyError.value = msg
                    else _recapState.update { it.copy(errorMessage = msg) }
                }
        }
    }

    fun buildWhatsAppMessage(order: OrderDetail, storeProfile: StoreProfile): String =
        documentExportService.buildWhatsAppInvoiceMessage(order, storeProfile)

    private fun defaultPaymentMethodFor(channel: SalesChannel?): String =
        if (channel != null && channel.defaultCommissionPct > 0.0) "Saldo Platform" else "Tunai"

    private fun resolveHistoryRange(filter: SalesDateFilter): Pair<Long?, Long?> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        return when (filter) {
            SalesDateFilter.TODAY -> Formatters.startOfDayMillis(today, zone) to
                Formatters.endOfDayMillis(today, zone)
            SalesDateFilter.LAST_7_DAYS -> Formatters.startOfDayMillis(today.minusDays(6), zone) to
                Formatters.endOfDayMillis(today, zone)
            SalesDateFilter.THIS_MONTH -> Formatters.startOfMonthMillis(System.currentTimeMillis(), zone) to
                Formatters.endOfMonthMillis(System.currentTimeMillis(), zone)
            SalesDateFilter.ALL -> null to null
        }
    }

    companion object {
        fun factory(
            channelRepository: ChannelRepository,
            menuRepository: MenuRepository,
            orderRepository: OrderRepository,
            inventoryRepository: InventoryRepository,
            preferencesRepository: PreferencesRepository,
            documentExportService: DocumentExportService,
            thermalPrinterService: ThermalPrinterService
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(RecapViewModel::class.java)) {
                    return RecapViewModel(
                        channelRepository = channelRepository,
                        menuRepository = menuRepository,
                        orderRepository = orderRepository,
                        inventoryRepository = inventoryRepository,
                        preferencesRepository = preferencesRepository,
                        documentExportService = documentExportService,
                        thermalPrinterService = thermalPrinterService
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
