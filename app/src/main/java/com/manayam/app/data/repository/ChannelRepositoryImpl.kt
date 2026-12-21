package com.manayam.app.data.repository

import com.manayam.app.core.model.SalesChannel
import com.manayam.app.core.repository.ChannelRepository
import com.manayam.app.data.local.SeedData
import com.manayam.app.data.local.dao.ChannelDao
import com.manayam.app.data.mapper.EntityMappers.toDomain
import com.manayam.app.data.mapper.EntityMappers.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChannelRepositoryImpl(
    private val channelDao: ChannelDao
) : ChannelRepository {

    override fun observeChannels(includeInactive: Boolean): Flow<List<SalesChannel>> {
        return channelDao.observeChannels(includeInactive).map { list ->
            list.map { it.toDomain() }
        }
    }

    override suspend fun getChannels(includeInactive: Boolean): List<SalesChannel> {
        return channelDao.getChannels(includeInactive).map { it.toDomain() }
    }

    override suspend fun getChannelById(id: Long): SalesChannel? {
        return channelDao.getById(id)?.toDomain()
    }

    override suspend fun getChannelByCode(code: String): SalesChannel? {
        return channelDao.getByCode(code.trim())?.toDomain()
    }

    override suspend fun upsertChannel(channel: SalesChannel): Long {
        val entity = channel.toEntity()
        require(entity.code.isNotBlank()) { "Kode asal pesanan wajib diisi dulu." }
        require(entity.name.isNotBlank()) { "Nama asal pesanan wajib diisi dulu." }
        return if (entity.id == 0L) {
            channelDao.insert(entity)
        } else {
            channelDao.update(entity)
            entity.id
        }
    }

    override suspend fun setChannelActive(id: Long, isActive: Boolean) {
        channelDao.setActive(id, isActive)
    }

    override suspend fun ensureDefaultChannelsSeeded() {
        SeedData.ensureDefaultChannels(channelDao)
    }
}
