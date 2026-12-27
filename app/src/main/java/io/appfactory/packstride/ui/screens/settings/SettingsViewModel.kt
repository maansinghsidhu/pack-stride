package io.appfactory.packstride.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.packstride.AppContainer
import io.appfactory.packstride.R
import io.appfactory.packstride.WidgetRefreshTrigger
import io.appfactory.packstride.data.prefs.UserPreferences
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.data.repository.PackStrideBackupService
import io.appfactory.packstride.domain.model.ThemeMode
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.platform.AccountAuthRepository
import io.appfactory.packstride.platform.AccountState
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.AuthProviderType
import io.appfactory.packstride.platform.BillingCatalogState
import io.appfactory.packstride.platform.CloudSyncStatus
import io.appfactory.packstride.platform.DeleteAccountResult
import io.appfactory.packstride.platform.EntitlementRepository
import io.appfactory.packstride.platform.EntitlementSource
import io.appfactory.packstride.platform.SubscriptionPlan
import io.appfactory.packstride.platform.readBoundedUtf8Text
import io.appfactory.packstride.platform.runCatchingCancellable
import io.appfactory.packstride.ui.common.UiText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
    ;

    @get:StringRes
    val titleRes: Int
        get() =
            when (this) {
                PRIVACY -> R.string.legal_privacy_title
                TERMS -> R.string.legal_terms_title
                LICENSES -> R.string.legal_licenses_title
            }
}

data class ReauthPromptState(val providerType: AuthProviderType, val email: String)

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val selectedBillingPlan: SubscriptionPlan = SubscriptionPlan.YEARLY,
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val syncStatus: CloudSyncStatus = CloudSyncStatus(),
    val isFirebaseConfigured: Boolean = false,
    val supportsCloudAccount: Boolean = false,
    val isAccountBusy: Boolean = false,
    val reauthPrompt: ReauthPromptState? = null,
    val restoreJsonDraft: String = "",
    val statusMessage: UiText? = null,
)

sealed interface SettingsAction {
    data class ToggleProPreview(val enabled: Boolean) : SettingsAction

    data class SelectPlan(val plan: SubscriptionPlan) : SettingsAction

    data class PurchasePlan(val plan: SubscriptionPlan, val activity: Activity?) : SettingsAction

    data object RefreshEntitlements : SettingsAction

    data object RestorePurchases : SettingsAction

    data class SetPrimaryUnit(val unit: WeightUnit) : SettingsAction

    data class SetSecondaryUnit(val unit: WeightUnit) : SettingsAction

    data class SetDefaultTargetBaseGrams(val grams: Double) : SettingsAction

    data class SetThemeMode(val mode: ThemeMode) : SettingsAction

    data class SetDynamicColor(val enabled: Boolean) : SettingsAction

    data class SetHaptics(val enabled: Boolean) : SettingsAction

    data object SyncNow : SettingsAction

    data object RestoreFromCloud : SettingsAction

    data object SignOut : SettingsAction

    data object ConfirmDeleteAccount : SettingsAction

    data class ReauthenticateGoogle(val activity: Activity?) : SettingsAction

    data class ReauthenticatePassword(val password: String) : SettingsAction

    data object DismissReauthPrompt : SettingsAction

    data class SetRestoreJsonDraft(val jsonText: String) : SettingsAction

    data class RestoreBackup(val jsonText: String) : SettingsAction

    data class ShowStatus(val message: UiText) : SettingsAction

