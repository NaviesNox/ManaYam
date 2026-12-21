package com.manayam.app.ui.finance

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.ExpenseDraft
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.StockMovement
import com.manayam.app.core.model.StockMovementType
import com.manayam.app.core.repository.DocumentExportService
import com.manayam.app.core.repository.ExpenseRepository
import com.manayam.app.core.repository.InventoryRepository
import com.manayam.app.core.repository.OrderRepository
import com.manayam.app.core.repository.PreferencesRepository
import com.manayam.app.core.repository.ReportRepository
import com.manayam.app.core.repository.ThermalPrinterService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FinanceUiState(
    // Expenses state
    val expensePeriod: PeriodPreset = PeriodPreset.THIS_MONTH,
    val expenseCustomRange: DateRangeMillis? = null,
    val expenseActiveRange: DateRangeMillis = computePeriodRange(PeriodPreset.THIS_MONTH, null),
    val selectedExpenseCategory: ExpenseCategory? = null,
    val expenses: List<ExpenseRecord> = emptyList(),
    val isExpensesLoading: Boolean = true,

    // Inventory state
    val stockItems: List<StockItem> = emptyList(),
    val lowStockCount: Int = 0,
    val lowStockOnly: Boolean = false,
    val stockSearchQuery: String = "",
    val isStockLoading: Boolean = true,
    val stockMovements: List<StockMovement> = emptyList(),
    val movementsFilterStockItemId: Long? = null,

    // Profit Report state
    val reportPeriod: PeriodPreset = PeriodPreset.THIS_MONTH,
    val reportCustomRange: DateRangeMillis? = null,
    val reportActiveRange: DateRangeMillis = computePeriodRange(PeriodPreset.THIS_MONTH, null),
    val reportSummary: FinancialReportSummary? = null,
    val isReportLoading: Boolean = true,

    // Action flags
    val isExporting: Boolean = false,
    val isPrinting: Boolean = false,
    val errorMessage: String? = null
) {
    val totalExpensesAmount: Long
        get() = expenses.sumOf { it.amount }

    val filteredStockItems: List<StockItem>
        get() {
            val q = stockSearchQuery.trim().lowercase()
            return stockItems.filter { item ->
                val matchesLow = !lowStockOnly || item.isLowStock
                val matchesQuery = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.unit.lowercase().contains(q)
                matchesLow && matchesQuery
            }
        }
}

sealed interface FinanceUiEvent {
    data class ShowMessage(val message: String) : FinanceUiEvent
    data class ShareFile(
        val uri: Uri,
        val mimeType: String,
        val title: String
    ) : FinanceUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class FinanceViewModel(
    private val expenseRepository: ExpenseRepository,
    private val inventoryRepository: InventoryRepository,
    private val reportRepository: ReportRepository,
    private val orderRepository: OrderRepository,
    private val preferencesRepository: PreferencesRepository,
    private val documentExportService: DocumentExportService,
    private val thermalPrinterService: ThermalPrinterService
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinanceUiState())
    val uiState: StateFlow<FinanceUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<FinanceUiEvent>()
    val events: SharedFlow<FinanceUiEvent> = _events.asSharedFlow()

    private val movementFilterFlow = MutableStateFlow<Long?>(null)

    init {
        observeExpenses()
        observeInventory()
        observeStockMovements()
        observeReport()
    }

    private fun observeExpenses() {
        viewModelScope.launch {
            _uiState
                .map { it.expenseActiveRange to it.selectedExpenseCategory }
                .distinctUntilChanged()
                .flatMapLatest { (range, category) ->
                    expenseRepository.observeExpenses(
                        fromMillis = range.startMillis,
                        toMillis = range.endMillis,
                        category = category
                    )
                }
                .catch { err ->
                    _uiState.update {
                        it.copy(
                            isExpensesLoading = false,
                            errorMessage = err.message ?: "Gagal memuat catatan belanja."
                        )
                    }
                }
                .collect { list ->
                    _uiState.update {
                        it.copy(
                            expenses = list,
                            isExpensesLoading = false
                        )
                    }
                }
        }
    }

    private fun observeInventory() {
        viewModelScope.launch {
            combine(
                inventoryRepository.observeStockItems(includeInactive = true, lowStockOnly = false),
                inventoryRepository.observeLowStockCount()
            ) { items, lowCount -> items to lowCount }
                .catch { err ->
                    _uiState.update {
                        it.copy(
                            isStockLoading = false,
                            errorMessage = err.message ?: "Gagal memuat daftar stok."
                        )
                    }
                }
                .collect { (items, lowCount) ->
                    _uiState.update {
                        it.copy(
                            stockItems = items.sortedWith(
                                compareByDescending<StockItem> { st -> st.isLowStock }
                                    .thenByDescending { st -> st.isActive }
                                    .thenBy { st -> st.name.lowercase() }
                            ),
                            lowStockCount = lowCount,
                            isStockLoading = false
                        )
                    }
                }
        }
    }

