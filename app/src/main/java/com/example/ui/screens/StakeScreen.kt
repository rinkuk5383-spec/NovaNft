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
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StakeScreen(
    profile: UserProfile?,
    ownedNfts: List<NftItem>,
    stakes: List<ActiveStake>,
    isBusy: Boolean,
    onStakeInPool: (UserProfile, StakePool, assetType: String, assetLabel: String, novaAmount: Long, durationDays: Int) -> Unit,
    onClaimRewards: (UserProfile, String) -> Unit,
    onUnstake: (UserProfile, String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPool by remember { mutableStateOf<StakePool?>(null) }

    val activeStakes = remember(stakes) { stakes.filter { it.status == "ACTIVE" } }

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
                        contentDescription = "LunaNFT Logo",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Unlimited Staking", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Stake unlimited times for any number of days", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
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

        // Overview Banner Card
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
                            Text("OWNED NFTS", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("${ownedNfts.size}", style = MaterialTheme.typography.headlineSmall, color = NeonCyan)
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
                        text = "Unlimited Staking is enabled: stake as many times as you want and choose any number of days with zero lock fees.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcidMint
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
                listOf("NFT Vaults" to 0, "My Vaults (${activeStakes.size})" to 1).forEach { (title, idx) ->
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
                    placeholder = { Text("Search NFT vaults — name or 7D/30D", color = TextMuted) },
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
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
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
                                        color = ObsidianElevated,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            "${pool.durationDays}D Cycle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextPrimary,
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
                                Text("VAULT PERK", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(pool.rewardRateLabel, style = MaterialTheme.typography.titleSmall, color = AcidMint)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("ENTRY", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("1 Owned NFT", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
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
                                    "Vault NFT",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ObsidianVoid
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val nftVaults = stakes.filter { it.assetType == "NFT" || !it.assetLabel.contains("LUNA", ignoreCase = true) }
            if (nftVaults.isEmpty()) {
                item {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("No Vaulted NFTs Yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Vault any of your owned NFTs for VIP collector access and priority drops. Unvault anytime to trade in USDT.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(nftVaults, key = { it.id }) { stake ->
                    val isActive = stake.status == "ACTIVE"
                    val cleanPoolName = stake.poolName
                        .replace("LUNA", "NFT", ignoreCase = true)
                        .replace("Solana", "VIP", ignoreCase = true)
                        .replace("Polygon", "USDT", ignoreCase = true)
                    val cleanAsset = stake.assetLabel
                        .replace("LUNA", "NFT", ignoreCase = true)
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isActive) NeonCyan.copy(alpha = 0.45f) else ObsidianBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cleanPoolName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "$cleanAsset • USDT Verified • ${stake.durationDays}D",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Surface(
                                    color = if (isActive) AcidMint.copy(alpha = 0.16f) else ObsidianElevated,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isActive) "VAULTED" else "UNVAULTED",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) AcidMint else TextMuted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (isActive) "Active NFT Vault • 0% Lock Fee • Ready to Unvault Anytime" else "Returned to your Assets wallet",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isActive) AcidMint else TextMuted
                            )

                            if (isActive && profile != null) {
                                OutlinedButton(
                                    onClick = { onUnstake(profile, stake.id) },
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .testTag("unstake_${stake.id}")
                                ) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = CoralCrimson, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Unvault NFT", color = CoralCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPool?.let { pool ->
        var chosenNft by remember(pool, ownedNfts) { mutableStateOf(ownedNfts.firstOrNull()) }
        var useFlexibleStake by remember(pool, ownedNfts) { mutableStateOf(ownedNfts.isEmpty()) }
        var customDaysText by remember(pool) { mutableStateOf(pool.durationDays.toString()) }
        val parsedDays = customDaysText.toIntOrNull()?.coerceAtLeast(1) ?: 0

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
                Text("Unlimited Stake • ${pool.name}", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    "Unlimited times & unlimited custom days • Zero lock fees, unstake anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AcidMint
                )

                Text("Choose Staking Duration (Days — Unlimited)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(1, 7, 15, 30, 90, 180, 365)) { days ->
                        FilterChip(
                            selected = parsedDays == days,
                            onClick = { customDaysText = days.toString() },
                            label = { Text("${days}D") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan,
                                containerColor = ObsidianCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = customDaysText,
                    onValueChange = { customDaysText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Custom Number of Days *") },
                    placeholder = { Text("Enter any days (e.g. 1, 10, 45, 365)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stake_custom_days_input")
                )

                Text("Select Stake Mode", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Surface(
                    color = if (useFlexibleStake) ObsidianElevated else ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, if (useFlexibleStake) AcidMint else ObsidianBorder, RoundedCornerShape(12.dp))
                        .clickable { useFlexibleStake = true }
                        .testTag("stake_flexible_mode_option")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unlimited Flexible Collector Stake", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Stake unlimited times without locking an NFT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        if (useFlexibleStake) {
                            Text("Selected", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AcidMint)
                        }
                    }
                }

                if (ownedNfts.isNotEmpty()) {
                    Text(
                        "Or Stake Any Owned NFT (${ownedNfts.size} available)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    ownedNfts.forEach { nft ->
                        val isSelected = !useFlexibleStake && chosenNft?.id == nft.id
                        Surface(
                            color = if (isSelected) ObsidianElevated else ObsidianCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (isSelected) NeonCyan else ObsidianBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    chosenNft = nft
                                    useFlexibleStake = false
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
                                    Text(nft.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        "${nft.collectionName} • ${"%,.0f".format(nft.priceCrypto)} USDT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                if (isSelected) {
                                    Text("Selected", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (profile != null && parsedDays >= 1) {
                            val label = if (!useFlexibleStake && chosenNft != null) {
                                "NFT: ${chosenNft!!.title}"
                            } else {
                                "Flexible Vault (${parsedDays}D)"
                            }
                            onStakeInPool(profile, pool, "NFT", label, 0L, parsedDays)
                            selectedPool = null
                            selectedSubTab = 1
                        }
                    },
                    enabled = parsedDays >= 1 && !isBusy && (useFlexibleStake || chosenNft != null),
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
                            text = if (parsedDays >= 1) "Confirm Stake ($parsedDays Days)" else "Enter Valid Days",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ObsidianVoid
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}
