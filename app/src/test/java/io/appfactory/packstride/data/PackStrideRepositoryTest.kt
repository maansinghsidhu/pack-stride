package io.appfactory.packstride.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.packstride.data.catalog.StarterCatalog
import io.appfactory.packstride.data.local.PackStrideDatabase
import io.appfactory.packstride.data.prefs.DataStoreUserPreferencesRepository
import io.appfactory.packstride.data.repository.RoomGearLockerRepository
import io.appfactory.packstride.data.repository.RoomKitSwapRepository
import io.appfactory.packstride.data.repository.RoomPackStrideBackupService
import io.appfactory.packstride.data.repository.RoomTripChecklistRepository
import io.appfactory.packstride.data.repository.RoomTripRepository
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.GroupMember
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.nio.file.Files

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PackStrideRepositoryTest {
    private lateinit var db: PackStrideDatabase
    private lateinit var tempDir: File
    private lateinit var dsScope: TestScope
    private lateinit var prefsRepo: DataStoreUserPreferencesRepository
    private lateinit var gearRepo: RoomGearLockerRepository
    private lateinit var tripRepo: RoomTripRepository
    private lateinit var checklistRepo: RoomTripChecklistRepository
    private lateinit var kitSwapRepo: RoomKitSwapRepository
    private lateinit var backupService: RoomPackStrideBackupService

    @Before
    fun setUp() {
        db =
            Room
                .inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    PackStrideDatabase::class.java,
                )
                .allowMainThreadQueries()
                .build()
        tempDir = Files.createTempDirectory("packstride_repo_test").toFile()
        dsScope = TestScope(UnconfinedTestDispatcher())
        val dataStore =
            PreferenceDataStoreFactory.create(scope = dsScope) {
                File(tempDir, "repo_prefs.preferences_pb")
            }
        prefsRepo = DataStoreUserPreferencesRepository(RuntimeEnvironment.getApplication(), dataStore)
        gearRepo = RoomGearLockerRepository(db.gearDao())
        tripRepo = RoomTripRepository(db, prefsRepo)
        checklistRepo = RoomTripChecklistRepository(db)
        kitSwapRepo = RoomKitSwapRepository(db.kitSwapDao())
        backupService = RoomPackStrideBackupService(db, prefsRepo)
    }

    @After
    fun tearDown() {
        db.close()
        dsScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun `seeds starter gear, sample trips, and kit swaps idempotently`() = runTest {
        backupService.ensureStarterDataSeeded()
        backupService.ensureStarterDataSeeded()

        val gear = gearRepo.observeMasterGear().first()
        val trips = tripRepo.observeTrips().first()
        val swaps = kitSwapRepo.observeKitSwaps(null).first()

        assertEquals(StarterCatalog.STARTER_GEAR.size, gear.size)
        assertEquals(2, trips.size)
        assertEquals(StarterCatalog.DEFAULT_KIT_SWAPS.size, swaps.size)
    }

    @Test
    fun `creates trip from template, toggles packed status, and updates quantity`() = runTest {
        val template = StarterCatalog.TEMPLATES.last()
        val tripId = tripRepo.createTripFromTemplate(template)
        val items = checklistRepo.observeTripItems(tripId).first()

        assertEquals(template.items.size, items.size)
        val first = items.first()
        checklistRepo.toggleTripItemPacked(first.id, true)
        checklistRepo.updateTripItemQuantity(first.id, 3)

        val updated = checklistRepo.observeTripItems(tripId).first().first { it.id == first.id }
        assertTrue(updated.isPacked)
        assertEquals(3, updated.quantity)
    }

    @Test
    fun `imports lighterpack csv into trip and exports json backup cleanly`() = runTest {
        backupService.ensureStarterDataSeeded()
        val trip = tripRepo.observeTrips().first().first()
        val csv =
            """
            Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable
            Carbon Stakes,Shelter,Set of 6,6,6,gram,,,,
            """.trimIndent()

        val importResult = checklistRepo.importLighterPackCsvIntoTrip(trip.id, csv, alsoAddToLocker = true)
        assertEquals(1, importResult.items.size)

        val itemsAfterImport = checklistRepo.observeTripItems(trip.id).first()
        assertTrue(itemsAfterImport.any { it.name == "Carbon Stakes" && it.quantity == 6 })

        val backupJson = backupService.exportBackupJson()
        val customId =
            gearRepo.upsertGearItem(
                GearItem(
                    name = "Temp Custom Gear",
                    category = GearCategory.MISC,
                    weightGrams = 99.0,
                    classification = CarryClassification.BASE,
                ),
            )
        assertTrue(customId > 0L)

        val restored = backupService.restoreBackupJson(backupJson)
        assertTrue(restored.isSuccess)
        val gearAfterRestore = gearRepo.observeMasterGear().first()
        assertTrue(gearAfterRestore.none { it.name == "Temp Custom Gear" })
    }

    @Test
    fun `auto balances group gear split across multiple hikers`() = runTest {
        backupService.ensureStarterDataSeeded()
        val trip = tripRepo.observeTrips().first().first()
        tripRepo.updateTrip(
            trip.copy(
                groupMembers =
                listOf(
                    GroupMember("m1", "Maya"),
                    GroupMember("m2", "Liam"),
                ),
            ),
        )
        val liamGearId =
            checklistRepo.addGearToTrip(
                tripId = trip.id,
                gearItem =
                GearItem(
                    name = "Liam Personal Kit",
                    category = GearCategory.PACKS_BAGS,
                    weightGrams = 3400.0,
                    classification = CarryClassification.BASE,
                ),
                isShared = false,
            )
        checklistRepo.assignTripItemMember(liamGearId, memberId = "m2", isShared = false)
        checklistRepo.autoBalanceGroupSplit(trip.id)
        val items = checklistRepo.observeTripItems(trip.id).first()
        val sharedAssigned = items.filter { it.isShared }.mapNotNull { it.assignedMemberId }
        assertTrue(sharedAssigned.contains("m1") && sharedAssigned.contains("m2"))
    }
}
