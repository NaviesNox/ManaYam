package com.manayam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.manayam.app.data.local.entity.MenuAddonEntity
import com.manayam.app.data.local.entity.MenuCategoryEntity
import com.manayam.app.data.local.entity.MenuChannelPriceEntity
import com.manayam.app.data.local.entity.MenuItemEntity
import com.manayam.app.data.local.entity.MenuRecipeLinkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuDao {
    // Categories
    @Query(
        """
        SELECT * FROM menu_categories
        WHERE (:includeInactive = 1 OR isActive = 1)
        ORDER BY sortOrder ASC, name ASC
        """
    )
    fun observeCategories(includeInactive: Boolean): Flow<List<MenuCategoryEntity>>

    @Query("SELECT * FROM menu_categories ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllCategories(): List<MenuCategoryEntity>

    @Query("SELECT * FROM menu_categories WHERE id = :id LIMIT 1")
    suspend fun getCategoryById(id: Long): MenuCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCategory(entity: MenuCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoriesReplace(entities: List<MenuCategoryEntity>)

    @Update
    suspend fun updateCategory(entity: MenuCategoryEntity)

    @Query("DELETE FROM menu_categories WHERE id = :id")
    suspend fun deleteCategory(id: Long)

    @Query("DELETE FROM menu_categories")
    suspend fun deleteAllCategories()

    // Menu Items
    @Query(
        """
        SELECT * FROM menu_items
        WHERE (:includeInactive = 1 OR isActive = 1)
          AND (:categoryId IS NULL OR categoryId = :categoryId)
        ORDER BY isPackage DESC, name ASC
        """
    )
    fun observeMenuItems(
        categoryId: Long?,
        includeInactive: Boolean
    ): Flow<List<MenuItemEntity>>

    @Query("SELECT * FROM menu_items ORDER BY id ASC")
    suspend fun getAllMenuItems(): List<MenuItemEntity>

    @Query("SELECT * FROM menu_items WHERE id = :id LIMIT 1")
    suspend fun getMenuItemById(id: Long): MenuItemEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMenuItem(entity: MenuItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenuItemsReplace(entities: List<MenuItemEntity>)

    @Update
    suspend fun updateMenuItem(entity: MenuItemEntity)

    @Query("UPDATE menu_items SET isActive = :isActive, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setMenuItemActive(id: Long, isActive: Boolean, updatedAt: Long)

    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun deleteMenuItem(id: Long)

    @Query("DELETE FROM menu_items")
    suspend fun deleteAllMenuItems()

    // Channel Prices
    @Query("SELECT * FROM menu_channel_prices")
    fun observeAllChannelPrices(): Flow<List<MenuChannelPriceEntity>>

    @Query("SELECT * FROM menu_channel_prices ORDER BY id ASC")
    suspend fun getAllChannelPrices(): List<MenuChannelPriceEntity>

    @Query("SELECT * FROM menu_channel_prices WHERE menuItemId = :menuItemId")
    suspend fun getChannelPricesForMenu(menuItemId: Long): List<MenuChannelPriceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannelPrices(entities: List<MenuChannelPriceEntity>)

    @Query("DELETE FROM menu_channel_prices WHERE menuItemId = :menuItemId")
    suspend fun deleteChannelPricesForMenu(menuItemId: Long)

    @Query("DELETE FROM menu_channel_prices")
    suspend fun deleteAllChannelPrices()

    // Add-ons
    @Query("SELECT * FROM menu_addons ORDER BY id ASC")
    fun observeAllAddons(): Flow<List<MenuAddonEntity>>

    @Query("SELECT * FROM menu_addons ORDER BY id ASC")
    suspend fun getAllAddons(): List<MenuAddonEntity>

    @Query("SELECT * FROM menu_addons WHERE menuItemId = :menuItemId ORDER BY id ASC")
    suspend fun getAddonsForMenu(menuItemId: Long): List<MenuAddonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddons(entities: List<MenuAddonEntity>)

    @Query("DELETE FROM menu_addons WHERE menuItemId = :menuItemId")
    suspend fun deleteAddonsForMenu(menuItemId: Long)

    @Query("DELETE FROM menu_addons")
    suspend fun deleteAllAddons()

    // Recipe links
    @Query("SELECT * FROM menu_recipe_links ORDER BY id ASC")
    fun observeAllRecipeLinks(): Flow<List<MenuRecipeLinkEntity>>

    @Query("SELECT * FROM menu_recipe_links ORDER BY id ASC")
    suspend fun getAllRecipeLinks(): List<MenuRecipeLinkEntity>

    @Query("SELECT * FROM menu_recipe_links WHERE menuItemId = :menuItemId ORDER BY id ASC")
    suspend fun getRecipeLinksForMenu(menuItemId: Long): List<MenuRecipeLinkEntity>

    @Query("SELECT * FROM menu_recipe_links WHERE menuItemId IN (:menuItemIds)")
    suspend fun getRecipeLinksForMenus(menuItemIds: List<Long>): List<MenuRecipeLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipeLinks(entities: List<MenuRecipeLinkEntity>)

    @Query("DELETE FROM menu_recipe_links WHERE menuItemId = :menuItemId")
    suspend fun deleteRecipeLinksForMenu(menuItemId: Long)

    @Query("DELETE FROM menu_recipe_links")
    suspend fun deleteAllRecipeLinks()
}
