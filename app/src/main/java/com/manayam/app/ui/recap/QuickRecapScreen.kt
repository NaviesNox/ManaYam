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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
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
import com.manayam.app.core.model.PaymentStatus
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
import com.manayam.app.ui.theme.LocalStatusColors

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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.editOrderId != null) {
                                    Icons.Rounded.Edit
                                } else {
                                    Icons.Rounded.AddShoppingCart
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = if (uiState.editOrderId != null) {
                                    "Ubah Jualan ${uiState.editOrderNumber}"
                                } else {
                                    "Catat Jualan"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        uiState.selectedChannel?.let { ch ->
                            val pctText = formatCommissionPct(uiState.activeCommissionPct)
                            val feeLabel = if (uiState.activeCommissionPct > 0.0) {
                                "Potongan aplikasi $pctText"
                            } else {
                                "Tanpa potongan"
                            }
                            Text(
                                text = "${ch.name} • $feeLabel",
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
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kosongkan")
                        }
                    }
                    if (onOpenHistory != null) {
                        IconButton(onClick = onOpenHistory) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Riwayat Jualan"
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
                            onPaymentStatusChange = viewModel::updateInitialPaymentStatus,
                            onDpAmountChange = viewModel::updateDpAmount,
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
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = uiState.customerName,
                    onValueChange = viewModel::updateCustomerName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = adaptive.horizontalPadding),
                    label = { Text("Atas Nama Pemesan (a.n.)") },
                    placeholder = { Text("Mis. Budi / Ibu Dina") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Rincian & Pembayaran",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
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
                    onPaymentStatusChange = viewModel::updateInitialPaymentStatus,
                    onDpAmountChange = viewModel::updateDpAmount,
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Pilih Asal Pesanan",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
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
            placeholder = { Text("Cari nama menu...") },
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SearchOff,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                Text(
                    text = "Menu belum ketemu. Coba kata kunci lain ya.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
                                imageVector = Icons.Rounded.AddCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Tambahan & catatan",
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
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onIncrement),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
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
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDecrement),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Kurangi ${menu.name}",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Text(
                        text = "$totalQty",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onIncrement),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Tambah ${menu.name}",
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
                        text = "${uiState.totalItemCount} menu",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (commission.isNetManualOverride) {
                        Text(
                            text = "• Diubah manual",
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
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.editOrderId != null) "Simpan Perubahan" else "Simpan Jualan",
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
    onPaymentStatusChange: (PaymentStatus) -> Unit,
    onDpAmountChange: (String) -> Unit,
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
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Text(
                    text = "Belum ada menu dipilih. Ketuk tombol + pada daftar menu untuk menambah.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Daftar Pesanan (${uiState.totalItemCount} menu)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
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
            label = { Text("Potongan Harga") },
            leadingIcon = { Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        OutlinedTextField(
            value = uiState.deliveryFeeText,
            onValueChange = onDeliveryFeeChange,
            modifier = Modifier.weight(1f),
            label = { Text("Ongkos Kirim") },
            leadingIcon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
    }

    OutlinedTextField(
        value = uiState.externalOrderRef,
        onValueChange = onExternalRefChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("No. Pesanan di Aplikasi (opsional)") },
        placeholder = { Text("Mis. GF-12345") },
        leadingIcon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(20.dp)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )

    OutlinedTextField(
        value = uiState.customerName,
        onValueChange = onCustomerNameChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Atas Nama Pemesan (a.n.)") },
        placeholder = { Text("Mis. Budi / Ibu Dina") },
        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(20.dp)) },
        singleLine = true,
        shape = RoundedCornerShape(12.dp)
    )

    if (uiState.storeProfile.trackPaymentStatus) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Status Pelunasan",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    PaymentStatus.PAID,
                    PaymentStatus.DP_PARTIAL,
                    PaymentStatus.UNPAID
                ).forEach { status ->
                    FilterChip(
                        selected = uiState.initialPaymentStatus == status,
                        onClick = { onPaymentStatusChange(status) },
                        label = { Text(status.label) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
            if (uiState.initialPaymentStatus == PaymentStatus.DP_PARTIAL) {
                OutlinedTextField(
                    value = uiState.dpAmountText,
                    onValueChange = onDpAmountChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah Uang Muka / DP (Rp)") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Cara Bayar",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RECAP_PAYMENT_METHODS.forEach { method ->
                val methodIcon = when (method) {
                    "Transfer Bank" -> Icons.Rounded.AccountBalance
                    "QRIS" -> Icons.Rounded.QrCode2
                    "Saldo Platform" -> Icons.Rounded.AccountBalanceWallet
                    else -> Icons.Rounded.Payments
                }
                FilterChip(
                    selected = uiState.paymentMethod == method,
                    onClick = { onPaymentMethodChange(method) },
                    leadingIcon = {
                        Icon(
                            imageVector = methodIcon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(friendlyRecapPaymentMethod(method)) },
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Hitungan Uang",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            SummaryRow("Total Harga Menu", Formatters.formatRupiah(commission.grossSubtotal))
            if (commission.discountAmount > 0L) {
                SummaryRow(
                    "Potongan Harga",
                    "-${Formatters.formatRupiah(commission.discountAmount)}",
                    valueColor = LocalStatusColors.current.dangerText
                )
            }
            if (commission.deliveryFee > 0L) {
                SummaryRow("Ongkos Kirim", Formatters.formatRupiah(commission.deliveryFee))
            }
            SummaryRow(
                label = "Total Dibayar Pembeli",
                value = Formatters.formatRupiah(commission.customerTotalBill),
                bold = true
            )
            val commPctLabel = formatCommissionPct(commission.commissionPct)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Percent,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (commission.isNetManualOverride) {
                            "Potongan Aplikasi (diubah manual)"
                        } else {
                            "Potongan Aplikasi ($commPctLabel)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "-${Formatters.formatRupiah(commission.platformFeeAmount)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = if (commission.platformFeeAmount > 0L) {
                        LocalStatusColors.current.dangerText
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = uiState.manualNetOverrideText,
                onValueChange = onManualNetChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Uang Bersih yang Masuk") },
                placeholder = {
                    Text("Otomatis: ${Formatters.formatRupiah(commission.calculatedNetPayout)}")
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                supportingText = {
                    Text(
                        if (commission.isNetManualOverride) {
                            "Jika uang masuk dari aplikasi berbeda, tinggal ubah angkanya di sini. Hitungan otomatis: ${Formatters.formatRupiah(commission.calculatedNetPayout)}"
                        } else {
                            "Jika uang masuk dari aplikasi berbeda, tinggal ubah angkanya di sini."
                        }
                    )
                }
            )
            if (commission.isNetManualOverride) {
                TextButton(
                    onClick = onResetManualNet,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hitung Otomatis")
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Uang Bersih yang Masuk",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = Formatters.formatRupiah(commission.netPayoutAmount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (uiState.totalEstimatedHpp > 0L) {
                val profitColor = if (uiState.estimatedGrossProfit >= 0L) {
                    LocalStatusColors.current.successText
                } else {
                    LocalStatusColors.current.dangerText
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = profitColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Perkiraan Untung (setelah modal)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = Formatters.formatRupiah(uiState.estimatedGrossProfit),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = profitColor
                    )
                }
            }
        }
    }

    OutlinedTextField(
        value = uiState.notes,
        onValueChange = onNotesChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Catatan (mis. tidak pedas)") },
        leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(20.dp)) },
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
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (uiState.editOrderId != null) "Simpan Perubahan" else "Simpan Jualan",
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
                IconButton(onClick = onDecrement, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "${line.quantity}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                IconButton(onClick = onIncrement, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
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
    val container = LocalStatusColors.current.warningBg
    val content = LocalStatusColors.current.textPrimary
    val accent = LocalStatusColors.current.warningText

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
                    text = "Stok Hampir Habis (tetap bisa disimpan)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = content
                )
                val shown = if (compact) warnings.take(2) else warnings
                shown.forEach { w ->
                    val status = if (w.isInsufficient) {
                        "kurang — butuh ${Formatters.formatQuantity(w.neededQty)}, sisa ${Formatters.formatQuantity(w.availableQty)} ${w.unit}"
                    } else {
                        "menipis — sisa ${Formatters.formatQuantity(w.availableQty)} ${w.unit}"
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCircleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Tambahan", style = MaterialTheme.typography.titleSmall)
                    }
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
                label = { Text("Catatan (mis. tidak pedas)") },
                placeholder = { Text("Mis. pedas sedang, tanpa timun") },
                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(20.dp)) },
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
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { if (quantity > 1) quantity-- },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Kurangi")
                            }
                        }
                    }
                    Text(
                        text = "$quantity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { quantity++ },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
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
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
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
                tint = LocalStatusColors.current.successText,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = if (wasEdit) "Perubahan Tersimpan!" else "Jualan Tersimpan!"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${order.orderNumber} • ${order.channelName}\nUang bersih masuk: ${Formatters.formatRupiah(order.netPayoutAmount)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onShareImage != null) {
                        OutlinedButton(
                            onClick = onShareImage,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kirim Gambar Nota (WA)")
                        }
                    }
                    OutlinedButton(
                        onClick = onSharePdf,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kirim Dokumen (PDF)")
                    }
                    OutlinedButton(
                        onClick = onShareWhatsAppText,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kirim Pesan WA")
                    }
                    OutlinedButton(
                        onClick = onPrintThermal,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cetak Struk")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onNewRecap) {
                if (!wasEdit) {
                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(if (wasEdit) "Selesai" else "Catat Lagi")
            }
        },
        dismissButton = {
            if (onOpenHistory != null) {
                TextButton(onClick = onOpenHistory) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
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
        Icon(
            imageVector = if (hasSearch) Icons.Rounded.SearchOff else Icons.Rounded.RestaurantMenu,
            contentDescription = null,
            modifier = Modifier.size(44.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        )
        Text(
            text = if (hasSearch) "Menu yang dicari belum ketemu." else "Belum ada menu yang bisa dipilih.",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (hasSearch) {
            TextButton(onClick = onClearFilter) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Tampilkan Semua")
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

internal fun friendlyRecapPaymentMethod(raw: String): String = when (raw.trim()) {
    "Saldo Platform" -> "Saldo Aplikasi"
    "" -> "Tunai"
    else -> raw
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
        context.startActivity(Intent.createChooser(sendIntent, "Kirim Nota via"))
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
        context.startActivity(Intent.createChooser(sendIntent, "Kirim Dokumen Nota (PDF)"))
    }.onFailure {
        Toast.makeText(context, "Gagal membuka aplikasi berbagi.", Toast.LENGTH_SHORT).show()
    }
}
