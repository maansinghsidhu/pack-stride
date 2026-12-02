package io.appfactory.packstride.ui.screens.subscription

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import io.appfactory.packstride.domain.model.ProFeature
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.SubscriptionPlan
import io.appfactory.packstride.ui.components.TopographicContourCard
import io.appfactory.packstride.ui.screens.settings.LegalDocType
import io.appfactory.packstride.ui.screens.settings.LegalDocumentDialog
import io.appfactory.packstride.ui.screens.settings.SettingsAction
import io.appfactory.packstride.ui.screens.settings.SettingsUiState
import io.appfactory.packstride.ui.screens.settings.SettingsViewModel
import io.appfactory.packstride.ui.theme.MonoMetrics
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(viewModel: SettingsViewModel, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedPlan by rememberSaveable { mutableStateOf(SubscriptionPlan.YEARLY) }
    var openLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        viewModel.onAction(SettingsAction.ClearStatus)
        snackbarHostState.showSnackbar(msg)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { SubscriptionTopBar(onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        SubscriptionBody(
            state = state,
            selectedPlan = selectedPlan,
            onSelectPlan = { selectedPlan = it },
            onTogglePlan = { togglePlan(state, selectedPlan, viewModel::onAction) },
            onRestore = { viewModel.onAction(SettingsAction.RestorePurchases) },
            onManagePlay = {
                openPlaySubscriptions(context) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Open Google Play Store -> Subscriptions to manage.")
                    }
                }
            },
            onOpenLegal = { openLegalDoc = it },
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }

    openLegalDoc?.let { doc ->
        LegalDocumentDialog(docType = doc, onDismiss = { openLegalDoc = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    TopAppBar(
        title = {
            Text(
                text = "Subscription & Plan",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("btn_subscription_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
    )
}

@Composable
private fun SubscriptionBody(
    state: SettingsUiState,
    selectedPlan: SubscriptionPlan,
    onSelectPlan: (SubscriptionPlan) -> Unit,
    onTogglePlan: () -> Unit,
    onRestore: () -> Unit,
    onManagePlay: () -> Unit,
    onOpenLegal: (LegalDocType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPro = state.tier == AppTier.PRO
    Column(
        modifier =
        modifier
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PlanStatusHeroCard(isPro = isPro, isBillingLive = state.isBillingLive)
        Text("Choose Your Plan", style = MaterialTheme.typography.titleMedium)
        SubscriptionPlan.entries.forEach { plan ->
            PlanOptionCard(
                plan = plan,
                selected = selectedPlan == plan,
                onClick = { onSelectPlan(plan) },
            )
        }
        Button(
            onClick = onTogglePlan,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("btn_activate_pro_plan"),
        ) {
            Text(
                text = if (isPro) "Return to Free Plan" else "Unlock ${selectedPlan.title}",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FreeVsProComparisonCard()
        SubscriptionActionsRow(onRestore = onRestore, onManagePlay = onManagePlay)
        SubscriptionLegalFooter(onOpenLegal = onOpenLegal)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SubscriptionActionsRow(onRestore: () -> Unit, onManagePlay: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier.weight(1f).testTag("btn_restore_purchases"),
        ) {
            Text("Restore Purchases", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onManagePlay,
            modifier = Modifier.weight(1f).testTag("btn_manage_subscription"),
        ) {
            Text("Manage in Play", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SubscriptionLegalFooter(onOpenLegal: (LegalDocType) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = { onOpenLegal(LegalDocType.TERMS) }) {
            Text("Terms of Service", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { onOpenLegal(LegalDocType.PRIVACY) }) {
            Text("Privacy Policy", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun togglePlan(state: SettingsUiState, selectedPlan: SubscriptionPlan, onAction: (SettingsAction) -> Unit) {
    if (state.tier == AppTier.PRO) {
        onAction(SettingsAction.ToggleProPreview(false))
        onAction(SettingsAction.ShowStatus("Switched to PackStride Free plan."))
    } else {
        onAction(SettingsAction.ToggleProPreview(true))
        val msg =
            if (state.isBillingLive) {
                "Unlocked ${selectedPlan.title}."
            } else {
                "PackStride Pro unlocked in preview mode (${selectedPlan.title})."
            }
        onAction(SettingsAction.ShowStatus(msg))
    }
}

private fun openPlaySubscriptions(context: Context, onFallback: () -> Unit) {
    val opened =
        runCatching {
            val intent =
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/account/subscriptions"),
                )
            context.startActivity(intent)
        }.isSuccess
    if (!opened) onFallback()
}

@Composable
private fun PlanStatusHeroCard(isPro: Boolean, isBillingLive: Boolean) {
    TopographicContourCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                PlanStatusBadge(isPro = isPro)
            }
            Text(
                text =
                if (isPro) {
                    "All field tools unlocked: 42+ airline limits, Kit A/B gram-shave simulator, " +
                        "group gear splitter, LighterPack CSV, and PNG/PDF manifests."
                } else {
                    "Core trip checklists, Master Gear Locker, Weight Matrix, and Markdown exports are " +
                        "always free. Upgrade for advanced expedition and airline tools."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isBillingLive) {
                Text(
                    text = "Preview pricing shown while Play Store billing rolls out — try Pro tools anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun PlanStatusBadge(isPro: Boolean) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isPro) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
    ) {
        Text(
            text = if (isPro) "ACTIVE" else "FREE",
            style = MaterialTheme.typography.labelSmall,
            color =
            if (isPro) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PlanOptionCard(plan: SubscriptionPlan, selected: Boolean, onClick: () -> Unit) {
    val bgColor =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(width = if (selected) 2.dp else 1.dp, color = borderColor),
        modifier = Modifier.fillMaxWidth().testTag("plan_card_${plan.name}").clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    plan.badge?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = plan.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = plan.priceLabel, style = MonoMetrics.Medium, color = MaterialTheme.colorScheme.primary)
                Text(
                    text = plan.periodLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FreeVsProComparisonCard() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Included in Free Forever", style = MaterialTheme.typography.titleSmall)
            val freeFeatures =
                listOf(
                    "Unlimited trips, checklists & Master Gear Locker",
                    "Category Weight Matrix (Base, Worn, Consumable, Skin-Out)",
                    "3 Starter trip templates & Markdown / Text exports",
                    "Glance home widget, App Shortcuts & JSON backup",
                )
            freeFeatures.forEach { item -> ComparisonLine(label = item, isProAccent = false) }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = "Unlocked with PackStride Pro",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            ProFeature.entries.forEach { feature ->
                ComparisonLine(label = "${feature.title} — ${feature.subtitle}", isProAccent = true)
            }
        }
    }
}

@Composable
private fun ComparisonLine(label: String, isProAccent: Boolean) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (isProAccent) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(text = label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    }
}
