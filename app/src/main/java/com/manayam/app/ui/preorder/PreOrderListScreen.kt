@file:OptIn(ExperimentalMaterial3Api::class)

package com.manayam.app.ui.preorder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.OutdoorGrill
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.util.Formatters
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
import com.manayam.app.ui.theme.LocalStatusColors

private enum class ScheduleBucket(val label: String) {
    OVERDUE("Lewat Jadwal"),
    TODAY("Hari Ini"),
    TOMORROW("Besok"),
    UPCOMING("Akan Datang"),
    COMPLETED("Sudah Selesai"),
    CANCELLED("Dibatalkan")
}

@Composable
fun PreOrderListScreen(
    viewModel: PreOrderViewModel,
    onNewPreOrder: () -> Unit,
    onOpenPreOrderDetail: (Long) -> Unit,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.listState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current
    var showProductionSheet by remember { mutableStateOf(false) }

    val groupedOrders = remember(uiState.orders) {
        groupOrdersBySchedule(uiState.orders)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pesanan Nanti (Katering)",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewPreOrder,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Pesanan Nanti") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = PreOrderFilterTab.entries.indexOf(uiState.selectedTab),
                containerColor = MaterialTheme.colorScheme.background
            ) {
                PreOrderFilterTab.entries.forEach { tab ->
                    Tab(
                        selected = uiState.selectedTab == tab,
                        onClick = { viewModel.selectListTab(tab) },
                        text = {
                            val label = if (tab == PreOrderFilterTab.ACTIVE && uiState.activeCount > 0) {
                                "${tab.label} (${uiState.activeCount})"
                            } else {
                                tab.label
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (uiState.selectedTab == tab) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.padding(horizontal = adaptive.horizontalPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::updateListSearch,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Cari nama pemesan, WA, no. nota, menu...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateListSearch("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        if (uiState.trackPaymentStatus) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HourglassTop,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Sisa Belum Lunas (Aktif)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = Formatters.formatCompactRupiah(uiState.activeTotalReceivable),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = { showProductionSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Daftar Masak & Belanja", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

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
                                imageVector = Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                            Text(
                                text = when (uiState.selectedTab) {
                                    PreOrderFilterTab.ACTIVE -> "Belum ada pesanan katering yang berjalan."
                                    PreOrderFilterTab.COMPLETED -> "Belum ada pesanan katering yang sudah selesai."
                                    PreOrderFilterTab.ALL -> "Belum ada pesanan nanti tercatat."
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            bottom = 104.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        groupedOrders.forEach { (bucket, ordersInBucket) ->
                            item(key = "header_${bucket.name}") {
                                ScheduleSectionHeader(
                                    bucket = bucket,
                                    count = ordersInBucket.size
                                )
                            }
                            if (adaptive.isTablet) {
                                val rows = ordersInBucket.chunked(2)
                                items(rows, key = { row -> "row_${row.first().id}" }) { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        row.forEach { order ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                PreOrderCard(
                                                    order = order,
                                                    bucket = bucket,
                                                    showPaymentStatus = uiState.trackPaymentStatus,
                                                    onClick = { onOpenPreOrderDetail(order.id) }
                                                )
                                            }
                                        }
                                        if (row.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(ordersInBucket, key = { it.id }) { order ->
                                    PreOrderCard(
                                        order = order,
                                        bucket = bucket,
                                        showPaymentStatus = uiState.trackPaymentStatus,
                                        onClick = { onOpenPreOrderDetail(order.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProductionSheet) {
        ProductionPlanSheet(
            viewModel = viewModel,
            onDismiss = { showProductionSheet = false }
        )
    }
}

@Composable
private fun ScheduleSectionHeader(
    bucket: ScheduleBucket,
    count: Int
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (bg, fg) = when (bucket) {
        ScheduleBucket.OVERDUE -> LocalStatusColors.current.dangerBg to LocalStatusColors.current.dangerText
        ScheduleBucket.TODAY -> MaterialTheme.colorScheme.primaryContainer to
            MaterialTheme.colorScheme.onPrimaryContainer
        ScheduleBucket.TOMORROW -> MaterialTheme.colorScheme.secondaryContainer to
            MaterialTheme.colorScheme.onSecondaryContainer
        ScheduleBucket.UPCOMING -> LocalStatusColors.current.infoBg to LocalStatusColors.current.infoText
        ScheduleBucket.COMPLETED -> LocalStatusColors.current.successBg to LocalStatusColors.current.successText
        ScheduleBucket.CANCELLED -> MaterialTheme.colorScheme.surfaceVariant to
            MaterialTheme.colorScheme.onSurfaceVariant
    }

    val bucketIcon = when (bucket) {
        ScheduleBucket.OVERDUE -> Icons.Rounded.WarningAmber
        ScheduleBucket.TODAY -> Icons.Rounded.Today
        ScheduleBucket.TOMORROW -> Icons.Rounded.CalendarMonth
        ScheduleBucket.UPCOMING -> Icons.Rounded.EventAvailable
        ScheduleBucket.COMPLETED -> Icons.Rounded.CheckCircle
        ScheduleBucket.CANCELLED -> Icons.Rounded.Cancel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(shape = RoundedCornerShape(8.dp), color = bg) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = bucketIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${bucket.label.uppercase()} • $count",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
        }
    }
}

@Composable
private fun PreOrderCard(
    order: OrderDetail,
    bucket: ScheduleBucket,
    showPaymentStatus: Boolean = true,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = when (bucket) {
        ScheduleBucket.OVERDUE -> LocalStatusColors.current.danger.copy(alpha = 0.6f)
        ScheduleBucket.TODAY -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val (payBg, payFg) = when (order.paymentStatus) {
        PaymentStatus.PAID -> LocalStatusColors.current.successBg to LocalStatusColors.current.successText
        PaymentStatus.DP_PARTIAL -> LocalStatusColors.current.warningBg to LocalStatusColors.current.warningText
        PaymentStatus.UNPAID -> LocalStatusColors.current.dangerBg to LocalStatusColors.current.dangerText
    }

    val (fulBg, fulFg) = when (order.fulfillmentStatus) {
        FulfillmentStatus.SCHEDULED -> MaterialTheme.colorScheme.surfaceVariant to
            MaterialTheme.colorScheme.onSurfaceVariant
        FulfillmentStatus.IN_PROGRESS -> LocalStatusColors.current.infoBg to LocalStatusColors.current.infoText
        FulfillmentStatus.COMPLETED -> LocalStatusColors.current.successBg to LocalStatusColors.current.successText
        FulfillmentStatus.CANCELLED -> LocalStatusColors.current.dangerBg to LocalStatusColors.current.dangerText
    }

    val payIcon = when (order.paymentStatus) {
        PaymentStatus.PAID -> Icons.Rounded.Verified
        PaymentStatus.DP_PARTIAL -> Icons.Rounded.HourglassTop
        PaymentStatus.UNPAID -> Icons.Rounded.WarningAmber
    }
    val payLabel = when (order.paymentStatus) {
        PaymentStatus.PAID -> "SUDAH LUNAS"
        PaymentStatus.DP_PARTIAL -> "BARU DP"
        PaymentStatus.UNPAID -> "BELUM BAYAR"
    }
    val fulIcon = when (order.fulfillmentStatus) {
        FulfillmentStatus.SCHEDULED -> Icons.Rounded.Schedule
        FulfillmentStatus.IN_PROGRESS -> Icons.Rounded.OutdoorGrill
        FulfillmentStatus.COMPLETED -> Icons.Rounded.CheckCircle
        FulfillmentStatus.CANCELLED -> Icons.Rounded.Cancel
    }

    val totalPortions = order.items.sumOf { it.quantity }
    val itemSummary = order.items.firstOrNull()?.let { first ->
        val extra = (order.items.size - 1).takeIf { it > 0 }?.let { " +$it menu" } ?: ""
        "$totalPortions porsi • ${first.menuNameSnapshot}$extra"
    } ?: "$totalPortions porsi"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor)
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
                    Surface(shape = RoundedCornerShape(6.dp), color = fulBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = fulIcon,
                                contentDescription = null,
                                tint = fulFg,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = friendlyFulfillmentLabel(order.fulfillmentStatus),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = fulFg
                            )
                        }
                    }
                    if (showPaymentStatus) {
                        Surface(shape = RoundedCornerShape(6.dp), color = payBg) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = payIcon,
                                    contentDescription = null,
                                    tint = payFg,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = payLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = payFg
                                )
                            }
                        }
                    }
                }
                Text(
                    text = order.orderNumber,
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
                    Text(
                        text = order.customerName.ifBlank { "Tanpa Nama" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = itemSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    order.scheduledDueMillis?.let { due ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Antar / Ambil: ${Formatters.formatDateTime(due)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatRupiah(order.totalCustomerBill),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (showPaymentStatus && order.remainingBalance > 0L && order.fulfillmentStatus != FulfillmentStatus.CANCELLED) {
                        Text(
                            text = "Sisa ${Formatters.formatRupiah(order.remainingBalance)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = payFg
                        )
                    } else if (showPaymentStatus && order.paymentStatus == PaymentStatus.PAID) {
                        Text(
                            text = "SUDAH LUNAS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = LocalStatusColors.current.successText
                        )
                    }
                }
            }
        }
    }
}

private fun groupOrdersBySchedule(
    orders: List<OrderDetail>,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<Pair<ScheduleBucket, List<OrderDetail>>> {
    val today = LocalDate.now(zoneId)
    val tomorrow = today.plusDays(1)
    val buckets = orders.groupBy { order ->
        when (order.fulfillmentStatus) {
            FulfillmentStatus.COMPLETED -> ScheduleBucket.COMPLETED
            FulfillmentStatus.CANCELLED -> ScheduleBucket.CANCELLED
            FulfillmentStatus.SCHEDULED, FulfillmentStatus.IN_PROGRESS -> {
                val due = order.scheduledDueMillis ?: return@groupBy ScheduleBucket.UPCOMING
                val dueDate = Instant.ofEpochMilli(due).atZone(zoneId).toLocalDate()
                when {
                    dueDate.isBefore(today) -> ScheduleBucket.OVERDUE
                    dueDate.isEqual(today) -> ScheduleBucket.TODAY
                    dueDate.isEqual(tomorrow) -> ScheduleBucket.TOMORROW
                    else -> ScheduleBucket.UPCOMING
                }
            }
        }
    }
    return ScheduleBucket.entries.mapNotNull { bucket ->
        val list = buckets[bucket]
        if (list.isNullOrEmpty()) null else bucket to list
    }
}
