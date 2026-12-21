@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.manayam.app.ui.preorder

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderPaymentRecord
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.InfoBlue
import com.manayam.app.ui.theme.InfoBlueContainer
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.LossRedContainer
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.ProfitGreenContainer
import com.manayam.app.ui.theme.WarningAmber
import com.manayam.app.ui.theme.WarningAmberContainer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import com.manayam.app.ui.theme.LocalStatusColors

@Composable
fun PreOrderDetailScreen(
    viewModel: PreOrderViewModel,
    orderId: Long,
    onNavigateBack: () -> Unit,
    onEditPreOrder: (Long) -> Unit,
    onShareInvoiceImage: ((OrderDetail) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.detailState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showPaymentDialog by remember { mutableStateOf(false) }
    var pendingStatusChange by remember { mutableStateOf<FulfillmentStatus?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(orderId) {
        viewModel.loadOrderDetail(orderId)
    }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearDetailMessages()
        }
    }

    val order = uiState.order

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = order?.orderNumber ?: "Rincian Pesanan",
                            style = MaterialTheme.typography.titleLarge
                        )
                        order?.channelName?.takeIf { it.isNotBlank() }?.let { chName ->
                            Text(
                                text = chName,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChannelColors.forChannel(order.channelCode, null)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    if (order != null) {
                        IconButton(onClick = { onEditPreOrder(order.id) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Ubah Pesanan")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Hapus Pesanan",
                                tint = MaterialTheme.colorScheme.error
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
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            order == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventBusy,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Pesanan tidak ditemukan atau sudah dihapus.",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onNavigateBack) { Text("Kembali") }
                    }
                }
            }

            adaptive.isTablet -> {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = adaptive.horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ScheduleBannerCard(order = order)
                        CustomerInfoCard(
                            order = order,
                            onChatWhatsApp = {
                                val msg = viewModel.buildWhatsAppMessage(order, uiState.storeProfile)
                                openWhatsAppChat(context, order.customerPhone, msg)
                            }
                        )
                        ItemsAndPackagesCard(order = order)
                        if (order.notes.isNotBlank()) {
                            OrderNotesCard(notes = order.notes)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .verticalScroll(rememberScrollState())
                            .padding(top = 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (uiState.storeProfile.trackPaymentStatus) {
                            BalanceStatusBanner(order = order)
                        }
                        PrimaryActionButtons(
                            order = order,
                            isProcessing = uiState.isProcessing,
                            showPaymentAction = uiState.storeProfile.trackPaymentStatus,
                            onRecordPayment = { showPaymentDialog = true },
                            onRequestStatusChange = { pendingStatusChange = it }
                        )
                        if (uiState.storeProfile.trackPaymentStatus) {
                            PaymentTimelineCard(payments = order.payments)
                        }
                        FinancialDetailCard(order = order)
                        ShareAndPrintCard(
                            order = order,
                            onSharePdf = {
                                viewModel.prepareInvoicePdfShare(order) { payload ->
                                    sharePoPdfIntent(context, payload.uri, payload.caption)
                                }
                            },
                            onShareInvoiceImage = onShareInvoiceImage?.let { cb -> { cb(order) } },
                            onPrintReceipt = { viewModel.printReceipt(order) },
                            onPrintKitchen = { viewModel.printKitchenTicket(order) }
                        )
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = adaptive.horizontalPadding)
                        .padding(top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ScheduleBannerCard(order = order)
                    if (uiState.storeProfile.trackPaymentStatus) {
                        BalanceStatusBanner(order = order)
                    }
                    PrimaryActionButtons(
                        order = order,
                        isProcessing = uiState.isProcessing,
                        showPaymentAction = uiState.storeProfile.trackPaymentStatus,
                        onRecordPayment = { showPaymentDialog = true },
                        onRequestStatusChange = { pendingStatusChange = it }
                    )
                    CustomerInfoCard(
                        order = order,
                        onChatWhatsApp = {
                            val msg = viewModel.buildWhatsAppMessage(order, uiState.storeProfile)
                            openWhatsAppChat(context, order.customerPhone, msg)
                        }
                    )
                    ItemsAndPackagesCard(order = order)
                    if (order.notes.isNotBlank()) {
                        OrderNotesCard(notes = order.notes)
                    }
                    if (uiState.storeProfile.trackPaymentStatus) {
                        PaymentTimelineCard(payments = order.payments)
                    }
                    FinancialDetailCard(order = order)
                    ShareAndPrintCard(
                        order = order,
                        onSharePdf = {
                            viewModel.prepareInvoicePdfShare(order) { payload ->
                                sharePoPdfIntent(context, payload.uri, payload.caption)
                            }
                        },
                        onShareInvoiceImage = onShareInvoiceImage?.let { cb -> { cb(order) } },
                        onPrintReceipt = { viewModel.printReceipt(order) },
                        onPrintKitchen = { viewModel.printKitchenTicket(order) }
                    )
                }
            }
        }
    }

    if (showPaymentDialog && order != null) {
        RecordPaymentDialog(
            remainingBalance = order.remainingBalance,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { amount, method, notes ->
                viewModel.recordPayment(order.id, amount, method, notes)
                showPaymentDialog = false
            }
        )
    }

    pendingStatusChange?.let { targetStatus ->
        if (order != null) {
            val (title, body) = when (targetStatus) {
                FulfillmentStatus.IN_PROGRESS -> "Mulai Siapkan Pesanan?" to
                    "Status pesanan ${order.orderNumber} akan diubah menjadi Sedang Disiapkan."
                FulfillmentStatus.COMPLETED -> "Tandai Sudah Selesai?" to
                    "Pesanan ini akan masuk ke catatan jualan & untung bersih, dan stok bahan resep akan dikurangi otomatis (jika belum dikurangi)."
                FulfillmentStatus.CANCELLED -> "Batalkan Pesanan Ini?" to
                    "Pesanan akan ditandai Dibatalkan. Jika stok bahan sempat berkurang, stoknya akan dikembalikan otomatis."
                FulfillmentStatus.SCHEDULED -> "Kembalikan ke Dijadwalkan?" to
                    "Status pesanan akan diubah menjadi Dijadwalkan."
            }
            AlertDialog(
                onDismissRequest = { pendingStatusChange = null },
                title = { Text(title) },
                text = { Text(body) },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.updateFulfillmentStatus(order.id, targetStatus)
                            pendingStatusChange = null
                        },
                        colors = if (targetStatus == FulfillmentStatus.CANCELLED) {
                            ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        } else {
                            ButtonDefaults.buttonColors()
                        }
                    ) {
                        Text("Ya, Lanjutkan")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingStatusChange = null }) { Text("Batal") }
                }
            )
        }
    }

    if (showDeleteConfirm && order != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Hapus Pesanan Nanti?") },
            text = {
                Text("Pesanan ${order.orderNumber} atas nama ${order.customerName.ifBlank { "-" }} akan dihapus. Data yang sudah dihapus tidak bisa dikembalikan ya.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deletePreOrder(order.id, onDeleted = onNavigateBack)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ya, Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun ScheduleBannerCard(order: OrderDetail) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (statusBg, statusFg) = when (order.fulfillmentStatus) {
        FulfillmentStatus.SCHEDULED -> MaterialTheme.colorScheme.surfaceVariant to
            MaterialTheme.colorScheme.onSurfaceVariant
        FulfillmentStatus.IN_PROGRESS -> LocalStatusColors.current.infoBg to LocalStatusColors.current.infoText
        FulfillmentStatus.COMPLETED -> LocalStatusColors.current.successBg to LocalStatusColors.current.successText
        FulfillmentStatus.CANCELLED -> LocalStatusColors.current.dangerBg to LocalStatusColors.current.dangerText
    }

    val fulIcon = when (order.fulfillmentStatus) {
        FulfillmentStatus.SCHEDULED -> Icons.Rounded.Schedule
        FulfillmentStatus.IN_PROGRESS -> Icons.Rounded.OutdoorGrill
        FulfillmentStatus.COMPLETED -> Icons.Rounded.CheckCircle
        FulfillmentStatus.CANCELLED -> Icons.Rounded.Cancel
    }

    val dueLabel = order.scheduledDueMillis?.let { countdownTag(it) } ?: "Belum dijadwalkan"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = order.scheduledDueMillis?.let { Formatters.formatFullDate(it) } ?: "-",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    order.scheduledDueMillis?.let { due ->
                        Text(
                            text = "Jam ${Formatters.formatTime(due)} • $dueLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = fulIcon,
                        contentDescription = null,
                        tint = statusFg,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = friendlyFulfillmentLabel(order.fulfillmentStatus),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceStatusBanner(order: OrderDetail) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isPaid = order.paymentStatus == PaymentStatus.PAID || order.remainingBalance <= 0L
    val isUnpaid = order.paymentStatus == PaymentStatus.UNPAID && order.paidAmount <= 0L
    val container = when {
        isPaid -> LocalStatusColors.current.successBg
        isUnpaid -> LocalStatusColors.current.dangerBg
        else -> LocalStatusColors.current.warningBg
    }
    val fg = when {
        isPaid -> LocalStatusColors.current.successText
        isUnpaid -> LocalStatusColors.current.dangerText
        else -> LocalStatusColors.current.warningText
    }
    val progress = if (order.totalCustomerBill > 0L) {
        (order.paidAmount.toFloat() / order.totalCustomerBill.toFloat()).coerceIn(0f, 1f)
    } else 1f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = container
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isPaid) "SUDAH LUNAS" else "SISA YANG HARUS DIBAYAR",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
                Icon(
                    imageVector = if (isPaid) Icons.Rounded.Verified else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = fg
                )
            }
            Text(
                text = if (isPaid) {
                    Formatters.formatRupiah(order.totalCustomerBill)
                } else {
                    Formatters.formatRupiah(order.remainingBalance)
                },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(fg.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(fg)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Sudah bayar: ${Formatters.formatRupiah(order.paidAmount)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = fg.copy(alpha = 0.9f)
                )
                Text(
                    text = "${(progress * 100).roundToInt()}% dari ${Formatters.formatCompactRupiah(order.totalCustomerBill)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = fg.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun PrimaryActionButtons(
    order: OrderDetail,
    isProcessing: Boolean,
    showPaymentAction: Boolean = true,
    onRecordPayment: () -> Unit,
    onRequestStatusChange: (FulfillmentStatus) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showPaymentAction && order.remainingBalance > 0L && order.fulfillmentStatus != FulfillmentStatus.CANCELLED) {
            Button(
                onClick = onRecordPayment,
                enabled = !isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Catat Pembayaran / Pelunasan")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (order.fulfillmentStatus == FulfillmentStatus.SCHEDULED) {
                OutlinedButton(
                    onClick = { onRequestStatusChange(FulfillmentStatus.IN_PROGRESS) },
                    enabled = !isProcessing,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.OutdoorGrill, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Mulai Siapkan", maxLines = 1)
                }
            }
            if (order.fulfillmentStatus == FulfillmentStatus.SCHEDULED ||
                order.fulfillmentStatus == FulfillmentStatus.IN_PROGRESS
            ) {
                Button(
                    onClick = { onRequestStatusChange(FulfillmentStatus.COMPLETED) },
                    enabled = !isProcessing,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    )
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tandai Sudah Selesai", maxLines = 1)
                }
            }
        }

        if (order.fulfillmentStatus != FulfillmentStatus.CANCELLED &&
            order.fulfillmentStatus != FulfillmentStatus.COMPLETED
        ) {
            TextButton(
                onClick = { onRequestStatusChange(FulfillmentStatus.CANCELLED) },
                enabled = !isProcessing,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Rounded.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Batalkan Pesanan")
            }
        }
    }
}

@Composable
private fun CustomerInfoCard(
    order: OrderDetail,
    onChatWhatsApp: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "Info Pemesan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (order.customerPhone.isNotBlank()) {
                    TextButton(onClick = onChatWhatsApp) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chat WA")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(order.customerName.ifBlank { "-" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
            if (order.customerPhone.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(order.customerPhone, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (order.deliveryAddress.isNotBlank()) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(order.deliveryAddress, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun ItemsAndPackagesCard(order: OrderDetail) {
    val totalPortions = order.items.sumOf { it.quantity }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Menu & Paket ($totalPortions porsi)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            order.items.forEachIndexed { idx, item ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${item.quantity}x ${item.menuNameSnapshot}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (item.isPackageSnapshot) {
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
                                text = "@ ${Formatters.formatRupiah(item.unitPrice)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = Formatters.formatRupiah(item.lineSubtotal),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (item.isPackageSnapshot && item.packageContentsSnapshot.isNotBlank()) {
                        val bullets = parsePackageBullets(item.packageContentsSnapshot)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LunchDining,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Isi di Dalam Paket",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            bullets.forEach { bullet ->
                                Text(
                                    text = "• $bullet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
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
                if (idx < order.items.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun OrderNotesCard(notes: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Notes,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text("Catatan Acara", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            Text(notes, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PaymentTimelineCard(payments: List<OrderPaymentRecord>) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val green = LocalStatusColors.current.successText
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    text = "Catatan Pembayaran",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (payments.isEmpty()) {
                Text(
                    text = "Belum ada pembayaran yang dicatat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                payments.sortedBy { it.paidAt }.forEachIndexed { idx, payment ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(green)
                            )
                            if (idx < payments.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(28.dp)
                                        .background(green.copy(alpha = 0.35f))
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = payment.paymentMethod.ifBlank { "Tunai" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = Formatters.formatDateTime(payment.paidAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (payment.notes.isNotBlank()) {
                                Text(
                                    text = payment.notes,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Text(
                            text = Formatters.formatRupiah(payment.amount),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = green
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinancialDetailCard(order: OrderDetail) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.45f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    text = "Ringkasan Biaya",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            PoMoneyRow("Total Harga Menu", Formatters.formatRupiah(order.grossSubtotal))
            if (order.discountAmount > 0L) {
                PoMoneyRow("Potongan Harga", "-${Formatters.formatRupiah(order.discountAmount)}", LocalStatusColors.current.dangerText)
            }
            if (order.deliveryFee > 0L) {
                PoMoneyRow("Ongkos Kirim", Formatters.formatRupiah(order.deliveryFee))
            }
            PoMoneyRow("Total Tagihan", Formatters.formatRupiah(order.totalCustomerBill), bold = true)
            if (order.platformFeeAmount > 0L) {
                PoMoneyRow("Potongan Aplikasi", "-${Formatters.formatRupiah(order.platformFeeAmount)}", LocalStatusColors.current.dangerText)
                PoMoneyRow("Uang Bersih Masuk", Formatters.formatRupiah(order.netPayoutAmount), MaterialTheme.colorScheme.primary)
            }
            if (order.totalEstimatedHpp > 0L) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                PoMoneyRow("Perkiraan Modal Bahan", Formatters.formatRupiah(order.totalEstimatedHpp))
                PoMoneyRow(
                    "Perkiraan Untung",
                    Formatters.formatRupiah(order.estimatedGrossProfit),
                    if (order.estimatedGrossProfit >= 0L) {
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
private fun ShareAndPrintCard(
    order: OrderDetail,
    onSharePdf: () -> Unit,
    onShareInvoiceImage: (() -> Unit)?,
    onPrintReceipt: () -> Unit,
    onPrintKitchen: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Kirim Nota & Cetak",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (onShareInvoiceImage != null) {
                OutlinedButton(
                    onClick = onShareInvoiceImage,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Kirim Gambar Nota (WA)")
                }
            }
            OutlinedButton(
                onClick = onSharePdf,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kirim Nota PDF (WA)")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPrintReceipt,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cetak Struk", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onPrintKitchen,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.OutdoorGrill, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cetak Daftar Masak", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun RecordPaymentDialog(
    remainingBalance: Long,
    onDismiss: () -> Unit,
    onConfirm: (amount: Long, method: String, notes: String) -> Unit
) {
    var amountText by remember { mutableStateOf(remainingBalance.toString()) }
    var method by remember { mutableStateOf(PO_PAYMENT_METHODS.first()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Payments,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Catat Pembayaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sisa yang harus dibayar: ${Formatters.formatRupiah(remainingBalance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah Bayar (Rp)") },
                    leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = false,
                        onClick = { amountText = remainingBalance.toString() },
                        label = { Text("Lunasi Sisa") },
                        shape = RoundedCornerShape(50)
                    )
                    FilterChip(
                        selected = false,
                        onClick = { amountText = (remainingBalance / 2L).coerceAtLeast(0L).toString() },
                        label = { Text("50%") },
                        shape = RoundedCornerShape(50)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text("Cara Bayar", style = MaterialTheme.typography.labelLarge)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PO_PAYMENT_METHODS.forEach { m ->
                        val methodIcon = when (m) {
                            "Transfer Bank" -> Icons.Rounded.AccountBalance
                            "QRIS" -> Icons.Rounded.QrCode2
                            else -> Icons.Rounded.Payments
                        }
                        FilterChip(
                            selected = method == m,
                            onClick = { method = m },
                            leadingIcon = {
                                Icon(
                                    imageVector = methodIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = { Text(m) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Catatan (opsional)") },
                    placeholder = { Text("Mis. Transfer BCA a.n. Budi") },
                    leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            val amount = Formatters.parseRupiahDigits(amountText)
            Button(
                onClick = { onConfirm(amount, method, notes) },
                enabled = amount > 0L
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun PoMoneyRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

private fun parsePackageBullets(raw: String): List<String> {
    return raw
        .split("\n", ",", ";")
        .map { it.trim().removePrefix("-").removePrefix("•").trim() }
        .filter { it.isNotBlank() }
        .ifEmpty { listOf(raw.trim()) }
}

private fun countdownTag(dueMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
    val today = LocalDate.now(zoneId)
    val dueDate = Instant.ofEpochMilli(dueMillis).atZone(zoneId).toLocalDate()
    val diff = ChronoUnit.DAYS.between(today, dueDate)
    return when {
        diff < 0 -> "Lewat ${-diff} hari"
        diff == 0L -> "Hari Ini"
        diff == 1L -> "Besok"
        else -> "$diff hari lagi"
    }
}

private fun openWhatsAppChat(context: Context, phone: String, message: String) {
    val waUrl = Formatters.buildWhatsAppUrl(phone, message)
    if (waUrl != null) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            return
        }
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, "Bagikan via"))
    }.onFailure {
        Toast.makeText(context, "Tidak ada aplikasi untuk membuka pesan.", Toast.LENGTH_SHORT).show()
    }
}

private fun sharePoPdfIntent(context: Context, uri: Uri, caption: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = android.content.ClipData.newRawUri(null, uri)
        if (caption.isNotBlank()) putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, "Kirim Nota PDF"))
    }.onFailure {
        Toast.makeText(context, "Gagal membuka aplikasi berbagi.", Toast.LENGTH_SHORT).show()
    }
}