    data object ClearStatus : SettingsAction
}

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val backupService: PackStrideBackupService,
    private val widgetRefreshTrigger: WidgetRefreshTrigger,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val statusMessage = MutableStateFlow<UiText?>(null)
    private val isAccountBusy = MutableStateFlow(false)
    private val restoreJsonDraft = MutableStateFlow("")
    private val reauthPrompt = MutableStateFlow(restoreReauthPrompt(savedStateHandle))

    private val accountMetaFlow =
        combine(
            accountAuthRepository.accountState,
            accountAuthRepository.syncStatus,
            isAccountBusy,
            reauthPrompt,
        ) { account, sync, busy, reauth ->
            AccountMeta(account = account, sync = sync, busy = busy, reauth = reauth)
        }

    private val entitlementFlow =
        combine(
            entitlementRepository.tier,
            entitlementRepository.source,
            entitlementRepository.selectedPlan,
            entitlementRepository.billingCatalog,
        ) { tier, source, plan, catalog ->
            EntitlementSnapshot(tier = tier, source = source, selectedPlan = plan, billingCatalog = catalog)
        }

    private val uiFeedbackFlow = combine(statusMessage, restoreJsonDraft, ::Pair)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            preferencesRepository.preferences,
            entitlementFlow,
            accountMetaFlow,
            uiFeedbackFlow,
        ) { prefs, entitlement, meta, (msg, jsonDraft) ->
            SettingsUiState(
                preferences = prefs,
                tier = entitlement.tier,
                entitlementSource = entitlement.source,
                selectedBillingPlan = entitlement.selectedPlan,
                billingCatalog = entitlement.billingCatalog,
                isBillingLive = entitlementRepository.isBillingLive,
                accountState = meta.account,
                syncStatus = meta.sync,
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
                supportsCloudAccount = accountAuthRepository.supportsCloudAccount,
                isAccountBusy = meta.busy,
                reauthPrompt = meta.reauth,
                restoreJsonDraft = jsonDraft,
                statusMessage = msg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsUiState(),
        )

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.ToggleProPreview,
            is SettingsAction.SelectPlan,
            is SettingsAction.PurchasePlan,
            is SettingsAction.RefreshEntitlements,
            is SettingsAction.RestorePurchases,
            is SettingsAction.SetPrimaryUnit,
            is SettingsAction.SetSecondaryUnit,
            is SettingsAction.SetDefaultTargetBaseGrams,
            is SettingsAction.SetThemeMode,
            is SettingsAction.SetDynamicColor,
            is SettingsAction.SetHaptics,
            -> dispatchPreferenceAction(
                action = action,
                ctx =
                PreferenceDispatchContext(
                    scope = viewModelScope,
                    preferencesRepository = preferencesRepository,
                    entitlementRepository = entitlementRepository,
                    widgetRefreshTrigger = widgetRefreshTrigger,
                    onStatus = { statusMessage.value = it },
                ),
            )
            is SettingsAction.SyncNow,
            is SettingsAction.RestoreFromCloud,
            is SettingsAction.SignOut,
            is SettingsAction.ConfirmDeleteAccount,
            is SettingsAction.ReauthenticateGoogle,
            is SettingsAction.ReauthenticatePassword,
            is SettingsAction.DismissReauthPrompt,
            -> handleAccountAction(action)
            is SettingsAction.SetRestoreJsonDraft ->
                restoreJsonDraft.value = action.jsonText.take(MAX_PASTE_CHARS)
            is SettingsAction.RestoreBackup -> {
                restoreJsonDraft.value = ""
                restoreBackupSnapshot(viewModelScope, backupService, widgetRefreshTrigger, action.jsonText) {
                    statusMessage.value = it
                }
            }
            is SettingsAction.ShowStatus -> statusMessage.value = action.message
            is SettingsAction.ClearStatus -> statusMessage.value = null
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val contentResult =
                runCatchingCancellable {
                    withContext(Dispatchers.IO) {
                        readBoundedUtf8Text(appContext.contentResolver, uri)
                    }
                }
            val content = contentResult.getOrNull()
            if (!content.isNullOrBlank()) {
                restoreBackupSnapshot(viewModelScope, backupService, widgetRefreshTrigger, content) {
                    statusMessage.value = it
                }
            } else {
                statusMessage.value = UiText.Resource(R.string.error_read_backup_file)
            }
        }
    }

    fun clearExportCache(context: Context) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val removed = withContext(Dispatchers.IO) { deleteExportDirs(appContext) }
            statusMessage.value = UiText.Resource(R.string.status_cleared_export_cache, removed)
        }
    }

    suspend fun exportBackupJson(): String = backupService.exportBackupJson()

    private fun handleAccountAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.SyncNow -> syncNow()
            is SettingsAction.RestoreFromCloud -> restoreFromCloud()
            is SettingsAction.SignOut -> viewModelScope.launch {
                accountAuthRepository.signOut()
                setReauthPrompt(null)
                statusMessage.value = UiText.Resource(R.string.status_signed_out_local_kept)
            }
            is SettingsAction.ConfirmDeleteAccount -> deleteAccount()
            is SettingsAction.ReauthenticateGoogle -> reauthAndDelete {
                accountAuthRepository.reauthenticateWithGoogle(action.activity)
            }
            is SettingsAction.ReauthenticatePassword -> reauthAndDelete {
                accountAuthRepository.reauthenticateWithPassword(action.password)
            }
            is SettingsAction.DismissReauthPrompt -> setReauthPrompt(null)
            else -> Unit
        }
    }

    private fun setReauthPrompt(prompt: ReauthPromptState?) {
        reauthPrompt.value = prompt
        if (prompt == null) {
            savedStateHandle.remove<String>(KEY_REAUTH_PROVIDER)
            savedStateHandle.remove<String>(KEY_REAUTH_EMAIL)
        } else {
            savedStateHandle[KEY_REAUTH_PROVIDER] = prompt.providerType.name
            savedStateHandle[KEY_REAUTH_EMAIL] = prompt.email
        }
    }

    private fun syncNow() {
        viewModelScope.launch {
            isAccountBusy.value = true
            try {
                val snapshot = backupService.exportBackupSnapshot()
                val prefs = preferencesRepository.preferences.first()
                val result =
                    accountAuthRepository.syncNow(
                        snapshot.json,
                        snapshot.itemCount,
                        buildSyncedPrefsMap(prefs),
                    )
                statusMessage.value =
                    result.fold(
                        onSuccess = { UiText.Resource(R.string.status_cloud_sync_complete, snapshot.itemCount) },
                        onFailure = { err ->
                            err.message?.let { UiText.Plain(it) }
                                ?: UiText.Resource(R.string.status_cloud_sync_paused)
                        },
                    )
            } finally {
                isAccountBusy.value = false
            }
        }
    }

    private fun restoreFromCloud() {
        viewModelScope.launch {
            isAccountBusy.value = true
            try {
                accountAuthRepository.fetchLatestCloudBackup().fold(
                    onSuccess = { json ->
                        if (json.isNullOrBlank()) {
                            statusMessage.value = UiText.Resource(R.string.status_cloud_no_backup)
                        } else {
                            restoreBackupSnapshot(viewModelScope, backupService, widgetRefreshTrigger, json) {
                                statusMessage.value = it
                            }
                        }
                    },
                    onFailure = { err ->
                        statusMessage.value =
                            err.message?.let { UiText.Plain(it) }
                                ?: UiText.Resource(R.string.status_cloud_restore_failed)
                    },
                )
            } finally {
                isAccountBusy.value = false
            }
        }
    }

    private fun deleteAccount() {
        viewModelScope.launch {
            isAccountBusy.value = true
            try {
                accountAuthRepository.deleteAccount().fold(
                    onSuccess = { outcome ->
                        when (outcome) {
                            is DeleteAccountResult.Deleted -> {
                                setReauthPrompt(null)
                                statusMessage.value = UiText.Resource(R.string.status_account_deleted)
                            }
                            is DeleteAccountResult.RequiresRecentLogin -> {
                                setReauthPrompt(ReauthPromptState(outcome.providerType, outcome.email))
                            }
                        }
                    },
                    onFailure = { err ->
                        statusMessage.value =
                            err.message?.let { UiText.Plain(it) }
                                ?: UiText.Resource(R.string.status_account_delete_failed)
                    },
                )
            } finally {
                isAccountBusy.value = false
            }
        }
    }

    private fun reauthAndDelete(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            isAccountBusy.value = true
            val reauth =
                try {
                    block()
                } finally {
                    isAccountBusy.value = false
                }
            if (reauth.isFailure) {
                statusMessage.value =
                    reauth.exceptionOrNull()?.message?.let { UiText.Plain(it) }
                        ?: UiText.Resource(R.string.status_reauth_failed)
                return@launch
            }
            setReauthPrompt(null)
            deleteAccount()
        }
    }

    private data class EntitlementSnapshot(
        val tier: AppTier,
        val source: EntitlementSource,
        val selectedPlan: SubscriptionPlan,
        val billingCatalog: BillingCatalogState,
    )

    private data class AccountMeta(
        val account: AccountState,
        val sync: CloudSyncStatus,
        val busy: Boolean,
        val reauth: ReauthPromptState?,
    )

    companion object {
        private const val KEY_REAUTH_PROVIDER = "settings_reauth_provider"
        private const val KEY_REAUTH_EMAIL = "settings_reauth_email"
        private const val MAX_PASTE_CHARS = 2_000_000

        private fun restoreReauthPrompt(savedStateHandle: SavedStateHandle): ReauthPromptState? {
            val providerName = savedStateHandle.get<String>(KEY_REAUTH_PROVIDER)
            val providerType =
                providerName?.let { name -> runCatching { AuthProviderType.valueOf(name) }.getOrNull() }
            return providerType?.let { type ->
                ReauthPromptState(
                    providerType = type,
                    email = savedStateHandle.get<String>(KEY_REAUTH_EMAIL).orEmpty(),
                )
            }
        }

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                backupService = container.backupService,
                widgetRefreshTrigger = container.widgetRefreshTrigger,
                savedStateHandle = runCatching { extras.createSavedStateHandle() }.getOrElse { SavedStateHandle() },
            ) as T

            override fun <T : ViewModel> create(modelClass: Class<T>): T = create(modelClass, CreationExtras.Empty)
        }
    }
}

