package io.appfactory.packstride.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.BuildConfig
import io.appfactory.packstride.domain.model.ThemeMode
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.platform.AccountState
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.CloudSyncStatus
import io.appfactory.packstride.platform.DistributionInfo
import io.appfactory.packstride.platform.SyncStateStatus
import io.appfactory.packstride.ui.components.TopographicContourCard
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateToAuth: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showRestoreDialog by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteConfirmStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var legalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    val jsonPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                importBackupUri(context, uri, scope, viewModel)
            }
        }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onAction(SettingsAction.ClearStatus)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        SettingsContentList(
            state = state,
            onAction = viewModel::onAction,
            onNavigateToAuth = onNavigateToAuth,
            onNavigateToSubscription = onNavigateToSubscription,
            onRequestLogout = { showLogoutDialog = true },
            onRequestDeleteAccount = { deleteConfirmStep = 1 },
            onExportJson = { exportJsonBackup(context, scope, viewModel) },
            onOpenRestore = { showRestoreDialog = true },
            onRequestClearCache = { showClearCacheDialog = true },
            onOpenLegalDoc = { legalDoc = it },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }

    SettingsDialogsHost(
        state = state,
        showRestoreDialog = showRestoreDialog,
        showLogoutDialog = showLogoutDialog,
        deleteConfirmStep = deleteConfirmStep,
        showClearCacheDialog = showClearCacheDialog,
        legalDoc = legalDoc,
        onDismissRestore = { showRestoreDialog = false },
        onPickBackupFile = {
            showRestoreDialog = false
            jsonPicker.launch(arrayOf("application/json", "text/plain"))
        },
        onRestoreBackupText = { json ->
            viewModel.onAction(SettingsAction.RestoreBackup(json))
            showRestoreDialog = false
        },
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            viewModel.onAction(SettingsAction.SignOut)
        },
        onAdvanceDeleteStep = { deleteConfirmStep = it },
        onConfirmFinalDelete = {
            deleteConfirmStep = 0
            viewModel.onAction(SettingsAction.ConfirmDeleteAccount)
        },
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            clearExportCache(context, scope, viewModel)
        },
        onDismissLegal = { legalDoc = null },
        onReauthGoogle = { viewModel.onAction(SettingsAction.ReauthenticateGoogle(context as? Activity)) },
        onReauthPassword = { viewModel.onAction(SettingsAction.ReauthenticatePassword(it)) },
        onDismissReauth = { viewModel.onAction(SettingsAction.DismissReauthPrompt) },
    )
}

