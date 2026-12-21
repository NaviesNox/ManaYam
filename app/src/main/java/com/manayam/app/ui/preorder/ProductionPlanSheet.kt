@file:OptIn(ExperimentalMaterial3Api::class)

package com.manayam.app.ui.preorder

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.CateringMenuTotal
import com.manayam.app.core.model.CateringProductionSummary
import com.manayam.app.core.model.RequiredIngredientProjection
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.LossRedContainer
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.ProfitGreenContainer
import com.manayam.app.ui.theme.WarningAmber
import com.manayam.app.ui.theme.WarningAmberContainer
import java.time.Instant
import java.time.ZoneId

@Composable
fun ProductionPlanSheet(
    viewModel: PreOrderViewModel,
    onDismiss: () -> Unit
) {
    val state by viewModel.productionPlanState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showRangePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Daftar Masak & Belanja",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${Formatters.formatDate(state.fromMillis)} – ${Formatters.formatDate(state.toMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Total porsi dan bahan yang perlu disiapkan dari pesanan aktif.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup")
                }
            }

            // Preset chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ProductionRangePreset.entries) { preset ->
                    FilterChip(
                        selected = state.preset == preset,
                        onClick = {
                            if (preset == ProductionRangePreset.CUSTOM) {
                                showRangePicker = true
                            } else {
                                viewModel.selectProductionPreset(preset)
                            }
                        },
                        leadingIcon = if (preset == ProductionRangePreset.CUSTOM) {
                            {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(preset.label) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }

            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val summary = state.summary
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Overview cards
                    ProductionOverviewStrip(summary = summary)

                    if (summary.scheduledOrderCount == 0) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EventAvailable,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = "Belum ada pesanan aktif pada rentang tanggal ini.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // Menu Totals
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.RestaurantMenu,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Yang Perlu Dimasak",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            summary.menuTotals.forEach { item ->
                                ProductionMenuRow(item = item)
                            }
                        }

                        HorizontalDivider()

                        // Ingredients Projection
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        Icons.Rounded.ShoppingBasket,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Kebutuhan Bahan & Kemasan",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (summary.ingredientProjections.isEmpty()) {
                                Text(
                                    text = "Belum ada resep bahan yang terhubung ke menu pesanan ini.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                IngredientHeaderRow()
                                summary.ingredientProjections.forEach { projection ->
                                    IngredientProjectionRow(projection = projection)
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                ShortageTotalCard(
                                    shortageCount = summary.ingredientProjections.count { it.isShortage },
                                    totalCost = summary.totalEstimatedShortageCost
                                )

                                OutlinedButton(
                                    onClick = {
                                        val text = buildShoppingListShareText(summary)
                                        val send = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, text)
                                        }
                                        context.startActivity(
                                            Intent.createChooser(send, "Kirim Daftar Masak & Belanja")
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kirim Daftar Belanja ke WA")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRangePicker) {
        val zone = ZoneId.systemDefault()
        val initialStartUtc = remember(state.fromMillis) {
            Instant.ofEpochMilli(state.fromMillis).atZone(zone).toLocalDate()
                .atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        }
        val initialEndUtc = remember(state.toMillis) {
            Instant.ofEpochMilli(state.toMillis).atZone(zone).toLocalDate()
                .atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        }
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = initialStartUtc,
            initialSelectedEndDateMillis = initialEndUtc
        )
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startUtc = pickerState.selectedStartDateMillis
                        val endUtc = pickerState.selectedEndDateMillis ?: startUtc
                        if (startUtc != null && endUtc != null) {
                            val startDate = Instant.ofEpochMilli(startUtc).atZone(ZoneId.of("UTC")).toLocalDate()
                            val endDate = Instant.ofEpochMilli(endUtc).atZone(ZoneId.of("UTC")).toLocalDate()
                            viewModel.setCustomProductionRange(
                                Formatters.startOfDayMillis(startDate, zone),
                                Formatters.endOfDayMillis(endDate, zone)
                            )
                        }
                        showRangePicker = false
                    },
                    enabled = pickerState.selectedStartDateMillis != null
                ) {
                    Text("Terapkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) {
                    Text("Batal")
                }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                modifier = Modifier.height(440.dp),
                title = {
                    Text(
                        text = "Pilih Rentang Tanggal Pesanan",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            )
        }
    }
}

@Composable
private fun ProductionOverviewStrip(summary: CateringProductionSummary) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shortageCost = summary.totalEstimatedShortageCost
    val costColor = if (shortageCost > 0L) {
        if (isDark) Color(0xFFFFB4AB) else LossRed
    } else {
        if (isDark) Color(0xFF96D5A3) else ProfitGreen
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventAvailable,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        "Pesanan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    "${summary.scheduledOrderCount}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestaurantMenu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        "Total Porsi",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    "${summary.totalPortions}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Surface(
            modifier = Modifier.weight(1.35f),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = costColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        "Belanja Kurang",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    Formatters.formatCompactRupiah(shortageCost),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = costColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProductionMenuRow(item: CateringMenuTotal) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.menuName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (item.isPackage) {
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
                if (item.packageContents.isNotBlank()) {
                    Text(
                        text = item.packageContents,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.addonSummary.isNotBlank()) {
                    Text(
                        text = "Tambahan: ${item.addonSummary}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${item.totalPortions} porsi",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (item.orderCount > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.orderCount} pesanan",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun IngredientHeaderRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "Bahan",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.25f)
        )
        Text(
            "Butuh",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.65f)
        )
        Text(
            "Stok",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(0.65f)
        )
        Text(
            "Status",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1.3f)
        )
    }
}

