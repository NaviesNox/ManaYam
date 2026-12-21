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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.manayam.app.core.model.ExpenseCategory
import com.manayam.app.core.model.ExpenseDraft
import com.manayam.app.core.model.ExpenseRecord
import com.manayam.app.core.model.StockItem
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToLong

@Composable
fun ExpensesTab(
    uiState: FinanceUiState,
    onPeriodSelected: (PeriodPreset) -> Unit,
    onCustomRangeSelected: (DateRangeMillis) -> Unit,
    onCategorySelected: (ExpenseCategory?) -> Unit,
    onSaveExpense: (ExpenseDraft) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptive = LocalAdaptiveLayout.current
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseRecord?>(null) }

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
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(PeriodPreset.entries, key = { it.name }) { preset ->
                        FilterChip(
                            selected = uiState.expensePeriod == preset,
                            onClick = {
                                if (preset == PeriodPreset.CUSTOM) {
                                    showDateRangePicker = true
                                } else {
                                    onPeriodSelected(preset)
                                }
                            },
                            label = {
                                Text(
                                    if (preset == PeriodPreset.CUSTOM && uiState.expensePeriod == PeriodPreset.CUSTOM) {
                                        uiState.expenseActiveRange.formattedLabel()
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
            }

            item {
                // Total Spent Card
                val topCategory = remember(uiState.expenses) {
                    uiState.expenses
                        .groupBy { it.category }
                        .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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
                                    imageVector = Icons.Rounded.ShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Catatan Belanja & Uang Keluar",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = uiState.expenseActiveRange.formattedLabel(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Total Uang Keluar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = Formatters.formatRupiah(uiState.totalExpensesAmount),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${uiState.expenses.size} catatan belanja",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            topCategory?.let { (cat, list) ->
                                Text(
                                    text = "Paling besar: ${cat.label} (${Formatters.formatCompactRupiah(list.sumOf { it.amount })})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = uiState.selectedExpenseCategory == null,
                            onClick = { onCategorySelected(null) },
                            label = { Text("Semua") }
                        )
                    }
                    items(ExpenseCategory.entries, key = { it.name }) { category ->
                        FilterChip(
                            selected = uiState.selectedExpenseCategory == category,
                            onClick = {
                                val next = if (uiState.selectedExpenseCategory == category) null else category
                                onCategorySelected(next)
                            },
                            label = { Text(category.label) }
                        )
                    }
                }
            }

            when {
                uiState.isExpensesLoading -> {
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

                uiState.expenses.isEmpty() -> {
                    item {
                        EmptyExpensesPlaceholder(
                            onAddClick = {
                                editingExpense = null
                                showExpenseSheet = true
                            }
                        )
                    }
                }

                else -> {
                    items(uiState.expenses, key = { it.id }) { record ->
                        val linkedStock = uiState.stockItems.firstOrNull { it.id == record.linkedStockItemId }
                        ExpenseItemCard(
                            record = record,
                            linkedStockName = linkedStock?.name,
                            linkedStockUnit = linkedStock?.unit,
                            onClick = {
                                editingExpense = record
                                showExpenseSheet = true
                            }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingExpense = null
                showExpenseSheet = true
            },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Catat Belanja") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        )
    }

    if (showDateRangePicker) {
        IndonesianDateRangePickerDialog(
            initialRange = uiState.expenseActiveRange,
            onRangeSelected = { range ->
                showDateRangePicker = false
                onCustomRangeSelected(range)
            },
            onDismiss = { showDateRangePicker = false }
        )
    }

    if (showExpenseSheet) {
        ExpenseEditorSheet(
            initial = editingExpense,
            stockItems = uiState.stockItems.filter { it.isActive },
            onSave = { draft ->
                showExpenseSheet = false
                editingExpense = null
                onSaveExpense(draft)
            },
            onDelete = editingExpense?.let { exp ->
                {
                    showExpenseSheet = false
                    editingExpense = null
                    onDeleteExpense(exp.id)
                }
            },
            onDismiss = {
                showExpenseSheet = false
                editingExpense = null
            }
        )
    }
}

@Composable
private fun ExpenseItemCard(
    record: ExpenseRecord,
    linkedStockName: String?,
    linkedStockUnit: String?,
    onClick: () -> Unit
) {
    val semantic = rememberFinanceSemanticColors()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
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
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (record.linkedStockItemId != null) Icons.Rounded.AddBox else Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = record.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${Formatters.formatDate(record.expenseDateMillis)} • ${record.paymentMethod}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (record.vendorName.isNotBlank()) {
                    Text(
                        text = "Beli di: ${record.vendorName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (record.linkedStockItemId != null && (record.restockQty ?: 0.0) > 0.0) {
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
                                imageVector = Icons.Rounded.AddBox,
                                contentDescription = null,
                                tint = semantic.profitFg,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "+${Formatters.formatQuantity(record.restockQty!!)} ${linkedStockUnit.orEmpty()} ${linkedStockName ?: "Stok"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.profitFg,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Text(
                text = Formatters.formatRupiah(record.amount),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = semantic.lossFg
            )
        }
    }
}

@Composable
private fun EmptyExpensesPlaceholder(onAddClick: () -> Unit) {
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
                    imageVector = Icons.Rounded.ShoppingCart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Text(
            text = "Belum ada catatan belanja",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Catat belanja ayam, beras, gas, kemasan, atau ongkos kirim agar untung bersih bisa dihitung tepat.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(onClick = onAddClick) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Catat Belanja")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseEditorSheet(
    initial: ExpenseRecord?,
    stockItems: List<StockItem>,
    onSave: (ExpenseDraft) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rupiahTransformation = remember { FinanceRupiahVisualTransformation() }

    var category by remember(initial) { mutableStateOf(initial?.category ?: ExpenseCategory.RAW_MATERIAL) }
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var amountDigits by remember(initial) {
        mutableStateOf(if ((initial?.amount ?: 0L) > 0L) initial!!.amount.toString() else "")
    }
    var expenseDateMillis by remember(initial) {
        mutableLongStateOf(initial?.expenseDateMillis ?: System.currentTimeMillis())
    }
    var paymentMethod by remember(initial) { mutableStateOf(initial?.paymentMethod ?: "Tunai") }
    var vendorName by remember(initial) { mutableStateOf(initial?.vendorName.orEmpty()) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }

    var linkedStock by remember(initial, stockItems) {
        mutableStateOf(stockItems.firstOrNull { it.id == initial?.linkedStockItemId })
    }
    var addToStockEnabled by remember(initial) {
        mutableStateOf(initial?.linkedStockItemId != null && (initial.restockQty ?: 0.0) > 0.0)
    }
    var restockQtyText by remember(initial) {
        mutableStateOf(
            initial?.restockQty?.takeIf { it > 0.0 }?.let { formatPlainNumber(it) }.orEmpty()
        )
    }

    var stockDropdownExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }

    val amount = Formatters.parseRupiahDigits(amountDigits)
    val parsedRestockQty = parseFinanceDecimal(restockQtyText)
    val paymentMethods = listOf("Tunai", "Transfer Bank", "QRIS", "E-Wallet")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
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
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (initial == null) "Catat Belanja" else "Ubah Belanja",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus catatan belanja",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Category chips
            Text(
                text = "Jenis Belanja",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExpenseCategory.entries, key = { it.name }) { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item.label) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError != null) titleError = null
                },
                label = { Text("Nama Belanja / Keperluan *") },
                placeholder = { Text("Contoh: Beli ayam potong 10 kg") },
                leadingIcon = { Icon(Icons.Rounded.ShoppingBag, contentDescription = null) },
                isError = titleError != null,
                supportingText = titleError?.let { msg -> { Text(msg) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = amountDigits,
                    onValueChange = {
                        amountDigits = it.filter(Char::isDigit).take(12)
                        if (amountError != null) amountError = null
                    },
                    label = { Text("Jumlah Uang *") },
                    leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                    prefix = { Text("Rp ") },
                    visualTransformation = rupiahTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = amountError != null,
                    supportingText = amountError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(56.dp)
                        .padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(Formatters.formatDate(expenseDateMillis))
                }
            }

            // Payment method chips
            Text(
                text = "Dibayar Pakai",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethods, key = { it }) { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(if (method == "E-Wallet") "Dompet Digital" else method) }
                    )
                }
            }

            OutlinedTextField(
                value = vendorName,
                onValueChange = { vendorName = it },
                label = { Text("Nama Toko / Penjual (Opsional)") },
                leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Optional Link to Stock Item
            if (stockItems.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddBox,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Sekaligus tambah ke stok bahan/kemasan",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Cocok saat belanja ayam, beras, box nasi, dll.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = stockDropdownExpanded,
                            onExpandedChange = { stockDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = linkedStock?.let { "${it.name} (${it.unit})" }
                                    ?: "Tidak usah ditambahkan",
                                onValueChange = {},
                                readOnly = true,
                                leadingIcon = { Icon(Icons.Rounded.Inventory2, contentDescription = null) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = stockDropdownExpanded)
                                },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = stockDropdownExpanded,
                                onDismissRequest = { stockDropdownExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Tidak usah ditambahkan") },
                                    onClick = {
                                        linkedStock = null
                                        addToStockEnabled = false
                                        restockQtyText = ""
                                        stockDropdownExpanded = false
                                    }
                                )
                                stockItems.forEach { stock ->
                                    DropdownMenuItem(
                                        text = {
                                            Text("${stock.name} — sisa ${Formatters.formatQuantity(stock.currentQty)} ${stock.unit}")
                                        },
                                        onClick = {
                                            linkedStock = stock
                                            addToStockEnabled = true
                                            stockDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (linkedStock != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tambahkan langsung ke angka stok",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = addToStockEnabled,
                                    onCheckedChange = { addToStockEnabled = it }
                                )
                            }

                            if (addToStockEnabled) {
                                OutlinedTextField(
                                    value = restockQtyText,
                                    onValueChange = { raw ->
                                        restockQtyText = raw.filter { it.isDigit() || it == '.' || it == ',' }
                                    },
                                    label = { Text("Jumlah masuk (${linkedStock!!.unit})") },
                                    leadingIcon = { Icon(Icons.Rounded.AddBox, contentDescription = null) },
                                    placeholder = { Text("Contoh: 5 atau 2,5") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if ((parsedRestockQty ?: 0.0) > 0.0 && amount > 0L) {
                                    val impliedUnitCost = (amount / parsedRestockQty!!).roundToLong()
                                    Text(
                                        text = "Harga per ${linkedStock!!.unit} otomatis: ${Formatters.formatRupiah(impliedUnitCost)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan Tambahan (Opsional)") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.35f)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        var valid = true
                        if (title.trim().isEmpty()) {
                            titleError = "Tulis nama belanja dulu ya"
                            valid = false
                        }
                        if (amount <= 0L) {
                            amountError = "Masukkan jumlah lebih dari Rp 0"
                            valid = false
                        }
                        if (!valid) return@Button

                        val shouldRestock = linkedStock != null && addToStockEnabled && (parsedRestockQty ?: 0.0) > 0.0
                        onSave(
                            ExpenseDraft(
                                id = initial?.id,
                                category = category,
                                title = title.trim(),
                                amount = amount,
                                expenseDateMillis = expenseDateMillis,
                                paymentMethod = paymentMethod,
                                vendorName = vendorName.trim(),
                                notes = notes.trim(),
                                linkedStockItemId = linkedStock?.id,
                                restockQty = if (shouldRestock) parsedRestockQty else null
                            )
                        )
                    },
                    modifier = Modifier.weight(0.65f)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Belanja")
                }
            }
        }
    }

    if (showDatePicker) {
        val zoneId = ZoneId.systemDefault()
        val initialLocal = Instant.ofEpochMilli(expenseDateMillis).atZone(zoneId).toLocalDate()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDateToUtcPickerMillis(initialLocal)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utc ->
                            expenseDateMillis = Formatters.startOfDayMillis(utcPickerMillisToLocalDate(utc), zoneId)
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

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
            title = { Text("Hapus Catatan Belanja?") },
            text = {
                Text(
                    "Catatan \"${initial?.title.orEmpty()}\" akan dihapus. Jika tadi ikut menambah stok, jumlah stok akan dikembalikan otomatis."
                )
            },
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
