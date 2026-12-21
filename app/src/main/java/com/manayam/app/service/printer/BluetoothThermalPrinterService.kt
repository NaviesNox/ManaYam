package com.manayam.app.service.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.manayam.app.core.model.BluetoothDeviceInfo
import com.manayam.app.core.model.FinancialReportSummary
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.PaperWidth
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.core.repository.ThermalPrinterService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

class BluetoothThermalPrinterService(
    private val context: Context
) : ThermalPrinterService {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter

    private val printMutex = Mutex()

    override fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    @SuppressLint("MissingPermission")
    override fun isBluetoothEnabled(): Boolean {
        val adapter = bluetoothAdapter ?: return false
        return try {
            adapter.isEnabled
        } catch (_: SecurityException) {
            false
        }
    }

    override fun hasBluetoothPermissions(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            Manifest.permission.BLUETOOTH
        }
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun hasScanPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_SCAN
        } else {
            Manifest.permission.BLUETOOTH_ADMIN
        }
        return ContextCompat.checkSelfPermission(context, permission) ==
            PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    override suspend fun getBondedPrinters(): Result<List<BluetoothDeviceInfo>> =
        withContext(Dispatchers.IO) {
            val adapter = bluetoothAdapter
                ?: return@withContext Result.failure(
                    IllegalStateException("HP ini tidak punya fitur Bluetooth, jadi belum bisa sambung ke alat cetak.")
                )
            if (!hasBluetoothPermissions()) {
                return@withContext Result.failure(
                    SecurityException(
                        "Aplikasi belum boleh memakai Bluetooth. Tekan Izinkan saat diminta, atau buka Pengaturan HP > Aplikasi > ManaYam > Izin > Perangkat di sekitar."
                    )
                )
            }
            if (!isBluetoothEnabled()) {
                return@withContext Result.failure(
                    IllegalStateException("Bluetooth HP belum menyala. Nyalakan dulu di Pengaturan HP lalu coba lagi.")
                )
            }

            try {
                val devices = adapter.bondedDevices
                    .orEmpty()
                    .map { device ->
                        val safeName = try {
                            device.name?.takeIf { it.isNotBlank() } ?: "Alat Cetak Bluetooth"
                        } catch (_: SecurityException) {
                            "Alat Cetak Bluetooth"
                        }
                        BluetoothDeviceInfo(
                            name = safeName,
                            address = device.address,
                            isBonded = true
                        )
                    }
                    .sortedBy { it.name.lowercase() }
                Result.success(devices)
            } catch (e: SecurityException) {
                Result.failure(
                    SecurityException(
                        "Izin Bluetooth belum aktif. Buka Pengaturan HP > Aplikasi > ManaYam > Izin, lalu aktifkan Perangkat di sekitar.",
                        e
                    )
                )
            } catch (e: Exception) {
                Result.failure(
                    IOException(
                        "Belum bisa melihat daftar alat cetak. Nyalakan ulang Bluetooth HP lalu coba lagi.",
                        e
                    )
                )
            }
        }

    override suspend fun printOrderReceipt(
        order: OrderDetail,
        storeProfile: StoreProfile,
        config: PrinterConfig
    ): Result<Unit> {
        val bytes = EscPosFormatter.buildReceiptBytes(
            order = order,
            storeProfile = storeProfile,
            paperWidth = config.paperWidth,
            printStoreHeader = config.printStoreHeader
        )
        return sendBytes(config, bytes)
    }

    override suspend fun printKitchenTicket(
        order: OrderDetail,
        config: PrinterConfig
    ): Result<Unit> {
        val bytes = EscPosFormatter.buildKitchenTicketBytes(
            order = order,
            paperWidth = config.paperWidth
        )
        return sendBytes(config, bytes)
    }

    override suspend fun printDailySummary(
        report: FinancialReportSummary,
        storeProfile: StoreProfile,
        config: PrinterConfig
    ): Result<Unit> {
        val bytes = EscPosFormatter.buildDailySummaryBytes(
            report = report,
            storeProfile = storeProfile,
            paperWidth = config.paperWidth,
            printStoreHeader = config.printStoreHeader
        )
        return sendBytes(config, bytes)
    }

    override suspend fun printTestPage(
        storeProfile: StoreProfile,
        config: PrinterConfig
    ): Result<Unit> {
        val bytes = EscPosFormatter.buildTestPageBytes(
            storeProfile = storeProfile,
            paperWidth = config.paperWidth
        )
        return sendBytes(config, bytes)
    }

    override fun formatReceiptPreviewText(
        order: OrderDetail,
        storeProfile: StoreProfile,
        paperWidth: PaperWidth
    ): String {
        return EscPosFormatter.formatReceiptText(
            order = order,
            storeProfile = storeProfile,
            paperWidth = paperWidth
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendBytes(
        config: PrinterConfig,
        payload: ByteArray
    ): Result<Unit> = printMutex.withLock {
        withContext(Dispatchers.IO) {
            val adapter = bluetoothAdapter
                ?: return@withContext Result.failure(
                    IllegalStateException("HP ini tidak punya fitur Bluetooth, jadi belum bisa sambung ke alat cetak.")
                )
            if (!hasBluetoothPermissions()) {
                return@withContext Result.failure(
                    SecurityException(
                        "Aplikasi belum boleh memakai Bluetooth. Buka Pengaturan HP > Aplikasi > ManaYam > Izin, lalu aktifkan Perangkat di sekitar."
                    )
                )
            }
            if (!isBluetoothEnabled()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Bluetooth HP belum menyala. Nyalakan dulu di Pengaturan HP lalu coba cetak lagi."
                    )
                )
            }
            val address = config.pairedDeviceAddress.trim()
            if (address.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Alat cetak belum dipilih. Buka Pengaturan > Atur Alat Cetak, lalu pilih alat cetak Anda."
                    )
                )
            }
            if (!BluetoothAdapter.checkBluetoothAddress(address)) {
                return@withContext Result.failure(
                    IllegalArgumentException(
                        "Sambungan alat cetak bermasalah. Buka Pengaturan > Atur Alat Cetak lalu pilih ulang alat cetak Anda."
                    )
                )
            }

            val device: BluetoothDevice = try {
                adapter.bondedDevices
                    ?.firstOrNull { it.address.equals(address, ignoreCase = true) }
                    ?: return@withContext Result.failure(
                        IOException(
                            "Alat cetak \"${config.pairedDeviceName.ifBlank { address }}\" belum disambungkan ke HP ini. Sambungkan dulu lewat Pengaturan Bluetooth HP lalu coba lagi."
                        )
                    )
            } catch (e: SecurityException) {
                return@withContext Result.failure(
                    SecurityException("Izin Bluetooth belum aktif saat mencari alat cetak. Aktifkan dulu di Pengaturan HP lalu coba lagi.", e)
                )
            }

            if (hasScanPermission()) {
                runCatching {
                    if (adapter.isDiscovering) adapter.cancelDiscovery()
                }
            }

            var socket: BluetoothSocket? = null
            val timedOut = AtomicBoolean(false)
            try {
                socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                val activeSocket = socket

                coroutineScope {
                    val watchdog = launch {
                        delay(CONNECT_TIMEOUT_MS)
                        timedOut.set(true)
                        runCatching { activeSocket.close() }
                    }
                    try {
                        activeSocket.connect()
                    } finally {
                        watchdog.cancel()
                    }
                }

                val out = activeSocket.outputStream
                var offset = 0
                while (offset < payload.size) {
                    val chunkSize = minOf(WRITE_CHUNK_SIZE, payload.size - offset)
                    out.write(payload, offset, chunkSize)
                    out.flush()
                    offset += chunkSize
                    if (offset < payload.size) {
                        delay(CHUNK_WRITE_DELAY_MS)
                    }
                }
                delay(POST_WRITE_DRAIN_DELAY_MS)
                Result.success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (se: SecurityException) {
                Result.failure(
                    SecurityException(
                        "Izin Bluetooth belum aktif saat menyambung ke alat cetak. Aktifkan dulu di Pengaturan HP lalu coba lagi.",
                        se
                    )
                )
            } catch (io: IOException) {
                val printerLabel = config.pairedDeviceName.ifBlank { address }
                val message = if (timedOut.get()) {
                    "Waktu menyambung ke alat cetak \"$printerLabel\" habis. Pastikan alat cetak menyala, baterai cukup, dan dekat dengan HP lalu coba lagi."
                } else {
                    "Belum bisa terhubung ke alat cetak \"$printerLabel\". Pastikan alat cetak menyala, kertas terpasang, dan tidak sedang dipakai HP lain."
                }
                Result.failure(IOException(message, io))
            } catch (e: Exception) {
                Result.failure(
                    IOException(
                        "Gagal mencetak ke alat cetak. Pastikan alat cetak menyala dan dekat dengan HP lalu coba lagi.",
                        e
                    )
                )
            } finally {
                runCatching { socket?.outputStream?.close() }
                runCatching { socket?.close() }
            }
        }
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        const val CONNECT_TIMEOUT_MS: Long = 10_000L
        private const val WRITE_CHUNK_SIZE: Int = 512
        private const val CHUNK_WRITE_DELAY_MS: Long = 15L
        private const val POST_WRITE_DRAIN_DELAY_MS: Long = 250L
    }
}
