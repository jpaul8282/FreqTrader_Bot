package com.example

import com.example.data.model.BalanceResponse
import com.example.data.model.BlacklistResponse
import com.example.data.model.CandlePoint
import com.example.data.model.CreateLockRequest
import com.example.data.model.DailyResponse
import com.example.data.model.ForceEnterRequest
import com.example.data.model.LocksResponse
import com.example.data.model.OpenTradeDto
import com.example.data.model.PairCandlesResponse
import com.example.data.model.ProfitResponse
import com.example.data.model.ShowConfigResponse
import com.example.data.model.ThemeMode
import com.example.data.model.TradesResponse
import com.example.data.model.WhitelistResponse
import com.example.data.network.FreqtradeClientFactory
import com.example.data.repository.BotSnapshot
import com.example.data.repository.DemoFreqtradeRepository
import com.example.data.repository.FreqtradeRepository
import com.example.ui.state.FreqtradeViewModel
import com.example.ui.state.SessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FreqtradeClientAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `normalizeBaseUrl adds http scheme and trailing slash`() {
        assertEquals(
            "http://10.0.2.2:8080/",
            FreqtradeClientFactory.normalizeBaseUrl("10.0.2.2:8080"),
        )
        assertEquals(
            "https://bot.example.com/",
            FreqtradeClientFactory.normalizeBaseUrl("https://bot.example.com"),
        )
    }

    @Test
    fun `moshi parses whitelist with either string or list method`() {
        val adapter = FreqtradeClientFactory.moshi.adapter(WhitelistResponse::class.java)
        val asString = adapter.fromJson("""{"method":"VolumePairList","length":1,"whitelist":["BTC/USDT"]}""")
        val asList = adapter.fromJson("""{"method":["VolumePairList","AgeFilter"],"length":1,"whitelist":["ETH/USDT"]}""")

        assertEquals(listOf("VolumePairList"), asString?.method)
        assertEquals(listOf("VolumePairList", "AgeFilter"), asList?.method)
    }

    @Test
    fun `moshi parses pair_candles columns and positional rows`() {
        val adapter = FreqtradeClientFactory.moshi.adapter(PairCandlesResponse::class.java)
        val json = """
            {
              "pair": "BTC/USDT",
              "timeframe": "5m",
              "columns": ["date", "open", "high", "low", "close", "volume"],
              "data": [
                ["2026-12-19 07:00:00", 96000.0, 96500.0, 95800.0, 96400.0, 12.5]
              ]
            }
        """.trimIndent()
        val parsed = adapter.fromJson(json)
        assertEquals("BTC/USDT", parsed?.pair)
        assertEquals(1, parsed?.candles?.size)
        assertEquals(96400.0, parsed?.candles?.first()?.close ?: 0.0, 0.01)
    }

    @Test
    fun `viewModel connects, pauses entries, exits all, toggles theme, and disconnects`() = runTest {
        val fakeRepo = FakeFreqtradeRepository()
        val vm = FreqtradeViewModel(
            networkRepository = fakeRepo,
            demoRepository = DemoFreqtradeRepository(),
            preferences = null,
            restoreOnInit = false,
        )

        vm.testPing("http://10.0.2.2:8080")
        advanceUntilIdle()
        assertTrue(vm.uiState.value.pingMessage?.contains("pong") == true)

        vm.connect("http://10.0.2.2:8080", "freqtrader", "secret")
        advanceUntilIdle()
        assertEquals(SessionState.Connected, vm.uiState.value.sessionState)
        assertFalse(vm.uiState.value.isDemoMode)
        assertEquals("SampleStrategy", vm.uiState.value.snapshot?.config?.strategy)

        vm.stopBuy()
        advanceUntilIdle()
        assertTrue(fakeRepo.stopBuyCalled)

        vm.forceExitAll()
        advanceUntilIdle()
        assertTrue(fakeRepo.exitAllCalled)

        vm.toggleQuickDarkLight()
        assertEquals(ThemeMode.LIGHT, vm.uiState.value.themeMode)

        vm.setCompactCards(true)
        assertTrue(vm.uiState.value.compactCards)

        vm.disconnect()
        assertEquals(SessionState.Disconnected, vm.uiState.value.sessionState)
    }

    @Test
    fun `demo mode launches with simulated trades, strategy breakdown, and candles`() = runTest {
        val vm = FreqtradeViewModel(
            networkRepository = FakeFreqtradeRepository(),
            demoRepository = DemoFreqtradeRepository(),
            preferences = null,
            restoreOnInit = false,
        )

        vm.enterDemoMode()
        advanceUntilIdle()
        assertEquals(SessionState.Connected, vm.uiState.value.sessionState)
        assertTrue(vm.uiState.value.isDemoMode)
        assertTrue((vm.uiState.value.snapshot?.openTrades?.size ?: 0) >= 3)
        assertTrue(vm.uiState.value.strategyBreakdown.isNotEmpty())

        val firstTrade = vm.uiState.value.snapshot!!.openTrades.first()
        vm.openTradeDetail(firstTrade)
        advanceUntilIdle()
        assertTrue(vm.uiState.value.tradeCandles.isNotEmpty())

        vm.forceExitAll()
        advanceUntilIdle()
        assertEquals(0, vm.uiState.value.snapshot?.openTrades?.size)
    }
}