    private fun observeStockMovements() {
        viewModelScope.launch {
            movementFilterFlow
                .flatMapLatest { stockItemId ->
                    inventoryRepository.observeStockMovements(stockItemId = stockItemId, limit = 150)
                }
                .catch { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.message ?: "Gagal memuat catatan keluar-masuk stok.")
                    }
                }
                .collect { movements ->
                    _uiState.update {
                        it.copy(stockMovements = movements)
                    }
                }
        }
    }

    private fun observeReport() {
        viewModelScope.launch {
            _uiState
                .map { it.reportActiveRange }
                .distinctUntilChanged()
                .flatMapLatest { range ->
                    _uiState.update { it.copy(isReportLoading = true) }
                    reportRepository.observeFinancialReport(range.startMillis, range.endMillis)
                }
                .catch { err ->
                    _uiState.update {
                        it.copy(
                            isReportLoading = false,
                            errorMessage = err.message ?: "Gagal memuat laporan untung & rugi."
                        )
                    }
                }
                .collect { summary ->
                    _uiState.update {
                        it.copy(
                            reportSummary = summary,
                            isReportLoading = false
                        )
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    // ------------------------------------------------------------------------
    // Expenses Actions
    // ------------------------------------------------------------------------

    fun selectExpensePeriod(preset: PeriodPreset) {
        val current = _uiState.value
        val range = computePeriodRange(preset, current.expenseCustomRange)
        _uiState.update {
            it.copy(
                expensePeriod = preset,
                expenseActiveRange = range,
                isExpensesLoading = true
            )
        }
    }

    fun setExpenseCustomRange(range: DateRangeMillis) {
        _uiState.update {
            it.copy(
                expensePeriod = PeriodPreset.CUSTOM,
                expenseCustomRange = range,
                expenseActiveRange = range,
                isExpensesLoading = true
            )
        }
    }

    fun selectExpenseCategory(category: ExpenseCategory?) {
        _uiState.update {
            it.copy(
                selectedExpenseCategory = category,
                isExpensesLoading = true
            )
        }
    }

    fun saveExpense(draft: ExpenseDraft) {
        viewModelScope.launch {
            runCatching {
                expenseRepository.saveExpense(draft)
            }.onSuccess {
                val stockHint = if (draft.linkedStockItemId != null && (draft.restockQty ?: 0.0) > 0.0) {
                    " & stok ikut bertambah."
                } else {
                    "."
                }
                _events.emit(
                    FinanceUiEvent.ShowMessage(
                        if (draft.id == null) "Catatan belanja disimpan$stockHint"
                        else "Catatan belanja diperbarui$stockHint"
                    )
                )
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal menyimpan catatan belanja. Silakan coba lagi."))
            }
        }
    }

    fun deleteExpense(expenseId: Long) {
        viewModelScope.launch {
            runCatching {
                expenseRepository.deleteExpense(expenseId)
            }.onSuccess {
                _events.emit(FinanceUiEvent.ShowMessage("Catatan belanja dihapus."))
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal menghapus catatan belanja."))
            }
        }
    }

    // ------------------------------------------------------------------------
    // Inventory Actions
    // ------------------------------------------------------------------------

    fun toggleLowStockOnly(enabled: Boolean) {
        _uiState.update { it.copy(lowStockOnly = enabled) }
    }

    fun onStockSearchChanged(query: String) {
        _uiState.update { it.copy(stockSearchQuery = query) }
    }

    fun setMovementsFilter(stockItemId: Long?) {
        _uiState.update { it.copy(movementsFilterStockItemId = stockItemId) }
        movementFilterFlow.value = stockItemId
    }

    fun saveStockItem(item: StockItem) {
        viewModelScope.launch {
            runCatching {
                inventoryRepository.upsertStockItem(item.copy(updatedAt = System.currentTimeMillis()))
            }.onSuccess {
                _events.emit(
                    FinanceUiEvent.ShowMessage(
                        if (item.id == 0L) "Bahan \"${item.name}\" ditambahkan."
                        else "Bahan \"${item.name}\" diperbarui."
                    )
                )
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal menyimpan data bahan."))
            }
        }
    }

    fun recordStockMovement(
        stockItem: StockItem,
        type: StockMovementType,
        quantity: Double,
        unitCost: Long?,
        notes: String
    ) {
        if (quantity <= 0.0) {
            viewModelScope.launch {
                _events.emit(FinanceUiEvent.ShowMessage("Jumlah harus lebih dari 0."))
            }
            return
        }
        viewModelScope.launch {
            runCatching {
                inventoryRepository.recordStockMovement(
                    stockItemId = stockItem.id,
                    type = type,
                    quantity = quantity,
                    unitCost = unitCost,
                    notes = notes.trim()
                )
            }.onSuccess {
                val verb = when (type) {
                    StockMovementType.IN_PURCHASE -> "Tambah stok"
                    StockMovementType.OUT_SALE -> "Pemakaian"
                    StockMovementType.ADJUSTMENT -> "Hitung ulang stok"
                    StockMovementType.RESTORE_VOID -> "Stok kembali (batal)"
                }
                _events.emit(FinanceUiEvent.ShowMessage("$verb \"${stockItem.name}\" tercatat."))
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal mencatat perubahan stok."))
            }
        }
    }

    fun adjustStockToActual(stockItem: StockItem, actualQty: Double, notes: String) {
        viewModelScope.launch {
            runCatching {
                inventoryRepository.adjustStockToActual(
                    stockItemId = stockItem.id,
                    actualQty = actualQty.coerceAtLeast(0.0),
                    notes = notes.trim().ifBlank { "Hitung ulang manual" }
                )
            }.onSuccess {
                _events.emit(FinanceUiEvent.ShowMessage("Hasil hitung ulang \"${stockItem.name}\" disimpan."))
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal menyimpan hasil hitung ulang stok."))
            }
        }
    }

    fun deleteStockItem(stockItemId: Long) {
        viewModelScope.launch {
            runCatching {
                inventoryRepository.deleteStockItem(stockItemId)
            }.onSuccess {
                _events.emit(FinanceUiEvent.ShowMessage("Bahan berhasil dihapus dari daftar stok."))
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal menghapus bahan."))
            }
        }
    }

    // ------------------------------------------------------------------------
    // Report Actions
    // ------------------------------------------------------------------------

    fun selectReportPeriod(preset: PeriodPreset) {
        val current = _uiState.value
        val range = computePeriodRange(preset, current.reportCustomRange)
        _uiState.update {
            it.copy(
                reportPeriod = preset,
                reportActiveRange = range,
                isReportLoading = true
            )
        }
    }

    fun setReportCustomRange(range: DateRangeMillis) {
        _uiState.update {
            it.copy(
                reportPeriod = PeriodPreset.CUSTOM,
                reportCustomRange = range,
                reportActiveRange = range,
                isReportLoading = true
            )
        }
    }

    fun exportReportCsv() {
        val range = _uiState.value.reportActiveRange
        val report = _uiState.value.reportSummary ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            runCatching {
                val orders = orderRepository.observeOrders(
                    fromMillis = range.startMillis,
                    toMillis = range.endMillis
                ).first()
                val expenses = expenseRepository.observeExpenses(
                    fromMillis = range.startMillis,
                    toMillis = range.endMillis
                ).first()
                val file = documentExportService.exportFinancialReportCsv(
                    report = report,
                    orders = orders,
                    expenses = expenses
                )
                documentExportService.getShareableUri(file)
            }.onSuccess { uri ->
                _events.emit(
                    FinanceUiEvent.ShareFile(
                        uri = uri,
                        mimeType = "text/csv",
                        title = "Simpan / Kirim ke Excel (CSV)"
                    )
                )
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal membuat file Excel (CSV)."))
            }
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    fun exportReportPdf() {
        val report = _uiState.value.reportSummary ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            runCatching {
                val storeProfile = preferencesRepository.getStoreProfile()
                val file = documentExportService.generateFinancialReportPdf(
                    report = report,
                    storeProfile = storeProfile
                )
                documentExportService.getShareableUri(file)
            }.onSuccess { uri ->
                _events.emit(
                    FinanceUiEvent.ShareFile(
                        uri = uri,
                        mimeType = "application/pdf",
                        title = "Simpan / Kirim Laporan (PDF)"
                    )
                )
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal membuat laporan PDF."))
            }
            _uiState.update { it.copy(isExporting = false) }
        }
    }

    fun printThermalSummary() {
        val report = _uiState.value.reportSummary ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isPrinting = true) }
            val result = runCatching {
                val storeProfile = preferencesRepository.getStoreProfile()
                val printerConfig = preferencesRepository.getPrinterConfig()
                if (!printerConfig.isConfigured) {
                    throw IllegalStateException("Alat cetak struk belum dipilih. Silakan sambungkan dulu di Pengaturan.")
                }
                thermalPrinterService.printDailySummary(
                    report = report,
                    storeProfile = storeProfile,
                    config = printerConfig
                ).getOrThrow()
            }
            result.onSuccess {
                _events.emit(FinanceUiEvent.ShowMessage("Ringkasan untung berhasil dikirim ke alat cetak."))
            }.onFailure { err ->
                _events.emit(FinanceUiEvent.ShowMessage(err.message ?: "Gagal mencetak ringkasan. Pastikan alat cetak menyala."))
            }
            _uiState.update { it.copy(isPrinting = false) }
        }
    }

    companion object {
        fun factory(
            expenseRepository: ExpenseRepository,
            inventoryRepository: InventoryRepository,
            reportRepository: ReportRepository,
            orderRepository: OrderRepository,
            preferencesRepository: PreferencesRepository,
            documentExportService: DocumentExportService,
            thermalPrinterService: ThermalPrinterService
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) {
                    return FinanceViewModel(
                        expenseRepository = expenseRepository,
                        inventoryRepository = inventoryRepository,
                        reportRepository = reportRepository,
                        orderRepository = orderRepository,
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
