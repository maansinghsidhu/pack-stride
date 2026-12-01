package io.appfactory.packstride.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.data.export.TripManifestRenderer
import io.appfactory.packstride.domain.model.ProFeature
import io.appfactory.packstride.domain.model.ThemeMode
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.platform.AccountState
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.DistributionInfo
import io.appfactory.packstride.ui.components.TopographicContourCard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(viewModel: SettingsViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showTierComparison by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    val jsonPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                scope.launch {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }
                    if (!content.isNullOrBlank()) viewModel.onAction(SettingsAction.RestoreBackup(content))
                }
            }
        }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onAction(SettingsAction.ClearStatus)
    }

    Scaffold(modifier = modifier.fillMaxSize(), snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        SettingsContentList(
            state = state,
            onAction = viewModel::onAction,
            onCompareTiers = { showTierComparison = true },
            onExportJson = { exportJsonBackup(context, scope, viewModel) },
            onOpenRestore = { showRestoreDialog = true },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }

    if (showTierComparison) {
        TierComparisonDialog(
            currentTier = state.tier,
            onDismiss = { showTierComparison = false },
            onTogglePro = { enabled ->
                viewModel.onAction(SettingsAction.ToggleProPreview(enabled))
                showTierComparison = false
            },
        )
    }

    if (showRestoreDialog) {
        RestoreBackupDialog(
            onDismiss = { showRestoreDialog = false },
            onPickFile = {
                showRestoreDialog = false
                jsonPicker.launch(arrayOf("application/json", "text/plain"))
            },
            onRestoreText = { jsonText ->
                viewModel.onAction(SettingsAction.RestoreBackup(jsonText))
                showRestoreDialog = false
            },
        )
    }
}

@Composable
private fun SettingsContentList(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onCompareTiers: () -> Unit,
    onExportJson: () -> Unit,
    onOpenRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ProPreviewCard(
            state = state,
            onTogglePro = { onAction(SettingsAction.ToggleProPreview(it)) },
            onCompareTiers = onCompareTiers,
        )
        UnitsSection(
            primaryUnit = state.preferences.preferredWeightUnit,
            secondaryUnit = state.preferences.secondaryWeightUnit,
            onSelectPrimary = { onAction(SettingsAction.SetPrimaryUnit(it)) },
            onSelectSecondary = { onAction(SettingsAction.SetSecondaryUnit(it)) },
        )
        AppearanceSection(
            themeMode = state.preferences.themeMode,
            dynamicColor = state.preferences.useDynamicColor,
            hapticsEnabled = state.preferences.hapticsEnabled,
            onSelectTheme = { onAction(SettingsAction.SetThemeMode(it)) },
            onToggleDynamicColor = { onAction(SettingsAction.SetDynamicColor(it)) },
            onToggleHaptics = { onAction(SettingsAction.SetHaptics(it)) },
        )
        DataAndAccountSection(
            state = state,
            onExportJson = onExportJson,
            onOpenRestore = onOpenRestore,
            onSignIn = { onAction(SettingsAction.SignIn(context as? Activity)) },
            onSignOut = { onAction(SettingsAction.SignOut) },
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

private fun exportJsonBackup(context: Context, scope: CoroutineScope, viewModel: SettingsViewModel) {
    scope.launch {
        val json = withContext(Dispatchers.IO) { viewModel.exportBackupJson() }
        val file = withContext(Dispatchers.IO) {
            TripManifestRenderer.writeTextArtifact(context, "packstride-backup.json", json)
        }
        TripManifestRenderer.shareFile(context, file, "application/json", "Export PackStride Backup")
    }
}

@Composable
private fun ProPreviewCard(state: SettingsUiState, onTogglePro: (Boolean) -> Unit, onCompareTiers: () -> Unit) {
    val isPro = state.tier == AppTier.PRO
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isPro) "Pro Preview Active" else "Free Tier Active",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Free <-> Pro Preview Switcher (Local, zero billing)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isPro,
                    onCheckedChange = onTogglePro,
                    modifier = Modifier.testTag("switch_pro_preview"),
                )
            }
            Text(
                text = "Source: ${state.entitlementSource.name} · Billing Live: ${state.isBillingLive}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            OutlinedButton(onClick = onCompareTiers, modifier = Modifier.fillMaxWidth().testTag("btn_compare_tiers")) {
                Text("Compare Free vs Pro Features")
            }
        }
    }
}

