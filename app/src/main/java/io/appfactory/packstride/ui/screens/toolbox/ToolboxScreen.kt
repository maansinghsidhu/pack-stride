package io.appfactory.packstride.ui.screens.toolbox

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.data.export.TripManifestRenderer
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.EntitlementGate
import io.appfactory.packstride.domain.model.ProFeature
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.ui.components.ProGateBanner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ToolboxScreen(
    viewModel: ToolboxViewModel,
    incomingSharedText: String?,
    onConsumeSharedText: () -> Unit,
    onOpenPlans: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val csvPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    val content =
                        runCatching {
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            }
                        }.getOrNull()
                    if (!content.isNullOrBlank()) {
                        viewModel.dispatch(ToolboxAction.ImportCsv(content))
                    } else {
                        viewModel.dispatch(ToolboxAction.ShowStatus("Could not read selected CSV file."))
                    }
                }
            }
        }

    LaunchedEffect(incomingSharedText, state.isLoaded, state.tier, state.activeTrip?.id) {
        if (incomingSharedText.isNullOrBlank() || !state.isLoaded) return@LaunchedEffect
        when {
            state.tier != AppTier.PRO -> {
                viewModel.dispatch(
                    ToolboxAction.ShowStatus("PackStride Pro unlocks LighterPack CSV import."),
                )
            }
            state.activeTrip == null -> {
                viewModel.dispatch(
                    ToolboxAction.ShowStatus("Create or select a trip first to import shared CSV."),
                )
            }
            else -> {
                viewModel.dispatch(ToolboxAction.SelectTab(ToolboxTab.CSV_MANIFEST))
                viewModel.dispatch(ToolboxAction.ImportCsv(incomingSharedText))
            }
        }
        onConsumeSharedText()
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.dispatch(ToolboxAction.ClearStatus)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ToolboxTabStrip(selectedTab = state.selectedTab) {
                viewModel.dispatch(ToolboxAction.SelectTab(it))
            }
            ToolboxFeatureBody(
                state = state,
                viewModel = viewModel,
                onOpenPlans = onOpenPlans,
                onPickCsv = {
                    csvPicker.launch(
                        arrayOf(
                            "text/*",
                            "text/csv",
                            "text/comma-separated-values",
                            "application/csv",
                            "application/vnd.ms-excel",
                        ),
                    )
                },
                context = context,
                scope = scope,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToolboxTabStrip(selectedTab: ToolboxTab, onSelect: (ToolboxTab) -> Unit) {
    val tags =
        mapOf(
            ToolboxTab.AIRLINE to "tool_tab_airline",
            ToolboxTab.SWAPS to "tool_tab_swaps",
            ToolboxTab.GROUP to "tool_tab_group",
            ToolboxTab.CSV_MANIFEST to "tool_tab_csv",
        )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolboxTab.entries.forEach { tab ->
            FilterChip(
                selected = selectedTab == tab,
                onClick = { onSelect(tab) },
                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(tags[tab].orEmpty()),
            )
        }
    }
}

@Composable
private fun ToolboxFeatureBody(
    state: ToolboxUiState,
    viewModel: ToolboxViewModel,
    onOpenPlans: () -> Unit,
    onPickCsv: () -> Unit,
    context: Context,
    scope: CoroutineScope,
) {
    val required =
        when (state.selectedTab) {
            ToolboxTab.AIRLINE -> ProFeature.AIRLINE_VALIDATOR
            ToolboxTab.SWAPS -> ProFeature.KIT_SWAP_SIMULATOR
            ToolboxTab.GROUP -> ProFeature.GROUP_GEAR_SPLIT
            ToolboxTab.CSV_MANIFEST -> ProFeature.LIGHTERPACK_CSV
        }

    if (!EntitlementGate.isUnlocked(state.tier, required)) {
        ProGateBanner(feature = required, onUnlockPreview = onOpenPlans)
        FreeTeaserCard(state = state)
        return
    }

    if (state.activeTrip == null) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Create or select a trip on the Trips tab to validate airlines, balance group gear, " +
                    "or export manifests.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp),
            )
        }
        return
    }

    when (state.selectedTab) {
        ToolboxTab.AIRLINE ->
            AirlineValidatorSection(
                state = state,
                onSearchChange = { viewModel.dispatch(ToolboxAction.SetAirlineSearch(it)) },
                onSelectMode = { viewModel.dispatch(ToolboxAction.SetBagMode(it)) },
                onSelectAirline = { viewModel.dispatch(ToolboxAction.BindAirline(it)) },
            )
        ToolboxTab.SWAPS ->
            KitSwapSimulatorSection(
                state = state,
                onToggleSwap = { id, on -> viewModel.dispatch(ToolboxAction.ToggleKitSwap(id, on)) },
                onAddSwap = { viewModel.dispatch(ToolboxAction.AddCustomSwap(it)) },
            )
        ToolboxTab.GROUP ->
            GroupSplitSection(
                state = state,
                onAddMember = { viewModel.dispatch(ToolboxAction.AddMember(it)) },
                onRemoveMember = { viewModel.dispatch(ToolboxAction.RemoveMember(it)) },
                onAutoBalance = { viewModel.dispatch(ToolboxAction.AutoBalanceGroup) },
                onToggleShared = { item, shared, member ->
                    viewModel.dispatch(ToolboxAction.ToggleSharedItem(item, shared, member))
                },
            )
        ToolboxTab.CSV_MANIFEST ->
            CsvAndManifestSection(
                onPickCsvFile = onPickCsv,
                onImportCsv = { viewModel.dispatch(ToolboxAction.ImportCsv(it)) },
                onExportCsv = { shareCsvExport(context, scope, viewModel) },
                onExportPng = { sharePngExport(context, scope, viewModel, state) },
                onExportPdf = { sharePdfExport(context, scope, viewModel) },
            )
    }
}