private class FakeFreqtradeRepository : FreqtradeRepository {
    var stopBuyCalled = false
    var exitAllCalled = false

    private val snapshot = BotSnapshot(
        version = "2026.5",
        config = ShowConfigResponse(
            state = "running",
            strategy = "SampleStrategy",
            stakeCurrency = "USDT",
        ),
        openTrades = emptyList(),
        profit = ProfitResponse(),
        balance = BalanceResponse(total = 500.0, stake = "USDT"),
        daily = DailyResponse(),
        closedTrades = TradesResponse(),
        performance = emptyList(),
        whitelist = WhitelistResponse(),
        blacklist = BlacklistResponse(),
        locks = LocksResponse(),
        strategies = listOf("SampleStrategy"),
        logs = emptyList(),
    )

    override suspend fun ping(serverUrl: String) = Result.success("pong")
    override suspend fun login(serverUrl: String, username: String, password: String) =
        Result.success("jwt_access" to "jwt_refresh")

    override suspend fun restoreSession(serverUrl: String, accessToken: String, refreshToken: String?) =
        Result.success(snapshot)

    override suspend fun fetchFullSnapshot() = Result.success(snapshot)
    override suspend fun fetchClosedTrades(limit: Int, offset: Int) = Result.success(TradesResponse())
    override suspend fun fetchPairCandles(pair: String, timeframe: String, limit: Int) =
        Result.success(listOf(CandlePoint("T-0", 100.0, 105.0, 99.0, 103.0)))

    override suspend fun startBot() = Result.success("started")
    override suspend fun stopBot() = Result.success("stopped")
    override suspend fun stopBuy(): Result<String> {
        stopBuyCalled = true
        return Result.success("stopbuy ok")
    }

    override suspend fun reloadConfig() = Result.success("reloading")
    override suspend fun forceEnter(request: ForceEnterRequest) = Result.success(OpenTradeDto(pair = request.pair))
    override suspend fun forceExit(tradeId: Int, orderType: String?) = Result.success("exiting")
    override suspend fun forceExitAll(): Result<String> {
        exitAllCalled = true
        return Result.success("all exited")
    }

    override suspend fun addToBlacklist(pairs: List<String>) = Result.success(BlacklistResponse(blacklist = pairs))
    override suspend fun removeFromBlacklist(pairs: List<String>) = Result.success(BlacklistResponse())
    override suspend fun addLock(request: CreateLockRequest) = Result.success(LocksResponse())
    override suspend fun deleteLock(lockId: Int) = Result.success(LocksResponse())
    override fun clearSession() {}
}