@Composable
private fun IngredientProjectionRow(projection: RequiredIngredientProjection) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val severeShortage = projection.isShortage && projection.availableQty <= 0.0
    val badgeBg = when {
        severeShortage -> if (isDark) Color(0xFF690005) else LossRedContainer
        projection.isShortage -> if (isDark) Color(0xFF5A3900) else WarningAmberContainer
        else -> if (isDark) Color(0xFF13522A) else ProfitGreenContainer
    }
    val badgeFg = when {
        severeShortage -> if (isDark) Color(0xFFFFB4AB) else LossRed
        projection.isShortage -> if (isDark) Color(0xFFFFDF9E) else WarningAmber
        else -> if (isDark) Color(0xFFB1F1BD) else ProfitGreen
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (projection.isShortage) badgeFg.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.25f)) {
                    Text(
                        text = projection.stockItemName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = projection.unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.formatQuantity(projection.requiredQty),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(0.65f)
                )
                Text(
                    text = Formatters.formatQuantity(projection.availableQty),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (projection.isShortage) badgeFg else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(0.65f)
                )
                Box(modifier = Modifier.weight(1.3f), contentAlignment = Alignment.CenterEnd) {
                    Surface(shape = RoundedCornerShape(6.dp), color = badgeBg) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (projection.isShortage) {
                                    Icons.Rounded.WarningAmber
                                } else {
                                    Icons.Rounded.CheckCircle
                                },
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (projection.isShortage) {
                                    "Kurang ${Formatters.formatQuantity(projection.shortageQty)}"
                                } else {
                                    "Cukup"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (projection.isShortage && projection.estimatedPurchaseCost > 0L) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Perkiraan biaya beli: ${Formatters.formatRupiah(projection.estimatedPurchaseCost)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeFg
                )
            }
        }
    }
}

@Composable
private fun ShortageTotalCard(
    shortageCount: Int,
    totalCost: Long
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val container = if (shortageCount > 0) {
        if (isDark) Color(0xFF4B2E00) else WarningAmberContainer
    } else {
        if (isDark) Color(0xFF13522A) else ProfitGreenContainer
    }
    val fg = if (shortageCount > 0) {
        if (isDark) Color(0xFFFFDF9E) else Color(0xFF4E2D00)
    } else {
        if (isDark) Color(0xFFB1F1BD) else ProfitGreen
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = container
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (shortageCount > 0) {
                    Icons.Rounded.AccountBalanceWallet
                } else {
                    Icons.Rounded.CheckCircle
                },
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (shortageCount > 0) {
                        "Perkiraan Biaya Belanja Kekurangan"
                    } else {
                        "Semua Bahan & Kemasan Cukup"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = fg
                )
                Text(
                    text = if (shortageCount > 0) {
                        "$shortageCount bahan perlu dibeli dari selisih stok saat ini."
                    } else {
                        "Siap dimasak untuk pesanan pada rentang tanggal ini."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = 0.85f)
                )
            }
            if (shortageCount > 0) {
                Text(
                    text = Formatters.formatRupiah(totalCost),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
            }
        }
    }
}

private fun buildShoppingListShareText(summary: CateringProductionSummary): String = buildString {
    appendLine("DAFTAR MASAK & BELANJA - ManaYam")
    appendLine("Tanggal: ${Formatters.formatDate(summary.fromMillis)} - ${Formatters.formatDate(summary.toMillis)}")
    appendLine("Total Pesanan: ${summary.scheduledOrderCount} | Total Porsi: ${summary.totalPortions}")
    appendLine()
    appendLine("YANG PERLU DIMASAK:")
    summary.menuTotals.forEach { m ->
        appendLine("- ${m.totalPortions} porsi ${m.menuName}")
        if (m.packageContents.isNotBlank()) appendLine("  Isi: ${m.packageContents}")
    }
    val shortages = summary.ingredientProjections.filter { it.isShortage }
    appendLine()
    if (shortages.isEmpty()) {
        appendLine("BAHAN & KEMASAN: Semua stok sudah cukup.")
    } else {
        appendLine("DAFTAR BELANJA (KURANG):")
        shortages.forEach { s ->
            val est = if (s.estimatedPurchaseCost > 0L) " (${Formatters.formatRupiah(s.estimatedPurchaseCost)})" else ""
            appendLine("- ${s.stockItemName}: Kurang ${Formatters.formatQuantity(s.shortageQty)} ${s.unit}$est")
        }
        appendLine("Perkiraan Biaya Belanja Kekurangan: ${Formatters.formatRupiah(summary.totalEstimatedShortageCost)}")
    }
}
