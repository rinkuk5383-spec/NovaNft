package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.UiState
import com.example.data.model.WalletTransaction
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TransactionHistoryScreen(
    transactionsState: UiState<List<WalletTransaction>>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var txFilter by remember { mutableStateOf("ALL") }

    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val filteredTx = remember(transactions, txFilter) {
        if (txFilter == "ALL") transactions else transactions.filter { it.txType == txFilter }
    }
    val totalDeposited = remember(transactions) {
        transactions.filter { it.txType == "DEPOSIT" && it.status == "CONFIRMED" }.sumOf { it.amount }
    }
    val totalWithdrawn = remember(transactions) {
        transactions.filter { it.txType == "WITHDRAW" }.sumOf { it.amount }
    }
    val totalSales = remember(transactions) {
        transactions.filter { it.txType == "SALE" || it.txType == "REWARD" }.sumOf { it.amount }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        // Header with Back Button
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Transaction History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("All USDT deposits, withdrawals, sales & trades", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                Surface(
                    color = NeonCyan.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${transactions.size} Txns",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Summary KPI Row
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                HistorySummaryPill("Deposited", "+${"%,.0f".format(totalDeposited)} USDT", AcidMint, Modifier.weight(1f))
                HistorySummaryPill("Withdrawn", "-${"%,.0f".format(totalWithdrawn)} USDT", CoralCrimson, Modifier.weight(1f))
                HistorySummaryPill("Earnings", "+${"%,.0f".format(totalSales)} USDT", NeonCyan, Modifier.weight(1f))
            }
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "DEPOSIT", "WITHDRAW", "PURCHASE", "SALE", "BID", "SEND", "REWARD")) { type ->
                    FilterChip(
                        selected = txFilter == type,
                        onClick = { txFilter = type },
                        label = { Text(type) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("history_filter_$type")
                    )
                }
            }
        }

        when (transactionsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(transactionsState.message, color = CoralCrimson)
                }
            }
            is UiState.Success -> {
                if (filteredTx.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                                Text("No transactions found", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "Your USDT deposits, NFT purchases, sales, and withdrawals will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(filteredTx, key = { it.id }) { tx ->
                        val icon = when (tx.txType) {
                            "SEND", "WITHDRAW" -> Icons.Rounded.ArrowUpward
                            "REWARD", "DEPOSIT", "SALE" -> Icons.Rounded.ArrowDownward
                            else -> Icons.Rounded.SwapHoriz
                        }
                        val tint = when (tx.txType) {
                            "REWARD", "DEPOSIT", "SALE" -> AcidMint
                            "SEND", "WITHDRAW" -> CoralCrimson
                            else -> NeonCyan
                        }
                        val statusColor = when (tx.status.uppercase()) {
                            "PENDING" -> AmberGold
                            "REJECTED" -> CoralCrimson
                            else -> AcidMint
                        }
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (tx.status == "PENDING") AmberGold.copy(alpha = 0.55f) else ObsidianBorder,
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.14f))
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(tx.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${tx.txType} • ${tx.chain} • ${tx.counterpartyAddress.take(18)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (tx.txType == "WITHDRAW" && tx.gasFee > 0.0) {
                                        val netUsdt = (tx.amount - tx.gasFee).coerceAtLeast(0.0)
                                        Text(
                                            "Fee: ${"%,.2f".format(tx.gasFee)} USDT • Net Payout: ${"%,.2f".format(netUsdt)} USDT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold
                                        )
                                    }
                                    if (tx.txHash.isNotBlank()) {
                                        Text(
                                            "Tx: ${tx.txHash.take(16)}...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val displayCurrency = if (tx.currency.equals("LUNA", ignoreCase = true)) "Pts" else "USDT"
                                    Text(
                                        text = "${"%,.2f".format(tx.amount)} $displayCurrency",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = tint
                                    )
                                    Surface(
                                        color = statusColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = tx.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistorySummaryPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
