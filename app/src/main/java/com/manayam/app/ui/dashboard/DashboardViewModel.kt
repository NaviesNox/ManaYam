package com.manayam.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.repository.InventoryRepository
import com.manayam.app.core.repository.OrderRepository
import com.manayam.app.core.repository.PreferencesRepository
import com.manayam.app.core.repository.ReportRepository
import com.manayam.app.core.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class DashboardDateWindow(
    val todayDate: LocalDate,
    val todayStartMillis: Long,
    val todayEndMillis: Long,
    val tomorrowStartMillis: Long,
    val tomorrowEndMillis: Long,
    val greeting: String,
    val formattedDate: String
)

data class DashboardUiState(
    val isLoading: Boolean = true,
    val storeProfile: StoreProfile = StoreProfile(),
    val dateWindow: DashboardDateWindow = currentDateWindow(),
    val todayReport: FinancialReportSummary = FinancialReportSummary(
        startMillis = 0L,
        endMillis = 0L
    ),
    val lowStockItems: List<StockItem> = emptyList(),
    val upcomingPreOrders: List<OrderDetail> = emptyList()
) {
    val lowStockCount: Int
        get() = lowStockItems.size

    val todayPreOrders: List<OrderDetail>
        get() = upcomingPreOrders.filter { order ->
            val due = order.scheduledDueMillis ?: return@filter false
            due in dateWindow.todayStartMillis..dateWindow.todayEndMillis
        }

    val tomorrowPreOrders: List<OrderDetail>
        get() = upcomingPreOrders.filter { order ->
            val due = order.scheduledDueMillis ?: return@filter false
            due in dateWindow.tomorrowStartMillis..dateWindow.tomorrowEndMillis
        }

    companion object {
        fun currentDateWindow(zoneId: ZoneId = ZoneId.systemDefault()): DashboardDateWindow {
            val today = LocalDate.now(zoneId)
            val tomorrow = today.plusDays(1)
            val nowMillis = System.currentTimeMillis()
            val hour = LocalTime.now(zoneId).hour
            val greeting = when (hour) {
                in 4..10 -> "Selamat Pagi"
                in 11..14 -> "Selamat Siang"
                in 15..17 -> "Selamat Sore"
                else -> "Selamat Malam"
            }
            return DashboardDateWindow(
                todayDate = today,
                todayStartMillis = Formatters.startOfDayMillis(today, zoneId),
                todayEndMillis = Formatters.endOfDayMillis(today, zoneId),
                tomorrowStartMillis = Formatters.startOfDayMillis(tomorrow, zoneId),
                tomorrowEndMillis = Formatters.endOfDayMillis(tomorrow, zoneId),
                greeting = greeting,
                formattedDate = Formatters.formatFullDate(nowMillis, zoneId)
            )
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(
    private val reportRepository: ReportRepository,
    private val orderRepository: OrderRepository,
    private val inventoryRepository: InventoryRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val dateWindow = MutableStateFlow(DashboardUiState.currentDateWindow())

    val uiState: StateFlow<DashboardUiState> = dateWindow
        .flatMapLatest { window ->
            combine(
                preferencesRepository.storeProfile,
                reportRepository.observeFinancialReport(
                    startMillis = window.todayStartMillis,
                    endMillis = window.todayEndMillis
                ),
                inventoryRepository.observeStockItems(
                    includeInactive = false,
                    lowStockOnly = true
                ),
                orderRepository.observeUpcomingPreOrders(
                    fromDueMillis = window.todayStartMillis,
                    toDueMillis = window.tomorrowEndMillis,
                    includeCompleted = false
                )
            ) { profile, report, lowStock, upcoming ->
                DashboardUiState(
                    isLoading = false,
                    storeProfile = profile,
                    dateWindow = window,
                    todayReport = report,
                    lowStockItems = lowStock,
                    upcomingPreOrders = upcoming.sortedBy { it.scheduledDueMillis ?: Long.MAX_VALUE }
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState()
        )

    fun refresh() {
        dateWindow.value = DashboardUiState.currentDateWindow()
    }

    companion object {
        fun factory(
            reportRepository: ReportRepository,
            orderRepository: OrderRepository,
            inventoryRepository: InventoryRepository,
            preferencesRepository: PreferencesRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
                    return DashboardViewModel(
                        reportRepository = reportRepository,
                        orderRepository = orderRepository,
                        inventoryRepository = inventoryRepository,
                        preferencesRepository = preferencesRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
