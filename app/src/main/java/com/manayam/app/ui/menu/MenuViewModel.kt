package com.manayam.app.ui.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.manayam.app.core.model.MenuAddon
import com.manayam.app.core.model.MenuCategory
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.RecipeIngredientLink
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.repository.ChannelRepository
import com.manayam.app.core.repository.InventoryRepository
import com.manayam.app.core.repository.MenuRepository
import com.manayam.app.core.util.CommissionCalculator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MenuUiState(
    val isLoading: Boolean = true,
    val categories: List<MenuCategory> = emptyList(),
    val menuItems: List<MenuItem> = emptyList(),
    val channels: List<SalesChannel> = emptyList(),
    val stockItems: List<StockItem> = emptyList(),
    val selectedCategoryId: Long? = null,
    val showPackagesOnly: Boolean = false,
    val showInactive: Boolean = true,
    val searchQuery: String = "",
    val errorMessage: String? = null
) {
    val filteredItems: List<MenuItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return menuItems.filter { item ->
                val matchesActive = showInactive || item.isActive
                val matchesCategory = selectedCategoryId == null || item.categoryId == selectedCategoryId
                val matchesPackage = !showPackagesOnly || item.isPackage
                val matchesQuery = q.isEmpty() ||
                    item.name.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.packageContents.lowercase().contains(q) ||
                    item.categoryName.lowercase().contains(q) ||
                    item.sku.lowercase().contains(q)
                matchesActive && matchesCategory && matchesPackage && matchesQuery
            }
        }
}

sealed interface MenuUiEvent {
    data class ShowMessage(val message: String) : MenuUiEvent
    data class MenuSaved(val menuId: Long) : MenuUiEvent
    data object MenuDeleted : MenuUiEvent
}

