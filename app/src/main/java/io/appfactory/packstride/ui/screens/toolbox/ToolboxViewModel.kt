package io.appfactory.packstride.ui.screens.toolbox

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.appfactory.packstride.AppContainer
import io.appfactory.packstride.R
import io.appfactory.packstride.WidgetRefreshTrigger
import io.appfactory.packstride.data.catalog.AirlineCatalog
import io.appfactory.packstride.data.prefs.UserPreferences
import io.appfactory.packstride.data.prefs.UserPreferencesRepository
import io.appfactory.packstride.data.repository.KitSwapRepository
import io.appfactory.packstride.data.repository.TripChecklistRepository
import io.appfactory.packstride.data.repository.TripRepository
import io.appfactory.packstride.domain.engine.AirlineWeightValidator
import io.appfactory.packstride.domain.engine.GroupGearSplitEngine
import io.appfactory.packstride.domain.engine.KitSwapSimulator
import io.appfactory.packstride.domain.engine.LighterPackCsvCodec
import io.appfactory.packstride.domain.engine.PackingExportEngine
import io.appfactory.packstride.domain.engine.WeightMatrixEngine
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.AirlinePreset
import io.appfactory.packstride.domain.model.AirlineValidationResult
import io.appfactory.packstride.domain.model.GroupMember
import io.appfactory.packstride.domain.model.GroupSplitSummary
import io.appfactory.packstride.domain.model.KitSwapPair
import io.appfactory.packstride.domain.model.KitSwapSummary
import io.appfactory.packstride.domain.model.PackWeightSummary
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

enum class ToolboxTab(val label: String) {
    AIRLINE("Airline"),
    SWAPS("Shave Grams"),
    GROUP("Group Split"),
    CSV_MANIFEST("CSV & Print"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                AIRLINE -> R.string.toolbox_tab_airline
                SWAPS -> R.string.toolbox_tab_swaps
                GROUP -> R.string.toolbox_tab_group
                CSV_MANIFEST -> R.string.toolbox_tab_csv
            }
}

data class ToolboxUiState(
    val selectedTab: ToolboxTab = ToolboxTab.AIRLINE,
    val activeTrip: Trip? = null,
    val tripItems: List<TripItem> = emptyList(),
    val weightSummary: PackWeightSummary = WeightMatrixEngine.summarize(emptyList()),
    val selectedAirline: AirlinePreset = AirlineCatalog.ALL.first(),
    val bagMode: AirlineBagMode = AirlineBagMode.CARRY_ON,
    val airlineValidation: AirlineValidationResult? = null,
    val fleetResults: List<AirlineValidationResult> = emptyList(),
    val airlineSearch: String = "",
    val kitSwapSummary: KitSwapSummary = KitSwapSimulator.simulate(0.0, emptyList()),
    val groupSplitSummary: GroupSplitSummary = GroupGearSplitEngine.analyze(emptyList(), emptyList()),
    val preferences: UserPreferences = UserPreferences(),
    val tier: AppTier = AppTier.FREE,
    val statusMessage: String? = null,
    val isLoaded: Boolean = false,
)

sealed interface ToolboxAction {
    data class SelectTab(val tab: ToolboxTab) : ToolboxAction

    data class SetAirlineSearch(val query: String) : ToolboxAction

    data class ShowStatus(val message: String) : ToolboxAction

    data object ClearStatus : ToolboxAction

    data object EnableProPreview : ToolboxAction

    data class BindAirline(val preset: AirlinePreset) : ToolboxAction

    data class SetBagMode(val mode: AirlineBagMode) : ToolboxAction

    data class ToggleKitSwap(val pairId: Long, val enabled: Boolean) : ToolboxAction

    data class AddCustomSwap(val pair: KitSwapPair) : ToolboxAction

    data class AddMember(val name: String) : ToolboxAction

    data class RemoveMember(val memberId: String) : ToolboxAction

    data object AutoBalanceGroup : ToolboxAction

    data class ToggleSharedItem(val item: TripItem, val isShared: Boolean, val memberId: String?) : ToolboxAction

    data class ImportCsv(val csvText: String) : ToolboxAction
}

