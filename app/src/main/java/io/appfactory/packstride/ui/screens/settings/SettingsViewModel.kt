package io.appfactory.packstride.ui.screens.settings

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.packstride.AppContainer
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
import io.appfactory.packstride.platform.CloudSyncStatus
import io.appfactory.packstride.platform.DeleteAccountResult
import io.appfactory.packstride.platform.EntitlementRepository
import io.appfactory.packstride.platform.EntitlementSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LegalDocType(val title: String) {
    PRIVACY("Privacy Policy"),
    TERMS("Terms of Service"),
    LICENSES("Open-Source Licenses"),
}

data class ReauthPromptState(val providerType: AuthProviderType, val email: String)

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val syncStatus: CloudSyncStatus = CloudSyncStatus(),
    val isFirebaseConfigured: Boolean = false,
    val supportsCloudAccount: Boolean = false,
    val isAccountBusy: Boolean = false,
    val reauthPrompt: ReauthPromptState? = null,
    val statusMessage: String? = null,
)

sealed interface SettingsAction {
    data class ToggleProPreview(val enabled: Boolean) : SettingsAction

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

    data class RestoreBackup(val jsonText: String) : SettingsAction

    data class ShowStatus(val message: String) : SettingsAction

    data object ClearStatus : SettingsAction
}

class SettingsViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val accountAuthRepository: AccountAuthRepository,
    private val backupService: PackStrideBackupService,
    private val widgetRefreshTrigger: WidgetRefreshTrigger,
) : ViewModel() {
    private val statusMessage = MutableStateFlow<String?>(null)
    private val isAccountBusy = MutableStateFlow(false)
    private val reauthPrompt = MutableStateFlow<ReauthPromptState?>(null)

    private val accountMetaFlow =
        combine(
            accountAuthRepository.accountState,
            accountAuthRepository.syncStatus,
            isAccountBusy,
            reauthPrompt,
        ) { account, sync, busy, reauth ->
            AccountMeta(account = account, sync = sync, busy = busy, reauth = reauth)
        }

    val uiState: StateFlow<SettingsUiState> =
        combine(
            preferencesRepository.preferences,
            entitlementRepository.tier,
            entitlementRepository.source,
            accountMetaFlow,
            statusMessage,
        ) { prefs, tier, source, meta, msg ->
            SettingsUiState(
                preferences = prefs,
                tier = tier,
                entitlementSource = source,
                isBillingLive = entitlementRepository.isBillingLive,
                accountState = meta.account,
                syncStatus = meta.sync,
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
                supportsCloudAccount = accountAuthRepository.supportsCloudAccount,
                isAccountBusy = meta.busy,
                reauthPrompt = meta.reauth,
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
            is SettingsAction.RestorePurchases,
            is SettingsAction.SetPrimaryUnit,
            is SettingsAction.SetSecondaryUnit,
            is SettingsAction.SetDefaultTargetBaseGrams,
            is SettingsAction.SetThemeMode,
            is SettingsAction.SetDynamicColor,
            is SettingsAction.SetHaptics,
            -> handlePreferenceAction(action)
            is SettingsAction.SyncNow,
            is SettingsAction.RestoreFromCloud,
            is SettingsAction.SignOut,
            is SettingsAction.ConfirmDeleteAccount,
            is SettingsAction.ReauthenticateGoogle,
            is SettingsAction.ReauthenticatePassword,
            is SettingsAction.DismissReauthPrompt,
            -> handleAccountAction(action)
            is SettingsAction.RestoreBackup -> restoreBackup(action.jsonText)
            is SettingsAction.ShowStatus -> statusMessage.value = action.message
            is SettingsAction.ClearStatus -> statusMessage.value = null
        }
    }

    private fun handlePreferenceAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.ToggleProPreview -> viewModelScope.launch {
                entitlementRepository.setPreviewTier(if (action.enabled) AppTier.PRO else AppTier.FREE)
            }
            is SettingsAction.RestorePurchases -> restorePurchases()
            is SettingsAction.SetPrimaryUnit -> viewModelScope.launch {
                preferencesRepository.setPreferredWeightUnit(action.unit)
                widgetRefreshTrigger.refresh()
            }
            is SettingsAction.SetSecondaryUnit -> viewModelScope.launch {
                preferencesRepository.setSecondaryWeightUnit(action.unit)
            }
            is SettingsAction.SetDefaultTargetBaseGrams -> viewModelScope.launch {
                preferencesRepository.setDefaultTargetBaseWeightGrams(action.grams)
            }
            is SettingsAction.SetThemeMode -> viewModelScope.launch {
                preferencesRepository.setThemeMode(action.mode)
            }
            is SettingsAction.SetDynamicColor -> viewModelScope.launch {
                preferencesRepository.setUseDynamicColor(action.enabled)
            }
            is SettingsAction.SetHaptics -> viewModelScope.launch {
                preferencesRepository.setHapticsEnabled(action.enabled)
            }
            else -> Unit
        }
    }

    private fun handleAccountAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.SyncNow -> syncNow()
            is SettingsAction.RestoreFromCloud -> restoreFromCloud()
            is SettingsAction.SignOut -> viewModelScope.launch {
                accountAuthRepository.signOut()
                statusMessage.value = "Signed out. Local trips and gear remain saved on this device."
            }
            is SettingsAction.ConfirmDeleteAccount -> deleteAccount()
            is SettingsAction.ReauthenticateGoogle -> reauthGoogleAndDelete(action.activity)
            is SettingsAction.ReauthenticatePassword -> reauthPasswordAndDelete(action.password)
            is SettingsAction.DismissReauthPrompt -> reauthPrompt.value = null
            else -> Unit
        }
    }

    suspend fun exportBackupJson(): String = backupService.exportBackupJson()

    private fun restorePurchases() {
        viewModelScope.launch {
            val res = entitlementRepository.restorePurchases()
            statusMessage.value =
                res.fold(
                    onSuccess = { tier ->
                        if (tier == AppTier.PRO) {
                            "PackStride Pro plan restored."
                        } else {
                            "No active Play subscription found. You are on the Free plan."
                        }
                    },
                    onFailure = { "Unable to check purchases right now." },
                )
        }
    }

    private fun syncNow() {
        viewModelScope.launch {
            isAccountBusy.value = true
            val snapshot = backupService.exportBackupSnapshot()
            val prefs = preferencesRepository.preferences.first()
            val prefsMap =
                mapOf(
                    "preferredWeightUnit" to prefs.preferredWeightUnit.name,
                    "secondaryWeightUnit" to prefs.secondaryWeightUnit.name,
                    "themeMode" to prefs.themeMode.name,
                    "useDynamicColor" to prefs.useDynamicColor,
                    "defaultTargetBaseWeightGrams" to prefs.defaultTargetBaseWeightGrams,
                    "hapticsEnabled" to prefs.hapticsEnabled,
                )
            val result = accountAuthRepository.syncNow(snapshot.json, snapshot.itemCount, prefsMap)
            isAccountBusy.value = false
            statusMessage.value =
                result.fold(
                    onSuccess = { "Cloud sync complete (${snapshot.itemCount} records)." },
                    onFailure = { it.message ?: "Cloud sync paused — check your connection." },
                )
        }
    }

    private fun restoreFromCloud() {
        viewModelScope.launch {
            isAccountBusy.value = true
            val cloudRes = accountAuthRepository.fetchLatestCloudBackup()
            isAccountBusy.value = false
            cloudRes.fold(
                onSuccess = { json ->
                    if (json.isNullOrBlank()) {
                        statusMessage.value = "No cloud backup snapshot found yet. Tap Sync Now to upload."
                    } else {
                        restoreBackup(json)
                    }
                },
                onFailure = { err ->
                    statusMessage.value = err.message ?: "Could not load cloud backup."
                },
            )
        }
    }

    private fun deleteAccount() {
        viewModelScope.launch {
            isAccountBusy.value = true
            val res = accountAuthRepository.deleteAccount()
            isAccountBusy.value = false
            res.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is DeleteAccountResult.Deleted -> {
                            reauthPrompt.value = null
                            statusMessage.value = "Account and cloud backups permanently deleted."
                        }
                        is DeleteAccountResult.RequiresRecentLogin -> {
                            reauthPrompt.value = ReauthPromptState(outcome.providerType, outcome.email)
                        }
                    }
                },
                onFailure = { err ->
                    statusMessage.value = err.message ?: "Unable to delete account right now."
                },
            )
        }
    }

    private fun reauthGoogleAndDelete(activity: Activity?) {
        viewModelScope.launch {
            isAccountBusy.value = true
            val reauth = accountAuthRepository.reauthenticateWithGoogle(activity)
            if (reauth.isFailure) {
                isAccountBusy.value = false
                statusMessage.value = reauth.exceptionOrNull()?.message ?: "Google verification failed."
                return@launch
            }
            reauthPrompt.value = null
            isAccountBusy.value = false
            deleteAccount()
        }
    }

    private fun reauthPasswordAndDelete(password: String) {
        viewModelScope.launch {
            isAccountBusy.value = true
            val reauth = accountAuthRepository.reauthenticateWithPassword(password)
            if (reauth.isFailure) {
                isAccountBusy.value = false
                statusMessage.value = reauth.exceptionOrNull()?.message ?: "Password verification failed."
                return@launch
            }
            reauthPrompt.value = null
            isAccountBusy.value = false
            deleteAccount()
        }
    }

    private fun restoreBackup(jsonText: String) {
        viewModelScope.launch {
            val res = backupService.restoreBackupJson(jsonText)
            widgetRefreshTrigger.refresh()
            statusMessage.value =
                res.fold(
                    onSuccess = { count -> "Restored $count records from JSON backup" },
                    onFailure = { "Invalid PackStride JSON backup" },
                )
        }
    }

    private data class AccountMeta(
        val account: AccountState,
        val sync: CloudSyncStatus,
        val busy: Boolean,
        val reauth: ReauthPromptState?,
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                accountAuthRepository = container.accountAuthRepository,
                backupService = container.backupService,
                widgetRefreshTrigger = container.widgetRefreshTrigger,
            ) as T
        }
    }
}
