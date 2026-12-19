package com.example.data.repository

import com.example.data.model.BalanceResponse
import com.example.data.model.BlacklistRequest
import com.example.data.model.BlacklistResponse
import com.example.data.model.CandlePoint
import com.example.data.model.CreateLockRequest
import com.example.data.model.DailyResponse
import com.example.data.model.ForceEnterRequest
import com.example.data.model.ForceExitRequest
import com.example.data.model.LocksResponse
import com.example.data.model.LogEntry
import com.example.data.model.OpenTradeDto
import com.example.data.model.PerformanceItemDto
import com.example.data.model.ProfitResponse
import com.example.data.model.ShowConfigResponse
import com.example.data.model.TradesResponse
import com.example.data.model.WhitelistResponse
import com.example.data.network.FreqtradeApiService
import com.example.data.network.FreqtradeClientFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference

data class BotSnapshot(
    val version: String,
    val config: ShowConfigResponse,
    val openTrades: List<OpenTradeDto>,
    val profit: ProfitResponse,
    val balance: BalanceResponse,
    val daily: DailyResponse,
    val closedTrades: TradesResponse,
    val performance: List<PerformanceItemDto>,
    val whitelist: WhitelistResponse,
    val blacklist: BlacklistResponse,
    val locks: LocksResponse,
    val strategies: List<String>,
    val logs: List<LogEntry>,
)

interface FreqtradeRepository {
    suspend fun ping(serverUrl: String): Result<String>
    suspend fun login(serverUrl: String, username: String, password: String): Result<Pair<String, String?>>
    suspend fun restoreSession(serverUrl: String, accessToken: String, refreshToken: String?): Result<BotSnapshot>
    suspend fun fetchFullSnapshot(): Result<BotSnapshot>
    suspend fun fetchClosedTrades(limit: Int = 50, offset: Int = 0): Result<TradesResponse>
    suspend fun fetchPairCandles(pair: String, timeframe: String, limit: Int = 48): Result<List<CandlePoint>>
    suspend fun startBot(): Result<String>
    suspend fun stopBot(): Result<String>
    suspend fun stopBuy(): Result<String>
    suspend fun reloadConfig(): Result<String>
    suspend fun forceEnter(request: ForceEnterRequest): Result<OpenTradeDto>
    suspend fun forceExit(tradeId: Int, orderType: String? = null): Result<String>
    suspend fun forceExitAll(): Result<String>
    suspend fun addToBlacklist(pairs: List<String>): Result<BlacklistResponse>
    suspend fun removeFromBlacklist(pairs: List<String>): Result<BlacklistResponse>
    suspend fun addLock(request: CreateLockRequest): Result<LocksResponse>
    suspend fun deleteLock(lockId: Int): Result<LocksResponse>
    fun setMaxRetries(retries: Int) {}
    fun clearSession()
}

