package io.appfactory.packstride.ui.screens.locker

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
import io.appfactory.packstride.data.repository.GearLockerRepository
import io.appfactory.packstride.data.repository.TripChecklistRepository
import io.appfactory.packstride.data.repository.TripRepository
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.ui.common.UiText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GearLockerUiState(
    val allGear: List<GearItem> = emptyList(),
    val filteredGear: List<GearItem> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: GearCategory? = null,
    val favoritesOnly: Boolean = false,
    val activeTrip: Trip? = null,
    val preferences: UserPreferences = UserPreferences(),
    val statusBanner: UiText? = null,
    val isDataLoaded: Boolean = false,
)

class GearLockerViewModel(
    private val gearLockerRepository: GearLockerRepository,
    private val tripRepository: TripRepository,
    private val checklistRepository: TripChecklistRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val widgetRefreshTrigger: WidgetRefreshTrigger,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val searchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_SEARCH_QUERY).orEmpty())
    private val selectedCategory = MutableStateFlow(restoreCategory(savedStateHandle))
    private val favoritesOnly = MutableStateFlow(savedStateHandle.get<Boolean>(KEY_FAVORITES_ONLY) ?: false)
    private val statusBanner = MutableStateFlow<UiText?>(null)

    private val filterFlow = combine(searchQuery, selectedCategory, favoritesOnly, statusBanner) { q, cat, fav, msg ->
        LockerFilters(q, cat, fav, msg)
    }

    val uiState: StateFlow<GearLockerUiState> =
        combine(
            gearLockerRepository.observeMasterGear(),
            tripRepository.observeTrips(),
            preferencesRepository.preferences,
            filterFlow,
        ) { gear, trips, prefs, filters ->
            val active = trips.firstOrNull { it.id == prefs.activeTripId } ?: trips.firstOrNull()
            val q = filters.query.trim().lowercase()
            val filtered =
                gear.filter { item ->
                    val matchesQuery =
                        q.isBlank() ||
                            item.name.lowercase().contains(q) ||
                            item.brand.lowercase().contains(q) ||
                            item.notes.lowercase().contains(q)
                    val matchesCategory = filters.category == null || item.category == filters.category
                    val matchesFav = !filters.favoritesOnly || item.isFavorite
                    matchesQuery && matchesCategory && matchesFav
                }
            GearLockerUiState(
                allGear = gear,
                filteredGear = filtered,
                searchQuery = filters.query,
                selectedCategory = filters.category,
                favoritesOnly = filters.favoritesOnly,
                activeTrip = active,
                preferences = prefs,
                statusBanner = filters.banner,
                isDataLoaded = true,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GearLockerUiState(),
        )

    fun setSearchQuery(query: String) {
        searchQuery.value = query
        savedStateHandle[KEY_SEARCH_QUERY] = query
    }

    fun selectCategory(category: GearCategory?) {
        selectedCategory.value = category
        if (category == null) {
            savedStateHandle.remove<String>(KEY_SELECTED_CATEGORY)
        } else {
            savedStateHandle[KEY_SELECTED_CATEGORY] = category.name
        }
    }

    fun toggleFavoritesOnly() {
        val next = !favoritesOnly.value
        favoritesOnly.value = next
        savedStateHandle[KEY_FAVORITES_ONLY] = next
    }

    fun clearBanner() {
        statusBanner.value = null
    }

    fun saveGearItem(item: GearItem) {
        viewModelScope.launch {
            gearLockerRepository.upsertGearItem(item)
            statusBanner.value = UiText.Resource(R.string.status_saved_to_locker, item.name)
        }
    }

    fun toggleFavorite(item: GearItem) {
        viewModelScope.launch {
            gearLockerRepository.upsertGearItem(item.copy(isFavorite = !item.isFavorite))
        }
    }

    fun deleteGearItem(id: Long) {
        viewModelScope.launch {
            gearLockerRepository.deleteGearItem(id)
        }
    }

    fun addGearToActiveTrip(item: GearItem) {
        val trip = uiState.value.activeTrip ?: return
        viewModelScope.launch {
            checklistRepository.addGearToTrip(tripId = trip.id, gearItem = item)
            widgetRefreshTrigger.refresh()
            statusBanner.value = UiText.Resource(R.string.status_added_to_trip, item.name, trip.name)
        }
    }

    companion object {
        private const val KEY_SEARCH_QUERY = "locker_search_query"
        private const val KEY_SELECTED_CATEGORY = "locker_selected_category"
        private const val KEY_FAVORITES_ONLY = "locker_favorites_only"

        private fun restoreCategory(savedStateHandle: SavedStateHandle): GearCategory? {
            val name = savedStateHandle.get<String>(KEY_SELECTED_CATEGORY) ?: return null
            return runCatching { GearCategory.valueOf(name) }.getOrNull()
        }

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = GearLockerViewModel(
                gearLockerRepository = container.gearLockerRepository,
                tripRepository = container.tripRepository,
                checklistRepository = container.tripChecklistRepository,
                preferencesRepository = container.preferencesRepository,
                widgetRefreshTrigger = container.widgetRefreshTrigger,
                savedStateHandle = runCatching { extras.createSavedStateHandle() }.getOrElse { SavedStateHandle() },
            ) as T

            override fun <T : ViewModel> create(modelClass: Class<T>): T = create(modelClass, CreationExtras.Empty)
        }
    }
}

private data class LockerFilters(
    val query: String,
    val category: GearCategory?,
    val favoritesOnly: Boolean,
    val banner: UiText?,
)
