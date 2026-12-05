package io.appfactory.packstride.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.ThemeMode
import io.appfactory.packstride.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.packStridePrefsDataStore by preferencesDataStore(
    name = "packstride_user_prefs",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class UserPreferences(
    val preferredWeightUnit: WeightUnit = WeightUnit.GRAMS,
    val secondaryWeightUnit: WeightUnit = WeightUnit.POUNDS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val defaultTargetBaseWeightGrams: Double = 4536.0,
    val activeTripId: Long? = null,
    val hapticsEnabled: Boolean = true,
    val hasSeededStarterData: Boolean = false,
)

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>

    suspend fun setPreferredWeightUnit(unit: WeightUnit)

    suspend fun setSecondaryWeightUnit(unit: WeightUnit)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setUseDynamicColor(enabled: Boolean)

    suspend fun setDefaultTargetBaseWeightGrams(grams: Double)

    suspend fun setActiveTripId(tripId: Long?)

    suspend fun setHapticsEnabled(enabled: Boolean)

    suspend fun markStarterDataSeeded()
}

class DataStoreUserPreferencesRepository(context: Context, overrideDataStore: DataStore<Preferences>? = null) :
    UserPreferencesRepository {
    private val dataStore: DataStore<Preferences> = overrideDataStore ?: context.packStridePrefsDataStore

    private object Keys {
        val PRIMARY_UNIT = stringPreferencesKey("primary_unit")
        val SECONDARY_UNIT = stringPreferencesKey("secondary_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val TARGET_BASE_GRAMS = doublePreferencesKey("target_base_grams")
        val ACTIVE_TRIP_ID = longPreferencesKey("active_trip_id")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val STARTER_SEEDED = booleanPreferencesKey("starter_seeded")
    }

    override val preferences: Flow<UserPreferences> =
        dataStore.data
            .catch { exception ->
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { prefs ->
                val rawTarget = prefs[Keys.TARGET_BASE_GRAMS]
                val safeTarget =
                    rawTarget
                        ?.takeIf { it.isFinite() && it >= 100.0 }
                        ?.coerceAtMost(WeightUnitConverter.MAX_WEIGHT_GRAMS)
                        ?: 4536.0
                UserPreferences(
                    preferredWeightUnit = parseEnum(prefs[Keys.PRIMARY_UNIT], WeightUnit.GRAMS),
                    secondaryWeightUnit = parseEnum(prefs[Keys.SECONDARY_UNIT], WeightUnit.POUNDS),
                    themeMode = parseEnum(prefs[Keys.THEME_MODE], ThemeMode.SYSTEM),
                    useDynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
                    defaultTargetBaseWeightGrams = safeTarget,
                    activeTripId = prefs[Keys.ACTIVE_TRIP_ID],
                    hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                    hasSeededStarterData = prefs[Keys.STARTER_SEEDED] ?: false,
                )
            }

    override suspend fun setPreferredWeightUnit(unit: WeightUnit) {
        dataStore.edit { it[Keys.PRIMARY_UNIT] = unit.name }
    }

    override suspend fun setSecondaryWeightUnit(unit: WeightUnit) {
        dataStore.edit { it[Keys.SECONDARY_UNIT] = unit.name }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setDefaultTargetBaseWeightGrams(grams: Double) {
        val safeGrams =
            if (grams.isFinite()) {
                grams.coerceIn(100.0, WeightUnitConverter.MAX_WEIGHT_GRAMS)
            } else {
                4536.0
            }
        dataStore.edit { it[Keys.TARGET_BASE_GRAMS] = safeGrams }
    }

    override suspend fun setActiveTripId(tripId: Long?) {
        dataStore.edit { prefs ->
            if (tripId == null) prefs.remove(Keys.ACTIVE_TRIP_ID) else prefs[Keys.ACTIVE_TRIP_ID] = tripId
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    override suspend fun markStarterDataSeeded() {
        dataStore.edit { it[Keys.STARTER_SEEDED] = true }
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T =
        if (raw == null) default else runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
}
