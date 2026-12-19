package com.example.data.network

import com.example.data.model.BalanceResponse
import com.example.data.model.BlacklistRequest
import com.example.data.model.BlacklistResponse
import com.example.data.model.CreateLockRequest
import com.example.data.model.DailyResponse
import com.example.data.model.ForceEnterRequest
import com.example.data.model.ForceExitRequest
import com.example.data.model.LocksResponse
import com.example.data.model.LogsResponse
import com.example.data.model.OpenTradeDto
import com.example.data.model.PairCandlesResponse
import com.example.data.model.PerformanceItemDto
import com.example.data.model.PingResponse
import com.example.data.model.ProfitResponse
import com.example.data.model.ShowConfigResponse
import com.example.data.model.StatusMessageResponse
import com.example.data.model.StrategiesResponse
import com.example.data.model.TokenResponse
import com.example.data.model.TradesResponse
import com.example.data.model.VersionResponse
import com.example.data.model.WhitelistResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface FreqtradeApiService {

    @POST("api/v1/token/login")
    suspend fun login(@Header("Authorization") basicAuthHeader: String): TokenResponse

    @POST("api/v1/token/refresh")
    suspend fun refreshToken(@Header("Authorization") refreshBearerHeader: String): TokenResponse

    @GET("api/v1/ping")
    suspend fun ping(): PingResponse

    @GET("api/v1/version")
    suspend fun getVersion(): VersionResponse

    @GET("api/v1/show_config")
    suspend fun getShowConfig(): ShowConfigResponse

    @GET("api/v1/status")
    suspend fun getStatus(): List<OpenTradeDto>

    @GET("api/v1/profit")
    suspend fun getProfit(): ProfitResponse

    @GET("api/v1/balance")
    suspend fun getBalance(): BalanceResponse

    @GET("api/v1/trades")
    suspend fun getTrades(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("order_by_id") orderById: Boolean = false,
    ): TradesResponse

    @GET("api/v1/daily")
    suspend fun getDaily(@Query("timescale") timescale: Int = 14): DailyResponse

    @GET("api/v1/performance")
    suspend fun getPerformance(): List<PerformanceItemDto>

    @GET("api/v1/strategies")
    suspend fun getStrategies(): StrategiesResponse

    @GET("api/v1/whitelist")
    suspend fun getWhitelist(): WhitelistResponse

    @GET("api/v1/blacklist")
    suspend fun getBlacklist(): BlacklistResponse

    @POST("api/v1/blacklist")
    suspend fun addBlacklist(@Body body: BlacklistRequest): BlacklistResponse

    @DELETE("api/v1/blacklist")
    suspend fun deleteBlacklist(@Query("pairs_to_delete") pairs: List<String>): BlacklistResponse

    @GET("api/v1/locks")
    suspend fun getLocks(): LocksResponse

    @POST("api/v1/locks")
    suspend fun addLock(@Body body: CreateLockRequest): LocksResponse

    @DELETE("api/v1/locks/{lockId}")
    suspend fun deleteLock(@Path("lockId") lockId: Int): LocksResponse

    @GET("api/v1/logs")
    suspend fun getLogs(@Query("limit") limit: Int = 120): LogsResponse

    @POST("api/v1/start")
    suspend fun startBot(): StatusMessageResponse

    @POST("api/v1/stop")
    suspend fun stopBot(): StatusMessageResponse

    @POST("api/v1/stopbuy")
    suspend fun stopBuy(): StatusMessageResponse

    @POST("api/v1/reload_config")
    suspend fun reloadConfig(): StatusMessageResponse

    @POST("api/v1/forceenter")
    suspend fun forceEnter(@Body body: ForceEnterRequest): OpenTradeDto

    @POST("api/v1/forceexit")
    suspend fun forceExit(@Body body: ForceExitRequest): StatusMessageResponse

    @DELETE("api/v1/trades/{tradeId}")
    suspend fun deleteTrade(@Path("tradeId") tradeId: Int): StatusMessageResponse

    @GET("api/v1/pair_candles")
    suspend fun getPairCandles(
        @Query("pair") pair: String,
        @Query("timeframe") timeframe: String,
        @Query("limit") limit: Int = 48,
    ): PairCandlesResponse
}
