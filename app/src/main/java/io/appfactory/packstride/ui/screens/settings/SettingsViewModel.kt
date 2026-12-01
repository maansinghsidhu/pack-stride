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
import io.appfactory.packstride.platform.EntitlementRepository
import io.appfactory.packstride.platform.EntitlementSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val entitlementSource: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val accountState: AccountState = AccountState.SignedOut,
    val isFirebaseConfigured: Boolean = false,
    val statusMessage: String? = null,
)

sealed interface SettingsAction {
    data class ToggleProPreview(val enabled: Boolean) : SettingsAction

    data class SetPrimaryUnit(val unit: WeightUnit) : SettingsAction

    data class SetSecondaryUnit(val unit: WeightUnit) : SettingsAction

    data class SetThemeMode(val mode: ThemeMode) : SettingsAction

    data class SetDynamicColor(val enabled: Boolean) : SettingsAction

    data class SetHaptics(val enabled: Boolean) : SettingsAction

    data class SignIn(val activity: Activity?) : SettingsAction

    data object SignOut : SettingsAction

    data class RestoreBackup(val jsonText: String) : SettingsAction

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

    val uiState: StateFlow<SettingsUiState> =
        combine(
            preferencesRepository.preferences,
            entitlementRepository.tier,
            entitlementRepository.source,
            accountAuthRepository.accountState,
            statusMessage,
        ) { prefs, tier, source, account, msg ->
            SettingsUiState(
                preferences = prefs,
                tier = tier,
                entitlementSource = source,
                isBillingLive = entitlementRepository.isBillingLive,
                accountState = account,
                isFirebaseConfigured = accountAuthRepository.isFirebaseConfigured,
                statusMessage = msg,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SettingsUiState(),
        )

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.ToggleProPreview -> viewModelScope.launch {
                entitlementRepository.setPreviewTier(if (action.enabled) AppTier.PRO else AppTier.FREE)
            }
            is SettingsAction.SetPrimaryUnit -> viewModelScope.launch {
                preferencesRepository.setPreferredWeightUnit(action.unit)
                widgetRefreshTrigger.refresh()
            }
            is SettingsAction.SetSecondaryUnit -> viewModelScope.launch {
                preferencesRepository.setSecondaryWeightUnit(action.unit)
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
            is SettingsAction.SignIn -> signIn(action.activity)
            is SettingsAction.SignOut -> viewModelScope.launch {
                accountAuthRepository.signOut()
                statusMessage.value = "Signed out — offline mode active"
            }
            is SettingsAction.RestoreBackup -> restoreBackup(action.jsonText)
            is SettingsAction.ClearStatus -> statusMessage.value = null
        }
    }

    suspend fun exportBackupJson(): String = backupService.exportBackupJson()

    private fun signIn(activity: Activity?) {
        viewModelScope.launch {
            val result = accountAuthRepository.signIn(activity)
            statusMessage.value =
                result.fold(
                    onSuccess = { "Signed in as ${it.displayName} (${it.provider})" },
                    onFailure = { "Sign-in paused: ${it.localizedMessage ?: "local offline mode"}" },
                )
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
