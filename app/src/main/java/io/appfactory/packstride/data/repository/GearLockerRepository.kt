package io.appfactory.packstride.data.repository

import io.appfactory.packstride.data.local.GearDao
import io.appfactory.packstride.domain.model.GearItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface GearLockerRepository {
    fun observeMasterGear(): Flow<List<GearItem>>

    suspend fun upsertGearItem(item: GearItem): Long

    suspend fun deleteGearItem(id: Long)
}

class RoomGearLockerRepository(private val gearDao: GearDao) : GearLockerRepository {
    override fun observeMasterGear(): Flow<List<GearItem>> =
        gearDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun upsertGearItem(item: GearItem): Long {
        val now = System.currentTimeMillis()
        val entity = item.toEntity(now)
        return if (entity.id == 0L) {
            gearDao.insert(entity)
        } else {
            gearDao.update(entity)
            entity.id
        }
    }

    override suspend fun deleteGearItem(id: Long) {
        gearDao.deleteById(id)
    }
}
