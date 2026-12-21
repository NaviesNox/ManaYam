package com.manayam.app.ui.preorder

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.manayam.app.core.model.CateringProductionSummary
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.CommissionResult
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.MenuCategory
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderDraft
import com.manayam.app.core.model.OrderItemDraft
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.repository.ChannelRepository
import com.manayam.app.core.repository.DocumentExportService
import com.manayam.app.core.repository.MenuRepository
import com.manayam.app.core.repository.OrderRepository
import com.manayam.app.core.repository.PreferencesRepository
import com.manayam.app.core.repository.ReportRepository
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

val PO_PAYMENT_METHODS = listOf("Transfer Bank", "Tunai", "QRIS")

enum class PreOrderFilterTab(val label: String) {
    ACTIVE("Belum Selesai"),
    COMPLETED("Sudah Selesai"),
    ALL("Semua")
}

enum class InitialPaymentOption(val label: String) {
    UNPAID("Belum Bayar"),
    DP("Baru DP"),
    PAID("Sudah Lunas")
}

enum class ProductionRangePreset(val label: String) {
    TODAY("Hari Ini"),
    TOMORROW("Besok"),
    NEXT_3_DAYS("3 Hari"),
    NEXT_7_DAYS("7 Hari"),
    CUSTOM("Pilih Tanggal")
}

internal fun friendlyFulfillmentLabel(status: FulfillmentStatus): String = when (status) {
    FulfillmentStatus.SCHEDULED -> "Dijadwalkan"
    FulfillmentStatus.IN_PROGRESS -> "Sedang Disiapkan"
    FulfillmentStatus.COMPLETED -> "Sudah Selesai"
    FulfillmentStatus.CANCELLED -> "Dibatalkan"
}

data class PreOrderCartLine(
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

data class PreOrderPdfSharePayload(
    val uri: Uri,
    val caption: String,
    val customerPhone: String
)

data class PreOrderListUiState(
    val isLoading: Boolean = true,
    val selectedTab: PreOrderFilterTab = PreOrderFilterTab.ACTIVE,
    val searchQuery: String = "",
    val orders: List<OrderDetail> = emptyList(),
    val activeCount: Int = 0,
    val activeTotalReceivable: Long = 0L,
    val activeTotalDp: Long = 0L,
    val trackPaymentStatus: Boolean = true
)

data class PreOrderFormUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val editOrderId: Long? = null,
    val editOrderNumber: String = "",
    val existingPaidAmount: Long = 0L,
    val hasExistingPayments: Boolean = false,
    val existingFulfillmentStatus: FulfillmentStatus = FulfillmentStatus.SCHEDULED,
    val existingOrderDateMillis: Long = System.currentTimeMillis(),
    val channels: List<SalesChannel> = emptyList(),
    val selectedChannelId: Long? = null,
    val categories: List<MenuCategory> = emptyList(),
    val selectedCategoryId: Long? = null,
    val menuSearchQuery: String = "",
    val menuItems: List<MenuItem> = emptyList(),
    val scheduledDueMillis: Long = defaultTomorrowMorningMillis(),
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val notes: String = "",
    val cartLines: List<PreOrderCartLine> = emptyList(),
    val deliveryFeeText: String = "",
    val discountText: String = "",
    val commissionPctOverride: Double? = null,
    val initialPaymentOption: InitialPaymentOption = InitialPaymentOption.DP,
    val dpAmountText: String = "",
    val paymentMethod: String = "Transfer Bank",
    val trackPaymentStatus: Boolean = true,
    val errorMessage: String? = null
) {
    val selectedChannel: SalesChannel?
        get() = channels.firstOrNull { it.id == selectedChannelId } ?: channels.firstOrNull()

    val filteredMenuItems: List<MenuItem>
        get() {
            val q = menuSearchQuery.trim().lowercase()
            return menuItems
                .filter { item ->
                    val catOk = selectedCategoryId == null || item.categoryId == selectedCategoryId
                    val queryOk = q.isEmpty() ||
                        item.name.lowercase().contains(q) ||
                        item.packageContents.lowercase().contains(q) ||
                        item.categoryName.lowercase().contains(q)
                    catOk && queryOk
                }
                .sortedByDescending { it.isPackage }
        }

    val totalPortions: Int
        get() = cartLines.sumOf { it.quantity }

    val grossSubtotal: Long
        get() = cartLines.sumOf { it.lineSubtotal }

    val discountAmount: Long
        get() = Formatters.parseRupiahDigits(discountText)

    val deliveryFee: Long
        get() = Formatters.parseRupiahDigits(deliveryFeeText)

    val activeCommissionPct: Double
        get() = commissionPctOverride ?: (selectedChannel?.defaultCommissionPct ?: 0.0)

    val commissionResult: CommissionResult
        get() = CommissionCalculator.calculate(
            grossSubtotal = grossSubtotal,
            commissionPct = activeCommissionPct,
            discountAmount = discountAmount,
            deliveryFee = deliveryFee,
            manualNetOverride = null
        )

    val totalCustomerBill: Long
        get() = commissionResult.customerTotalBill

    val resolvedInitialPaidAmount: Long
        get() = when {
            editOrderId != null && hasExistingPayments -> existingPaidAmount
            !trackPaymentStatus -> totalCustomerBill
            initialPaymentOption == InitialPaymentOption.UNPAID -> 0L
            initialPaymentOption == InitialPaymentOption.DP ->
                Formatters.parseRupiahDigits(dpAmountText).coerceIn(0L, totalCustomerBill)
            initialPaymentOption == InitialPaymentOption.PAID -> totalCustomerBill
            else -> 0L
        }

    val remainingBalance: Long
        get() = (totalCustomerBill - resolvedInitialPaidAmount).coerceAtLeast(0L)

    fun totalQtyForMenu(menuItemId: Long): Int =
        cartLines.filter { it.menuItemId == menuItemId }.sumOf { it.quantity }
}