private data class PreferenceDispatchContext(
    val scope: CoroutineScope,
    val preferencesRepository: UserPreferencesRepository,
    val entitlementRepository: EntitlementRepository,
    val widgetRefreshTrigger: WidgetRefreshTrigger,
    val onStatus: (UiText) -> Unit,
)

private fun restoreBackupSnapshot(
    scope: CoroutineScope,
    backupService: PackStrideBackupService,
    widgetRefreshTrigger: WidgetRefreshTrigger,
    jsonText: String,
    onStatus: (UiText) -> Unit,
) {
    scope.launch {
        val res = backupService.restoreBackupJson(jsonText)
        widgetRefreshTrigger.refresh()
        onStatus(
            res.fold(
                onSuccess = { count -> UiText.Resource(R.string.status_json_restored, count) },
                onFailure = { UiText.Resource(R.string.status_json_invalid) },
            ),
        )
    }
}

private fun dispatchPreferenceAction(action: SettingsAction, ctx: PreferenceDispatchContext) {
    ctx.scope.launch {
        when (action) {
            is SettingsAction.ToggleProPreview,
            is SettingsAction.SelectPlan,
            is SettingsAction.PurchasePlan,
            is SettingsAction.RefreshEntitlements,
            is SettingsAction.RestorePurchases,
            -> dispatchEntitlementAction(action, ctx)
            is SettingsAction.SetPrimaryUnit -> {
                ctx.preferencesRepository.setPreferredWeightUnit(action.unit)
                ctx.widgetRefreshTrigger.refresh()
            }
            is SettingsAction.SetSecondaryUnit -> ctx.preferencesRepository.setSecondaryWeightUnit(action.unit)
            is SettingsAction.SetDefaultTargetBaseGrams ->
                ctx.preferencesRepository.setDefaultTargetBaseWeightGrams(action.grams)
            is SettingsAction.SetThemeMode -> ctx.preferencesRepository.setThemeMode(action.mode)
            is SettingsAction.SetDynamicColor -> ctx.preferencesRepository.setUseDynamicColor(action.enabled)
            is SettingsAction.SetHaptics -> ctx.preferencesRepository.setHapticsEnabled(action.enabled)
            else -> Unit
        }
    }
}

