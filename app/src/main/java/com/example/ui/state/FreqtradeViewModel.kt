package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ConnectionPreferences
import com.example.data.local.SavedBotConnection
import com.example.data.model.BotProfile
import com.example.data.model.CandlePoint
import com.example.data.model.CreateLockRequest
import com.example.data.model.ForceEnterRequest
import com.example.data.model.OpenTradeDto
import com.example.data.model.StrategyPerformanceSummary
import com.example.data.model.ThemeMode
import com.example.data.repository.BotSnapshot
import com.example.data.repository.DemoFreqtradeRepository
import com.example.data.repository.FreqtradeRepository
import com.example.data.repository.NetworkFreqtradeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

sealed interface SessionState {
    data object Restoring : SessionState
    data object Disconnected : SessionState
    data object Connected : SessionState
}

data class FreqtradeUiState(
    val sessionState: SessionState = SessionState.Restoring,
    val isDemoMode: Boolean = false,
    val serverUrl: String = "http://10.0.2.2:8080",
    val username: String = "freqtrader",
    val savedProfiles: List<BotProfile> = emptyList(),
    val activeProfileId: String? = null,
    val snapshot: BotSnapshot? = null,
    val isConnecting: Boolean = false,
    val isPinging: Boolean = false,
    val isRefreshing: Boolean = false,
    val isActionPending: Boolean = false,
    val autoPollingEnabled: Boolean = true,
    val pollIntervalSeconds: Int = 10,
    val maxRetries: Int = 2,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val compactCards: Boolean = false,
    val pingMessage: String? = null,
    val errorMessage: String? = null,
    val snackbarMessage: String? = null,
    val lastSyncedLabel: String? = null,
    val selectedTrade: OpenTradeDto? = null,
    val tradeCandles: List<CandlePoint> = emptyList(),
    val isLoadingCandles: Boolean = false,
    val candlesError: String? = null,
) {
    val strategyBreakdown: List<StrategyPerformanceSummary>
        get() {
            val snap = snapshot ?: return emptyList()
            val fallbackStrategy = snap.config.strategy ?: "Default"
            return snap.closedTrades.trades
                .groupBy { it.strategy?.takeIf { s -> s.isNotBlank() } ?: fallbackStrategy }
                .map { (strategy, trades) ->
                    StrategyPerformanceSummary(
                        strategyName = strategy,
                        tradeCount = trades.size,
                        wins = trades.count { it.effectiveProfitAbs >= 0 },
                        losses = trades.count { it.effectiveProfitAbs < 0 },
                        totalProfitAbs = trades.sumOf { it.effectiveProfitAbs },
                        avgProfitPct = if (trades.isNotEmpty()) {
                            trades.map { it.effectiveProfitPct }.average()
                        } else {
                            0.0
                        },
                    )
                }
                .sortedByDescending { it.totalProfitAbs }
        }
}

