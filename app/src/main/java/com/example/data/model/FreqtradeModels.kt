package com.example.data.model

import com.squareup.moshi.FromJson
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonReader
import com.squareup.moshi.ToJson

class WhitelistResponseAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): WhitelistResponse {
        var method = emptyList<String>()
        var length = 0
        var whitelist = emptyList<String>()
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "method" -> method = readStringOrList(reader)
                "length" -> length = if (reader.peek() == JsonReader.Token.NUMBER) reader.nextInt() else { reader.skipValue(); 0 }
                "whitelist" -> whitelist = readStringOrList(reader)
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return WhitelistResponse(method = method, length = length, whitelist = whitelist)
    }

    @ToJson
    fun toJson(value: WhitelistResponse): Map<String, Any> = mapOf(
        "method" to value.method,
        "length" to value.length,
        "whitelist" to value.whitelist,
    )

    private fun readStringOrList(reader: JsonReader): List<String> {
        return when (reader.peek()) {
            JsonReader.Token.BEGIN_ARRAY -> {
                val list = mutableListOf<String>()
                reader.beginArray()
                while (reader.hasNext()) {
                    if (reader.peek() == JsonReader.Token.STRING) {
                        list.add(reader.nextString())
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endArray()
                list
            }
            JsonReader.Token.STRING -> listOf(reader.nextString())
            JsonReader.Token.NULL -> {
                reader.nextNull<Any?>()
                emptyList()
            }
            else -> {
                reader.skipValue()
                emptyList()
            }
        }
    }
}

@JsonClass(generateAdapter = true)
data class TokenResponse(
    @Json(name = "access_token") val accessToken: String = "",
    @Json(name = "refresh_token") val refreshToken: String? = null,
)

@JsonClass(generateAdapter = true)
data class PingResponse(
    @Json(name = "status") val status: String = "",
)

@JsonClass(generateAdapter = true)
data class VersionResponse(
    @Json(name = "version") val version: String = "",
)

@JsonClass(generateAdapter = true)
data class StatusMessageResponse(
    @Json(name = "status") val status: String = "",
)

@JsonClass(generateAdapter = true)
data class ShowConfigResponse(
    @Json(name = "max_open_trades") val maxOpenTrades: Int = 0,
    @Json(name = "stake_currency") val stakeCurrency: String = "USDT",
    @Json(name = "stake_amount") val stakeAmount: String? = null,
    @Json(name = "tradable_balance_ratio") val tradableBalanceRatio: Double? = null,
    @Json(name = "dry_run") val dryRun: Boolean = true,
    @Json(name = "dry_run_wallet") val dryRunWallet: Double? = null,
    @Json(name = "state") val state: String = "stopped",
    @Json(name = "runmode") val runmode: String = "dry_run",
    @Json(name = "strategy") val strategy: String? = null,
    @Json(name = "exchange") val exchange: String? = null,
    @Json(name = "bot_name") val botName: String? = null,
    @Json(name = "timeframe") val timeframe: String? = null,
    @Json(name = "trading_mode") val tradingMode: String? = null,
    @Json(name = "force_entry_enable") val forceEntryEnable: Boolean = false,
    @Json(name = "api_version") val apiVersion: Double? = null,
    @Json(name = "short_allowed") val shortAllowed: Boolean = false,
    @Json(name = "stoploss") val stoploss: Double? = null,
)

@JsonClass(generateAdapter = true)
data class OpenTradeDto(
    @Json(name = "trade_id") val tradeId: Int = 0,
    @Json(name = "pair") val pair: String = "",
    @Json(name = "base_currency") val baseCurrency: String? = null,
    @Json(name = "quote_currency") val quoteCurrency: String? = null,
    @Json(name = "is_open") val isOpen: Boolean = true,
    @Json(name = "exchange") val exchange: String? = null,
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "stake_amount") val stakeAmount: Double = 0.0,
    @Json(name = "stake_currency") val stakeCurrency: String? = null,
    @Json(name = "open_rate") val openRate: Double = 0.0,
    @Json(name = "current_rate") val currentRate: Double? = null,
    @Json(name = "profit_ratio") val profitRatio: Double? = null,
    @Json(name = "profit_pct") val profitPct: Double? = null,
    @Json(name = "profit_abs") val profitAbs: Double? = null,
    @Json(name = "open_date") val openDate: String? = null,
    @Json(name = "close_rate") val closeRate: Double? = null,
    @Json(name = "close_date") val closeDate: String? = null,
    @Json(name = "close_profit") val closeProfit: Double? = null,
    @Json(name = "close_profit_pct") val closeProfitPct: Double? = null,
    @Json(name = "close_profit_abs") val closeProfitAbs: Double? = null,
    @Json(name = "stop_loss_abs") val stopLossAbs: Double? = null,
    @Json(name = "stop_loss_pct") val stopLossPct: Double? = null,
    @Json(name = "leverage") val leverage: Double? = null,
    @Json(name = "is_short") val isShort: Boolean = false,
    @Json(name = "enter_tag") val enterTag: String? = null,
    @Json(name = "exit_reason") val exitReason: String? = null,
    @Json(name = "trade_duration_s") val tradeDurationSeconds: Long? = null,
    @Json(name = "strategy") val strategy: String? = null,
    @Json(name = "timeframe") val timeframe: String? = null,
) {
    val effectiveProfitPct: Double
        get() = profitPct
            ?: closeProfitPct
            ?: ((profitRatio ?: closeProfit ?: 0.0) * 100.0)

    val effectiveProfitAbs: Double
        get() = profitAbs ?: closeProfitAbs ?: 0.0
}

