@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.manayam.app.ui.recap

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.WarningAmber
import com.manayam.app.ui.theme.WarningAmberContainer
import java.text.DecimalFormat

@Composable
fun QuickRecapScreen(
    viewModel: RecapViewModel,
    editOrderId: Long? = null,
    onNavigateBack: (() -> Unit)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onShareInvoiceImage: ((OrderDetail) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.recapState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var customizingMenu by remember { mutableStateOf<MenuItem?>(null) }
    var showCheckoutSheet by remember { mutableStateOf(false) }

    LaunchedEffect(editOrderId) {
        viewModel.prepareOrderSession(editOrderId)
    }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val message = uiState.errorMessage ?: uiState.feedbackMessage
        if (message != null && uiState.savedConfirmationOrder == null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearRecapMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (uiState.editOrderId != null) {
                                "Edit Rekap ${uiState.editOrderNumber}"
                            } else {
                                "Rekap Penjualan Cepat"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        uiState.selectedChannel?.let { ch ->
                            val pctText = formatCommissionPct(uiState.activeCommissionPct)
                            Text(
                                text = "${ch.name} • Komisi $pctText",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChannelColors.forChannel(ch.code, ch.colorHex)
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onNavigateBack != null) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali"
                            )
                        }
                    }
                },
                actions = {
                    if (uiState.cartLines.isNotEmpty() && uiState.editOrderId == null) {
                        TextButton(onClick = { viewModel.resetDraft() }) {
                            Text("Reset")
                        }
                    }
                    if (onOpenHistory != null) {
                        IconButton(onClick = onOpenHistory) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Riwayat Penjualan"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (!adaptive.isTablet) {
                StickyCheckoutBar(
                    uiState = uiState,
                    onExpand = { showCheckoutSheet = true },
                    onSave = { viewModel.saveRecap() }
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (adaptive.isTablet) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = adaptive.horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight()
                ) {
                    ChannelChipBar(
                        channels = uiState.channels,
                        selectedChannelId = uiState.selectedChannel?.id,
                        onSelectChannel = viewModel::selectChannel
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SearchAndCategorySection(
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = viewModel::updateSearchQuery,
                        categories = uiState.categories.map { it.id to it.name },
                        selectedCategoryId = uiState.selectedCategoryId,
                        onSelectCategory = viewModel::selectCategory
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MenuGridPane(
                        items = uiState.filteredMenuItems,
                        selectedChannel = uiState.selectedChannel,
                        totalQtyProvider = uiState::totalQtyForMenu,
                        onIncrement = viewModel::incrementPlainMenu,
                        onDecrement = viewModel::decrementPlainMenu,
                        onCustomize = { customizingMenu = it },
                        columns = if (adaptive.screenWidthDp >= 900) 3 else 2
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp)
                            .imePadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CheckoutFormContent(
                            uiState = uiState,
                            onUpdateLineQty = viewModel::updateCartLineQuantity,
                            onRemoveLine = viewModel::removeCartLine,
                            onDiscountChange = viewModel::updateDiscountText,
                            onDeliveryFeeChange = viewModel::updateDeliveryFeeText,
                            onExternalRefChange = viewModel::updateExternalOrderRef,
                            onCustomerNameChange = viewModel::updateCustomerName,
                            onPaymentMethodChange = viewModel::updatePaymentMethod,
                            onNotesChange = viewModel::updateNotes,
                            onManualNetChange = viewModel::updateManualNetOverride,
                            onResetManualNet = viewModel::resetManualNetOverride,
                            onSave = { viewModel.saveRecap() }
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                ChannelChipBar(
                    channels = uiState.channels,
                    selectedChannelId = uiState.selectedChannel?.id,
                    onSelectChannel = viewModel::selectChannel,
                    contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding)
                )
                Spacer(modifier = Modifier.height(6.dp))
                SearchAndCategorySection(
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    categories = uiState.categories.map { it.id to it.name },
                    selectedCategoryId = uiState.selectedCategoryId,
                    onSelectCategory = viewModel::selectCategory,
                    horizontalPadding = adaptive.horizontalPadding
                )
                if (uiState.stockWarnings.isNotEmpty() && uiState.cartLines.isNotEmpty()) {
                    Box(modifier = Modifier.padding(horizontal = adaptive.horizontalPadding, vertical = 6.dp)) {
                        LowStockWarningNotice(
                            warnings = uiState.stockWarnings,
                            compact = true
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (uiState.filteredMenuItems.isEmpty()) {
                    EmptyMenuState(
                        hasSearch = uiState.searchQuery.isNotBlank() || uiState.selectedCategoryId != null,
                        onClearFilter = {
                            viewModel.updateSearchQuery("")
                            viewModel.selectCategory(null)
                        }
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = adaptive.horizontalPadding,
                            end = adaptive.horizontalPadding,
                            top = 4.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.filteredMenuItems, key = { it.id }) { menu ->
                            val channelPrice = uiState.selectedChannel?.let { menu.priceForChannel(it) }
                                ?: menu.basePrice
                            MenuQuickCard(
                                menu = menu,
                                channelPrice = channelPrice,
                                totalQty = uiState.totalQtyForMenu(menu.id),
                                onIncrement = { viewModel.incrementPlainMenu(menu) },
                                onDecrement = { viewModel.decrementPlainMenu(menu) },
                                onCustomize = { customizingMenu = menu }
                            )
                        }
                    }
                }
            }
        }
    }

    customizingMenu?.let { menu ->
        val channelPrice = uiState.selectedChannel?.let { menu.priceForChannel(it) } ?: menu.basePrice
        AddonNotesBottomSheet(
            menu = menu,
            unitPrice = channelPrice,
            onDismiss = { customizingMenu = null },
            onConfirm = { qty, addons, note ->
                viewModel.addCustomizedLine(menu, qty, addons, note)
                customizingMenu = null
            }
        )
    }

    if (showCheckoutSheet && !adaptive.isTablet) {
        ModalBottomSheet(
            onDismissRequest = { showCheckoutSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Rincian & Pembayaran",
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = { showCheckoutSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                    }
                }
                CheckoutFormContent(
                    uiState = uiState,
                    onUpdateLineQty = viewModel::updateCartLineQuantity,
                    onRemoveLine = viewModel::removeCartLine,
                    onDiscountChange = viewModel::updateDiscountText,
                    onDeliveryFeeChange = viewModel::updateDeliveryFeeText,
                    onExternalRefChange = viewModel::updateExternalOrderRef,
                    onCustomerNameChange = viewModel::updateCustomerName,
                    onPaymentMethodChange = viewModel::updatePaymentMethod,
                    onNotesChange = viewModel::updateNotes,
                    onManualNetChange = viewModel::updateManualNetOverride,
                    onResetManualNet = viewModel::resetManualNetOverride,
                    onSave = {
                        showCheckoutSheet = false
                        viewModel.saveRecap()
                    }
                )
            }
        }
    }

    uiState.savedConfirmationOrder?.let { savedOrder ->
        val wasEdit = uiState.editOrderId != null
        SavedRecapConfirmationDialog(
            order = savedOrder,
            wasEdit = wasEdit,
            onShareWhatsAppText = {
                val msg = viewModel.buildWhatsAppMessage(savedOrder, uiState.storeProfile)
                sharePlainTextViaWhatsApp(context, savedOrder.customerPhone, msg)
            },
            onSharePdf = {
                viewModel.prepareInvoicePdfShare(savedOrder) { payload ->
                    sharePdfIntent(context, payload.uri, payload.caption)
                }
            },
            onShareImage = onShareInvoiceImage?.let { callback -> { callback(savedOrder) } },
            onPrintThermal = { viewModel.printOrderReceipt(savedOrder) },
            onOpenHistory = onOpenHistory?.let { nav ->
                {
                    viewModel.dismissSavedConfirmation(startFresh = true)
                    nav()
                }
            },
            onNewRecap = {
                viewModel.dismissSavedConfirmation(startFresh = true)
                if (wasEdit && onNavigateBack != null) onNavigateBack()
            },
            onDismiss = { viewModel.dismissSavedConfirmation(startFresh = !wasEdit) }
        )
    }
}

@Composable
private fun ChannelChipBar(
    channels: List<SalesChannel>,
    selectedChannelId: Long?,
    onSelectChannel: (SalesChannel) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(channels, key = { it.id }) { channel ->
            val selected = channel.id == selectedChannelId
            val brandColor = ChannelColors.forChannel(channel.code, channel.colorHex)
            val pctLabel = formatCommissionPct(channel.defaultCommissionPct)
            FilterChip(
                selected = selected,
                onClick = { onSelectChannel(channel) },
                label = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (selected) Color.White else brandColor)
                        )
                        Text(
                            text = if (channel.defaultCommissionPct > 0.0) {
                                "${channel.name} ($pctLabel)"
                            } else {
                                channel.name
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = brandColor,
                    selectedLabelColor = Color.White,
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = if (selected) brandColor else MaterialTheme.colorScheme.outlineVariant
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
private fun SearchAndCategorySection(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    categories: List<Pair<Long, String>>,
    selectedCategoryId: Long?,
    onSelectCategory: (Long?) -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            placeholder = { Text("Cari menu atau paket...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp)
        )
        if (categories.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "cat_all") {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Semua") },
                        shape = RoundedCornerShape(50)
                    )
                }
                items(categories, key = { it.first }) { (id, name) ->
                    FilterChip(
                        selected = selectedCategoryId == id,
                        onClick = { onSelectCategory(id) },
                        label = { Text(name) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuGridPane(
    items: List<MenuItem>,
    selectedChannel: SalesChannel?,
    totalQtyProvider: (Long) -> Int,
    onIncrement: (MenuItem) -> Unit,
    onDecrement: (MenuItem) -> Unit,
    onCustomize: (MenuItem) -> Unit,
    columns: Int
) {
    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Menu tidak ditemukan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { it.id }) { menu ->
            val price = selectedChannel?.let { menu.priceForChannel(it) } ?: menu.basePrice
            MenuQuickCard(
                menu = menu,
                channelPrice = price,
                totalQty = totalQtyProvider(menu.id),
                onIncrement = { onIncrement(menu) },
                onDecrement = { onDecrement(menu) },
                onCustomize = { onCustomize(menu) }
            )
        }
    }
}

@Composable
private fun MenuQuickCard(
    menu: MenuItem,
    channelPrice: Long,
    totalQty: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onCustomize: () -> Unit
) {
    val inCart = totalQty > 0
    val hasAddons = menu.addons.any { it.isAvailable }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onCustomize),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (inCart) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (inCart) 1.5.dp else 1.dp,
            color = if (inCart) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = menu.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (menu.isPackage) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "Paket",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                Text(
                    text = Formatters.formatRupiah(channelPrice),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (hasAddons || menu.categoryName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasAddons) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Add-on / Catatan",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = menu.categoryName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (totalQty == 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onIncrement)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Tambah ${menu.name}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDecrement)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Kurangi",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "$totalQty",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onIncrement)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Tambah",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickyCheckoutBar(
    uiState: QuickRecapUiState,
    onExpand: () -> Unit,
    onSave: () -> Unit
) {
    val commission = uiState.commissionResult
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        shadowElevation = 8.dp,
        tonalElevation = 4.dp,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onExpand)
                    .padding(vertical = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${uiState.totalItemCount} item",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (commission.isNetManualOverride) {
                        Text(
                            text = "• Override",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ExpandLess,
                        contentDescription = "Buka rincian",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.formatRupiah(commission.netPayoutAmount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Button(
                onClick = onSave,
                enabled = uiState.cartLines.isNotEmpty() && !uiState.isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(48.dp)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        text = if (uiState.editOrderId != null) "Simpan Edit" else "Simpan Rekap",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckoutFormContent(
    uiState: QuickRecapUiState,
    onUpdateLineQty: (String, Int) -> Unit,
    onRemoveLine: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onDeliveryFeeChange: (String) -> Unit,
    onExternalRefChange: (String) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onPaymentMethodChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onManualNetChange: (String) -> Unit,
    onResetManualNet: () -> Unit,
    onSave: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val commission = uiState.commissionResult

    if (uiState.cartLines.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            )
        ) {
            Text(
                text = "Belum ada menu dipilih. Ketuk tombol + pada daftar menu untuk menambahkan item.",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Keranjang (${uiState.totalItemCount} item)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            uiState.cartLines.forEach { line ->
                CartLineRow(
                    line = line,
                    onIncrement = { onUpdateLineQty(line.lineKey, line.quantity + 1) },
                    onDecrement = { onUpdateLineQty(line.lineKey, line.quantity - 1) },
                    onRemove = { onRemoveLine(line.lineKey) }
                )
            }
        }
    }

    if (uiState.stockWarnings.isNotEmpty()) {
        LowStockWarningNotice(warnings = uiState.stockWarnings, compact = false)
    }

    HorizontalDivider()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = uiState.discountText,
            onValueChange = onDiscountChange,
            modifier = Modifier.weight(1f),
            label = { Text("Diskon (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        OutlinedTextField(
            value = uiState.deliveryFeeText,
            onValueChange = onDeliveryFeeChange,
            modifier = Modifier.weight(1f),
            label = { Text("Ongkir (Rp)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
    }

    OutlinedTextField(
        value = uiState.externalOrderRef,
        onValueChange = onExternalRefChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Kode Order Ojol / Referensi (Opsional)") },
        placeholder = { Text("Contoh: GF-12345") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )

    OutlinedTextField(
        value = uiState.customerName,
        onValueChange = onCustomerNameChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Nama Pelanggan (Opsional)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "Metode Pembayaran",
            style = MaterialTheme.typography.labelLarge
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RECAP_PAYMENT_METHODS.forEach { method ->
                FilterChip(
                    selected = uiState.paymentMethod == method,
                    onClick = { onPaymentMethodChange(method) },
                    label = { Text(method) },
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryRow("Subtotal Kotor", Formatters.formatRupiah(commission.grossSubtotal))
            if (commission.discountAmount > 0L) {
                SummaryRow(
                    "Diskon",
                    "-${Formatters.formatRupiah(commission.discountAmount)}",
                    valueColor = if (isDark) Color(0xFFFFB4AB) else LossRed
                )
            }
            if (commission.deliveryFee > 0L) {
                SummaryRow("Ongkir", Formatters.formatRupiah(commission.deliveryFee))
            }
            SummaryRow(
                label = "Total Tagihan Pelanggan",
                value = Formatters.formatRupiah(commission.customerTotalBill),
                bold = true
            )
            val commPctLabel = formatCommissionPct(commission.commissionPct)
            SummaryRow(
                label = if (commission.isNetManualOverride) {
                    "Potongan Platform Aktual (Est. $commPctLabel)"
                } else {
                    "Estimasi Potongan Platform ($commPctLabel)"
                },
                value = "-${Formatters.formatRupiah(commission.platformFeeAmount)}",
                valueColor = if (commission.platformFeeAmount > 0L) {
                    if (isDark) Color(0xFFFFB4AB) else LossRed
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = uiState.manualNetOverrideText,
                onValueChange = onManualNetChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Pendapatan Bersih Cair (Override Manual)") },
                placeholder = {
                    Text("Otomatis: ${Formatters.formatRupiah(commission.calculatedNetPayout)}")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    if (commission.isNetManualOverride) {
                        IconButton(onClick = onResetManualNet) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Reset ke hitung otomatis"
                            )
                        }
                    }
                },
                supportingText = {
                    Text(
                        if (commission.isNetManualOverride) {
                            "Override aktif. Estimasi otomatis: ${Formatters.formatRupiah(commission.calculatedNetPayout)}"
                        } else {
                            "Isi jika angka cair di aplikasi Ojol berbeda karena promo/biaya."
                        }
                    )
                }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bersih Cair",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = Formatters.formatRupiah(commission.netPayoutAmount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (uiState.totalEstimatedHpp > 0L) {
                val profitColor = if (uiState.estimatedGrossProfit >= 0L) {
                    if (isDark) Color(0xFF96D5A3) else ProfitGreen
                } else {
                    if (isDark) Color(0xFFFFB4AB) else LossRed
                }
                SummaryRow(
                    label = "Estimasi Laba Kotor (setelah HPP)",
                    value = Formatters.formatRupiah(uiState.estimatedGrossProfit),
                    valueColor = profitColor
                )
            }
        }
    }

    OutlinedTextField(
        value = uiState.notes,
        onValueChange = onNotesChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Catatan Rekap (Opsional)") },
        minLines = 2,
        shape = RoundedCornerShape(12.dp)
    )

    Button(
        onClick = onSave,
        enabled = uiState.cartLines.isNotEmpty() && !uiState.isSaving,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        if (uiState.isSaving) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(
                text = if (uiState.editOrderId != null) "Simpan Perubahan Rekap" else "Simpan Rekap",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CartLineRow(
    line: RecapCartLine,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = line.menuName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (line.selectedAddons.isNotEmpty()) {
                    Text(
                        text = line.selectedAddons.joinToString(", ") {
                            if (it.quantity > 1) "${it.name} x${it.quantity}" else it.name
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (line.notes.isNotBlank()) {
                    Text(
                        text = "Catatan: ${line.notes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = Formatters.formatRupiah(line.lineSubtotal),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDecrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = "${line.quantity}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(onClick = onIncrement, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Hapus",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun LowStockWarningNotice(
    warnings: List<RecapStockWarning>,
    compact: Boolean
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (isDark) Color(0xFF4B2E00) else WarningAmberContainer
    val content = if (isDark) Color(0xFFFFDF9E) else Color(0xFF4E2D00)
    val accent = if (isDark) Color(0xFFF9BD48) else WarningAmber

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = container
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Peringatan Stok (tidak menghalangi simpan)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = content
                )
                val shown = if (compact) warnings.take(2) else warnings
                shown.forEach { w ->
                    val status = if (w.isInsufficient) {
                        "kurang (butuh ${Formatters.formatQuantity(w.neededQty)}, stok ${Formatters.formatQuantity(w.availableQty)} ${w.unit})"
                    } else {
                        "menipis (stok ${Formatters.formatQuantity(w.availableQty)} ${w.unit})"
                    }
                    Text(
                        text = "• ${w.stockItemName}: $status",
                        style = MaterialTheme.typography.labelSmall,
                        color = content.copy(alpha = 0.9f),
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AddonNotesBottomSheet(
    menu: MenuItem,
    unitPrice: Long,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Int, addons: List<SelectedAddonSnapshot>, notes: String) -> Unit
) {
    var quantity by remember { mutableIntStateOf(1) }
    var notes by remember { mutableStateOf("") }
    val selectedAddonIds = remember { mutableStateMapOf<Long, Boolean>() }
    val availableAddons = remember(menu) { menu.addons.filter { it.isAvailable } }

    val addonsTotal = availableAddons
        .filter { selectedAddonIds[it.id] == true }
        .sumOf { it.price }
    val previewTotal = (unitPrice + addonsTotal) * quantity

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(menu.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = Formatters.formatRupiah(unitPrice),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (menu.isPackage && menu.packageContents.isNotBlank()) {
                    Text(
                        text = "Isi paket: ${menu.packageContents}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (availableAddons.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pilih Add-on", style = MaterialTheme.typography.titleSmall)
                    availableAddons.forEach { addon ->
                        val checked = selectedAddonIds[addon.id] == true
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedAddonIds[addon.id] = !checked }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { selectedAddonIds[addon.id] = it }
                            )
                            Text(
                                text = addon.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "+${Formatters.formatRupiah(addon.price)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Catatan Menu (Opsional)") },
                placeholder = { Text("Contoh: Pedas sedang, tanpa timun") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Jumlah", style = MaterialTheme.typography.titleSmall)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { if (quantity > 1) quantity-- }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Kurangi")
                        }
                    }
                    Text(
                        text = "$quantity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { quantity++ }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Tambah",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val snapshots = availableAddons
                        .filter { selectedAddonIds[it.id] == true }
                        .map {
                            SelectedAddonSnapshot(
                                addonId = it.id,
                                name = it.name,
                                price = it.price,
                                hppCost = it.hppCost,
                                quantity = 1
                            )
                        }
                    onConfirm(quantity, snapshots, notes)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Tambah • ${Formatters.formatRupiah(previewTotal)}")
            }
        }
    }
}

@Composable
private fun SavedRecapConfirmationDialog(
    order: OrderDetail,
    wasEdit: Boolean,
    onShareWhatsAppText: () -> Unit,
    onSharePdf: () -> Unit,
    onShareImage: (() -> Unit)?,
    onPrintThermal: () -> Unit,
    onOpenHistory: (() -> Unit)?,
    onNewRecap: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = if (isDark) Color(0xFF96D5A3) else ProfitGreen,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = if (wasEdit) "Perubahan Tersimpan!" else "Rekap Tersimpan!"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${order.orderNumber} • ${order.channelName}\nBersih Cair: ${Formatters.formatRupiah(order.netPayoutAmount)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onShareWhatsAppText, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WA Teks")
                    }
                    OutlinedButton(onClick = onSharePdf, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF")
                    }
                    if (onShareImage != null) {
                        OutlinedButton(onClick = onShareImage, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PNG")
                        }
                    }
                    OutlinedButton(onClick = onPrintThermal, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cetak")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onNewRecap) {
                Text(if (wasEdit) "Selesai" else "Rekap Baru")
            }
        },
        dismissButton = {
            if (onOpenHistory != null) {
                TextButton(onClick = onOpenHistory) {
                    Text("Lihat Riwayat")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Tutup")
                }
            }
        }
    )
}

@Composable
private fun EmptyMenuState(
    hasSearch: Boolean,
    onClearFilter: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (hasSearch) "Tidak ada menu cocok dengan filter." else "Belum ada menu aktif.",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (hasSearch) {
            TextButton(onClick = onClearFilter) {
                Text("Reset Filter")
            }
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}

internal fun formatCommissionPct(pct: Double): String {
    val df = DecimalFormat("0.##")
    return "${df.format(pct)}%"
}

internal fun sharePlainTextViaWhatsApp(context: Context, phone: String, message: String) {
    val waUrl = Formatters.buildWhatsAppUrl(phone, message)
    if (waUrl != null) {
        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (waIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(waIntent)
            return
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Nota via"))
    }.onFailure {
        Toast.makeText(context, "Tidak ada aplikasi untuk berbagi.", Toast.LENGTH_SHORT).show()
    }
}

internal fun sharePdfIntent(context: Context, uri: Uri, caption: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = android.content.ClipData.newRawUri(null, uri)
        if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, "Kirim Invoice PDF"))
    }.onFailure {
        Toast.makeText(context, "Gagal membuka aplikasi berbagi.", Toast.LENGTH_SHORT).show()
    }
}
