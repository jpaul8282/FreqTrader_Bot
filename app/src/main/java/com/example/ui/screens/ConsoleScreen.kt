package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.data.model.BotProfile
import com.example.data.model.LogEntry
import com.example.data.model.ThemeMode
import com.example.ui.components.StatusBadge
import com.example.ui.state.FreqtradeUiState
import com.example.ui.theme.LocalTradingColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsoleScreen(
    state: FreqtradeUiState,
    onToggleAutoPolling: () -> Unit,
    onSetPollInterval: (Int) -> Unit,
    onSetMaxRetries: (Int) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetCompactCards: (Boolean) -> Unit,
    onSwitchProfile: (BotProfile) -> Unit,
    onEnterDemoMode: () -> Unit,
    onRetryNow: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = state.snapshot ?: return
    val tradingColors = LocalTradingColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var levelFilter by rememberSaveable { mutableStateOf("ALL") }
    var logSearchQuery by rememberSaveable { mutableStateOf("") }
    var copiedNotice by rememberSaveable { mutableStateOf(false) }

    val filteredLogs = snapshot.logs.filter { entry ->
        val matchesLevel = levelFilter == "ALL" || entry.level.contains(levelFilter, ignoreCase = true)
        val matchesQuery = logSearchQuery.isBlank() ||
            entry.message.contains(logSearchQuery, ignoreCase = true) ||
            entry.logger.contains(logSearchQuery, ignoreCase = true)
        matchesLevel && matchesQuery
    }

    val formattedLogDump = filteredLogs.joinToString("\n") {
        "[${it.timestamp}] ${it.level} ${it.logger}: ${it.message}"
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Appearance & Density Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Appearance & Density", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                SegmentedButton(
                                    selected = state.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                    modifier = Modifier.testTag("theme_mode_${mode.key}"),
                                ) {
                                    Text(mode.label)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Compact Cards", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Tighter spacing to fit more trades per screen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.compactCards,
                                onCheckedChange = onSetCompactCards,
                                modifier = Modifier.testTag("compact_cards_switch"),
                            )
                        }
                    }
                }
            }

            // Multi-Bot Switcher & Connection Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Bot Runtime & Sync", style = MaterialTheme.typography.titleMedium)
                            if (state.isDemoMode) {
                                StatusBadge(
                                    label = "DEMO MODE",
                                    containerColor = tradingColors.warningContainer,
                                    contentColor = tradingColors.onWarningContainer,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ConfigRow("Server", state.serverUrl)
                        ConfigRow("Account", state.username)
                        ConfigRow("Run Mode", snapshot.config.runmode)
                        ConfigRow("Trading Mode", snapshot.config.tradingMode ?: "spot")
                        ConfigRow("Max Open Trades", snapshot.config.maxOpenTrades.toString())
                        ConfigRow("Stake Amount", snapshot.config.stakeAmount ?: "-")
                        ConfigRow("Stoploss", snapshot.config.stoploss?.toString() ?: "-")

                        if (state.errorMessage != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tradingColors.loss,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onRetryNow) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Retry")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Poll Telemetry (${state.pollIntervalSeconds}s)",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "Sync status, balance, and logs automatically",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.autoPollingEnabled,
                                onCheckedChange = { onToggleAutoPolling() },
                                modifier = Modifier.testTag("auto_poll_switch"),
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Poll Interval", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 30, 60).forEach { seconds ->
                                FilterChip(
                                    selected = state.pollIntervalSeconds == seconds,
                                    onClick = { onSetPollInterval(seconds) },
                                    label = { Text("${seconds}s") },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Network Retry Attempts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 1, 2, 3).forEach { retries ->
                                FilterChip(
                                    selected = state.maxRetries == retries,
                                    onClick = { onSetMaxRetries(retries) },
                                    label = { Text(if (retries == 0) "Off" else "$retries") },
                                )
                            }
                        }

                        if (state.savedProfiles.isNotEmpty() || !state.isDemoMode) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Quick Bot Switcher", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                state.savedProfiles.forEach { profile ->
                                    val active = profile.id == state.activeProfileId && !state.isDemoMode
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .border(
                                                1.dp,
                                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                MaterialTheme.shapes.small,
                                            )
                                            .clickable { if (!active) onSwitchProfile(profile) }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(profile.name, style = MaterialTheme.typography.labelLarge)
                                        Text(
                                            text = if (active) "Active" else "Switch",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (!state.isDemoMode) {
                                    AssistChip(
                                        onClick = onEnterDemoMode,
                                        label = { Text("Switch to Demo Sandbox") },
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onDisconnect,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = tradingColors.loss),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("disconnect_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text(if (state.isDemoMode) "Exit Demo / Connect Bot" else "Disconnect / Add Server")
                        }
                    }
                }
            }

            // Logs Header + Search + Copy/Share
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Bot Logs (${filteredLogs.size})",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Row {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(formattedLogDump))
                                    copiedNotice = true
                                },
                                modifier = Modifier.testTag("copy_logs_button"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy filtered logs")
                            }
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Freqtrade Bot Logs")
                                        putExtra(Intent.EXTRA_TEXT, formattedLogDump)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Bot Logs"))
                                },
                                modifier = Modifier.testTag("share_logs_button"),
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share filtered logs")
                            }
                        }
                    }

                    if (copiedNotice) {
                        Text(
                            text = "Copied ${filteredLogs.size} log line(s) to clipboard.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tradingColors.profit,
                        )
                    }

                    OutlinedTextField(
                        value = logSearchQuery,
                        onValueChange = {
                            logSearchQuery = it
                            copiedNotice = false
                        },
                        placeholder = { Text("Search logs by message or logger...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (logSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { logSearchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear log search")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("logs_search_input"),
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL", "INFO", "WARNING", "ERROR").forEach { level ->
                            FilterChip(
                                selected = levelFilter == level,
                                onClick = {
                                    levelFilter = level
                                    copiedNotice = false
                                },
                                label = { Text(level) },
                            )
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                item { EmptySectionCard("No log lines match your search/filter.") }
            } else {
                items(filteredLogs) { entry ->
                    LogEntryCard(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun ConfigRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun LogEntryCard(entry: LogEntry) {
    val tradingColors = LocalTradingColors.current
    val levelColor = when {
        entry.level.contains("ERR") || entry.level.contains("CRIT") -> tradingColors.loss
        entry.level.contains("WARN") -> tradingColors.warning
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = entry.level.ifBlank { "INFO" },
                    style = MaterialTheme.typography.labelSmall,
                    color = levelColor,
                )
                Text(
                    text = entry.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.message,
                style = MaterialTheme.typography.labelMedium,
            )
            if (entry.logger.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.logger,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
