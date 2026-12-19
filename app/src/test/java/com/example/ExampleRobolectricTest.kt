package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.BalanceResponse
import com.example.data.model.BlacklistResponse
import com.example.data.model.DailyRecordDto
import com.example.data.model.DailyResponse
import com.example.data.model.LocksResponse
import com.example.data.model.LogEntry
import com.example.data.model.OpenTradeDto
import com.example.data.model.ProfitResponse
import com.example.data.model.ShowConfigResponse
import com.example.data.model.TradesResponse
import com.example.data.model.WhitelistResponse
import com.example.data.repository.BotSnapshot
import com.example.ui.state.FreqtradeUiState
import com.example.ui.state.SessionState
import com.example.ui.theme.FreqtradeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Freqtrade", appName)
    }

    @Test
    fun `connect screen triggers demo mode, ping, and login callbacks`() {
        var demoClicked = false
        var pingedUrl = ""
        var connectedArgs: Triple<String, String, String>? = null

        composeTestRule.setContent {
            FreqtradeTheme {
                FreqtradeApp(
                    state = FreqtradeUiState(
                        sessionState = SessionState.Disconnected,
                        serverUrl = "http://10.0.2.2:8080",
                        username = "freqtrader",
                    ),
                    onTestPing = { pingedUrl = it },
                    onConnect = { u, user, pass -> connectedArgs = Triple(u, user, pass) },
                    onEnterDemoMode = { demoClicked = true },
                    onRefresh = {},
                    onStartBot = {},
                    onStopBot = {},
                    onStopBuy = {},
                    onReloadConfig = {},
                    onForceEnter = { _, _, _, _, _ -> },
                    onForceExit = {},
                    onLoadMoreTrades = {},
                    onAddBlacklist = {},
                    onRemoveBlacklist = {},
                    onAddLock = { _, _, _, _ -> },
                    onDeleteLock = {},
                    onToggleAutoPolling = {},
                    onDisconnect = {},
                    onConsumeSnackbar = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("demo_mode_button").performScrollTo().performClick()
        assertTrue(demoClicked)

        composeTestRule.onNodeWithTag("ping_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals("http://10.0.2.2:8080", pingedUrl)

        composeTestRule.onNodeWithTag("password_input").performScrollTo().performTextInput("secret123")
        composeTestRule.onNodeWithTag("connect_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(Triple("http://10.0.2.2:8080", "freqtrader", "secret123"), connectedArgs)
    }

    @Test
    fun `connected dashboard supports exit all and trade force exit`() {
        var exitedTradeId = -1
        var exitAllConfirmed = false
        val snapshot = BotSnapshot(
            version = "2026.5",
            config = ShowConfigResponse(
                maxOpenTrades = 3,
                stakeCurrency = "USDT",
                dryRun = true,
                state = "running",
                strategy = "SampleStrategy",
                exchange = "binance",
                botName = "Alpha Desk",
                timeframe = "5m",
                forceEntryEnable = true,
            ),
            openTrades = listOf(
                OpenTradeDto(
                    tradeId = 42,
                    pair = "BTC/USDT",
                    openRate = 95000.0,
                    currentRate = 96900.0,
                    profitPct = 2.0,
                    profitAbs = 20.0,
                    stakeAmount = 1000.0,
                ),
            ),
            profit = ProfitResponse(
                profitAllCoin = 125.5,
                profitAllPercent = 12.55,
                profitClosedCoin = 105.5,
                profitClosedPercent = 10.55,
                winningTrades = 8,
                losingTrades = 2,
                bestPair = "BTC/USDT",
            ),
            balance = BalanceResponse(total = 1125.5, stake = "USDT"),
            daily = DailyResponse(
                data = listOf(DailyRecordDto(date = "2026-12-14", absProfit = 25.0, tradeCount = 2)),
                stakeCurrency = "USDT",
            ),
            closedTrades = TradesResponse(),
            performance = emptyList(),
            whitelist = WhitelistResponse(method = listOf("VolumePairList"), length = 1, whitelist = listOf("BTC/USDT")),
            blacklist = BlacklistResponse(),
            locks = LocksResponse(),
            strategies = listOf("SampleStrategy"),
            logs = listOf(LogEntry("12:00:00", "freqtrade", "INFO", "Bot heartbeat ok")),
        )

        composeTestRule.setContent {
            FreqtradeTheme {
                FreqtradeApp(
                    state = FreqtradeUiState(
                        sessionState = SessionState.Connected,
                        snapshot = snapshot,
                    ),
                    onTestPing = {},
                    onConnect = { _, _, _ -> },
                    onRefresh = {},
                    onStartBot = {},
                    onStopBot = {},
                    onStopBuy = {},
                    onReloadConfig = {},
                    onForceEnter = { _, _, _, _, _ -> },
                    onForceExit = { exitedTradeId = it },
                    onForceExitAll = { exitAllConfirmed = true },
                    onLoadMoreTrades = {},
                    onAddBlacklist = {},
                    onRemoveBlacklist = {},
                    onAddLock = { _, _, _, _ -> },
                    onDeleteLock = {},
                    onToggleAutoPolling = {},
                    onDisconnect = {},
                    onConsumeSnackbar = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Alpha Desk").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithTag("desk_list").performScrollToNode(hasTestTag("exit_all_button"))
        composeTestRule.onNodeWithTag("exit_all_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_exit_all_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(exitAllConfirmed)

        composeTestRule.onNodeWithTag("desk_list").performScrollToIndex(5)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("force_exit_button_42").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("confirm_force_exit_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(42, exitedTradeId)
    }
}
