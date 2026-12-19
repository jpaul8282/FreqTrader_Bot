package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.ConnectionPreferences
import com.example.data.model.BotProfile
import com.example.data.model.OpenTradeDto
import com.example.data.model.ThemeMode
import com.example.ui.components.StatusBadge
import com.example.ui.screens.ConnectScreen
import com.example.ui.screens.ConsoleScreen
import com.example.ui.screens.DeskScreen
import com.example.ui.screens.PairsAndWalletScreen
import com.example.ui.screens.TradeDetailScreen
import com.example.ui.screens.TradesScreen
import com.example.ui.state.FreqtradeUiState
import com.example.ui.state.FreqtradeViewModel
import com.example.ui.state.FreqtradeViewModelFactory
import com.example.ui.state.SessionState
import com.example.ui.theme.FreqtradeTheme
import com.example.ui.theme.LocalTradingColors

object FreqtradeRoutes {
    const val DESK = "desk"
    const val TRADES = "trades"
    const val PAIRS = "pairs"
    const val CONSOLE = "console"
    const val TRADE_DETAIL = "trade_detail"
}

private data class NavDestinationItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TopDestinations = listOf(
    NavDestinationItem(
        route = FreqtradeRoutes.DESK,
        labelRes = R.string.nav_desk,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
    ),
    NavDestinationItem(
        route = FreqtradeRoutes.TRADES,
        labelRes = R.string.nav_trades,
        selectedIcon = Icons.AutoMirrored.Filled.ShowChart,
        unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart,
    ),
    NavDestinationItem(
        route = FreqtradeRoutes.PAIRS,
        labelRes = R.string.nav_markets,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
    ),
    NavDestinationItem(
        route = FreqtradeRoutes.CONSOLE,
        labelRes = R.string.nav_console,
        selectedIcon = Icons.Filled.Terminal,
        unselectedIcon = Icons.Outlined.Terminal,
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferences = ConnectionPreferences(applicationContext)
        setContent {
            val vm: FreqtradeViewModel = viewModel(
                factory = FreqtradeViewModelFactory(preferences = preferences),
            )
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            FreqtradeTheme(darkTheme = darkTheme) {
                FreqtradeApp(
                    state = uiState,
                    onTestPing = vm::testPing,
                    onConnect = vm::connect,
                    onEnterDemoMode = vm::enterDemoMode,
                    onSwitchProfile = vm::switchProfile,
                    onDeleteProfile = vm::deleteProfile,
                    onRefresh = { vm.refreshSnapshot(silent = false) },
                    onStartBot = vm::startBot,
                    onStopBot = vm::stopBot,
                    onStopBuy = vm::stopBuy,
                    onReloadConfig = vm::reloadConfig,
                    onForceEnter = vm::forceEnter,
                    onForceExit = vm::forceExit,
                    onForceExitAll = vm::forceExitAll,
                    onOpenTradeDetail = vm::openTradeDetail,
                    onCloseTradeDetail = vm::closeTradeDetail,
                    onLoadMoreTrades = vm::loadMoreClosedTrades,
                    onAddBlacklist = vm::addBlacklistPair,
                    onRemoveBlacklist = vm::removeBlacklistPair,
                    onAddLock = vm::addLock,
                    onDeleteLock = vm::deleteLock,
                    onToggleAutoPolling = vm::toggleAutoPolling,
                    onSetPollInterval = vm::setPollInterval,
                    onSetMaxRetries = vm::setMaxRetries,
                    onSetThemeMode = vm::setThemeMode,
                    onToggleQuickTheme = vm::toggleQuickDarkLight,
                    onSetCompactCards = vm::setCompactCards,
                    onDisconnect = vm::disconnect,
                    onConsumeSnackbar = vm::consumeSnackbar,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FreqtradeApp(
    state: FreqtradeUiState,
    onTestPing: (String) -> Unit,
    onConnect: (String, String, String) -> Unit,
    onEnterDemoMode: () -> Unit = {},
    onSwitchProfile: (BotProfile) -> Unit = {},
    onDeleteProfile: (String) -> Unit = {},
    onRefresh: () -> Unit,
    onStartBot: () -> Unit,
    onStopBot: () -> Unit,
    onStopBuy: () -> Unit,
    onReloadConfig: () -> Unit,
    onForceEnter: (String, String, Double?, Double?, Double?) -> Unit,
    onForceExit: (Int) -> Unit,
    onForceExitAll: () -> Unit = {},
    onOpenTradeDetail: (OpenTradeDto) -> Unit = {},
    onCloseTradeDetail: () -> Unit = {},
    onLoadMoreTrades: () -> Unit,
    onAddBlacklist: (String) -> Unit,
    onRemoveBlacklist: (String) -> Unit,
    onAddLock: (String, Int, String, String) -> Unit,
    onDeleteLock: (Int) -> Unit,
    onToggleAutoPolling: () -> Unit,
    onSetPollInterval: (Int) -> Unit = {},
    onSetMaxRetries: (Int) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onToggleQuickTheme: () -> Unit = {},
    onSetCompactCards: (Boolean) -> Unit = {},
    onDisconnect: () -> Unit,
    onConsumeSnackbar: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onConsumeSnackbar()
        }
    }

    when (state.sessionState) {
        SessionState.Restoring -> {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        SessionState.Disconnected -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                            )
                        },
                        actions = {
                            IconButton(
                                onClick = onToggleQuickTheme,
                                modifier = Modifier.testTag("theme_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = if (state.themeMode == ThemeMode.LIGHT) {
                                        Icons.Filled.DarkMode
                                    } else {
                                        Icons.Filled.LightMode
                                    },
                                    contentDescription = "Toggle dark or light theme",
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { padding ->
                ConnectScreen(
                    state = state,
                    onTestPing = onTestPing,
                    onConnect = onConnect,
                    onEnterDemoMode = onEnterDemoMode,
                    onSelectProfile = onSwitchProfile,
                    onDeleteProfile = onDeleteProfile,
                    modifier = Modifier.padding(padding),
                )
            }
        }

        SessionState.Connected -> {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val tradingColors = LocalTradingColors.current

            val navigateToTradeDetail: (OpenTradeDto) -> Unit = { trade ->
                onOpenTradeDetail(trade)
                navController.navigate(FreqtradeRoutes.TRADE_DETAIL) {
                    launchSingleTop = true
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = state.snapshot?.config?.botName?.takeIf { it.isNotBlank() }
                                            ?: stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge,
                                    )
                                    if (state.isDemoMode) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusBadge(
                                            label = "DEMO",
                                            containerColor = tradingColors.warningContainer,
                                            contentColor = tradingColors.onWarningContainer,
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = onToggleQuickTheme,
                                    modifier = Modifier.testTag("theme_toggle_button"),
                                ) {
                                    Icon(
                                        imageVector = if (state.themeMode == ThemeMode.LIGHT) {
                                            Icons.Filled.DarkMode
                                        } else {
                                            Icons.Filled.LightMode
                                        },
                                        contentDescription = "Toggle dark or light theme",
                                    )
                                }
                                IconButton(
                                    onClick = onRefresh,
                                    enabled = !state.isRefreshing,
                                    modifier = Modifier.testTag("refresh_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = stringResource(R.string.cd_refresh),
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                    },
                    bottomBar = {
                        if (!useNavigationRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                TopDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == dest.route
                                    } == true
                                    val label = stringResource(dest.labelRes)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("nav_${dest.route}"),
                                    )
                                }
                            }
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                TopDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == dest.route
                                    } == true
                                    val label = stringResource(dest.labelRes)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("rail_${dest.route}"),
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            if (state.isRefreshing || state.isActionPending) {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth(),
                                )
                            }

                            NavHost(
                                navController = navController,
                                startDestination = FreqtradeRoutes.DESK,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                composable(FreqtradeRoutes.DESK) {
                                    DeskScreen(
                                        state = state,
                                        onStartBot = onStartBot,
                                        onStopBot = onStopBot,
                                        onStopBuy = onStopBuy,
                                        onReloadConfig = onReloadConfig,
                                        onForceEnter = onForceEnter,
                                        onForceExit = onForceExit,
                                        onForceExitAll = onForceExitAll,
                                        onOpenTradeDetail = navigateToTradeDetail,
                                    )
                                }
                                composable(FreqtradeRoutes.TRADES) {
                                    TradesScreen(
                                        state = state,
                                        onLoadMore = onLoadMoreTrades,
                                        onOpenTradeDetail = navigateToTradeDetail,
                                    )
                                }
                                composable(FreqtradeRoutes.PAIRS) {
                                    PairsAndWalletScreen(
                                        state = state,
                                        onAddBlacklist = onAddBlacklist,
                                        onRemoveBlacklist = onRemoveBlacklist,
                                        onAddLock = onAddLock,
                                        onDeleteLock = onDeleteLock,
                                    )
                                }
                                composable(FreqtradeRoutes.CONSOLE) {
                                    ConsoleScreen(
                                        state = state,
                                        onToggleAutoPolling = onToggleAutoPolling,
                                        onSetPollInterval = onSetPollInterval,
                                        onSetMaxRetries = onSetMaxRetries,
                                        onSetThemeMode = onSetThemeMode,
                                        onSetCompactCards = onSetCompactCards,
                                        onSwitchProfile = onSwitchProfile,
                                        onEnterDemoMode = onEnterDemoMode,
                                        onRetryNow = onRefresh,
                                        onDisconnect = onDisconnect,
                                    )
                                }
                                composable(FreqtradeRoutes.TRADE_DETAIL) {
                                    TradeDetailScreen(
                                        state = state,
                                        onBack = {
                                            onCloseTradeDetail()
                                            navController.popBackStack()
                                        },
                                        onForceExit = onForceExit,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
