package io.appfactory.packstride.data.repository

import androidx.room.withTransaction
import io.appfactory.packstride.data.catalog.StarterCatalog
import io.appfactory.packstride.data.local.PackStrideDatabase
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.KitSwapPair
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PackStrideBackup(
    val version: Int = 1,
    val exportedAtEpochMs: Long,
    val gearItems: List<GearItem>,
    val trips: List<Trip>,
    val tripItems: List<TripItem>,
    val kitSwaps: List<KitSwapPair>,
)

data class BackupSnapshot(
    val json: String,
    val itemCount: Int,
)

interface PackStrideBackupService {
    suspend fun ensureStarterDataSeeded()

    suspend fun exportBackupJson(): String

    suspend fun exportBackupSnapshot(): BackupSnapshot

    suspend fun restoreBackupJson(jsonText: String): Result<Int>
}

class RoomPackStrideBackupService(
    private val database: PackStrideDatabase,
    private val preferencesRepository: UserPreferencesRepository,
) : PackStrideBackupService {
    private val gearDao = database.gearDao()
    private val tripDao = database.tripDao()
    private val tripItemDao = database.tripItemDao()
    private val kitSwapDao = database.kitSwapDao()
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

    override suspend fun ensureStarterDataSeeded() {
        val prefs = preferencesRepository.preferences.first()
        if (prefs.hasSeededStarterData && tripDao.countTrips() > 0) return

        var firstTripId: Long? = null
        database.withTransaction {
            val now = System.currentTimeMillis()
            if (gearDao.count() == 0) {
                gearDao.insertAll(StarterCatalog.STARTER_GEAR.map { it.toEntity(now) })
            }
            if (tripDao.countTrips() == 0) {
                firstTripId =
                    database.insertTemplateTripTx(
                        template = StarterCatalog.TEMPLATES[0],
                        prePackedCount = 7,
                        now = now,
                    )
                database.insertTemplateTripTx(
                    template = StarterCatalog.TEMPLATES[1],
                    prePackedCount = 3,
                    now = now - 1000L,
                )
            } else {
                firstTripId = tripDao.getAllTripsOnce().firstOrNull()?.id
            }
            if (kitSwapDao.count() == 0) {
                kitSwapDao.insertAll(StarterCatalog.DEFAULT_KIT_SWAPS.map { it.toEntity() })
            }
        }
        preferencesRepository.markStarterDataSeeded()
        if (prefs.activeTripId == null && firstTripId != null) {
            preferencesRepository.setActiveTripId(firstTripId)
        }
    }

    override suspend fun exportBackupJson(): String = exportBackupSnapshot().json

    override suspend fun exportBackupSnapshot(): BackupSnapshot {
        val gear = gearDao.getAllOnce().map { it.toDomain() }
        val trips = tripDao.getAllTripsOnce().map { it.toDomain() }
        val tripItems = tripItemDao.getAllTripItemsOnce().map { it.toDomain() }
        val kitSwaps = kitSwapDao.getAllOnce().map { it.toDomain() }
        val backup =
            PackStrideBackup(
                exportedAtEpochMs = System.currentTimeMillis(),
                gearItems = gear,
                trips = trips,
                tripItems = tripItems,
                kitSwaps = kitSwaps,
            )
        return BackupSnapshot(
            json = json.encodeToString(backup),
            itemCount = gear.size + trips.size + tripItems.size + kitSwaps.size,
        )
    }

    override suspend fun restoreBackupJson(jsonText: String): Result<Int> = runCatching {
        val backup = json.decodeFromString<PackStrideBackup>(jsonText)
        val now = System.currentTimeMillis()
        database.withTransaction {
            tripDao.deleteAllTrips()
            gearDao.deleteAll()
            kitSwapDao.deleteAll()

            if (backup.gearItems.isNotEmpty()) {
                gearDao.insertAll(backup.gearItems.map { it.toEntity(now) })
            }
            backup.trips.forEach { trip ->
                tripDao.insertTrip(trip.toEntity(now))
            }
            if (backup.tripItems.isNotEmpty()) {
                tripItemDao.insertTripItems(backup.tripItems.map { it.toEntity() })
            }
            if (backup.kitSwaps.isNotEmpty()) {
                kitSwapDao.insertAll(backup.kitSwaps.map { it.toEntity() })
            }
        }
        preferencesRepository.setActiveTripId(backup.trips.firstOrNull()?.id)
        backup.trips.size + backup.gearItems.size
    }
}
