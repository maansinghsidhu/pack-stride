package io.appfactory.packstride.ui.screens.trips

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
import io.appfactory.packstride.data.catalog.AirlineCatalog
import io.appfactory.packstride.data.prefs.UserPreferences
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.data.repository.GearLockerRepository
import io.appfactory.packstride.data.repository.TripChecklistRepository
import io.appfactory.packstride.data.repository.TripRepository
import io.appfactory.packstride.domain.engine.AirlineWeightValidator
import io.appfactory.packstride.domain.engine.LighterPackCsvCodec
import io.appfactory.packstride.domain.engine.PackingExportEngine
import io.appfactory.packstride.domain.engine.WeightMatrixEngine
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.PackWeightSummary
import io.appfactory.packstride.domain.model.StarterTemplate
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.TripManifestModel
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.EntitlementRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ChecklistFilter(val label: String) {
    ALL("All"),
    UNPACKED("To Pack"),
    BASE("Base"),
    WORN("Worn"),
    CONSUMABLE("Consumable"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                ALL -> R.string.filter_all
                UNPACKED -> R.string.filter_to_pack
                BASE -> R.string.class_base
                WORN -> R.string.class_worn
                CONSUMABLE -> R.string.class_consumable
            }
}

data class TripsUiState(
    val trips: List<Trip> = emptyList(),
    val activeTrip: Trip? = null,
    val allItems: List<TripItem> = emptyList(),
    val filteredItems: List<TripItem> = emptyList(),
    val masterGear: List<GearItem> = emptyList(),
    val summary: PackWeightSummary = WeightMatrixEngine.summarize(emptyList()),
    val selectedCategory: GearCategory? = null,
    val selectedFilter: ChecklistFilter = ChecklistFilter.ALL,
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val isDataLoaded: Boolean = false,
)

sealed interface TripsAction {
    data class SelectTrip(val tripId: Long) : TripsAction

    data class SelectCategory(val category: GearCategory?) : TripsAction

    data class SelectFilter(val filter: ChecklistFilter) : TripsAction

    data class TogglePacked(val item: TripItem) : TripsAction

    data class UpdateQuantity(val item: TripItem, val delta: Int) : TripsAction

    data class DeleteTripItem(val itemId: Long) : TripsAction

    data class CreateBlankTrip(val name: String, val subtitle: String, val targetBaseGrams: Double?) : TripsAction

    data class CreateFromTemplate(val template: StarterTemplate) : TripsAction

    data object DeleteActiveTrip : TripsAction

    data class AddLockerItem(val gear: GearItem) : TripsAction

    data class QuickAddNewItem(
        val name: String,
        val weightGrams: Double,
        val category: GearCategory,
        val classification: CarryClassification,
        val isShared: Boolean,
    ) : TripsAction
}

