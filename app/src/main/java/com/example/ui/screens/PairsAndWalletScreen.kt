package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyBalanceDto
import com.example.data.model.LockDto
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatCoin
import com.example.ui.state.FreqtradeUiState
import com.example.ui.theme.LocalTradingColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PairsAndWalletScreen(
    state: FreqtradeUiState,
    onAddBlacklist: (String) -> Unit,
    onRemoveBlacklist: (String) -> Unit,
    onAddLock: (pair: String, hours: Int, side: String, reason: String) -> Unit,
    onDeleteLock: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = state.snapshot ?: return
    val tradingColors = LocalTradingColors.current
    var showBlacklistDialog by remember { mutableStateOf(false) }
    var showLockDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Wallet Balances", style = MaterialTheme.typography.titleLarge)
                    StatusBadge(
                        label = "Total ${formatCoin(snapshot.balance.total, snapshot.balance.stake)}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            val nonZeroCurrencies = snapshot.balance.currencies.filter {
                it.balance > 0.0 || it.used > 0.0 || it.currency == snapshot.balance.stake
            }
            if (nonZeroCurrencies.isEmpty()) {
                item { EmptySectionCard("No non-zero wallet balances reported.") }
            } else {
                items(nonZeroCurrencies, key = { "${it.currency}_${it.side ?: "spot"}" }) { item ->
                    BalanceItemCard(item = item, stakeCurrency = snapshot.balance.stake)
                }
            }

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
                            Text(
                                text = "Whitelist (${snapshot.whitelist.whitelist.size})",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = snapshot.whitelist.method.joinToString(", ").ifBlank { "Static" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (snapshot.whitelist.whitelist.isEmpty()) {
                            Text(
                                text = "Whitelist is empty.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                snapshot.whitelist.whitelist.forEach { pair ->
                                    AssistChip(onClick = {}, label = { Text(pair) })
                                }
                            }
                        }
                    }
                }
            }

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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = tradingColors.loss,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Blacklist (${snapshot.blacklist.blacklist.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            TextButton(
                                onClick = { showBlacklistDialog = true },
                                modifier = Modifier.testTag("add_blacklist_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Pair")
                            }
                        }

                        if (snapshot.blacklist.blacklist.isEmpty()) {
                            Text(
                                text = "No blacklisted pairs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                snapshot.blacklist.blacklist.forEach { pair ->
                                    InputChip(
                                        selected = false,
                                        onClick = { onRemoveBlacklist(pair) },
                                        label = { Text(pair) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Remove $pair from blacklist",
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = tradingColors.warning,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Pair Locks (${snapshot.locks.lockCount})",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            TextButton(
                                onClick = { showLockDialog = true },
                                modifier = Modifier.testTag("add_lock_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Lock Pair")
                            }
                        }

                        if (snapshot.locks.locks.isEmpty()) {
                            Text(
                                text = "No active pair locks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                snapshot.locks.locks.forEach { lock ->
                                    LockRow(lock = lock, onDelete = { onDeleteLock(lock.id) })
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Available Strategies (${snapshot.strategies.size})",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (snapshot.strategies.isEmpty()) {
                            Text(
                                text = "No strategies returned by /api/v1/strategies.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                snapshot.strategies.forEach { strategy ->
                                    val isActive = strategy == snapshot.config.strategy
                                    FilterChip(
                                        selected = isActive,
                                        onClick = {},
                                        label = { Text(strategy) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBlacklistDialog) {
        var pairInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showBlacklistDialog = false },
            title = { Text("Add Pair to Blacklist") },
            text = {
                OutlinedTextField(
                    value = pairInput,
                    onValueChange = { pairInput = it },
                    label = { Text("Pair or regex (e.g. DOGE/USDT)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddBlacklist(pairInput)
                        showBlacklistDialog = false
                    },
                ) { Text("Blacklist") }
            },
            dismissButton = {
                TextButton(onClick = { showBlacklistDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showLockDialog) {
        var pair by remember { mutableStateOf("BTC/${snapshot.balance.stake}") }
        var hoursText by remember { mutableStateOf("4") }
        var reason by remember { mutableStateOf("Manual cooldown") }
        var side by remember { mutableStateOf("*") }
        AlertDialog(
            onDismissRequest = { showLockDialog = false },
            title = { Text("Lock Trading Pair") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pair,
                        onValueChange = { pair = it },
                        label = { Text("Pair (e.g. ETH/USDT)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it },
                        label = { Text("Duration (hours)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("*", "long", "short").forEach { option ->
                            FilterChip(
                                selected = side == option,
                                onClick = { side = option },
                                label = { Text(if (option == "*") "ALL" else option.uppercase()) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddLock(pair, hoursText.toIntOrNull() ?: 4, side, reason)
                        showLockDialog = false
                    },
                ) { Text("Create Lock") }
            },
            dismissButton = {
                TextButton(onClick = { showLockDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun BalanceItemCard(
    item: CurrencyBalanceDto,
    stakeCurrency: String,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = item.currency,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Free: ${formatCoin(item.free)} • Used: ${formatCoin(item.used)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatCoin(item.balance),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = "≈ ${formatCoin(item.estStake, stakeCurrency)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun LockRow(
    lock: LockDto,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${lock.pair} (${lock.side ?: "*"})",
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = "Until ${lock.effectiveUntil} • ${lock.reason ?: "Locked"}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "Delete lock for ${lock.pair}",
                tint = LocalTradingColors.current.loss,
            )
        }
    }
}
