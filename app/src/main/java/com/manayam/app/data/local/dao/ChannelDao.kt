package com.manayam.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.manayam.app.data.local.entity.SalesChannelEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query(
        """
        SELECT * FROM sales_channels
        WHERE (:includeInactive = 1 OR isActive = 1)
        ORDER BY sortOrder ASC, name ASC
        """
    )
    fun observeChannels(includeInactive: Boolean): Flow<List<SalesChannelEntity>>

    @Query(
        """
        SELECT * FROM sales_channels
        WHERE (:includeInactive = 1 OR isActive = 1)
        ORDER BY sortOrder ASC, name ASC
        """
    )
    suspend fun getChannels(includeInactive: Boolean): List<SalesChannelEntity>

    @Query("SELECT * FROM sales_channels ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllForBackup(): List<SalesChannelEntity>

    @Query("SELECT * FROM sales_channels WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SalesChannelEntity?

    @Query("SELECT * FROM sales_channels WHERE UPPER(code) = UPPER(:code) LIMIT 1")
    suspend fun getByCode(code: String): SalesChannelEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: SalesChannelEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entities: List<SalesChannelEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReplace(entities: List<SalesChannelEntity>)

    @Update
    suspend fun update(entity: SalesChannelEntity)

    @Query("UPDATE sales_channels SET isActive = :isActive WHERE id = :id")
    suspend fun setActive(id: Long, isActive: Boolean)

    @Query("DELETE FROM sales_channels")
    suspend fun deleteAll()
}
