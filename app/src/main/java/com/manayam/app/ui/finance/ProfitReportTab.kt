package com.manayam.app.ui.finance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.manayam.app.core.model.ChannelBreakdownItem
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.TopMenuStat
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.LocalAdaptiveLayout

@Composable
fun ProfitReportTab(
    uiState: FinanceUiState,
    onPeriodSelected: (PeriodPreset) -> Unit,
    onCustomRangeSelected: (DateRangeMillis) -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintThermal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveLayout.current
    var showDateRangePicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = adaptive.horizontalPadding,
            vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Period Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(PeriodPreset.entries) { preset ->
                        FilterChip(
                            selected = uiState.reportPeriod == preset,
                            onClick = {
                                if (preset == PeriodPreset.CUSTOM) {
                                    showDateRangePicker = true
                                } else {
                                    onPeriodSelected(preset)
                                }
                            },
                            label = {
                                Text(
                                    if (preset == PeriodPreset.CUSTOM && uiState.reportPeriod == PeriodPreset.CUSTOM) {
                                        uiState.reportActiveRange.formattedLabel()
                                    } else {
                                        preset.label
                                    }
                                )
                            },
                            leadingIcon = if (preset == PeriodPreset.CUSTOM) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }
                Text(
                    text = "Periode aktif: ${uiState.reportActiveRange.formattedLabel()} (hanya pesanan Selesai dihitung ke laba)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (uiState.isReportLoading && uiState.reportSummary == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else {
            val report = uiState.reportSummary ?: FinancialReportSummary(
                startMillis = uiState.reportActiveRange.startMillis,
                endMillis = uiState.reportActiveRange.endMillis
            )

            // Action Buttons (CSV, PDF, Thermal)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        enabled = !uiState.isExporting,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("CSV", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    FilledTonalButton(
                        onClick = onExportPdf,
                        enabled = !uiState.isExporting,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Export PDF", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onPrintThermal,
                        enabled = !uiState.isPrinting,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            if (uiState.isPrinting) "Mencetak..." else "Thermal",
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (adaptive.isTablet) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ProfitWaterfallCard(report = report)
                            ActivePreOrderCashCard(report = report)
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ChannelPerformanceCard(items = report.channelBreakdown)
                            TopMenusCard(topMenus = report.topMenus)
                            ExpenseBreakdownCard(byCategory = report.expensesByCategory, total = report.totalExpenses)
                        }
                    }
                }
            } else {
                item { ProfitWaterfallCard(report = report) }
                item { ActivePreOrderCashCard(report = report) }
                item { ChannelPerformanceCard(items = report.channelBreakdown) }
                item { TopMenusCard(topMenus = report.topMenus) }
                if (report.expensesByCategory.isNotEmpty()) {
                    item {
                        ExpenseBreakdownCard(
                            byCategory = report.expensesByCategory,
                            total = report.totalExpenses
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showDateRangePicker) {
        IndonesianDateRangePickerDialog(
            initialRange = uiState.reportActiveRange,
            onRangeSelected = { range ->
                showDateRangePicker = false
                onCustomRangeSelected(range)
            },
            onDismiss = { showDateRangePicker = false }
        )
    }
}

@Composable
private fun ProfitWaterfallCard(report: FinancialReportSummary) {
    val semantic = rememberFinanceSemanticColors()
    val isProfit = report.netProfit >= 0L
    val profitMarginPct = if (report.netRevenue > 0L) {
        (report.netProfit * 100.0) / report.netRevenue
    } else 0.0

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Laporan Laba Rugi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${report.completedOrderCount} pesanan selesai • ${report.cancelledOrderCount} batal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = if (isProfit) semantic.profitBg else semantic.lossBg,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Margin ${String.format(Formatters.INDONESIAN_LOCALE, "%.1f%%", profitMarginPct)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isProfit) semantic.profitFg else semantic.lossFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            WaterfallRow(label = "Omzet Kotor", amount = report.grossSales, isEmphasized = true)
            WaterfallRow(label = "Diskon", amount = -report.totalDiscounts, amountColor = semantic.lossFg)
            WaterfallRow(label = "Ongkir", amount = report.totalDeliveryFees, amountColor = semantic.infoFg, showPlusSign = true)
            WaterfallRow(label = "Potongan Komisi Ojol", amount = -report.totalPlatformFees, amountColor = semantic.lossFg)

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    WaterfallRow(
                        label = "Pendapatan Bersih Cair",
                        amount = report.netRevenue,
                        isEmphasized = true,
                        amountColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            WaterfallRow(label = "HPP (Modal Terjual)", amount = -report.totalEstimatedHpp, amountColor = semantic.lossFg)
            WaterfallRow(label = "Laba Kotor", amount = report.grossProfit, isEmphasized = true)
            WaterfallRow(label = "Pengeluaran Operasional", amount = -report.totalExpenses, amountColor = semantic.lossFg)

            // Final Net Profit Highlight
            Surface(
                color = if (isProfit) semantic.profitBg else semantic.lossBg,
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Laba Bersih",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isProfit) semantic.profitFg else semantic.lossFg
                    )
                    Text(
                        text = Formatters.formatRupiah(report.netProfit),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isProfit) semantic.profitFg else semantic.lossFg
                    )
                }
            }
        }
    }
}

