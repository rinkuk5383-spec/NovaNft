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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.model.ActiveStake
import com.example.data.model.NftItem
import com.example.data.model.StakePool
import com.example.data.model.UserProfile
import com.example.ui.components.ChainBadge
import com.example.ui.components.NftArtworkImage
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NovaPillGradient
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StakeScreen(
    profile: UserProfile?,
    ownedNfts: List<NftItem>,
    stakes: List<ActiveStake>,
    stake30dDailyYieldPercent: Double = 5.0,
    isBusy: Boolean,
    onStakeInPool: (UserProfile, StakePool, assetType: String, assetLabel: String, novaAmount: Long, durationDays: Int, stakedValueUsdt: Double, nftId: String) -> Unit,
    onClaimRewards: (UserProfile, String) -> Unit,
    onUnstake: (UserProfile, String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPool by remember { mutableStateOf<StakePool?>(null) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val activeStakes = remember(stakes) { stakes.filter { it.status == "ACTIVE" } }
    val activelyStakedNftIds = remember(activeStakes) {
        activeStakes.filter { it.assetType == "NFT" && it.nftId.isNotBlank() }.map { it.nftId }.toSet()
    }
    val activelyStakedNftLabels = remember(activeStakes) {
        activeStakes.filter { it.assetType == "NFT" }.map { it.assetLabel.lowercase() }.toSet()
    }
    val totalDailyUsdt = remember(activeStakes) { activeStakes.sumOf { it.dailyYieldUsdt() } }

    val filteredPools = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        NovaVaultFeaturesStore.curatedStakePools.filter { pool ->
            q.isBlank() ||
                pool.name.lowercase().contains(q) ||
                pool.collectionTag.lowercase().contains(q) ||
                "${pool.durationDays}d".contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_novanft_foreground),
                        contentDescription = "AetherNFT Logo",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("30-Day Staking", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text(
                            "Stake for 30 days & earn ${"%.1f".format(stake30dDailyYieldPercent)}% USDT / day",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidMint
                        )
                    }
                }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "${"%,.2f".format(profile?.usdcBalance ?: 0.0)} USDT",
                        style = MaterialTheme.typography.labelLarge,
                        color = AcidMint,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 30-Day 5%/Day Highlight Banner
        item {
            Surface(
                color = AcidMint.copy(alpha = 0.12f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AcidMint.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .testTag("stake_30d_daily_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AcidMint.copy(alpha = 0.2f))
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AcidMint, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "30-Day Stake: ${"%.1f".format(stake30dDailyYieldPercent)}% USDT / Day + Auto-Sell",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcidMint
                        )
                        Text(
                            text = "Stake an owned NFT for 30 days to earn +${"%.1f".format(stake30dDailyYieldPercent)}% daily USDT (${"%.0f".format(stake30dDailyYieldPercent * 30.0)}% in 30 days). After 30 days, your staked NFT is automatically sold and its full amount is credited directly to your wallet.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Overview Stats Card
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("ACTIVE VAULTS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("${activeStakes.size}", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("DAILY YIELD", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                "+$${"%.2f".format(totalDailyUsdt)}/d",
                                style = MaterialTheme.typography.headlineSmall,
                                color = NeonCyan
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("EARNINGS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                "$${"%.2f".format(profile?.totalWithdrawableEarningsUsdt ?: 0.0)}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = AcidMint
                            )
                        }
                    }
                    Text(
                        text = "Owned NFTs: ${ownedNfts.size} • Choose 30+ Days to earn ${"%.1f".format(stake30dDailyYieldPercent)}% USDT every 24 hours.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Sub-tab switcher
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("Staking Plans" to 0, "My Vaults (${activeStakes.size})" to 1).forEach { (title, idx) ->
                    val selected = selectedSubTab == idx
                    Surface(
                        color = if (selected) ObsidianElevated else ObsidianCard,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .border(
                                width = 1.dp,
                                color = if (selected) NeonCyan else ObsidianBorder,
                                shape = RoundedCornerShape(24.dp)
                            )
                            .clickable { selectedSubTab = idx }
                            .testTag("stake_subtab_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) NeonCyan else TextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (selectedSubTab == 0) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search staking plans — 30D / 60D / 90D", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stake_search_input")
                )
            }

            items(filteredPools, key = { it.id }) { pool ->
                val is30dEligible = pool.durationDays >= 30
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (pool.durationDays == 30) AcidMint.copy(alpha = 0.65f) else ObsidianBorder,
                            shape = RoundedCornerShape(18.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NftArtworkImage(
                                mediaResKey = pool.mediaResKey,
                                localMediaUri = null,
                                mediaType = "IMAGE",
                                contentDescription = pool.name,
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(pool.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pool.collectionTag, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ChainBadge("USDT")
                                    Surface(
                                        color = if (is30dEligible) AcidMint.copy(alpha = 0.16f) else ObsidianElevated,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (is30dEligible) {
                                                "${pool.durationDays}D • ${"%.1f".format(stake30dDailyYieldPercent)}%/Day"
                                            } else {
                                                "${pool.durationDays}D Cycle"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (is30dEligible) AcidMint else TextPrimary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("DAILY RETURN", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = if (is30dEligible) {
                                        "${"%.1f".format(stake30dDailyYieldPercent)}% USDT / Day (${"%.0f".format(stake30dDailyYieldPercent * pool.durationDays)}% Total)"
                                    } else {
                                        pool.rewardRateLabel
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AcidMint
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("ASSET", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("NFT or USDT", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(NovaPillGradient)
                                .clickable(enabled = !isBusy && profile != null) {
                                    selectedPool = pool
                                }
                                .testTag("stake_pool_button_${pool.id}")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (is30dEligible) {
                                        "Stake ${pool.durationDays}D (${"%.1f".format(stake30dDailyYieldPercent)}%/Day)"
                                    } else {
                                        "Stake Now"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ObsidianVoid
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (stakes.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No Staked Positions Yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Stake an owned NFT or USDT for 30 days to earn ${"%.1f".format(stake30dDailyYieldPercent)}% USDT every single day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(stakes, key = { it.id }) { stake ->
                    val isActive = stake.status == "ACTIVE"
                    val isAutoSold = stake.status == "AUTO_SOLD"
                    val isAutoSellNft = stake.isAutoSellNftStake()
                    val hasDailyUsdt = stake.dailyYieldPercent > 0.0 && stake.stakedValueUsdt > 0.0
                    val claimableDays = stake.claimableDays(nowMillis)
                    val claimableUsdt = stake.claimableUsdt(nowMillis)
                    val nextWaitMs = stake.nextClaimRemainingMillis(nowMillis)
                    val maturityWaitMs = stake.remainingMaturityMillis(nowMillis)
                    val progress = if (stake.durationDays > 0) {
                        val effectiveDays = if (isAutoSold) stake.durationDays else maxOf(stake.daysClaimed, stake.elapsedFullDays(nowMillis))
                        (effectiveDays.toFloat() / stake.durationDays.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = when {
                                    isAutoSold -> NeonCyan.copy(alpha = 0.65f)
                                    isActive && hasDailyUsdt -> AcidMint.copy(alpha = 0.55f)
                                    isActive -> NeonCyan.copy(alpha = 0.45f)
                                    else -> ObsidianBorder
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stake.poolName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${stake.assetLabel} • ${stake.durationDays}D Plan",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Surface(
                                    color = when {
                                        isAutoSold -> NeonCyan.copy(alpha = 0.18f)
                                        isActive -> AcidMint.copy(alpha = 0.16f)
                                        else -> ObsidianElevated
                                    },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = when {
                                            isAutoSold -> "AUTO-SOLD"
                                            isActive -> "ACTIVE"
                                            else -> "UNSTAKED"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isAutoSold -> NeonCyan
                                            isActive -> AcidMint
                                            else -> TextMuted
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (hasDailyUsdt) {
                                Surface(
                                    color = ObsidianElevated,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Staked: ${"%,.2f".format(stake.stakedValueUsdt)} USDT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                            Text(
                                                "${"%.1f".format(stake.dailyYieldPercent)}%/Day • +${"%,.2f".format(stake.dailyYieldUsdt())} USDT/d",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AcidMint
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { progress },
                                            color = if (isAutoSold) NeonCyan else AcidMint,
                                            trackColor = ObsidianCard,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "Days Claimed: ${stake.daysClaimed} / ${stake.durationDays}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                            Text(
                                                "Earned: +${"%,.2f".format(stake.claimedUsdtTotal)} USDT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = NeonCyan
                                            )
                                        }
                                        if (isActive && isAutoSellNft) {
                                            Text(
                                                text = if (stake.isMatured(nowMillis)) {
                                                    "30D Complete • Auto-selling NFT & crediting wallet..."
                                                } else {
                                                    "Auto-Sell NFT to Wallet in ${formatMaturityWait(maturityWaitMs)} (+${"%,.2f".format(stake.stakedValueUsdt)} USDT)"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AmberGold
                                            )
                                        } else if (isAutoSold) {
                                            Text(
                                                text = "Auto-Sold after ${stake.durationDays} Days • +${"%,.2f".format(stake.autoSoldAmountUsdt)} USDT credited to your wallet!",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AcidMint
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = when {
                                        isAutoSold -> "Auto-Sold after ${stake.durationDays} Days • Credited to your wallet"
                                        isActive -> "Active Collector Vault • 0% Lock Fee"
                                        else -> "Returned to your wallet"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isActive || isAutoSold) AcidMint else TextMuted
                                )
                            }

                            if (isActive && profile != null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (hasDailyUsdt) {
                                        Button(
                                            onClick = { onClaimRewards(profile, stake.id) },
                                            enabled = !isBusy && claimableDays > 0,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (claimableDays > 0) AcidMint else ObsidianElevated,
                                                contentColor = if (claimableDays > 0) ObsidianVoid else AmberGold
                                            ),
                                            shape = RoundedCornerShape(22.dp),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .height(44.dp)
                                                .testTag("claim_stake_${stake.id}")
                                        ) {
                                            Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = when {
                                                    claimableDays > 0 -> "Claim +${"%,.2f".format(claimableUsdt)} USDT"
                                                    stake.daysClaimed >= stake.durationDays -> "30D Complete"
                                                    else -> "Next in ${formatStakeWait(nextWaitMs)}"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onUnstake(profile, stake.id) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .weight(0.9f)
                                            .height(44.dp)
                                            .testTag("unstake_${stake.id}")
                                    ) {
                                        Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = CoralCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text("Unstake", color = CoralCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPool?.let { pool ->
        val availableNfts = remember(ownedNfts, activelyStakedNftIds, activelyStakedNftLabels) {
            ownedNfts.filterNot { nft ->
                nft.id in activelyStakedNftIds || "nft: ${nft.title.lowercase()}" in activelyStakedNftLabels
            }
        }
        var chosenNft by remember(pool, availableNfts) { mutableStateOf(availableNfts.firstOrNull()) }
        var useUsdtBalanceStake by remember(pool, availableNfts) { mutableStateOf(availableNfts.isEmpty()) }
        var usdtStakeInput by remember(pool) { mutableStateOf("100") }
        var customDaysText by remember(pool) { mutableStateOf(pool.durationDays.coerceAtLeast(30).toString()) }
        val parsedDays = customDaysText.toIntOrNull()?.coerceAtLeast(1) ?: 0
        val parsedUsdtAmount = usdtStakeInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val effectiveStakeValue = if (useUsdtBalanceStake) parsedUsdtAmount else (chosenNft?.priceCrypto ?: 0.0)
        val is30dQualified = parsedDays >= 30 && effectiveStakeValue > 0.0
        val previewDailyUsdt = if (is30dQualified) effectiveStakeValue * (stake30dDailyYieldPercent / 100.0) else 0.0
        val previewTotalUsdt = previewDailyUsdt * parsedDays
        val hasEnoughUsdt = !useUsdtBalanceStake || (parsedUsdtAmount >= 10.0 && parsedUsdtAmount <= (profile?.usdcBalance ?: 0.0))

        ModalBottomSheet(
            onDismissRequest = { selectedPool = null },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Stake • ${pool.name}", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    "Stake for 30 days or more to earn ${"%.1f".format(stake30dDailyYieldPercent)}% USDT per day (${"%.0f".format(stake30dDailyYieldPercent * 30.0)}% in 30 days).",
                    style = MaterialTheme.typography.bodySmall,
                    color = AcidMint
                )

                Text("Choose Staking Duration (30D+ = ${"%.1f".format(stake30dDailyYieldPercent)}%/Day)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(30, 60, 90, 180, 365, 7, 15)) { days ->
                        val isYieldPlan = days >= 30
                        FilterChip(
                            selected = parsedDays == days,
                            onClick = { customDaysText = days.toString() },
                            label = {
                                Text(if (isYieldPlan) "${days}D (${"%.0f".format(stake30dDailyYieldPercent)}%/d)" else "${days}D")
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (isYieldPlan) AcidMint.copy(alpha = 0.22f) else NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = if (isYieldPlan) AcidMint else NeonCyan,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = customDaysText,
                    onValueChange = { customDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Staking Days (Min 30D for ${"%.1f".format(stake30dDailyYieldPercent)}%/Day) *") },
                    placeholder = { Text("30") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stake_custom_days_input")
                )

                Text("Select Stake Asset", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Surface(
                    color = if (useUsdtBalanceStake) ObsidianElevated else ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (useUsdtBalanceStake) AcidMint else ObsidianBorder, RoundedCornerShape(12.dp))
                        .clickable { useUsdtBalanceStake = true }
                        .testTag("stake_usdt_mode_option")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("USDT Balance Stake (${"%.1f".format(stake30dDailyYieldPercent)}%/Day)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Available: ${"%,.2f".format(profile?.usdcBalance ?: 0.0)} USDT (Min 10 USDT)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            if (useUsdtBalanceStake) {
                                Text("Selected", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AcidMint)
                            }
                        }
                        if (useUsdtBalanceStake) {
                            OutlinedTextField(
                                value = usdtStakeInput,
                                onValueChange = { usdtStakeInput = it.filter { ch -> ch.isDigit() || ch == '.' }.take(10) },
                                label = { Text("USDT Amount to Stake *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("stake_usdt_amount_input")
                            )
                        }
                    }
                }

                if (ownedNfts.isNotEmpty()) {
                    Text(
                        "Or Stake Owned NFT (${availableNfts.size} ready • Auto-Sells after 30D)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    ownedNfts.forEach { nft ->
                        val isAlreadyStaked = nft.id in activelyStakedNftIds || "nft: ${nft.title.lowercase()}" in activelyStakedNftLabels
                        val isSelected = !useUsdtBalanceStake && !isAlreadyStaked && chosenNft?.id == nft.id
                        Surface(
                            color = if (isSelected) ObsidianElevated else ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (isSelected) NeonCyan else if (isAlreadyStaked) AmberGold.copy(alpha = 0.45f) else ObsidianBorder,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable(enabled = !isAlreadyStaked) {
                                    chosenNft = nft
                                    useUsdtBalanceStake = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                NftArtworkImage(
                                    mediaResKey = nft.mediaResKey,
                                    localMediaUri = nft.localMediaUri,
                                    mediaType = nft.mediaType,
                                    contentDescription = nft.title,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(nft.title, style = MaterialTheme.typography.titleSmall, color = if (isAlreadyStaked) TextMuted else TextPrimary)
                                    Text(
                                        "${nft.collectionName} • ${"%,.2f".format(nft.priceCrypto)} USDT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (isAlreadyStaked) {
                                    Text("Staked", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AmberGold)
                                } else if (isSelected) {
                                    Text("Selected", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                        }
                    }
                }

                // Live Payout Preview Card
                Surface(
                    color = if (is30dQualified) AcidMint.copy(alpha = 0.12f) else ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (is30dQualified) AcidMint.copy(alpha = 0.55f) else ObsidianBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (is30dQualified) {
                            Text(
                                text = "Daily Earning (${"%.1f".format(stake30dDailyYieldPercent)}%): +${"%,.2f".format(previewDailyUsdt)} USDT / Day",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcidMint
                            )
                            Text(
                                text = if (!useUsdtBalanceStake) {
                                    "After $parsedDays Days: NFT auto-sells (+${"%,.2f".format(effectiveStakeValue)} USDT) + Yield (+${"%,.2f".format(previewTotalUsdt)} USDT) = +${"%,.2f".format(effectiveStakeValue + previewTotalUsdt)} USDT credited to your wallet!"
                                } else {
                                    "${parsedDays}-Day Total Return: +${"%,.2f".format(previewTotalUsdt)} USDT into Withdrawable Earnings"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        } else {
                            Text(
                                text = "Select 30+ Days to unlock ${"%.1f".format(stake30dDailyYieldPercent)}% daily USDT yield & automatic NFT sale.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (profile != null && parsedDays >= 1 && hasEnoughUsdt) {
                            val assetType = if (useUsdtBalanceStake) "USDT" else "NFT"
                            val targetNft = if (!useUsdtBalanceStake) chosenNft else null
                            val label = if (targetNft != null) {
                                "NFT: ${targetNft.title}"
                            } else {
                                "USDT Vault (${"%,.2f".format(parsedUsdtAmount)} USDT)"
                            }
                            onStakeInPool(profile, pool, assetType, label, 0L, parsedDays, effectiveStakeValue, targetNft?.id.orEmpty())
                            selectedPool = null
                            selectedSubTab = 1
                        }
                    },
                    enabled = parsedDays >= 1 && !isBusy && hasEnoughUsdt && (useUsdtBalanceStake || chosenNft != null),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_stake_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NovaPillGradient, RoundedCornerShape(26.dp))
                    ) {
                        Text(
                            text = when {
                                parsedDays < 1 -> "Enter Valid Days"
                                !hasEnoughUsdt -> "Min 10 USDT / Check Balance"
                                is30dQualified && !useUsdtBalanceStake -> "Confirm Stake (${parsedDays}D • Auto-Sell + ${"%.0f".format(stake30dDailyYieldPercent)}%/d)"
                                is30dQualified -> "Confirm Stake ($parsedDays Days • ${"%.1f".format(stake30dDailyYieldPercent)}%/Day)"
                                else -> "Confirm Stake ($parsedDays Days)"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianVoid
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

private fun formatStakeWait(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(1L)
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
}

private fun formatMaturityWait(ms: Long): String {
    if (ms <= 0L) return "Ready"
    val totalHours = (ms / 3_600_000L)
    val days = totalHours / 24L
    val hours = totalHours % 24L
    return when {
        days > 0L -> "${days}d ${hours}h"
        hours > 0L -> "${hours}h"
        else -> "${((ms / 60_000L).coerceAtLeast(1L))}m"
    }
}
