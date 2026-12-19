package com.example.data.repository

import com.example.data.model.BalanceResponse
import com.example.data.model.BlacklistResponse
import com.example.data.model.CandlePoint
import com.example.data.model.CreateLockRequest
import com.example.data.model.CurrencyBalanceDto
import com.example.data.model.DailyRecordDto
import com.example.data.model.DailyResponse
import com.example.data.model.ForceEnterRequest
import com.example.data.model.LockDto
import com.example.data.model.LocksResponse
import com.example.data.model.LogEntry
import com.example.data.model.OpenTradeDto
import com.example.data.model.PerformanceItemDto
import com.example.data.model.ProfitResponse
import com.example.data.model.ShowConfigResponse
import com.example.data.model.TradesResponse
import com.example.data.model.WhitelistResponse
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive offline sandbox repository powering Demo Mode so users can explore
 * every screen, chart, lock, blacklist, log filter, and trade action without a live server.
 */
class DemoFreqtradeRepository : FreqtradeRepository {

    private var botState = "running"
    private var nextTradeId = 109
    private var nextLockId = 4
    private var walletTotal = 11_482.40

    private val openTrades = mutableListOf(
        OpenTradeDto(
            tradeId = 106,
            pair = "BTC/USDT",
            baseCurrency = "BTC",
            quoteCurrency = "USDT",
            isOpen = true,
            exchange = "binance",
            amount = 0.0155,
            stakeAmount = 1500.0,
            stakeCurrency = "USDT",
            openRate = 96_420.0,
            currentRate = 98_140.0,
            profitPct = 1.78,
            profitAbs = 26.70,
            openDate = "2026-12-19 04:12:00",
            stopLossAbs = 93_527.40,
            stopLossPct = -3.0,
            leverage = 1.0,
            enterTag = "ema_pullback",
            strategy = "MomentumAlphaV3",
            timeframe = "5m",
            tradeDurationSeconds = 11_040,
        ),
        OpenTradeDto(
            tradeId = 107,
            pair = "ETH/USDT",
            baseCurrency = "ETH",
            quoteCurrency = "USDT",
            isOpen = true,
            exchange = "binance",
            amount = 0.36,
            stakeAmount = 1200.0,
            stakeCurrency = "USDT",
            openRate = 3_348.50,
            currentRate = 3_312.80,
            profitPct = -1.07,
            profitAbs = -12.84,
            openDate = "2026-12-19 05:38:00",
            stopLossAbs = 3_248.05,
            stopLossPct = -3.0,
            leverage = 2.0,
            enterTag = "rsi_oversold",
            strategy = "MeanRevertPro",
            timeframe = "15m",
            tradeDurationSeconds = 5_880,
        ),
        OpenTradeDto(
            tradeId = 108,
            pair = "SOL/USDT",
            baseCurrency = "SOL",
            quoteCurrency = "USDT",
            isOpen = true,
            exchange = "binance",
            amount = 4.6,
            stakeAmount = 1000.0,
            stakeCurrency = "USDT",
            openRate = 216.20,
            currentRate = 224.85,
            profitPct = 4.00,
            profitAbs = 40.00,
            openDate = "2026-12-19 02:20:00",
            stopLossAbs = 209.71,
            stopLossPct = -3.0,
            leverage = 1.0,
            isShort = false,
            enterTag = "breakout_vol",
            strategy = "MomentumAlphaV3",
            timeframe = "5m",
            tradeDurationSeconds = 17_700,
        ),
    )

