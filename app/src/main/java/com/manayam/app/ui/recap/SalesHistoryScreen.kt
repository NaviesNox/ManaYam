@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.manayam.app.ui.recap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.ProfitGreenContainer
import com.manayam.app.ui.theme.LocalStatusColors

@Composable
fun SalesHistoryScreen(
    viewModel: RecapViewModel,
    onNavigateBack: (() -> Unit)? = null,
    onEditOrder: (OrderDetail) -> Unit = {},
    onShareInvoiceImage: ((OrderDetail) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.historyState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingDeleteOrder by remember { mutableStateOf<OrderDetail?>(null) }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val message = uiState.errorMessage ?: uiState.feedbackMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearHistoryMessages()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Riwayat Jualan",
                            style = MaterialTheme.typography.titleLarge
                        )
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::setHistorySearchQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = adaptive.horizontalPadding),
                placeholder = { Text("Cari no. nota, no. aplikasi, atau nama pembeli...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setHistorySearchQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Date filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SalesDateFilter.entries, key = { it.name }) { filter ->
                    FilterChip(
                        selected = uiState.dateFilter == filter,
                        onClick = { viewModel.setHistoryDateFilter(filter) },
                        label = { Text(filter.label) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }

            // Channel filter chips
            if (uiState.channels.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = adaptive.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "all_ch") {
                        FilterChip(
                            selected = uiState.selectedChannelId == null,
                            onClick = { viewModel.setHistoryChannelFilter(null) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Semua Asal") },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                    items(uiState.channels, key = { it.id }) { ch ->
                        val selected = uiState.selectedChannelId == ch.id
                        val brandColor = ChannelColors.forChannel(ch.code, ch.colorHex)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                viewModel.setHistoryChannelFilter(if (selected) null else ch.id)
                            },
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
                                    Text(ch.name)
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = brandColor,
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Summary strip
            HistorySummaryStrip(
                totalOrders = uiState.totalOrders,
                totalNetRevenue = uiState.totalNetRevenue,
                totalProfit = uiState.totalEstimatedProfit,
                modifier = Modifier.padding(horizontal = adaptive.horizontalPadding)
            )

            Spacer(modifier = Modifier.height(10.dp))

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                uiState.orders.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Text(
                                text = "Belum ada catatan jualan untuk pilihan ini.",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                adaptive.isTablet -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (adaptive.screenWidthDp >= 900) 3 else 2),
                        contentPadding = PaddingValues(
                            start = adaptive.horizontalPadding,
                            end = adaptive.horizontalPadding,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.orders, key = { it.id }) { order ->
                            SalesOrderHistoryCard(
                                order = order,
                                showPaymentStatus = uiState.storeProfile.trackPaymentStatus,
                                onClick = { viewModel.selectHistoryOrder(order) }
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = adaptive.horizontalPadding,
                            end = adaptive.horizontalPadding,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(uiState.orders, key = { it.id }) { order ->
                            SalesOrderHistoryCard(
                                order = order,
                                showPaymentStatus = uiState.storeProfile.trackPaymentStatus,
                                onClick = { viewModel.selectHistoryOrder(order) }
                            )
                        }
                    }
                }
            }
        }
    }

    uiState.selectedOrder?.let { detail ->
        OrderDetailBottomSheet(
            order = detail,
            onDismiss = { viewModel.selectHistoryOrder(null) },
            onEdit = {
                viewModel.selectHistoryOrder(null)
                onEditOrder(detail)
            },
            onDelete = { pendingDeleteOrder = detail },
            onPrintThermal = { viewModel.printOrderReceipt(detail, fromHistory = true) },
            onSharePdf = {
                viewModel.prepareInvoicePdfShare(detail, fromHistory = true) { payload ->
                    sharePdfIntent(context, payload.uri, payload.caption)
                }
            },
            onShareWhatsAppText = {
                val msg = viewModel.buildWhatsAppMessage(detail, uiState.storeProfile)
                sharePlainTextViaWhatsApp(context, detail.customerPhone, msg)
            },
            onShareInvoiceImage = onShareInvoiceImage?.let { callback -> { callback(detail) } }
        )
    }

    pendingDeleteOrder?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteOrder = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Hapus Catatan Jualan Ini?") },
            text = {
                Text(
                    "Catatan ${target.orderNumber} sebesar ${Formatters.formatRupiah(target.netPayoutAmount)} akan dihapus. Data yang sudah dihapus tidak bisa dikembalikan ya."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteOrder(target.id, fromHistory = true)
                        pendingDeleteOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteOrder = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun HistorySummaryStrip(
    totalOrders: Int,
    totalNetRevenue: Long,
    totalProfit: Long,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.5f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(0.75f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Jualan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "$totalOrders",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(modifier = Modifier.weight(1.15f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Uang Masuk",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.formatCompactRupiah(totalNetRevenue),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Column(
                modifier = Modifier.weight(1.1f),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = if (totalProfit >= 0L) {
                            LocalStatusColors.current.successText
                        } else {
                            LocalStatusColors.current.dangerText
                        },
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Untung",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.formatCompactRupiah(totalProfit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (totalProfit >= 0L) {
                        LocalStatusColors.current.successText
                    } else {
                        LocalStatusColors.current.dangerText
                    }
                )
            }
        }
    }
}

@Composable
private fun SalesOrderHistoryCard(
    order: OrderDetail,
    showPaymentStatus: Boolean = true,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val brandColor = ChannelColors.forChannel(order.channelCode, null)
    val profit = order.estimatedGrossProfit
    val profitColor = if (profit >= 0L) {
        LocalStatusColors.current.successText
    } else {
        LocalStatusColors.current.dangerText
    }
    val totalPortions = order.items.sumOf { it.quantity }
    val itemsSummary = order.items.firstOrNull()?.let { first ->
        val extra = (order.items.size - 1).takeIf { it > 0 }?.let { " +$it item" } ?: ""
        "$totalPortions porsi • ${first.menuNameSnapshot}$extra"
    } ?: "$totalPortions porsi"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brandColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = order.channelName.ifBlank { order.channelCode },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = brandColor
                        )
                    }
                    if (showPaymentStatus) {
                        val (payBg, payFg) = when (order.paymentStatus) {
                            com.manayam.app.core.model.PaymentStatus.PAID ->
                                LocalStatusColors.current.successBg to LocalStatusColors.current.successText
                            com.manayam.app.core.model.PaymentStatus.DP_PARTIAL ->
                                LocalStatusColors.current.warningBg to LocalStatusColors.current.warningText
                            com.manayam.app.core.model.PaymentStatus.UNPAID ->
                                LocalStatusColors.current.dangerBg to LocalStatusColors.current.dangerText
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = payBg) {
                            Text(
                                text = order.paymentStatus.label,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = payFg
                            )
                        }
                    }
                    if (order.orderKind == OrderKind.PRE_ORDER) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Celebration,
                                    contentDescription = null,
                                    modifier = Modifier.size(11.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Katering",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    if (order.isNetManualOverride) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "Diubah Manual",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
                Text(
                    text = Formatters.formatDateTime(order.orderDateMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val title = buildString {
                        append(order.orderNumber)
                        if (order.externalOrderRef.isNotBlank()) append(" • ${order.externalOrderRef}")
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (order.customerName.isNotBlank()) {
                        Text(
                            text = order.customerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = itemsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatRupiah(order.netPayoutAmount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (order.totalEstimatedHpp > 0L) {
                        Text(
                            text = "Untung ~${Formatters.formatCompactRupiah(profit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = profitColor
                        )
                    }
                    if (order.fulfillmentStatus == FulfillmentStatus.CANCELLED) {
                        Text(
                            text = "Dibatalkan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderDetailBottomSheet(
    order: OrderDetail,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPrintThermal: () -> Unit,
    onSharePdf: () -> Unit,
    onShareWhatsAppText: () -> Unit,
    onShareInvoiceImage: (() -> Unit)?
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val brandColor = ChannelColors.forChannel(order.channelCode, null)
    val profit = order.estimatedGrossProfit
    val profitColor = if (profit >= 0L) {
        LocalStatusColors.current.successText
    } else {
        LocalStatusColors.current.dangerText
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = brandColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = order.channelName.ifBlank { order.channelCode },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = brandColor
                            )
                        }
                        val payIcon = when (order.paymentStatus) {
                            PaymentStatus.PAID -> Icons.Rounded.Verified
                            PaymentStatus.DP_PARTIAL -> Icons.Rounded.HourglassTop
                            PaymentStatus.UNPAID -> Icons.Rounded.WarningAmber
                        }
                        val payText = when (order.paymentStatus) {
                            PaymentStatus.PAID -> "Sudah Lunas"
                            PaymentStatus.DP_PARTIAL -> "Baru DP"
                            PaymentStatus.UNPAID -> "Belum Bayar"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LocalStatusColors.current.successBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = payIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = LocalStatusColors.current.successText
                                )
                                Text(
                                    text = payText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LocalStatusColors.current.successText
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Formatters.formatDateTime(order.orderDateMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (order.externalOrderRef.isNotBlank()) {
                        Text(
                            text = "No. Pesanan Aplikasi: ${order.externalOrderRef}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (order.customerName.isNotBlank() || order.customerPhone.isNotBlank()) {
                        Text(
                            text = listOf(order.customerName, order.customerPhone)
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            HorizontalDivider()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LunchDining,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Menu yang Dibeli", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                order.items.forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.quantity}x ${item.menuNameSnapshot}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = Formatters.formatRupiah(item.lineSubtotal),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (item.isPackageSnapshot && item.packageContentsSnapshot.isNotBlank()) {
                            Text(
                                text = "Isi: ${item.packageContentsSnapshot}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (item.selectedAddons.isNotEmpty()) {
                            Text(
                                text = "Tambahan: " + item.selectedAddons.joinToString(", ") {
                                    if (it.quantity > 1) "${it.name} x${it.quantity}" else it.name
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (item.notes.isNotBlank()) {
                            Text(
                                text = "Catatan: ${item.notes}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailMoneyRow("Total Harga Menu", Formatters.formatRupiah(order.grossSubtotal))
                    if (order.discountAmount > 0L) {
                        DetailMoneyRow(
                            "Potongan Harga",
                            "-${Formatters.formatRupiah(order.discountAmount)}",
                            LocalStatusColors.current.dangerText
                        )
                    }
                    if (order.deliveryFee > 0L) {
                        DetailMoneyRow("Ongkos Kirim", Formatters.formatRupiah(order.deliveryFee))
                    }
                    DetailMoneyRow("Total Dibayar Pembeli", Formatters.formatRupiah(order.totalCustomerBill))
                    if (order.platformFeeAmount > 0L || order.platformCommissionPct > 0.0) {
                        val label = if (order.isNetManualOverride) {
                            "Potongan Aplikasi (diubah manual)"
                        } else {
                            "Potongan Aplikasi (${formatCommissionPct(order.platformCommissionPct)})"
                        }
                        DetailMoneyRow(
                            label,
                            "-${Formatters.formatRupiah(order.platformFeeAmount)}",
                            LocalStatusColors.current.dangerText
                        )
                    }
                    DetailMoneyRow("Cara Bayar", friendlyRecapPaymentMethod(order.paymentMethod))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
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
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Uang Bersih Masuk",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = Formatters.formatRupiah(order.netPayoutAmount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (order.totalEstimatedHpp > 0L) {
                        DetailMoneyRow("Perkiraan Modal Bahan", Formatters.formatRupiah(order.totalEstimatedHpp))
                        DetailMoneyRow("Perkiraan Untung", Formatters.formatRupiah(profit), profitColor)
                    }
                }
            }

            if (order.notes.isNotBlank()) {
                Text(
                    text = "Catatan: ${order.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Share & Print actions
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onShareInvoiceImage != null) {
                    OutlinedButton(
                        onClick = onShareInvoiceImage,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kirim Gambar Nota (WA)")
                    }
                }
                OutlinedButton(
                    onClick = onSharePdf,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Dokumen (PDF)")
                }
                OutlinedButton(
                    onClick = onShareWhatsAppText,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kirim Pesan WA")
                }
                OutlinedButton(
                    onClick = onPrintThermal,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cetak Struk")
                }
            }

            // Edit / Delete row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hapus")
                }
                Button(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ubah")
                }
            }
        }
    }
}

@Composable
private fun DetailMoneyRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}
