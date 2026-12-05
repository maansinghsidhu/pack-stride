package io.appfactory.packstride.data.repository

import androidx.room.withTransaction
import io.appfactory.packstride.data.local.GearItemEntity
import io.appfactory.packstride.data.local.PackStrideDatabase
import io.appfactory.packstride.data.local.TripItemEntity
import io.appfactory.packstride.domain.engine.CsvImportResult
import io.appfactory.packstride.domain.engine.GroupGearSplitEngine
import io.appfactory.packstride.domain.engine.LighterPackCsvCodec
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.TripItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface TripChecklistRepository {
    fun observeTripItems(tripId: Long): Flow<List<TripItem>>

    suspend fun addGearToTrip(tripId: Long, gearItem: GearItem, quantity: Int = 1, isShared: Boolean = false): Long

    suspend fun updateTripItem(item: TripItem)

    suspend fun toggleTripItemPacked(itemId: Long, isPacked: Boolean)

    suspend fun updateTripItemQuantity(itemId: Long, quantity: Int)

    suspend fun deleteTripItem(itemId: Long)

    suspend fun importLighterPackCsvIntoTrip(
        tripId: Long,
        csvText: String,
        alsoAddToLocker: Boolean = true,
    ): CsvImportResult

    suspend fun autoBalanceGroupSplit(tripId: Long)

    suspend fun assignTripItemMember(itemId: Long, memberId: String?, isShared: Boolean)
}

class RoomTripChecklistRepository(private val database: PackStrideDatabase) : TripChecklistRepository {
    private val gearDao = database.gearDao()
    private val tripDao = database.tripDao()
    private val tripItemDao = database.tripItemDao()

    override fun observeTripItems(tripId: Long): Flow<List<TripItem>> =
        tripItemDao.observeTripItems(tripId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun addGearToTrip(tripId: Long, gearItem: GearItem, quantity: Int, isShared: Boolean): Long {
        val safeWeight =
            gearItem.weightGrams
                .takeIf { it.isFinite() }
                ?.coerceIn(0.0, WeightUnitConverter.MAX_WEIGHT_GRAMS)
                ?: 0.0
        val safeQty = quantity.coerceIn(1, LighterPackCsvCodec.MAX_ITEM_QUANTITY)
        return database.withTransaction {
            if (tripDao.getTripOnce(tripId) == null) return@withTransaction 0L
            val current = tripItemDao.getTripItemsOnce(tripId)
            val nextOrder = (current.maxOfOrNull { it.sortOrder } ?: -1) + 1
            tripItemDao.insertTripItem(
                TripItemEntity(
                    tripId = tripId,
                    gearItemId = gearItem.id.takeIf { it > 0L },
                    name = gearItem.name,
                    brand = gearItem.brand,
                    category = gearItem.category,
                    weightGrams = safeWeight,
                    classification = gearItem.classification,
                    quantity = safeQty,
                    isPacked = false,
                    isShared = isShared,
                    assignedMemberId = null,
                    notes = gearItem.notes,
                    sortOrder = nextOrder,
                ),
            )
        }
    }

    override suspend fun updateTripItem(item: TripItem) {
        tripItemDao.updateTripItem(item.toEntity())
    }

    override suspend fun toggleTripItemPacked(itemId: Long, isPacked: Boolean) {
        tripItemDao.updatePacked(itemId, isPacked)
    }

    override suspend fun updateTripItemQuantity(itemId: Long, quantity: Int) {
        tripItemDao.updateQuantity(itemId, quantity.coerceIn(1, LighterPackCsvCodec.MAX_ITEM_QUANTITY))
    }

    override suspend fun deleteTripItem(itemId: Long) {
        tripItemDao.deleteTripItemById(itemId)
    }

    override suspend fun importLighterPackCsvIntoTrip(
        tripId: Long,
        csvText: String,
        alsoAddToLocker: Boolean,
    ): CsvImportResult {
        val result = LighterPackCsvCodec.importCsv(csvText)
        if (result.items.isEmpty()) return result

        database.withTransaction {
            if (tripDao.getTripOnce(tripId) == null) return@withTransaction
            val now = System.currentTimeMillis()
            val existing = tripItemDao.getTripItemsOnce(tripId)
            var sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
            result.items.forEach { parsed ->
                val gearId =
                    if (alsoAddToLocker) {
                        gearDao.insert(
                            GearItemEntity(
                                name = parsed.name,
                                brand = "",
                                category = parsed.category,
                                weightGrams = parsed.weightGrams,
                                classification = parsed.classification,
                                notes = parsed.notes,
                                isFavorite = false,
                                templateSlug = null,
                                createdAtEpochMs = now,
                                updatedAtEpochMs = now,
                            ),
                        )
                    } else {
                        null
                    }
                tripItemDao.insertTripItem(
                    TripItemEntity(
                        tripId = tripId,
                        gearItemId = gearId,
                        name = parsed.name,
                        brand = "",
                        category = parsed.category,
                        weightGrams = parsed.weightGrams,
                        classification = parsed.classification,
                        quantity = parsed.quantity,
                        isPacked = false,
                        isShared = false,
                        assignedMemberId = null,
                        notes = parsed.notes,
                        sortOrder = sortOrder++,
                    ),
                )
            }
        }
        return result
    }

    override suspend fun autoBalanceGroupSplit(tripId: Long) {
        database.withTransaction {
            val trip = tripDao.getTripOnce(tripId)?.toDomain() ?: return@withTransaction
            val items = tripItemDao.getTripItemsOnce(tripId).map { it.toDomain() }
            val balanced = GroupGearSplitEngine.autoBalanceSharedGear(items, trip.groupMembers)
            balanced.forEach { updated ->
                tripItemDao.updateAssignment(updated.id, updated.assignedMemberId, updated.isShared)
            }
        }
    }

    override suspend fun assignTripItemMember(itemId: Long, memberId: String?, isShared: Boolean) {
        tripItemDao.updateAssignment(itemId, memberId, isShared)
    }
}