data class PreOrderDetailUiState(
    val isLoading: Boolean = true,
    val isProcessing: Boolean = false,
    val order: OrderDetail? = null,
    val storeProfile: StoreProfile = StoreProfile(),
    val printerConfig: PrinterConfig = PrinterConfig(),
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

data class ProductionPlanUiState(
    val isLoading: Boolean = true,
    val preset: ProductionRangePreset = ProductionRangePreset.TOMORROW,
    val fromMillis: Long = defaultTomorrowRange().first,
    val toMillis: Long = defaultTomorrowRange().second,
    val summary: CateringProductionSummary = CateringProductionSummary(
        fromMillis = defaultTomorrowRange().first,
        toMillis = defaultTomorrowRange().second
    )
)

private data class ProductionFilter(
    val preset: ProductionRangePreset = ProductionRangePreset.TOMORROW,
    val fromMillis: Long = defaultTomorrowRange().first,
    val toMillis: Long = defaultTomorrowRange().second
)

private fun defaultTomorrowMorningMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
    val tomorrow = LocalDate.now(zoneId).plusDays(1)
    return tomorrow.atTime(LocalTime.of(10, 0)).atZone(zoneId).toInstant().toEpochMilli()
}

private fun defaultTomorrowRange(zoneId: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
    val tomorrow = LocalDate.now(zoneId).plusDays(1)
    return Formatters.startOfDayMillis(tomorrow, zoneId) to Formatters.endOfDayMillis(tomorrow, zoneId)
}

