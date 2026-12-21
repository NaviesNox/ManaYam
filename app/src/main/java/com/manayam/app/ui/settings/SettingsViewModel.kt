package com.manayam.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.manayam.app.core.model.AppThemeMode
import com.manayam.app.core.model.BackupMetadata
import com.manayam.app.core.model.BluetoothDeviceInfo
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.repository.BackupRepository
import com.manayam.app.core.repository.ChannelRepository
import com.manayam.app.core.repository.PreferencesRepository
import com.manayam.app.core.repository.ThermalPrinterService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val storeProfile: StoreProfile = StoreProfile(),
    val printerConfig: PrinterConfig = PrinterConfig(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val channels: List<SalesChannel> = emptyList(),
    val bondedPrinters: List<BluetoothDeviceInfo> = emptyList(),
    val isScanningPrinters: Boolean = false,
    val isTestingPrint: Boolean = false,
    val printerStatusMessage: String? = null,
    val printerStatusIsError: Boolean = false,
    val isBackupBusy: Boolean = false,
    val lastBackupSummary: BackupMetadata? = null,
    val errorMessage: String? = null
)

sealed interface SettingsUiEvent {
    data class ShowMessage(val message: String) : SettingsUiEvent
}

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val channelRepository: ChannelRepository,
    private val backupRepository: BackupRepository,
    private val thermalPrinterService: ThermalPrinterService
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<SettingsUiEvent>()
    val events: SharedFlow<SettingsUiEvent> = _events.asSharedFlow()

    init {
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            combine(
                preferencesRepository.storeProfile,
                preferencesRepository.printerConfig,
                preferencesRepository.themeMode,
                channelRepository.observeChannels(includeInactive = true)
            ) { profile, printer, theme, channels ->
                Quad(profile, printer, theme, channels)
            }
                .catch { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.message ?: "Gagal memuat pengaturan.")
                    }
                }
                .collect { (profile, printer, theme, channels) ->
                    _uiState.update {
                        it.copy(
                            storeProfile = profile,
                            printerConfig = printer,
                            themeMode = theme,
                            channels = channels.sortedBy { ch -> ch.sortOrder },
                            errorMessage = null
                        )
                    }
                }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearPrinterStatus() {
        _uiState.update { it.copy(printerStatusMessage = null, printerStatusIsError = false) }
    }

    fun isBluetoothSupported(): Boolean = thermalPrinterService.isBluetoothSupported()
    fun isBluetoothEnabled(): Boolean = thermalPrinterService.isBluetoothEnabled()
    fun hasBluetoothPermissions(): Boolean = thermalPrinterService.hasBluetoothPermissions()

    fun saveStoreProfile(profile: StoreProfile) {
        viewModelScope.launch {
            runCatching {
                preferencesRepository.updateStoreProfile(
                    profile.copy(
                        storeName = profile.storeName.trim().ifBlank { "ManaYam" },
                        tagline = profile.tagline.trim(),
                        address = profile.address.trim(),
                        phone = profile.phone.trim(),
                        bankPaymentInfo = profile.bankPaymentInfo.trim(),
                        receiptFooterNote = profile.receiptFooterNote.trim()
                    )
                )
            }.onSuccess {
                _events.emit(SettingsUiEvent.ShowMessage("Data usaha & catatan nota berhasil disimpan."))
            }.onFailure { err ->
                _events.emit(SettingsUiEvent.ShowMessage(err.message ?: "Gagal menyimpan data usaha."))
            }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            runCatching {
                preferencesRepository.setThemeMode(mode)
            }.onFailure { err ->
                _events.emit(SettingsUiEvent.ShowMessage(err.message ?: "Gagal mengubah tampilan layar."))
            }
        }
    }

    fun setTrackPaymentStatus(enabled: Boolean) {
        viewModelScope.launch {
            runCatching {
                val current = preferencesRepository.getStoreProfile()
                preferencesRepository.updateStoreProfile(current.copy(trackPaymentStatus = enabled))
            }.onSuccess {
                val msg = if (enabled) {
                    "Pencatatan status pelunasan diaktifkan."
                } else {
                    "Pencatatan status pelunasan dinonaktifkan."
                }
                _events.emit(SettingsUiEvent.ShowMessage(msg))
            }.onFailure { err ->
                _events.emit(SettingsUiEvent.ShowMessage(err.message ?: "Gagal menyimpan pengaturan status pelunasan."))
            }
        }
    }

    fun saveChannel(channel: SalesChannel) {
        viewModelScope.launch {
            runCatching {
                val safeCode = channel.code.trim().uppercase()
                    .replace(Regex("[^A-Z0-9_]"), "_")
                    .ifBlank { "CH_${System.currentTimeMillis()}" }
                channelRepository.upsertChannel(
                    channel.copy(
                        code = safeCode,
                        name = channel.name.trim(),
                        defaultCommissionPct = channel.defaultCommissionPct.coerceIn(0.0, 99.0)
                    )
                )
            }.onSuccess {
                _events.emit(SettingsUiEvent.ShowMessage("Asal pesanan \"${channel.name}\" disimpan."))
            }.onFailure { err ->
                _events.emit(SettingsUiEvent.ShowMessage(err.message ?: "Gagal menyimpan asal pesanan."))
            }
        }
    }

    fun addCustomChannel(name: String, type: ChannelType, commissionPct: Double) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val code = trimmed.uppercase().replace(Regex("[^A-Z0-9]+"), "_").trim('_')
        val nextSort = (_uiState.value.channels.maxOfOrNull { it.sortOrder } ?: 0) + 1
        saveChannel(
            SalesChannel(
                code = code,
                name = trimmed,
                type = type,
                defaultCommissionPct = commissionPct.coerceIn(0.0, 99.0),
                colorHex = if (type == ChannelType.ONLINE_PLATFORM) "#EE4D2D" else "#059669",
                isActive = true,
                isBuiltIn = false,
                sortOrder = nextSort
            )
        )
    }

    fun toggleChannelActive(channel: SalesChannel, isActive: Boolean) {
        viewModelScope.launch {
            runCatching {
                channelRepository.setChannelActive(channel.id, isActive)
            }.onFailure { err ->
                _events.emit(SettingsUiEvent.ShowMessage(err.message ?: "Gagal mengubah status asal pesanan."))
            }
        }
    }

    fun refreshBondedPrinters() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isScanningPrinters = true,
                    printerStatusMessage = null,
                    printerStatusIsError = false
                )
            }
            thermalPrinterService.getBondedPrinters()
                .onSuccess { devices ->
                    _uiState.update {
                        it.copy(
                            bondedPrinters = devices,
                            isScanningPrinters = false,
                            printerStatusMessage = if (devices.isEmpty()) {
                                "Belum ada alat cetak yang tersambung ke HP."
                            } else {
                                "Ditemukan ${devices.size} alat cetak tersambung."
                            },
                            printerStatusIsError = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isScanningPrinters = false,
                            printerStatusMessage = err.message ?: "Gagal memeriksa alat cetak. Pastikan Bluetooth menyala.",
                            printerStatusIsError = true
                        )
                    }
                }
        }
    }

    fun savePrinterConfig(config: PrinterConfig, footerNote: String) {
        viewModelScope.launch {
            runCatching {
                preferencesRepository.updatePrinterConfig(config)
                val currentProfile = _uiState.value.storeProfile
                if (footerNote.trim() != currentProfile.receiptFooterNote.trim()) {
                    preferencesRepository.updateStoreProfile(
                        currentProfile.copy(receiptFooterNote = footerNote.trim())
                    )
                }
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        printerStatusMessage = "Pengaturan alat cetak disimpan.",
                        printerStatusIsError = false
                    )
                }
                _events.emit(SettingsUiEvent.ShowMessage("Pengaturan alat cetak berhasil disimpan."))
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        printerStatusMessage = err.message ?: "Gagal menyimpan pengaturan alat cetak.",
                        printerStatusIsError = true
                    )
                }
            }
        }
    }

    fun testPrint(config: PrinterConfig, footerNote: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTestingPrint = true,
                    printerStatusMessage = "Sedang mengirim halaman tes ke alat cetak...",
                    printerStatusIsError = false
                )
            }
            val profile = _uiState.value.storeProfile.copy(receiptFooterNote = footerNote.trim())
            thermalPrinterService.printTestPage(profile, config)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isTestingPrint = false,
                            printerStatusMessage = "Tes cetak berhasil dikirim! Cek kertas keluar.",
                            printerStatusIsError = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isTestingPrint = false,
                            printerStatusMessage = err.message ?: "Gagal mencetak tes. Pastikan alat cetak menyala & kertas terpasang.",
                            printerStatusIsError = true
                        )
                    }
                }
        }
    }

    suspend fun buildBackupJson(): String {
        return backupRepository.exportBackupJson()
    }

    fun onBackupExportCompleted(success: Boolean, error: String? = null) {
        viewModelScope.launch {
            if (success) {
                _events.emit(SettingsUiEvent.ShowMessage("Salinan cadangan data berhasil disimpan di HP."))
            } else {
                _events.emit(SettingsUiEvent.ShowMessage(error ?: "Gagal menyimpan cadangan data."))
            }
        }
    }

    fun restoreBackupJson(jsonPayload: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBackupBusy = true) }
            backupRepository.importBackupJson(jsonPayload = jsonPayload, clearExisting = true)
                .onSuccess { meta ->
                    _uiState.update {
                        it.copy(
                            isBackupBusy = false,
                            lastBackupSummary = meta
                        )
                    }
                    _events.emit(
                        SettingsUiEvent.ShowMessage(
                            "Data berhasil dipulihkan: ${meta.menuCount} menu, ${meta.orderCount} pesanan, ${meta.expenseCount} belanja."
                        )
                    )
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBackupBusy = false) }
                    _events.emit(
                        SettingsUiEvent.ShowMessage(
                            err.message ?: "File cadangan tidak bisa dibuka atau rusak. Pastikan memilih file cadangan ManaYam."
                        )
                    )
                }
        }
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    companion object {
        fun factory(
            preferencesRepository: PreferencesRepository,
            channelRepository: ChannelRepository,
            backupRepository: BackupRepository,
            thermalPrinterService: ThermalPrinterService
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                    return SettingsViewModel(
                        preferencesRepository = preferencesRepository,
                        channelRepository = channelRepository,
                        backupRepository = backupRepository,
                        thermalPrinterService = thermalPrinterService
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