data class TripsRepos(
    val tripRepository: TripRepository,
    val checklistRepository: TripChecklistRepository,
    val gearLockerRepository: GearLockerRepository,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TripsViewModel(
    private val repos: TripsRepos,
    private val preferencesRepository: UserPreferencesRepository,
    entitlementRepository: EntitlementRepository,
    private val widgetRefreshTrigger: WidgetRefreshTrigger,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val selectedCategory = MutableStateFlow(restoreCategory(savedStateHandle))
    private val selectedFilter = MutableStateFlow(restoreFilter(savedStateHandle))

    private val activeTripFlow =
        combine(
            repos.tripRepository.observeTrips(),
            preferencesRepository.preferences,
        ) { trips, prefs ->
            val active = trips.firstOrNull { it.id == prefs.activeTripId } ?: trips.firstOrNull()
            Triple(trips, active, prefs)
        }

    private val activeItemsFlow =
        activeTripFlow.flatMapLatest { (_, active, _) ->
            if (active == null) flowOf(emptyList()) else repos.checklistRepository.observeTripItems(active.id)
        }

    val uiState: StateFlow<TripsUiState> =
        combine(
            activeTripFlow,
            activeItemsFlow,
            repos.gearLockerRepository.observeMasterGear(),
            combine(selectedCategory, selectedFilter, entitlementRepository.tier, ::Triple),
        ) { (trips, active, prefs), items, gear, (cat, filter, tier) ->
            TripsUiState(
                trips = trips,
                activeTrip = active,
                allItems = items,
                filteredItems = applyTripFilters(items, cat, filter),
                masterGear = gear,
                summary = WeightMatrixEngine.summarize(items, active?.targetBaseWeightGrams),
                selectedCategory = cat,
                selectedFilter = filter,
                preferences = prefs,
                tier = tier,
                isDataLoaded = true,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TripsUiState(),
        )

    fun onAction(action: TripsAction) {
        when (action) {
            is TripsAction.SelectTrip -> selectTrip(action.tripId)
            is TripsAction.SelectCategory -> setCategory(action.category)
            is TripsAction.SelectFilter -> setFilter(action.filter)
            is TripsAction.TogglePacked ->
                launchAndRefresh {
                    repos.checklistRepository.toggleTripItemPacked(action.item.id, !action.item.isPacked)
                }
            is TripsAction.UpdateQuantity -> {
                val next = (action.item.quantity + action.delta).coerceIn(1, LighterPackCsvCodec.MAX_ITEM_QUANTITY)
                launchAndRefresh { repos.checklistRepository.updateTripItemQuantity(action.item.id, next) }
            }
            is TripsAction.DeleteTripItem ->
                launchAndRefresh { repos.checklistRepository.deleteTripItem(action.itemId) }
            is TripsAction.CreateBlankTrip ->
                launchAndRefresh {
                    repos.tripRepository.createTrip(
                        name = action.name,
                        subtitle = action.subtitle,
                        targetBaseWeightGrams = action.targetBaseGrams,
                        airlinePresetId = AirlineCatalog.ALL.first().id,
                        bagMode = AirlineBagMode.CARRY_ON,
                    )
                }
            is TripsAction.CreateFromTemplate ->
                launchAndRefresh { repos.tripRepository.createTripFromTemplate(action.template) }
            is TripsAction.DeleteActiveTrip -> {
                val id = uiState.value.activeTrip?.id ?: return
                launchAndRefresh { repos.tripRepository.deleteTrip(id) }
            }
            is TripsAction.AddLockerItem -> {
                val tripId = uiState.value.activeTrip?.id ?: return
                launchAndRefresh { repos.checklistRepository.addGearToTrip(tripId = tripId, gearItem = action.gear) }
            }
            is TripsAction.QuickAddNewItem -> quickAdd(action)
        }
    }

    fun buildExportMarkdown(): String? {
        val state = uiState.value
        val trip = state.activeTrip ?: return null
        return PackingExportEngine.toMarkdown(
            trip,
            state.allItems,
            state.summary,
            state.preferences.preferredWeightUnit,
        )
    }

    fun buildExportPlainText(): String? {
        val state = uiState.value
        val trip = state.activeTrip ?: return null
        return PackingExportEngine.toPlainText(
            trip,
            state.allItems,
            state.summary,
            state.preferences.preferredWeightUnit,
        )
    }

    fun buildManifestModel(): TripManifestModel? {
        val state = uiState.value
        val trip = state.activeTrip ?: return null
        val airline = AirlineCatalog.findById(trip.airlinePresetId)
        val validation =
            AirlineWeightValidator.validate(state.summary.totalPackWeightGrams, airline, trip.bagMode, state.allItems)
        return PackingExportEngine.buildManifestModel(
            trip,
            state.allItems,
            state.summary,
            validation,
            state.preferences.preferredWeightUnit,
        )
    }

    private fun setCategory(category: GearCategory?) {
        selectedCategory.value = category
        if (category == null) {
            savedStateHandle.remove<String>(KEY_SELECTED_CATEGORY)
        } else {
            savedStateHandle[KEY_SELECTED_CATEGORY] = category.name
        }
    }

    private fun setFilter(filter: ChecklistFilter) {
        selectedFilter.value = filter
        savedStateHandle[KEY_SELECTED_FILTER] = filter.name
    }

    private fun selectTrip(tripId: Long) {
        launchAndRefresh {
            preferencesRepository.setActiveTripId(tripId)
            setCategory(null)
        }
    }

    private fun quickAdd(action: TripsAction.QuickAddNewItem) {
        val tripId = uiState.value.activeTrip?.id ?: return
        val safeWeight =
            action.weightGrams
                .takeIf { it.isFinite() }
                ?.coerceIn(0.0, WeightUnitConverter.MAX_WEIGHT_GRAMS)
                ?: 0.0
        launchAndRefresh {
            val gear =
                GearItem(
                    name = action.name.trim(),
                    category = action.category,
                    weightGrams = safeWeight,
                    classification = action.classification,
                )
            val savedId = repos.gearLockerRepository.upsertGearItem(gear)
            repos.checklistRepository.addGearToTrip(tripId, gear.copy(id = savedId), isShared = action.isShared)
        }
    }

    private fun launchAndRefresh(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
            widgetRefreshTrigger.refresh()
        }
    }

    companion object {
        private const val KEY_SELECTED_CATEGORY = "trips_selected_category"
        private const val KEY_SELECTED_FILTER = "trips_selected_filter"

        private fun restoreCategory(savedStateHandle: SavedStateHandle): GearCategory? {
            val name = savedStateHandle.get<String>(KEY_SELECTED_CATEGORY) ?: return null
            return runCatching { GearCategory.valueOf(name) }.getOrNull()
        }

        private fun restoreFilter(savedStateHandle: SavedStateHandle): ChecklistFilter {
            val name = savedStateHandle.get<String>(KEY_SELECTED_FILTER) ?: return ChecklistFilter.ALL
            return runCatching { ChecklistFilter.valueOf(name) }.getOrDefault(ChecklistFilter.ALL)
        }

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = TripsViewModel(
                repos =
                TripsRepos(
                    tripRepository = container.tripRepository,
                    checklistRepository = container.tripChecklistRepository,
                    gearLockerRepository = container.gearLockerRepository,
                ),
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                widgetRefreshTrigger = container.widgetRefreshTrigger,
                savedStateHandle = runCatching { extras.createSavedStateHandle() }.getOrElse { SavedStateHandle() },
            ) as T

            override fun <T : ViewModel> create(modelClass: Class<T>): T = create(modelClass, CreationExtras.Empty)
        }
    }
}

private fun applyTripFilters(items: List<TripItem>, category: GearCategory?, filter: ChecklistFilter): List<TripItem> =
    items.filter { item ->
        val catMatch = category == null || item.category == category
        val statusMatch =
            when (filter) {
                ChecklistFilter.ALL -> true
                ChecklistFilter.UNPACKED -> !item.isPacked
                ChecklistFilter.BASE -> item.classification == CarryClassification.BASE
                ChecklistFilter.WORN -> item.classification == CarryClassification.WORN
                ChecklistFilter.CONSUMABLE -> item.classification == CarryClassification.CONSUMABLE
            }
        catMatch && statusMatch
    }