private fun shareCsvExport(context: Context, scope: CoroutineScope, viewModel: ToolboxViewModel) {
    scope.launch {
        runCatching {
            val csv = viewModel.buildLighterPackCsv()
            val file =
                withContext(Dispatchers.IO) {
                    TripManifestRenderer.writeTextArtifact(context, "packstride-lighterpack.csv", csv)
                }
            TripManifestRenderer.shareFile(context, file, "text/csv", "Share LighterPack CSV")
        }.onFailure {
            viewModel.dispatch(ToolboxAction.ShowStatus("Unable to export LighterPack CSV."))
        }
    }
}

private fun sharePngExport(
    context: Context,
    scope: CoroutineScope,
    viewModel: ToolboxViewModel,
    state: ToolboxUiState,
) {
    val model =
        viewModel.buildManifestModel() ?: run {
            viewModel.dispatch(ToolboxAction.ShowStatus("Select an active trip first."))
            return
        }
    scope.launch {
        runCatching {
            val file =
                withContext(Dispatchers.IO) {
                    TripManifestRenderer.renderVisualGridPng(context, model, state.weightSummary.categorySlices)
                }
            TripManifestRenderer.shareFile(context, file, "image/png", "Share Visual Gear-Grid PNG")
        }.onFailure {
            viewModel.dispatch(ToolboxAction.ShowStatus("Unable to generate visual gear-grid PNG."))
        }
    }
}

private fun sharePdfExport(context: Context, scope: CoroutineScope, viewModel: ToolboxViewModel) {
    val model =
        viewModel.buildManifestModel() ?: run {
            viewModel.dispatch(ToolboxAction.ShowStatus("Select an active trip first."))
            return
        }
    scope.launch {
        runCatching {
            val file = withContext(Dispatchers.IO) { TripManifestRenderer.renderPdfManifest(context, model) }
            TripManifestRenderer.shareFile(context, file, "application/pdf", "Share PDF Trip Manifest")
        }.onFailure {
            viewModel.dispatch(ToolboxAction.ShowStatus("Unable to generate PDF trip manifest."))
        }
    }
}

@Composable
private fun FreeTeaserCard(state: ToolboxUiState) {
    val unit = state.preferences.preferredWeightUnit
    val packStr = WeightUnitConverter.format(state.weightSummary.totalPackWeightGrams, unit)
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Live Trip Preview (${state.activeTrip?.name ?: "None"})",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Current Pack Weight: $packStr · Upgrade to PackStride Pro to unlock 42+ global airlines, " +
                    "Kit A/B gram-shave simulator, Group Gear Split, and CSV/PNG/PDF exports.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
