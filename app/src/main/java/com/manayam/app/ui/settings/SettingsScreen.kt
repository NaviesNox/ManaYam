package com.manayam.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.manayam.app.core.model.AppThemeMode
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.util.CommissionCalculator
import com.manayam.app.core.util.Formatters
import com.manayam.app.ui.theme.ChannelColors
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    pinLockCallbacks: PinLockCallbacks? = null,
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val adaptive = LocalAdaptiveLayout.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Store profile local edit state (synced whenever repository updates)
    var storeName by remember(uiState.storeProfile) { mutableStateOf(uiState.storeProfile.storeName) }
    var tagline by remember(uiState.storeProfile) { mutableStateOf(uiState.storeProfile.tagline) }
    var address by remember(uiState.storeProfile) { mutableStateOf(uiState.storeProfile.address) }
    var phone by remember(uiState.storeProfile) { mutableStateOf(uiState.storeProfile.phone) }
    var bankInfo by remember(uiState.storeProfile) { mutableStateOf(uiState.storeProfile.bankPaymentInfo) }
    var footerNote by remember(uiState.storeProfile) { mutableStateOf(uiState.storeProfile.receiptFooterNote) }

    var showPrinterSheet by remember { mutableStateOf(false) }
    var editingChannel by remember { mutableStateOf<SalesChannel?>(null) }
    var showAddChannelDialog by remember { mutableStateOf(false) }
    var activePinMode by remember { mutableStateOf<PinLockMode?>(null) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }
    var localPinEnabled by remember(pinLockCallbacks?.isPinEnabled) {
        mutableStateOf(pinLockCallbacks?.isPinEnabled ?: false)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsUiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // Android SAF Export Backup JSON
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val payload = viewModel.buildBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(payload.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Tidak dapat membuka tujuan penyimpanan.")
                }
            }.onSuccess {
                viewModel.onBackupExportCompleted(success = true)
            }.onFailure { err ->
                viewModel.onBackupExportCompleted(
                    success = false,
                    error = err.message ?: "Gagal menulis file cadangan."
                )
            }
        }
    }

    // Android SAF Import Backup JSON
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Tidak dapat membaca file cadangan.")
                }
            }.onSuccess { json ->
                pendingRestoreJson = json
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: "Gagal membaca file cadangan.")
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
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
        val leftColumn: @Composable () -> Unit = {
            // 1. Profil Toko & Footer Invoice
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Profil Toko & Info Invoice"
            ) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Nama Usaha / Toko") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Tagline") },
                    placeholder = { Text("Kuliner Ayam & Katering") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor WhatsApp / Telepon") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat Outlet / Dapur") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankInfo,
                    onValueChange = { bankInfo = it },
                    label = { Text("Info Rekening / QRIS (Tampil di Invoice)") },
                    placeholder = { Text("BCA 1234567890 a.n. ManaYam") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footerNote,
                    onValueChange = { footerNote = it },
                    label = { Text("Catatan Footer Struk & Invoice") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.saveStoreProfile(
                            StoreProfile(
                                storeName = storeName,
                                tagline = tagline,
                                address = address,
                                phone = phone,
                                bankPaymentInfo = bankInfo,
                                receiptFooterNote = footerNote
                            )
                        )
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Profil")
                }
            }

            // 2. Tema Tampilan
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Tema Tampilan"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AppThemeMode.SYSTEM -> "Sistem"
                                        AppThemeMode.LIGHT -> "Terang"
                                        AppThemeMode.DARK -> "Gelap"
                                    },
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        val rightColumn: @Composable () -> Unit = {
            // 3. Printer Thermal Bluetooth
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Printer Thermal Bluetooth"
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.clearPrinterStatus()
                            showPrinterSheet = true
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.printerConfig.isConfigured) {
                                    uiState.printerConfig.pairedDeviceName.ifBlank { uiState.printerConfig.pairedDeviceAddress }
                                } else {
                                    "Belum ada printer dipilih"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.printerConfig.isConfigured) {
                                    "Kertas ${uiState.printerConfig.paperWidth.label} • ${if (uiState.printerConfig.autoPrintOnSave) "Cetak otomatis aktif" else "Cetak manual"}"
                                } else {
                                    "Ketuk untuk memilih printer 58mm / 80mm & tes cetak"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Kunci PIN Aplikasi
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Keamanan & Kunci PIN"
            ) {
                if (pinLockCallbacks == null) {
                    Text(
                        text = "Fitur Kunci PIN opsional belum diaktifkan pada sesi ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Kunci PIN Aplikasi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (localPinEnabled) {
                                    "Aktif — PIN diminta saat aplikasi dibuka"
                                } else {
                                    "Opsional: lindungi laporan laba dengan 4–6 digit PIN"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = localPinEnabled,
                            onCheckedChange = { enable ->
                                activePinMode = if (enable) PinLockMode.SETUP_NEW else PinLockMode.DISABLE_VERIFY
                            }
                        )
                    }
                    if (localPinEnabled) {
                        OutlinedButton(
                            onClick = { activePinMode = PinLockMode.SETUP_NEW },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ubah PIN")
                        }
                    }
                }
            }

            // 5. Kanal Penjualan & Komisi Default
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                title = "Kanal Penjualan & Komisi",
                trailingAction = {
                    TextButton(
                        onClick = { showAddChannelDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tambah")
                    }
                }
            ) {
                uiState.channels.forEach { channel ->
                    val brandColor = ChannelColors.forChannel(channel.code, channel.colorHex)
                    val suggestedMarkupPct = remember(channel.defaultCommissionPct) {
                        if (channel.defaultCommissionPct > 0.0) {
                            val marked = CommissionCalculator.suggestMarkedUpPrice(
                                targetNetPrice = 100_000L,
                                commissionPct = channel.defaultCommissionPct,
                                roundUpToNearest = 1L
                            )
                            ((marked - 100_000L) / 1000.0)
                        } else 0.0
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingChannel = channel },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(brandColor)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = channel.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (channel.defaultCommissionPct > 0.0) {
                                        "Komisi ${formatPct(channel.defaultCommissionPct)}% • saran markup +${formatPct(suggestedMarkupPct)}%"
                                    } else {
                                        channel.type.label
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = channel.isActive,
                                onCheckedChange = { active -> viewModel.toggleChannelActive(channel, active) }
                            )
                        }
                    }
                }
            }

            // 6. Backup & Restore Data Lokal
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                title = "Backup & Restore Data Lokal"
            ) {
                Text(
                    text = "Simpan seluruh data menu, transaksi, PO catering, stok, dan pengeluaran ke file JSON di penyimpanan HP/Google Drive Anda (100% offline).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            exportBackupLauncher.launch("manayam-backup-${LocalDate.now()}.json")
                        },
                        enabled = !uiState.isBackupBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Backup JSON", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        enabled = !uiState.isBackupBusy,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (uiState.isBackupBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore", maxLines = 1)
                    }
                }

                uiState.lastBackupSummary?.let { meta ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Restore terakhir: ${Formatters.formatDateTime(meta.createdAtMillis)} (${meta.orderCount} order, ${meta.menuCount} menu)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = adaptive.horizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (adaptive.isTablet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { leftColumn() }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) { rightColumn() }
                }
            } else {
                leftColumn()
                rightColumn()
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showPrinterSheet) {
        PrinterSetupSheet(
            currentConfig = uiState.printerConfig,
            currentFooterNote = uiState.storeProfile.receiptFooterNote,
            bondedPrinters = uiState.bondedPrinters,
            isBluetoothSupported = viewModel.isBluetoothSupported(),
            isBluetoothEnabled = viewModel.isBluetoothEnabled(),
            hasBluetoothPermissions = viewModel.hasBluetoothPermissions(),
            isScanning = uiState.isScanningPrinters,
            isTestingPrint = uiState.isTestingPrint,
            statusMessage = uiState.printerStatusMessage,
            statusIsError = uiState.printerStatusIsError,
            onRefreshPrinters = viewModel::refreshBondedPrinters,
            onSavePrinter = { config, note ->
                viewModel.savePrinterConfig(config, note)
                showPrinterSheet = false
            },
            onTestPrint = viewModel::testPrint,
            onDismiss = { showPrinterSheet = false }
        )
    }

    editingChannel?.let { channel ->
        ChannelEditorDialog(
            channel = channel,
            onSave = { updated ->
                viewModel.saveChannel(updated)
                editingChannel = null
            },
            onDismiss = { editingChannel = null }
        )
    }

    if (showAddChannelDialog) {
        AddChannelDialog(
            onAdd = { name, type, commissionPct ->
                viewModel.addCustomChannel(name, type, commissionPct)
                showAddChannelDialog = false
            },
            onDismiss = { showAddChannelDialog = false }
        )
    }

    if (activePinMode != null && pinLockCallbacks != null) {
        val currentMode = activePinMode!!
        Dialog(
            onDismissRequest = { activePinMode = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            PinLockScreen(
                mode = currentMode,
                callbacks = pinLockCallbacks,
                storeName = uiState.storeProfile.storeName,
                onSuccess = {
                    when (currentMode) {
                        PinLockMode.SETUP_NEW -> {
                            localPinEnabled = true
                            scope.launch {
                                snackbarHostState.showSnackbar("Kunci PIN berhasil disimpan.")
                            }
                        }

                        PinLockMode.DISABLE_VERIFY -> {
                            localPinEnabled = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Kunci PIN berhasil dinonaktifkan.")
                            }
                        }

                        PinLockMode.UNLOCK -> Unit
                    }
                    activePinMode = null
                },
                onCancel = { activePinMode = null }
            )
        }
    }

    pendingRestoreJson?.let { payload ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Pulihkan Data Cadangan?") },
            text = {
                Text(
                    "Data saat ini akan digantikan oleh isi file backup JSON yang dipilih. Pastikan Anda sudah membuat backup terbaru bila perlu."
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreJson = null }) { Text("Batal") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestoreJson = null
                        viewModel.restoreBackupJson(payload)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Pulihkan Sekarang") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: @Composable () -> Unit,
    title: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    icon()
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                trailingAction?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun ChannelEditorDialog(
    channel: SalesChannel,
    onSave: (SalesChannel) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(channel) { mutableStateOf(channel.name) }
    var commissionText by remember(channel) { mutableStateOf(formatPct(channel.defaultCommissionPct)) }
    var isActive by remember(channel) { mutableStateOf(channel.isActive) }
    val parsedPct = commissionText.trim().replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 99.0) ?: 0.0
    val suggestedMarkupPct = if (parsedPct > 0.0) {
        val marked = CommissionCalculator.suggestMarkedUpPrice(100_000L, parsedPct, 1L)
        (marked - 100_000L) / 1000.0
    } else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ubah Kanal: ${channel.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kanal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commissionText,
                    onValueChange = { raw -> commissionText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text("Komisi Default Platform (%)") },
                    placeholder = { Text("Contoh: 20 atau 25,5") },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (parsedPct > 0.0) {
                    Text(
                        text = "Agar pendapatan bersih tidak tergerus komisi ${formatPct(parsedPct)}%, saran markup harga jual sekitar +${formatPct(suggestedMarkupPct)}%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kanal Aktif", style = MaterialTheme.typography.bodyMedium)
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
                        channel.copy(
                            name = name.trim().ifBlank { channel.name },
                            defaultCommissionPct = parsedPct,
                            isActive = isActive
                        )
                    )
                },
                enabled = name.trim().isNotEmpty()
            ) { Text("Simpan") }
        }
    )
}

@Composable
private fun AddChannelDialog(
    onAdd: (String, ChannelType, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ChannelType.DIRECT) }
    var commissionText by remember { mutableStateOf("0") }
    val parsedPct = commissionText.trim().replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 99.0) ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kanal Penjualan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Kanal *") },
                    placeholder = { Text("Misal: TikTok Shop / Event Bazaar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChannelType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(if (t == ChannelType.ONLINE_PLATFORM) "Online" else "Direct") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = commissionText,
                    onValueChange = { raw -> commissionText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text("Komisi Default (%)") },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, type, parsedPct) },
                enabled = name.trim().isNotEmpty()
            ) { Text("Tambah") }
        }
    )
}

private fun formatPct(value: Double): String {
    if (value == value.toLong().toDouble()) {
        return value.toLong().toString()
    }
    return String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
}
