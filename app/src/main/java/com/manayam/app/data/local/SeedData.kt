package com.manayam.app.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.manayam.app.core.model.ChannelType
import com.manayam.app.core.util.CommissionCalculator
import com.manayam.app.data.local.dao.ChannelDao
import com.manayam.app.data.local.entity.SalesChannelEntity

object SeedData {

    val defaultChannels: List<SalesChannelEntity> = listOf(
        SalesChannelEntity(
            code = "GOFOOD",
            name = "GoFood",
            type = ChannelType.ONLINE_PLATFORM,
            defaultCommissionPct = 20.0,
            colorHex = "#EE2737",
            isActive = true,
            isBuiltIn = true,
            sortOrder = 0
        ),
        SalesChannelEntity(
            code = "GRABFOOD",
            name = "GrabFood",
            type = ChannelType.ONLINE_PLATFORM,
            defaultCommissionPct = 20.0,
            colorHex = "#00B14F",
            isActive = true,
            isBuiltIn = true,
            sortOrder = 1
        ),
        SalesChannelEntity(
            code = "SHOPEEFOOD",
            name = "ShopeeFood",
            type = ChannelType.ONLINE_PLATFORM,
            defaultCommissionPct = 20.0,
            colorHex = "#EE4D2D",
            isActive = true,
            isBuiltIn = true,
            sortOrder = 2
        ),
        SalesChannelEntity(
            code = "WHATSAPP",
            name = "WhatsApp",
            type = ChannelType.DIRECT,
            defaultCommissionPct = 0.0,
            colorHex = "#1EBE57",
            isActive = true,
            isBuiltIn = true,
            sortOrder = 3
        ),
        SalesChannelEntity(
            code = "INSTAGRAM",
            name = "Instagram",
            type = ChannelType.DIRECT,
            defaultCommissionPct = 0.0,
            colorHex = "#C13584",
            isActive = true,
            isBuiltIn = true,
            sortOrder = 4
        ),
        SalesChannelEntity(
            code = "CATERING",
            name = "Katering Langsung",
            type = ChannelType.DIRECT,
            defaultCommissionPct = 0.0,
            colorHex = "#B86B00",
            isActive = true,
            isBuiltIn = true,
            sortOrder = 5
        ),
        SalesChannelEntity(
            code = "TAKEAWAY",
            name = "Ambil Sendiri",
            type = ChannelType.DIRECT,
            defaultCommissionPct = 0.0,
            colorHex = "#C84B11",
            isActive = true,
            isBuiltIn = true,
            sortOrder = 6
        )
    )

    /**
     * Idempotently inserts any missing default channels without overwriting user edits.
     */
    suspend fun ensureDefaultChannels(channelDao: ChannelDao) {
        channelDao.insertIgnore(defaultChannels)
    }

    /**
     * Synchronously seeds initial ManaYam channels, categories, stock items, menus, packages,
     * add-ons, channel prices, and recipe links on first database creation.
     */
    fun seedOnDatabaseCreate(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val channelIds = mutableMapOf<String, Long>()
            for (ch in defaultChannels) {
                val id = db.insert("sales_channels", SQLiteDatabase.CONFLICT_IGNORE, ContentValues().apply {
                    put("code", ch.code)
                    put("name", ch.name)
                    put("type", ch.type.name)
                    put("defaultCommissionPct", ch.defaultCommissionPct)
                    put("colorHex", ch.colorHex)
                    put("isActive", if (ch.isActive) 1 else 0)
                    put("isBuiltIn", if (ch.isBuiltIn) 1 else 0)
                    put("sortOrder", ch.sortOrder)
                })
                if (id > 0L) {
                    channelIds[ch.code] = id
                }
            }

            // Skip sample catalog/stock if already populated
            if (tableHasRows(db, "menu_categories") || tableHasRows(db, "menu_items") || tableHasRows(db, "stock_items")) {
                db.setTransactionSuccessful()
                return
            }

            val categoryNames = listOf(
                "Paket Nasi Box",
                "Ayam Bakar & Goreng",
                "Lauk Satuan",
                "Sambal & Tambahan",
                "Minuman"
            )
            val categoryIds = mutableMapOf<String, Long>()
            categoryNames.forEachIndexed { index, name ->
                val id = db.insert("menu_categories", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                    put("name", name)
                    put("sortOrder", index)
                    put("isActive", 1)
                })
                categoryIds[name] = id
            }

