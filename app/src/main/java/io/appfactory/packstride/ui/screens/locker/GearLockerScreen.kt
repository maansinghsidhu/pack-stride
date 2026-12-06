package io.appfactory.packstride.ui.screens.locker

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.R
import io.appfactory.packstride.domain.engine.WeightUnitConverter
import io.appfactory.packstride.domain.model.CarryClassification
import io.appfactory.packstride.domain.model.GearCategory
import io.appfactory.packstride.domain.model.GearItem
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.ui.theme.MonoMetrics
import io.appfactory.packstride.ui.theme.categoryColor

@Composable
fun GearLockerScreen(viewModel: GearLockerViewModel, openQuickAddTrigger: Int, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var editingItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteItemId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lastHandledTrigger by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(openQuickAddTrigger) {
        if (openQuickAddTrigger > lastHandledTrigger) {
            lastHandledTrigger = openQuickAddTrigger
            editingItemId = null
            showEditor = true
        }
    }

    LaunchedEffect(state.statusBanner) {
        val msg = state.statusBanner
        if (msg != null) {
            viewModel.clearBanner()
            snackbarHostState.showSnackbar(msg.asString(context))
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItemId = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_gear"),
            ) { Icon(Icons.Default.Add, contentDescription = stringResource(R.string.cd_add_gear_item)) }
        },
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LockerHeader(
                state = state,
                onSearchChange = viewModel::setSearchQuery,
                onToggleFavorites = viewModel::toggleFavoritesOnly,
                onSelectCategory = viewModel::selectCategory,
            )
            LockerBodyList(
                state = state,
                viewModel = viewModel,
                onEdit = { item ->
                    editingItemId = item.id
                    showEditor = true
                },
                onRequestDelete = { item -> pendingDeleteItemId = item.id },
            )
        }
    }

    if (showEditor || pendingDeleteItemId != null) {
        LockerDialogsHost(
            state = state,
            editingItemId = editingItemId,
            showEditor = showEditor,
            pendingDeleteItemId = pendingDeleteItemId,
            onDismissEditor = { showEditor = false },
            onSaveGear = { saved ->
                viewModel.saveGearItem(saved)
                showEditor = false
            },
            onDismissDelete = { pendingDeleteItemId = null },
            onConfirmDelete = { id ->
                viewModel.deleteGearItem(id)
                pendingDeleteItemId = null
            },
        )
    }
}

@Composable
private fun LockerDialogsHost(
    state: GearLockerUiState,
    editingItemId: Long?,
    showEditor: Boolean,
    pendingDeleteItemId: Long?,
    onDismissEditor: () -> Unit,
    onSaveGear: (GearItem) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: (Long) -> Unit,
) {
    if (showEditor) {
        if (editingItemId == null) {
            GearEditorDialog(
                initial = null,
                defaultUnit = state.preferences.preferredWeightUnit,
                onDismiss = onDismissEditor,
                onSave = onSaveGear,
            )
        } else if (!state.isDataLoaded) {
            LoadingWaitDialog(onDismiss = onDismissEditor)
        } else {
            val editingItem = state.allGear.firstOrNull { it.id == editingItemId }
            if (editingItem != null) {
                GearEditorDialog(
                    initial = editingItem,
                    defaultUnit = state.preferences.preferredWeightUnit,
                    onDismiss = onDismissEditor,
                    onSave = onSaveGear,
                )
            } else {
                LaunchedEffect(editingItemId) { onDismissEditor() }
            }
        }
    }
    pendingDeleteItemId?.let { targetId ->
        if (!state.isDataLoaded) {
            LoadingWaitDialog(onDismiss = onDismissDelete)
        } else {
            val targetItem = state.allGear.firstOrNull { it.id == targetId }
            if (targetItem != null) {
                DeleteGearConfirmDialog(
                    itemName = targetItem.name,
                    onDismiss = onDismissDelete,
                    onConfirm = { onConfirmDelete(targetId) },
                )
            } else {
                LaunchedEffect(targetId) { onDismissDelete() }
            }
        }
    }
}