@JsonClass(generateAdapter = true)
data class TradesResponse(
    @Json(name = "trades") val trades: List<OpenTradeDto> = emptyList(),
    @Json(name = "trades_count") val tradesCount: Int = 0,
    @Json(name = "total_trades") val totalTrades: Int = 0,
    @Json(name = "offset") val offset: Int = 0,
)

@JsonClass(generateAdapter = true)
data class ProfitResponse(
    @Json(name = "profit_closed_coin") val profitClosedCoin: Double = 0.0,
    @Json(name = "profit_closed_percent") val profitClosedPercent: Double = 0.0,
    @Json(name = "profit_closed_fiat") val profitClosedFiat: Double = 0.0,
    @Json(name = "profit_all_coin") val profitAllCoin: Double = 0.0,
    @Json(name = "profit_all_percent") val profitAllPercent: Double = 0.0,
    @Json(name = "profit_all_fiat") val profitAllFiat: Double = 0.0,
    @Json(name = "trade_count") val tradeCount: Int = 0,
    @Json(name = "closed_trade_count") val closedTradeCount: Int = 0,
    @Json(name = "first_trade_date") val firstTradeDate: String? = null,
    @Json(name = "latest_trade_date") val latestTradeDate: String? = null,
    @Json(name = "avg_duration") val avgDuration: String? = null,
    @Json(name = "best_pair") val bestPair: String? = null,
    @Json(name = "best_rate") val bestRate: Double? = null,
    @Json(name = "winning_trades") val winningTrades: Int = 0,
    @Json(name = "losing_trades") val losingTrades: Int = 0,
    @Json(name = "profit_factor") val profitFactor: Double? = null,
    @Json(name = "max_drawdown") val maxDrawdown: Double? = null,
    @Json(name = "max_drawdown_abs") val maxDrawdownAbs: Double? = null,
    @Json(name = "bot_start_date") val botStartDate: String? = null,
    @Json(name = "trading_volume") val tradingVolume: Double? = null,
)

