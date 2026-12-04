package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.model.NovaCatalog
import com.example.data.model.PriceAlert
import com.example.data.model.UiState
import com.example.ui.components.NeonLineChart
import com.example.ui.theme.AcidMint
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MarketStatsScreen(
    alertsState: UiState<List<PriceAlert>>,
    onAddAlert: (collectionName: String, targetFloorEth: Double, condition: String) -> Unit,
    onToggleAlert: (PriceAlert, Boolean) -> Unit,
    onDeleteAlert: (String) -> Unit
) {
    var timeframe by remember { mutableStateOf("24H") }
    var showAddAlertDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        item {
            Column {
                Text("Live Market Pulse", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Real-time volume, floor tracking & price alerts", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MarketKpiCard("24h Volume", "1,045 ETH", "+14.8%", AcidMint, Modifier.weight(1f))
                MarketKpiCard("Active Traders", "12,840", "+8.2%", NeonCyan, Modifier.weight(1f))
                MarketKpiCard("Avg Floor", "0.89 ETH", "+4.1%", NeonViolet, Modifier.weight(1f))
            }
        }

        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Trading Volume", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("24H", "7D").forEach { tf ->
                                val selected = timeframe == tf
                                Surface(
                                    color = if (selected) NeonCyan else ObsidianElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clickable { timeframe = tf }
                                        .testTag("chart_timeframe_$tf")
                                ) {
                                    Text(
                                        text = tf,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) ObsidianVoid else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    NeonLineChart(
                        points = if (timeframe == "24H") NovaCatalog.volume24hPoints else NovaCatalog.volume7dPoints,
                        accentColor = if (timeframe == "24H") NeonCyan else NeonViolet,
                        unitSuffix = "ETH"
                    )
                }
            }
        }

        item {
            Text("Top Collections Leaderboard", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        items(NovaCatalog.topCollections) { col ->
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = "#${col.rank}",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan,
                        modifier = Modifier.width(30.dp)
                    )
                    Image(
                        painter = painterResource(id = NovaCatalog.drawableForKey(col.coverResKey)),
                        contentDescription = col.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(col.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            if (col.verified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text("${col.chain} • Floor ${col.floorEth} ETH", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${col.volume24hEth} ETH", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        val positive = col.change24hPercent >= 0
                        Text(
                            text = "${if (positive) "+" else ""}${col.change24hPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (positive) AcidMint else CoralCrimson
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Custom Price Alerts", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Button(
                    onClick = { showAddAlertDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_price_alert_button")
                ) {
                    Icon(Icons.Rounded.AddAlert, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Alert")
                }
            }
        }

        when (alertsState) {
            is UiState.Loading -> {}
            is UiState.Error -> {
                item {
                    Text(alertsState.message, color = CoralCrimson)
                }
            }
            is UiState.Success -> {
                if (alertsState.data.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = NeonCyan)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    "No floor alerts configured. Tap New Alert to track Genesis Nebula or Cyber Sentinels.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(alertsState.data, key = { it.id }) { alert ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(alert.collectionName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "Notify when floor is ${alert.condition} ${alert.targetFloorEth} ETH",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NeonCyan
                                    )
                                }
                                Switch(
                                    checked = alert.active,
                                    onCheckedChange = { onToggleAlert(alert, it) },
                                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = NeonCyan)
                                )
                                IconButton(onClick = { onDeleteAlert(alert.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete alert", tint = CoralCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAlertDialog) {
        var selectedCollection by remember { mutableStateOf(NovaCatalog.topCollections.first().name) }
        var targetFloorText by remember { mutableStateOf("1.10") }
        var condition by remember { mutableStateOf("BELOW") }

        AlertDialog(
            onDismissRequest = { showAddAlertDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Create Floor Price Alert", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Collection", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NovaCatalog.topCollections.forEach { col ->
                            FilterChip(
                                selected = selectedCollection == col.name,
                                onClick = { selectedCollection = col.name },
                                label = { Text("${col.name} (${col.floorEth} ETH)") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BELOW", "ABOVE").forEach { cond ->
                            FilterChip(
                                selected = condition == cond,
                                onClick = { condition = cond },
                                label = { Text(cond) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = targetFloorText,
                        onValueChange = { targetFloorText = it },
                        label = { Text("Target Floor (ETH)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val floor = targetFloorText.toDoubleOrNull() ?: 1.0
                        onAddAlert(selectedCollection, floor, condition)
                        showAddAlertDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid)
                ) {
                    Text("Save Alert")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlertDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MarketKpiCard(
    label: String,
    value: String,
    delta: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(delta, style = MaterialTheme.typography.labelSmall, color = accent)
        }
    }
}