@OptIn(ExperimentalCoroutinesApi::class)
class PreOrderViewModel(
    private val channelRepository: ChannelRepository,
    private val menuRepository: MenuRepository,
    private val orderRepository: OrderRepository,
    private val reportRepository: ReportRepository,
    private val preferencesRepository: PreferencesRepository,
    private val documentExportService: DocumentExportService,
    private val thermalPrinterService: ThermalPrinterService
) : ViewModel() {

    private val listTab = MutableStateFlow(PreOrderFilterTab.ACTIVE)
    private val listSearch = MutableStateFlow("")

    val listState: StateFlow<PreOrderListUiState> = combine(
        listTab,
        listSearch,
        orderRepository.observeOrders(orderKind = OrderKind.PRE_ORDER),
        preferencesRepository.storeProfile
    ) { tab, query, allPreOrders, profile ->
        val q = query.trim().lowercase()
        val activeAll = allPreOrders.filter {
            it.fulfillmentStatus == FulfillmentStatus.SCHEDULED ||
                it.fulfillmentStatus == FulfillmentStatus.IN_PROGRESS
        }
        val filtered = allPreOrders
            .filter { order ->
                val tabMatch = when (tab) {
                    PreOrderFilterTab.ACTIVE ->
                        order.fulfillmentStatus == FulfillmentStatus.SCHEDULED ||
                            order.fulfillmentStatus == FulfillmentStatus.IN_PROGRESS
                    PreOrderFilterTab.COMPLETED ->
                        order.fulfillmentStatus == FulfillmentStatus.COMPLETED ||
                            order.fulfillmentStatus == FulfillmentStatus.CANCELLED
                    PreOrderFilterTab.ALL -> true
                }
                val queryMatch = q.isEmpty() ||
                    order.orderNumber.lowercase().contains(q) ||
                    order.customerName.lowercase().contains(q) ||
                    order.customerPhone.lowercase().contains(q) ||
                    order.items.any { it.menuNameSnapshot.lowercase().contains(q) }
                tabMatch && queryMatch
            }
            .sortedBy { order ->
                order.scheduledDueMillis ?: order.orderDateMillis
            }

        PreOrderListUiState(
            isLoading = false,
            selectedTab = tab,
            searchQuery = query,
            orders = filtered,
            activeCount = activeAll.size,
            activeTotalReceivable = activeAll.sumOf { it.remainingBalance },
            activeTotalDp = activeAll.sumOf { it.paidAmount },
            trackPaymentStatus = profile.trackPaymentStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PreOrderListUiState()
    )

    private val _formState = MutableStateFlow(PreOrderFormUiState())
    val formState: StateFlow<PreOrderFormUiState> = _formState.asStateFlow()
    private var loadedFormOrderId: Long? = null
    private var formInitialized: Boolean = false

    private val activeDetailOrderId = MutableStateFlow<Long?>(null)
    private val detailProcessing = MutableStateFlow(false)
    private val detailFeedback = MutableStateFlow<String?>(null)
    private val detailError = MutableStateFlow<String?>(null)

    val detailState: StateFlow<PreOrderDetailUiState> = activeDetailOrderId
        .flatMapLatest { orderId ->
            if (orderId == null) {
                flowOf(PreOrderDetailUiState(isLoading = false))
            } else {
                combine(
                    orderRepository.observeOrderDetail(orderId),
                    preferencesRepository.storeProfile,
                    preferencesRepository.printerConfig,
                    combine(detailProcessing, detailFeedback, detailError) { proc, fb, err ->
                        Triple(proc, fb, err)
                    }
                ) { order, profile, printer, (proc, fb, err) ->
                    PreOrderDetailUiState(
                        isLoading = false,
                        isProcessing = proc,
                        order = order,
                        storeProfile = profile,
                        printerConfig = printer,
                        feedbackMessage = fb,
                        errorMessage = err
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = PreOrderDetailUiState()
        )

    private val productionFilter = MutableStateFlow(ProductionFilter())

    val productionPlanState: StateFlow<ProductionPlanUiState> = productionFilter
        .flatMapLatest { filter ->
            reportRepository.observeCateringProductionSummary(
                fromDueMillis = filter.fromMillis,
                toDueMillis = filter.toMillis
            ).combine(flowOf(filter)) { summary, activeFilter ->
                ProductionPlanUiState(
                    isLoading = false,
                    preset = activeFilter.preset,
                    fromMillis = activeFilter.fromMillis,
                    toMillis = activeFilter.toMillis,
                    summary = summary
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ProductionPlanUiState()
        )

    init {
        viewModelScope.launch {
            combine(
                channelRepository.observeChannels(includeInactive = false),
                menuRepository.observeCategories(includeInactive = false),
                menuRepository.observeMenuItems(includeInactive = false),
                preferencesRepository.storeProfile
            ) { channels, categories, menus, profile ->
                listOf(channels, categories, menus, profile)
            }.collect { values ->
                @Suppress("UNCHECKED_CAST")
                val channels = values[0] as List<SalesChannel>
                @Suppress("UNCHECKED_CAST")
                val categories = values[1] as List<MenuCategory>
                @Suppress("UNCHECKED_CAST")
                val menus = values[2] as List<MenuItem>
                val profile = values[3] as StoreProfile
                _formState.update { state ->
                    val defaultChannelId = state.selectedChannelId?.takeIf { id ->
                        channels.any { it.id == id }
                    } ?: pickDefaultPreOrderChannel(channels)?.id
                    state.copy(
                        isLoading = false,
                        channels = channels,
                        selectedChannelId = defaultChannelId,
                        categories = categories,
                        menuItems = menus,
                        trackPaymentStatus = profile.trackPaymentStatus
                    )
                }
            }
        }
    }

    private fun pickDefaultPreOrderChannel(channels: List<SalesChannel>): SalesChannel? {
        return channels.firstOrNull { it.code.uppercase().contains("CATER") }
            ?: channels.firstOrNull { it.code.uppercase().contains("WA") || it.code.uppercase().contains("WHATSAPP") }
            ?: channels.firstOrNull { it.type == ChannelType.DIRECT }
            ?: channels.firstOrNull()
    }

    // ========================================================================
    // List Actions
    // ========================================================================

    fun selectListTab(tab: PreOrderFilterTab) {
        listTab.value = tab
    }

    fun updateListSearch(query: String) {
        listSearch.value = query
    }

    // ========================================================================
    // Production Plan Actions
    // ========================================================================

    fun selectProductionPreset(preset: ProductionRangePreset) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val (from, to) = when (preset) {
            ProductionRangePreset.TODAY ->
                Formatters.startOfDayMillis(today, zone) to Formatters.endOfDayMillis(today, zone)
            ProductionRangePreset.TOMORROW -> {
                val tmr = today.plusDays(1)
                Formatters.startOfDayMillis(tmr, zone) to Formatters.endOfDayMillis(tmr, zone)
            }
            ProductionRangePreset.NEXT_3_DAYS ->
                Formatters.startOfDayMillis(today, zone) to Formatters.endOfDayMillis(today.plusDays(2), zone)
            ProductionRangePreset.NEXT_7_DAYS ->
                Formatters.startOfDayMillis(today, zone) to Formatters.endOfDayMillis(today.plusDays(6), zone)
            ProductionRangePreset.CUSTOM ->
                productionFilter.value.fromMillis to productionFilter.value.toMillis
        }
        productionFilter.value = ProductionFilter(preset = preset, fromMillis = from, toMillis = to)
    }

    fun setCustomProductionRange(fromDateMillis: Long, toDateMillis: Long) {
        val zone = ZoneId.systemDefault()
        val start = Formatters.startOfDayMillis(minOf(fromDateMillis, toDateMillis), zone)
        val end = Formatters.endOfDayMillis(maxOf(fromDateMillis, toDateMillis), zone)
        productionFilter.value = ProductionFilter(
            preset = ProductionRangePreset.CUSTOM,
            fromMillis = start,
            toMillis = end
        )
    }

    // ========================================================================
    // Form Actions
    // ========================================================================

    fun prepareForm(editOrderId: Long?) {
        if (editOrderId == null) {
            if (loadedFormOrderId != null) resetForm()
            formInitialized = true
            return
        }
        if (formInitialized && loadedFormOrderId == editOrderId) return
        loadedFormOrderId = editOrderId
        formInitialized = true
        viewModelScope.launch {
            val order = orderRepository.getOrderById(editOrderId)
            if (order == null) {
                _formState.update { it.copy(errorMessage = "Pesanan nanti tidak ditemukan.") }
                return@launch
            }
            val payOpt = when {
                order.paidAmount <= 0L -> InitialPaymentOption.UNPAID
                order.paidAmount >= order.totalCustomerBill -> InitialPaymentOption.PAID
                else -> InitialPaymentOption.DP
            }
            _formState.update { state ->
                state.copy(
                    editOrderId = order.id,
                    editOrderNumber = order.orderNumber,
                    existingPaidAmount = order.paidAmount,
                    hasExistingPayments = order.payments.isNotEmpty() || order.paidAmount > 0L,
                    existingFulfillmentStatus = order.fulfillmentStatus,
                    existingOrderDateMillis = order.orderDateMillis,
                    selectedChannelId = order.channelId,
                    scheduledDueMillis = order.scheduledDueMillis ?: defaultTomorrowMorningMillis(),
                    customerName = order.customerName,
                    customerPhone = order.customerPhone,
                    deliveryAddress = order.deliveryAddress,
                    notes = order.notes,
                    cartLines = order.items.map { item ->
                        PreOrderCartLine(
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
                    },
                    deliveryFeeText = order.deliveryFee.takeIf { it > 0L }?.toString().orEmpty(),
                    discountText = order.discountAmount.takeIf { it > 0L }?.toString().orEmpty(),
                    commissionPctOverride = order.platformCommissionPct,
                    initialPaymentOption = payOpt,
                    dpAmountText = if (payOpt == InitialPaymentOption.DP) order.paidAmount.toString() else "",
                    paymentMethod = order.paymentMethod.ifBlank { "Transfer Bank" },
                    errorMessage = null
                )
            }
        }
    }

    fun resetForm() {
        loadedFormOrderId = null
        _formState.update { state ->
            state.copy(
                editOrderId = null,
                editOrderNumber = "",
                existingPaidAmount = 0L,
                hasExistingPayments = false,
                existingFulfillmentStatus = FulfillmentStatus.SCHEDULED,
                existingOrderDateMillis = System.currentTimeMillis(),
                selectedChannelId = pickDefaultPreOrderChannel(state.channels)?.id,
                selectedCategoryId = null,
                menuSearchQuery = "",
                scheduledDueMillis = defaultTomorrowMorningMillis(),
                customerName = "",
                customerPhone = "",
                deliveryAddress = "",
                notes = "",
                cartLines = emptyList(),
                deliveryFeeText = "",
                discountText = "",
                commissionPctOverride = null,
                initialPaymentOption = InitialPaymentOption.DP,
                dpAmountText = "",
                paymentMethod = "Transfer Bank",
                errorMessage = null
            )
        }
    }

    fun updateFormChannel(channel: SalesChannel) {
        _formState.update { state ->
            val menuById = state.menuItems.associateBy { it.id }
            val repriced = state.cartLines.map { line ->
                val menu = line.menuItemId?.let { menuById[it] }
                if (menu != null) line.copy(unitPrice = menu.priceForChannel(channel)) else line
            }
            state.copy(
                selectedChannelId = channel.id,
                cartLines = repriced,
                commissionPctOverride = channel.defaultCommissionPct
            )
        }
    }

    fun updateFormScheduledDue(epochMillis: Long) {
        _formState.update { it.copy(scheduledDueMillis = epochMillis) }
    }

    fun updateFormCustomerName(value: String) {
        _formState.update { it.copy(customerName = value, errorMessage = null) }
    }

    fun updateFormCustomerPhone(value: String) {
        _formState.update { it.copy(customerPhone = value) }
    }

    fun updateFormDeliveryAddress(value: String) {
        _formState.update { it.copy(deliveryAddress = value) }
    }

    fun updateFormNotes(value: String) {
        _formState.update { it.copy(notes = value) }
    }

    fun updateFormMenuSearch(query: String) {
        _formState.update { it.copy(menuSearchQuery = query) }
    }

    fun updateFormCategory(categoryId: Long?) {
        _formState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun incrementFormMenu(menuItem: MenuItem) {
        val channel = _formState.value.selectedChannel ?: return
        val unitPrice = menuItem.priceForChannel(channel)
        _formState.update { state ->
            val idx = state.cartLines.indexOfFirst { it.menuItemId == menuItem.id && it.isPlainLine }
            val updated = if (idx >= 0) {
                state.cartLines.toMutableList().apply {
                    val existing = this[idx]
                    this[idx] = existing.copy(quantity = existing.quantity + 1, unitPrice = unitPrice)
                }
            } else {
                state.cartLines + PreOrderCartLine(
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

    fun decrementFormMenu(menuItem: MenuItem) {
        _formState.update { state ->
            val plainIdx = state.cartLines.indexOfFirst { it.menuItemId == menuItem.id && it.isPlainLine }
            val targetIdx = if (plainIdx >= 0) plainIdx else state.cartLines.indexOfLast { it.menuItemId == menuItem.id }
            if (targetIdx < 0) return@update state
            val updated = state.cartLines.toMutableList().apply {
                val existing = this[targetIdx]
                if (existing.quantity <= 1) removeAt(targetIdx)
                else this[targetIdx] = existing.copy(quantity = existing.quantity - 1)
            }
            state.copy(cartLines = updated)
        }
    }

    fun addCustomizedFormLine(
        menuItem: MenuItem,
        quantity: Int,
        selectedAddons: List<SelectedAddonSnapshot>,
        notes: String
    ) {
        val channel = _formState.value.selectedChannel ?: return
        val safeQty = quantity.coerceAtLeast(1)
        val unitPrice = menuItem.priceForChannel(channel)
        val cleanedNotes = notes.trim()
        _formState.update { state ->
            val idx = state.cartLines.indexOfFirst {
                it.menuItemId == menuItem.id &&
                    it.notes == cleanedNotes &&
                    it.selectedAddons == selectedAddons
            }
            val updated = if (idx >= 0) {
                state.cartLines.toMutableList().apply {
                    val existing = this[idx]
                    this[idx] = existing.copy(quantity = existing.quantity + safeQty)
                }
            } else {
                state.cartLines + PreOrderCartLine(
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

    fun updateFormLineQuantity(lineKey: String, newQty: Int) {
        _formState.update { state ->
            val updated = if (newQty <= 0) {
                state.cartLines.filterNot { it.lineKey == lineKey }
            } else {
                state.cartLines.map { if (it.lineKey == lineKey) it.copy(quantity = newQty) else it }
            }
            state.copy(cartLines = updated)
        }
    }

    fun removeFormLine(lineKey: String) {
        _formState.update { state ->
            state.copy(cartLines = state.cartLines.filterNot { it.lineKey == lineKey })
        }
    }

    fun updateFormDeliveryFee(raw: String) {
        _formState.update { it.copy(deliveryFeeText = raw.filter(Char::isDigit)) }
    }

    fun updateFormDiscount(raw: String) {
        _formState.update { it.copy(discountText = raw.filter(Char::isDigit)) }
    }

    fun updateFormInitialPaymentOption(option: InitialPaymentOption) {
        _formState.update { it.copy(initialPaymentOption = option, errorMessage = null) }
    }

    fun updateFormDpAmount(raw: String) {
        _formState.update { it.copy(dpAmountText = raw.filter(Char::isDigit), errorMessage = null) }
    }

    fun applyDpPercentage(pct: Double) {
        _formState.update { state ->
            val target = (state.totalCustomerBill * pct).toLong()
            state.copy(
                initialPaymentOption = InitialPaymentOption.DP,
                dpAmountText = target.takeIf { it > 0L }?.toString().orEmpty()
            )
        }
    }

    fun updateFormPaymentMethod(method: String) {
        _formState.update { it.copy(paymentMethod = method) }
    }

    fun clearFormError() {
        _formState.update { it.copy(errorMessage = null) }
    }

    fun savePreOrder(onSaved: (Long) -> Unit) {
        val snapshot = _formState.value
        val channel = snapshot.selectedChannel
        when {
            channel == null -> {
                _formState.update { it.copy(errorMessage = "Pilih asal pesanan terlebih dahulu.") }
                return
            }
            snapshot.customerName.isBlank() -> {
                _formState.update { it.copy(errorMessage = "Nama pemesan belum diisi ya.") }
                return
            }
            snapshot.cartLines.isEmpty() -> {
                _formState.update { it.copy(errorMessage = "Pilih minimal 1 paket atau menu dulu ya.") }
                return
            }
            snapshot.trackPaymentStatus &&
                snapshot.editOrderId == null &&
                snapshot.initialPaymentOption == InitialPaymentOption.DP &&
                Formatters.parseRupiahDigits(snapshot.dpAmountText) <= 0L -> {
                _formState.update { it.copy(errorMessage = "Isi jumlah uang muka (DP) dulu, atau pilih Belum Bayar.") }
                return
            }
            snapshot.isSaving -> return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                val draft = OrderDraft(
                    id = snapshot.editOrderId,
                    orderKind = OrderKind.PRE_ORDER,
                    channelId = channel.id,
                    customerName = snapshot.customerName.trim(),
                    customerPhone = snapshot.customerPhone.trim(),
                    deliveryAddress = snapshot.deliveryAddress.trim(),
                    orderDateMillis = snapshot.existingOrderDateMillis,
                    scheduledDueMillis = snapshot.scheduledDueMillis,
                    items = snapshot.cartLines.map { it.toOrderItemDraft() },
                    deliveryFee = snapshot.deliveryFee,
                    discountAmount = snapshot.discountAmount,
                    platformCommissionPct = snapshot.activeCommissionPct,
                    initialPaidAmount = snapshot.resolvedInitialPaidAmount,
                    paymentMethod = snapshot.paymentMethod,
                    fulfillmentStatus = snapshot.existingFulfillmentStatus,
                    deductStockNow = false,
                    notes = snapshot.notes.trim()
                )
                orderRepository.saveOrder(draft)
            }.onSuccess { savedId ->
                _formState.update { it.copy(isSaving = false) }
                resetForm()
                onSaved(savedId)
            }.onFailure { err ->
                _formState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Belum berhasil menyimpan pesanan. Coba lagi ya."
                    )
                }
            }
        }
    }

    // ========================================================================
    // Detail Actions
    // ========================================================================

    fun loadOrderDetail(orderId: Long) {
        activeDetailOrderId.value = orderId
    }

    fun recordPayment(orderId: Long, amount: Long, method: String, notes: String) {
        if (amount <= 0L) {
            detailError.value = "Jumlah pembayaran harus lebih dari Rp 0."
            return
        }
        viewModelScope.launch {
            detailProcessing.value = true
            runCatching {
                orderRepository.recordPayment(
                    orderId = orderId,
                    amount = amount,
                    paymentMethod = method,
                    paidAtMillis = System.currentTimeMillis(),
                    notes = notes.trim()
                )
            }.onSuccess {
                detailProcessing.value = false
                detailFeedback.value = "Pembayaran ${Formatters.formatRupiah(amount)} sudah dicatat."
            }.onFailure { err ->
                detailProcessing.value = false
                detailError.value = err.message ?: "Belum berhasil mencatat pembayaran."
            }
        }
    }

    fun updateFulfillmentStatus(orderId: Long, newStatus: FulfillmentStatus) {
        viewModelScope.launch {
            detailProcessing.value = true
            runCatching {
                orderRepository.updateFulfillmentStatus(
                    orderId = orderId,
                    newStatus = newStatus,
                    deductOrRestoreStock = true
                )
            }.onSuccess {
                detailProcessing.value = false
                detailFeedback.value = "Status pesanan diubah menjadi ${friendlyFulfillmentLabel(newStatus)}."
            }.onFailure { err ->
                detailProcessing.value = false
                detailError.value = err.message ?: "Belum berhasil mengubah status pesanan."
            }
        }
    }

    fun deletePreOrder(orderId: Long, onDeleted: () -> Unit) {
        viewModelScope.launch {
            detailProcessing.value = true
            runCatching {
                orderRepository.deleteOrder(orderId)
            }.onSuccess {
                detailProcessing.value = false
                onDeleted()
            }.onFailure { err ->
                detailProcessing.value = false
                detailError.value = err.message ?: "Belum berhasil menghapus pesanan."
            }
        }
    }

    fun printReceipt(order: OrderDetail) {
        viewModelScope.launch {
            val profile = preferencesRepository.getStoreProfile()
            val config = preferencesRepository.getPrinterConfig()
            thermalPrinterService.printOrderReceipt(order, profile, config)
                .onSuccess { detailFeedback.value = "Struk sudah dikirim ke printer." }
                .onFailure { err ->
                    detailError.value = err.message ?: "Belum berhasil mencetak struk. Cek printer Bluetooth ya."
                }
        }
    }

    fun printKitchenTicket(order: OrderDetail) {
        viewModelScope.launch {
            val config = preferencesRepository.getPrinterConfig()
            thermalPrinterService.printKitchenTicket(order, config)
                .onSuccess { detailFeedback.value = "Daftar masak sudah dikirim ke printer." }
                .onFailure { err ->
                    detailError.value = err.message ?: "Belum berhasil mencetak daftar masak."
                }
        }
    }

    fun prepareInvoicePdfShare(
        order: OrderDetail,
        onReady: (PreOrderPdfSharePayload) -> Unit
    ) {
        viewModelScope.launch {
            detailProcessing.value = true
            runCatching {
                val profile = preferencesRepository.getStoreProfile()
                val file = documentExportService.generateOrderInvoicePdf(order, profile)
                val uri = documentExportService.getShareableUri(file)
                val caption = documentExportService.buildWhatsAppInvoiceMessage(order, profile)
                PreOrderPdfSharePayload(uri = uri, caption = caption, customerPhone = order.customerPhone)
            }.onSuccess { payload ->
                detailProcessing.value = false
                onReady(payload)
            }.onFailure { err ->
                detailProcessing.value = false
                detailError.value = err.message ?: "Belum berhasil membuat nota PDF."
            }
        }
    }

    fun buildWhatsAppMessage(order: OrderDetail, storeProfile: StoreProfile): String =
        documentExportService.buildWhatsAppInvoiceMessage(order, storeProfile)

    fun clearDetailMessages() {
        detailFeedback.value = null
        detailError.value = null
    }

    companion object {
        fun factory(
            channelRepository: ChannelRepository,
            menuRepository: MenuRepository,
            orderRepository: OrderRepository,
            reportRepository: ReportRepository,
            preferencesRepository: PreferencesRepository,
            documentExportService: DocumentExportService,
            thermalPrinterService: ThermalPrinterService
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(PreOrderViewModel::class.java)) {
                    return PreOrderViewModel(
                        channelRepository = channelRepository,
                        menuRepository = menuRepository,
                        orderRepository = orderRepository,
                        reportRepository = reportRepository,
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
