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
import androidx.compose.material.icons.filled.Language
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.BuildConfig
import io.appfactory.packstride.R
import io.appfactory.packstride.domain.model.ThemeMode
import io.appfactory.packstride.domain.model.WeightUnit
import io.appfactory.packstride.platform.AccountState
import io.appfactory.packstride.platform.AppLocaleManager
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.CloudSyncStatus
import io.appfactory.packstride.platform.DistributionInfo
import io.appfactory.packstride.platform.SyncStateStatus
import io.appfactory.packstride.ui.common.UiText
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
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var legalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    val jsonPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) viewModel.importBackupFromUri(context, uri)
        }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(msg.asString(context))
        } finally {
            viewModel.onAction(SettingsAction.ClearStatus)
        }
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
            onOpenLanguagePicker = { showLanguageDialog = true },
            onOpenLegalDoc = { legalDoc = it },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }

    SettingsScreenDialogs(
        state = state,
        viewModel = viewModel,
        context = context,
        showRestoreDialog = showRestoreDialog,
        showLogoutDialog = showLogoutDialog,
        deleteConfirmStep = deleteConfirmStep,
        showClearCacheDialog = showClearCacheDialog,
        showLanguageDialog = showLanguageDialog,
        legalDoc = legalDoc,
        onShowRestore = { showRestoreDialog = it },
        onShowLogout = { showLogoutDialog = it },
        onDeleteStep = { deleteConfirmStep = it },
        onShowClearCache = { showClearCacheDialog = it },
        onShowLanguage = { showLanguageDialog = it },
        onLegalDoc = { legalDoc = it },
        onPickBackupFile = { jsonPicker.launch(arrayOf("application/json", "text/plain")) },
    )
}