@Composable
private fun SettingsContentList(
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onExportJson: () -> Unit,
    onOpenRestore: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenLegalDoc: (LegalDocType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var devExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AccountAndCloudSection(
            state = state,
            onNavigateToAuth = onNavigateToAuth,
            onSyncNow = { onAction(SettingsAction.SyncNow) },
            onRestoreCloud = { onAction(SettingsAction.RestoreFromCloud) },
            onLogout = onRequestLogout,
            onDeleteAccount = onRequestDeleteAccount,
        )
        SubscriptionSummaryCard(
            tier = state.tier,
            onManagePlan = onNavigateToSubscription,
            onRestorePurchases = { onAction(SettingsAction.RestorePurchases) },
        )
        PreferencesSection(state = state, onAction = onAction)
        DataAndPrivacySection(
            onExportJson = onExportJson,
            onOpenRestore = onOpenRestore,
            onClearCache = onRequestClearCache,
            onOpenPrivacy = { onOpenLegalDoc(LegalDocType.PRIVACY) },
            onOpenTerms = { onOpenLegalDoc(LegalDocType.TERMS) },
        )
        AboutAndGrowthSection(
            context = context,
            onStatus = { onAction(SettingsAction.ShowStatus(it)) },
            onOpenLicenses = { onOpenLegalDoc(LegalDocType.LICENSES) },
        )
        DeveloperPreviewSection(
            state = state,
            expanded = devExpanded,
            onToggleExpanded = { devExpanded = !devExpanded },
            onTogglePro = { onAction(SettingsAction.ToggleProPreview(it)) },
        )
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun AccountAndCloudSection(
    state: SettingsUiState,
    onNavigateToAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    if (!state.supportsCloudAccount) {
        FossAccountNoticeCard()
        return
    }
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (val acc = state.accountState) {
                is AccountState.SignedOut -> {
                    Text("Account & Cloud Backup", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Sign in optionally to sync your gear locker, trips, and weight preferences across " +
                            "devices. PackStride works 100% offline without an account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onNavigateToAuth,
                        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
                    ) {
                        Text("Sign In or Create Account", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                is AccountState.SignedIn -> {
                    SignedInAccountBody(acc, state, onSyncNow, onRestoreCloud, onLogout, onDeleteAccount)
                }
            }
        }
    }
}

@Composable
private fun FossAccountNoticeCard() {
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Offline-First FOSS Edition", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = "Zero trackers, zero accounts, and zero internet permission. Use JSON export & restore " +
                    "below to back up your gear locker and trips anywhere.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SignedInAccountBody(
    account: AccountState.SignedIn,
    state: SettingsUiState,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    AccountProfileHeader(account = account)
    Text(
        text = "${account.provider} · ${formatSyncLabel(state.syncStatus)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSyncNow,
            enabled = !state.isAccountBusy,
            modifier = Modifier.weight(1f).testTag("btn_sync_now"),
        ) {
            if (state.isAccountBusy) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(" Sync Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = !state.isAccountBusy,
            modifier = Modifier.weight(1f).testTag("btn_restore_cloud"),
        ) {
            Text("Pull Cloud", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onLogout,
            enabled = !state.isAccountBusy,
            modifier = Modifier.weight(1f).testTag("btn_logout"),
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(" Log Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onDeleteAccount,
            enabled = !state.isAccountBusy,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
            modifier = Modifier.weight(1f).testTag("btn_delete_account"),
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(" Delete", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AccountProfileHeader(account: AccountState.SignedIn) {
    val initials =
        account.displayName
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "PS" }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = account.email.ifBlank { account.provider },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.Default.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

private fun formatSyncLabel(syncStatus: CloudSyncStatus): String = when (syncStatus.status) {
    SyncStateStatus.SYNCING -> "Syncing..."
    SyncStateStatus.ERROR -> syncStatus.message ?: "Sync paused"
    SyncStateStatus.SYNCED, SyncStateStatus.IDLE -> {
        val ts = syncStatus.lastSyncedAtEpochMs
        if (ts != null) {
            val formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts))
            "Last synced $formatted"
        } else {
            "Ready to sync"
        }
    }
}

@Composable
private fun SubscriptionSummaryCard(tier: AppTier, onManagePlan: () -> Unit, onRestorePurchases: () -> Unit) {
    val isPro = tier == AppTier.PRO
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SubscriptionSummaryHeader(isPro = isPro)
            Text(
                text =
                if (isPro) {
                    "Airline Validator, Kit A/B Simulator, Group Gear Split, and CSV/PNG/PDF exports unlocked."
                } else {
                    "Upgrade for 42+ Airline Limits, Kit A/B Simulator, Group Split, and Printable Manifests."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onManagePlan, modifier = Modifier.weight(1f).testTag("btn_manage_plan")) {
                    Text("Manage Plan & Pricing", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.testTag("btn_settings_restore_purchases"),
                ) {
                    Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SubscriptionSummaryHeader(isPro: Boolean) {
    val badgeBg =
        if (isPro) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val badgeFg =
        if (isPro) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = null,
                tint = if (isPro) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            )
            Text(
                text = if (isPro) "PackStride Pro" else "PackStride Free",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
            Text(
                text = if (isPro) "PRO" else "FREE",
                style = MaterialTheme.typography.labelSmall,
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun PreferencesSection(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("App Preferences", style = MaterialTheme.typography.titleMedium)
            WeightUnitAndTargetPickers(state = state, onAction = onAction)
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
            ThemeAndPhysicsControls(state = state, onAction = onAction)
        }
    }
}

@Composable
private fun WeightUnitAndTargetPickers(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    val prefs = state.preferences
    Text("Primary Weight Unit", style = MaterialTheme.typography.bodySmall)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WeightUnit.entries.forEach { unit ->
            FilterChip(
                selected = prefs.preferredWeightUnit == unit,
                onClick = { onAction(SettingsAction.SetPrimaryUnit(unit)) },
                label = { Text("${unit.displayName} (${unit.shortLabel})", maxLines = 1) },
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
            FilterChip(
                selected = prefs.secondaryWeightUnit == unit,
                onClick = { onAction(SettingsAction.SetSecondaryUnit(unit)) },
                label = { Text(unit.shortLabel, maxLines = 1) },
            )
        }
    }
    Text("Default Target Base Weight", style = MaterialTheme.typography.bodySmall)
    val targets = listOf(3500.0 to "3.5 kg", 4536.0 to "4.5 kg", 6000.0 to "6.0 kg", 8000.0 to "8.0 kg")
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        targets.forEach { (grams, label) ->
            FilterChip(
                selected = abs(prefs.defaultTargetBaseWeightGrams - grams) < 50.0,
                onClick = { onAction(SettingsAction.SetDefaultTargetBaseGrams(grams)) },
                label = { Text(label, maxLines = 1) },
            )
        }
    }
}

@Composable
private fun ThemeAndPhysicsControls(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    val prefs = state.preferences
    Text("Theme & Tactile Physics", style = MaterialTheme.typography.bodySmall)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            FilterChip(
                selected = prefs.themeMode == mode,
                onClick = { onAction(SettingsAction.SetThemeMode(mode)) },
                label = { Text(mode.label, maxLines = 1) },
                modifier = Modifier.testTag("theme_chip_${mode.name}"),
            )
        }
    }
    SettingsSwitchRow(
        title = "Material You Dynamic Color",
        subtitle = "Off by default to keep Topographic Alpine Field-Guide colors",
        checked = prefs.useDynamicColor,
        testTag = "switch_dynamic_color",
        onCheckedChange = { onAction(SettingsAction.SetDynamicColor(it)) },
    )
    SettingsSwitchRow(
        title = "Check-off Haptic Feedback",
        subtitle = "Tactile click when packing items or toggling kit swaps",
        checked = prefs.hapticsEnabled,
        testTag = "switch_haptics",
        onCheckedChange = { onAction(SettingsAction.SetHaptics(it)) },
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
    }
}

@Composable
private fun DataAndPrivacySection(
    onExportJson: () -> Unit,
    onOpenRestore: () -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Data & Privacy", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportJson, modifier = Modifier.weight(1f).testTag("btn_export_backup")) {
                    Text("Export JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onOpenRestore, modifier = Modifier.weight(1f).testTag("btn_restore_backup")) {
                    Text("Restore JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth().testTag("btn_clear_cache")) {
                Text("Clear Export Cache", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.weight(1f).testTag("btn_privacy_policy")) {
                    Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onOpenTerms, modifier = Modifier.weight(1f).testTag("btn_terms_of_service")) {
                    Text("Terms of Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun AboutAndGrowthSection(context: Context, onStatus: (String) -> Unit, onOpenLicenses: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("About PackStride", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { openRateApp(context, onStatus) },
                    modifier = Modifier.weight(1f).testTag("btn_rate_app"),
                ) {
                    Text("Rate App", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = { sharePackStrideApp(context, onStatus) },
                    modifier = Modifier.weight(1f).testTag("btn_share_app"),
                ) {
                    Text("Share App", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { sendFeedback(context, onStatus) },
                    modifier = Modifier.weight(1f).testTag("btn_send_feedback"),
                ) {
                    Text("Send Feedback", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenLicenses,
                    modifier = Modifier.weight(1f).testTag("btn_open_licenses"),
                ) {
                    Text("Licenses", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            val versionLabel = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
            Text(
                text = "Version $versionLabel · ${DistributionInfo.CHANNEL}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DeveloperPreviewSection(
    state: SettingsUiState,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onTogglePro: (Boolean) -> Unit,
) {
    val isPro = state.tier == AppTier.PRO
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("section_developer_preview")
                    .clickable(onClick = onToggleExpanded),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Developer & Preview Options", style = MaterialTheme.typography.titleSmall)
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSwitchRow(
                        title = if (isPro) "Pro Preview Active" else "Free Tier Active",
                        subtitle = "Switch tiers locally to test Pro tools before Play Billing is enabled.",
                        checked = isPro,
                        testTag = "switch_pro_preview",
                        onCheckedChange = onTogglePro,
                    )
                    Text(
                        text = "Channel: ${DistributionInfo.CHANNEL} · Entitlement: ${state.entitlementSource.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
