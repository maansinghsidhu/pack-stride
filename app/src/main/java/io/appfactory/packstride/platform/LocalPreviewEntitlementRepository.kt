package io.appfactory.packstride.platform

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.packstride.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

private val Context.entitlementDataStore by preferencesDataStore(
    name = "entitlements",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Local DataStore-backed EntitlementRepository for FOSS builds, debug builds, and JVM/Robolectric tests.
 * Guards local preview unlocks strictly behind [BuildConfig.DEBUG] or FOSS distribution.
 */
class LocalPreviewEntitlementRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    overrideDataStore: DataStore<Preferences>? = null,
) : EntitlementRepository {
    private val dataStore: DataStore<Preferences> = overrideDataStore ?: context.applicationContext.entitlementDataStore
    private val isRobolectric: Boolean
        get() = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    private val allowLocalPreview: Boolean
        get() = BuildConfig.DEBUG || DistributionInfo.IS_FOSS || isRobolectric

    private val tierKey = stringPreferencesKey("preview_tier")
    private val planKey = stringPreferencesKey("selected_plan")
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    private val _selectedPlan = MutableStateFlow(SubscriptionPlan.YEARLY)
    private val _billingCatalog = MutableStateFlow(BillingCatalogState())
    private val tierMutex = Mutex()
    private val manualUpdateEpoch = AtomicLong(0L)

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val selectedPlan: StateFlow<SubscriptionPlan> = _selectedPlan.asStateFlow()
    override val billingCatalog: StateFlow<BillingCatalogState> = _billingCatalog.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    init {
        scope.launch {
            runCatchingCancellable { refreshEntitlementsInternal(expectedEpoch = 0L) }
        }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        if (!allowLocalPreview) return
        tierMutex.withLock {
            manualUpdateEpoch.incrementAndGet()
            runCatching {
                dataStore.edit { prefs ->
                    prefs[tierKey] = tier.name
                }
            }
            applyTier(tier)
        }
    }

    override suspend fun selectPlan(plan: SubscriptionPlan) {
        _selectedPlan.value = plan
        runCatching {
            dataStore.edit { prefs ->
                prefs[planKey] = plan.name
            }
        }
    }

    override suspend fun purchaseOrPreviewUpgrade(plan: SubscriptionPlan, activity: Activity?): Result<AppTier> {
        selectPlan(plan)
        if (allowLocalPreview) {
            setPreviewTier(AppTier.PRO)
            return Result.success(AppTier.PRO)
        }
        return Result.failure(
            IllegalStateException("Google Play Billing is not active in this build."),
        )
    }

    override suspend fun refreshEntitlements() {
        refreshEntitlementsInternal(expectedEpoch = manualUpdateEpoch.get())
    }

    override suspend fun restorePurchases(): Result<AppTier> = runCatchingCancellable {
        refreshEntitlements()
        _tier.value
    }

    private suspend fun refreshEntitlementsInternal(expectedEpoch: Long) {
        val prefs =
            try {
                dataStore.data
                    .catch { exception ->
                        if (exception is IOException) {
                            emit(emptyPreferences())
                        } else {
                            throw exception
                        }
                    }.first()
            } catch (_: IOException) {
                null
            } catch (_: CorruptionException) {
                null
            }
        tierMutex.withLock {
            if (manualUpdateEpoch.get() != expectedEpoch) return
            val savedPlan = prefs?.get(planKey)
            if (savedPlan != null) {
                _selectedPlan.value =
                    runCatching { SubscriptionPlan.valueOf(savedPlan) }.getOrDefault(SubscriptionPlan.YEARLY)
            }
            val savedTier = prefs?.get(tierKey)
            val parsed =
                if (allowLocalPreview) {
                    runCatching { AppTier.valueOf(savedTier ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
                } else {
                    AppTier.FREE
                }
            applyTier(parsed)
        }
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}
