package com.manayam.app.ui.settings

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.manayam.app.core.model.BluetoothDeviceInfo
import com.manayam.app.core.model.PaperWidth
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.ui.theme.LossRed
import com.manayam.app.ui.theme.LossRedContainer
import com.manayam.app.ui.theme.ProfitGreen
import com.manayam.app.ui.theme.ProfitGreenContainer
import com.manayam.app.ui.theme.WarningAmber
import com.manayam.app.ui.theme.WarningAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterSetupSheet(
    currentConfig: PrinterConfig,
    currentFooterNote: String,
    bondedPrinters: List<BluetoothDeviceInfo>,
    isBluetoothSupported: Boolean,
    isBluetoothEnabled: Boolean,
    hasBluetoothPermissions: Boolean,
    isScanning: Boolean,
    isTestingPrint: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onRefreshPrinters: () -> Unit,
    onSavePrinter: (PrinterConfig, String) -> Unit,
    onTestPrint: (PrinterConfig, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var selectedName by remember(currentConfig) { mutableStateOf(currentConfig.pairedDeviceName) }
    var selectedAddress by remember(currentConfig) { mutableStateOf(currentConfig.pairedDeviceAddress) }
    var paperWidth by remember(currentConfig) { mutableStateOf(currentConfig.paperWidth) }
    var printStoreHeader by remember(currentConfig) { mutableStateOf(currentConfig.printStoreHeader) }
    var autoPrintOnSave by remember(currentConfig) { mutableStateOf(currentConfig.autoPrintOnSave) }
    var footerNote by remember(currentFooterNote) { mutableStateOf(currentFooterNote) }
    var permissionGrantedLocal by remember(hasBluetoothPermissions) { mutableStateOf(hasBluetoothPermissions) }

    val requiredPermissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            emptyArray()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allGranted = grants.values.all { it }
        permissionGrantedLocal = allGranted
        if (allGranted) {
            onRefreshPrinters()
        }
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPrinters()
    }

    LaunchedEffect(permissionGrantedLocal) {
        if (permissionGrantedLocal && isBluetoothSupported) {
            onRefreshPrinters()
        }
    }

    val draftConfig = PrinterConfig(
        pairedDeviceName = selectedName,
        pairedDeviceAddress = selectedAddress,
        paperWidth = paperWidth,
        autoPrintOnSave = autoPrintOnSave,
        printStoreHeader = printStoreHeader
    )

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Print,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Atur Alat Cetak Struk",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Sambungkan alat cetak struk tanpa kabel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !permissionGrantedLocal) {
                            permissionLauncher.launch(requiredPermissions)
                        } else {
                            onRefreshPrinters()
                        }
                    },
                    enabled = !isScanning
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Cari ulang alat cetak"
                    )
                }
            }

            // Friendly step-by-step guide
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "1. Nyalakan Bluetooth & alat cetak struk",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "2. Pilih nama alat cetak di bawah",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "3. Pilih ukuran kertas",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Bluetooth Status / Permission Banners
            if (!isBluetoothSupported) {
                StatusBanner(
                    text = "HP ini tidak mendukung Bluetooth, jadi alat cetak tanpa kabel belum bisa dipakai.",
                    bgColor = if (isDark) Color(0xFF641515) else LossRedContainer,
                    fgColor = if (isDark) Color(0xFFFFDAD6) else LossRed,
                    isWarning = true
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !permissionGrantedLocal) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF4D3400) else WarningAmberContainer,
                    border = BorderStroke(
                        1.dp,
                        (if (isDark) Color(0xFFFFDF9E) else WarningAmber).copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bluetooth,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFFDF9E) else WarningAmber
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Perlu Izin Bluetooth",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFFFDF9E) else WarningAmber
                            )
                            Text(
                                text = "Izinkan aplikasi melihat alat cetak struk di sekitar HP Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDark) Color(0xFFFFDF9E) else WarningAmber
                            )
                        }
                        Button(onClick = { permissionLauncher.launch(requiredPermissions) }) {
                            Text("Izinkan")
                        }
                    }
                }
            } else if (!isBluetoothEnabled) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF4D3400) else WarningAmberContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BluetoothDisabled,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFFDF9E) else WarningAmber
                        )
                        Text(
                            text = "Bluetooth belum menyala. Nyalakan dulu untuk memilih alat cetak.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFFFDF9E) else WarningAmber,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                                }
                            }
                        ) {
                            Text("Nyalakan")
                        }
                    }
                }
            }

            // Bonded Devices List
            Text(
                text = "Pilih Nama Alat Cetak",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (isScanning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Mencari alat cetak di sekitar...", style = MaterialTheme.typography.bodySmall)
                }
            } else if (bondedPrinters.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = if (selectedAddress.isNotBlank()) {
                            "Alat cetak tersimpan: ${selectedName.ifBlank { selectedAddress }}. Jika ingin ganti, sambungkan alat cetak baru lewat Pengaturan Bluetooth HP."
                        } else {
                            "Belum ada alat cetak yang tersambung. Sambungkan dulu di Pengaturan Bluetooth HP, lalu tekan tombol muat ulang di kanan atas."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bondedPrinters, key = { it.address }) { device ->
                        val isSelected = selectedAddress.equals(device.address, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedName = device.name
                                    selectedAddress = device.address
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Print,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.name.ifBlank { "Alat Cetak Struk" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = device.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Terpilih",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Paper Width Toggle
            Text(
                text = "Pilih Ukuran Kertas",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaperWidth.entries.forEach { width ->
                    val labelText = when (width) {
                        PaperWidth.MM_58 -> "Kertas Kecil (58mm)"
                        PaperWidth.MM_80 -> "Kertas Lebar (80mm)"
                    }
                    FilterChip(
                        selected = paperWidth == width,
                        onClick = { paperWidth = width },
                        label = { Text(labelText, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Print Options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tulis nama toko di atas struk",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Menampilkan nama, alamat, dan nomor HP usaha.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = printStoreHeader,
                    onCheckedChange = { printStoreHeader = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cetak otomatis setelah simpan",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Langsung tawarkan cetak struk setiap selesai mencatat jualan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoPrintOnSave,
                    onCheckedChange = { autoPrintOnSave = it }
                )
            }

            OutlinedTextField(
                value = footerNote,
                onValueChange = { footerNote = it },
                label = { Text("Pesan di Bawah Struk (Opsional)") },
                placeholder = { Text("Terima kasih sudah memesan!") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Inline status feedback
            statusMessage?.let { message ->
                StatusBanner(
                    text = message,
                    bgColor = when {
                        statusIsError && isDark -> Color(0xFF641515)
                        statusIsError -> LossRedContainer
                        isDark -> Color(0xFF144224)
                        else -> ProfitGreenContainer
                    },
                    fgColor = when {
                        statusIsError && isDark -> Color(0xFFFFDAD6)
                        statusIsError -> LossRed
                        isDark -> Color(0xFFA7F0BA)
                        else -> ProfitGreen
                    },
                    isWarning = statusIsError
                )
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onTestPrint(draftConfig, footerNote) },
                    enabled = selectedAddress.isNotBlank() && !isTestingPrint,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isTestingPrint) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Coba Cetak")
                }

                Button(
                    onClick = { onSavePrinter(draftConfig, footerNote) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Simpan Alat Cetak")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun StatusBanner(
    text: String,
    bgColor: Color,
    fgColor: Color,
    isWarning: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = if (isWarning) BorderStroke(1.dp, fgColor.copy(alpha = 0.35f)) else null
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = fgColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(12.dp)
        )
    }
}