@Composable
private fun SettingsScreenDialogs(
    state: SettingsUiState,
    viewModel: SettingsViewModel,
    context: Context,
    showRestoreDialog: Boolean,
    showLogoutDialog: Boolean,
    deleteConfirmStep: Int,
    showClearCacheDialog: Boolean,
    showLanguageDialog: Boolean,
    legalDoc: LegalDocType?,
    onShowRestore: (Boolean) -> Unit,
    onShowLogout: (Boolean) -> Unit,
    onDeleteStep: (Int) -> Unit,
    onShowClearCache: (Boolean) -> Unit,
    onShowLanguage: (Boolean) -> Unit,
    onLegalDoc: (LegalDocType?) -> Unit,
    onPickBackupFile: () -> Unit,
) {
    SettingsDialogsHost(
        state = state,
        showRestoreDialog = showRestoreDialog,
        showLogoutDialog = showLogoutDialog,
        deleteConfirmStep = deleteConfirmStep,
        showClearCacheDialog = showClearCacheDialog,
        showLanguageDialog = showLanguageDialog,
        legalDoc = legalDoc,
        onDismissRestore = {
            viewModel.onAction(SettingsAction.SetRestoreJsonDraft(""))
            onShowRestore(false)
        },
        onPickBackupFile = {
            onShowRestore(false)
            onPickBackupFile()
        },
        onRestoreDraftChange = { viewModel.onAction(SettingsAction.SetRestoreJsonDraft(it)) },
        onRestoreBackupText = { json ->
            viewModel.onAction(SettingsAction.RestoreBackup(json))
            onShowRestore(false)
        },
        onDismissLogout = { onShowLogout(false) },
        onConfirmLogout = {
            onShowLogout(false)
            viewModel.onAction(SettingsAction.SignOut)
        },
        onAdvanceDeleteStep = onDeleteStep,
        onConfirmFinalDelete = {
            onDeleteStep(0)
            viewModel.onAction(SettingsAction.ConfirmDeleteAccount)
        },
        onDismissClearCache = { onShowClearCache(false) },
        onConfirmClearCache = {
            onShowClearCache(false)
            viewModel.clearExportCache(context)
        },
        onDismissLanguage = { onShowLanguage(false) },
        onDismissLegal = { onLegalDoc(null) },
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
    onOpenLanguagePicker: () -> Unit,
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
        LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker)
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
        if (BuildConfig.DEBUG || BuildConfig.FLAVOR == "foss") {
            DeveloperPreviewSection(
                state = state,
                expanded = devExpanded,
                onToggleExpanded = { devExpanded = !devExpanded },
                onTogglePro = { onAction(SettingsAction.ToggleProPreview(it)) },
            )
        }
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
    val context = LocalContext.current
    val privacyUrl = stringResource(R.string.url_privacy_policy)
    val deleteAccountUrl = stringResource(R.string.url_delete_account)
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (val acc = state.accountState) {
                is AccountState.SignedOut -> {
                    Text(stringResource(R.string.settings_account_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.settings_account_signed_out_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onNavigateToAuth,
                        modifier = Modifier.fillMaxWidth().testTag("btn_open_auth"),
                    ) {
                        Text(
                            stringResource(R.string.settings_btn_sign_in_create),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                is AccountState.SignedIn -> {
                    SignedInAccountBody(acc, state, onSyncNow, onRestoreCloud, onLogout, onDeleteAccount)
                }
            }
            if (!DistributionInfo.IS_FOSS) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { openExternalUrl(context, deleteAccountUrl) },
                        modifier = Modifier.weight(1f).testTag("btn_account_delete_portal"),
                    ) {
                        Text(
                            stringResource(R.string.legal_btn_delete_portal),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(
                        onClick = { openExternalUrl(context, privacyUrl) },
                        modifier = Modifier.weight(1f).testTag("btn_account_privacy_web"),
                    ) {
                        Text(
                            stringResource(R.string.legal_privacy_title),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
                Text(stringResource(R.string.settings_foss_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = stringResource(R.string.settings_foss_body),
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
            Text(
                " ${stringResource(R.string.settings_btn_sync_now)}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = !state.isAccountBusy,
            modifier = Modifier.weight(1f).testTag("btn_restore_cloud"),
        ) {
            Text(
                stringResource(R.string.settings_btn_pull_cloud),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onLogout,
            enabled = !state.isAccountBusy,
            modifier = Modifier.weight(1f).testTag("btn_logout"),
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(
                " ${stringResource(R.string.settings_btn_log_out)}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onDeleteAccount,
            enabled = !state.isAccountBusy,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
            modifier = Modifier.weight(1f).testTag("btn_delete_account"),
        ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(" ${stringResource(R.string.action_delete)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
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

@Composable
private fun formatSyncLabel(syncStatus: CloudSyncStatus): String = when (syncStatus.status) {
    SyncStateStatus.SYNCING -> stringResource(R.string.settings_sync_syncing)
    SyncStateStatus.ERROR -> syncStatus.message ?: stringResource(R.string.settings_sync_paused)
    SyncStateStatus.SYNCED, SyncStateStatus.IDLE -> {
        val ts = syncStatus.lastSyncedAtEpochMs
        if (ts != null) {
            val formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(ts))
            stringResource(R.string.settings_sync_last_format, formatted)
        } else {
            stringResource(R.string.settings_sync_ready)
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
                text = stringResource(if (isPro) R.string.settings_sub_pro_body else R.string.settings_sub_free_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onManagePlan, modifier = Modifier.weight(1f).testTag("btn_manage_plan")) {
                    Text(
                        stringResource(R.string.settings_btn_manage_plan),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.testTag("btn_settings_restore_purchases"),
                ) {
                    Text(stringResource(R.string.action_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                text = stringResource(if (isPro) R.string.settings_sub_pro_title else R.string.settings_sub_free_title),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
            Text(
                text = stringResource(if (isPro) R.string.tier_pro else R.string.tier_free),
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
            Text(stringResource(R.string.settings_prefs_title), style = MaterialTheme.typography.titleMedium)
            WeightUnitAndTargetPickers(state = state, onAction = onAction)
            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
            ThemeAndPhysicsControls(state = state, onAction = onAction)
        }
    }
}

@Composable
private fun WeightUnitAndTargetPickers(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    val prefs = state.preferences
    Text(stringResource(R.string.settings_primary_unit_label), style = MaterialTheme.typography.bodySmall)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WeightUnit.entries.forEach { unit ->
            val unitLabel = "${stringResource(unit.displayNameRes)} (${stringResource(unit.shortLabelRes)})"
            FilterChip(
                selected = prefs.preferredWeightUnit == unit,
                onClick = { onAction(SettingsAction.SetPrimaryUnit(unit)) },
                label = { Text(unitLabel, maxLines = 1) },
                modifier = Modifier.testTag("unit_chip_${unit.name}"),
            )
        }
    }
    Text(stringResource(R.string.settings_secondary_unit_label), style = MaterialTheme.typography.bodySmall)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WeightUnit.entries.forEach { unit ->
            FilterChip(
                selected = prefs.secondaryWeightUnit == unit,
                onClick = { onAction(SettingsAction.SetSecondaryUnit(unit)) },
                label = { Text(stringResource(unit.shortLabelRes), maxLines = 1) },
                modifier = Modifier.testTag("secondary_unit_chip_${unit.name}"),
            )
        }
    }
    Text(stringResource(R.string.settings_target_weight_label), style = MaterialTheme.typography.bodySmall)
    val kgShort = stringResource(R.string.unit_kilograms_short)
    val targets =
        listOf(3500.0 to "3.5 $kgShort", 4536.0 to "4.5 $kgShort", 6000.0 to "6.0 $kgShort", 8000.0 to "8.0 $kgShort")
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        targets.forEach { (grams, label) ->
            FilterChip(
                selected = abs(prefs.defaultTargetBaseWeightGrams - grams) < 50.0,
                onClick = { onAction(SettingsAction.SetDefaultTargetBaseGrams(grams)) },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.testTag("target_weight_chip_${grams.toInt()}"),
            )
        }
    }
}

@Composable
private fun ThemeAndPhysicsControls(state: SettingsUiState, onAction: (SettingsAction) -> Unit) {
    val prefs = state.preferences
    Text(stringResource(R.string.settings_theme_physics_label), style = MaterialTheme.typography.bodySmall)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemeMode.entries.forEach { mode ->
            FilterChip(
                selected = prefs.themeMode == mode,
                onClick = { onAction(SettingsAction.SetThemeMode(mode)) },
                label = { Text(stringResource(mode.labelRes), maxLines = 1) },
                modifier = Modifier.testTag("theme_chip_${mode.name}"),
            )
        }
    }
    SettingsSwitchRow(
        title = stringResource(R.string.settings_dynamic_color_title),
        subtitle = stringResource(R.string.settings_dynamic_color_subtitle),
        checked = prefs.useDynamicColor,
        testTag = "switch_dynamic_color",
        onCheckedChange = { onAction(SettingsAction.SetDynamicColor(it)) },
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_haptics_title),
        subtitle = stringResource(R.string.settings_haptics_subtitle),
        checked = prefs.hapticsEnabled,
        testTag = "switch_haptics",
        onCheckedChange = { onAction(SettingsAction.SetHaptics(it)) },
    )
}

@Composable
private fun LanguageSectionCard(onOpenLanguagePicker: () -> Unit) {
    val context = LocalContext.current
    val currentLanguage =
        AppLocaleManager.displayNameForTag(
            AppLocaleManager.getSelectedLocaleTag(context),
            stringResource(R.string.language_system_default),
        )
    Surface(
        onClick = onOpenLanguagePicker,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("card_language_picker"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = currentLanguage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = stringResource(R.string.settings_language_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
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
            Text(stringResource(R.string.settings_data_privacy_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onExportJson, modifier = Modifier.weight(1f).testTag("btn_export_backup")) {
                    Text(
                        stringResource(R.string.settings_btn_export_json),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(onClick = onOpenRestore, modifier = Modifier.weight(1f).testTag("btn_restore_backup")) {
                    Text(
                        stringResource(R.string.settings_btn_restore_json),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth().testTag("btn_clear_cache")) {
                Text(
                    stringResource(R.string.settings_btn_clear_cache),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onOpenPrivacy, modifier = Modifier.weight(1f).testTag("btn_privacy_policy")) {
                    Text(
                        stringResource(R.string.legal_privacy_title),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(onClick = onOpenTerms, modifier = Modifier.weight(1f).testTag("btn_terms_of_service")) {
                    Text(
                        stringResource(R.string.legal_terms_title),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutAndGrowthSection(context: Context, onStatus: (UiText) -> Unit, onOpenLicenses: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.settings_about_title), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { openRateApp(context, onStatus) },
                    modifier = Modifier.weight(1f).testTag("btn_rate_app"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_rate_app),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = { sharePackStrideApp(context, onStatus) },
                    modifier = Modifier.weight(1f).testTag("btn_share_app"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_share_app),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { sendFeedback(context, onStatus) },
                    modifier = Modifier.weight(1f).testTag("btn_send_feedback"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_send_feedback),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onOpenLicenses,
                    modifier = Modifier.weight(1f).testTag("btn_open_licenses"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_licenses),
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val versionLabel = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
            Text(
                text = stringResource(R.string.settings_version_format, versionLabel, DistributionInfo.CHANNEL),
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
                Text(stringResource(R.string.settings_dev_preview_title), style = MaterialTheme.typography.titleSmall)
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(if (expanded) R.string.cd_collapse else R.string.cd_expand),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsSwitchRow(
                        title =
                        stringResource(
                            if (isPro) R.string.settings_pro_preview_active else R.string.settings_free_tier_active,
                        ),
                        subtitle = stringResource(R.string.settings_pro_preview_subtitle),
                        checked = isPro,
                        testTag = "switch_pro_preview",
                        onCheckedChange = onTogglePro,
                    )
                    Text(
                        text =
                        stringResource(
                            R.string.settings_channel_entitlement_format,
                            DistributionInfo.CHANNEL,
                            state.entitlementSource.name,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
