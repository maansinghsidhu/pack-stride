package io.appfactory.packstride.ui.screens.trips

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.R
import io.appfactory.packstride.data.catalog.StarterCatalog
import io.appfactory.packstride.data.export.TripManifestRenderer
import io.appfactory.packstride.domain.engine.LighterPackCsvCodec
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.StarterTemplate
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.runCatchingCancellable
import io.appfactory.packstride.ui.components.CategoryStackedBarChart
import io.appfactory.packstride.ui.components.PackProgressRing
import io.appfactory.packstride.ui.components.TopographicContourCard
import io.appfactory.packstride.ui.theme.MonoMetrics
import io.appfactory.packstride.ui.theme.categoryColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TripsScreen(viewModel: TripsViewModel, openNewTripTrigger: Int, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreateTrip by rememberSaveable { mutableStateOf(false) }
    var showAddItem by rememberSaveable { mutableStateOf(false) }
    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    var lastHandledTrigger by rememberSaveable { mutableIntStateOf(0) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(openNewTripTrigger) {
        if (openNewTripTrigger > lastHandledTrigger) {
            lastHandledTrigger = openNewTripTrigger
            showCreateTrip = true
        }
    }

    LaunchedEffect(state.isDataLoaded, state.activeTrip) {
        if (state.isDataLoaded && state.activeTrip == null) {
            showAddItem = false
            showExportDialog = false
            showDeleteConfirm = false
        }
    }

    LaunchedEffect(exportStatus) {
        val msg = exportStatus ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        exportStatus = null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (state.activeTrip != null) {
                FloatingActionButton(
                    onClick = { showAddItem = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("btn_add_from_locker"),
                ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_add_gear_to_trip)) }
            }
        },
    ) { innerPadding ->
        TripsScaffoldBody(
            state = state,
            innerPadding = innerPadding,
            onAction = viewModel::onAction,
            onOpenNewTrip = { showCreateTrip = true },
            onOpenExport = { showExportDialog = true },
            onOpenDelete = { showDeleteConfirm = true },
        )
    }

    TripsDialogHost(
        state = state,
        viewModel = viewModel,
        showCreateTrip = showCreateTrip,
        showAddItem = showAddItem,
        showExportDialog = showExportDialog,
        showDeleteConfirm = showDeleteConfirm,
        onDismissCreate = { showCreateTrip = false },
        onDismissAdd = { showAddItem = false },
        onDismissExport = { showExportDialog = false },
        onDismissDelete = { showDeleteConfirm = false },
        onExportError = { exportStatus = it },
    )
}

@Composable
private fun TripsScaffoldBody(
    state: TripsUiState,
    innerPadding: PaddingValues,
    onAction: (TripsAction) -> Unit,
    onOpenNewTrip: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenDelete: () -> Unit,
) {
    val trip = state.activeTrip
    if (!state.isDataLoaded) {
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    } else if (trip == null) {
        EmptyTripsState(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(20.dp),
            onCreateNew = onOpenNewTrip,
            onUseTemplate = { onAction(TripsAction.CreateFromTemplate(it)) },
        )
    } else {
        TripsContentList(
            trip = trip,
            state = state,
            contentPadding = innerPadding,
            onAction = onAction,
            onOpenNewTrip = onOpenNewTrip,
            onOpenExport = onOpenExport,
            onOpenDelete = onOpenDelete,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun TripsContentList(
    trip: Trip,
    state: TripsUiState,
    contentPadding: PaddingValues,
    onAction: (TripsAction) -> Unit,
    onOpenNewTrip: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unit = state.preferences.preferredWeightUnit
    val haptics = LocalHapticFeedback.current

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 12.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "trip_selector") {
            TripSelectorBar(
                trips = state.trips,
                activeTrip = trip,
                onSelectTrip = { onAction(TripsAction.SelectTrip(it)) },
                onNewTrip = onOpenNewTrip,
                onExport = onOpenExport,
            )
        }
        item(key = "hero_card") {
            TripHeroInstrumentation(trip = trip, state = state, unit = unit, onDeleteTrip = onOpenDelete)
        }
        item(key = "chart_card") {
            CategoryChartCard(state = state, unit = unit, onSelectCategory = {
                onAction(TripsAction.SelectCategory(it))
            })
        }
        item(key = "filter_strip") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChecklistFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = state.selectedFilter == filter,
                        onClick = { onAction(TripsAction.SelectFilter(filter)) },
                        label = { Text(stringResource(filter.labelRes)) },
                        modifier = Modifier.testTag("filter_chip_${filter.name}"),
                    )
                }
            }
        }
        if (state.filteredItems.isEmpty()) {
            item(key = "empty_filter") {
                FilteredEmptyCard(
                    onReset = {
                        onAction(TripsAction.SelectCategory(null))
                        onAction(TripsAction.SelectFilter(ChecklistFilter.ALL))
                    },
                )
            }
        } else {
            items(state.filteredItems, key = { it.id }) { item ->
                TripChecklistRow(
                    item = item,
                    unit = unit,
                    onTogglePacked = {
                        if (state.preferences.hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onAction(TripsAction.TogglePacked(item))
                    },
                    onIncrement = { onAction(TripsAction.UpdateQuantity(item, 1)) },
                    onDecrement = { onAction(TripsAction.UpdateQuantity(item, -1)) },
                    onDelete = { onAction(TripsAction.DeleteTripItem(item.id)) },
                )
            }
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun CategoryChartCard(
    state: TripsUiState,
    unit: WeightUnit,
    onSelectCategory: (io.appfactory.packstride.domain.model.GearCategory?) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.trips_matrix_title), style = MaterialTheme.typography.titleSmall)
                if (state.selectedCategory != null) {
                    Text(
                        text = stringResource(R.string.trips_clear_slice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("btn_clear_category_slice").clickable { onSelectCategory(null) },
                    )
                }
            }
            CategoryStackedBarChart(
                slices = state.summary.categorySlices,
                selectedCategory = state.selectedCategory,
                unit = unit,
                onSelectCategory = onSelectCategory,
            )
        }
    }
}

