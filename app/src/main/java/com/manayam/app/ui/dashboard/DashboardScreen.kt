package com.manayam.app.ui.dashboard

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.ChannelBreakdownItem
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.FulfillmentStatus
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.PaymentStatus
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.LossRedContainer
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.ProfitGreenContainer
import com.manayam.app.ui.theme.WarningAmber
import com.manayam.app.ui.theme.WarningAmberContainer
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onOpenQuickRecap: () -> Unit,
    onOpenNewPreOrder: () -> Unit,
    onOpenPreOrders: () -> Unit,
    onOpenPreOrderDetail: (Long) -> Unit,
    onOpenInventory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = adaptive.horizontalPadding,
                end = adaptive.horizontalPadding,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "header") {
                DashboardHeader(
                    greeting = uiState.dateWindow.greeting,
                    storeName = uiState.storeProfile.storeName.ifBlank { "ManaYam" },
                    dateText = uiState.dateWindow.formattedDate,
                    tagline = uiState.storeProfile.tagline,
                    onOpenSettings = onOpenSettings
                )
            }

            if (adaptive.isTablet) {
                item(key = "tablet_grid") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            TodayHeroKpiCard(report = uiState.todayReport)
                            if (uiState.lowStockCount > 0) {
                                LowStockAlertBanner(
                                    lowStockItems = uiState.lowStockItems,
                                    onClick = onOpenInventory
                                )
                            }
                            ChannelBreakdownCard(channels = uiState.todayReport.channelBreakdown)
                        }
                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            QuickActionsRow(
                                onOpenQuickRecap = onOpenQuickRecap,
                                onOpenNewPreOrder = onOpenNewPreOrder
                            )
                            PreOrderReceivableCard(
                                report = uiState.todayReport,
                                onClick = onOpenPreOrders
                            )
                            UpcomingPreOrdersSection(
                                todayPreOrders = uiState.todayPreOrders,
                                tomorrowPreOrders = uiState.tomorrowPreOrders,
                                onOpenPreOrderDetail = onOpenPreOrderDetail,
                                onOpenPreOrders = onOpenPreOrders
                            )
                        }
                    }
                }
            } else {
                item(key = "hero_kpi") {
                    TodayHeroKpiCard(report = uiState.todayReport)
                }

                item(key = "quick_actions") {
                    QuickActionsRow(
                        onOpenQuickRecap = onOpenQuickRecap,
                        onOpenNewPreOrder = onOpenNewPreOrder
                    )
                }

                if (uiState.lowStockCount > 0) {
                    item(key = "low_stock") {
                        LowStockAlertBanner(
                            lowStockItems = uiState.lowStockItems,
                            onClick = onOpenInventory
                        )
                    }
                }

                item(key = "po_receivable") {
                    PreOrderReceivableCard(
                        report = uiState.todayReport,
                        onClick = onOpenPreOrders
                    )
                }

                item(key = "channel_breakdown") {
                    ChannelBreakdownCard(channels = uiState.todayReport.channelBreakdown)
                }

                item(key = "upcoming_po") {
                    UpcomingPreOrdersSection(
                        todayPreOrders = uiState.todayPreOrders,
                        tomorrowPreOrders = uiState.tomorrowPreOrders,
                        onOpenPreOrderDetail = onOpenPreOrderDetail,
                        onOpenPreOrders = onOpenPreOrders
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    greeting: String,
    storeName: String,
    dateText: String,
    tagline: String,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$greeting,",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = storeName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (tagline.isNotBlank()) "$dateText • $tagline" else dateText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Pengaturan",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TodayHeroKpiCard(report: FinancialReportSummary) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val gradientColors = if (isDark) {
        listOf(Color(0xFF7B2804), Color(0xFF4F1A04))
    } else {
        listOf(Color(0xFFC84B11), Color(0xFF9F3507))
    }
    val onHero = Color(0xFFFFF8F4)
    val onHeroMuted = Color(0xFFFFDFCE)
    val pillBg = Color.White.copy(alpha = 0.16f)

    val netProfitPositive = report.netProfit >= 0L
    val profitBadgeBg = if (netProfitPositive) {
        Color(0xFF1E7E3E).copy(alpha = if (isDark) 0.55f else 0.35f)
    } else {
        Color(0xFFBA1A1A).copy(alpha = 0.45f)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Pendapatan Bersih Cair",
                    style = MaterialTheme.typography.titleSmall,
                    color = onHeroMuted
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = pillBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = onHero,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${report.completedOrderCount} Pesanan",
                            style = MaterialTheme.typography.labelSmall,
                            color = onHero
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = Formatters.formatRupiah(report.netRevenue),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (report.totalPlatformFees > 0L) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Sudah dipotong komisi platform ${Formatters.formatRupiah(report.totalPlatformFees)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = onHeroMuted.copy(alpha = 0.9f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = onHero.copy(alpha = 0.18f))
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HeroMetricCell(
                    modifier = Modifier.weight(1f),
                    label = "Omzet Kotor",
                    value = Formatters.formatCompactRupiah(report.grossSales),
                    textColor = onHero,
                    labelColor = onHeroMuted,
                    background = pillBg
                )
                HeroMetricCell(
                    modifier = Modifier.weight(1f),
                    label = "Pengeluaran",
                    value = Formatters.formatCompactRupiah(report.totalExpenses),
                    textColor = onHero,
                    labelColor = onHeroMuted,
                    background = pillBg
                )
                HeroMetricCell(
                    modifier = Modifier.weight(1f),
                    label = "Laba Bersih",
                    value = Formatters.formatCompactRupiah(report.netProfit),
                    textColor = onHero,
                    labelColor = onHeroMuted,
                    background = profitBadgeBg
                )
            }
        }
    }
}

@Composable
private fun HeroMetricCell(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    textColor: Color,
    labelColor: Color,
    background: Color
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionsRow(
    onOpenQuickRecap: () -> Unit,
    onOpenNewPreOrder: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onOpenQuickRecap,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PointOfSale,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "+ Rekap Penjualan",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        FilledTonalButton(
            onClick = onOpenNewPreOrder,
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            contentPadding = PaddingValues(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "PO Catering",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LowStockAlertBanner(
    lowStockItems: List<StockItem>,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (isDark) Color(0xFF4B2E00) else WarningAmberContainer
    val content = if (isDark) Color(0xFFFFDF9E) else Color(0xFF4E2D00)
    val accent = if (isDark) Color(0xFFF9BD48) else WarningAmber

    val previewNames = lowStockItems.take(3).joinToString(", ") { it.name }
    val remaining = (lowStockItems.size - 3).coerceAtLeast(0)
    val suffix = if (remaining > 0) " +$remaining lainnya" else ""

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        color = container,
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${lowStockItems.size} Bahan Baku Menipis",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = content
                )
                Text(
                    text = "$previewNames$suffix",
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.Inventory2,
                contentDescription = "Buka Stok",
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PreOrderReceivableCard(
    report: FinancialReportSummary,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accent = if (isDark) Color(0xFFF9BD48) else Color(0xFF8C5E00)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.48f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.EventNote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "DP & Piutang PO Aktif",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${report.activePreOrderCount} PO",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Text(
                text = "Terpisah dari omzet hari ini hingga pesanan ditandai selesai.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DP Diterima",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatRupiah(report.activePreOrderDpReceived),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFF96D5A3) else ProfitGreen
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sisa Piutang",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatRupiah(report.activePreOrderRemainingReceivable),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            if (report.activePreOrderTotalValue > 0L) {
                val paidFraction = (
                    report.activePreOrderDpReceived.toFloat() /
                        report.activePreOrderTotalValue.toFloat()
                    ).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(paidFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.tertiary)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Nilai PO: ${Formatters.formatRupiah(report.activePreOrderTotalValue)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${(paidFraction * 100).roundToInt()}% masuk",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelBreakdownCard(channels: List<ChannelBreakdownItem>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Ringkasan Kanal Hari Ini",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (channels.isEmpty() || channels.all { it.completedOrderCount == 0 }) {
                Text(
                    text = "Belum ada penjualan tercatat hari ini. Ketuk \"+ Rekap Penjualan\" untuk mulai mencatat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val activeChannels = channels.filter { it.completedOrderCount > 0 }
                    .sortedByDescending { it.netRevenue }
                val maxNet = activeChannels.maxOfOrNull { it.netRevenue }?.coerceAtLeast(1L) ?: 1L

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeChannels.forEach { item ->
                        val brandColor = ChannelColors.forChannel(item.channelCode, item.colorHex)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = brandColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(brandColor)
                                )
                                Text(
                                    text = "${item.channelName} • ${item.completedOrderCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    activeChannels.forEach { item ->
                        val brandColor = ChannelColors.forChannel(item.channelCode, item.colorHex)
                        val barFraction = (item.netRevenue.toFloat() / maxNet.toFloat()).coerceIn(0.04f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.channelName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.shareOfNetPct.roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = Formatters.formatRupiah(item.netRevenue),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(barFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(50))
                                        .background(brandColor)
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
private fun UpcomingPreOrdersSection(
    todayPreOrders: List<OrderDetail>,
    tomorrowPreOrders: List<OrderDetail>,
    onOpenPreOrderDetail: (Long) -> Unit,
    onOpenPreOrders: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Jadwal PO Hari Ini & Besok",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            TextButton(onClick = onOpenPreOrders) {
                Text("Semua")
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (todayPreOrders.isEmpty() && tomorrowPreOrders.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                )
            ) {
                Text(
                    text = "Tidak ada jadwal pengiriman PO Catering untuk hari ini dan besok.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            todayPreOrders.forEach { order ->
                UpcomingPreOrderItemCard(
                    order = order,
                    dayBadge = "HARI INI",
                    isToday = true,
                    onClick = { onOpenPreOrderDetail(order.id) }
                )
            }
            tomorrowPreOrders.forEach { order ->
                UpcomingPreOrderItemCard(
                    order = order,
                    dayBadge = "BESOK",
                    isToday = false,
                    onClick = { onOpenPreOrderDetail(order.id) }
                )
            }
        }
    }
}

@Composable
private fun UpcomingPreOrderItemCard(
    order: OrderDetail,
    dayBadge: String,
    isToday: Boolean,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val dayBg = if (isToday) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val dayFg = if (isToday) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val (payBg, payFg, payText) = when (order.paymentStatus) {
        PaymentStatus.PAID -> Triple(
            if (isDark) Color(0xFF13522A) else ProfitGreenContainer,
            if (isDark) Color(0xFFB1F1BD) else ProfitGreen,
            "LUNAS"
        )
        PaymentStatus.DP_PARTIAL -> Triple(
            if (isDark) Color(0xFF5A3900) else WarningAmberContainer,
            if (isDark) Color(0xFFFFDF9E) else WarningAmber,
            "DP"
        )
        PaymentStatus.UNPAID -> Triple(
            if (isDark) Color(0xFF690005) else LossRedContainer,
            if (isDark) Color(0xFFFFB4AB) else LossRed,
            "BELUM BAYAR"
        )
    }
    val totalPortions = order.items.sumOf { it.quantity }
    val dueTimeText = order.scheduledDueMillis?.let { Formatters.formatTime(it) } ?: "--:--"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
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
                    Surface(shape = RoundedCornerShape(6.dp), color = dayBg) {
                        Text(
                            text = "$dayBadge • $dueTimeText",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = dayFg
                        )
                    }
                    if (order.fulfillmentStatus == FulfillmentStatus.IN_PROGRESS) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Text(
                                text = "DIPROSES",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
                Surface(shape = RoundedCornerShape(6.dp), color = payBg) {
                    Text(
                        text = payText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = payFg
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.customerName.ifBlank { order.orderNumber },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val summary = order.items.firstOrNull()?.let { first ->
                        val extra = (order.items.size - 1).takeIf { it > 0 }?.let { " +$it menu" } ?: ""
                        "$totalPortions porsi • ${first.menuNameSnapshot}$extra"
                    } ?: "$totalPortions porsi"
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatRupiah(order.totalCustomerBill),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (order.remainingBalance > 0L) {
                        Text(
                            text = "Sisa ${Formatters.formatCompactRupiah(order.remainingBalance)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = payFg
                        )
                    }
                }
            }
        }
    }
}
