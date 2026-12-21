package com.manayam.app.ui.finance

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.IndeterminateCheckBox
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.model.StockMovement
import com.manayam.app.core.model.StockMovementType
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import kotlin.math.roundToLong

private enum class QuickStockDialogMode {
    RESTOCK_IN,
    USE_OUT,
    OPNAME_ACTUAL
}

@Composable
fun InventoryTab(
    uiState: FinanceUiState,
    onToggleLowStockOnly: (Boolean) -> Unit,
    onSearchChanged: (String) -> Unit,
    onSaveStockItem: (StockItem) -> Unit,
    onDeleteStockItem: (Long) -> Unit,
    onRecordMovement: (StockItem, StockMovementType, Double, Long?, String) -> Unit,
    onAdjustToActual: (StockItem, Double, String) -> Unit,
    onFilterMovements: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveLayout.current
    val semantic = rememberFinanceSemanticColors()

    var showItemEditor by remember { mutableStateOf(false) }
    var editingStockItem by remember { mutableStateOf<StockItem?>(null) }
    var quickActionTarget by remember { mutableStateOf<Pair<StockItem, QuickStockDialogMode>?>(null) }
    var showMovementsSheet by remember { mutableStateOf(false) }
    var movementsHeaderTitle by remember { mutableStateOf("Catatan Keluar-Masuk") }

    val totalStockValue = remember(uiState.stockItems) {
        uiState.stockItems.filter { it.isActive }.sumOf { (it.currentQty * it.costPerUnit).roundToLong() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = adaptive.horizontalPadding,
                end = adaptive.horizontalPadding,
                top = 12.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (uiState.lowStockCount > 0) semantic.warningBg
                        else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.lowStockCount > 0) semantic.warningFg.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.lowStockCount > 0) Icons.Rounded.WarningAmber else Icons.Rounded.Inventory2,
                                    contentDescription = null,
                                    tint = if (uiState.lowStockCount > 0) semantic.warningFg else MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Stok Bahan & Kemasan",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.lowStockCount > 0) semantic.warningFg else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = if (uiState.lowStockCount > 0) {
                                    "${uiState.lowStockCount} Stok Hampir Habis • nilai ~${Formatters.formatRupiah(totalStockValue)}"
                                } else {
                                    "Semua Aman • nilai stok ~${Formatters.formatRupiah(totalStockValue)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.lowStockCount > 0) semantic.warningFg.copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                onFilterMovements(null)
                                movementsHeaderTitle = "Catatan Keluar-Masuk"
                                showMovementsSheet = true
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Catatan", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Search + Low Stock Filter
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.stockSearchQuery,
                        onValueChange = onSearchChanged,
                        placeholder = { Text("Cari nama bahan atau kemasan...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.stockSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChanged("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Hapus")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !uiState.lowStockOnly,
                            onClick = { onToggleLowStockOnly(false) },
                            label = { Text("Semua (${uiState.stockItems.size})") }
                        )
                        FilterChip(
                            selected = uiState.lowStockOnly,
                            onClick = { onToggleLowStockOnly(!uiState.lowStockOnly) },
                            label = { Text("Stok Hampir Habis (${uiState.lowStockCount})") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    }
                }
            }

            when {
                uiState.isStockLoading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                uiState.filteredStockItems.isEmpty() -> {
                    item {
                        EmptyStockState(
                            filtered = uiState.lowStockOnly || uiState.stockSearchQuery.isNotBlank(),
                            onAddClick = {
                                editingStockItem = null
                                showItemEditor = true
                            }
                        )
                    }
                }

                else -> {
                    items(uiState.filteredStockItems, key = { it.id }) { item ->
                        StockItemCard(
                            item = item,
                            onEdit = {
                                editingStockItem = item
                                showItemEditor = true
                            },
                            onRestock = { quickActionTarget = item to QuickStockDialogMode.RESTOCK_IN },
                            onUse = { quickActionTarget = item to QuickStockDialogMode.USE_OUT },
                            onOpname = { quickActionTarget = item to QuickStockDialogMode.OPNAME_ACTUAL },
                            onHistory = {
                                onFilterMovements(item.id)
                                movementsHeaderTitle = "Keluar-Masuk: ${item.name}"
                                showMovementsSheet = true
                            }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingStockItem = null
                showItemEditor = true
            },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Tambah Bahan") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showItemEditor) {
        StockItemEditorDialog(
            initial = editingStockItem,
            onSave = { item ->
                showItemEditor = false
                editingStockItem = null
                onSaveStockItem(item)
            },
            onDelete = editingStockItem?.let { target ->
                {
                    showItemEditor = false
                    editingStockItem = null
                    onDeleteStockItem(target.id)
                }
            },
            onDismiss = {
                showItemEditor = false
                editingStockItem = null
            }
        )
    }

    quickActionTarget?.let { (item, mode) ->
        QuickStockMovementDialog(
            item = item,
            mode = mode,
            onConfirm = { qty, unitCost, notes ->
                when (mode) {
                    QuickStockDialogMode.RESTOCK_IN -> onRecordMovement(
                        item,
                        StockMovementType.IN_PURCHASE,
                        qty,
                        unitCost,
                        notes
                    )

                    QuickStockDialogMode.USE_OUT -> onRecordMovement(
                        item,
                        StockMovementType.OUT_SALE,
                        qty,
                        null,
                        notes
                    )

                    QuickStockDialogMode.OPNAME_ACTUAL -> onAdjustToActual(item, qty, notes)
                }
                quickActionTarget = null
            },
            onDismiss = { quickActionTarget = null }
        )
    }

    if (showMovementsSheet) {
        StockMovementsBottomSheet(
            title = movementsHeaderTitle,
            movements = uiState.stockMovements,
            onDismiss = { showMovementsSheet = false }
        )
    }
}

@Composable
private fun StockItemCard(
    item: StockItem,
    onEdit: () -> Unit,
    onRestock: () -> Unit,
    onUse: () -> Unit,
    onOpname: () -> Unit,
    onHistory: () -> Unit
) {
    val semantic = rememberFinanceSemanticColors()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (item.isActive) 1f else 0.7f)
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (item.isLowStock) 1.5.dp else 1.dp,
            color = if (item.isLowStock) semantic.warningFg.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.isLowStock) {
                            Surface(
                                color = semantic.warningBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = semantic.warningFg,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Stok Hampir Habis",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.warningFg,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        } else if (item.isActive) {
                            Surface(
                                color = semantic.profitBg,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = semantic.profitFg,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Aman",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.profitFg,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (!item.isActive) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VisibilityOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Nonaktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Diingatkan jika ≤ ${Formatters.formatQuantity(item.minThresholdQty)} ${item.unit} • Harga ~${Formatters.formatRupiah(item.costPerUnit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${Formatters.formatQuantity(item.currentQty)} ${item.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (item.isLowStock) semantic.warningFg else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onRestock,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.weight(0.92f)
                ) {
                    Icon(Icons.Rounded.AddBox, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Tambah", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onUse,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.weight(0.84f)
                ) {
                    Icon(Icons.Rounded.IndeterminateCheckBox, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Pakai", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onOpname,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.24f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Hitung Ulang", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                IconButton(
                    onClick = onHistory,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapVert,
                        contentDescription = "Catatan keluar-masuk ${item.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStockState(filtered: Boolean, onAddClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = if (filtered) "Bahan tidak ditemukan" else "Belum ada stok bahan",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (filtered) "Coba ubah kata kunci pencarian atau tekan tombol Semua di atas."
            else "Stok boleh diisi sesuai kebutuhan. Tambahkan bahan masak atau kemasan agar diingatkan saat hampir habis.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!filtered) {
            OutlinedButton(onClick = onAddClick) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tambah Bahan Pertama")
            }
        }
    }
}

@Composable
private fun StockItemEditorDialog(
    initial: StockItem?,
    onSave: (StockItem) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val rupiahTransformation = remember { FinanceRupiahVisualTransformation() }
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var unit by remember(initial) { mutableStateOf(initial?.unit ?: "pcs") }
    var currentQtyText by remember(initial) {
        mutableStateOf(initial?.let { formatPlainNumber(it.currentQty) } ?: "0")
    }
    var minThresholdText by remember(initial) {
        mutableStateOf(initial?.let { formatPlainNumber(it.minThresholdQty) } ?: "5")
    }
    var unitCostDigits by remember(initial) {
        mutableStateOf(if ((initial?.costPerUnit ?: 0L) > 0L) initial!!.costPerUnit.toString() else "")
    }
    var isActive by remember(initial) { mutableStateOf(initial?.isActive ?: true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val quickUnits = listOf("kg", "gram", "pcs", "box", "botol", "liter", "ikat")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(if (initial == null) "Tambah Bahan / Kemasan" else "Ubah Bahan / Kemasan")
                }
                if (onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Bahan / Kemasan *") },
                    placeholder = { Text("Contoh: Box Nasi Katering") },
                    leadingIcon = { Icon(Icons.Rounded.Inventory2, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Satuan Hitung *") },
                    placeholder = { Text("kg / pcs / box / liter") },
                    leadingIcon = { Icon(Icons.Rounded.Straighten, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickUnits.take(4).forEach { suggestion ->
                        FilterChip(
                            selected = unit.equals(suggestion, ignoreCase = true),
                            onClick = { unit = suggestion },
                            label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentQtyText,
                        onValueChange = { raw -> currentQtyText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text("Jumlah Sekarang") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minThresholdText,
                        onValueChange = { raw -> minThresholdText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                        label = { Text("Ingatkan Jika ≤") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = unitCostDigits,
                    onValueChange = { unitCostDigits = it.filter(Char::isDigit).take(12) },
                    label = { Text("Harga Beli / ${unit.ifBlank { "satuan" }}") },
                    leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                    prefix = { Text("Rp ") },
                    visualTransformation = rupiahTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pantau stok bahan ini", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        StockItem(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            unit = unit.trim().ifBlank { "pcs" },
                            currentQty = (parseFinanceDecimal(currentQtyText) ?: 0.0).coerceAtLeast(0.0),
                            minThresholdQty = (parseFinanceDecimal(minThresholdText) ?: 0.0).coerceAtLeast(0.0),
                            costPerUnit = Formatters.parseRupiahDigits(unitCostDigits),
                            isActive = isActive
                        )
                    )
                },
                enabled = name.trim().isNotEmpty() && unit.trim().isNotEmpty()
            ) { Text("Simpan") }
        }
    )

    if (showDeleteConfirm && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Hapus Bahan?") },
            text = { Text("Bahan \"${initial?.name.orEmpty()}\" dan catatan keluar-masuknya akan dihapus.") },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
            }
        )
    }
}

@Composable
private fun QuickStockMovementDialog(
    item: StockItem,
    mode: QuickStockDialogMode,
    onConfirm: (qty: Double, unitCost: Long?, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val rupiahTransformation = remember { FinanceRupiahVisualTransformation() }
    var qtyText by remember(item, mode) {
        mutableStateOf(
            if (mode == QuickStockDialogMode.OPNAME_ACTUAL) formatPlainNumber(item.currentQty) else ""
        )
    }
    var unitCostDigits by remember(item) {
        mutableStateOf(if (item.costPerUnit > 0L) item.costPerUnit.toString() else "")
    }
    var notes by remember { mutableStateOf("") }
    val parsedQty = parseFinanceDecimal(qtyText)

    val title = when (mode) {
        QuickStockDialogMode.RESTOCK_IN -> "Tambah Stok: ${item.name}"
        QuickStockDialogMode.USE_OUT -> "Pakai Stok: ${item.name}"
        QuickStockDialogMode.OPNAME_ACTUAL -> "Hitung Ulang: ${item.name}"
    }
    val modeIcon = when (mode) {
        QuickStockDialogMode.RESTOCK_IN -> Icons.Rounded.AddBox
        QuickStockDialogMode.USE_OUT -> Icons.Rounded.IndeterminateCheckBox
        QuickStockDialogMode.OPNAME_ACTUAL -> Icons.AutoMirrored.Rounded.FactCheck
    }
    val qtyLabel = when (mode) {
        QuickStockDialogMode.RESTOCK_IN -> "Jumlah Masuk (${item.unit})"
        QuickStockDialogMode.USE_OUT -> "Jumlah Dipakai (${item.unit})"
        QuickStockDialogMode.OPNAME_ACTUAL -> "Jumlah Nyata di Dapur (${item.unit})"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = modeIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (mode == QuickStockDialogMode.OPNAME_ACTUAL) {
                    Text(
                        text = "Samakan angka dengan barang nyata di dapur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Stok tercatat saat ini: ${Formatters.formatQuantity(item.currentQty)} ${item.unit}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { raw -> qtyText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text(qtyLabel) },
                    placeholder = { Text("Contoh: 5 atau 2,5") },
                    leadingIcon = { Icon(modeIcon, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mode == QuickStockDialogMode.RESTOCK_IN) {
                    OutlinedTextField(
                        value = unitCostDigits,
                        onValueChange = { unitCostDigits = it.filter(Char::isDigit).take(12) },
                        label = { Text("Harga Beli / ${item.unit} (Opsional)") },
                        leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                        prefix = { Text("Rp ") },
                        visualTransformation = rupiahTransformation,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Catatan (Opsional)") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                    placeholder = {
                        Text(
                            when (mode) {
                                QuickStockDialogMode.RESTOCK_IN -> "Misal: Belanja pasar pagi"
                                QuickStockDialogMode.USE_OUT -> "Misal: Rusak / dipakai masak"
                                QuickStockDialogMode.OPNAME_ACTUAL -> "Misal: Habis cek rak malam"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (mode == QuickStockDialogMode.OPNAME_ACTUAL && parsedQty != null) {
                    val delta = parsedQty - item.currentQty
                    val sign = if (delta >= 0) "+" else ""
                    Text(
                        text = "Selisih penyesuaian: $sign${Formatters.formatQuantity(delta)} ${item.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val q = parsedQty ?: return@Button
                    val unitCost = if (mode == QuickStockDialogMode.RESTOCK_IN) {
                        Formatters.parseRupiahDigits(unitCostDigits).takeIf { it > 0L }
                    } else null
                    onConfirm(q, unitCost, notes)
                },
                enabled = parsedQty != null && (
                    mode == QuickStockDialogMode.OPNAME_ACTUAL && parsedQty >= 0.0 ||
                        mode != QuickStockDialogMode.OPNAME_ACTUAL && parsedQty > 0.0
                    )
            ) {
                Text("Simpan")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StockMovementsBottomSheet(
    title: String,
    movements: List<StockMovement>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = rememberFinanceSemanticColors()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (movements.isEmpty()) {
                Text(
                    text = "Belum ada catatan keluar-masuk stok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(movements, key = { it.id }) { mv ->
                        val isPositive = mv.deltaQty >= 0.0
                        val badgeColor = if (isPositive) semantic.profitBg else semantic.lossBg
                        val badgeTextColor = if (isPositive) semantic.profitFg else semantic.lossFg
                        val sign = if (isPositive) "+" else ""
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = mv.stockItemName.ifBlank { "Item #${mv.stockItemId}" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${mv.type.label} • ${Formatters.formatDateTime(mv.createdAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (mv.notes.isNotBlank()) {
                                        Text(
                                            text = mv.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "Sisa stok: ${Formatters.formatQuantity(mv.balanceAfter)} ${mv.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Surface(
                                    color = badgeColor,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "$sign${Formatters.formatQuantity(mv.deltaQty)} ${mv.unit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeTextColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Tutup")
            }
        }
    }
}