@OptIn(ExperimentalCoroutinesApi::class)
class ToolboxViewModel(
    private val tripRepository: TripRepository,
    private val checklistRepository: TripChecklistRepository,
    private val kitSwapRepository: KitSwapRepository,
    preferencesRepository: UserPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val widgetRefreshTrigger: WidgetRefreshTrigger,
) : ViewModel() {
    private val selectedTab = MutableStateFlow(ToolboxTab.AIRLINE)
    private val airlineSearch = MutableStateFlow("")
    private val statusMessage = MutableStateFlow<String?>(null)

    private val activeTripFlow =
        combine(tripRepository.observeTrips(), preferencesRepository.preferences) { trips, prefs ->
            (trips.firstOrNull { it.id == prefs.activeTripId } ?: trips.firstOrNull()) to prefs
        }

    private val tripItemsFlow =
        activeTripFlow.flatMapLatest { (trip, _) ->
            if (trip == null) flowOf(emptyList()) else checklistRepository.observeTripItems(trip.id)
        }

    private val swapsFlow =
        activeTripFlow.flatMapLatest { (trip, _) -> kitSwapRepository.observeKitSwaps(trip?.id) }

    val uiState: StateFlow<ToolboxUiState> =
        combine(
            activeTripFlow,
            tripItemsFlow,
            swapsFlow,
            entitlementRepository.tier,
            combine(selectedTab, airlineSearch, statusMessage, ::Triple),
        ) { tripAndPrefs, items, swaps, tier, controls ->
            buildToolboxUiState(tripAndPrefs, items, swaps, tier, controls)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ToolboxUiState(),
        )

    fun dispatch(action: ToolboxAction) {
        when (action) {
            is ToolboxAction.SelectTab -> selectedTab.value = action.tab
            is ToolboxAction.SetAirlineSearch -> airlineSearch.value = action.query
            is ToolboxAction.ShowStatus -> statusMessage.value = action.message
            is ToolboxAction.ClearStatus -> statusMessage.value = null
            is ToolboxAction.EnableProPreview -> viewModelScope.launch {
                entitlementRepository.setPreviewTier(AppTier.PRO)
            }
            else -> dispatchToolAction(action)
        }
    }

    private fun dispatchToolAction(action: ToolboxAction) {
        when (action) {
            is ToolboxAction.BindAirline -> bindAirline(action.preset)
            is ToolboxAction.SetBagMode -> setBagMode(action.mode)
            is ToolboxAction.ToggleKitSwap -> viewModelScope.launch {
                kitSwapRepository.toggleKitSwapEnabled(action.pairId, action.enabled)
            }
            is ToolboxAction.AddCustomSwap -> viewModelScope.launch {
                kitSwapRepository.upsertKitSwap(action.pair.copy(tripId = uiState.value.activeTrip?.id))
                statusMessage.value = "Added swap \"${action.pair.name}\""
            }
            is ToolboxAction.AddMember -> addGroupMember(action.name)
            is ToolboxAction.RemoveMember -> removeGroupMember(action.memberId)
            is ToolboxAction.AutoBalanceGroup -> autoBalanceGroup()
            is ToolboxAction.ToggleSharedItem -> viewModelScope.launch {
                val targetMember = if (action.isShared) action.memberId else null
                checklistRepository.assignTripItemMember(action.item.id, targetMember, action.isShared)
            }
            is ToolboxAction.ImportCsv -> importCsv(action.csvText)
            else -> Unit
        }
    }

    fun buildLighterPackCsv(): String {
        val state = uiState.value
        return LighterPackCsvCodec.exportCsv(state.tripItems, state.preferences.preferredWeightUnit)
    }

    fun buildManifestModel(): TripManifestModel? {
        val state = uiState.value
        val trip = state.activeTrip ?: return null
        return PackingExportEngine.buildManifestModel(
            trip = trip,
            items = state.tripItems,
            summary = state.weightSummary,
            airlineValidation = state.airlineValidation,
            unit = state.preferences.preferredWeightUnit,
        )
    }

    private fun bindAirline(preset: AirlinePreset) {
        val trip = uiState.value.activeTrip ?: return
        viewModelScope.launch {
            tripRepository.updateTrip(trip.copy(airlinePresetId = preset.id))
            statusMessage.value = "Validator set to ${preset.airlineName} (${preset.iataCode})"
        }
    }

    private fun setBagMode(mode: AirlineBagMode) {
        val trip = uiState.value.activeTrip ?: return
        viewModelScope.launch { tripRepository.updateTrip(trip.copy(bagMode = mode)) }
    }

    private fun addGroupMember(name: String) {
        val trip = uiState.value.activeTrip ?: return
        val clean = name.trim()
        if (clean.isBlank()) return
        val member = GroupMember(id = "hiker_${System.currentTimeMillis()}", name = clean)
        viewModelScope.launch {
            tripRepository.updateTrip(trip.copy(groupMembers = trip.groupMembers + member))
            statusMessage.value = "Added $clean to group split"
        }
    }

    private fun removeGroupMember(memberId: String) {
        val state = uiState.value
        val trip = state.activeTrip ?: return
        if (trip.groupMembers.size <= 1) return
        viewModelScope.launch {
            state.tripItems
                .filter { it.assignedMemberId == memberId }
                .forEach { checklistRepository.assignTripItemMember(it.id, null, it.isShared) }
            tripRepository.updateTrip(trip.copy(groupMembers = trip.groupMembers.filterNot { it.id == memberId }))
        }
    }

    private fun autoBalanceGroup() {
        val trip = uiState.value.activeTrip ?: return
        viewModelScope.launch {
            checklistRepository.autoBalanceGroupSplit(trip.id)
            statusMessage.value = "Auto-balanced shared gear across ${trip.groupMembers.size} hikers"
        }
    }

    private fun importCsv(csvText: String) {
        val trip = uiState.value.activeTrip ?: return
        viewModelScope.launch {
            val result = checklistRepository.importLighterPackCsvIntoTrip(trip.id, csvText, alsoAddToLocker = true)
            widgetRefreshTrigger.refresh()
            statusMessage.value =
                if (result.items.isEmpty()) {
                    "No valid gear rows found in CSV"
                } else {
                    "Imported ${result.items.size} items into ${trip.name}"
                }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = ToolboxViewModel(
                tripRepository = container.tripRepository,
                checklistRepository = container.tripChecklistRepository,
                kitSwapRepository = container.kitSwapRepository,
                preferencesRepository = container.preferencesRepository,
                entitlementRepository = container.entitlementRepository,
                widgetRefreshTrigger = container.widgetRefreshTrigger,
            ) as T
        }
    }
}