    private val closedTrades = mutableListOf(
        OpenTradeDto(
            tradeId = 105,
            pair = "BTC/USDT",
            isOpen = false,
            amount = 0.016,
            stakeAmount = 1500.0,
            stakeCurrency = "USDT",
            openRate = 93_800.0,
            closeRate = 96_250.0,
            closeProfitPct = 2.61,
            closeProfitAbs = 39.15,
            openDate = "2026-12-18 11:05:00",
            closeDate = "2026-12-18 18:40:00",
            exitReason = "roi",
            enterTag = "ema_pullback",
            strategy = "MomentumAlphaV3",
            timeframe = "5m",
        ),
        OpenTradeDto(
            tradeId = 104,
            pair = "AVAX/USDT",
            isOpen = false,
            amount = 22.0,
            stakeAmount = 1000.0,
            stakeCurrency = "USDT",
            openRate = 45.45,
            closeRate = 44.08,
            closeProfitPct = -3.01,
            closeProfitAbs = -30.10,
            openDate = "2026-12-18 07:15:00",
            closeDate = "2026-12-18 10:02:00",
            exitReason = "stop_loss",
            enterTag = "rsi_oversold",
            strategy = "MeanRevertPro",
            timeframe = "15m",
        ),
        OpenTradeDto(
            tradeId = 103,
            pair = "SOL/USDT",
            isOpen = false,
            amount = 5.0,
            stakeAmount = 1050.0,
            stakeCurrency = "USDT",
            openRate = 208.10,
            closeRate = 219.80,
            closeProfitPct = 5.62,
            closeProfitAbs = 59.01,
            openDate = "2026-12-17 15:20:00",
            closeDate = "2026-12-18 02:11:00",
            exitReason = "trailing_stop_loss",
            enterTag = "breakout_vol",
            strategy = "MomentumAlphaV3",
            timeframe = "5m",
        ),
        OpenTradeDto(
            tradeId = 102,
            pair = "ETH/USDT",
            isOpen = false,
            amount = 0.35,
            stakeAmount = 1120.0,
            stakeCurrency = "USDT",
            openRate = 3_200.0,
            closeRate = 3_296.0,
            closeProfitPct = 3.00,
            closeProfitAbs = 33.60,
            openDate = "2026-12-16 09:00:00",
            closeDate = "2026-12-16 21:14:00",
            exitReason = "roi",
            enterTag = "macd_cross",
            strategy = "TrendRiderEMA",
            timeframe = "15m",
        ),
        OpenTradeDto(
            tradeId = 101,
            pair = "LINK/USDT",
            isOpen = false,
            amount = 42.0,
            stakeAmount = 980.0,
            stakeCurrency = "USDT",
            openRate = 23.33,
            closeRate = 22.86,
            closeProfitPct = -2.01,
            closeProfitAbs = -19.70,
            openDate = "2026-12-15 19:45:00",
            closeDate = "2026-12-16 04:08:00",
            exitReason = "exit_signal",
            enterTag = "bb_squeeze",
            strategy = "MeanRevertPro",
            timeframe = "15m",
        ),
        OpenTradeDto(
            tradeId = 100,
            pair = "BTC/USDT",
            isOpen = false,
            amount = 0.015,
            stakeAmount = 1380.0,
            stakeCurrency = "USDT",
            openRate = 91_200.0,
            closeRate = 94_020.0,
            closeProfitPct = 3.09,
            closeProfitAbs = 42.64,
            openDate = "2026-12-14 08:00:00",
            closeDate = "2026-12-15 12:30:00",
            exitReason = "roi",
            enterTag = "macd_cross",
            strategy = "TrendRiderEMA",
            timeframe = "5m",
        ),
    )

    private val blacklist = mutableListOf("DOGE/USDT", "PEPE/USDT")

    private val locks = mutableListOf(
        LockDto(
            id = 1,
            pair = "AVAX/USDT",
            side = "*",
            until = "2026-12-20 08:00:00",
            reason = "Cooldown after stop_loss",
        ),
    )

    private val logs = mutableListOf(
        LogEntry("2026-12-19 07:14:52", "freqtrade.worker", "INFO", "Bot heartbeat. PID=4821, version='2026.5', state='RUNNING'"),
        LogEntry("2026-12-19 07:12:18", "freqtrade.plugins.pairlistmanager", "INFO", "Whitelist with 8 pairs updated via VolumePairList"),
        LogEntry("2026-12-19 06:58:03", "freqtrade.freqtradebot", "WARNING", "ETH/USDT approaching local support near 3,300 USDT"),
        LogEntry("2026-12-19 06:30:44", "freqtrade.wallets", "INFO", "Wallets synced successfully (dry_run=true)"),
        LogEntry("2026-12-19 05:38:01", "freqtrade.freqtradebot", "INFO", "Long order filled for ETH/USDT @ 3348.50 (#107)"),
        LogEntry("2026-12-19 04:12:04", "freqtrade.freqtradebot", "INFO", "Long order filled for BTC/USDT @ 96420.00 (#106)"),
        LogEntry("2026-12-19 03:45:12", "freqtrade.exchange.exchange", "ERROR", "Transient websocket tick delay (auto-recovered in 1.2s)"),
    )