private suspend fun dispatchEntitlementAction(action: SettingsAction, ctx: PreferenceDispatchContext) {
    when (action) {
        is SettingsAction.ToggleProPreview ->
            ctx.entitlementRepository.setPreviewTier(if (action.enabled) AppTier.PRO else AppTier.FREE)
        is SettingsAction.SelectPlan -> ctx.entitlementRepository.selectPlan(action.plan)
        is SettingsAction.PurchasePlan -> handlePurchasePlan(action, ctx)
        is SettingsAction.RefreshEntitlements -> ctx.entitlementRepository.refreshEntitlements()
        is SettingsAction.RestorePurchases -> handleRestorePurchases(ctx)
        else -> Unit
    }
}

private suspend fun handlePurchasePlan(action: SettingsAction.PurchasePlan, ctx: PreferenceDispatchContext) {
    ctx.entitlementRepository.purchaseOrPreviewUpgrade(action.plan, action.activity).fold(
        onSuccess = { newTier ->
            if (newTier == AppTier.PRO) {
                val resId =
                    if (ctx.entitlementRepository.isBillingLive) {
                        R.string.sub_status_unlocked_live
                    } else {
                        R.string.sub_status_unlocked_preview
                    }
                ctx.onStatus(UiText.Resource(resId, action.plan.title))
            }
        },
        onFailure = { err ->
            val message = err.message
            if (!message.isNullOrBlank()) {
                ctx.onStatus(UiText.Plain(message))
            }
        },
    )
}

private suspend fun handleRestorePurchases(ctx: PreferenceDispatchContext) {
    val res = ctx.entitlementRepository.restorePurchases()
    ctx.onStatus(
        res.fold(
            onSuccess = { tier ->
                if (tier == AppTier.PRO) {
                    UiText.Resource(R.string.status_pro_plan_restored)
                } else {
                    UiText.Resource(R.string.status_free_plan_no_sub)
                }
            },
            onFailure = { UiText.Resource(R.string.status_restore_purchases_failed) },
        ),
    )
}

private fun buildSyncedPrefsMap(prefs: UserPreferences): Map<String, Any> = mapOf(
    "preferredWeightUnit" to prefs.preferredWeightUnit.name,
    "secondaryWeightUnit" to prefs.secondaryWeightUnit.name,
    "themeMode" to prefs.themeMode.name,
    "useDynamicColor" to prefs.useDynamicColor,
    "defaultTargetBaseWeightGrams" to prefs.defaultTargetBaseWeightGrams,
    "hapticsEnabled" to prefs.hapticsEnabled,
)

private fun deleteExportDirs(appContext: Context): Int {
    var count = 0
    listOf(File(appContext.cacheDir, "exports"), File(appContext.filesDir, "exports")).forEach { dir ->
        dir.listFiles()?.forEach { file ->
            if (file.delete()) count++
        }
    }
    return count
}
