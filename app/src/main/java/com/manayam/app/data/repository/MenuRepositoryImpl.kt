package com.manayam.app.data.repository

import androidx.room.withTransaction
import com.manayam.app.core.model.MenuCategory
import com.manayam.app.core.model.MenuItem
import com.manayam.app.core.repository.MenuRepository
import com.manayam.app.data.local.ManaYamDatabase
import com.manayam.app.data.local.entity.MenuChannelPriceEntity
import com.manayam.app.data.local.entity.MenuItemEntity
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity
import com.manayam.app.data.mapper.EntityMappers.toDomain
import com.manayam.app.data.mapper.EntityMappers.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class MenuRepositoryImpl(
    private val database: ManaYamDatabase
) : MenuRepository {

    private val menuDao = database.menuDao()
    private val channelDao = database.channelDao()
    private val stockDao = database.stockDao()

    override fun observeCategories(includeInactive: Boolean): Flow<List<MenuCategory>> {
        return menuDao.observeCategories(includeInactive).map { categories ->
            categories.map { it.toDomain() }
        }
    }

    override suspend fun upsertCategory(category: MenuCategory): Long {
        val entity = category.toEntity()
        require(entity.name.isNotBlank()) { "Nama kelompok menu wajib diisi dulu." }
        return if (entity.id == 0L) {
            menuDao.insertCategory(entity)
        } else {
            menuDao.updateCategory(entity)
            entity.id
        }
    }

    override suspend fun deleteCategory(categoryId: Long) {
        menuDao.deleteCategory(categoryId)
    }

    override fun observeMenuItems(
        categoryId: Long?,
        query: String,
        includeInactive: Boolean
    ): Flow<List<MenuItem>> {
        val normalizedQuery = query.trim().lowercase()
        return combine(
            menuDao.observeMenuItems(categoryId, includeInactive),
            menuDao.observeCategories(includeInactive = true),
            menuDao.observeAllChannelPrices(),
            menuDao.observeAllAddons(),
            combine(
                menuDao.observeAllRecipeLinks(),
                stockDao.observeAllStockItemsRaw()
            ) { recipes, stocks -> recipes to stocks }
        ) { items, categories, prices, addons, (recipes, stocks) ->
            val categoryNames = categories.associate { it.id to it.name }
            val pricesByMenu = prices.groupBy { it.menuItemId }
            val addonsByMenu = addons.groupBy { it.menuItemId }
            val recipesByMenu = recipes.groupBy { it.menuItemId }
            val stocksById = stocks.associateBy { it.id }

            items.map { entity ->
                entity.toDomain(
                    categoryName = entity.categoryId?.let { categoryNames[it] }.orEmpty(),
                    channelPrices = pricesByMenu[entity.id].orEmpty(),
                    addons = addonsByMenu[entity.id].orEmpty(),
                    recipeLinks = recipesByMenu[entity.id].orEmpty(),
                    stockItemsById = stocksById
                )
            }.filter { menu ->
                if (normalizedQuery.isEmpty()) {
                    true
                } else {
                    menu.name.lowercase().contains(normalizedQuery) ||
                        menu.sku.lowercase().contains(normalizedQuery) ||
                        menu.description.lowercase().contains(normalizedQuery) ||
                        menu.packageContents.lowercase().contains(normalizedQuery) ||
                        menu.categoryName.lowercase().contains(normalizedQuery)
                }
            }
        }
    }

    override suspend fun getMenuItemById(id: Long): MenuItem? {
        val entity = menuDao.getMenuItemById(id) ?: return null
        val categoryName = entity.categoryId?.let { menuDao.getCategoryById(it)?.name }.orEmpty()
        val prices = menuDao.getChannelPricesForMenu(id)
        val addons = menuDao.getAddonsForMenu(id)
        val recipes = menuDao.getRecipeLinksForMenu(id)
        val stocksById = stockDao.getAllStockItems().associateBy { it.id }
        return entity.toDomain(
            categoryName = categoryName,
            channelPrices = prices,
            addons = addons,
            recipeLinks = recipes,
            stockItemsById = stocksById
        )
    }

    override suspend fun upsertMenuItem(item: MenuItem): Long {
        val trimmedName = item.name.trim()
        require(trimmedName.isNotBlank()) { "Nama menu wajib diisi dulu." }
        val now = System.currentTimeMillis()

        return database.withTransaction {
            val entity = MenuItemEntity(
                id = item.id,
                categoryId = item.categoryId,
                sku = item.sku.trim(),
                name = trimmedName,
                description = item.description.trim(),
                isPackage = item.isPackage,
                packageContents = item.packageContents.trim(),
                basePrice = item.basePrice.coerceAtLeast(0L),
                hppCost = item.hppCost.coerceAtLeast(0L),
                isActive = item.isActive,
                updatedAt = now
            )

            val menuId = if (entity.id == 0L) {
                menuDao.insertMenuItem(entity)
            } else {
                menuDao.updateMenuItem(entity)
                entity.id
            }

            // Sync per-channel selling prices
            menuDao.deleteChannelPricesForMenu(menuId)
            val allChannels = channelDao.getChannels(includeInactive = true)
            val channelsByCode = allChannels.associateBy { it.code.uppercase() }
            val channelsById = allChannels.associateBy { it.id.toString() }
            val priceEntities = item.channelPrices.entries
                .mapNotNull { (rawKey, rawPrice) ->
                    val normalizedKey = rawKey.trim().uppercase()
                    val channel = channelsByCode[normalizedKey] ?: channelsById[rawKey.trim()]
                        ?: return@mapNotNull null
                    MenuChannelPriceEntity(
                        id = 0L,
                        menuItemId = menuId,
                        channelId = channel.id,
                        channelCode = channel.code.uppercase(),
                        price = rawPrice.coerceAtLeast(0L)
                    )
                }
                .distinctBy { it.channelId }
            if (priceEntities.isNotEmpty()) {
                menuDao.insertChannelPrices(priceEntities)
            }

            // Sync add-ons
            menuDao.deleteAddonsForMenu(menuId)
            val addonEntities = item.addons
                .filter { it.name.isNotBlank() }
                .map { addon ->
                    addon.toEntity(menuItemIdOverride = menuId).copy(id = 0L)
                }
            if (addonEntities.isNotEmpty()) {
                menuDao.insertAddons(addonEntities)
            }

            // Sync recipe links
            menuDao.deleteRecipeLinksForMenu(menuId)
            val existingStockIds = stockDao.getAllStockItems().mapTo(mutableSetOf()) { it.id }
            val recipeEntities = item.recipeLinks
                .filter { it.quantityRequired > 0.0 && it.stockItemId in existingStockIds }
                .distinctBy { it.stockItemId }
                .map { link ->
                    MenuRecipeLinkEntity(
                        id = 0L,
                        menuItemId = menuId,
                        stockItemId = link.stockItemId,
                        quantityRequired = link.quantityRequired
                    )
                }
            if (recipeEntities.isNotEmpty()) {
                menuDao.insertRecipeLinks(recipeEntities)
            }

            menuId
        }
    }

    override suspend fun setMenuItemActive(id: Long, isActive: Boolean) {
        menuDao.setMenuItemActive(id, isActive, System.currentTimeMillis())
    }

    override suspend fun deleteMenuItem(id: Long) {
        menuDao.deleteMenuItem(id)
    }
}
