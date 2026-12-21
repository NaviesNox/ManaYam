@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.manayam.app.ui.preorder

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.model.SelectedAddonSnapshot
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.WarningAmber
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import com.manayam.app.ui.theme.LocalStatusColors

@Composable
fun PreOrderFormScreen(
    viewModel: PreOrderViewModel,
    editOrderId: Long? = null,
    onNavigateBack: () -> Unit,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.formState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var customizingMenu by remember { mutableStateOf<MenuItem?>(null) }

    LaunchedEffect(editOrderId) {
        viewModel.prepareForm(editOrderId)
    }

    LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFormError()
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
                            imageVector = if (uiState.editOrderId != null) {
                                Icons.Rounded.Edit
                            } else {
                                Icons.Rounded.EventAvailable
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (uiState.editOrderId != null) {
                                "Ubah Pesanan ${uiState.editOrderNumber}"
                            } else {
                                "Catat Pesanan Nanti"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            if (!adaptive.isTablet) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    shadowElevation = 8.dp,
                    tonalElevation = 4.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total (${uiState.totalPortions} porsi)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatRupiah(uiState.totalCustomerBill),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (uiState.remainingBalance > 0L) {
                                val isDarkBar = MaterialTheme.colorScheme.background.luminance() < 0.5f
                                Text(
                                    text = "Sisa ${Formatters.formatCompactRupiah(uiState.remainingBalance)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LocalStatusColors.current.warningText
                                )
                            }
                        }
                        Button(
                            onClick = { viewModel.savePreOrder(onSaved) },
                            enabled = !uiState.isSaving,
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
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (uiState.editOrderId != null) "Simpan Perubahan" else "Simpan Pesanan")
                            }
                        }
                    }
                }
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
                    .padding(horizontal = adaptive.horizontalPadding)
                    .imePadding(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ScheduleAndChannelSection(
                        uiState = uiState,
                        onOpenDatePicker = { showDatePicker = true },
                        onOpenTimePicker = { showTimePicker = true },
                        onQuickDateSelect = { daysFromToday ->
                            val zone = ZoneId.systemDefault()
                            val currentTime = Instant.ofEpochMilli(uiState.scheduledDueMillis)
                                .atZone(zone).toLocalTime()
                            val newDate = LocalDate.now(zone).plusDays(daysFromToday.toLong())
                            viewModel.updateFormScheduledDue(
                                newDate.atTime(currentTime).atZone(zone).toInstant().toEpochMilli()
                            )
                        },
                        onSelectChannel = viewModel::updateFormChannel
                    )
                    CustomerInfoSection(
                        uiState = uiState,
                        onNameChange = viewModel::updateFormCustomerName,
                        onPhoneChange = viewModel::updateFormCustomerPhone,
                        onAddressChange = viewModel::updateFormDeliveryAddress,
                        onNotesChange = viewModel::updateFormNotes
                    )
                    PaymentSection(
                        uiState = uiState,
                        onDiscountChange = viewModel::updateFormDiscount,
                        onDeliveryFeeChange = viewModel::updateFormDeliveryFee,
                        onPaymentOptionChange = viewModel::updateFormInitialPaymentOption,
                        onDpAmountChange = viewModel::updateFormDpAmount,
                        onApplyDpPct = viewModel::applyDpPercentage,
                        onPaymentMethodChange = viewModel::updateFormPaymentMethod
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MenuPickerSection(
                        uiState = uiState,
                        onSearchChange = viewModel::updateFormMenuSearch,
                        onSelectCategory = viewModel::updateFormCategory,
                        onIncrement = viewModel::incrementFormMenu,
                        onDecrement = viewModel::decrementFormMenu,
                        onCustomize = { customizingMenu = it },
                        onUpdateLineQty = viewModel::updateFormLineQuantity,
                        onRemoveLine = viewModel::removeFormLine
                    )
                    LiveSummaryCard(uiState = uiState)
                    Button(
                        onClick = { viewModel.savePreOrder(onSaved) },
                        enabled = !uiState.isSaving,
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
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.editOrderId != null) "Simpan Perubahan Pesanan" else "Simpan Pesanan Nanti",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = adaptive.horizontalPadding)
                    .padding(top = 8.dp, bottom = 32.dp)
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScheduleAndChannelSection(
                    uiState = uiState,
                    onOpenDatePicker = { showDatePicker = true },
                    onOpenTimePicker = { showTimePicker = true },
                    onQuickDateSelect = { daysFromToday ->
                        val zone = ZoneId.systemDefault()
                        val currentTime = Instant.ofEpochMilli(uiState.scheduledDueMillis)
                            .atZone(zone).toLocalTime()
                        val newDate = LocalDate.now(zone).plusDays(daysFromToday.toLong())
                        viewModel.updateFormScheduledDue(
                            newDate.atTime(currentTime).atZone(zone).toInstant().toEpochMilli()
                        )
                    },
                    onSelectChannel = viewModel::updateFormChannel
                )
                CustomerInfoSection(
                    uiState = uiState,
                    onNameChange = viewModel::updateFormCustomerName,
                    onPhoneChange = viewModel::updateFormCustomerPhone,
                    onAddressChange = viewModel::updateFormDeliveryAddress,
                    onNotesChange = viewModel::updateFormNotes
                )
                MenuPickerSection(
                    uiState = uiState,
                    onSearchChange = viewModel::updateFormMenuSearch,
                    onSelectCategory = viewModel::updateFormCategory,
                    onIncrement = viewModel::incrementFormMenu,
                    onDecrement = viewModel::decrementFormMenu,
                    onCustomize = { customizingMenu = it },
                    onUpdateLineQty = viewModel::updateFormLineQuantity,
                    onRemoveLine = viewModel::removeFormLine
                )
                PaymentSection(
                    uiState = uiState,
                    onDiscountChange = viewModel::updateFormDiscount,
                    onDeliveryFeeChange = viewModel::updateFormDeliveryFee,
                    onPaymentOptionChange = viewModel::updateFormInitialPaymentOption,
                    onDpAmountChange = viewModel::updateFormDpAmount,
                    onApplyDpPct = viewModel::applyDpPercentage,
                    onPaymentMethodChange = viewModel::updateFormPaymentMethod
                )
                LiveSummaryCard(uiState = uiState)
            }
        }
    }

    if (showDatePicker) {
        val zone = ZoneId.systemDefault()
        val initialUtcMillis = remember(uiState.scheduledDueMillis) {
            val localDate = Instant.ofEpochMilli(uiState.scheduledDueMillis).atZone(zone).toLocalDate()
            localDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtc ->
                            val pickedDate = Instant.ofEpochMilli(pickedUtc)
                                .atZone(ZoneId.of("UTC"))
                                .toLocalDate()
                            val currentTime = Instant.ofEpochMilli(uiState.scheduledDueMillis)
                                .atZone(zone)
                                .toLocalTime()
                            viewModel.updateFormScheduledDue(
                                pickedDate.atTime(currentTime).atZone(zone).toInstant().toEpochMilli()
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Pilih")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val zone = ZoneId.systemDefault()
        val currentZdt = Instant.ofEpochMilli(uiState.scheduledDueMillis).atZone(zone)
        val timePickerState = rememberTimePickerState(
            initialHour = currentZdt.hour,
            initialMinute = currentZdt.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pilih Jam Antar / Ambil") },
            text = {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = currentZdt.toLocalDate()
                            .atTime(LocalTime.of(timePickerState.hour, timePickerState.minute))
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        viewModel.updateFormScheduledDue(updated)
                        showTimePicker = false
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
            }
        )
    }

    customizingMenu?.let { menu ->
        val price = uiState.selectedChannel?.let { menu.priceForChannel(it) } ?: menu.basePrice
        PreOrderAddonSheet(
            menu = menu,
            unitPrice = price,
            onDismiss = { customizingMenu = null },
            onConfirm = { qty, addons, notes ->
                viewModel.addCustomizedFormLine(menu, qty, addons, notes)
                customizingMenu = null
            }
        )
    }
}

@Composable
private fun ScheduleAndChannelSection(
    uiState: PreOrderFormUiState,
    onOpenDatePicker: () -> Unit,
    onOpenTimePicker: () -> Unit,
    onQuickDateSelect: (Int) -> Unit,
    onSelectChannel: (com.manayam.app.core.model.SalesChannel) -> Unit
) {
    FormSectionCard(
        title = "Jadwal & Asal Pesanan",
        icon = Icons.Rounded.CalendarMonth
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedCard(
                modifier = Modifier
                    .weight(1.3f)
                    .clickable(onClick = onOpenDatePicker),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            "Tanggal Antar / Ambil",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            Formatters.formatDate(uiState.scheduledDueMillis),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            OutlinedCard(
                modifier = Modifier
                    .weight(0.9f)
                    .clickable(onClick = onOpenTimePicker),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            "Jam Antar / Ambil",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            Formatters.formatTime(uiState.scheduledDueMillis),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(0 to "Hari Ini", 1 to "Besok", 2 to "Lusa", 3 to "+3 Hari", 7 to "+7 Hari").forEach { (days, label) ->
                FilterChip(
                    selected = false,
                    onClick = { onQuickDateSelect(days) },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    shape = RoundedCornerShape(50)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text("Asal Pesanan", style = MaterialTheme.typography.labelLarge)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(uiState.channels, key = { it.id }) { ch ->
                val selected = uiState.selectedChannel?.id == ch.id
                val brand = ChannelColors.forChannel(ch.code, ch.colorHex)
                FilterChip(
                    selected = selected,
                    onClick = { onSelectChannel(ch) },
                    label = { Text(ch.name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = brand,
                        selectedLabelColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomerInfoSection(
    uiState: PreOrderFormUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onNotesChange: (String) -> Unit
) {
    FormSectionCard(
        title = "Info Pemesan",
        icon = Icons.Rounded.Person
    ) {
        OutlinedTextField(
            value = uiState.customerName,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Atas Nama Pemesan (a.n.) *") },
            supportingText = { Text("Nama orang atau kantor yang memesan.") },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        OutlinedTextField(
            value = uiState.customerPhone,
            onValueChange = onPhoneChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nomor WhatsApp") },
            placeholder = { Text("Mis. 0812-3456-7890") },
            leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )
        OutlinedTextField(
            value = uiState.deliveryAddress,
            onValueChange = onAddressChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Alamat Pengantaran") },
            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
            minLines = 2,
            shape = RoundedCornerShape(12.dp)
        )
        OutlinedTextField(
            value = uiState.notes,
            onValueChange = onNotesChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Catatan Acara") },
            placeholder = { Text("Mis. packing dus rapi, kirim sebelum jam makan siang") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
            minLines = 2,
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
private fun MenuPickerSection(
    uiState: PreOrderFormUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (Long?) -> Unit,
    onIncrement: (MenuItem) -> Unit,
    onDecrement: (MenuItem) -> Unit,
    onCustomize: (MenuItem) -> Unit,
    onUpdateLineQty: (String, Int) -> Unit,
    onRemoveLine: (String) -> Unit
) {
    FormSectionCard(
        title = "Pilih Paket & Menu (${uiState.totalPortions} porsi)",
        icon = Icons.Rounded.RestaurantMenu
    ) {
        if (uiState.cartLines.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.cartLines.forEach { line ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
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
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (line.isPackage && line.packageContents.isNotBlank()) {
                                    Text(
                                        text = line.packageContents,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (line.selectedAddons.isNotEmpty()) {
                                    Text(
                                        text = "Tambahan: " + line.selectedAddons.joinToString(", ") { it.name },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (line.notes.isNotBlank()) {
                                    Text(
                                        text = "Catatan: ${line.notes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text(
                                    text = Formatters.formatRupiah(line.lineSubtotal),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onUpdateLineQty(line.lineKey, line.quantity - 1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi", modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    "${line.quantity}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                IconButton(
                                    onClick = { onUpdateLineQty(line.lineKey, line.quantity + 1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Tambah", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onRemoveLine(line.lineKey) },
                                    modifier = Modifier.size(48.dp)
                                ) {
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
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        }

        OutlinedTextField(
            value = uiState.menuSearchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari nama menu atau paket...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.menuSearchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hapus")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        if (uiState.categories.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "po_cat_all") {
                    FilterChip(
                        selected = uiState.selectedCategoryId == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Semua") },
                        shape = RoundedCornerShape(50)
                    )
                }
                items(uiState.categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = uiState.selectedCategoryId == cat.id,
                        onClick = { onSelectCategory(cat.id) },
                        label = { Text(cat.name) },
                        shape = RoundedCornerShape(50)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.filteredMenuItems.forEach { menu ->
                val price = uiState.selectedChannel?.let { menu.priceForChannel(it) } ?: menu.basePrice
                val qty = uiState.totalQtyForMenu(menu.id)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onCustomize(menu) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (qty > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = menu.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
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
                            if (menu.isPackage && menu.packageContents.isNotBlank()) {
                                Text(
                                    text = menu.packageContents,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = Formatters.formatRupiah(price),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (menu.addons.any { it.isAvailable }) {
                                    Icon(
                                        Icons.Rounded.AddCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Tambahan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (qty == 0) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onIncrement(menu) },
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = "Tambah ${menu.name}",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onDecrement(menu) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Kurangi ${menu.name}", modifier = Modifier.size(20.dp))
                                }
                                Text(
                                    "$qty",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { onIncrement(menu) }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Tambah ${menu.name}", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentSection(
    uiState: PreOrderFormUiState,
    onDiscountChange: (String) -> Unit,
    onDeliveryFeeChange: (String) -> Unit,
    onPaymentOptionChange: (InitialPaymentOption) -> Unit,
    onDpAmountChange: (String) -> Unit,
    onApplyDpPct: (Double) -> Unit,
    onPaymentMethodChange: (String) -> Unit
) {
    FormSectionCard(
        title = "Biaya & Pembayaran Awal",
        icon = Icons.Rounded.Payments
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
        }

        if (!uiState.trackPaymentStatus) {
            // Pencatatan status pelunasan dimatikan dari Pengaturan
        } else if (uiState.editOrderId != null && uiState.hasExistingPayments) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Sudah tercatat dibayar: ${Formatters.formatRupiah(uiState.existingPaidAmount)}. Untuk tambah cicilan atau pelunasan, buka halaman rincian pesanan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text("Pembayaran Awal", style = MaterialTheme.typography.labelLarge)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                InitialPaymentOption.entries.forEach { option ->
                    FilterChip(
                        selected = uiState.initialPaymentOption == option,
                        onClick = { onPaymentOptionChange(option) },
                        label = { Text(option.label) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }

            if (uiState.initialPaymentOption == InitialPaymentOption.DP) {
                OutlinedTextField(
                    value = uiState.dpAmountText,
                    onValueChange = onDpAmountChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Jumlah Uang Muka / DP (Rp)") },
                    leadingIcon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                if (uiState.totalCustomerBill > 0L) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = false,
                            onClick = { onApplyDpPct(0.3) },
                            label = { Text("DP 30%") },
                            shape = RoundedCornerShape(50)
                        )
                        FilterChip(
                            selected = false,
                            onClick = { onApplyDpPct(0.5) },
                            label = { Text("DP 50%") },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            if (uiState.initialPaymentOption != InitialPaymentOption.UNPAID) {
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PO_PAYMENT_METHODS.forEach { method ->
                        val methodIcon = when (method) {
                            "Transfer Bank" -> Icons.Rounded.AccountBalance
                            "QRIS" -> Icons.Rounded.QrCode2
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
                            label = { Text(method) },
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveSummaryCard(uiState: PreOrderFormUiState) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val comm = uiState.commissionResult
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.4f else 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    text = "Ringkasan Tagihan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            PoSummaryLine("Total Harga (${uiState.totalPortions} porsi)", Formatters.formatRupiah(comm.grossSubtotal))
            if (comm.discountAmount > 0L) {
                PoSummaryLine("Potongan Harga", "-${Formatters.formatRupiah(comm.discountAmount)}", LocalStatusColors.current.dangerText)
            }
            if (comm.deliveryFee > 0L) {
                PoSummaryLine("Ongkos Kirim", Formatters.formatRupiah(comm.deliveryFee))
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            PoSummaryLine("Total Tagihan", Formatters.formatRupiah(uiState.totalCustomerBill), bold = true)
            PoSummaryLine(
                label = if (uiState.editOrderId != null && uiState.hasExistingPayments) "Sudah Dibayar" else "Uang Muka / DP Awal",
                value = Formatters.formatRupiah(uiState.resolvedInitialPaidAmount),
                valueColor = LocalStatusColors.current.successText
            )
            PoSummaryLine(
                label = "Sisa yang Harus Dibayar",
                value = Formatters.formatRupiah(uiState.remainingBalance),
                valueColor = if (uiState.remainingBalance > 0L) {
                    LocalStatusColors.current.warningText
                } else {
                    LocalStatusColors.current.successText
                },
                bold = true
            )
            if (comm.platformFeeAmount > 0L) {
                PoSummaryLine(
                    "Potongan Aplikasi",
                    "-${Formatters.formatRupiah(comm.platformFeeAmount)}",
                    LocalStatusColors.current.dangerText
                )
                PoSummaryLine(
                    "Perkiraan Uang Masuk",
                    Formatters.formatRupiah(comm.netPayoutAmount),
                    MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun FormSectionCard(
    title: String,
    icon: ImageVector? = null,
    content: @Composable () -> Unit
) {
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            content()
        }
    }
}

@Composable
private fun PoSummaryLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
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

@Composable
private fun PreOrderAddonSheet(
    menu: MenuItem,
    unitPrice: Long,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Int, addons: List<SelectedAddonSnapshot>, notes: String) -> Unit
) {
    var quantity by remember { mutableIntStateOf(1) }
    var notes by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateMapOf<Long, Boolean>() }
    val availableAddons = remember(menu) { menu.addons.filter { it.isAvailable } }
    val total = (unitPrice + availableAddons.filter { selectedIds[it.id] == true }.sumOf { it.price }) * quantity

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(menu.name, style = MaterialTheme.typography.titleLarge)
            Text(
                Formatters.formatRupiah(unitPrice),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (menu.isPackage && menu.packageContents.isNotBlank()) {
                Text(
                    "Isi paket: ${menu.packageContents}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (availableAddons.isNotEmpty()) {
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
                    val checked = selectedIds[addon.id] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedIds[addon.id] = !checked }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { selectedIds[addon.id] = it })
                        Text(addon.name, modifier = Modifier.weight(1f))
                        Text("+${Formatters.formatRupiah(addon.price)}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Catatan (mis. tidak pedas)") },
                placeholder = { Text("Mis. tanpa sambal 5 kotak") },
                leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Jumlah Porsi", style = MaterialTheme.typography.titleSmall)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(onClick = { if (quantity > 1) quantity-- }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Kurangi")
                    }
                    Text("$quantity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { quantity++ }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah")
                    }
                }
            }
            Button(
                onClick = {
                    val snapshots = availableAddons
                        .filter { selectedIds[it.id] == true }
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
                Text("Tambahkan • ${Formatters.formatRupiah(total)}")
            }
        }
    }
}