@JsonClass(generateAdapter = true)
data class CurrencyBalanceDto(
    @Json(name = "currency") val currency: String = "",
    @Json(name = "free") val free: Double = 0.0,
    @Json(name = "balance") val balance: Double = 0.0,
    @Json(name = "used") val used: Double = 0.0,
    @Json(name = "bot_owned") val botOwned: Double? = null,
    @Json(name = "est_stake") val estStake: Double = 0.0,
    @Json(name = "est_stake_bot") val estStakeBot: Double? = null,
    @Json(name = "stake") val stake: String? = null,
    @Json(name = "side") val side: String? = null,
    @Json(name = "leverage") val leverage: Double? = null,
    @Json(name = "is_position") val isPosition: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BalanceResponse(
    @Json(name = "currencies") val currencies: List<CurrencyBalanceDto> = emptyList(),
    @Json(name = "total") val total: Double = 0.0,
    @Json(name = "total_bot") val totalBot: Double? = null,
    @Json(name = "symbol") val symbol: String? = null,
    @Json(name = "value") val value: Double = 0.0,
    @Json(name = "value_bot") val valueBot: Double? = null,
    @Json(name = "stake") val stake: String = "USDT",
    @Json(name = "starting_capital") val startingCapital: Double? = null,
    @Json(name = "starting_capital_pct") val startingCapitalPct: Double? = null,
    @Json(name = "fiat_display_currency") val fiatDisplayCurrency: String? = null,
)

@JsonClass(generateAdapter = true)
data class DailyRecordDto(
    @Json(name = "date") val date: String = "",
    @Json(name = "abs_profit") val absProfit: Double? = null,
    @Json(name = "profit") val profitFallback: Double? = null,
    @Json(name = "rel_profit") val relProfit: Double? = null,
    @Json(name = "profit_percent") val profitPercentFallback: Double? = null,
    @Json(name = "starting_balance") val startingBalance: Double? = null,
    @Json(name = "fiat_value") val fiatValue: Double? = null,
    @Json(name = "trade_count") val tradeCount: Int = 0,
) {
    val effectiveAbsProfit: Double
        get() = absProfit ?: profitFallback ?: 0.0

    val effectiveRelProfitPct: Double
        get() = relProfit?.let { it * 100.0 } ?: profitPercentFallback ?: 0.0
}

@JsonClass(generateAdapter = true)
data class DailyResponse(
    @Json(name = "data") val data: List<DailyRecordDto> = emptyList(),
    @Json(name = "stake_currency") val stakeCurrency: String = "USDT",
    @Json(name = "fiat_display_currency") val fiatDisplayCurrency: String? = null,
)

@JsonClass(generateAdapter = true)
data class PerformanceItemDto(
    @Json(name = "pair") val pair: String = "",
    @Json(name = "profit") val profit: Double? = null,
    @Json(name = "profit_pct") val profitPct: Double? = null,
    @Json(name = "profit_ratio") val profitRatio: Double? = null,
    @Json(name = "profit_abs") val profitAbs: Double? = null,
    @Json(name = "count") val count: Int = 0,
) {
    val effectiveProfitPct: Double
        get() = profitPct ?: profit ?: (profitRatio?.times(100.0)) ?: 0.0
}

@JsonClass(generateAdapter = true)
data class StrategiesResponse(
    @Json(name = "strategies") val strategies: List<String> = emptyList(),
)

data class WhitelistResponse(
    val method: List<String> = emptyList(),
    val length: Int = 0,
    val whitelist: List<String> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class BlacklistRequest(
    @Json(name = "blacklist") val blacklist: List<String>,
)

@JsonClass(generateAdapter = true)
data class BlacklistResponse(
    @Json(name = "blacklist") val blacklist: List<String> = emptyList(),
    @Json(name = "blacklist_expanded") val blacklistExpanded: List<String> = emptyList(),
    @Json(name = "method") val method: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class LockDto(
    @Json(name = "id") val id: Int = 0,
    @Json(name = "active") val active: Boolean = true,
    @Json(name = "lock_time") val lockTime: String? = null,
    @Json(name = "lock_end_time") val lockEndTime: String? = null,
    @Json(name = "until") val until: String? = null,
    @Json(name = "pair") val pair: String = "",
    @Json(name = "side") val side: String? = null,
    @Json(name = "reason") val reason: String? = null,
) {
    val effectiveUntil: String
        get() = lockEndTime ?: until ?: ""
}

@JsonClass(generateAdapter = true)
data class LocksResponse(
    @Json(name = "lock_count") val lockCount: Int = 0,
    @Json(name = "locks") val locks: List<LockDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class CreateLockRequest(
    @Json(name = "pair") val pair: String,
    @Json(name = "until") val until: String,
    @Json(name = "side") val side: String = "*",
    @Json(name = "reason") val reason: String = "Manual mobile lock",
)

@JsonClass(generateAdapter = true)
data class ForceEnterRequest(
    @Json(name = "pair") val pair: String,
    @Json(name = "side") val side: String = "long",
    @Json(name = "price") val price: Double? = null,
    @Json(name = "ordertype") val ordertype: String? = null,
    @Json(name = "stakeamount") val stakeamount: Double? = null,
    @Json(name = "leverage") val leverage: Double? = null,
    @Json(name = "entry_tag") val entryTag: String? = "freqtrade_android",
)

@JsonClass(generateAdapter = true)
data class ForceExitRequest(
    @Json(name = "tradeid") val tradeId: String,
    @Json(name = "ordertype") val ordertype: String? = null,
    @Json(name = "amount") val amount: Double? = null,
)

@JsonClass(generateAdapter = true)
data class LogsResponse(
    @Json(name = "log_count") val logCount: Int = 0,
    @Json(name = "logs") val logs: List<List<String>> = emptyList(),
)

data class LogEntry(
    val timestamp: String,
    val logger: String,
    val level: String,
    val message: String,
) {
    companion object {
        fun fromRaw(raw: List<String>): LogEntry {
            return LogEntry(
                timestamp = raw.getOrNull(0).orEmpty(),
                logger = raw.getOrNull(1).orEmpty(),
                level = raw.getOrNull(2).orEmpty().uppercase(),
                message = raw.getOrNull(3) ?: raw.lastOrNull().orEmpty(),
            )
        }
    }
}

data class CandlePoint(
    val timestamp: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double = 0.0,
)

data class PairCandlesResponse(
    val pair: String = "",
    val timeframe: String = "5m",
    val candles: List<CandlePoint> = emptyList(),
)

/**
 * Parses Freqtrade's `/api/v1/pair_candles` payload which emits `columns` + positional `data` arrays.
 */
class PairCandlesResponseAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): PairCandlesResponse {
        var pair = ""
        var timeframe = "5m"
        var columns = emptyList<String>()
        val rawRows = mutableListOf<List<String>>()

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "pair" -> pair = if (reader.peek() == JsonReader.Token.STRING) reader.nextString() else { reader.skipValue(); "" }
                "timeframe" -> timeframe = if (reader.peek() == JsonReader.Token.STRING) reader.nextString() else { reader.skipValue(); "5m" }
                "columns" -> {
                    val cols = mutableListOf<String>()
                    if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            cols.add(if (reader.peek() == JsonReader.Token.STRING) reader.nextString() else { reader.skipValue(); "" })
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                    columns = cols
                }
                "data" -> {
                    if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            if (reader.peek() == JsonReader.Token.BEGIN_ARRAY) {
                                val row = mutableListOf<String>()
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    when (reader.peek()) {
                                        JsonReader.Token.STRING -> row.add(reader.nextString())
                                        JsonReader.Token.NUMBER -> row.add(reader.nextString())
                                        JsonReader.Token.BOOLEAN -> row.add(reader.nextBoolean().toString())
                                        JsonReader.Token.NULL -> {
                                            reader.nextNull<Any?>()
                                            row.add("")
                                        }
                                        else -> {
                                            reader.skipValue()
                                            row.add("")
                                        }
                                    }
                                }
                                reader.endArray()
                                rawRows.add(row)
                            } else {
                                reader.skipValue()
                            }
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val dateIdx = columns.indexOfFirst { it.equals("date", ignoreCase = true) }.takeIf { it >= 0 } ?: 0
        val openIdx = columns.indexOfFirst { it.equals("open", ignoreCase = true) }.takeIf { it >= 0 } ?: 1
        val highIdx = columns.indexOfFirst { it.equals("high", ignoreCase = true) }.takeIf { it >= 0 } ?: 2
        val lowIdx = columns.indexOfFirst { it.equals("low", ignoreCase = true) }.takeIf { it >= 0 } ?: 3
        val closeIdx = columns.indexOfFirst { it.equals("close", ignoreCase = true) }.takeIf { it >= 0 } ?: 4
        val volIdx = columns.indexOfFirst { it.equals("volume", ignoreCase = true) }

        val candles = rawRows.mapNotNull { row ->
            val o = row.getOrNull(openIdx)?.toDoubleOrNull() ?: return@mapNotNull null
            val h = row.getOrNull(highIdx)?.toDoubleOrNull() ?: o
            val l = row.getOrNull(lowIdx)?.toDoubleOrNull() ?: o
            val c = row.getOrNull(closeIdx)?.toDoubleOrNull() ?: o
            val v = if (volIdx >= 0) row.getOrNull(volIdx)?.toDoubleOrNull() ?: 0.0 else 0.0
            CandlePoint(
                timestamp = row.getOrNull(dateIdx).orEmpty(),
                open = o,
                high = h,
                low = l,
                close = c,
                volume = v,
            )
        }

        return PairCandlesResponse(pair = pair, timeframe = timeframe, candles = candles)
    }

    @ToJson
    fun toJson(value: PairCandlesResponse): Map<String, Any> = mapOf(
        "pair" to value.pair,
        "timeframe" to value.timeframe,
    )
}

data class StrategyPerformanceSummary(
    val strategyName: String,
    val tradeCount: Int,
    val wins: Int,
    val losses: Int,
    val totalProfitAbs: Double,
    val avgProfitPct: Double,
) {
    val winRatePct: Double
        get() = if (tradeCount > 0) (wins * 100.0 / tradeCount) else 0.0
}

enum class ThemeMode(val key: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: DARK
    }
}

@JsonClass(generateAdapter = true)
data class BotProfile(
    val id: String,
    val name: String,
    val serverUrl: String,
    val username: String,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val isDemo: Boolean = false,
)
