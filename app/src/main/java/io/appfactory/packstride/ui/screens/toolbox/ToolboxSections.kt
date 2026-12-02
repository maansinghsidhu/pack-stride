package io.appfactory.packstride.ui.screens.toolbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.AirlineBagMode
import io.appfactory.packstride.domain.model.AirlinePreset
import io.appfactory.packstride.domain.model.AirlineValidationResult
import io.appfactory.packstride.domain.model.AirlineValidationStatus
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.KitSwapPair
import io.appfactory.packstride.domain.model.KitSwapPairDelta
import io.appfactory.packstride.domain.model.KitSwapSummary
import io.appfactory.packstride.domain.model.MemberLoadSummary
import io.appfactory.packstride.domain.model.TripItem
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.ui.components.AirlineScaleGauge
import io.appfactory.packstride.ui.components.TopographicContourCard
import io.appfactory.packstride.ui.theme.MonoMetrics

@Composable
fun AirlineValidatorSection(
    state: ToolboxUiState,
    onSearchChange: (String) -> Unit,
    onSelectMode: (AirlineBagMode) -> Unit,
    onSelectAirline: (AirlinePreset) -> Unit,
) {
    val unit = state.preferences.preferredWeightUnit
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.airlineValidation?.let { ActiveAirlineCard(validation = it, unit = unit) }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AirlineBagMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.bagMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("bag_mode_${mode.name}"),
                )
            }
        }
        OutlinedTextField(
            value = state.airlineSearch,
            onValueChange = onSearchChange,
            label = { Text("Search 42+ Global Airlines (IATA or region)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_airline_search"),
        )
        state.fleetResults.forEach { res ->
            AirlinePresetRow(
                res = res,
                isSelected = res.airline.id == state.selectedAirline.id,
                unit = unit,
                onClick = { onSelectAirline(res.airline) },
            )
        }
    }
}

@Composable
private fun ActiveAirlineCard(validation: AirlineValidationResult, unit: WeightUnit) {
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${validation.airline.airlineName} (${validation.airline.iataCode})",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                AirlineStatusBadge(status = validation.status)
            }
            AirlineScaleGauge(utilizationFraction = validation.utilizationFraction, status = validation.status)
            val capStr = validation.limitGrams?.let { WeightUnitConverter.format(it, unit) } ?: "Unrestricted"
            val bagStr = WeightUnitConverter.format(validation.actualBagGrams, unit)
            val deltaText =
                when {
                    validation.limitGrams == null -> validation.airline.dimensionsSummary
                    validation.deltaGrams >= 0 -> "${WeightUnitConverter.format(validation.deltaGrams, unit)} headroom"
                    else -> "Trim ${WeightUnitConverter.format(-validation.deltaGrams, unit)} to clear limit"
                }
            Text("Pack: $bagStr / Cap: $capStr ($deltaText)", style = MonoMetrics.Small)
            if (validation.trimCandidates.isNotEmpty()) {
                Text(
                    "Heaviest items to trim: ${validation.trimCandidates.take(3).joinToString { it.name }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AirlineStatusBadge(status: AirlineValidationStatus) {
    val label =
        when (status) {
            AirlineValidationStatus.PASS_SAFE -> "PASS · SAFE MARGIN"
            AirlineValidationStatus.NEAR_LIMIT -> "NEAR LIMIT"
            AirlineValidationStatus.OVERWEIGHT -> "OVERWEIGHT ALERT"
            AirlineValidationStatus.NO_LIMIT_PUBLISHED -> "NO WEIGHT CAP PUBLISHED"
        }
    val containerColor =
        when (status) {
            AirlineValidationStatus.OVERWEIGHT -> MaterialTheme.colorScheme.errorContainer
            AirlineValidationStatus.NEAR_LIMIT -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.primaryContainer
        }
    Surface(shape = RoundedCornerShape(8.dp), color = containerColor) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp, 4.dp))
    }
}

