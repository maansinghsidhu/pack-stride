package io.appfactory.packstride.ui.screens.trips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.packstride.R
import io.appfactory.packstride.data.catalog.StarterCatalog
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.StarterTemplate
import io.appfactory.packstride.domain.model.Trip
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.ui.theme.MonoMetrics

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun CreateTripDialog(
    defaultTargetGrams: Double,
    preferredUnit: WeightUnit,
    onDismiss: () -> Unit,
    onCreateBlank: (name: String, subtitle: String, targetGrams: Double?) -> Unit,
    onUseTemplate: (StarterTemplate) -> Unit,
) {
    val context = LocalContext.current
    var name by rememberSaveable { mutableStateOf("") }
    var subtitle by rememberSaveable { mutableStateOf("") }
    var targetText by rememberSaveable {
        mutableStateOf(WeightUnitConverter.format(defaultTargetGrams, preferredUnit, includeUnit = false))
    }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_new_trip_title)) },
        text = {
            CreateTripBody(
                name = name,
                subtitle = subtitle,
                targetText = targetText,
                preferredUnit = preferredUnit,
                validationError = validationError,
                onNameChange = {
                    name = it
                    validationError = null
                },
                onSubtitleChange = { subtitle = it },
                onTargetChange = {
                    targetText = it
                    validationError = null
                },
                onUseTemplate = {
                    onUseTemplate(it)
                    onDismiss()
                },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isBlank()) {
                        validationError = context.getString(R.string.error_trip_name_required)
                        return@Button
                    }
                    val trimmedTarget = targetText.trim()
                    val parsed =
                        if (trimmedTarget.isBlank()) {
                            null
                        } else {
                            trimmedTarget
                                .replace(',', '.')
                                .toDoubleOrNull()
                                ?.takeIf {
                                    it.isFinite() &&
                                        it > 0.0 &&
                                        WeightUnitConverter.toGrams(it, preferredUnit) <=
                                        WeightUnitConverter.MAX_WEIGHT_GRAMS
                                }
                                ?: run {
                                    validationError = context.getString(R.string.error_positive_target_weight)
                                    return@Button
                                }
                        }
                    val targetGrams = parsed?.let { WeightUnitConverter.toGrams(it, preferredUnit) }
                    onCreateBlank(cleanName, subtitle.trim(), targetGrams)
                    onDismiss()
                },
                modifier = Modifier.testTag("btn_confirm_create_trip"),
            ) { Text(stringResource(R.string.action_create_trip)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_create_trip")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun CreateTripBody(
    name: String,
    subtitle: String,
    targetText: String,
    preferredUnit: WeightUnit,
    validationError: String?,
    onNameChange: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onTargetChange: (String) -> Unit,
    onUseTemplate: (StarterTemplate) -> Unit,
) {
    Column(
        modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.trips_start_from_template), style = MaterialTheme.typography.titleSmall)
        StarterCatalog.TEMPLATES.forEach { template ->
            val templateTitle = template.nameRes?.let { stringResource(it) } ?: template.name
            val templateSubtitle = template.subtitleRes?.let { stringResource(it) } ?: template.subtitle
            Surface(
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("btn_use_template_${template.key}")
                    .clickable { onUseTemplate(template) },
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(templateTitle, style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(
                            R.string.trips_template_subtitle_format,
                            templateSubtitle,
                            template.items.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(stringResource(R.string.trips_or_create_custom), style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.label_trip_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_trip_name"),
        )
        OutlinedTextField(
            value = subtitle,
            onValueChange = onSubtitleChange,
            label = { Text(stringResource(R.string.label_trip_subtitle)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_trip_subtitle"),
        )
        OutlinedTextField(
            value = targetText,
            onValueChange = onTargetChange,
            label = {
                Text(
                    stringResource(
                        R.string.label_target_base_weight,
                        stringResource(preferredUnit.shortLabelRes),
                    ),
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_trip_target"),
        )
        validationError?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AddTripItemDialog(
    masterGear: List<GearItem>,
    preferredUnit: WeightUnit,
    onDismiss: () -> Unit,
    onPickFromLocker: (GearItem) -> Unit,
    onQuickCreate: (String, Double, GearCategory, CarryClassification, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var modeQuick by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var quickName by rememberSaveable { mutableStateOf("") }
    var quickWeight by rememberSaveable { mutableStateOf("") }
    var quickUnit by rememberSaveable { mutableStateOf(preferredUnit) }
    var quickCategory by rememberSaveable { mutableStateOf(GearCategory.MISC) }
    var quickClass by rememberSaveable { mutableStateOf(CarryClassification.BASE) }
    var quickShared by rememberSaveable { mutableStateOf(false) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { AddTripItemModeRow(modeQuick = modeQuick, onModeChange = { modeQuick = it }) },
        text = {
            if (!modeQuick) {
                LockerPickerList(masterGear, search, preferredUnit, { search = it }) {
                    onPickFromLocker(it)
                    onDismiss()
                }
            } else {
                QuickNewItemForm(
                    name = quickName,
                    weight = quickWeight,
                    unit = quickUnit,
                    category = quickCategory,
                    classification = quickClass,
                    isShared = quickShared,
                    errorMsg = errorMsg,
                    onNameChange = {
                        quickName = it
                        errorMsg = null
                    },
                    onWeightChange = {
                        quickWeight = it
                        errorMsg = null
                    },
                    onUnitChange = { newUnit ->
                        quickWeight = convertWeightInput(quickWeight, quickUnit, newUnit)
                        quickUnit = newUnit
                    },
                    onCategoryChange = { quickCategory = it },
                    onClassChange = { quickClass = it },
                    onSharedChange = { quickShared = it },
                )
            }
        },
        confirmButton = {
            if (modeQuick) {
                Button(
                    onClick = {
                        val wt = parseNonNegativeWeight(quickWeight)
                        if (quickName.isBlank() || wt == null) {
                            errorMsg = context.getString(R.string.error_valid_item_name_weight)
                            return@Button
                        }
                        val grams = WeightUnitConverter.toGrams(wt, quickUnit)
                        onQuickCreate(quickName.trim(), grams, quickCategory, quickClass, quickShared)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("btn_confirm_quick_add"),
                ) { Text(stringResource(R.string.action_add_item)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_close_add_item")) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

@Composable
private fun AddTripItemModeRow(modeQuick: Boolean, onModeChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = !modeQuick,
            onClick = { onModeChange(false) },
            label = { Text(stringResource(R.string.tab_from_locker), maxLines = 1) },
            modifier = Modifier.testTag("chip_from_locker"),
        )
        FilterChip(
            selected = modeQuick,
            onClick = { onModeChange(true) },
            label = { Text(stringResource(R.string.tab_quick_new), maxLines = 1) },
            modifier = Modifier.testTag("chip_quick_new_item"),
        )
    }
}

private fun parseNonNegativeWeight(raw: String): Double? = raw
    .trim()
    .replace(',', '.')
    .toDoubleOrNull()
    ?.takeIf { it.isFinite() && it >= 0.0 && it <= WeightUnitConverter.MAX_WEIGHT_GRAMS }

private fun convertWeightInput(weightText: String, fromUnit: WeightUnit, toUnit: WeightUnit): String {
    val cur = if (fromUnit == toUnit) null else parseNonNegativeWeight(weightText)
    return cur?.let {
        WeightUnitConverter.format(WeightUnitConverter.toGrams(it, fromUnit), toUnit, includeUnit = false)
    } ?: weightText
}

@Composable
private fun LockerPickerList(
    masterGear: List<GearItem>,
    search: String,
    preferredUnit: WeightUnit,
    onSearchChange: (String) -> Unit,
    onPick: (GearItem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            label = { Text(stringResource(R.string.label_search_master_gear)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_picker_search"),
        )
        val matches = masterGear.filter { search.isBlank() || it.name.contains(search, ignoreCase = true) }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(matches, key = { it.id }) { gear ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("picker_gear_${gear.id}").clickable { onPick(gear) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = gear.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${stringResource(gear.category.shortNameRes)} · ${
                                    stringResource(gear.classification.labelRes)
                                }",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = WeightUnitConverter.format(gear.weightGrams, preferredUnit),
                            style = MonoMetrics.Small,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNewItemForm(
    name: String,
    weight: String,
    unit: WeightUnit,
    category: GearCategory,
    classification: CarryClassification,
    isShared: Boolean,
    errorMsg: String?,
    onNameChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onUnitChange: (WeightUnit) -> Unit,
    onCategoryChange: (GearCategory) -> Unit,
    onClassChange: (CarryClassification) -> Unit,
    onSharedChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.label_item_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_quick_gear_name"),
        )
        OutlinedTextField(
            value = weight,
            onValueChange = onWeightChange,
            label = { Text(stringResource(R.string.label_weight_with_unit, stringResource(unit.shortLabelRes))) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_quick_gear_weight"),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WeightUnit.entries.forEach { u ->
                FilterChip(
                    selected = unit == u,
                    onClick = { onUnitChange(u) },
                    label = { Text(stringResource(u.shortLabelRes)) },
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CarryClassification.entries.forEach { cls ->
                FilterChip(selected = classification == cls, onClick = {
                    onClassChange(cls)
                }, label = { Text(stringResource(cls.labelRes)) })
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GearCategory.entries.forEach { cat ->
                FilterChip(selected = category == cat, onClick = {
                    onCategoryChange(cat)
                }, label = { Text(stringResource(cat.shortNameRes)) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isShared, onCheckedChange = onSharedChange)
            Text(stringResource(R.string.label_shared_group_gear), style = MaterialTheme.typography.bodyMedium)
        }
        errorMsg?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ExportTripDialog(
    tripName: String,
    markdownPreview: String,
    isPro: Boolean,
    onDismiss: () -> Unit,
    onShareMarkdown: () -> Unit,
    onSharePlainText: () -> Unit,
    onExportLighterPackCsv: () -> Unit,
    onExportVisualPng: () -> Unit,
    onExportPdfManifest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.dialog_export_title, tripName)) },
        text = {
            ExportTripBody(
                markdownPreview = markdownPreview,
                isPro = isPro,
                onShareMarkdown = onShareMarkdown,
                onSharePlainText = onSharePlainText,
                onExportLighterPackCsv = onExportLighterPackCsv,
                onExportVisualPng = onExportVisualPng,
                onExportPdfManifest = onExportPdfManifest,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_export_done")) {
                Text(stringResource(R.string.action_done))
            }
        },
    )
}

@Composable
private fun ExportTripBody(
    markdownPreview: String,
    isPro: Boolean,
    onShareMarkdown: () -> Unit,
    onSharePlainText: () -> Unit,
    onExportLighterPackCsv: () -> Unit,
    onExportVisualPng: () -> Unit,
    onExportPdfManifest: () -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.export_free_offline), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onShareMarkdown, modifier = Modifier.weight(1f).testTag("btn_export_markdown")) {
                Text(
                    stringResource(R.string.export_markdown),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(onClick = onSharePlainText, modifier = Modifier.weight(1f).testTag("btn_export_plain")) {
                Text(
                    stringResource(R.string.export_plain_text),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        Text(
            stringResource(if (isPro) R.string.export_pro_unlocked else R.string.export_pro_locked),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        OutlinedButton(
            onClick = onExportLighterPackCsv,
            enabled = isPro,
            modifier = Modifier.fillMaxWidth().testTag("btn_export_dialog_csv"),
        ) { Text(stringResource(R.string.export_share_csv)) }
        OutlinedButton(
            onClick = onExportVisualPng,
            enabled = isPro,
            modifier = Modifier.fillMaxWidth().testTag("btn_export_dialog_png"),
        ) { Text(stringResource(R.string.export_share_png)) }
        OutlinedButton(
            onClick = onExportPdfManifest,
            enabled = isPro,
            modifier = Modifier.fillMaxWidth().testTag("btn_export_dialog_pdf"),
        ) { Text(stringResource(R.string.export_share_pdf)) }
        Spacer(modifier = Modifier.height(4.dp))
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().heightIn(max = 140.dp),
        ) {
            Text(
                text = markdownPreview.take(420),
                style = MonoMetrics.Small,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}

@Composable
internal fun localizedTripTitle(trip: Trip): String {
    val template = trip.templateKey?.let { key -> StarterCatalog.TEMPLATES.firstOrNull { it.key == key } }
    val nameRes = template?.nameRes
    return if (nameRes != null) stringResource(nameRes) else trip.name
}

@Composable
internal fun localizedTripSubtitle(trip: Trip): String {
    val template = trip.templateKey?.let { key -> StarterCatalog.TEMPLATES.firstOrNull { it.key == key } }
    val subtitleRes = template?.subtitleRes
    return if (subtitleRes != null) stringResource(subtitleRes) else trip.subtitle
}