@Composable
private fun UnitsSection(
    primaryUnit: WeightUnit,
    secondaryUnit: WeightUnit,
    onSelectPrimary: (WeightUnit) -> Unit,
    onSelectSecondary: (WeightUnit) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Weight Units", style = MaterialTheme.typography.titleMedium)
            Text("Primary Unit", style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WeightUnit.entries.forEach { unit ->
                    FilterChip(
                        selected = primaryUnit == unit,
                        onClick = { onSelectPrimary(unit) },
                        label = { Text("${unit.displayName} (${unit.shortLabel})") },
                        modifier = Modifier.testTag("unit_chip_${unit.name}"),
                    )
                }
            }
            Text("Secondary Comparison Unit", style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WeightUnit.entries.forEach { unit ->
                    FilterChip(selected = secondaryUnit == unit, onClick = {
                        onSelectSecondary(unit)
                    }, label = { Text(unit.shortLabel) })
                }
            }
        }
    }
}

@Composable
private fun AppearanceSection(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    hapticsEnabled: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Theme & Tactile Physics", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onSelectTheme(mode) },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("theme_chip_${mode.name}"),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Off by default to keep Topographic Alpine Field-Guide colors",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = dynamicColor,
                    onCheckedChange = onToggleDynamicColor,
                    modifier = Modifier.testTag("switch_dynamic_color"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Check-off Haptic Feedback", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = hapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                    modifier = Modifier.testTag("switch_haptics"),
                )
            }
        }
    }
}

@Composable
private fun DataAndAccountSection(
    state: SettingsUiState,
    onExportJson: () -> Unit,
    onOpenRestore: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Offline Backup & Channel", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportJson, modifier = Modifier.weight(1f).testTag("btn_export_backup")) {
                    Text("Export JSON")
                }
                OutlinedButton(onClick = onOpenRestore, modifier = Modifier.weight(1f).testTag("btn_restore_backup")) {
                    Text("Restore JSON")
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                "Distribution: ${DistributionInfo.CHANNEL}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (val acc = state.accountState) {
                is AccountState.SignedOut -> {
                    Text(
                        "100% Offline mode. Optional account profile is signed out.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
                        Text(if (DistributionInfo.IS_FOSS) "Enable Local Profile" else "Optional Google Sign-In")
                    }
                }
                is AccountState.SignedIn -> {
                    Text(
                        "Signed in: ${acc.displayName} (${acc.provider})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) { Text("Sign Out") }
                }
            }
        }
    }
}

@Composable
private fun TierComparisonDialog(currentTier: AppTier, onDismiss: () -> Unit, onTogglePro: (Boolean) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("PackStride Free vs Pro") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("FREE (100% Offline, Zero Ads)", style = MaterialTheme.typography.titleSmall)
                Text(
                    "• Unlimited trips & Master Gear Locker\n" +
                        "• Stacked-bar Category Weight Matrix\n" +
                        "• 3 Starter Trip Templates\n" +
                        "• Offline Markdown & Plain-Text exports\n" +
                        "• Glance Home Widget & App Shortcuts",
                    style = MaterialTheme.typography.bodySmall,
                )
                HorizontalDivider()
                Text(
                    "PRO PREVIEW",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                ProFeature.entries.forEach { feature ->
                    Text("• ${feature.title}: ${feature.subtitle}", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = { onTogglePro(currentTier != AppTier.PRO) }) {
                Text(if (currentTier == AppTier.PRO) "Switch to Free" else "Enable Pro Preview")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

@Composable
private fun RestoreBackupDialog(onDismiss: () -> Unit, onPickFile: () -> Unit, onRestoreText: (String) -> Unit) {
    var jsonInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore JSON Backup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPickFile, modifier = Modifier.fillMaxWidth()) {
                    Text("Pick .json Backup File")
                }
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Or paste PackStride JSON") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onRestoreText(jsonInput) }, enabled = jsonInput.isNotBlank()) { Text("Restore") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
