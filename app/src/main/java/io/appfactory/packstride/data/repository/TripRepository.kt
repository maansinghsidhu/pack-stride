package io.appfactory.packstride.data.repository

import androidx.room.withTransaction
import io.appfactory.packstride.data.local.GearDao
import io.appfactory.packstride.data.local.GearItemEntity
import io.appfactory.packstride.data.local.PackStrideDatabase
import io.appfactory.packstride.data.local.TripEntity
import io.appfactory.packstride.data.local.TripItemEntity
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.GroupMember
import io.appfactory.packstride.domain.model.StarterTemplate
import io.appfactory.packstride.domain.model.StarterTemplateItem
import io.appfactory.packstride.domain.model.Trip
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

interface TripRepository {
    fun observeTrips(): Flow<List<Trip>>

    fun observeTrip(tripId: Long): Flow<Trip?>

    suspend fun createTrip(
        name: String,
        subtitle: String,
        targetBaseWeightGrams: Double?,
        airlinePresetId: String?,
        bagMode: AirlineBagMode,
    ): Long

    suspend fun createTripFromTemplate(template: StarterTemplate): Long

    suspend fun updateTrip(trip: Trip)

    suspend fun deleteTrip(tripId: Long)
}

class RoomTripRepository(
    private val database: PackStrideDatabase,
    private val preferencesRepository: UserPreferencesRepository,
) : TripRepository {
    private val tripDao = database.tripDao()
    private val kitSwapDao = database.kitSwapDao()

    override fun observeTrips(): Flow<List<Trip>> = tripDao.observeAllTrips().map { rows -> rows.map { it.toDomain() } }

    override fun observeTrip(tripId: Long): Flow<Trip?> = tripDao.observeTrip(tripId).map { it?.toDomain() }

    override suspend fun createTrip(
        name: String,
        subtitle: String,
        targetBaseWeightGrams: Double?,
        airlinePresetId: String?,
        bagMode: AirlineBagMode,
    ): Long {
        val now = System.currentTimeMillis()
        val tripId =
            tripDao.insertTrip(
                TripEntity(
                    name = name.trim().ifBlank { "Untitled Trip" },
                    subtitle = subtitle.trim(),
                    templateKey = null,
                    targetBaseWeightGrams = targetBaseWeightGrams,
                    airlinePresetId = airlinePresetId,
                    bagMode = bagMode,
                    groupMembers = listOf(GroupMember(id = "self", name = "Me")),
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                ),
            )
        preferencesRepository.setActiveTripId(tripId)
        return tripId
    }

    override suspend fun createTripFromTemplate(template: StarterTemplate): Long {
        val now = System.currentTimeMillis()
        val tripId =
            database.withTransaction {
                database.insertTemplateTripTx(
                    template = template,
                    prePackedCount = 0,
                    now = now,
                )
            }
        preferencesRepository.setActiveTripId(tripId)
        return tripId
    }

    override suspend fun updateTrip(trip: Trip) {
        tripDao.updateTrip(trip.toEntity(System.currentTimeMillis()))
    }

    override suspend fun deleteTrip(tripId: Long) {
        database.withTransaction {
            kitSwapDao.deleteByTripId(tripId)
            tripDao.deleteTripById(tripId)
        }
        val prefs = preferencesRepository.preferences.first()
        if (prefs.activeTripId == tripId) {
            val next = tripDao.getAllTripsOnce().firstOrNull()?.id
            preferencesRepository.setActiveTripId(next)
        }
    }
}

internal suspend fun PackStrideDatabase.insertTemplateTripTx(
    template: StarterTemplate,
    prePackedCount: Int,
    now: Long,
): Long {
    val tripDao = tripDao()
    val tripItemDao = tripItemDao()
    val gearDao = gearDao()
    val tripId =
        tripDao.insertTrip(
            TripEntity(
                name = template.name,
                subtitle = template.subtitle,
                templateKey = template.key,
                targetBaseWeightGrams = template.targetBaseWeightGrams,
                airlinePresetId = template.defaultAirlinePresetId,
                bagMode = template.defaultBagMode,
                groupMembers = listOf(GroupMember(id = "self", name = "Me")),
                createdAtEpochMs = now,
                updatedAtEpochMs = now,
            ),
        )
    val entities =
        template.items.mapIndexed { idx, spec ->
            val gearId = ensureGearBySlugTx(gearDao, spec, now)
            TripItemEntity(
                tripId = tripId,
                gearItemId = gearId,
                name = spec.name,
                brand = spec.brand,
                category = spec.category,
                weightGrams = spec.weightGrams,
                classification = spec.classification,
                quantity = spec.quantity,
                isPacked = idx < prePackedCount,
                isShared = spec.isShared,
                assignedMemberId = null,
                notes = spec.notes,
                sortOrder = idx,
            )
        }
    tripItemDao.insertTripItems(entities)
    return tripId
}

private suspend fun ensureGearBySlugTx(gearDao: GearDao, spec: StarterTemplateItem, now: Long): Long {
    val existing = gearDao.findByTemplateSlug(spec.gearSlug)
    if (existing != null) return existing.id
    return gearDao.insert(
        GearItemEntity(
            name = spec.name,
            brand = spec.brand,
            category = spec.category,
            weightGrams = spec.weightGrams,
            classification = spec.classification,
            notes = spec.notes,
            isFavorite = false,
            templateSlug = spec.gearSlug,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        ),
    )
}
