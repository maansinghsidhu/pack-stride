package io.appfactory.packstride.data.repository

import io.appfactory.packstride.data.local.KitSwapDao
import io.appfactory.packstride.domain.model.KitSwapPair
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface KitSwapRepository {
    fun observeKitSwaps(tripId: Long?): Flow<List<KitSwapPair>>

    suspend fun upsertKitSwap(pair: KitSwapPair): Long

    suspend fun toggleKitSwapEnabled(pairId: Long, enabled: Boolean)

    suspend fun deleteKitSwap(pairId: Long)
}

class RoomKitSwapRepository(private val kitSwapDao: KitSwapDao) : KitSwapRepository {
    override fun observeKitSwaps(tripId: Long?): Flow<List<KitSwapPair>> =
        kitSwapDao.observeForTrip(tripId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun upsertKitSwap(pair: KitSwapPair): Long {
        val entity = pair.toEntity()
        return if (entity.id == 0L) {
            kitSwapDao.insert(entity)
        } else {
            kitSwapDao.update(entity)
            entity.id
        }
    }

    override suspend fun toggleKitSwapEnabled(pairId: Long, enabled: Boolean) {
        kitSwapDao.setEnabled(pairId, enabled)
    }

    override suspend fun deleteKitSwap(pairId: Long) {
        kitSwapDao.deleteById(pairId)
    }
}