            data class SeedStock(val key: String, val name: String, val unit: String, val qty: Double, val minQty: Double, val cost: Long)
            val stockSeeds = listOf(
                SeedStock("ayam", "Ayam Potong", "potong", 60.0, 20.0, 8_500L),
                SeedStock("beras", "Beras Premium", "kg", 25.0, 8.0, 15_000L),
                SeedStock("box", "Box Nasi Katering", "kotak", 120.0, 40.0, 1_800L),
                SeedStock("sambal", "Sambal & Cup Saus", "cup", 90.0, 30.0, 1_000L),
                SeedStock("tahutempe", "Tahu & Tempe", "potong", 50.0, 15.0, 1_200L),
                SeedStock("lalapan", "Lalapan & Timun", "porsi", 40.0, 10.0, 1_500L),
                SeedStock("cup", "Cup Minuman + Tutup", "buah", 80.0, 25.0, 700L),
                SeedStock("bumbu", "Bumbu Marinasi Bakar", "porsi", 50.0, 15.0, 2_000L),
                SeedStock("airmineral", "Air Mineral Botol 330ml", "botol", 48.0, 24.0, 2_200L)
            )
            val stockIds = mutableMapOf<String, Long>()
            for (s in stockSeeds) {
                val id = db.insert("stock_items", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                    put("name", s.name)
                    put("unit", s.unit)
                    put("currentQty", s.qty)
                    put("minThresholdQty", s.minQty)
                    put("costPerUnit", s.cost)
                    put("isActive", 1)
                    put("updatedAt", now)
                })
                stockIds[s.key] = id
            }

            fun insertMenu(
                category: String,
                sku: String,
                name: String,
                description: String,
                isPackage: Boolean,
                packageContents: String,
                basePrice: Long,
                hppCost: Long,
                withOnlineMarkup: Boolean,
                addons: List<Triple<String, Long, Long>>,
                recipes: List<Pair<String, Double>>
            ) {
                val menuId = db.insert("menu_items", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                    put("categoryId", categoryIds[category])
                    put("sku", sku)
                    put("name", name)
                    put("description", description)
                    put("isPackage", if (isPackage) 1 else 0)
                    put("packageContents", packageContents)
                    put("basePrice", basePrice)
                    put("hppCost", hppCost)
                    put("isActive", 1)
                    put("updatedAt", now)
                })

                if (withOnlineMarkup) {
                    val onlineCodes = listOf("GOFOOD", "GRABFOOD", "SHOPEEFOOD")
                    for (code in onlineCodes) {
                        val chId = channelIds[code] ?: continue
                        val markedUp = CommissionCalculator.suggestMarkedUpPrice(
                            targetNetPrice = basePrice,
                            commissionPct = 20.0,
                            roundUpToNearest = 500L
                        )
                        db.insert("menu_channel_prices", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                            put("menuItemId", menuId)
                            put("channelId", chId)
                            put("channelCode", code)
                            put("price", markedUp)
                        })
                    }
                }

                for ((addonName, addonPrice, addonHpp) in addons) {
                    db.insert("menu_addons", SQLiteDatabase.CONFLICT_ABORT, ContentValues().apply {
                        put("menuItemId", menuId)
                        put("name", addonName)
                        put("price", addonPrice)
                        put("hppCost", addonHpp)
                        put("isAvailable", 1)
                    })
                }

                for ((stockKey, qtyReq) in recipes) {
                    val stId = stockIds[stockKey] ?: continue
                    db.insert("menu_recipe_links", SQLiteDatabase.CONFLICT_REPLACE, ContentValues().apply {
                        put("menuItemId", menuId)
                        put("stockItemId", stId)
                        put("quantityRequired", qtyReq)
                    })
                }
            }

            // Catering & Nasi Box Packages
            insertMenu(
                category = "Paket Nasi Box",
                sku = "PKT-ABM",
                name = "Paket Nasi Box Ayam Bakar Madu",
                description = "Paket lengkap nasi box untuk rapat, syukuran, atau makan siang harian.",
                isPackage = true,
                packageContents = "Nasi Putih, Ayam Bakar Madu, Tahu Tempe, Lalapan, Sambal Bajak, Air Mineral 330ml",
                basePrice = 25_000L,
                hppCost = 14_500L,
                withOnlineMarkup = true,
                addons = listOf(
                    Triple("Tambah Sambal Bajak", 3_000L, 1_000L),
                    Triple("Telur Balado", 5_000L, 2_500L),
                    Triple("Ganti Nasi Kuning", 3_000L, 1_000L)
                ),
                recipes = listOf(
                    "ayam" to 1.0,
                    "beras" to 0.12,
                    "box" to 1.0,
                    "sambal" to 1.0,
                    "tahutempe" to 1.0,
                    "lalapan" to 1.0,
                    "bumbu" to 1.0,
                    "airmineral" to 1.0
                )
            )

            insertMenu(
                category = "Paket Nasi Box",
                sku = "PKT-AGL",
                name = "Paket Nasi Box Ayam Goreng Lengkuas",
                description = "Ayam goreng berbumbu lengkuas renyah lengkap dengan nasi pulen dan sambal bawang.",
                isPackage = true,
                packageContents = "Nasi Putih, Ayam Goreng Lengkuas, Tahu Tempe, Lalapan, Sambal Bawang, Air Mineral 330ml",
                basePrice = 24_000L,
                hppCost = 13_800L,
                withOnlineMarkup = true,
                addons = listOf(
                    Triple("Tambah Serundeng Lengkuas", 3_000L, 900L),
                    Triple("Tambah Sambal Bawang", 3_000L, 1_000L),
                    Triple("Telur Dadar Garing", 5_000L, 2_200L)
                ),
                recipes = listOf(
                    "ayam" to 1.0,
                    "beras" to 0.12,
                    "box" to 1.0,
                    "sambal" to 1.0,
                    "tahutempe" to 1.0,
                    "lalapan" to 1.0,
                    "airmineral" to 1.0
                )
            )

            insertMenu(
                category = "Paket Nasi Box",
                sku = "PKT-TMP",
                name = "Paket Katering Tumpeng Mini",
                description = "Nasi kuning tumpeng mini spesial untuk acara kantor, ulang tahun, dan arisan.",
                isPackage = true,
                packageContents = "Nasi Kuning, Ayam Bakar Madu, Perkedel, Orek Tempe, Sambal Goreng Kentang, Lalapan",
                basePrice = 32_000L,
                hppCost = 18_500L,
                withOnlineMarkup = false,
                addons = listOf(
                    Triple("Kartu Ucapan Khusus", 2_000L, 500L),
                    Triple("Air Mineral 330ml", 3_000L, 2_200L)
                ),
                recipes = listOf(
                    "ayam" to 1.0,
                    "beras" to 0.15,
                    "box" to 1.0,
                    "sambal" to 1.0,
                    "tahutempe" to 1.0,
                    "lalapan" to 1.0,
                    "bumbu" to 1.0
                )
            )

            // Main Chicken Dishes
            insertMenu(
                category = "Ayam Bakar & Goreng",
                sku = "AYM-BKR",
                name = "Ayam Bakar Madu",
                description = "Ayam potong ungkep rempah dibakar dengan olesan madu gurih manis.",
                isPackage = false,
                packageContents = "",
                basePrice = 16_000L,
                hppCost = 9_500L,
                withOnlineMarkup = true,
                addons = listOf(
                    Triple("Nasi Putih", 5_000L, 1_800L),
                    Triple("Tambah Sambal Bajak", 3_000L, 1_000L)
                ),
                recipes = listOf(
                    "ayam" to 1.0,
                    "bumbu" to 1.0,
                    "sambal" to 1.0
                )
            )

            insertMenu(
                category = "Ayam Bakar & Goreng",
                sku = "AYM-GRG",
                name = "Ayam Goreng Lengkuas",
                description = "Ayam goreng gurih dengan taburan serundeng lengkuas harum.",
                isPackage = false,
                packageContents = "",
                basePrice = 15_000L,
                hppCost = 9_000L,
                withOnlineMarkup = true,
                addons = listOf(
                    Triple("Nasi Putih", 5_000L, 1_800L),
                    Triple("Tambah Sambal Bawang", 3_000L, 1_000L)
                ),
                recipes = listOf(
                    "ayam" to 1.0,
                    "sambal" to 1.0
                )
            )

            // Sides & Sambal
            insertMenu(
                category = "Lauk Satuan",
                sku = "LUK-TT",
                name = "Tahu & Tempe Goreng (2 potong)",
                description = "Tahu kuning dan tempe marinasi ketumbar goreng hangat.",
                isPackage = false,
                packageContents = "",
                basePrice = 6_000L,
                hppCost = 2_400L,
                withOnlineMarkup = true,
                addons = emptyList(),
                recipes = listOf("tahutempe" to 2.0)
            )

            insertMenu(
                category = "Sambal & Tambahan",
                sku = "SMB-BWG",
                name = "Sambal Bawang Tambahan",
                description = "Sambal bawang pedas segar racikan dapur ManaYam.",
                isPackage = false,
                packageContents = "",
                basePrice = 4_000L,
                hppCost = 1_200L,
                withOnlineMarkup = true,
                addons = emptyList(),
                recipes = listOf("sambal" to 1.0)
            )

            // Drinks
            insertMenu(
                category = "Minuman",
                sku = "MIN-ETH",
                name = "Es Teh Manis",
                description = "Teh melati seduh segar dengan gula asli.",
                isPackage = false,
                packageContents = "",
                basePrice = 6_000L,
                hppCost = 1_800L,
                withOnlineMarkup = true,
                addons = listOf(Triple("Es Sedikit / Kurang Manis", 0L, 0L)),
                recipes = listOf("cup" to 1.0)
            )

            insertMenu(
                category = "Minuman",
                sku = "MIN-JRK",
                name = "Es Jeruk Peras",
                description = "Jeruk peras asli segar kaya vitamin C.",
                isPackage = false,
                packageContents = "",
                basePrice = 8_000L,
                hppCost = 3_000L,
                withOnlineMarkup = true,
                addons = listOf(Triple("Gula Terpisah", 0L, 0L)),
                recipes = listOf("cup" to 1.0)
            )

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun tableHasRows(db: SupportSQLiteDatabase, tableName: String): Boolean {
        db.query("SELECT COUNT(*) FROM $tableName").use { cursor ->
            return cursor.moveToFirst() && cursor.getInt(0) > 0
        }
    }
}
