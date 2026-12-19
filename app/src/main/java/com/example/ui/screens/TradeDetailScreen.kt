package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.CandlestickChart
import com.example.ui.components.ConfirmForceExitDialog
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatCoin
import com.example.ui.components.formatSignedPercent
import com.example.ui.state.FreqtradeUiState
import com.example.ui.theme.LocalTradingColors

@Composable
fun TradeDetailScreen(
    state: FreqtradeUiState,
    onBack: () -> Unit,
    onForceExit: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val trade = state.selectedTrade
    if (trade == null) {
        onBack()
        return
    }

    val tradingColors = LocalTradingColors.current
    val stakeCurrency = trade.stakeCurrency ?: state.snapshot?.config?.stakeCurrency ?: "USDT"
    val pct = trade.effectiveProfitPct
    val isProfit = pct >= 0
    val pnlColor = if (isProfit) tradingColors.profit else tradingColors.loss
    val pnlContainer = if (isProfit) tradingColors.profitContainer else tradingColors.lossContainer
    val pnlOnContainer = if (isProfit) tradingColors.onProfitContainer else tradingColors.onLossContainer
    var showConfirmExit by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("trade_detail_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("trade_detail_back_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                            )
                        }
                        Column {
                            Text(
                                text = "${trade.pair}  #${trade.tradeId}",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "${if (trade.isOpen) "Open Position" else "Closed Trade"} • ${trade.strategy ?: state.snapshot?.config?.strategy ?: "Strategy"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    StatusBadge(
                        label = formatSignedPercent(pct),
                        containerColor = pnlContainer,
                        contentColor = pnlOnContainer,
                    )
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Live Candle Chart (${trade.timeframe ?: state.snapshot?.config?.timeframe ?: "5m"})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            if (state.isDemoMode) {
                                StatusBadge(
                                    label = "SIMULATED",
                                    containerColor = tradingColors.warningContainer,
                                    contentColor = tradingColors.onWarningContainer,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when {
                            state.isLoadingCandles -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                }
                            }
                            state.tradeCandles.isEmpty() -> {
                                Text(
                                    text = state.candlesError ?: "No candle data available for this pair.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            else -> {
                                CandlestickChart(
                                    candles = state.tradeCandles,
                                    entryPrice = trade.openRate,
                                    stopLossPrice = trade.stopLossAbs,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Position Metrics",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DetailRow("Side", if (trade.isShort) "SHORT" else "LONG")
                        DetailRow("Leverage", "${trade.leverage ?: 1.0}x")
                        DetailRow("Stake Amount", formatCoin(trade.stakeAmount, stakeCurrency))
                        DetailRow("Quantity", formatCoin(trade.amount))
                        DetailRow("Entry Price", formatCoin(trade.openRate))
                        DetailRow(
                            label = if (trade.isOpen) "Current Price" else "Exit Price",
                            value = formatCoin(trade.currentRate ?: trade.closeRate ?: trade.openRate),
                        )
                        DetailRow(
                            label = "Net P&L",
                            value = "${formatCoin(trade.effectiveProfitAbs, stakeCurrency)} (${formatSignedPercent(pct)})",
                            valueColor = pnlColor,
                        )
                        trade.stopLossAbs?.let {
                            DetailRow(
                                label = "Stop Loss",
                                value = "${formatCoin(it)} (${trade.stopLossPct?.let { p -> formatSignedPercent(p) } ?: "-"})",
                                valueColor = tradingColors.loss,
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        DetailRow("Entry Tag", trade.enterTag ?: "-")
                        trade.exitReason?.let { DetailRow("Exit Reason", it) }
                        DetailRow("Opened", trade.openDate ?: "-")
                        trade.closeDate?.let { DetailRow("Closed", it) }
                        trade.exchange?.let { DetailRow("Exchange", it) }
                    }
                }
            }

            if (trade.isOpen) {
                item {
                    Button(
                        onClick = { showConfirmExit = true },
                        enabled = !state.isActionPending,
                        colors = ButtonDefaults.buttonColors(containerColor = tradingColors.loss),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("detail_force_exit_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Force Exit ${trade.pair}")
                    }
                }
            }
        }
    }

    if (showConfirmExit) {
        ConfirmForceExitDialog(
            trade = trade,
            onConfirm = {
                onForceExit(trade.tradeId)
                showConfirmExit = false
            },
            onDismiss = { showConfirmExit = false },
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor,
        )
    }
}