@Composable
private fun WaterfallRow(
    label: String,
    amount: Long,
    isEmphasized: Boolean = false,
    amountColor: Color = MaterialTheme.colorScheme.onSurface,
    showPlusSign: Boolean = false
) {
    val formatted = when {
        showPlusSign && amount > 0L -> "+${Formatters.formatRupiah(amount)}"
        amount < 0L -> "-${Formatters.formatRupiah(-amount)}"
        else -> Formatters.formatRupiah(amount)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isEmphasized) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (isEmphasized) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isEmphasized) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = formatted,
            style = if (isEmphasized) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isEmphasized) FontWeight.Bold else FontWeight.Medium,
            color = amountColor
        )
    }
}

@Composable
private fun ActivePreOrderCashCard(report: FinancialReportSummary) {
    val semantic = rememberFinanceSemanticColors()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = semantic.infoBg.copy(alpha = 0.55f)),
        border = BorderStroke(1.dp, semantic.infoFg.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = semantic.infoFg,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Kas Masuk DP & Piutang PO Aktif",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = semantic.infoFg
                    )
                    Text(
                        text = "Dipisahkan dari Laba Bersih sampai pesanan ditandai Selesai",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniMetricTile(
                    label = "PO Aktif",
                    value = "${report.activePreOrderCount} PO",
                    subValue = Formatters.formatCompactRupiah(report.activePreOrderTotalValue),
                    modifier = Modifier.weight(1f)
                )
                MiniMetricTile(
                    label = "DP Diterima",
                    value = Formatters.formatCompactRupiah(report.activePreOrderDpReceived),
                    subValue = "Kas masuk",
                    valueColor = semantic.profitFg,
                    modifier = Modifier.weight(1f)
                )
                MiniMetricTile(
                    label = "Sisa Piutang",
                    value = Formatters.formatCompactRupiah(report.activePreOrderRemainingReceivable),
                    subValue = "Belum lunas",
                    valueColor = semantic.warningFg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    subValue: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChannelPerformanceCard(items: List<ChannelBreakdownItem>) {
    val maxNet = remember(items) { items.maxOfOrNull { it.netRevenue }?.coerceAtLeast(1L) ?: 1L }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Performa per Kanal",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (items.isEmpty()) {
                Text(
                    text = "Belum ada penjualan selesai pada periode ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.sortedByDescending { it.netRevenue }.forEach { ch ->
                    val barColor = ChannelColors.forChannel(ch.channelCode, ch.colorHex)
                    val fraction = (ch.netRevenue.toFloat() / maxNet.toFloat()).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                                Text(
                                    text = ch.channelName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "(${ch.completedOrderCount} order)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${Formatters.formatRupiah(ch.netRevenue)} • ${String.format(Formatters.INDONESIAN_LOCALE, "%.0f%%", ch.shareOfNetPct)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Custom Compose Canvas Horizontal Bar Chart
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                        ) {
                            val radius = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = trackColor,
                                size = size,
                                cornerRadius = radius
                            )
                            if (fraction > 0f) {
                                drawRoundRect(
                                    color = barColor,
                                    size = Size(width = size.width * fraction, height = size.height),
                                    cornerRadius = radius
                                )
                            }
                        }

                        if (ch.platformFeeTotal > 0L) {
                            Text(
                                text = "Omzet ${Formatters.formatCompactRupiah(ch.grossRevenue)} • Potongan komisi ${Formatters.formatCompactRupiah(ch.platformFeeTotal)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopMenusCard(topMenus: List<TopMenuStat>) {
    val semantic = rememberFinanceSemanticColors()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Menu Terlaris",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (topMenus.isEmpty()) {
                Text(
                    text = "Belum ada data menu terjual pada periode ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                topMenus.take(8).forEachIndexed { index, stat ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (index < 3) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (index < 3) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stat.menuName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stat.quantitySold} porsi terjual",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.formatRupiah(stat.grossSalesAmount),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Est. untung ${Formatters.formatCompactRupiah(stat.estimatedGrossProfit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (stat.estimatedGrossProfit >= 0L) semantic.profitFg else semantic.lossFg
                            )
                        }
                    }
                    if (index < topMenus.take(8).lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseBreakdownCard(
    byCategory: Map<ExpenseCategory, Long>,
    total: Long
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val barColor = MaterialTheme.colorScheme.secondary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Pengeluaran per Kategori",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            byCategory.entries.sortedByDescending { it.value }.forEach { (category, amount) ->
                val pct = if (total > 0L) (amount.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${Formatters.formatRupiah(amount)} (${(pct * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                    ) {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
                        if (pct > 0f) {
                            drawRoundRect(
                                color = barColor,
                                size = Size(width = size.width * pct, height = size.height),
                                cornerRadius = radius
                            )
                        }
                    }
                }
            }
        }
    }
}
