package io.appfactory.packstride.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.packstride.AppContainer
import io.appfactory.packstride.data.prefs.UserPreferences
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.data.repository.PackStrideBackupService
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.EntitlementRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppShellState(
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val isInitialized: Boolean = false,
)

class AppRootViewModel(
    preferencesRepository: UserPreferencesRepository,
    entitlementRepository: EntitlementRepository,
    private val backupService: PackStrideBackupService,
) : ViewModel() {
    val shellState: StateFlow<AppShellState> =
        combine(
            preferencesRepository.preferences,
            entitlementRepository.tier,
        ) { prefs, tier ->
            AppShellState(
                preferences = prefs,
                tier = tier,
                isInitialized = true,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppShellState(),
        )

    init {
        viewModelScope.launch {
            backupService.ensureStarterDataSeeded()
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = AppRootViewModel(
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                backupService = container.backupService,
            ) as T
        }
    }
}
