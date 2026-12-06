package io.appfactory.packstride.ui.screens.toolbox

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
import io.appfactory.packstride.platform.readBoundedUtf8Text
import io.appfactory.packstride.platform.runCatchingCancellable
import io.appfactory.packstride.ui.common.UiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val csvDraftText: String = "",
    val statusMessage: UiText? = null,
    val isLoaded: Boolean = false,
)

sealed interface ToolboxAction {
    data class SelectTab(val tab: ToolboxTab) : ToolboxAction

    data class SetAirlineSearch(val query: String) : ToolboxAction

    data class SetCsvDraft(val csvText: String) : ToolboxAction

    data class ShowStatus(val message: UiText) : ToolboxAction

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

data class ToolboxRepos(
    val tripRepository: TripRepository,
    val checklistRepository: TripChecklistRepository,
    val kitSwapRepository: KitSwapRepository,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ToolboxViewModel(
    private val repos: ToolboxRepos,
    preferencesRepository: UserPreferencesRepository,
    private val entitlementRepository: EntitlementRepository,
    private val widgetRefreshTrigger: WidgetRefreshTrigger,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val selectedTab = MutableStateFlow(restoreTab(savedStateHandle))
    private val airlineSearch = MutableStateFlow(savedStateHandle.get<String>(KEY_AIRLINE_SEARCH).orEmpty())
    private val csvDraftText = MutableStateFlow("")
    private val statusMessage = MutableStateFlow<UiText?>(null)

    private val activeTripFlow =
        combine(repos.tripRepository.observeTrips(), preferencesRepository.preferences) { trips, prefs ->
            (trips.firstOrNull { it.id == prefs.activeTripId } ?: trips.firstOrNull()) to prefs
        }

    private val tripItemsFlow =
        activeTripFlow.flatMapLatest { (trip, _) ->
            if (trip == null) flowOf(emptyList()) else repos.checklistRepository.observeTripItems(trip.id)
        }

    private val swapsFlow =
        activeTripFlow.flatMapLatest { (trip, _) -> repos.kitSwapRepository.observeKitSwaps(trip?.id) }

    private val controlsFlow =
        combine(selectedTab, airlineSearch, csvDraftText, statusMessage) { tab, query, csvDraft, msg ->
            ToolboxControls(tab = tab, airlineSearch = query, csvDraftText = csvDraft, statusMessage = msg)
        }

    val uiState: StateFlow<ToolboxUiState> =
        combine(
            activeTripFlow,
            tripItemsFlow,
            swapsFlow,
            entitlementRepository.tier,
            controlsFlow,
        ) { tripAndPrefs, items, swaps, tier, controls ->
            buildToolboxUiState(tripAndPrefs, items, swaps, tier, controls)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ToolboxUiState(),
        )

    fun dispatch(action: ToolboxAction) {
        when (action) {
            is ToolboxAction.SelectTab -> {
                selectedTab.value = action.tab
                savedStateHandle[KEY_SELECTED_TAB] = action.tab.name
            }
            is ToolboxAction.SetAirlineSearch -> {
                airlineSearch.value = action.query
                savedStateHandle[KEY_AIRLINE_SEARCH] = action.query
            }
            is ToolboxAction.SetCsvDraft -> csvDraftText.value = action.csvText.take(MAX_CSV_PASTE_CHARS)
            is ToolboxAction.ShowStatus -> statusMessage.value = action.message
            is ToolboxAction.ClearStatus -> statusMessage.value = null
            is ToolboxAction.EnableProPreview -> viewModelScope.launch {
                entitlementRepository.setPreviewTier(AppTier.PRO)
            }
            else -> dispatchToolAction(action)
        }
    }

    fun importCsvFromUri(context: Context, uri: Uri) {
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
                importCsv(content)
            } else {
                statusMessage.value = UiText.Resource(R.string.error_read_csv_file)
            }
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

    private fun dispatchToolAction(action: ToolboxAction) {
        when (action) {
            is ToolboxAction.BindAirline ->
                updateActiveTrip(
                    UiText.Resource(R.string.status_airline_bound, action.preset.airlineName, action.preset.iataCode),
                ) {
                    it.copy(airlinePresetId = action.preset.id)
                }
            is ToolboxAction.SetBagMode -> updateActiveTrip { it.copy(bagMode = action.mode) }
            is ToolboxAction.ToggleKitSwap -> viewModelScope.launch {
                repos.kitSwapRepository.toggleKitSwapEnabled(action.pairId, action.enabled)
            }
            is ToolboxAction.AddCustomSwap -> viewModelScope.launch {
                repos.kitSwapRepository.upsertKitSwap(action.pair.copy(tripId = uiState.value.activeTrip?.id))
                statusMessage.value = UiText.Resource(R.string.status_added_swap, action.pair.name)
            }
            is ToolboxAction.AddMember -> addGroupMember(action.name)
            is ToolboxAction.RemoveMember -> removeGroupMember(action.memberId)
            is ToolboxAction.AutoBalanceGroup -> {
                val trip = uiState.value.activeTrip ?: return
                viewModelScope.launch {
                    repos.checklistRepository.autoBalanceGroupSplit(trip.id)
                    statusMessage.value = UiText.Resource(R.string.status_auto_balanced_group, trip.groupMembers.size)
                }
            }
            is ToolboxAction.ToggleSharedItem -> viewModelScope.launch {
                val targetMember = if (action.isShared) action.memberId else null
                repos.checklistRepository.assignTripItemMember(action.item.id, targetMember, action.isShared)
            }
            is ToolboxAction.ImportCsv -> importCsv(action.csvText)
            else -> Unit
        }
    }

    private fun updateActiveTrip(status: UiText? = null, transform: (Trip) -> Trip) {
        val trip = uiState.value.activeTrip ?: return
        viewModelScope.launch {
            repos.tripRepository.updateTrip(transform(trip))
            if (status != null) statusMessage.value = status
        }
    }

    private fun addGroupMember(name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val member = GroupMember(id = "hiker_${System.currentTimeMillis()}", name = clean)
        updateActiveTrip(UiText.Resource(R.string.status_added_hiker, clean)) { trip ->
            trip.copy(groupMembers = trip.groupMembers + member)
        }
    }

    private fun removeGroupMember(memberId: String) {
        val state = uiState.value
        val trip = state.activeTrip ?: return
        if (trip.groupMembers.size <= 1) return
        viewModelScope.launch {
            state.tripItems
                .filter { it.assignedMemberId == memberId }
                .forEach { repos.checklistRepository.assignTripItemMember(it.id, null, it.isShared) }
            repos.tripRepository.updateTrip(
                trip.copy(groupMembers = trip.groupMembers.filterNot { it.id == memberId }),
            )
        }
    }

    private fun importCsv(csvText: String) {
        val trip = uiState.value.activeTrip ?: return
        viewModelScope.launch {
            val result =
                repos.checklistRepository.importLighterPackCsvIntoTrip(
                    tripId = trip.id,
                    csvText = csvText,
                    alsoAddToLocker = true,
                )
            widgetRefreshTrigger.refresh()
            statusMessage.value =
                if (result.items.isEmpty()) {
                    UiText.Resource(R.string.status_csv_no_rows)
                } else {
                    UiText.Resource(R.string.status_csv_imported, result.items.size, trip.name)
                }
        }
    }

    companion object {
        private const val KEY_SELECTED_TAB = "toolbox_selected_tab"
        private const val KEY_AIRLINE_SEARCH = "toolbox_airline_search"
        private const val MAX_CSV_PASTE_CHARS = 2_000_000

        private fun restoreTab(savedStateHandle: SavedStateHandle): ToolboxTab {
            val name = savedStateHandle.get<String>(KEY_SELECTED_TAB) ?: return ToolboxTab.AIRLINE
            return runCatching { ToolboxTab.valueOf(name) }.getOrDefault(ToolboxTab.AIRLINE)
        }

        fun factory(container: AppContainer): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = ToolboxViewModel(
                repos =
                ToolboxRepos(
                    tripRepository = container.tripRepository,
                    checklistRepository = container.tripChecklistRepository,
                    kitSwapRepository = container.kitSwapRepository,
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

private data class ToolboxControls(
    val tab: ToolboxTab,
    val airlineSearch: String,
    val csvDraftText: String,
    val statusMessage: UiText?,
)

private fun buildToolboxUiState(
    tripAndPrefs: Pair<Trip?, UserPreferences>,
    items: List<TripItem>,
    swaps: List<KitSwapPair>,
    tier: AppTier,
    controls: ToolboxControls,
): ToolboxUiState {
    val (trip, prefs) = tripAndPrefs
    val summary = WeightMatrixEngine.summarize(items, trip?.targetBaseWeightGrams)
    val airline = AirlineCatalog.findById(trip?.airlinePresetId)
    val mode = trip?.bagMode ?: AirlineBagMode.CARRY_ON
    val validation = AirlineWeightValidator.validate(summary.totalPackWeightGrams, airline, mode, items)
    val q = controls.airlineSearch.trim().lowercase()
    val matching =
        AirlineCatalog.ALL.filter {
            q.isBlank() ||
                it.airlineName.lowercase().contains(q) ||
                it.iataCode.lowercase().contains(q) ||
                it.region.lowercase().contains(q)
        }
    val members = trip?.groupMembers ?: listOf(GroupMember("self", "Me"))
    return ToolboxUiState(
        selectedTab = controls.tab,
        activeTrip = trip,
        tripItems = items,
        weightSummary = summary,
        selectedAirline = airline,
        bagMode = mode,
        airlineValidation = validation,
        fleetResults = AirlineWeightValidator.validateFleet(summary.totalPackWeightGrams, mode, matching),
        airlineSearch = controls.airlineSearch,
        kitSwapSummary = KitSwapSimulator.simulate(summary.baseWeightGrams, swaps),
        groupSplitSummary = GroupGearSplitEngine.analyze(items, members),
        preferences = prefs,
        tier = tier,
        csvDraftText = controls.csvDraftText,
        statusMessage = controls.statusMessage,
        isLoaded = true,
    )
}
