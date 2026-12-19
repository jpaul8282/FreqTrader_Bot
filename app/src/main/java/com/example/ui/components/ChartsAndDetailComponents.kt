package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.CandlePoint
import com.example.data.model.DailyRecordDto
import com.example.ui.theme.LocalTradingColors
import kotlin.math.abs
import kotlin.math.max

/**
 * Combined chart card allowing traders to toggle smoothly between the Cumulative Equity Curve
 * and the Daily P&L Bar Chart without bloating the Desk vertically.
 */
@Composable
fun PerformanceChartCard(
    dailyRecords: List<DailyRecordDto>,
    stakeCurrency: String,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 = Equity Curve, 1 = Daily P&L
    val tradingColors = LocalTradingColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val padding = if (compact) 12.dp else 16.dp
    val chartHeight = if (compact) 126.dp else 150.dp

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (mode == 0) "Equity Curve (${dailyRecords.size}d)" else "Daily P&L (${dailyRecords.size}d)",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stakeCurrency,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth(),
            ) {
                SegmentedButton(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("chart_mode_equity"),
                ) {
                    Text("Equity Curve")
                }
                SegmentedButton(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("chart_mode_daily"),
                ) {
                    Text("Daily P&L")
                }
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
                if (mode == 0) {
                    var running = 0.0
                    val cumulative = ordered.map { record ->
                        running += record.effectiveAbsProfit
                        running
                    }
                    val minVal = minOf(0.0, cumulative.minOrNull() ?: 0.0)
                    val maxVal = maxOf(0.0, cumulative.maxOrNull() ?: 1.0)
                    val span = (maxVal - minVal).coerceAtLeast(0.0001)
                    val isNetPositive = cumulative.last() >= 0.0
                    val lineColor = if (isNetPositive) tradingColors.profit else tradingColors.loss

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(chartHeight)
                            .testTag("equity_curve_canvas"),
                    ) {
                        val padV = 12f
                        val usableH = size.height - padV * 2
                        val zeroY = padV + usableH * ((maxVal - 0.0) / span).toFloat()

                        // Baseline zero line
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, zeroY),
                            end = Offset(size.width, zeroY),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                        )

                        val stepX = if (cumulative.size > 1) size.width / (cumulative.size - 1) else size.width
                        val linePath = Path()
                        val areaPath = Path()

                        cumulative.forEachIndexed { i, value ->
                            val x = i * stepX
                            val y = padV + usableH * ((maxVal - value) / span).toFloat()
                            if (i == 0) {
                                linePath.moveTo(x, y)
                                areaPath.moveTo(x, zeroY)
                                areaPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                areaPath.lineTo(x, y)
                            }
                        }

                        val lastX = if (cumulative.size > 1) (cumulative.size - 1) * stepX else size.width
                        areaPath.lineTo(lastX, zeroY)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.28f),
                                    lineColor.copy(alpha = 0.02f),
                                ),
                            ),
                        )
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )

                        val lastY = padV + usableH * ((maxVal - cumulative.last()) / span).toFloat()
                        drawCircle(color = lineColor, radius = 7f, center = Offset(lastX, lastY))
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = ordered.first().date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Cumulative: ${formatCoin(cumulative.last(), stakeCurrency)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = lineColor,
                        )
                    }
                } else {
                    val maxMagnitude = max(
                        ordered.maxOfOrNull { abs(it.effectiveAbsProfit) } ?: 1.0,
                        0.0001,
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(chartHeight),
                    ) {
                        val midY = size.height * 0.55f
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 2f,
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

                    Spacer(modifier = Modifier.height(6.dp))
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
}

/**
 * Native Canvas OHLC candlestick chart with dashed horizontal Entry and Stop-Loss price markers.
 */
@Composable
fun CandlestickChart(
    candles: List<CandlePoint>,
    entryPrice: Double?,
    stopLossPrice: Double?,
    modifier: Modifier = Modifier,
) {
    val tradingColors = LocalTradingColors.current
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val entryColor = MaterialTheme.colorScheme.primary

    if (candles.isEmpty()) {
        return
    }

    val rawMin = candles.minOf { it.low }
    val rawMax = candles.maxOf { it.high }
    val minPrice = listOfNotNull(rawMin, entryPrice, stopLossPrice).minOrNull() ?: rawMin
    val maxPrice = listOfNotNull(rawMax, entryPrice, stopLossPrice).maxOrNull() ?: rawMax
    val span = (maxPrice - minPrice).coerceAtLeast(maxPrice * 0.002).coerceAtLeast(0.0001)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "High ${formatCoin(maxPrice)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (entryPrice != null) {
                Text(
                    text = "Entry ${formatCoin(entryPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = entryColor,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .testTag("candlestick_chart_canvas"),
        ) {
            val padV = 10f
            val usableH = size.height - padV * 2

            fun priceToY(price: Double): Float {
                return padV + usableH * ((maxPrice - price) / span).toFloat()
            }

            // Horizontal reference grid lines
            for (step in 0..3) {
                val y = padV + usableH * (step / 3f)
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
            }

            val slotW = size.width / candles.size.coerceAtLeast(1)
            val bodyW = (slotW * 0.62f).coerceIn(3f, 18f)

            candles.forEachIndexed { idx, c ->
                val centerX = idx * slotW + slotW / 2f
                val isBull = c.close >= c.open
                val color = if (isBull) tradingColors.profit else tradingColors.loss
                val highY = priceToY(c.high)
                val lowY = priceToY(c.low)
                val openY = priceToY(c.open)
                val closeY = priceToY(c.close)

                // Wick
                drawLine(
                    color = color,
                    start = Offset(centerX, highY),
                    end = Offset(centerX, lowY),
                    strokeWidth = 2f,
                )
                // Body
                val topY = minOf(openY, closeY)
                val height = abs(closeY - openY).coerceAtLeast(2.5f)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(centerX - bodyW / 2f, topY),
                    size = Size(bodyW, height),
                    cornerRadius = CornerRadius(2f, 2f),
                )
            }

            if (entryPrice != null) {
                val ey = priceToY(entryPrice)
                drawLine(
                    color = entryColor,
                    start = Offset(0f, ey),
                    end = Offset(size.width, ey),
                    strokeWidth = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
                )
            }

            if (stopLossPrice != null) {
                val sy = priceToY(stopLossPrice)
                drawLine(
                    color = tradingColors.loss.copy(alpha = 0.85f),
                    start = Offset(0f, sy),
                    end = Offset(size.width, sy),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Low ${formatCoin(minPrice)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (stopLossPrice != null) {
                Text(
                    text = "Stop Loss ${formatCoin(stopLossPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tradingColors.loss,
                )
            }
        }
    }
}

@Composable
fun ConfirmForceExitAllDialog(
    openTradeCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tradingColors = LocalTradingColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Emergency Exit All?") },
        text = {
            Text(
                "This sends POST /api/v1/forceexit with tradeid=\"all\" to immediately close all $openTradeCount open position(s).",
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = tradingColors.loss),
                modifier = Modifier.testTag("confirm_exit_all_button"),
            ) {
                Text("Exit All ($openTradeCount)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
