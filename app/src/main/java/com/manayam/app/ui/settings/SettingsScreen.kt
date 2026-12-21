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
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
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
import com.manayam.app.core.model.PaperWidth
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
                    } ?: error("Tidak bisa membuka tempat penyimpanan di HP.")
                }
            }.onSuccess {
                viewModel.onBackupExportCompleted(success = true)
            }.onFailure { err ->
                viewModel.onBackupExportCompleted(
                    success = false,
                    error = err.message ?: "Gagal menyimpan file cadangan."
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
                    } ?: error("Tidak bisa membuka file cadangan yang dipilih.")
                }
            }.onSuccess { json ->
                pendingRestoreJson = json
            }.onFailure { err ->
                snackbarHostState.showSnackbar(err.message ?: "File cadangan tidak bisa dibuka.")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Pengaturan",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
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
        val leftColumn: @Composable () -> Unit = {
            // 1. Data Usaha & Rekening Nota
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Data Usaha & Rekening Nota",
                description = "Muncul di bagian atas & bawah nota tagihan pelanggan."
            ) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = { storeName = it },
                    label = { Text("Nama Usaha / Toko") },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Slogan Singkat") },
                    placeholder = { Text("Ayam Bakar & Katering Rumahan") },
                    leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Nomor WhatsApp / Telepon") },
                    leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Alamat Usaha / Dapur") },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bankInfo,
                    onValueChange = { bankInfo = it },
                    label = { Text("Nomor Rekening / QRIS (Muncul di Nota)") },
                    placeholder = { Text("BCA 1234567890 a.n. ManaYam") },
                    leadingIcon = { Icon(Icons.Rounded.AccountBalance, contentDescription = null) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footerNote,
                    onValueChange = { footerNote = it },
                    label = { Text("Pesan Penutup di Bawah Nota") },
                    placeholder = { Text("Terima kasih sudah memesan!") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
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
                                receiptFooterNote = footerNote,
                                trackPaymentStatus = uiState.storeProfile.trackPaymentStatus
                            )
                        )
                    },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Data Usaha")
                }
            }

            // 2. Tampilan Layar
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Tampilan Layar",
                description = "Pilih warna layar yang paling nyaman di mata Anda."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = uiState.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (mode) {
                                        AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = when (mode) {
                                        AppThemeMode.SYSTEM -> "Ikuti HP"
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
            // 3. Alat Cetak Struk (Bluetooth)
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Print, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Alat Cetak Struk (Bluetooth)",
                description = "Sambungkan alat cetak struk tanpa kabel."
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            tint = if (uiState.printerConfig.isConfigured) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.printerConfig.isConfigured) {
                                    uiState.printerConfig.pairedDeviceName.ifBlank { uiState.printerConfig.pairedDeviceAddress }
                                } else {
                                    "Belum ada alat cetak dipilih"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            val paperSummary = when (uiState.printerConfig.paperWidth) {
                                PaperWidth.MM_58 -> "Kertas Kecil (58mm)"
                                PaperWidth.MM_80 -> "Kertas Lebar (80mm)"
                            }
                            Text(
                                text = if (uiState.printerConfig.isConfigured) {
                                    "$paperSummary • ${if (uiState.printerConfig.autoPrintOnSave) "Cetak otomatis aktif" else "Cetak manual"}"
                                } else {
                                    "Ketuk untuk memilih alat cetak & coba cetak"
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

            // 4. Status Pelunasan Pesanan (Opsional)
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Status Pelunasan Pesanan",
                description = "Aktifkan jika ingin mencatat status Belum Bayar, Baru DP, atau Sudah Lunas saat membuat pesanan."
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Catat Status Pelunasan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (uiState.storeProfile.trackPaymentStatus) {
                                "Aktif — pilihan lunas / DP / belum bayar tampil di form pesanan"
                            } else {
                                "Nonaktif — semua pesanan langsung dianggap selesai dibayar"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.storeProfile.trackPaymentStatus,
                        onCheckedChange = { enabled -> viewModel.setTrackPaymentStatus(enabled) }
                    )
                }
            }

            // 5. Kunci Aplikasi (PIN)
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                title = "Kunci Aplikasi (PIN)",
                description = "Minta angka rahasia saat aplikasi dibuka agar catatan usaha aman."
            ) {
                if (pinLockCallbacks == null) {
                    Text(
                        text = "Fitur kunci PIN belum tersedia di sesi ini.",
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
                                text = "Aktifkan Kunci PIN",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (localPinEnabled) {
                                    "Aktif — aplikasi meminta PIN saat dibuka"
                                } else {
                                    "Opsional: cegah orang lain membuka catatan uang Anda"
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
                            Text("Ganti PIN")
                        }
                    }
                }
            }

            // 5. Asal Pesanan & Potongan Aplikasi
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                title = "Asal Pesanan & Potongan Aplikasi",
                description = "Atur besarnya potongan GoFood, GrabFood, ShopeeFood, dll.",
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
                                        "Potongan ${formatPct(channel.defaultCommissionPct)}% • saran naikkan +${formatPct(suggestedMarkupPct)}%"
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

            // 6. Simpan & Pulihkan Cadangan Data
            SettingsSectionCard(
                icon = { Icon(Icons.Rounded.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
                title = "Simpan & Pulihkan Cadangan Data",
                description = "Simpan atau pulihkan salinan semua catatan usaha Anda."
            ) {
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
                        Text("Simpan Cadangan", maxLines = 1)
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
                        Text("Pulihkan Data", maxLines = 1)
                    }
                }

                Text(
                    text = "• Simpan salinan semua data di HP agar aman saat ganti HP.\n• Pulihkan dari file cadangan untuk mengembalikan catatan sebelumnya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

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
                            text = "Terakhir dipulihkan: ${Formatters.formatDateTime(meta.createdAtMillis)} (${meta.orderCount} pesanan, ${meta.menuCount} menu)",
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
                                snackbarHostState.showSnackbar("Kunci PIN berhasil dipasang.")
                            }
                        }

                        PinLockMode.DISABLE_VERIFY -> {
                            localPinEnabled = false
                            scope.launch {
                                snackbarHostState.showSnackbar("Kunci PIN berhasil dimatikan.")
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
            icon = {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Pulihkan dari File Cadangan?") },
            text = {
                Text(
                    "Semua data di aplikasi saat ini akan diganti dengan isi file cadangan yang Anda pilih. Sebaiknya simpan cadangan data terbaru dulu agar tidak ada catatan yang hilang."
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
                ) { Text("Ya, Pulihkan Data") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: @Composable () -> Unit,
    title: String,
    description: String? = null,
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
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
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 34.dp)
                    )
                }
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
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeliveryDining,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Ubah Asal Pesanan: ${channel.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Asal Pesanan") },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = commissionText,
                    onValueChange = { raw -> commissionText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text("Besarnya Potongan Aplikasi (%)") },
                    placeholder = { Text("Contoh: 20 atau 25,5") },
                    leadingIcon = { Icon(Icons.Rounded.Percent, contentDescription = null) },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (parsedPct > 0.0) {
                    Text(
                        text = "Agar uang masuk tidak berkurang karena potongan ${formatPct(parsedPct)}%, sebaiknya harga jual dinaikkan sekitar +${formatPct(suggestedMarkupPct)}%.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan di Pilihan", style = MaterialTheme.typography.bodyMedium)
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
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeliveryDining,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Tambah Asal Pesanan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Asal Pesanan *") },
                    placeholder = { Text("Misal: TikTok Shop / Acara Bazaar") },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChannelType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = {
                                Text(
                                    text = if (t == ChannelType.ONLINE_PLATFORM) "Aplikasi Ojol" else "Pesan Langsung",
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = commissionText,
                    onValueChange = { raw -> commissionText = raw.filter { it.isDigit() || it == '.' || it == ',' } },
                    label = { Text("Besarnya Potongan (%)") },
                    leadingIcon = { Icon(Icons.Rounded.Percent, contentDescription = null) },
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
