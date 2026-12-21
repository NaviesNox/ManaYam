package com.manayam.app.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.manayam.app.core.model.BackupMetadata
import com.manayam.app.core.repository.BackupRepository
import com.manayam.app.core.repository.PreferencesRepository
import com.manayam.app.data.local.ManaYamDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class BackupRepositoryImpl(
    private val context: Context,
    private val database: ManaYamDatabase,
    private val preferencesRepository: PreferencesRepository,
    private val appVersion: String = "1.0.0"
) : BackupRepository {

    private val channelDao = database.channelDao()
    private val menuDao = database.menuDao()
    private val stockDao = database.stockDao()
    private val orderDao = database.orderDao()
    private val expenseDao = database.expenseDao()

    private val fileNameFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")

    override suspend fun exportBackupJson(): String {
        val now = System.currentTimeMillis()
        val payload = ManaYamBackupPayload(
            schemaVersion = ManaYamBackupPayload.CURRENT_SCHEMA_VERSION,
            createdAtMillis = now,
            appVersion = appVersion,
            channels = channelDao.getAllForBackup(),
            categories = menuDao.getAllCategories(),
            menuItems = menuDao.getAllMenuItems(),
            menuChannelPrices = menuDao.getAllChannelPrices(),
            menuAddons = menuDao.getAllAddons(),
            stockItems = stockDao.getAllStockItems(),
            menuRecipeLinks = menuDao.getAllRecipeLinks(),
            stockMovements = stockDao.getAllMovements(),
            orders = orderDao.getAllOrders(),
            orderItems = orderDao.getAllOrderItems(),
            orderPayments = orderDao.getAllOrderPayments(),
            expenses = expenseDao.getAllExpenses(),
            storeProfile = preferencesRepository.getStoreProfile(),
            printerConfig = preferencesRepository.getPrinterConfig(),
            themeMode = preferencesRepository.themeMode.first()
        )
        return BackupJsonCodec.encode(payload)
    }

    override suspend fun exportBackupToFile(): File {
        val jsonText = exportBackupJson()
        val backupDir = File(context.applicationContext.filesDir, "backups").apply {
            if (!exists()) mkdirs()
        }
        val stamp = Instant.ofEpochMilli(System.currentTimeMillis())
            .atZone(ZoneId.systemDefault())
            .format(fileNameFormatter)
        val outFile = File(backupDir, "manayam_backup_$stamp.json")
        outFile.writeText(jsonText, Charsets.UTF_8)
        return outFile
    }

    override suspend fun importBackupJson(
        jsonPayload: String,
        clearExisting: Boolean
    ): Result<BackupMetadata> {
        val payload = BackupJsonCodec.decodeAndValidate(jsonPayload)
            .getOrElse { return Result.failure(it) }

        return try {
            database.withTransaction {
                if (clearExisting) {
                    // Delete child tables before parents to satisfy foreign key constraints.
                    expenseDao.deleteAll()
                    stockDao.deleteAllMovements()
                    orderDao.deleteAllPayments()
                    orderDao.deleteAllOrderItems()
                    orderDao.deleteAllOrders()
                    menuDao.deleteAllRecipeLinks()
                    menuDao.deleteAllAddons()
                    menuDao.deleteAllChannelPrices()
                    menuDao.deleteAllMenuItems()
                    menuDao.deleteAllCategories()
                    stockDao.deleteAllStockItems()
                    channelDao.deleteAll()
                }

                // Insert parent tables before children to satisfy foreign key constraints.
                if (payload.channels.isNotEmpty()) channelDao.insertAllReplace(payload.channels)
                if (payload.categories.isNotEmpty()) menuDao.insertCategoriesReplace(payload.categories)
                if (payload.stockItems.isNotEmpty()) stockDao.insertStockItemsReplace(payload.stockItems)
                if (payload.menuItems.isNotEmpty()) menuDao.insertMenuItemsReplace(payload.menuItems)
                if (payload.menuChannelPrices.isNotEmpty()) menuDao.insertChannelPrices(payload.menuChannelPrices)
                if (payload.menuAddons.isNotEmpty()) menuDao.insertAddons(payload.menuAddons)
                if (payload.menuRecipeLinks.isNotEmpty()) menuDao.insertRecipeLinks(payload.menuRecipeLinks)
                if (payload.orders.isNotEmpty()) orderDao.insertOrdersReplace(payload.orders)
                if (payload.orderItems.isNotEmpty()) orderDao.insertOrderItems(payload.orderItems)
                if (payload.orderPayments.isNotEmpty()) orderDao.insertPaymentsReplace(payload.orderPayments)
                if (payload.stockMovements.isNotEmpty()) stockDao.insertMovementsReplace(payload.stockMovements)
                if (payload.expenses.isNotEmpty()) expenseDao.insertAllReplace(payload.expenses)
            }

            preferencesRepository.updateStoreProfile(payload.storeProfile)
            preferencesRepository.updatePrinterConfig(payload.printerConfig)
            preferencesRepository.setThemeMode(payload.themeMode)

            Result.success(
                BackupMetadata(
                    createdAtMillis = payload.createdAtMillis,
                    appVersion = payload.appVersion,
                    channelCount = payload.channels.size,
                    menuCount = payload.menuItems.size,
                    stockCount = payload.stockItems.size,
                    orderCount = payload.orders.size,
                    expenseCount = payload.expenses.size
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Gagal mengembalikan data dari file cadangan. Pastikan ruang penyimpanan HP cukup dan file cadangan tidak rusak, lalu coba lagi.",
                    e
                )
            )
        }
    }
}
