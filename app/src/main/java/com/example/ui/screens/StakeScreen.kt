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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StakeScreen(
    profile: UserProfile?,
    ownedNfts: List<NftItem>,
    stakes: List<ActiveStake>,
    isBusy: Boolean,
    onStakeInPool: (UserProfile, StakePool, assetType: String, assetLabel: String, novaAmount: Long) -> Unit,
    onClaimRewards: (UserProfile, String) -> Unit,
    onUnstake: (UserProfile, String) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPool by remember { mutableStateOf<StakePool?>(null) }

    val activeStakes = remember(stakes) { stakes.filter { it.status == "ACTIVE" } }
    val totalStakedNova = remember(activeStakes) { activeStakes.sumOf { it.stakedNovaAmount } }
    val totalClaimedNova = remember(stakes) { stakes.sumOf { it.claimedNovaTotal } }

    val filteredPools = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        NovaVaultFeaturesStore.curatedStakePools.filter { pool ->
            q.isBlank() ||
                pool.name.lowercase().contains(q) ||
                pool.chain.lowercase().contains(q) ||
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
                        Text("Earn & Stake", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("NFT & LUNA Loyalty Vaults", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "${profile?.novaPoints ?: 0} LUNA",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberGold,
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
                            Text("STAKED LUNA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("$totalStakedNova", style = MaterialTheme.typography.headlineSmall, color = NeonCyan)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CLAIMED LUNA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("+$totalClaimedNova", style = MaterialTheme.typography.headlineSmall, color = AcidMint)
                        }
                    }
                    Text(
                        text = "Loyalty vaults reward in-app LUNA points only. You can unstake anytime with zero lock fees.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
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
                listOf("Stake Pools" to 0, "My Stakes (${activeStakes.size})" to 1).forEach { (title, idx) ->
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
                    placeholder = { Text("Stake Search — pool name, chain, or 7D/30D", color = TextMuted) },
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
                                    ChainBadge(pool.chain)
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
                            Column {
                                Text("LOYALTY REWARD", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(pool.rewardRateLabel, style = MaterialTheme.typography.titleSmall, color = AcidMint)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("MIN ENTRY", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text("${pool.minNovaPoints} LUNA or 1 NFT", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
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
                                    "Stake Now",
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
                            Text("No Active Stakes Yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                "Stake your LUNA loyalty points or owned NFTs in any vault to earn bonus LUNA collector points.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(stakes, key = { it.id }) { stake ->
                    val isActive = stake.status == "ACTIVE"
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
                                    Text(stake.poolName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "${stake.assetLabel} • ${stake.chain} • ${stake.durationDays}D",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Surface(
                                    color = if (isActive) AcidMint.copy(alpha = 0.16f) else ObsidianElevated,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = stake.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) AcidMint else TextMuted,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Claimed so far: +${stake.claimedNovaTotal} LUNA (Next claim: +${stake.rewardPointsPerClaim} LUNA)",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGold
                            )

                            if (isActive && profile != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(NovaPillGradient)
                                            .clickable { onClaimRewards(profile, stake.id) }
                                            .testTag("claim_stake_${stake.id}")
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ObsidianVoid, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                "Claim +${stake.rewardPointsPerClaim} LUNA",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = ObsidianVoid
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onUnstake(profile, stake.id) },
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .height(44.dp)
                                            .testTag("unstake_${stake.id}")
                                    ) {
                                        Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = CoralCrimson, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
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
        var stakeMode by remember(pool) { mutableStateOf("NOVA") }
        var novaAmountText by remember(pool) { mutableStateOf(pool.minNovaPoints.toString()) }
        var chosenNft by remember(pool, ownedNfts) { mutableStateOf(ownedNfts.firstOrNull()) }

        ModalBottomSheet(
            onDismissRequest = { selectedPool = null },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Stake in ${pool.name}", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    "Earn ${pool.rewardRateLabel} • Zero lock fees, unstake anytime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AcidMint
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = stakeMode == "NOVA",
                        onClick = { stakeMode = "NOVA" },
                        label = { Text("Stake LUNA Points") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan
                        )
                    )
                    if (pool.supportsNftStake) {
                        FilterChip(
                            selected = stakeMode == "NFT",
                            onClick = { stakeMode = "NFT" },
                            label = { Text("Stake Owned NFT (${ownedNfts.size})") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            )
                        )
                    }
                }

                if (stakeMode == "NOVA") {
                    Text(
                        "Available: ${profile?.novaPoints ?: 0} LUNA (Minimum ${pool.minNovaPoints} LUNA)",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = novaAmountText,
                        onValueChange = { novaAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("LUNA Points to Stake") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stake_nova_amount_input")
                    )
                } else {
                    if (ownedNfts.isEmpty()) {
                        Text(
                            "You don't own any minted or purchased NFTs yet. Mint or buy an NFT first, or stake LUNA Points.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberGold
                        )
                    } else {
                        ownedNfts.take(4).forEach { nft ->
                            val isSelected = chosenNft?.id == nft.id
                            Surface(
                                color = if (isSelected) ObsidianElevated else ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, if (isSelected) NeonCyan else ObsidianBorder, RoundedCornerShape(12.dp))
                                    .clickable { chosenNft = nft }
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
                                        Text(nft.collectionName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    }
                                    if (isSelected) {
                                        Text("Selected", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (profile != null) {
                            if (stakeMode == "NOVA") {
                                val amt = novaAmountText.toLongOrNull() ?: 0L
                                if (amt > 0L) {
                                    onStakeInPool(profile, pool, "NOVA", "$amt LUNA", amt)
                                    selectedPool = null
                                    selectedSubTab = 1
                                }
                            } else {
                                val nft = chosenNft
                                if (nft != null) {
                                    onStakeInPool(profile, pool, "NFT", "NFT: ${nft.title}", 0L)
                                    selectedPool = null
                                    selectedSubTab = 1
                                }
                            }
                        }
                    },
                    enabled = stakeMode == "NOVA" || chosenNft != null,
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
                            "Confirm Stake",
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
