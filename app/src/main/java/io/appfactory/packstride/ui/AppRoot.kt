package io.appfactory.packstride.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.appfactory.packstride.AppContainer
import io.appfactory.packstride.R
import io.appfactory.packstride.platform.AppTier
import io.appfactory.packstride.ui.common.UiText
import io.appfactory.packstride.ui.screens.auth.AuthScreen
import io.appfactory.packstride.ui.screens.auth.AuthViewModel
import io.appfactory.packstride.ui.screens.locker.GearLockerScreen
import io.appfactory.packstride.ui.screens.locker.GearLockerViewModel
import io.appfactory.packstride.ui.screens.settings.SettingsAction
import io.appfactory.packstride.ui.screens.settings.SettingsScreen
import io.appfactory.packstride.ui.screens.settings.SettingsViewModel
import io.appfactory.packstride.ui.screens.subscription.SubscriptionScreen
import io.appfactory.packstride.ui.screens.toolbox.ToolboxScreen
import io.appfactory.packstride.ui.screens.toolbox.ToolboxViewModel
import io.appfactory.packstride.ui.screens.trips.TripsScreen
import io.appfactory.packstride.ui.screens.trips.TripsViewModel

const val ACTION_NEW_TRIP = "io.appfactory.packstride.ACTION_NEW_TRIP"
const val ACTION_QUICK_ADD_GEAR = "io.appfactory.packstride.ACTION_QUICK_ADD_GEAR"

private const val ROUTE_AUTH = "auth"
private const val ROUTE_SUBSCRIPTION = "subscription"

private enum class TopDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val testTag: String,
) {
    TRIPS("trips", R.string.nav_trips, Icons.Default.Backpack, "nav_trips"),
    LOCKER("locker", R.string.nav_locker, Icons.Default.Inventory2, "nav_locker"),
    TOOLBOX("toolbox", R.string.nav_toolbox, Icons.Default.Build, "nav_toolbox"),
    SETTINGS("settings", R.string.nav_settings, Icons.Default.Settings, "nav_settings"),
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    modifier: Modifier = Modifier,
    launchAction: String? = null,
    incomingSharedText: String? = null,
    onConsumeLaunchAction: () -> Unit = {},
    onConsumeSharedText: () -> Unit = {},
) {
    val context = LocalContext.current
    val container = remember(context) { AppContainer.from(context) }

    val appRootViewModel: AppRootViewModel = viewModel(factory = AppRootViewModel.factory(container))
    val tripsViewModel: TripsViewModel = viewModel(factory = TripsViewModel.factory(container))
    val lockerViewModel: GearLockerViewModel = viewModel(factory = GearLockerViewModel.factory(container))
    val toolboxViewModel: ToolboxViewModel = viewModel(factory = ToolboxViewModel.factory(container))
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
    val authViewModel: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))

    val shellState by appRootViewModel.shellState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, settingsViewModel) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    settingsViewModel.onAction(SettingsAction.RefreshEntitlements)
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopDestination = TopDestination.entries.any { it.route == currentRoute } || currentRoute == null

    var newTripTrigger by rememberSaveable { mutableIntStateOf(0) }
    var quickAddTrigger by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(launchAction) {
        when (launchAction) {
            ACTION_NEW_TRIP -> {
                navController.navigate(TopDestination.TRIPS.route) { launchSingleTop = true }
                newTripTrigger++
                onConsumeLaunchAction()
            }
            ACTION_QUICK_ADD_GEAR -> {
                navController.navigate(TopDestination.LOCKER.route) { launchSingleTop = true }
                quickAddTrigger++
                onConsumeLaunchAction()
            }
        }
    }

    LaunchedEffect(incomingSharedText) {
        if (!incomingSharedText.isNullOrBlank()) {
            navController.navigate(TopDestination.TOOLBOX.route) { launchSingleTop = true }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            if (isTopDestination) {
                PackStrideTopBar(isPro = shellState.tier == AppTier.PRO)
            }
        },
        bottomBar = {
            if (isTopDestination) {
                PackStrideBottomBar(navController = navController)
            }
        },
    ) { innerPadding ->
        AppNavHost(
            navController = navController,
            tripsViewModel = tripsViewModel,
            lockerViewModel = lockerViewModel,
            toolboxViewModel = toolboxViewModel,
            settingsViewModel = settingsViewModel,
            authViewModel = authViewModel,
            newTripTrigger = newTripTrigger,
            quickAddTrigger = quickAddTrigger,
            incomingSharedText = incomingSharedText,
            onConsumeSharedText = onConsumeSharedText,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    tripsViewModel: TripsViewModel,
    lockerViewModel: GearLockerViewModel,
    toolboxViewModel: ToolboxViewModel,
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel,
    newTripTrigger: Int,
    quickAddTrigger: Int,
    incomingSharedText: String?,
    onConsumeSharedText: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = TopDestination.TRIPS.route,
        modifier = modifier,
    ) {
        composable(TopDestination.TRIPS.route) {
            TripsScreen(viewModel = tripsViewModel, openNewTripTrigger = newTripTrigger)
        }
        composable(TopDestination.LOCKER.route) {
            GearLockerScreen(viewModel = lockerViewModel, openQuickAddTrigger = quickAddTrigger)
        }
        composable(TopDestination.TOOLBOX.route) {
            ToolboxScreen(
                viewModel = toolboxViewModel,
                incomingSharedText = incomingSharedText,
                onConsumeSharedText = onConsumeSharedText,
                onOpenPlans = { navController.navigate(ROUTE_SUBSCRIPTION) { launchSingleTop = true } },
            )
        }
        composable(TopDestination.SETTINGS.route) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateToAuth = { navController.navigate(ROUTE_AUTH) { launchSingleTop = true } },
                onNavigateToSubscription = {
                    navController.navigate(ROUTE_SUBSCRIPTION) { launchSingleTop = true }
                },
            )
        }
        composable(ROUTE_AUTH) {
            AuthScreen(
                viewModel = authViewModel,
                onContinueOffline = { navController.popBackStack() },
                onAuthSuccess = {
                    settingsViewModel.onAction(
                        SettingsAction.ShowStatus(UiText.Resource(R.string.status_signed_in_cloud_backup)),
                    )
                    navController.popBackStack()
                },
            )
        }
        composable(ROUTE_SUBSCRIPTION) {
            SubscriptionScreen(
                viewModel = settingsViewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PackStrideTopBar(isPro: Boolean) {
    TopAppBar(
        title = {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        actions = {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.padding(end = 12.dp),
            ) {
                Text(
                    text = stringResource(if (isPro) R.string.tier_pro else R.string.tier_free),
                    style = MaterialTheme.typography.labelSmall,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.testTag("topbar_tier_badge").padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        },
    )
}

@Composable
private fun PackStrideBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    NavigationBar {
        TopDestination.entries.forEach { dest ->
            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
            val label = stringResource(dest.labelRes)
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(dest.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(dest.icon, contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag(dest.testTag),
            )
        }
    }
}
