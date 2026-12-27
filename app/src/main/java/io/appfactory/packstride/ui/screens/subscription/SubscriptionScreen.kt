package io.appfactory.packstride.ui.screens.subscription

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.appfactory.packstride.BuildConfig
import io.appfactory.packstride.R
import io.appfactory.packstride.domain.model.ProFeature
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.platform.BillingProductOffer
import io.appfactory.packstride.platform.DistributionInfo
import io.appfactory.packstride.platform.SubscriptionPlan
import io.appfactory.packstride.ui.common.StatusSnackbarEffect
import io.appfactory.packstride.ui.common.UiText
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
    var openLegalDoc by rememberSaveable { mutableStateOf<LegalDocType?>(null) }
    val selectedPlan = state.selectedBillingPlan

    StatusSnackbarEffect(
        statusMessage = state.statusMessage,
        snackbarHostState = snackbarHostState,
        onClearStatus = { viewModel.onAction(SettingsAction.ClearStatus) },
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SubscriptionTopBar(
                onBack = {
                    viewModel.onAction(SettingsAction.ClearStatus)
                    onBack()
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        SubscriptionBody(
            state = state,
            selectedPlan = selectedPlan,
            onSelectPlan = { viewModel.onAction(SettingsAction.SelectPlan(it)) },
            onTogglePlan = { togglePlan(context, state, selectedPlan, viewModel::onAction) },
            onRestore = { viewModel.onAction(SettingsAction.RestorePurchases) },
            onManagePlay = {
                openPlaySubscriptions(context) {
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.sub_play_manage_fallback))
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
                text = stringResource(R.string.sub_title),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack, modifier = Modifier.testTag("btn_subscription_back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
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
    val selectedOffer = state.billingCatalog.offers[selectedPlan]
    val canSwitchBackToFree = BuildConfig.DEBUG || DistributionInfo.IS_FOSS

    Column(
        modifier =
        modifier
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PlanStatusHeroCard(isPro = isPro, isBillingLive = state.isBillingLive)
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleMedium)
        SubscriptionPlan.entries.forEach { plan ->
            PlanOptionCard(
                plan = plan,
                offer = state.billingCatalog.offers[plan],
                selected = selectedPlan == plan,
                onClick = { onSelectPlan(plan) },
            )
        }
        if (!isPro || canSwitchBackToFree) {
            val ctaLabel =
                when {
                    isPro -> stringResource(R.string.sub_btn_return_free)
                    state.isBillingLive && selectedOffer?.hasIntroOffer == true ->
                        stringResource(R.string.cta_start_intro_7d, selectedOffer.introFormattedPrice.orEmpty())
                    else -> stringResource(R.string.sub_btn_unlock_plan, stringResource(selectedPlan.titleRes))
                }
            Button(
                onClick = onTogglePlan,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_activate_pro_plan"),
            ) {
                Text(
                    text = ctaLabel,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        PlanDisclosureNotice(
            isPro = isPro,
            isBillingLive = state.isBillingLive,
            hasPendingPurchase = state.billingCatalog.hasPendingPurchase,
            selectedPlan = selectedPlan,
            selectedOffer = selectedOffer,
        )
        FreeVsProComparisonCard()
        SubscriptionActionsRow(onRestore = onRestore, onManagePlay = onManagePlay)
        SubscriptionLegalFooter(onOpenLegal = onOpenLegal)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PlanDisclosureNotice(
    isPro: Boolean,
    isBillingLive: Boolean,
    hasPendingPurchase: Boolean,
    selectedPlan: SubscriptionPlan,
    selectedOffer: BillingProductOffer?,
) {
    if (hasPendingPurchase) {
        Text(
            text = stringResource(R.string.sub_pending_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_pending_notice"),
        )
    } else if (isBillingLive && !isPro && selectedOffer?.hasIntroOffer == true) {
        Text(
            text =
            stringResource(
                R.string.sub_disclosure_renewal,
                selectedOffer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(selectedPlan, selectedOffer.formattedPrice),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    } else if (isBillingLive && !isPro && selectedPlan.isSubscription) {
        val displayPrice =
            selectedOffer?.formattedPrice?.let { formatOfferCyclePrice(selectedPlan, it) }
                ?: "${selectedPlan.priceLabel} ${stringResource(selectedPlan.periodLabelRes)}"
        Text(
            text = stringResource(R.string.sub_disclosure_renewal_standard, displayPrice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().testTag("sub_renewal_disclosure"),
        )
    }
}

@Composable
private fun formatOfferCyclePrice(plan: SubscriptionPlan, formattedPrice: String): String = when (plan) {
    SubscriptionPlan.MONTHLY -> formattedPrice + stringResource(R.string.cycle_short_monthly)
    SubscriptionPlan.YEARLY -> formattedPrice + stringResource(R.string.cycle_short_yearly)
    SubscriptionPlan.LIFETIME -> formattedPrice
}

@Composable
private fun SubscriptionActionsRow(onRestore: () -> Unit, onManagePlay: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_restore_purchases"),
        ) {
            Text(
                stringResource(R.string.sub_btn_restore),
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!DistributionInfo.IS_FOSS) {
            OutlinedButton(
                onClick = onManagePlay,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_manage_subscription"),
            ) {
                Text(
                    stringResource(R.string.sub_btn_manage_play),
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
        TextButton(onClick = { onOpenLegal(LegalDocType.TERMS) }, modifier = Modifier.testTag("btn_sub_terms")) {
            Text(stringResource(R.string.legal_terms_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = { onOpenLegal(LegalDocType.PRIVACY) }, modifier = Modifier.testTag("btn_sub_privacy")) {
            Text(stringResource(R.string.legal_privacy_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun togglePlan(
    context: Context,
    state: SettingsUiState,
    selectedPlan: SubscriptionPlan,
    onAction: (SettingsAction) -> Unit,
) {
    if (state.tier == AppTier.PRO) {
        onAction(SettingsAction.ToggleProPreview(false))
        onAction(SettingsAction.ShowStatus(UiText.Resource(R.string.sub_status_switched_free)))
    } else {
        onAction(SettingsAction.PurchasePlan(selectedPlan, context.findActivity()))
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
                    val heroTitleRes = if (isPro) R.string.settings_sub_pro_title else R.string.settings_sub_free_title
                    Text(
                        text = stringResource(heroTitleRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                PlanStatusBadge(isPro = isPro)
            }
            Text(
                text = stringResource(if (isPro) R.string.sub_hero_pro_body else R.string.sub_hero_free_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isBillingLive) {
                Text(
                    text = stringResource(R.string.sub_preview_pricing_note),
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
            text = stringResource(if (isPro) R.string.sub_badge_active else R.string.tier_free),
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
private fun PlanOptionCard(
    plan: SubscriptionPlan,
    offer: BillingProductOffer?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor =
        if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val priceText = offer?.formattedPrice ?: plan.priceLabel
    val subtitleText =
        if (offer?.hasIntroOffer == true) {
            stringResource(
                R.string.plan_intro_then_cycle,
                offer.introFormattedPrice.orEmpty(),
                formatOfferCyclePrice(plan, offer.formattedPrice),
            )
        } else {
            stringResource(plan.descriptionRes)
        }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(width = if (selected) 2.dp else 1.dp, color = borderColor),
        modifier =
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .testTag("plan_card_${plan.name}")
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(plan.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    plan.badgeRes?.let { badgeRes ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = stringResource(badgeRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = priceText,
                    style = MonoMetrics.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(plan.periodLabelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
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
            Text(stringResource(R.string.sub_free_forever_title), style = MaterialTheme.typography.titleSmall)
            val freeFeatures =
                listOf(
                    stringResource(R.string.sub_free_feature_1),
                    stringResource(R.string.sub_free_feature_2),
                    stringResource(R.string.sub_free_feature_3),
                    stringResource(R.string.sub_free_feature_4),
                )
            freeFeatures.forEach { item -> ComparisonLine(label = item, isProAccent = false) }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = stringResource(R.string.sub_pro_unlocked_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            ProFeature.entries.forEach { feature ->
                ComparisonLine(
                    label = "${stringResource(feature.titleRes)} — ${stringResource(feature.subtitleRes)}",
                    isProAccent = true,
                )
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