@Composable
private fun LoadingWaitDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun DeleteGearConfirmDialog(itemName: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.locker_delete_title)) },
        text = { Text(stringResource(R.string.locker_delete_message, itemName)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("btn_confirm_delete_gear"),
            ) { Text(stringResource(R.string.action_delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_delete_gear")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun LockerBodyList(
    state: GearLockerUiState,
    viewModel: GearLockerViewModel,
    onEdit: (GearItem) -> Unit,
    onRequestDelete: (GearItem) -> Unit,
) {
    if (!state.isDataLoaded) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    if (state.filteredGear.isEmpty()) {
        LockerEmptyState(
            hasActiveFilters = state.searchQuery.isNotBlank() || state.selectedCategory != null || state.favoritesOnly,
            onReset = {
                viewModel.setSearchQuery("")
                viewModel.selectCategory(null)
                if (state.favoritesOnly) viewModel.toggleFavoritesOnly()
            },
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(state.filteredGear, key = { it.id }) { item ->
            GearLockerCard(
                item = item,
                primaryUnit = state.preferences.preferredWeightUnit,
                secondaryUnit = state.preferences.secondaryWeightUnit,
                hasActiveTrip = state.activeTrip != null,
                onAddToTrip = { viewModel.addGearToActiveTrip(item) },
                onToggleFavorite = { viewModel.toggleFavorite(item) },
                onEdit = { onEdit(item) },
                onDelete = { onRequestDelete(item) },
            )
        }
        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun LockerEmptyState(hasActiveFilters: Boolean, onReset: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.locker_empty_title), style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            stringResource(R.string.locker_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hasActiveFilters) {
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(onClick = onReset, modifier = Modifier.testTag("btn_reset_locker_filters")) {
                Text(stringResource(R.string.locker_reset_filters))
            }
        }
    }
}

@Composable
private fun LockerHeader(
    state: GearLockerUiState,
    onSearchChange: (String) -> Unit,
    onToggleFavorites: () -> Unit,
    onSelectCategory: (GearCategory?) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.locker_search_placeholder, state.allGear.size),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_locker_search"),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = state.favoritesOnly,
                onClick = onToggleFavorites,
                label = { Text(stringResource(R.string.filter_favorites)) },
                modifier = Modifier.testTag("chip_locker_favorites"),
            )
            FilterChip(
                selected = state.selectedCategory == null,
                onClick = { onSelectCategory(null) },
                label = { Text(stringResource(R.string.filter_all)) },
                modifier = Modifier.testTag("chip_locker_all"),
            )
            GearCategory.entries.forEach { cat ->
                FilterChip(
                    selected = state.selectedCategory == cat,
                    onClick = { onSelectCategory(if (state.selectedCategory == cat) null else cat) },
                    label = { Text(stringResource(cat.shortNameRes)) },
                    modifier = Modifier.testTag("chip_locker_cat_${cat.name}"),
                )
            }
        }
    }
}

@Composable
private fun GearLockerCard(
    item: GearItem,
    primaryUnit: WeightUnit,
    secondaryUnit: WeightUnit,
    hasActiveTrip: Boolean,
    onAddToTrip: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            GearCardHeader(item = item, onToggleFavorite = onToggleFavorite)
            if (item.notes.isNotBlank()) {
                Text(
                    item.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            GearCardFooter(
                item = item,
                primaryUnit = primaryUnit,
                secondaryUnit = secondaryUnit,
                hasActiveTrip = hasActiveTrip,
                onAddToTrip = onAddToTrip,
                onEdit = onEdit,
                onDelete = onDelete,
            )
        }
    }
}