@Composable
private fun AirlinePresetRow(
    res: AirlineValidationResult,
    isSelected: Boolean,
    unit: WeightUnit,
    onClick: () -> Unit,
) {
    val capText = res.limitGrams?.let { WeightUnitConverter.format(it, unit) } ?: "No wt cap"
    Surface(
        shape = MaterialTheme.shapes.medium,
        color =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border =
        BorderStroke(
            1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth().testTag("airline_card_${res.airline.iataCode}").clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "${res.airline.iataCode} · ${res.airline.airlineName}",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${res.airline.region} · ${res.airline.dimensionsSummary}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(capText, style = MonoMetrics.Small, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun KitSwapSimulatorSection(
    state: ToolboxUiState,
    onToggleSwap: (Long, Boolean) -> Unit,
    onAddSwap: (KitSwapPair) -> Unit,
) {
    val unit = state.preferences.preferredWeightUnit
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KitSwapSummaryCard(sim = state.kitSwapSummary, unit = unit)
        Button(
            onClick = { showAddDialog = true },
            modifier = Modifier.fillMaxWidth().testTag("btn_add_swap"),
        ) { Text("+ Add Custom Gear Swap") }
        state.kitSwapSummary.pairDeltas.forEach { delta ->
            KitSwapPairCard(delta = delta, unit = unit, onToggle = { onToggleSwap(delta.pair.id, it) })
        }
    }
    if (showAddDialog) {
        AddKitSwapDialog(
            unit = unit,
            onDismiss = { showAddDialog = false },
            onAdd = {
                onAddSwap(it)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun KitSwapSummaryCard(sim: KitSwapSummary, unit: WeightUnit) {
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Kit A vs. Kit B Shave Simulator", style = MaterialTheme.typography.titleMedium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("KIT A BASE", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    Text(
                        WeightUnitConverter.format(sim.kitABaseWeightGrams, unit),
                        style = MonoMetrics.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("KIT B SIMULATED", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    Text(
                        WeightUnitConverter.format(sim.kitBBaseWeightGrams, unit),
                        style = MonoMetrics.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("NET SHAVED", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    Text(
                        WeightUnitConverter.formatDelta(-sim.netSavingsGrams, unit),
                        style = MonoMetrics.Medium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                "${sim.enabledSwapCount} active swaps · ${sim.savingsPercent.toInt()}% base weight reduction",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun KitSwapPairCard(delta: KitSwapPairDelta, unit: WeightUnit, onToggle: (Boolean) -> Unit) {
    val pair = delta.pair
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(pair.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${pair.kitAName} (${WeightUnitConverter.format(pair.kitAGrams, unit)}) -> " +
                        "${pair.kitBName} (${WeightUnitConverter.format(pair.kitBGrams, unit)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Saves ${WeightUnitConverter.format(delta.deltaGrams, unit)}",
                    style = MonoMetrics.Small,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Switch(
                checked = pair.isEnabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("swap_toggle_${pair.id}"),
            )
        }
    }
}

@Composable
private fun AddKitSwapDialog(unit: WeightUnit, onDismiss: () -> Unit, onAdd: (KitSwapPair) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var itemA by rememberSaveable { mutableStateOf("") }
    var weightA by rememberSaveable { mutableStateOf("") }
    var itemB by rememberSaveable { mutableStateOf("") }
    var weightB by rememberSaveable { mutableStateOf("") }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Gear Swap Pair") },
        text = {
            Column(
                modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMsg = null
                    },
                    label = { Text("Swap Label") },
                    singleLine = true,
                )
                OutlinedTextField(value = itemA, onValueChange = {
                    itemA = it
                }, label = { Text("Kit A Item") }, singleLine = true)
                OutlinedTextField(
                    value = weightA,
                    onValueChange = { weightA = it },
                    label = { Text("Kit A Weight (${unit.shortLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(value = itemB, onValueChange = {
                    itemB = it
                }, label = { Text("Kit B Item") }, singleLine = true)
                OutlinedTextField(
                    value = weightB,
                    onValueChange = { weightB = it },
                    label = { Text("Kit B Weight (${unit.shortLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val pair = buildValidatedPair(SwapDraft(title, itemA, weightA, itemB, weightB), unit)
                if (pair == null) {
                    errorMsg = "Fill in all item names and numeric weights"
                    return@Button
                }
                onAdd(pair)
            }) { Text("Add Swap") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private data class SwapDraft(
    val title: String,
    val itemA: String,
    val weightA: String,
    val itemB: String,
    val weightB: String,
)

private fun buildValidatedPair(draft: SwapDraft, unit: WeightUnit): KitSwapPair? {
    val aVal = draft.weightA.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    val bVal = draft.weightB.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
    val validNames = listOf(draft.title, draft.itemA, draft.itemB).all { it.isNotBlank() }
    return if (validNames && aVal != null && bVal != null) {
        KitSwapPair(
            name = draft.title.trim(),
            category = GearCategory.MISC,
            kitAName = draft.itemA.trim(),
            kitAGrams = WeightUnitConverter.toGrams(aVal, unit),
            kitBName = draft.itemB.trim(),
            kitBGrams = WeightUnitConverter.toGrams(bVal, unit),
        )
    } else {
        null
    }
}

@Composable
fun GroupSplitSection(
    state: ToolboxUiState,
    onAddMember: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onAutoBalance: () -> Unit,
    onToggleShared: (TripItem, Boolean, String?) -> Unit,
) {
    val unit = state.preferences.preferredWeightUnit
    val split = state.groupSplitSummary
    var newHiker by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GroupBalanceCard(split = split, unit = unit, onAutoBalance = onAutoBalance)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newHiker,
                onValueChange = { newHiker = it },
                label = { Text("Add Hiker / Traveler") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("input_hiker_name"),
            )
            Button(
                onClick = {
                    if (newHiker.isNotBlank()) {
                        onAddMember(newHiker)
                        newHiker = ""
                    }
                },
                modifier = Modifier.testTag("btn_add_hiker"),
            ) { Text("Add") }
        }
        val maxMemberGrams = split.memberLoads.maxOfOrNull { it.totalLoadGrams }?.coerceAtLeast(1.0) ?: 1.0
        split.memberLoads.forEach { load ->
            HikerLoadCard(
                load = load,
                maxGrams = maxMemberGrams,
                canRemove = split.memberLoads.size > 1,
                unit = unit,
                onRemove = { onRemoveMember(load.member.id) },
            )
        }
        Text("Tap items to mark Shared / Personal", style = MaterialTheme.typography.titleSmall)
        val defaultOwner = state.activeTrip?.groupMembers?.firstOrNull()?.name ?: "Me"
        state.tripItems.forEach { item ->
            val ownerName =
                if (item.isShared) {
                    state.activeTrip?.groupMembers?.firstOrNull { it.id == item.assignedMemberId }?.name
                        ?: "Unassigned"
                } else {
                    defaultOwner
                }
            GroupItemAssignRow(item, ownerName, unit) { onToggleShared(item, !item.isShared, item.assignedMemberId) }
        }
    }
}

@Composable
private fun GroupBalanceCard(
    split: io.appfactory.packstride.domain.model.GroupSplitSummary,
    unit: WeightUnit,
    onAutoBalance: () -> Unit,
) {
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Group Load Balance", style = MaterialTheme.typography.titleMedium)
                Text("${split.balanceScorePercent}%", style = MonoMetrics.Large)
            }
            Text(
                "Avg load: ${WeightUnitConverter.format(split.averageMemberLoadGrams, unit)} · " +
                    "Unassigned shared: ${WeightUnitConverter.format(split.unassignedSharedGrams, unit)}",
                style = MonoMetrics.Small,
            )
            Button(
                onClick = onAutoBalance,
                modifier = Modifier.fillMaxWidth().testTag("btn_auto_balance"),
            ) { Text("Auto-Balance Shared Gear") }
        }
    }
}

@Composable
private fun HikerLoadCard(
    load: MemberLoadSummary,
    maxGrams: Double,
    canRemove: Boolean,
    unit: WeightUnit,
    onRemove: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = load.member.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        WeightUnitConverter.format(load.totalLoadGrams, unit),
                        style = MonoMetrics.Small,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                    if (canRemove) {
                        IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Remove hiker")
                        }
                    }
                }
            }
            LinearProgressIndicator(
                progress = { (load.totalLoadGrams / maxGrams).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
            )
            Text(
                "Personal: ${WeightUnitConverter.format(load.personalGrams, unit)} · " +
                    "Shared: ${WeightUnitConverter.format(load.assignedSharedGrams, unit)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GroupItemAssignRow(item: TripItem, ownerName: String, unit: WeightUnit, onToggle: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${WeightUnitConverter.format(item.lineWeightGrams, unit)} · $ownerName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            FilterChip(
                selected = item.isShared,
                onClick = onToggle,
                label = { Text(if (item.isShared) "Shared" else "Personal", maxLines = 1) },
            )
        }
    }
}

@Composable
fun CsvAndManifestSection(
    onPickCsvFile: () -> Unit,
    onImportCsv: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportPng: () -> Unit,
    onExportPdf: () -> Unit,
) {
    var csvText by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("LighterPack CSV Import & Export", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    csvText =
                        "Item Name,Category,desc,qty,weight,unit,url,price,worn,consumable\n" +
                        "Carbon Trekking Poles,Misc,Pair,1,285,gram,,,,\n" +
                        "Titanium Spork,Kitchen,Long handle,1,16,gram,,,,"
                },
                modifier = Modifier.weight(1f).testTag("btn_load_sample_csv"),
            ) { Text("Load Sample CSV", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(onClick = onPickCsvFile, modifier = Modifier.weight(1f)) {
                Text("Open .csv File", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        OutlinedTextField(
            value = csvText,
            onValueChange = { csvText = it },
            label = { Text("Paste LighterPack CSV here") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth().testTag("input_csv_text"),
        )
        Button(
            onClick = { if (csvText.isNotBlank()) onImportCsv(csvText) },
            enabled = csvText.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("btn_import_csv"),
        ) { Text("Import CSV into Active Trip") }
        Spacer(modifier = Modifier.height(4.dp))
        Text("Printable Visual Manifests & CSV Export", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onExportCsv, modifier = Modifier.fillMaxWidth().testTag("btn_export_csv")) {
            Text("Export LighterPack CSV")
        }
        OutlinedButton(onClick = onExportPng, modifier = Modifier.fillMaxWidth().testTag("btn_export_png")) {
            Text("Generate & Share Visual Gear-Grid PNG")
        }
        OutlinedButton(onClick = onExportPdf, modifier = Modifier.fillMaxWidth().testTag("btn_export_pdf")) {
            Text("Generate & Share PDF Trip Manifest")
        }
    }
}
