package com.manayam.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.manayam.app.BuildConfig
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.repository.BackupRepository
import com.manayam.app.core.repository.ChannelRepository
import com.manayam.app.core.repository.ExpenseRepository
import com.manayam.app.core.repository.InventoryRepository
import com.manayam.app.core.repository.MenuRepository
import com.manayam.app.core.repository.OrderRepository
import com.manayam.app.core.repository.PreferencesRepository
import com.manayam.app.core.repository.ReportRepository
import com.manayam.app.data.local.ManaYamDatabase
import com.manayam.app.data.preferences.PinLockManager
import com.manayam.app.data.preferences.PreferencesRepositoryImpl
import com.manayam.app.data.preferences.manaYamDataStore
import com.manayam.app.data.repository.BackupRepositoryImpl
import com.manayam.app.data.repository.ChannelRepositoryImpl
import com.manayam.app.data.repository.ExpenseRepositoryImpl
import com.manayam.app.data.repository.InventoryRepositoryImpl
import com.manayam.app.data.repository.MenuRepositoryImpl
import com.manayam.app.data.repository.OrderRepositoryImpl
import com.manayam.app.data.repository.ReportRepositoryImpl
import com.manayam.app.service.export.DefaultDocumentExportService
import com.manayam.app.service.printer.BluetoothThermalPrinterService

class AppContainer(context: Context) {

    private val appContext: Context = context.applicationContext

    val database: ManaYamDatabase by lazy {
        ManaYamDatabase.getInstance(appContext)
    }

    val dataStore: DataStore<Preferences> by lazy {
        appContext.manaYamDataStore
    }

    val preferencesRepository: PreferencesRepository by lazy {
        PreferencesRepositoryImpl(dataStore)
    }

    val pinLockManager: PinLockManager by lazy {
        PinLockManager(dataStore)
    }

    val channelRepository: ChannelRepository by lazy {
        ChannelRepositoryImpl(database.channelDao())
    }

    val menuRepository: MenuRepository by lazy {
        MenuRepositoryImpl(database)
    }

    val inventoryRepository: InventoryRepository by lazy {
        InventoryRepositoryImpl(database)
    }

    val orderRepository: OrderRepository by lazy {
        OrderRepositoryImpl(database)
    }

    val expenseRepository: ExpenseRepository by lazy {
        ExpenseRepositoryImpl(database)
    }

    val reportRepository: ReportRepository by lazy {
        ReportRepositoryImpl(database)
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepositoryImpl(
            context = appContext,
            database = database,
            preferencesRepository = preferencesRepository,
            appVersion = BuildConfig.VERSION_NAME
        )
    }

    val documentExportService: DefaultDocumentExportService by lazy {
        DefaultDocumentExportService(appContext)
    }

    val thermalPrinterService: BluetoothThermalPrinterService by lazy {
        BluetoothThermalPrinterService(appContext)
    }

    /**
     * Generates a styled invoice PNG card and launches WhatsApp (or the system share chooser)
     * using the caller's Activity [context].
     */
    suspend fun shareOrderInvoicePng(
        context: Context,
        order: OrderDetail
    ): Result<Boolean> = runCatching {
        val profile = preferencesRepository.getStoreProfile()
        val pngFile = documentExportService.generateOrderInvoicePng(order, profile)
        val message = documentExportService.shareHelper.buildWhatsAppInvoiceMessage(order, profile)
        documentExportService.shareHelper.shareToWhatsApp(
            context = context,
            file = pngFile,
            mimeType = "image/png",
            phone = order.customerPhone,
            message = message
        )
    }
}