private fun buildToolboxUiState(
    tripAndPrefs: Pair<Trip?, UserPreferences>,
    items: List<TripItem>,
    swaps: List<KitSwapPair>,
    tier: AppTier,
    controls: Triple<ToolboxTab, String, String?>,
): ToolboxUiState {
    val (trip, prefs) = tripAndPrefs
    val (tab, query, message) = controls
    val summary = WeightMatrixEngine.summarize(items, trip?.targetBaseWeightGrams)
    val airline = AirlineCatalog.findById(trip?.airlinePresetId)
    val mode = trip?.bagMode ?: AirlineBagMode.CARRY_ON
    val validation = AirlineWeightValidator.validate(summary.totalPackWeightGrams, airline, mode, items)
    val q = query.trim().lowercase()
    val matching =
        AirlineCatalog.ALL.filter {
            q.isBlank() ||
                it.airlineName.lowercase().contains(q) ||
                it.iataCode.lowercase().contains(q) ||
                it.region.lowercase().contains(q)
        }
    val members = trip?.groupMembers ?: listOf(GroupMember("self", "Me"))
    return ToolboxUiState(
        selectedTab = tab,
        activeTrip = trip,
        tripItems = items,
        weightSummary = summary,
        selectedAirline = airline,
        bagMode = mode,
        airlineValidation = validation,
        fleetResults = AirlineWeightValidator.validateFleet(summary.totalPackWeightGrams, mode, matching),
        airlineSearch = query,
        kitSwapSummary = KitSwapSimulator.simulate(summary.baseWeightGrams, swaps),
        groupSplitSummary = GroupGearSplitEngine.analyze(items, members),
        preferences = prefs,
        tier = tier,
        statusMessage = message,
        isLoaded = true,
    )
}
