package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OpenTradeDto
import com.example.ui.components.BotControlDeckCard
import com.example.ui.components.ConfirmForceExitAllDialog
import com.example.ui.components.ConfirmForceExitDialog
import com.example.ui.components.ForceEnterDialog
import com.example.ui.components.OpenTradeCard
import com.example.ui.components.PerformanceChartCard
import com.example.ui.components.ProfitHeroCard
import com.example.ui.state.FreqtradeUiState
import com.example.ui.theme.LocalTradingColors

@Composable
fun DeskScreen(
    state: FreqtradeUiState,
    onStartBot: () -> Unit,
    onStopBot: () -> Unit,
    onStopBuy: () -> Unit,
    onReloadConfig: () -> Unit,
    onForceEnter: (pair: String, side: String, stake: Double?, price: Double?, leverage: Double?) -> Unit,
    onForceExit: (Int) -> Unit,
    onForceExitAll: () -> Unit,
    onOpenTradeDetail: (OpenTradeDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = state.snapshot ?: return
    val tradingColors = LocalTradingColors.current
    val compact = state.compactCards
    var tradeToExit by remember { mutableStateOf<OpenTradeDto?>(null) }
    var showForceEnterDialog by remember { mutableStateOf(false) }
    var showExitAllDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("desk_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
        ) {
            item {
                BotControlDeckCard(
                    config = snapshot.config,
                    version = snapshot.version,
                    isActionPending = state.isActionPending,
                    isDemoMode = state.isDemoMode,
                    compact = compact,
                    lastSyncedLabel = state.lastSyncedLabel,
                    onStart = onStartBot,
                    onStop = onStopBot,
                    onStopBuy = onStopBuy,
                    onReload = onReloadConfig,
                )
            }

            item {
                ProfitHeroCard(
                    profit = snapshot.profit,
                    stakeCurrency = snapshot.config.stakeCurrency,
                    walletTotal = snapshot.balance.total,
                    openTradeCount = snapshot.openTrades.size,
                    maxOpenTrades = snapshot.config.maxOpenTrades,
                    compact = compact,
                )
            }

            item {
                PerformanceChartCard(
                    dailyRecords = snapshot.daily.data,
                    stakeCurrency = snapshot.daily.stakeCurrency.ifBlank { snapshot.config.stakeCurrency },
                    compact = compact,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Open Positions (${snapshot.openTrades.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (snapshot.openTrades.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showExitAllDialog = true },
                            enabled = !state.isActionPending,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = tradingColors.loss),
                            modifier = Modifier.testTag("exit_all_button"),
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exit All")
                        }
                    }
                }
            }

            if (snapshot.openTrades.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                MaterialTheme.shapes.medium,
                            )
                            .testTag("empty_open_trades_card"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_trades),
                                contentDescription = stringResource(R.string.cd_empty_trades),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(MaterialTheme.shapes.small),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Open Positions",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Scanning ${snapshot.whitelist.whitelist.size} whitelisted pairs with ${snapshot.config.strategy ?: "active strategy"}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(snapshot.openTrades, key = { it.tradeId }) { trade ->
                    OpenTradeCard(
                        trade = trade,
                        stakeCurrency = snapshot.config.stakeCurrency,
                        isActionPending = state.isActionPending,
                        compact = compact,
                        onOpenDetail = onOpenTradeDetail,
                        onRequestForceExit = { tradeToExit = it },
                    )
                }
            }

            if (snapshot.config.forceEntryEnable) {
                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }

        if (snapshot.config.forceEntryEnable) {
            ExtendedFloatingActionButton(
                onClick = { showForceEnterDialog = true },
                icon = {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_force_enter),
                    )
                },
                text = { Text("Force Enter") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("force_enter_fab"),
            )
        }
    }

    tradeToExit?.let { target ->
        ConfirmForceExitDialog(
            trade = target,
            onConfirm = {
                onForceExit(target.tradeId)
                tradeToExit = null
            },
            onDismiss = { tradeToExit = null },
        )
    }

    if (showExitAllDialog) {
        ConfirmForceExitAllDialog(
            openTradeCount = snapshot.openTrades.size,
            onConfirm = {
                onForceExitAll()
                showExitAllDialog = false
            },
            onDismiss = { showExitAllDialog = false },
        )
    }

    if (showForceEnterDialog) {
        ForceEnterDialog(
            stakeCurrency = snapshot.config.stakeCurrency,
            shortAllowed = snapshot.config.shortAllowed,
            onSubmit = { pair, side, stake, price, leverage ->
                onForceEnter(pair, side, stake, price, leverage)
                showForceEnterDialog = false
            },
            onDismiss = { showForceEnterDialog = false },
        )
    }
}