    private val dailyBase = listOf(
        DailyRecordDto("2026-12-19", absProfit = 53.86, relProfit = 0.0047, tradeCount = 3),
        DailyRecordDto("2026-12-18", absProfit = 68.06, relProfit = 0.0061, tradeCount = 3),
        DailyRecordDto("2026-12-17", absProfit = -14.20, relProfit = -0.0013, tradeCount = 2),
        DailyRecordDto("2026-12-16", absProfit = 13.90, relProfit = 0.0012, tradeCount = 2),
        DailyRecordDto("2026-12-15", absProfit = 42.64, relProfit = 0.0038, tradeCount = 1),
        DailyRecordDto("2026-12-14", absProfit = 84.10, relProfit = 0.0076, tradeCount = 4),
        DailyRecordDto("2026-12-13", absProfit = -28.45, relProfit = -0.0025, tradeCount = 2),
        DailyRecordDto("2026-12-12", absProfit = 51.30, relProfit = 0.0046, tradeCount = 3),
        DailyRecordDto("2026-12-11", absProfit = 39.80, relProfit = 0.0036, tradeCount = 2),
        DailyRecordDto("2026-12-10", absProfit = 19.25, relProfit = 0.0017, tradeCount = 1),
    )

    private fun appendLog(level: String, logger: String, message: String) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        logs.add(0, LogEntry(sdf.format(Date()), logger, level, message))
    }

    private fun buildSnapshot(): BotSnapshot {
        val closedProfitAbs = closedTrades.sumOf { it.effectiveProfitAbs }
        val openProfitAbs = openTrades.sumOf { it.effectiveProfitAbs }
        val totalProfitAbs = closedProfitAbs + openProfitAbs
        val startingCapital = (walletTotal - totalProfitAbs).coerceAtLeast(1000.0)
        val wins = closedTrades.count { it.effectiveProfitAbs >= 0 }
        val losses = closedTrades.count { it.effectiveProfitAbs < 0 }

        val perfMap = closedTrades.groupBy { it.pair }.map { (pair, list) ->
            val sumAbs = list.sumOf { it.effectiveProfitAbs }
            val avgPct = list.map { it.effectiveProfitPct }.average()
            PerformanceItemDto(
                pair = pair,
                profitPct = avgPct,
                profitAbs = sumAbs,
                count = list.size,
            )
        }.sortedByDescending { it.profitAbs ?: 0.0 }

        val bestPair = perfMap.maxByOrNull { it.profitAbs ?: 0.0 }?.pair ?: "SOL/USDT"

        return BotSnapshot(
            version = "2026.5-demo",
            config = ShowConfigResponse(
                maxOpenTrades = 5,
                stakeCurrency = "USDT",
                stakeAmount = "1200",
                tradableBalanceRatio = 0.99,
                dryRun = true,
                dryRunWallet = 10_000.0,
                state = botState,
                runmode = "dry_run",
                strategy = "MomentumAlphaV3",
                exchange = "binance",
                botName = "Quant Demo Desk",
                timeframe = "5m",
                tradingMode = "futures",
                forceEntryEnable = true,
                shortAllowed = true,
                stoploss = -0.03,
            ),
            openTrades = openTrades.toList(),
            profit = ProfitResponse(
                profitClosedCoin = closedProfitAbs,
                profitClosedPercent = (closedProfitAbs / startingCapital) * 100.0,
                profitAllCoin = totalProfitAbs,
                profitAllPercent = (totalProfitAbs / startingCapital) * 100.0,
                tradeCount = openTrades.size + closedTrades.size,
                closedTradeCount = closedTrades.size,
                avgDuration = "4:18:00",
                bestPair = bestPair,
                winningTrades = wins,
                losingTrades = losses,
                maxDrawdown = 0.024,
                maxDrawdownAbs = 248.30,
                tradingVolume = 48_920.0,
            ),
            balance = BalanceResponse(
                currencies = listOf(
                    CurrencyBalanceDto(currency = "USDT", free = 7_782.40, balance = walletTotal, used = 3_700.0, estStake = walletTotal),
                    CurrencyBalanceDto(currency = "BTC", free = 0.0, balance = 0.0155, used = 0.0155, estStake = 1_521.17),
                    CurrencyBalanceDto(currency = "ETH", free = 0.0, balance = 0.36, used = 0.36, estStake = 1_192.60),
                    CurrencyBalanceDto(currency = "SOL", free = 0.0, balance = 4.6, used = 4.6, estStake = 1_034.31),
                ),
                total = walletTotal,
                value = walletTotal,
                stake = "USDT",
                startingCapital = startingCapital,
            ),
            daily = DailyResponse(data = dailyBase, stakeCurrency = "USDT"),
            closedTrades = TradesResponse(
                trades = closedTrades.toList(),
                tradesCount = closedTrades.size,
                totalTrades = closedTrades.size,
            ),
            performance = perfMap,
            whitelist = WhitelistResponse(
                method = listOf("VolumePairList", "AgeFilter"),
                length = 8,
                whitelist = listOf("BTC/USDT", "ETH/USDT", "SOL/USDT", "AVAX/USDT", "LINK/USDT", "ARB/USDT", "SUI/USDT", "INJ/USDT"),
            ),
            blacklist = BlacklistResponse(blacklist = blacklist.toList()),
            locks = LocksResponse(lockCount = locks.size, locks = locks.toList()),
            strategies = listOf("MomentumAlphaV3", "MeanRevertPro", "TrendRiderEMA"),
            logs = logs.toList(),
        )
    }

    override suspend fun ping(serverUrl: String): Result<String> {
        delay(120)
        return Result.success("pong (demo)")
    }

    override suspend fun login(serverUrl: String, username: String, password: String): Result<Pair<String, String?>> {
        delay(150)
        return Result.success("demo_token" to null)
    }

    override suspend fun restoreSession(serverUrl: String, accessToken: String, refreshToken: String?): Result<BotSnapshot> {
        return Result.success(buildSnapshot())
    }

    override suspend fun fetchFullSnapshot(): Result<BotSnapshot> {
        // Nudge open trade rates gently so polling feels alive
        openTrades.replaceAll { trade ->
            val drift = (sin((System.currentTimeMillis() / 1500.0) + trade.tradeId) * 0.0012)
            val baseRate = trade.currentRate ?: trade.openRate
            val newRate = (baseRate * (1.0 + drift)).coerceAtLeast(trade.openRate * 0.85)
            val dir = if (trade.isShort) -1.0 else 1.0
            val pct = ((newRate - trade.openRate) / trade.openRate) * 100.0 * dir * (trade.leverage ?: 1.0)
            val abs = trade.stakeAmount * (pct / 100.0)
            trade.copy(currentRate = newRate, profitPct = pct, profitAbs = abs)
        }
        return Result.success(buildSnapshot())
    }

    override suspend fun fetchClosedTrades(limit: Int, offset: Int): Result<TradesResponse> {
        val slice = closedTrades.drop(offset).take(limit)
        return Result.success(TradesResponse(trades = slice, tradesCount = slice.size, totalTrades = closedTrades.size))
    }

    override suspend fun fetchPairCandles(pair: String, timeframe: String, limit: Int): Result<List<CandlePoint>> {
        delay(120)
        val trade = openTrades.firstOrNull { it.pair == pair } ?: closedTrades.firstOrNull { it.pair == pair }
        val anchor = trade?.openRate ?: 100.0
        val current = trade?.currentRate ?: trade?.closeRate ?: (anchor * 1.015)
        val seed = pair.hashCode().toDouble()
        val count = limit.coerceIn(24, 48)
        val points = mutableListOf<CandlePoint>()
        var prevClose = anchor * 0.985
        for (i in 0 until count) {
            val t = i.toDouble() / (count - 1).coerceAtLeast(1)
            val target = anchor + (current - anchor) * t
            val wave = sin(i * 0.55 + seed) * anchor * 0.006 + cos(i * 0.27) * anchor * 0.004
            val open = prevClose
            val close = if (i == count - 1) current else (target + wave)
            val spread = (anchor * 0.0045) * (0.6 + 0.5 * kotlin.math.abs(sin(i * 0.9 + seed)))
            val high = maxOf(open, close) + spread
            val low = (minOf(open, close) - spread * 0.85).coerceAtLeast(anchor * 0.5)
            points.add(
                CandlePoint(
                    timestamp = "T-${count - 1 - i}",
                    open = open,
                    high = high,
                    low = low,
                    close = close,
                    volume = 120.0 + kotlin.math.abs(sin(i + seed)) * 380.0,
                ),
            )
            prevClose = close
        }
        return Result.success(points)
    }

    override suspend fun startBot(): Result<String> {
        botState = "running"
        appendLog("INFO", "freqtrade.rpc", "Demo bot transitioned to RUNNING")
        return Result.success("Demo bot started")
    }

    override suspend fun stopBot(): Result<String> {
        botState = "stopped"
        appendLog("WARNING", "freqtrade.rpc", "Demo bot stopped via mobile console")
        return Result.success("Demo bot stopped")
    }

    override suspend fun stopBuy(): Result<String> {
        appendLog("WARNING", "freqtrade.rpc", "Stopped entering new positions (stopbuy)")
        return Result.success("Paused new entries (Demo)")
    }

    override suspend fun reloadConfig(): Result<String> {
        appendLog("INFO", "freqtrade.configuration", "Reloaded demo configuration & strategy")
        return Result.success("Config reloaded (Demo)")
    }

    override suspend fun forceEnter(request: ForceEnterRequest): Result<OpenTradeDto> {
        val basePrice = request.price ?: when {
            request.pair.startsWith("BTC") -> 98_140.0
            request.pair.startsWith("ETH") -> 3_312.80
            request.pair.startsWith("SOL") -> 224.85
            else -> 42.50
        }
        val stake = request.stakeamount ?: 1000.0
        val id = nextTradeId++
        val newTrade = OpenTradeDto(
            tradeId = id,
            pair = request.pair,
            isOpen = true,
            amount = stake / basePrice,
            stakeAmount = stake,
            stakeCurrency = "USDT",
            openRate = basePrice,
            currentRate = basePrice * (if (request.side == "short") 0.997 else 1.003),
            profitPct = 0.30,
            profitAbs = stake * 0.003,
            leverage = request.leverage ?: 1.0,
            isShort = request.side == "short",
            enterTag = request.entryTag ?: "force_enter",
            strategy = "MomentumAlphaV3",
            timeframe = "5m",
            openDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
        )
        openTrades.add(0, newTrade)
        appendLog("INFO", "freqtrade.rpc", "Force-entered ${request.side.uppercase()} ${request.pair} (#$id)")
        return Result.success(newTrade)
    }

    override suspend fun forceExit(tradeId: Int, orderType: String?): Result<String> {
        val idx = openTrades.indexOfFirst { it.tradeId == tradeId }
        if (idx < 0) return Result.failure(IllegalArgumentException("Trade #$tradeId not found."))
        val trade = openTrades.removeAt(idx)
        val closed = trade.copy(
            isOpen = false,
            closeRate = trade.currentRate ?: trade.openRate,
            closeProfitPct = trade.effectiveProfitPct,
            closeProfitAbs = trade.effectiveProfitAbs,
            closeDate = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
            exitReason = "force_exit",
        )
        closedTrades.add(0, closed)
        walletTotal += closed.effectiveProfitAbs
        appendLog("INFO", "freqtrade.rpc", "Force-exited ${trade.pair} (#$tradeId) P&L=${String.format(Locale.US, "%.2f", closed.effectiveProfitAbs)} USDT")
        return Result.success("Exited #${trade.tradeId} (${trade.pair})")
    }

    override suspend fun forceExitAll(): Result<String> {
        if (openTrades.isEmpty()) return Result.success("No open positions to exit.")
        val count = openTrades.size
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        openTrades.forEach { trade ->
            val closed = trade.copy(
                isOpen = false,
                closeRate = trade.currentRate ?: trade.openRate,
                closeProfitPct = trade.effectiveProfitPct,
                closeProfitAbs = trade.effectiveProfitAbs,
                closeDate = now,
                exitReason = "emergency_exit_all",
            )
            closedTrades.add(0, closed)
            walletTotal += closed.effectiveProfitAbs
        }
        openTrades.clear()
        appendLog("WARNING", "freqtrade.rpc", "Emergency Exit All closed $count open position(s)")
        return Result.success("Exited all $count positions (Demo)")
    }

    override suspend fun addToBlacklist(pairs: List<String>): Result<BlacklistResponse> {
        pairs.forEach { p -> if (p !in blacklist) blacklist.add(p) }
        appendLog("INFO", "freqtrade.pairlist", "Blacklisted ${pairs.joinToString()}")
        return Result.success(BlacklistResponse(blacklist = blacklist.toList()))
    }

    override suspend fun removeFromBlacklist(pairs: List<String>): Result<BlacklistResponse> {
        blacklist.removeAll(pairs.toSet())
        appendLog("INFO", "freqtrade.pairlist", "Removed ${pairs.joinToString()} from blacklist")
        return Result.success(BlacklistResponse(blacklist = blacklist.toList()))
    }

    override suspend fun addLock(request: CreateLockRequest): Result<LocksResponse> {
        val lock = LockDto(
            id = nextLockId++,
            pair = request.pair,
            side = request.side,
            until = request.until,
            reason = request.reason,
        )
        locks.add(0, lock)
        appendLog("INFO", "freqtrade.pairlocks", "Locked ${request.pair} (${request.side}) until ${request.until}")
        return Result.success(LocksResponse(lockCount = locks.size, locks = locks.toList()))
    }

    override suspend fun deleteLock(lockId: Int): Result<LocksResponse> {
        locks.removeAll { it.id == lockId }
        appendLog("INFO", "freqtrade.pairlocks", "Deleted lock #$lockId")
        return Result.success(LocksResponse(lockCount = locks.size, locks = locks.toList()))
    }

    override fun clearSession() {
        // Keep demo state intact for quick re-entry
    }
}