class MenuViewModel(
    private val menuRepository: MenuRepository,
    private val channelRepository: ChannelRepository,
    private val inventoryRepository: InventoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MenuUiState())
    val uiState: StateFlow<MenuUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<MenuUiEvent>()
    val events: SharedFlow<MenuUiEvent> = _events.asSharedFlow()

    init {
        observeCatalogData()
    }

    private fun observeCatalogData() {
        viewModelScope.launch {
            combine(
                menuRepository.observeCategories(includeInactive = true),
                menuRepository.observeMenuItems(includeInactive = true),
                channelRepository.observeChannels(includeInactive = false),
                inventoryRepository.observeStockItems(includeInactive = false)
            ) { categories, items, channels, stocks ->
                Quad(categories, items, channels, stocks)
            }
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.message ?: "Gagal memuat daftar menu."
                        )
                    }
                }
                .collect { (categories, items, channels, stocks) ->
                    val currentCategory = _uiState.value.selectedCategoryId
                    val validCategoryId = if (currentCategory != null && categories.none { it.id == currentCategory }) {
                        null
                    } else {
                        currentCategory
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            categories = categories.sortedBy { cat -> cat.sortOrder },
                            menuItems = items,
                            channels = channels.sortedBy { ch -> ch.sortOrder },
                            stockItems = stocks.sortedBy { st -> st.name.lowercase() },
                            selectedCategoryId = validCategoryId,
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onCategorySelected(categoryId: Long?) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onTogglePackagesOnly(enabled: Boolean) {
        _uiState.update { it.copy(showPackagesOnly = enabled) }
    }

    fun onToggleShowInactive(show: Boolean) {
        _uiState.update { it.copy(showInactive = show) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    suspend fun getMenuItemById(id: Long): MenuItem? {
        return menuRepository.getMenuItemById(id)
    }

    fun addCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val nextOrder = (_uiState.value.categories.maxOfOrNull { it.sortOrder } ?: 0) + 1
                menuRepository.upsertCategory(
                    MenuCategory(
                        name = trimmed,
                        sortOrder = nextOrder,
                        isActive = true
                    )
                )
            }.onSuccess {
                _events.emit(MenuUiEvent.ShowMessage("Kelompok \"$trimmed\" ditambahkan."))
            }.onFailure { err ->
                _events.emit(MenuUiEvent.ShowMessage(err.message ?: "Gagal menambah kelompok menu."))
            }
        }
    }

    fun renameCategory(category: MenuCategory, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                menuRepository.upsertCategory(category.copy(name = trimmed))
            }.onSuccess {
                _events.emit(MenuUiEvent.ShowMessage("Kelompok diubah menjadi \"$trimmed\"."))
            }.onFailure { err ->
                _events.emit(MenuUiEvent.ShowMessage(err.message ?: "Gagal mengubah kelompok menu."))
            }
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            runCatching {
                menuRepository.deleteCategory(categoryId)
            }.onSuccess {
                if (_uiState.value.selectedCategoryId == categoryId) {
                    _uiState.update { it.copy(selectedCategoryId = null) }
                }
                _events.emit(MenuUiEvent.ShowMessage("Kelompok menu dihapus."))
            }.onFailure { err ->
                _events.emit(MenuUiEvent.ShowMessage(err.message ?: "Gagal menghapus kelompok menu."))
            }
        }
    }

    fun toggleMenuItemActive(item: MenuItem, isActive: Boolean) {
        viewModelScope.launch {
            runCatching {
                menuRepository.setMenuItemActive(item.id, isActive)
            }.onSuccess {
                val statusLabel = if (isActive) "ditampilkan lagi" else "disembunyikan sementara"
                _events.emit(MenuUiEvent.ShowMessage("Menu \"${item.name}\" $statusLabel."))
            }.onFailure { err ->
                _events.emit(MenuUiEvent.ShowMessage(err.message ?: "Gagal mengubah tampilan menu."))
            }
        }
    }

    fun saveMenuItem(
        existingId: Long?,
        categoryId: Long?,
        sku: String,
        name: String,
        description: String,
        isPackage: Boolean,
        packageContents: String,
        basePrice: Long,
        hppCost: Long,
        channelPrices: Map<String, Long>,
        addons: List<MenuAddon>,
        recipeLinks: List<RecipeIngredientLink>,
        isActive: Boolean
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            viewModelScope.launch {
                _events.emit(MenuUiEvent.ShowMessage("Nama menu wajib diisi dulu."))
            }
            return
        }
        val categoryName = _uiState.value.categories.firstOrNull { it.id == categoryId }?.name.orEmpty()
        val item = MenuItem(
            id = existingId ?: 0L,
            categoryId = categoryId,
            categoryName = categoryName,
            sku = sku.trim(),
            name = trimmedName,
            description = description.trim(),
            isPackage = isPackage,
            packageContents = if (isPackage) packageContents.trim() else "",
            basePrice = basePrice.coerceAtLeast(0L),
            hppCost = hppCost.coerceAtLeast(0L),
            channelPrices = channelPrices
                .filterValues { it > 0L }
                .mapKeys { (k, _) -> k.trim().uppercase() },
            addons = addons.map {
                it.copy(
                    menuItemId = existingId ?: 0L,
                    name = it.name.trim(),
                    price = it.price.coerceAtLeast(0L),
                    hppCost = it.hppCost.coerceAtLeast(0L)
                )
            },
            recipeLinks = recipeLinks.map {
                it.copy(
                    menuItemId = existingId ?: 0L,
                    quantityRequired = it.quantityRequired.coerceAtLeast(0.0)
                )
            },
            isActive = isActive,
            updatedAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            runCatching {
                menuRepository.upsertMenuItem(item)
            }.onSuccess { savedId ->
                _events.emit(
                    MenuUiEvent.ShowMessage(
                        if (existingId == null || existingId == 0L) {
                            "Menu \"$trimmedName\" berhasil ditambahkan."
                        } else {
                            "Perubahan \"$trimmedName\" berhasil disimpan."
                        }
                    )
                )
                _events.emit(MenuUiEvent.MenuSaved(savedId))
            }.onFailure { err ->
                _events.emit(MenuUiEvent.ShowMessage(err.message ?: "Gagal menyimpan menu. Silakan coba lagi."))
            }
        }
    }

    fun deleteMenuItem(itemId: Long) {
        viewModelScope.launch {
            runCatching {
                menuRepository.deleteMenuItem(itemId)
            }.onSuccess {
                _events.emit(MenuUiEvent.ShowMessage("Menu berhasil dihapus."))
                _events.emit(MenuUiEvent.MenuDeleted)
            }.onFailure { err ->
                _events.emit(MenuUiEvent.ShowMessage(err.message ?: "Gagal menghapus menu. Silakan coba lagi."))
            }
        }
    }

    fun suggestChannelPrice(basePrice: Long, commissionPct: Double): Long {
        return CommissionCalculator.suggestMarkedUpPrice(
            targetNetPrice = basePrice,
            commissionPct = commissionPct,
            roundUpToNearest = 500L
        )
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    companion object {
        fun factory(
            menuRepository: MenuRepository,
            channelRepository: ChannelRepository,
            inventoryRepository: InventoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(MenuViewModel::class.java)) {
                    return MenuViewModel(
                        menuRepository = menuRepository,
                        channelRepository = channelRepository,
                        inventoryRepository = inventoryRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
