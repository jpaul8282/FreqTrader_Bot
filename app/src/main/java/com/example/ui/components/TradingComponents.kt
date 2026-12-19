package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DailyRecordDto
import com.example.data.model.OpenTradeDto
import com.example.data.model.ProfitResponse
import com.example.data.model.ShowConfigResponse
import com.example.ui.theme.LocalTradingColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

fun formatSignedPercent(value: Double): String {
    val prefix = if (value > 0) "+" else ""
    return String.format(Locale.US, "%s%.2f%%", prefix, value)
}

fun formatCoin(value: Double, currency: String = ""): String {
    val formatted = when {
        abs(value) >= 1000 -> String.format(Locale.US, "%.2f", value)
        abs(value) >= 1 -> String.format(Locale.US, "%.4f", value)
        else -> String.format(Locale.US, "%.6f", value)
    }
    return if (currency.isNotBlank()) "$formatted $currency" else formatted
}

@Composable
fun StatusBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    showDot: Boolean = false,
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            if (showDot) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(contentColor),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BotControlDeckCard(
    config: ShowConfigResponse,
    version: String,
    isActionPending: Boolean,
    isDemoMode: Boolean,
    compact: Boolean,
    lastSyncedLabel: String?,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onStopBuy: () -> Unit,
    onReload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tradingColors = LocalTradingColors.current
    val isRunning = config.state.equals("running", ignoreCase = true)
    val stateContainer = if (isRunning) tradingColors.profitContainer else tradingColors.lossContainer
    val stateContent = if (isRunning) tradingColors.onProfitContainer else tradingColors.onLossContainer
    val pad = if (compact) 12.dp else 16.dp

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(pad)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = config.botName?.takeIf { it.isNotBlank() } ?: "Freqtrade Engine",
                        style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${config.strategy ?: "No Strategy"} • ${config.exchange ?: "Exchange"} • ${config.timeframe ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusBadge(
                    label = config.state.uppercase(),
                    containerColor = stateContainer,
                    contentColor = stateContent,
                    showDot = true,
                )
            }

            Spacer(modifier = Modifier.height(if (compact) 8.dp else 10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isDemoMode) {
                    StatusBadge(
                        label = "DEMO SANDBOX",
                        containerColor = tradingColors.warningContainer,
                        contentColor = tradingColors.onWarningContainer,
                    )
                }
                StatusBadge(
                    label = if (config.dryRun) "DRY RUN" else "LIVE TRADING",
                    containerColor = if (config.dryRun) {
                        tradingColors.warningContainer
                    } else {
                        tradingColors.lossContainer
                    },
                    contentColor = if (config.dryRun) {
                        tradingColors.onWarningContainer
                    } else {
                        tradingColors.onLossContainer
                    },
                )
                StatusBadge(
                    label = "v$version",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusBadge(
                    label = "STAKE ${config.stakeCurrency}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (lastSyncedLabel != null) {
                    StatusBadge(
                        label = lastSyncedLabel,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssistChip(
                    onClick = onStart,
                    enabled = !isActionPending && !isRunning,
                    label = { Text("Start") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        leadingIconContentColor = tradingColors.profit,
                    ),
                    modifier = Modifier.testTag("start_bot_chip"),
                )
                AssistChip(
                    onClick = onStop,
                    enabled = !isActionPending && isRunning,
                    label = { Text("Stop") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        leadingIconContentColor = tradingColors.loss,
                    ),
                    modifier = Modifier.testTag("stop_bot_chip"),
                )
                AssistChip(
                    onClick = onStopBuy,
                    enabled = !isActionPending && isRunning,
                    label = { Text("Stop Entry") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.PauseCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        leadingIconContentColor = tradingColors.warning,
                    ),
                    modifier = Modifier.testTag("stop_buy_chip"),
                )
                AssistChip(
                    onClick = onReload,
                    enabled = !isActionPending,
                    label = { Text("Reload") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("reload_config_chip"),
                )
            }
        }
    }
}

@Composable
fun ProfitHeroCard(
    profit: ProfitResponse,
    stakeCurrency: String,
    walletTotal: Double,
    openTradeCount: Int,
    maxOpenTrades: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val tradingColors = LocalTradingColors.current
    val isAllPositive = profit.profitAllCoin >= 0
    val headlineColor = if (isAllPositive) tradingColors.profit else tradingColors.loss
    val pad = if (compact) 14.dp else 20.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ),
            )
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .padding(pad),
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TOTAL NET P&L",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusBadge(
                    label = "$openTradeCount / $maxOpenTrades OPEN",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = formatCoin(profit.profitAllCoin, stakeCurrency),
                    style = MaterialTheme.typography.displaySmall,
                    color = headlineColor,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = formatSignedPercent(profit.profitAllPercent),
                    style = MaterialTheme.typography.titleMedium,
                    color = headlineColor,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetricTile(
                    label = "Closed P&L",
                    value = formatSignedPercent(profit.profitClosedPercent),
                    subValue = formatCoin(profit.profitClosedCoin, stakeCurrency),
                    valueColor = if (profit.profitClosedCoin >= 0) tradingColors.profit else tradingColors.loss,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Wallet Total",
                    value = formatCoin(walletTotal, stakeCurrency),
                    subValue = "Best: ${profit.bestPair ?: "-"}",
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val totalClosed = profit.winningTrades + profit.losingTrades
                val winRate = if (totalClosed > 0) (profit.winningTrades * 100.0 / totalClosed) else 0.0
                MetricTile(
                    label = "Win / Loss",
                    value = "${profit.winningTrades}W / ${profit.losingTrades}L",
                    subValue = String.format(Locale.US, "%.1f%% win rate", winRate),
                    valueColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    label = "Max Drawdown",
                    value = profit.maxDrawdown?.let { formatSignedPercent(-abs(it * 100.0)) } ?: "0.00%",
                    subValue = "Avg dur: ${profit.avgDuration ?: "-"}",
                    valueColor = tradingColors.warning,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subValue: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.55f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            .padding(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subValue,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DailyPnlChartCard(
    dailyRecords: List<DailyRecordDto>,
    stakeCurrency: String,
    modifier: Modifier = Modifier,
) {
    val tradingColors = LocalTradingColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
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
                    text = "Daily Profit (${dailyRecords.size}d)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stakeCurrency,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (dailyRecords.isEmpty()) {
                Text(
                    text = "No daily profit records reported by this bot yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val ordered = dailyRecords.reversed()
                val maxMagnitude = max(
                    ordered.maxOfOrNull { abs(it.effectiveAbsProfit) } ?: 1.0,
                    0.0001,
                )

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                ) {
                    val midY = size.height * 0.55f
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 2f,
                    )
                    drawLine(
                        color = gridColor.copy(alpha = 0.4f),
                        start = Offset(0f, size.height * 0.15f),
                        end = Offset(size.width, size.height * 0.15f),
                        strokeWidth = 1f,
                    )

                    val slotWidth = size.width / ordered.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.62f).coerceIn(6f, 36f)
                    val maxPositiveH = midY - 8f
                    val maxNegativeH = size.height - midY - 8f

                    ordered.forEachIndexed { index, record ->
                        val profit = record.effectiveAbsProfit
                        val normalized = (abs(profit) / maxMagnitude).toFloat().coerceIn(0.05f, 1f)
                        val x = index * slotWidth + (slotWidth - barWidth) / 2f
                        if (profit >= 0) {
                            val h = maxPositiveH * normalized
                            drawRoundRect(
                                color = tradingColors.profit,
                                topLeft = Offset(x, midY - h),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        } else {
                            val h = maxNegativeH * normalized
                            drawRoundRect(
                                color = tradingColors.loss,
                                topLeft = Offset(x, midY),
                                size = Size(barWidth, h),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = ordered.first().date,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val latest = ordered.last()
                    Text(
                        text = "${latest.date}: ${formatCoin(latest.effectiveAbsProfit, stakeCurrency)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (latest.effectiveAbsProfit >= 0) tradingColors.profit else tradingColors.loss,
                    )
                }
            }
        }
    }
}

@Composable
fun OpenTradeCard(
    trade: OpenTradeDto,
    stakeCurrency: String,
    isActionPending: Boolean,
    compact: Boolean,
    onOpenDetail: (OpenTradeDto) -> Unit,
    onRequestForceExit: (OpenTradeDto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tradingColors = LocalTradingColors.current
    val pct = trade.effectiveProfitPct
    val isPositive = pct >= 0
    val pnlColor = if (isPositive) tradingColors.profit else tradingColors.loss
    val pnlContainer = if (isPositive) tradingColors.profitContainer else tradingColors.lossContainer
    val pnlOnContainer = if (isPositive) tradingColors.onProfitContainer else tradingColors.onLossContainer
    val pad = if (compact) 12.dp else 16.dp

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable { onOpenDetail(trade) }
            .testTag("open_trade_card_${trade.tradeId}"),
    ) {
        Column(modifier = Modifier.padding(pad)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isPositive) {
                            Icons.AutoMirrored.Filled.TrendingUp
                        } else {
                            Icons.AutoMirrored.Filled.TrendingDown
                        },
                        contentDescription = null,
                        tint = pnlColor,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = trade.pair,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(
                        label = if (trade.isShort) "SHORT" else "LONG",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if ((trade.leverage ?: 1.0) > 1.0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusBadge(
                            label = "${trade.leverage?.toInt()}x",
                            containerColor = tradingColors.warningContainer,
                            contentColor = tradingColors.onWarningContainer,
                        )
                    }
                }

                StatusBadge(
                    label = formatSignedPercent(pct),
                    containerColor = pnlContainer,
                    contentColor = pnlOnContainer,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Entry / Current",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${formatCoin(trade.openRate)} -> ${formatCoin(trade.currentRate ?: trade.openRate)}",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Stake / Unrealized",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${formatCoin(trade.stakeAmount)} / ${formatCoin(trade.effectiveProfitAbs, trade.stakeCurrency ?: stakeCurrency)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = pnlColor,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "#${trade.tradeId} • SL ${trade.stopLossPct?.let { formatSignedPercent(it) } ?: "-"} • ${trade.enterTag ?: "strategy"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = { onRequestForceExit(trade) },
                    enabled = !isActionPending,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = tradingColors.loss),
                    modifier = Modifier.testTag("force_exit_button_${trade.tradeId}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Force Exit")
                }
            }
        }
    }
}