class NetworkFreqtradeRepository(
    private val serviceFactory: (String, AtomicReference<String?>) -> FreqtradeApiService = { url, ref ->
        FreqtradeClientFactory.createService(url, ref)
    },
) : FreqtradeRepository {

    private val accessTokenRef = AtomicReference<String?>(null)
    private var refreshToken: String? = null
    private var activeServerUrl: String? = null
    private var apiService: FreqtradeApiService? = null
    private var maxRetries: Int = 2

    override fun setMaxRetries(retries: Int) {
        maxRetries = retries.coerceIn(0, 3)
    }

    private fun requireService(): FreqtradeApiService {
        return apiService ?: error("Not connected to a Freqtrade server.")
    }

    override suspend fun ping(serverUrl: String): Result<String> = runCatchingApi {
        val normalized = FreqtradeClientFactory.normalizeBaseUrl(serverUrl)
        val service = serviceFactory(normalized, AtomicReference(null))
        val response = service.ping()
        response.status
    }

    override suspend fun login(
        serverUrl: String,
        username: String,
        password: String,
    ): Result<Pair<String, String?>> = runCatchingApi {
        val normalized = FreqtradeClientFactory.normalizeBaseUrl(serverUrl)
        val service = serviceFactory(normalized, accessTokenRef)
        val basicHeader = FreqtradeClientFactory.buildBasicAuthHeader(username.trim(), password)
        val tokens = service.login(basicHeader)
        require(tokens.accessToken.isNotBlank()) { "Freqtrade returned an empty access token." }
        accessTokenRef.set(tokens.accessToken)
        refreshToken = tokens.refreshToken
        activeServerUrl = normalized
        apiService = service
        tokens.accessToken to tokens.refreshToken
    }

    override suspend fun restoreSession(
        serverUrl: String,
        accessToken: String,
        refreshToken: String?,
    ): Result<BotSnapshot> {
        val normalized = runCatching { FreqtradeClientFactory.normalizeBaseUrl(serverUrl) }
            .getOrElse { return Result.failure(it) }
        accessTokenRef.set(accessToken)
        this.refreshToken = refreshToken
        activeServerUrl = normalized
        apiService = serviceFactory(normalized, accessTokenRef)
        return fetchFullSnapshot()
    }

    override suspend fun fetchFullSnapshot(): Result<BotSnapshot> = withTokenRefresh { service ->
        coroutineScope {
            val versionDeferred = async { runCatching { service.getVersion().version }.getOrDefault("unknown") }
            val configDeferred = async { service.getShowConfig() }
            val statusDeferred = async { service.getStatus() }
            val profitDeferred = async { service.getProfit() }
            val balanceDeferred = async { service.getBalance() }
            val dailyDeferred = async { runCatching { service.getDaily(14) }.getOrDefault(DailyResponse()) }
            val tradesDeferred = async { runCatching { service.getTrades(50, 0) }.getOrDefault(TradesResponse()) }
            val perfDeferred = async { runCatching { service.getPerformance() }.getOrDefault(emptyList()) }
            val whitelistDeferred = async { runCatching { service.getWhitelist() }.getOrDefault(WhitelistResponse()) }
            val blacklistDeferred = async { runCatching { service.getBlacklist() }.getOrDefault(BlacklistResponse()) }
            val locksDeferred = async { runCatching { service.getLocks() }.getOrDefault(LocksResponse()) }
            val strategiesDeferred = async {
                runCatching { service.getStrategies().strategies }.getOrDefault(emptyList())
            }
            val logsDeferred = async {
                runCatching {
                    service.getLogs(120).logs.map { LogEntry.fromRaw(it) }.reversed()
                }.getOrDefault(emptyList())
            }

            BotSnapshot(
                version = versionDeferred.await(),
                config = configDeferred.await(),
                openTrades = statusDeferred.await(),
                profit = profitDeferred.await(),
                balance = balanceDeferred.await(),
                daily = dailyDeferred.await(),
                closedTrades = tradesDeferred.await(),
                performance = perfDeferred.await(),
                whitelist = whitelistDeferred.await(),
                blacklist = blacklistDeferred.await(),
                locks = locksDeferred.await(),
                strategies = strategiesDeferred.await(),
                logs = logsDeferred.await(),
            )
        }
    }

    override suspend fun fetchClosedTrades(limit: Int, offset: Int): Result<TradesResponse> =
        withTokenRefresh { it.getTrades(limit = limit, offset = offset) }

    override suspend fun fetchPairCandles(
        pair: String,
        timeframe: String,
        limit: Int,
    ): Result<List<CandlePoint>> = withTokenRefresh { service ->
        service.getPairCandles(pair = pair, timeframe = timeframe, limit = limit).candles
    }

    override suspend fun startBot(): Result<String> = withTokenRefresh { it.startBot().status }

    override suspend fun stopBot(): Result<String> = withTokenRefresh { it.stopBot().status }

    override suspend fun stopBuy(): Result<String> = withTokenRefresh { it.stopBuy().status }

    override suspend fun reloadConfig(): Result<String> = withTokenRefresh { it.reloadConfig().status }

    override suspend fun forceEnter(request: ForceEnterRequest): Result<OpenTradeDto> =
        withTokenRefresh { it.forceEnter(request) }

    override suspend fun forceExit(tradeId: Int, orderType: String?): Result<String> =
        withTokenRefresh {
            it.forceExit(ForceExitRequest(tradeId = tradeId.toString(), ordertype = orderType)).status
        }

    override suspend fun forceExitAll(): Result<String> =
        withTokenRefresh {
            it.forceExit(ForceExitRequest(tradeId = "all")).status
        }

    override suspend fun addToBlacklist(pairs: List<String>): Result<BlacklistResponse> =
        withTokenRefresh { it.addBlacklist(BlacklistRequest(pairs)) }

    override suspend fun removeFromBlacklist(pairs: List<String>): Result<BlacklistResponse> =
        withTokenRefresh { it.deleteBlacklist(pairs) }

    override suspend fun addLock(request: CreateLockRequest): Result<LocksResponse> =
        withTokenRefresh { it.addLock(request) }

    override suspend fun deleteLock(lockId: Int): Result<LocksResponse> =
        withTokenRefresh { it.deleteLock(lockId) }

    override fun clearSession() {
        accessTokenRef.set(null)
        refreshToken = null
        activeServerUrl = null
        apiService = null
    }

    private suspend fun <T> withTokenRefresh(block: suspend (FreqtradeApiService) -> T): Result<T> {
        var attempt = 0
        while (true) {
            try {
                val service = requireService()
                return Result.success(block(service))
            } catch (httpEx: HttpException) {
                if (httpEx.code() == 401 && !refreshToken.isNullOrBlank()) {
                    return try {
                        val service = requireService()
                        val refreshed = service.refreshToken("Bearer ${refreshToken!!}")
                        accessTokenRef.set(refreshed.accessToken)
                        if (!refreshed.refreshToken.isNullOrBlank()) {
                            refreshToken = refreshed.refreshToken
                        }
                        Result.success(block(service))
                    } catch (e: Exception) {
                        Result.failure(mapNetworkException(e))
                    }
                }
                return Result.failure(mapNetworkException(httpEx))
            } catch (ioEx: IOException) {
                if (attempt < maxRetries) {
                    attempt++
                    delay(450L * attempt)
                    continue
                }
                return Result.failure(mapNetworkException(ioEx))
            } catch (e: Exception) {
                return Result.failure(mapNetworkException(e))
            }
        }
    }

    private suspend inline fun <T> runCatchingApi(crossinline block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: Exception) {
            Result.failure(mapNetworkException(e))
        }
    }

    private fun mapNetworkException(error: Throwable): Exception {
        return when (error) {
            is HttpException -> {
                val msg = when (error.code()) {
                    401 -> "Unauthorized (401): Check your Freqtrade API username/password or expired session."
                    403 -> "Forbidden (403): Action is disabled in Freqtrade api_server config."
                    404 -> "Endpoint not found (404): Verify the server URL points to a Freqtrade REST API instance."
                    else -> "Freqtrade API error (${error.code()}): ${error.message()}"
                }
                IllegalStateException(msg, error)
            }
            is IOException -> IllegalStateException(
                "Connection failed: ${error.localizedMessage ?: "Ensure Freqtrade api_server is running and reachable."}",
                error,
            )
            else -> if (error is Exception) error else IllegalStateException(error.message, error)
        }
    }
}