@Composable
private fun FilteredEmptyCard(onReset: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.trips_filtered_empty), style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(onClick = onReset, modifier = Modifier.testTag("btn_show_all_items")) {
                Text(stringResource(R.string.trips_show_all_items))
            }
        }
    }
}

@Composable
private fun TripsDialogHost(
    state: TripsUiState,
    viewModel: TripsViewModel,
    showCreateTrip: Boolean,
    showAddItem: Boolean,
    showExportDialog: Boolean,
    showDeleteConfirm: Boolean,
    onDismissCreate: () -> Unit,
    onDismissAdd: () -> Unit,
    onDismissExport: () -> Unit,
    onDismissDelete: () -> Unit,
    onExportError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (showCreateTrip) {
        CreateTripDialog(
            defaultTargetGrams = state.preferences.defaultTargetBaseWeightGrams,
            preferredUnit = state.preferences.preferredWeightUnit,
            onDismiss = onDismissCreate,
            onCreateBlank = { name, sub, target ->
                viewModel.onAction(TripsAction.CreateBlankTrip(name, sub, target))
            },
            onUseTemplate = { viewModel.onAction(TripsAction.CreateFromTemplate(it)) },
        )
    }
    if (showAddItem && (state.activeTrip != null || !state.isDataLoaded)) {
        AddTripItemDialog(
            masterGear = state.masterGear,
            preferredUnit = state.preferences.preferredWeightUnit,
            onDismiss = onDismissAdd,
            onPickFromLocker = { viewModel.onAction(TripsAction.AddLockerItem(it)) },
            onQuickCreate = { n, w, c, cls, shared ->
                viewModel.onAction(TripsAction.QuickAddNewItem(n, w, c, cls, shared))
            },
        )
    }
    if (showExportDialog && (state.activeTrip != null || !state.isDataLoaded)) {
        TripExportDialogHost(
            state = state,
            viewModel = viewModel,
            context = context,
            scope = scope,
            onDismiss = onDismissExport,
            onExportError = onExportError,
        )
    }
    if (showDeleteConfirm && (state.activeTrip != null || !state.isDataLoaded)) {
        val activeTripTitle = state.activeTrip?.let { localizedTripTitle(it) }.orEmpty()
        AlertDialog(
            onDismissRequest = onDismissDelete,
            modifier = Modifier.semantics { testTagsAsResourceId = true },
            title = { Text(stringResource(R.string.trips_delete_title)) },
            text = { Text(stringResource(R.string.trips_delete_message, activeTripTitle)) },
            confirmButton = {
                Button(
                    enabled = state.activeTrip != null,
                    onClick = {
                        viewModel.onAction(TripsAction.DeleteActiveTrip)
                        onDismissDelete()
                    },
                    modifier = Modifier.testTag("btn_confirm_delete_trip"),
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete, modifier = Modifier.testTag("btn_cancel_delete_trip")) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TripExportDialogHost(
    state: TripsUiState,
    viewModel: TripsViewModel,
    context: Context,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onExportError: (String) -> Unit,
) {
    val tripName = state.activeTrip?.let { localizedTripTitle(it) }.orEmpty()
    val md = viewModel.buildExportMarkdown().orEmpty()
    ExportTripDialog(
        tripName = tripName,
        markdownPreview = md,
        isPro = state.tier == AppTier.PRO,
        onDismiss = onDismiss,
        onShareMarkdown = {
            val activeTrip = state.activeTrip ?: return@ExportTripDialog
            runCatching {
                TripManifestRenderer.shareText(
                    context,
                    md,
                    context.getString(R.string.share_markdown_subject, activeTrip.name),
                    context.getString(R.string.share_markdown_chooser),
                )
            }.onFailure { onExportError(context.getString(R.string.error_no_share_app)) }
        },
        onSharePlainText = {
            val activeTrip = state.activeTrip ?: return@ExportTripDialog
            val plain = viewModel.buildExportPlainText().orEmpty()
            runCatching {
                TripManifestRenderer.shareText(
                    context,
                    plain,
                    context.getString(R.string.share_plain_subject, activeTrip.name),
                    context.getString(R.string.share_plain_chooser),
                )
            }.onFailure { onExportError(context.getString(R.string.error_no_share_app)) }
        },
        onExportLighterPackCsv = { shareCsvArtifact(context, scope, state, onExportError) },
        onExportVisualPng = { shareVisualPngArtifact(context, scope, viewModel, state, onExportError) },
        onExportPdfManifest = { sharePdfArtifact(context, scope, viewModel, onExportError) },
    )
}

private fun shareCsvArtifact(context: Context, scope: CoroutineScope, state: TripsUiState, onError: (String) -> Unit) {
    val appContext = context.applicationContext
    scope.launch {
        runCatchingCancellable {
            val csv = LighterPackCsvCodec.exportCsv(state.allItems, state.preferences.preferredWeightUnit)
            val file =
                withContext(Dispatchers.IO) {
                    TripManifestRenderer.writeTextArtifact(appContext, "packstride-lighterpack.csv", csv)
                }
            TripManifestRenderer.shareFile(context, file, "text/csv", context.getString(R.string.share_csv_chooser))
        }.onFailure { onError(context.getString(R.string.error_export_csv)) }
    }
}

private fun shareVisualPngArtifact(
    context: Context,
    scope: CoroutineScope,
    viewModel: TripsViewModel,
    state: TripsUiState,
    onError: (String) -> Unit,
) {
    val model = viewModel.buildManifestModel() ?: return
    val appContext = context.applicationContext
    scope.launch {
        runCatchingCancellable {
            val file =
                withContext(Dispatchers.IO) {
                    TripManifestRenderer.renderVisualGridPng(appContext, model, state.summary.categorySlices)
                }
            TripManifestRenderer.shareFile(context, file, "image/png", context.getString(R.string.share_png_chooser))
        }.onFailure { onError(context.getString(R.string.error_export_png)) }
    }
}

private fun sharePdfArtifact(
    context: Context,
    scope: CoroutineScope,
    viewModel: TripsViewModel,
    onError: (String) -> Unit,
) {
    val model = viewModel.buildManifestModel() ?: return
    val appContext = context.applicationContext
    scope.launch {
        runCatchingCancellable {
            val file = withContext(Dispatchers.IO) { TripManifestRenderer.renderPdfManifest(appContext, model) }
            TripManifestRenderer.shareFile(
                context,
                file,
                "application/pdf",
                context.getString(R.string.share_pdf_chooser),
            )
        }.onFailure { onError(context.getString(R.string.error_export_pdf)) }
    }
}

@Composable
private fun TripSelectorBar(
    trips: List<Trip>,
    activeTrip: Trip,
    onSelectTrip: (Long) -> Unit,
    onNewTrip: () -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()).testTag("trip_selector_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            trips.forEach { trip ->
                FilterChip(
                    selected = trip.id == activeTrip.id,
                    onClick = { onSelectTrip(trip.id) },
                    label = { Text(localizedTripTitle(trip), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("trip_chip_${trip.id}"),
                )
            }
        }
        IconButton(onClick = onExport, modifier = Modifier.size(48.dp).testTag("btn_export_trip")) {
            Icon(Icons.Default.IosShare, contentDescription = stringResource(R.string.cd_export_packing_list))
        }
        OutlinedButton(onClick = onNewTrip, modifier = Modifier.testTag("btn_new_trip")) {
            Text(stringResource(R.string.btn_plus_trip), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TripHeroInstrumentation(trip: Trip, state: TripsUiState, unit: WeightUnit, onDeleteTrip: () -> Unit) {
    val summary = state.summary
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(localizedTripTitle(trip), style = MaterialTheme.typography.headlineSmall)
                    val subtitle = localizedTripSubtitle(trip)
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    summary.baseWeightDeltaFromTargetGrams?.let { delta ->
                        TargetDeltaBadge(delta = delta, unit = unit)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PackProgressRing(
                        progress = summary.packProgressFraction,
                        packedLabel = "${summary.packedItemUnits}/${summary.totalItemUnits}",
                    )
                    IconButton(
                        onClick = onDeleteTrip,
                        modifier = Modifier.size(48.dp).testTag("btn_delete_trip"),
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = stringResource(R.string.cd_delete_trip),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HeroMetricStrip(summary = summary, unit = unit)
        }
    }
}

@Composable
private fun TargetDeltaBadge(delta: Double, unit: WeightUnit) {
    val label =
        if (delta <= 0.0) {
            stringResource(R.string.trips_under_target, WeightUnitConverter.format(-delta, unit))
        } else {
            stringResource(R.string.trips_over_target, WeightUnitConverter.format(delta, unit))
        }
    Spacer(modifier = Modifier.height(6.dp))
    Surface(
        shape = RoundedCornerShape(8.dp),
        color =
        if (delta <= 0.0) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color =
            if (delta <= 0.0) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun HeroMetricStrip(summary: io.appfactory.packstride.domain.model.PackWeightSummary, unit: WeightUnit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MetricCell(
            label = stringResource(R.string.metric_base_weight),
            value = WeightUnitConverter.format(summary.baseWeightGrams, unit),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        MetricCell(
            label = stringResource(R.string.metric_pack_total),
            value = WeightUnitConverter.format(summary.totalPackWeightGrams, unit),
            accent = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.weight(1f),
        )
        MetricCell(
            label = stringResource(R.string.metric_skin_out),
            value = WeightUnitConverter.format(summary.skinOutWeightGrams, unit),
            accent = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun MetricCell(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MonoMetrics.Medium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TripChecklistRow(
    item: TripItem,
    unit: WeightUnit,
    onTogglePacked: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color =
        if (item.isPacked) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PackCheckButton(itemId = item.id, isPacked = item.isPacked, onClick = onTogglePacked)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (item.isPacked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(categoryColor(item.category)))
                    Text(
                        text = "${stringResource(item.category.shortNameRes)} · ${
                            stringResource(item.classification.labelRes)
                        }",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        text = WeightUnitConverter.format(item.lineWeightGrams, unit),
                        style = MonoMetrics.Small,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }
            QuantityStepper(
                itemId = item.id,
                quantity = item.quantity,
                onDecrement = onDecrement,
                onIncrement = onIncrement,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun PackCheckButton(itemId: Long, isPacked: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.size(48.dp).testTag("check_item_$itemId").clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(
                    if (isPacked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isPacked) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = stringResource(R.string.cd_packed),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun QuantityStepper(
    itemId: Long,
    quantity: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onDecrement,
            enabled = quantity > 1,
            modifier = Modifier.size(48.dp).testTag("qty_minus_$itemId"),
        ) {
            Icon(
                Icons.Default.Remove,
                contentDescription = stringResource(R.string.cd_decrease_qty),
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = "$quantity",
            style = MonoMetrics.Small,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 24.dp),
        )
        IconButton(onClick = onIncrement, modifier = Modifier.size(48.dp).testTag("qty_plus_$itemId")) {
            Icon(
                Icons.Default.Add,
                contentDescription = stringResource(R.string.cd_increase_qty),
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp).testTag("delete_item_$itemId")) {
            Icon(
                Icons.Default.Delete,
                contentDescription = stringResource(R.string.cd_remove_from_trip),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun EmptyTripsState(
    modifier: Modifier = Modifier,
    onCreateNew: () -> Unit,
    onUseTemplate: (StarterTemplate) -> Unit,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.trips_empty_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            stringResource(R.string.trips_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onCreateNew, modifier = Modifier.testTag("btn_new_trip")) {
            Text(stringResource(R.string.trips_btn_create_custom))
        }
        Spacer(modifier = Modifier.height(12.dp))
        StarterCatalog.TEMPLATES.forEach { template ->
            val templateTitle = template.nameRes?.let { stringResource(it) } ?: template.name
            OutlinedButton(
                onClick = { onUseTemplate(template) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) { Text(stringResource(R.string.trips_template_items_format, templateTitle, template.items.size)) }
        }
    }
}

@Composable
private fun localizedTripTitle(trip: Trip): String {
    val template = trip.templateKey?.let { key -> StarterCatalog.TEMPLATES.firstOrNull { it.key == key } }
    val nameRes = template?.nameRes
    return if (nameRes != null) stringResource(nameRes) else trip.name
}

@Composable
private fun localizedTripSubtitle(trip: Trip): String {
    val template = trip.templateKey?.let { key -> StarterCatalog.TEMPLATES.firstOrNull { it.key == key } }
    val subtitleRes = template?.subtitleRes
    return if (subtitleRes != null) stringResource(subtitleRes) else trip.subtitle
}