@Composable
fun ConfirmForceExitDialog(
    trade: OpenTradeDto,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tradingColors = LocalTradingColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Force Exit ${trade.pair}?") },
        text = {
            Text(
                "This sends POST /api/v1/forceexit for trade #${trade.tradeId} " +
                    "(${formatSignedPercent(trade.effectiveProfitPct)}).",
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = tradingColors.loss),
                modifier = Modifier.testTag("confirm_force_exit_button"),
            ) {
                Text("Exit Position")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun ForceEnterDialog(
    stakeCurrency: String,
    shortAllowed: Boolean,
    onSubmit: (pair: String, side: String, stake: Double?, price: Double?, leverage: Double?) -> Unit,
    onDismiss: () -> Unit,
) {
    var pair by remember { mutableStateOf("BTC/$stakeCurrency") }
    var side by remember { mutableStateOf("long") }
    var stakeText by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var leverageText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Force Enter Trade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pair,
                    onValueChange = { pair = it },
                    label = { Text("Pair (e.g. BTC/USDT)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("force_enter_pair_input"),
                )
                if (shortAllowed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = side == "long",
                            onClick = { side = "long" },
                            label = { Text("LONG") },
                        )
                        FilterChip(
                            selected = side == "short",
                            onClick = { side = "short" },
                            label = { Text("SHORT") },
                        )
                    }
                }
                OutlinedTextField(
                    value = stakeText,
                    onValueChange = { stakeText = it },
                    label = { Text("Stake amount (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Limit price (blank = market)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (shortAllowed) {
                    OutlinedTextField(
                        value = leverageText,
                        onValueChange = { leverageText = it },
                        label = { Text("Leverage (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        pair,
                        side,
                        stakeText.toDoubleOrNull(),
                        priceText.toDoubleOrNull(),
                        leverageText.toDoubleOrNull(),
                    )
                },
                modifier = Modifier.testTag("confirm_force_enter_button"),
            ) {
                Text("Submit Order")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
