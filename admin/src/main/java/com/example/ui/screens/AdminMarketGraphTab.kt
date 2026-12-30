package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NftGraphOverride
import com.example.data.model.NftItem
import com.example.data.model.NovaCatalog
import com.example.ui.components.LunaProCandlestickChart
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun AdminMarketGraphTab(
    liveNfts: List<NftItem>,
    graphOverrides: Map<String, NftGraphOverride> = emptyMap(),
    globalGraphBiasPercent: Float = 0f,
    onSetNftGraphTrend: (assetKey: String, trendPercent: Float, manualMode: Boolean) -> Unit = { _, _, _ -> },
    onSetGlobalGraphTrend: (Float) -> Unit = {},
    onResetAllGraphsToAuto: () -> Unit = {},
    onOpenCreateNft: () -> Unit,
    onEditNftPrice: (NftItem) -> Unit,
    onApplyDirectPriceChange: (nft: NftItem, newPriceUsdt: Double) -> Unit = { _, _ -> }
) {
    val allTrackableNfts = remember(liveNfts) {
        val existingIds = liveNfts.map { it.id }.toSet()
        liveNfts + NovaCatalog.showcaseNfts.filterNot { it.id in existingIds }
    }

    var selectedAssetId by remember(allTrackableNfts) {
        mutableStateOf(allTrackableNfts.firstOrNull()?.id ?: "LUNA_INDEX")
    }

    val selectedNft = remember(allTrackableNfts, selectedAssetId) {
        allTrackableNfts.firstOrNull { it.id == selectedAssetId }
    }

    val chartSeed = selectedNft?.id ?: "luna_market_index"
    val existingOverride = graphOverrides[chartSeed]
    var manualControlEnabled by remember(chartSeed, existingOverride) {
        mutableStateOf(existingOverride?.manualMode ?: false)
    }
    var trendSlider by remember(chartSeed, existingOverride, globalGraphBiasPercent) {
        mutableFloatStateOf(
            if (existingOverride?.manualMode == true) existingOverride.trendPercent else globalGraphBiasPercent
        )
    }

    val marketAvgUsdt = remember(allTrackableNfts) {
        if (allTrackableNfts.isEmpty()) 120.0 else allTrackableNfts.map { it.priceCrypto }.average()
    }
    val floorUsdt = remember(allTrackableNfts) {
        allTrackableNfts.minOfOrNull { it.priceCrypto } ?: 0.0
    }
    val totalListedValueUsdt = remember(allTrackableNfts) {
        allTrackableNfts.filter { it.listed }.sumOf { it.priceCrypto }
    }
    val customerHeldNfts = remember(liveNfts) {
        liveNfts.filter { !it.showcaseOnly && it.ownerName != "LunaNFT Marketplace" && it.ownerName != "AetherNFT Marketplace" }
    }

    val activePreviewTrend = if (manualControlEnabled) trendSlider else globalGraphBiasPercent

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_market_graph_tab")
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, tint = AcidMint, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Live NFT Market Graph", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text("100% Up / Down Admin Control • USDT", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }
                Button(
                    onClick = onOpenCreateNft,
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_graph_add_nft_button")
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add NFT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Asset Selector Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val isIndex = selectedAssetId == "LUNA_INDEX"
                    FilterChip(
                        selected = isIndex,
                        onClick = { selectedAssetId = "LUNA_INDEX" },
                        label = { Text("AETHERNFT INDEX") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AcidMint.copy(alpha = 0.22f),
                            selectedLabelColor = AcidMint,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
                items(allTrackableNfts, key = { it.id }) { nft ->
                    val selected = selectedAssetId == nft.id
                    val ov = graphOverrides[nft.id]
                    val suffix = if (ov?.manualMode == true) {
                        " (${if (ov.trendPercent >= 0f) "+" else ""}${ov.trendPercent.roundToInt()}%)"
                    } else {
                        " (${"%.0f".format(nft.priceCrypto)})"
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { selectedAssetId = nft.id },
                        label = {
                            Text(
                                text = "${nft.title.take(16)}$suffix",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }
        }

        // Pro Binance-Style Candlestick Chart (reflects live slider immediately!)
        item {
            val chartSymbol = selectedNft?.let { "${it.title.take(16)} / USDT" } ?: "AETHERNFT INDEX / USDT"
            val chartPrice = selectedNft?.priceCrypto ?: marketAvgUsdt
            LunaProCandlestickChart(
                assetSymbol = chartSymbol,
                currentPriceUsdt = chartPrice,
                seedKey = chartSeed,
                defaultTimeframe = "1H",
                showHeaderStats = true,
                overrideTrendPercent = activePreviewTrend,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_live_candlestick_chart")
            )
        }

        // 100% UP / DOWN ADMIN GRAPH CONTROLLER CARD
        item {
            val trendInt = trendSlider.roundToInt()
            val accentColor = when {
                !manualControlEnabled -> NeonCyan
                trendInt > 0 -> AcidMint
                trendInt < 0 -> CoralCrimson
                else -> AmberGold
            }
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "100% Graph Direction Control",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (manualControlEnabled) {
                                    "Manual Override: ${if (trendInt >= 0) "+" else ""}$trendInt% (${if (trendInt >= 0) "PUMP UP" else "DUMP DOWN"})"
                                } else {
                                    "Mode: Automatic Market Graph (Toggle ON for 100% control)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor
                            )
                        }
                        Switch(
                            checked = manualControlEnabled,
                            onCheckedChange = { enabled ->
                                manualControlEnabled = enabled
                                onSetNftGraphTrend(chartSeed, if (enabled) trendSlider else 0f, enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = accentColor,
                                uncheckedTrackColor = ObsidianElevated
                            ),
                            modifier = Modifier.testTag("admin_graph_manual_switch")
                        )
                    }

                    // -100% to +100% Slider
                    Slider(
                        value = trendSlider,
                        onValueChange = { value ->
                            trendSlider = value
                            manualControlEnabled = true
                        },
                        onValueChangeFinished = {
                            onSetNftGraphTrend(chartSeed, trendSlider.roundToInt().toFloat(), true)
                        },
                        valueRange = -100f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = ObsidianElevated
                        ),
                        modifier = Modifier.testTag("admin_graph_trend_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("-100% DOWN", style = MaterialTheme.typography.labelSmall, color = CoralCrimson, fontWeight = FontWeight.Bold)
                        Text("0% AUTO", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("+100% UP", style = MaterialTheme.typography.labelSmall, color = AcidMint, fontWeight = FontWeight.Bold)
                    }

                    // Quick 1-Tap Pump/Dump Preset Buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(-100f, -50f, -25f, 0f, 25f, 50f, 100f).forEach { preset ->
                            val isNeg = preset < 0f
                            val isZero = preset == 0f
                            val btnColor = when {
                                isZero -> NeonCyan
                                isNeg -> CoralCrimson
                                else -> AcidMint
                            }
                            Surface(
                                color = btnColor.copy(alpha = if (manualControlEnabled && trendInt == preset.toInt()) 0.30f else 0.12f),
                                shape = RoundedCornerShape(8.dp),
                                onClick = {
                                    if (isZero) {
                                        manualControlEnabled = false
                                        trendSlider = 0f
                                        onSetNftGraphTrend(chartSeed, 0f, false)
                                    } else {
                                        manualControlEnabled = true
                                        trendSlider = preset
                                        onSetNftGraphTrend(chartSeed, preset, true)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, btnColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .testTag("admin_graph_preset_${preset.toInt()}")
                            ) {
                                Text(
                                    text = when {
                                        isZero -> "Auto"
                                        preset > 0f -> "+${preset.toInt()}%"
                                        else -> "${preset.toInt()}%"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = btnColor,
                                    maxLines = 1,
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                                )
                            }
                        }
                    }

                    // Apply to real USDT Price + Apply Global Trend buttons
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (selectedNft != null) {
                            val projectedPrice = (selectedNft.priceCrypto * (1.0 + trendSlider / 100.0)).coerceAtLeast(1.0)
                            Button(
                                onClick = {
                                    onSetNftGraphTrend(chartSeed, trendSlider.roundToInt().toFloat(), true)
                                    onApplyDirectPriceChange(selectedNft, kotlin.math.round(projectedPrice * 100.0) / 100.0)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (trendSlider >= 0f) AcidMint else CoralCrimson,
                                    contentColor = ObsidianVoid
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("admin_apply_graph_to_price_button")
                            ) {
                                Icon(
                                    if (trendSlider >= 0f) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Set Price ${"%,.0f".format(projectedPrice)} USDT",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { onSetGlobalGraphTrend(trendSlider.roundToInt().toFloat()) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AutoMode, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Apply All NFTs", color = NeonCyan, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }

                    if (graphOverrides.isNotEmpty() || kotlin.math.abs(globalGraphBiasPercent) > 0.5f) {
                        OutlinedButton(
                            onClick = {
                                manualControlEnabled = false
                                trendSlider = 0f
                                onResetAllGraphsToAuto()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = AmberGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset All Graphs to Auto Mode", color = AmberGold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Selected NFT Control Strip
        if (selectedNft != null) {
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(selectedNft.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text(
                                text = "Owner: ${selectedNft.ownerName} • ${if (selectedNft.listed) "LISTED" else "VAULTED"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold
                            )
                            Text(
                                text = "${selectedNft.collectionName} • ${selectedNft.rarity} • USDT",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        OutlinedButton(
                            onClick = { onEditNftPrice(selectedNft) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = AcidMint, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit USDT", color = AcidMint, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Live Marketplace Telemetry Strip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("FLOOR PRICE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${"%,.0f".format(floorUsdt)} USDT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AcidMint)
                    }
                }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("LISTED CAP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${"%,.0f".format(totalListedValueUsdt)} USDT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NeonCyan)
                    }
                }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("USER OWNED", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text("${customerHeldNfts.size} NFTs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AmberGold)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminNftGraphSheet(
    nft: NftItem,
    currentOverride: NftGraphOverride? = null,
    onSetNftGraphTrend: (assetKey: String, trendPercent: Float, manualMode: Boolean) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit
) {
    var manual by remember(nft.id, currentOverride) { mutableStateOf(currentOverride?.manualMode ?: false) }
    var trend by remember(nft.id, currentOverride) { mutableFloatStateOf(currentOverride?.trendPercent ?: 0f) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("admin_graph_sheet_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = NeonCyan
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${nft.title} — Live Market Graph",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = "Owner: ${nft.ownerName} • Listed: ${if (nft.listed) "YES" else "NO"} • ${"%,.2f".format(nft.priceCrypto)} USDT",
                style = MaterialTheme.typography.labelMedium,
                color = AmberGold
            )
            LunaProCandlestickChart(
                assetSymbol = "${nft.title.take(18)} / USDT",
                currentPriceUsdt = nft.priceCrypto,
                seedKey = nft.id,
                defaultTimeframe = "1H",
                showHeaderStats = true,
                overrideTrendPercent = if (manual) trend else null,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (manual) "Admin Graph Control: ${if (trend >= 0f) "+" else ""}${trend.roundToInt()}%" else "Graph Mode: Automatic",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!manual) NeonCyan else if (trend >= 0f) AcidMint else CoralCrimson
                )
                Switch(
                    checked = manual,
                    onCheckedChange = {
                        manual = it
                        onSetNftGraphTrend(nft.id, if (it) trend else 0f, it)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = AcidMint)
                )
            }
            Slider(
                value = trend,
                onValueChange = {
                    trend = it
                    manual = true
                },
                onValueChangeFinished = {
                    onSetNftGraphTrend(nft.id, trend.roundToInt().toFloat(), true)
                },
                valueRange = -100f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = if (trend >= 0f) AcidMint else CoralCrimson,
                    activeTrackColor = if (trend >= 0f) AcidMint else CoralCrimson
                )
            )
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
