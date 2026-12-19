package com.manayam.app.data.repository

import com.manayam.app.core.model.AppThemeMode
import com.manayam.app.core.model.PrinterConfig
import com.manayam.app.core.model.StoreProfile
import com.manayam.app.data.local.entity.ExpenseEntity
import com.manayam.app.data.local.entity.MenuAddonEntity
import com.manayam.app.data.local.entity.MenuCategoryEntity
import com.manayam.app.data.local.entity.MenuChannelPriceEntity
import com.manayam.app.data.local.entity.MenuItemEntity
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity
import com.manayam.app.data.local.entity.OrderEntity
import com.manayam.app.data.local.entity.OrderItemEntity
import com.manayam.app.data.local.entity.OrderPaymentEntity
import com.manayam.app.data.local.entity.SalesChannelEntity
import com.manayam.app.data.local.entity.StockItemEntity
import com.manayam.app.data.local.entity.StockMovementEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ManaYamBackupPayload(
    val schemaVersion: Int,
    val createdAtMillis: Long,
    val appVersion: String = "1.0.0",
    val channels: List<SalesChannelEntity> = emptyList(),
    val categories: List<MenuCategoryEntity> = emptyList(),
    val menuItems: List<MenuItemEntity> = emptyList(),
    val menuChannelPrices: List<MenuChannelPriceEntity> = emptyList(),
    val menuAddons: List<MenuAddonEntity> = emptyList(),
    val stockItems: List<StockItemEntity> = emptyList(),
    val menuRecipeLinks: List<MenuRecipeLinkEntity> = emptyList(),
    val stockMovements: List<StockMovementEntity> = emptyList(),
    val orders: List<OrderEntity> = emptyList(),
    val orderItems: List<OrderItemEntity> = emptyList(),
    val orderPayments: List<OrderPaymentEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val storeProfile: StoreProfile = StoreProfile(),
    val printerConfig: PrinterConfig = PrinterConfig(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 1
    }
}

object BackupJsonCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(payload: ManaYamBackupPayload): String {
        return json.encodeToString(payload)
    }

    fun decodeAndValidate(rawJson: String): Result<ManaYamBackupPayload> {
        if (rawJson.isBlank()) {
            return Result.failure(IllegalArgumentException("File backup kosong."))
        }
        return runCatching {
            val payload = json.decodeFromString<ManaYamBackupPayload>(rawJson)
            require(payload.schemaVersion in 1..ManaYamBackupPayload.CURRENT_SCHEMA_VERSION) {
                "Versi skema backup tidak didukung: v${payload.schemaVersion} (maksimal v${ManaYamBackupPayload.CURRENT_SCHEMA_VERSION})."
            }
            require(payload.createdAtMillis > 0L) {
                "Timestamp backup tidak valid."
            }
            payload
        }
    }
}