class FreqtradeViewModel(
    private val networkRepository: FreqtradeRepository,
    private val demoRepository: FreqtradeRepository = DemoFreqtradeRepository(),
    private val preferences: ConnectionPreferences? = null,
    private val restoreOnInit: Boolean = true,
) : ViewModel() {

    private var activeRepository: FreqtradeRepository = networkRepository

    private val _uiState = MutableStateFlow(FreqtradeUiState())
    val uiState: StateFlow<FreqtradeUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    init {
        if (restoreOnInit && preferences != null) {
            restoreSavedConnection()
        } else {
            _uiState.update { it.copy(sessionState = SessionState.Disconnected) }
        }
    }

    private fun restoreSavedConnection() {
        viewModelScope.launch {
            val saved: SavedBotConnection = runCatching {
                preferences?.connectionFlow?.first()
            }.getOrNull() ?: SavedBotConnection()

            networkRepository.setMaxRetries(saved.maxRetries)

            _uiState.update {
                it.copy(
                    serverUrl = saved.serverUrl,
                    username = saved.username,
                    pollIntervalSeconds = saved.pollIntervalSeconds,
                    maxRetries = saved.maxRetries,
                    themeMode = saved.themeMode,
                    compactCards = saved.compactCards,
                    savedProfiles = saved.savedProfiles,
                    activeProfileId = saved.activeProfileId,
                )
            }

            if (!saved.accessToken.isNullOrBlank()) {
                activeRepository = networkRepository
                val result = activeRepository.restoreSession(
                    serverUrl = saved.serverUrl,
                    accessToken = saved.accessToken,
                    refreshToken = saved.refreshToken,
                )
                result.fold(
                    onSuccess = { snapshot ->
                        _uiState.update {
                            it.copy(
                                sessionState = SessionState.Connected,
                                isDemoMode = false,
                                snapshot = snapshot,
                                errorMessage = null,
                                lastSyncedLabel = currentUtcClock(),
                            )
                        }
                        startPollingLoop()
                    },
                    onFailure = {
                        preferences?.clearTokens()
                        _uiState.update {
                            it.copy(
                                sessionState = SessionState.Disconnected,
                                errorMessage = null,
                            )
                        }
                    },
                )
            } else {
                _uiState.update { it.copy(sessionState = SessionState.Disconnected) }
            }
        }
    }

    fun enterDemoMode() {
        viewModelScope.launch {
            pollingJob?.cancel()
            activeRepository = demoRepository
            _uiState.update {
                it.copy(
                    isConnecting = true,
                    errorMessage = null,
                    pingMessage = null,
                )
            }
            demoRepository.fetchFullSnapshot().fold(
                onSuccess = { snapshot ->
                    _uiState.update {
                        it.copy(
                            sessionState = SessionState.Connected,
                            isDemoMode = true,
                            isConnecting = false,
                            activeProfileId = "demo_sandbox",
                            serverUrl = "demo://local-sandbox",
                            username = "demo_trader",
                            snapshot = snapshot,
                            errorMessage = null,
                            lastSyncedLabel = currentUtcClock(),
                            snackbarMessage = "Entered offline Demo Mode",
                        )
                    }
                    startPollingLoop()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = error.message ?: "Unable to start demo mode.",
                        )
                    }
                },
            )
        }
    }

    fun switchProfile(profile: BotProfile) {
        if (profile.isDemo) {
            enterDemoMode()
            return
        }
        viewModelScope.launch {
            pollingJob?.cancel()
            activeRepository = networkRepository
            _uiState.update {
                it.copy(
                    isConnecting = true,
                    errorMessage = null,
                    serverUrl = profile.serverUrl,
                    username = profile.username,
                )
            }
            if (!profile.accessToken.isNullOrBlank()) {
                networkRepository.restoreSession(
                    serverUrl = profile.serverUrl,
                    accessToken = profile.accessToken,
                    refreshToken = profile.refreshToken,
                ).fold(
                    onSuccess = { snapshot ->
                        _uiState.update {
                            it.copy(
                                sessionState = SessionState.Connected,
                                isDemoMode = false,
                                isConnecting = false,
                                activeProfileId = profile.id,
                                snapshot = snapshot,
                                errorMessage = null,
                                lastSyncedLabel = currentUtcClock(),
                                snackbarMessage = "Switched to ${profile.name}",
                            )
                        }
                        startPollingLoop()
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                sessionState = SessionState.Disconnected,
                                isDemoMode = false,
                                isConnecting = false,
                                errorMessage = error.message ?: "Session expired for ${profile.name}. Sign in again.",
                            )
                        }
                    },
                )
            } else {
                _uiState.update {
                    it.copy(
                        sessionState = SessionState.Disconnected,
                        isDemoMode = false,
                        isConnecting = false,
                        errorMessage = "Enter password for ${profile.name} to connect.",
                    )
                }
            }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            val updated = preferences?.removeProfile(profileId)
                ?: _uiState.value.savedProfiles.filterNot { it.id == profileId }
            _uiState.update {
                it.copy(
                    savedProfiles = updated,
                    snackbarMessage = "Removed saved bot profile",
                )
            }
        }
    }

    fun testPing(serverUrl: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isPinging = true, pingMessage = null, errorMessage = null, serverUrl = serverUrl)
            }
            networkRepository.ping(serverUrl).fold(
                onSuccess = { status ->
                    _uiState.update {
                        it.copy(
                            isPinging = false,
                            pingMessage = "Server reachable (/api/v1/ping -> \"$status\")",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isPinging = false,
                            errorMessage = error.message ?: "Unable to reach Freqtrade server.",
                        )
                    }
                },
            )
        }
    }

    fun connect(serverUrl: String, username: String, password: String) {
        if (serverUrl.isBlank() || username.isBlank() || password.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Enter server URL, API username, and password.")
            }
            return
        }
        viewModelScope.launch {
            activeRepository = networkRepository
            _uiState.update {
                it.copy(
                    isConnecting = true,
                    errorMessage = null,
                    pingMessage = null,
                    serverUrl = serverUrl.trim(),
                    username = username.trim(),
                )
            }

            val loginResult = networkRepository.login(serverUrl.trim(), username.trim(), password)
            loginResult.fold(
                onSuccess = { (accessToken, refreshToken) ->
                    val snapshotResult = networkRepository.fetchFullSnapshot()
                    snapshotResult.fold(
                        onSuccess = { snapshot ->
                            val botName = snapshot.config.botName
                            val profiles = preferences?.saveSession(
                                serverUrl = serverUrl.trim(),
                                username = username.trim(),
                                accessToken = accessToken,
                                refreshToken = refreshToken,
                                botName = botName,
                            ) ?: _uiState.value.savedProfiles

                            val profileId = "${serverUrl.trim().trimEnd('/')}|${username.trim()}"
                            _uiState.update {
                                it.copy(
                                    sessionState = SessionState.Connected,
                                    isDemoMode = false,
                                    isConnecting = false,
                                    savedProfiles = profiles,
                                    activeProfileId = profileId,
                                    snapshot = snapshot,
                                    errorMessage = null,
                                    lastSyncedLabel = currentUtcClock(),
                                    snackbarMessage = "Connected to ${botName ?: "Freqtrade"}",
                                )
                            }
                            startPollingLoop()
                        },
                        onFailure = { error ->
                            _uiState.update {
                                it.copy(
                                    isConnecting = false,
                                    errorMessage = error.message ?: "Authenticated, but failed to load bot data.",
                                )
                            }
                        },
                    )
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = error.message ?: "Login failed.",
                        )
                    }
                },
            )
        }
    }

    fun refreshSnapshot(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            }
            activeRepository.fetchFullSnapshot().fold(
                onSuccess = { snapshot ->
                    val updatedSelected = _uiState.value.selectedTrade?.let { sel ->
                        snapshot.openTrades.firstOrNull { it.tradeId == sel.tradeId }
                            ?: snapshot.closedTrades.trades.firstOrNull { it.tradeId == sel.tradeId }
                            ?: sel
                    }
                    _uiState.update {
                        it.copy(
                            snapshot = snapshot,
                            selectedTrade = updatedSelected,
                            isRefreshing = false,
                            errorMessage = null,
                            lastSyncedLabel = currentUtcClock(),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            errorMessage = error.message ?: "Failed to refresh bot telemetry.",
                        )
                    }
                },
            )
        }
    }

    fun openTradeDetail(trade: OpenTradeDto) {
        _uiState.update {
            it.copy(
                selectedTrade = trade,
                tradeCandles = emptyList(),
                isLoadingCandles = true,
                candlesError = null,
            )
        }
        val timeframe = trade.timeframe?.takeIf { it.isNotBlank() }
            ?: _uiState.value.snapshot?.config?.timeframe?.takeIf { it.isNotBlank() }
            ?: "5m"
        viewModelScope.launch {
            activeRepository.fetchPairCandles(trade.pair, timeframe, 40).fold(
                onSuccess = { candles ->
                    _uiState.update {
                        it.copy(
                            tradeCandles = candles,
                            isLoadingCandles = false,
                            candlesError = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingCandles = false,
                            candlesError = error.message ?: "Candles unavailable for ${trade.pair}",
                        )
                    }
                },
            )
        }
    }

    fun closeTradeDetail() {
        _uiState.update {
            it.copy(
                selectedTrade = null,
                tradeCandles = emptyList(),
                candlesError = null,
            )
        }
    }

    fun startBot() = executeBotCommand("Bot started") { activeRepository.startBot() }

    fun stopBot() = executeBotCommand("Bot stopped") { activeRepository.stopBot() }

    fun stopBuy() = executeBotCommand("Paused new entries (stopbuy)") { activeRepository.stopBuy() }

    fun reloadConfig() = executeBotCommand("Reloading configuration") { activeRepository.reloadConfig() }

    fun forceEnter(
        pair: String,
        side: String,
        stakeAmount: Double?,
        limitPrice: Double?,
        leverage: Double?,
    ) {
        if (pair.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Enter a valid pair such as BTC/USDT.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            val req = ForceEnterRequest(
                pair = pair.trim().uppercase(),
                side = side,
                price = limitPrice,
                ordertype = if (limitPrice != null) "limit" else "market",
                stakeamount = stakeAmount,
                leverage = leverage,
            )
            activeRepository.forceEnter(req).fold(
                onSuccess = { trade ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = "Opened #${trade.tradeId} ${trade.pair}",
                        )
                    }
                    refreshSnapshot(silent = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Force enter failed.",
                        )
                    }
                },
            )
        }
    }

    fun forceExit(tradeId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            activeRepository.forceExit(tradeId).fold(
                onSuccess = { status ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = "Force exit #$tradeId: $status",
                        )
                    }
                    refreshSnapshot(silent = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Force exit failed.",
                        )
                    }
                },
            )
        }
    }

    fun forceExitAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            activeRepository.forceExitAll().fold(
                onSuccess = { status ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = status.ifBlank { "Exit all request submitted" },
                        )
                    }
                    refreshSnapshot(silent = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Emergency Exit All failed.",
                        )
                    }
                },
            )
        }
    }

    fun addBlacklistPair(pair: String) {
        val cleaned = pair.trim().uppercase()
        if (cleaned.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            activeRepository.addToBlacklist(listOf(cleaned)).fold(
                onSuccess = { updated ->
                    _uiState.update { state ->
                        state.copy(
                            isActionPending = false,
                            snapshot = state.snapshot?.copy(blacklist = updated),
                            snackbarMessage = "Blacklisted $cleaned",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Failed to update blacklist.",
                        )
                    }
                },
            )
        }
    }

    fun removeBlacklistPair(pair: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            activeRepository.removeFromBlacklist(listOf(pair)).fold(
                onSuccess = { updated ->
                    _uiState.update { state ->
                        state.copy(
                            isActionPending = false,
                            snapshot = state.snapshot?.copy(blacklist = updated),
                            snackbarMessage = "Removed $pair from blacklist",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Failed to remove pair.",
                        )
                    }
                },
            )
        }
    }

    fun addLock(pair: String, durationHours: Int, side: String, reason: String) {
        val cleaned = pair.trim().uppercase()
        if (cleaned.isEmpty()) return
        val untilUtc = formatFutureUtc(durationHours.coerceAtLeast(1))
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            val request = CreateLockRequest(
                pair = cleaned,
                until = untilUtc,
                side = side,
                reason = reason.ifBlank { "Manual mobile lock" },
            )
            activeRepository.addLock(request).fold(
                onSuccess = { updatedLocks ->
                    _uiState.update { state ->
                        state.copy(
                            isActionPending = false,
                            snapshot = state.snapshot?.copy(locks = updatedLocks),
                            snackbarMessage = "Locked $cleaned for ${durationHours}h",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Failed to add lock.",
                        )
                    }
                },
            )
        }
    }

    fun deleteLock(lockId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            activeRepository.deleteLock(lockId).fold(
                onSuccess = { updatedLocks ->
                    _uiState.update { state ->
                        state.copy(
                            isActionPending = false,
                            snapshot = state.snapshot?.copy(locks = updatedLocks),
                            snackbarMessage = "Removed lock #$lockId",
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Failed to delete lock.",
                        )
                    }
                },
            )
        }
    }

    fun loadMoreClosedTrades() {
        val current = _uiState.value.snapshot?.closedTrades ?: return
        if (current.trades.size >= current.totalTrades && current.totalTrades > 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            activeRepository.fetchClosedTrades(limit = 50, offset = current.trades.size).fold(
                onSuccess = { page ->
                    val merged = (current.trades + page.trades).distinctBy { it.tradeId }
                    _uiState.update { state ->
                        state.copy(
                            isRefreshing = false,
                            snapshot = state.snapshot?.copy(
                                closedTrades = page.copy(
                                    trades = merged,
                                    tradesCount = merged.size,
                                ),
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            snackbarMessage = error.message ?: "Failed to load more trades.",
                        )
                    }
                },
            )
        }
    }

    fun toggleAutoPolling() {
        val next = !_uiState.value.autoPollingEnabled
        _uiState.update { it.copy(autoPollingEnabled = next) }
        if (next && _uiState.value.sessionState == SessionState.Connected) {
            startPollingLoop()
        } else {
            pollingJob?.cancel()
        }
    }

    fun setPollInterval(seconds: Int) {
        val clamped = seconds.coerceIn(5, 60)
        _uiState.update { it.copy(pollIntervalSeconds = clamped) }
        viewModelScope.launch {
            preferences?.setPollInterval(clamped)
        }
        if (_uiState.value.autoPollingEnabled && _uiState.value.sessionState == SessionState.Connected) {
            startPollingLoop()
        }
    }

    fun setMaxRetries(retries: Int) {
        val clamped = retries.coerceIn(0, 3)
        networkRepository.setMaxRetries(clamped)
        _uiState.update { it.copy(maxRetries = clamped) }
        viewModelScope.launch {
            preferences?.setMaxRetries(clamped)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            preferences?.setThemeMode(mode)
        }
    }

    fun toggleQuickDarkLight() {
        val next = if (_uiState.value.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(next)
    }

    fun setCompactCards(compact: Boolean) {
        _uiState.update { it.copy(compactCards = compact) }
        viewModelScope.launch {
            preferences?.setCompactCards(compact)
        }
    }

    fun disconnect() {
        pollingJob?.cancel()
        activeRepository.clearSession()
        viewModelScope.launch {
            preferences?.clearTokens()
        }
        _uiState.update {
            it.copy(
                sessionState = SessionState.Disconnected,
                isDemoMode = false,
                snapshot = null,
                selectedTrade = null,
                tradeCandles = emptyList(),
                errorMessage = null,
                pingMessage = null,
            )
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun executeBotCommand(fallbackLabel: String, action: suspend () -> Result<String>) {
        viewModelScope.launch {
            _uiState.update { it.copy(isActionPending = true) }
            action().fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = msg.ifBlank { fallbackLabel },
                        )
                    }
                    refreshSnapshot(silent = true)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isActionPending = false,
                            snackbarMessage = error.message ?: "Command failed.",
                        )
                    }
                },
            )
        }
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        if (!_uiState.value.autoPollingEnabled) return
        pollingJob = viewModelScope.launch {
            while (isActive && _uiState.value.autoPollingEnabled) {
                delay(_uiState.value.pollIntervalSeconds * 1000L)
                if (_uiState.value.sessionState == SessionState.Connected) {
                    activeRepository.fetchFullSnapshot().onSuccess { snapshot ->
                        val updatedSelected = _uiState.value.selectedTrade?.let { sel ->
                            snapshot.openTrades.firstOrNull { it.tradeId == sel.tradeId }
                                ?: snapshot.closedTrades.trades.firstOrNull { it.tradeId == sel.tradeId }
                                ?: sel
                        }
                        _uiState.update {
                            it.copy(
                                snapshot = snapshot,
                                selectedTrade = updatedSelected,
                                errorMessage = null,
                                lastSyncedLabel = currentUtcClock(),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun currentUtcClock(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return "${sdf.format(Date())} UTC"
    }

    private fun formatFutureUtc(hoursAhead: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        val targetMs = System.currentTimeMillis() + hoursAhead * 3_600_000L
        return sdf.format(Date(targetMs))
    }

    override fun onCleared() {
        pollingJob?.cancel()
        super.onCleared()
    }
}

class FreqtradeViewModelFactory(
    private val preferences: ConnectionPreferences,
    private val networkRepository: FreqtradeRepository = NetworkFreqtradeRepository(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return FreqtradeViewModel(
            networkRepository = networkRepository,
            preferences = preferences,
            restoreOnInit = true,
        ) as T
    }
}