@Composable
private fun GearCardHeader(item: GearItem, onToggleFavorite: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(categoryColor(item.category)))
        Spacer(modifier = Modifier.size(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                item.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta =
                listOfNotNull(
                    item.brand.takeIf { it.isNotBlank() },
                    stringResource(item.category.shortNameRes),
                    stringResource(item.classification.labelRes),
                ).joinToString(" · ")
            Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(48.dp).testTag("btn_favorite_gear_${item.id}"),
        ) {
            Icon(
                imageVector = if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                contentDescription = stringResource(R.string.cd_toggle_favorite),
                tint =
                if (item.isFavorite) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun GearCardFooter(
    item: GearItem,
    primaryUnit: WeightUnit,
    secondaryUnit: WeightUnit,
    hasActiveTrip: Boolean,
    onAddToTrip: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = WeightUnitConverter.formatDual(item.weightGrams, primaryUnit, secondaryUnit),
            style = MonoMetrics.Medium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp).testTag("btn_edit_gear_${item.id}")) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_gear))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp).testTag("btn_delete_gear_${item.id}")) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_gear))
            }
            OutlinedButton(
                onClick = onAddToTrip,
                enabled = hasActiveTrip,
                modifier = Modifier.testTag("btn_add_to_active_trip_${item.id}"),
            ) { Text(stringResource(R.string.btn_plus_trip), maxLines = 1) }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun GearEditorDialog(
    initial: GearItem?,
    defaultUnit: WeightUnit,
    onDismiss: () -> Unit,
    onSave: (GearItem) -> Unit,
) {
    val context = LocalContext.current
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var brand by rememberSaveable(initial?.id) { mutableStateOf(initial?.brand.orEmpty()) }
    var unit by rememberSaveable(initial?.id) { mutableStateOf(defaultUnit) }
    var weightText by rememberSaveable(initial?.id) {
        mutableStateOf(
            initial?.let { WeightUnitConverter.format(it.weightGrams, defaultUnit, includeUnit = false) }.orEmpty(),
        )
    }
    var category by rememberSaveable(initial?.id) { mutableStateOf(initial?.category ?: GearCategory.MISC) }
    var classification by rememberSaveable(initial?.id) {
        mutableStateOf(initial?.classification ?: CarryClassification.BASE)
    }
    var notes by rememberSaveable(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    var favorite by rememberSaveable(initial?.id) { mutableStateOf(initial?.isFavorite ?: false) }
    var errorText by rememberSaveable(initial?.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = {
            val titleRes = if (initial == null) R.string.dialog_add_master_gear else R.string.dialog_edit_gear
            Text(stringResource(titleRes))
        },
        text = {
            GearEditorForm(
                name = name,
                brand = brand,
                weightText = weightText,
                unit = unit,
                category = category,
                classification = classification,
                notes = notes,
                favorite = favorite,
                errorText = errorText,
                onNameChange = {
                    name = it
                    errorText = null
                },
                onBrandChange = { brand = it },
                onWeightChange = {
                    weightText = it
                    errorText = null
                },
                onUnitChange = { newUnit ->
                    weightText = convertGearWeightInput(weightText, unit, newUnit)
                    unit = newUnit
                },
                onCategoryChange = { category = it },
                onClassChange = { classification = it },
                onNotesChange = { notes = it },
                onFavoriteChange = { favorite = it },
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val saved =
                        buildValidatedGearItem(
                            GearEditorDraft(
                                initial, name, brand, weightText, unit,
                                category, classification, notes, favorite,
                            ),
                        )
                    if (saved == null) {
                        errorText = context.getString(R.string.error_valid_gear_name_weight)
                    } else {
                        onSave(saved)
                    }
                },
                modifier = Modifier.testTag("btn_save_gear"),
            ) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("btn_cancel_gear")) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

private data class GearEditorDraft(
    val initial: GearItem?,
    val name: String,
    val brand: String,
    val weightText: String,
    val unit: WeightUnit,
    val category: GearCategory,
    val classification: CarryClassification,
    val notes: String,
    val favorite: Boolean,
)

private fun buildValidatedGearItem(draft: GearEditorDraft): GearItem? {
    val parsed = parseGearWeight(draft.weightText)
    return if (draft.name.isBlank() || parsed == null) {
        null
    } else {
        val grams = WeightUnitConverter.toGrams(parsed, draft.unit)
        (draft.initial ?: GearItem(name = draft.name, weightGrams = grams)).copy(
            name = draft.name.trim(),
            brand = draft.brand.trim(),
            category = draft.category,
            weightGrams = grams,
            classification = draft.classification,
            notes = draft.notes.trim(),
            isFavorite = draft.favorite,
        )
    }
}

private fun parseGearWeight(raw: String): Double? = raw
    .trim()
    .replace(',', '.')
    .toDoubleOrNull()
    ?.takeIf { it.isFinite() && it >= 0.0 && it <= WeightUnitConverter.MAX_WEIGHT_GRAMS }

private fun convertGearWeightInput(weightText: String, fromUnit: WeightUnit, toUnit: WeightUnit): String {
    val cur = if (fromUnit == toUnit) null else parseGearWeight(weightText)
    return cur?.let {
        WeightUnitConverter.format(WeightUnitConverter.toGrams(it, fromUnit), toUnit, includeUnit = false)
    } ?: weightText
}

@Composable
private fun GearEditorForm(
    name: String,
    brand: String,
    weightText: String,
    unit: WeightUnit,
    category: GearCategory,
    classification: CarryClassification,
    notes: String,
    favorite: Boolean,
    errorText: String?,
    onNameChange: (String) -> Unit,
    onBrandChange: (String) -> Unit,
    onWeightChange: (String) -> Unit,
    onUnitChange: (WeightUnit) -> Unit,
    onCategoryChange: (GearCategory) -> Unit,
    onClassChange: (CarryClassification) -> Unit,
    onNotesChange: (String) -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.imePadding().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.label_gear_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_gear_name"),
        )
        OutlinedTextField(
            value = brand,
            onValueChange = onBrandChange,
            label = { Text(stringResource(R.string.label_brand_optional)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_gear_brand"),
        )
        OutlinedTextField(
            value = weightText,
            onValueChange = onWeightChange,
            label = { Text(stringResource(R.string.label_weight_with_unit, stringResource(unit.shortLabelRes))) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("input_gear_weight"),
        )
        UnitClassCategoryPickers(unit, classification, category, onUnitChange, onClassChange, onCategoryChange)
        OutlinedTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = { Text(stringResource(R.string.label_notes_specs)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = favorite,
                onCheckedChange = onFavoriteChange,
                modifier = Modifier.testTag("checkbox_gear_favorite"),
            )
            Text(stringResource(R.string.label_pin_favorites))
        }
        errorText?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun UnitClassCategoryPickers(
    unit: WeightUnit,
    classification: CarryClassification,
    category: GearCategory,
    onUnitChange: (WeightUnit) -> Unit,
    onClassChange: (CarryClassification) -> Unit,
    onCategoryChange: (GearCategory) -> Unit,
) {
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
            FilterChip(
                selected = classification == cls,
                onClick = { onClassChange(cls) },
                label = { Text(stringResource(cls.labelRes)) },
            )
        }
    }
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GearCategory.entries.forEach { cat ->
            FilterChip(
                selected = category == cat,
                onClick = { onCategoryChange(cat) },
                label = { Text(stringResource(cat.shortNameRes)) },
            )
        }
    }
}
