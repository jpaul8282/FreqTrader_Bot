package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.OpenTradeDto
import com.example.data.model.PerformanceItemDto
import com.example.data.model.StrategyPerformanceSummary
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatCoin
import com.example.ui.components.formatSignedPercent
import com.example.ui.state.FreqtradeUiState
import com.example.ui.theme.LocalTradingColors
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradesScreen(
    state: FreqtradeUiState,
    onLoadMore: () -> Unit,
    onOpenTradeDetail: (OpenTradeDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = state.snapshot ?: return
    val compact = state.compactCards
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Closed, 1=Pairs, 2=Strategies
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var outcomeFilter by rememberSaveable { mutableStateOf("ALL") } // ALL, WINS, LOSSES
    val stakeCurrency = snapshot.config.stakeCurrency

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                    modifier = Modifier.testTag("tab_closed_trades"),
                ) {
                    Text("Closed (${snapshot.closedTrades.totalTrades})")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                    modifier = Modifier.testTag("tab_pair_performance"),
                ) {
                    Text("Pairs (${snapshot.performance.size})")
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                    modifier = Modifier.testTag("tab_strategy_performance"),
                ) {
                    Text("Strategy")
                }
            }

            when (selectedTab) {
                0 -> {
                    val filteredClosed = snapshot.closedTrades.trades.filter { trade ->
                        val matchesQuery = searchQuery.isBlank() ||
                            trade.pair.contains(searchQuery, ignoreCase = true) ||
                            (trade.exitReason?.contains(searchQuery, ignoreCase = true) == true) ||
                            (trade.strategy?.contains(searchQuery, ignoreCase = true) == true)
                        val matchesOutcome = when (outcomeFilter) {
                            "WINS" -> trade.effectiveProfitAbs >= 0
                            "LOSSES" -> trade.effectiveProfitAbs < 0
                            else -> true
                        }
                        matchesQuery && matchesOutcome
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search pair, strategy, exit reason...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trades_search_input"),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to "All", "WINS" to "Wins", "LOSSES" to "Losses").forEach { (key, label) ->
                                FilterChip(
                                    selected = outcomeFilter == key,
                                    onClick = { outcomeFilter = key },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("trades_filter_${key.lowercase()}"),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (filteredClosed.isEmpty()) {
                            item {
                                EmptySectionCard("No closed trades match your search/filter.")
                            }
                        } else {
                            items(filteredClosed, key = { it.tradeId }) { trade ->
                                ClosedTradeItemCard(
                                    trade = trade,
                                    stakeCurrency = stakeCurrency,
                                    compact = compact,
                                    onClick = { onOpenTradeDetail(trade) },
                                )
                            }
                            if (snapshot.closedTrades.trades.size < snapshot.closedTrades.totalTrades) {
                                item {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        enabled = !state.isRefreshing,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text("Load More Trades")
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (snapshot.performance.isEmpty()) {
                            item {
                                EmptySectionCard("Pair performance will appear after trades close.")
                            }
                        } else {
                            val maxAbsPct = snapshot.performance
                                .maxOfOrNull { abs(it.effectiveProfitPct) }
                                ?.coerceAtLeast(1.0) ?: 1.0
                            items(snapshot.performance, key = { it.pair }) { item ->
                                PairPerformanceCard(
                                    item = item,
                                    stakeCurrency = stakeCurrency,
                                    maxAbsPct = maxAbsPct,
                                    compact = compact,
                                )
                            }
                        }
                    }
                }

                2 -> {
                    val strategies = state.strategyBreakdown
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (strategies.isEmpty()) {
                            item {
                                EmptySectionCard("Strategy comparison appears once closed trades exist.")
                            }
                        } else {
                            val maxAbs = strategies.maxOfOrNull { abs(it.totalProfitAbs) }?.coerceAtLeast(1.0) ?: 1.0
                            items(strategies, key = { it.strategyName }) { summary ->
                                StrategyPerformanceCard(
                                    summary = summary,
                                    stakeCurrency = stakeCurrency,
                                    maxAbsProfit = maxAbs,
                                    compact = compact,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClosedTradeItemCard(
    trade: OpenTradeDto,
    stakeCurrency: String,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val tradingColors = LocalTradingColors.current
    val pct = trade.effectiveProfitPct
    val isProfit = pct >= 0
    val container = if (isProfit) tradingColors.profitContainer else tradingColors.lossContainer
    val onContainer = if (isProfit) tradingColors.onProfitContainer else tradingColors.onLossContainer
    val accent = if (isProfit) tradingColors.profit else tradingColors.loss

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable { onClick() },
    ) {
        Column(modifier = Modifier.padding(if (compact) 11.dp else 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "#${trade.tradeId} • ${trade.pair}",
                    style = MaterialTheme.typography.titleMedium,
                )
                StatusBadge(
                    label = formatSignedPercent(pct),
                    containerColor = container,
                    contentColor = onContainer,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${formatCoin(trade.openRate)} -> ${formatCoin(trade.closeRate ?: trade.openRate)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatCoin(trade.effectiveProfitAbs, trade.stakeCurrency ?: stakeCurrency),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${trade.strategy ?: "strategy"} • ${trade.exitReason ?: "exit"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = trade.closeDate ?: trade.openDate ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PairPerformanceCard(
    item: PerformanceItemDto,
    stakeCurrency: String,
    maxAbsPct: Double,
    compact: Boolean,
) {
    val tradingColors = LocalTradingColors.current
    val pct = item.effectiveProfitPct
    val isPositive = pct >= 0
    val color = if (isPositive) tradingColors.profit else tradingColors.loss
    val progress = (abs(pct) / maxAbsPct).toFloat().coerceIn(0.04f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(if (compact) 11.dp else 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = item.pair, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${formatSignedPercent(pct)} (${item.count} trades)",
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                )
            }
            if (item.profitAbs != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Net: ${formatCoin(item.profitAbs, stakeCurrency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )
        }
    }
}

@Composable
private fun StrategyPerformanceCard(
    summary: StrategyPerformanceSummary,
    stakeCurrency: String,
    maxAbsProfit: Double,
    compact: Boolean,
) {
    val tradingColors = LocalTradingColors.current
    val isPositive = summary.totalProfitAbs >= 0
    val color = if (isPositive) tradingColors.profit else tradingColors.loss
    val progress = (abs(summary.totalProfitAbs) / maxAbsProfit).toFloat().coerceIn(0.05f, 1f)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(if (compact) 11.dp else 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = summary.strategyName,
                    style = MaterialTheme.typography.titleMedium,
                )
                StatusBadge(
                    label = formatCoin(summary.totalProfitAbs, stakeCurrency),
                    containerColor = if (isPositive) tradingColors.profitContainer else tradingColors.lossContainer,
                    contentColor = if (isPositive) tradingColors.onProfitContainer else tradingColors.onLossContainer,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${summary.wins}W / ${summary.losses}L (${String.format(Locale.US, "%.1f%%", summary.winRatePct)} win)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Avg ${formatSignedPercent(summary.avgProfitPct)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
            )
        }
    }
}

@Composable
fun EmptySectionCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
        )
    }
}
