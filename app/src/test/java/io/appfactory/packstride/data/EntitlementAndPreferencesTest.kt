package io.appfactory.packstride.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.appfactory.packstride.data.prefs.DataStoreUserPreferencesRepository
import io.appfactory.packstride.domain.model.EntitlementGate
import io.appfactory.packstride.domain.model.ProFeature
import io.appfactory.packstride.domain.model.ThemeMode
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.EntitlementSource
import io.appfactory.packstride.platform.LocalPreviewEntitlementRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class EntitlementAndPreferencesTest {
    private lateinit var tempDir: File
    private lateinit var dsScope: TestScope

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("packstride_ds_test").toFile()
        dsScope = TestScope(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        dsScope.cancel()
        tempDir.deleteRecursively()
    }

    @Test
    fun `entitlement repository toggles between FREE and PRO preview and gates pro features`() = runTest {
        val dataStore =
            PreferenceDataStoreFactory.create(scope = dsScope) {
                File(tempDir, "entitlements.preferences_pb")
            }
        val repo =
            LocalPreviewEntitlementRepository(
                context = RuntimeEnvironment.getApplication(),
                scope = dsScope,
                overrideDataStore = dataStore,
            )

        assertEquals(AppTier.FREE, repo.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)
        assertFalse(EntitlementGate.isUnlocked(repo.tier.value, ProFeature.AIRLINE_VALIDATOR))

        repo.setPreviewTier(AppTier.PRO)
        assertEquals(AppTier.PRO, repo.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo.source.value)
        assertTrue(EntitlementGate.isUnlocked(repo.tier.value, ProFeature.AIRLINE_VALIDATOR))
        assertTrue(EntitlementGate.isUnlocked(repo.tier.value, ProFeature.KIT_SWAP_SIMULATOR))

        repo.setPreviewTier(AppTier.FREE)
        assertEquals(AppTier.FREE, repo.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, repo.source.value)
    }

    @Test
    fun `user preferences repository persists unit, theme, dynamic color, and active trip id`() = runTest {
        val dataStore =
            PreferenceDataStoreFactory.create(scope = dsScope) {
                File(tempDir, "user_prefs.preferences_pb")
            }
        val prefsRepo =
            DataStoreUserPreferencesRepository(
                context = RuntimeEnvironment.getApplication(),
                overrideDataStore = dataStore,
            )

        val initial = prefsRepo.preferences.first()
        assertEquals(WeightUnit.GRAMS, initial.preferredWeightUnit)
        assertFalse(initial.useDynamicColor)

        prefsRepo.setPreferredWeightUnit(WeightUnit.OUNCES)
        prefsRepo.setSecondaryWeightUnit(WeightUnit.POUNDS)
        prefsRepo.setThemeMode(ThemeMode.DARK)
        prefsRepo.setUseDynamicColor(true)
        prefsRepo.setActiveTripId(42L)
        prefsRepo.setDefaultTargetBaseWeightGrams(3800.0)

        val updated = prefsRepo.preferences.first()
        assertEquals(WeightUnit.OUNCES, updated.preferredWeightUnit)
        assertEquals(WeightUnit.POUNDS, updated.secondaryWeightUnit)
        assertEquals(ThemeMode.DARK, updated.themeMode)
        assertTrue(updated.useDynamicColor)
        assertEquals(42L, updated.activeTripId)
        assertEquals(3800.0, updated.defaultTargetBaseWeightGrams, 0.01)
    }
}
