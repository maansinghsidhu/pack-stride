package io.appfactory.packstride.data.repository

import androidx.room.withTransaction
import io.appfactory.packstride.data.catalog.StarterCatalog
import io.appfactory.packstride.data.local.PackStrideDatabase
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.KitSwapPair
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.platform.runCatchingCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

data class BackupSnapshot(val json: String, val itemCount: Int)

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
    private val seedMutex = Mutex()
    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
        }

    override suspend fun ensureStarterDataSeeded() {
        seedMutex.withLock {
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

    override suspend fun restoreBackupJson(jsonText: String): Result<Int> = runCatchingCancellable {
        require(jsonText.isNotBlank() && jsonText.length <= MAX_BACKUP_CHARS) {
            "Invalid backup size"
        }
        val backup = json.decodeFromString<PackStrideBackup>(jsonText)
        val validated = validateAndFilterBackup(backup)
        val now = System.currentTimeMillis()
        var firstRestoredTripId: Long? = null

        database.withTransaction {
            tripDao.deleteAllTrips()
            gearDao.deleteAll()
            kitSwapDao.deleteAll()

            val gearIdMap = insertGearItemsTx(validated.gearItems, now)
            val (tripIdMap, firstId) = insertTripsTx(validated.trips, now)
            firstRestoredTripId = firstId
            insertTripItemsTx(validated.tripItems, tripIdMap, gearIdMap)
            insertKitSwapsTx(validated.kitSwaps, tripIdMap)
        }
        preferencesRepository.setActiveTripId(firstRestoredTripId)
        validated.trips.size + validated.gearItems.size
    }

    private fun validateAndFilterBackup(backup: PackStrideBackup): PackStrideBackup {
        require(backup.version == BACKUP_VERSION) {
            "Unsupported backup version: ${backup.version}"
        }
        require(
            backup.gearItems.size <= MAX_BACKUP_RECORDS &&
                backup.trips.size <= MAX_BACKUP_RECORDS &&
                backup.tripItems.size <= MAX_BACKUP_RECORDS &&
                backup.kitSwaps.size <= MAX_BACKUP_RECORDS,
        ) {
            "Backup exceeds maximum record limit"
        }
        backup.gearItems.forEach { gear ->
            require(gear.name.isNotBlank()) { "Gear item name cannot be blank" }
            require(isValidWeight(gear.weightGrams)) { "Invalid gear weight" }
        }
        backup.trips.forEach { trip ->
            require(trip.name.isNotBlank()) { "Trip name cannot be blank" }
            val target = trip.targetBaseWeightGrams
            require(target == null || isValidWeight(target)) { "Invalid target weight" }
        }
        val validTripIds = backup.trips.map { it.id }.toSet()
        val validTripItems = backup.tripItems.filter { it.tripId in validTripIds }
        val validKitSwaps = backup.kitSwaps.filter { it.tripId == null || it.tripId in validTripIds }

        validTripItems.forEach { item ->
            require(item.name.isNotBlank()) { "Trip item name cannot be blank" }
            require(isValidWeight(item.weightGrams)) { "Invalid trip item weight" }
        }
        validKitSwaps.forEach { swap ->
            require(swap.name.isNotBlank() && swap.kitAName.isNotBlank() && swap.kitBName.isNotBlank()) {
                "Kit swap fields cannot be blank"
            }
            require(isValidWeight(swap.kitAGrams) && isValidWeight(swap.kitBGrams)) {
                "Invalid kit swap weight"
            }
        }
        return backup.copy(tripItems = validTripItems, kitSwaps = validKitSwaps)
    }

    private suspend fun insertGearItemsTx(items: List<GearItem>, now: Long): Map<Long, Long> {
        val gearIdMap = mutableMapOf<Long, Long>()
        items.forEach { gear ->
            val entity = gear.toEntity(now).let { if (it.id <= 0L) it.copy(id = 0L) else it }
            val insertedId = gearDao.insert(entity)
            gearIdMap[gear.id] = insertedId
        }
        return gearIdMap
    }

    private suspend fun insertTripsTx(trips: List<Trip>, now: Long): Pair<Map<Long, Long>, Long?> {
        val tripIdMap = mutableMapOf<Long, Long>()
        var firstRestoredTripId: Long? = null
        trips.forEach { trip ->
            val entity = trip.toEntity(now).let { if (it.id <= 0L) it.copy(id = 0L) else it }
            val insertedId = tripDao.insertTrip(entity)
            tripIdMap[trip.id] = insertedId
            if (firstRestoredTripId == null) {
                firstRestoredTripId = insertedId
            }
        }
        return tripIdMap to firstRestoredTripId
    }

    private suspend fun insertTripItemsTx(
        items: List<TripItem>,
        tripIdMap: Map<Long, Long>,
        gearIdMap: Map<Long, Long>,
    ) {
        val mapped =
            items.mapNotNull { item ->
                val resolvedTripId = tripIdMap[item.tripId] ?: return@mapNotNull null
                val resolvedGearId = item.gearItemId?.let { gearIdMap[it] ?: it.takeIf { id -> id > 0L } }
                item.toEntity().copy(
                    id = if (item.id <= 0L) 0L else item.id,
                    tripId = resolvedTripId,
                    gearItemId = resolvedGearId,
                )
            }
        if (mapped.isNotEmpty()) {
            tripItemDao.insertTripItems(mapped)
        }
    }

    private suspend fun insertKitSwapsTx(swaps: List<KitSwapPair>, tripIdMap: Map<Long, Long>) {
        val mapped =
            swaps.map { swap ->
                val resolvedTripId = swap.tripId?.let { tripIdMap[it] }
                swap.toEntity().copy(
                    id = if (swap.id <= 0L) 0L else swap.id,
                    tripId = resolvedTripId,
                )
            }
        if (mapped.isNotEmpty()) {
            kitSwapDao.insertAll(mapped)
        }
    }

    private fun isValidWeight(weight: Double): Boolean =
        weight.isFinite() && weight >= 0.0 && weight <= WeightUnitConverter.MAX_WEIGHT_GRAMS

    companion object {
        private const val BACKUP_VERSION = 1
        private const val MAX_BACKUP_CHARS = 5 * 1024 * 1024
        private const val MAX_BACKUP_RECORDS = 5_000
    }
}
