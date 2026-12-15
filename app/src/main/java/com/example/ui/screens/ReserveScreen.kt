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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.NovaCatalog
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
fun ReserveScreen(
    profile: UserProfile?,
    nfts: List<NftItem>,
    ownedNfts: List<NftItem> = emptyList(),
    reservations: List<NftReservation>,
    reserve24hProfitPercent: Double = 3.0,
    commissionPercent: Double = 0.0,
    lastReserveAtMillis: Long = 0L,
    lastSellAtMillis: Long = 0L,
    isBusy: Boolean,
    onReserveNft: (UserProfile, NftItem, Double) -> Unit,
    onReserveOwnedNft: (UserProfile, NftItem) -> Unit = { _, _ -> },
    onSellOwnedNft: (UserProfile, NftItem) -> Unit = { _, _ -> },
    onCompleteReservation: (UserProfile, NftReservation, NftItem?) -> Unit,
    onSellReservedOwnedNft: (UserProfile, NftReservation, NftItem?) -> Unit = { _, _, _ -> },
    onCancelReservation: (String) -> Unit,
    onOpenNftDetail: (NftItem) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedZone by remember { mutableStateOf("All Zones") }
    var reservingNft by remember { mutableStateOf<NftItem?>(null) }
    var sellingOwnedNft by remember { mutableStateOf<Pair<NftItem, Boolean>?>(null) }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val activeReservationsCount = reservations.count { it.status == "RESERVED" }
    val soldReservationsCount = reservations.count { it.status == "SOLD_24H" }
    val latestLocalReserveMs = reservations
        .filter { it.status != "CANCELLED" }
        .maxOfOrNull { it.createdAtMillis } ?: 0L
    val effectiveLastReserveMs = maxOf(lastReserveAtMillis, latestLocalReserveMs)
    val dailyReserveCooldownMs = if (effectiveLastReserveMs > 0L) {
        (NftReservation.WINDOW_24H_MILLIS - (nowMillis - effectiveLastReserveMs).coerceAtLeast(0L)).coerceAtLeast(0L)
    } else 0L
    val dailySellCooldownMs = if (lastSellAtMillis > 0L) {
        (NftReservation.WINDOW_24H_MILLIS - (nowMillis - lastSellAtMillis).coerceAtLeast(0L)).coerceAtLeast(0L)
    } else 0L
    val zones = listOf("All Zones", "Zone 1 ($1–$500)", "Zone 2 ($500–$2K)", "Zone 3 ($2K+)")

    val filteredNfts = remember(nfts, searchQuery, selectedZone) {
        val q = searchQuery.trim().lowercase()
        nfts.filter { nft ->
            val usd = nft.priceCrypto * NovaCatalog.usdPricePerToken(nft.currencySymbol)
            val matchesQ = q.isBlank() ||
                nft.title.lowercase().contains(q) ||
                nft.collectionName.lowercase().contains(q) ||
                nft.blockchain.lowercase().contains(q)
            val matchesZone = when (selectedZone) {
                "Zone 1 ($1–$500)" -> usd <= 500.0
                "Zone 2 ($500–$2K)" -> usd > 500.0 && usd <= 2000.0
                "Zone 3 ($2K+)" -> usd > 2000.0
                else -> true
            }
            matchesQ && matchesZone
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
                        Text("Reserve & Sell", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Separate instant options • 1 Reserve & 1 Sell / 24H", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BookmarkAdded,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            "${activeReservationsCount} Active",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        // Separate Instant Reserve (1/24H) & Instant Sell (1/24H) Status Banner
        item {
            val bothReady = dailyReserveCooldownMs == 0L && dailySellCooldownMs == 0L
            Surface(
                color = if (bothReady) AcidMint.copy(alpha = 0.12f) else ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (bothReady) AcidMint.copy(alpha = 0.55f) else NeonCyan.copy(alpha = 0.45f),
                        RoundedCornerShape(16.dp)
                    )
                    .testTag("reserve_24h_profit_banner")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AcidMint.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AcidMint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Instant Reserve & Instant Sell (+${"%.1f".format(reserve24hProfitPercent)}% Profit)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcidMint
                            )
                            Text(
                                text = "Reserve 1 NFT anytime in 24H & Sell 1 NFT anytime in 24H. On Sell, your NFT principal returns to Main Wallet and +${"%.1f".format(reserve24hProfitPercent)}% profit adds instantly to your Earnings Wallet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val resReady = dailyReserveCooldownMs == 0L
                        Surface(
                            color = (if (resReady) NeonCyan else AmberGold).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.dp,
                                    (if (resReady) NeonCyan else AmberGold).copy(alpha = 0.45f),
                                    RoundedCornerShape(10.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text("RESERVE (1 / 24H)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = if (resReady) "Ready Now" else formatRemaining24h(dailyReserveCooldownMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (resReady) NeonCyan else AmberGold
                                )
                            }
                        }
                        val sellReady = dailySellCooldownMs == 0L
                        Surface(
                            color = (if (sellReady) AcidMint else AmberGold).copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    1.dp,
                                    (if (sellReady) AcidMint else AmberGold).copy(alpha = 0.45f),
                                    RoundedCornerShape(10.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                Text("SELL (1 / 24H)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = if (sellReady) "Ready Now" else formatRemaining24h(dailySellCooldownMs),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sellReady) AcidMint else AmberGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Reserve Sub-tab switcher (3 tabs: Drops | My NFTs | History)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "Drops" to 0,
                    "My NFTs (${ownedNfts.size})" to 1,
                    "History (${soldReservationsCount + activeReservationsCount})" to 2
                ).forEach { (title, idx) ->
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
                            .testTag("reserve_subtab_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) NeonCyan else TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        when (selectedSubTab) {
            0 -> {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search NFTs or collections to reserve", color = TextMuted) },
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
                            .testTag("reserve_search_input")
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(zones) { zone ->
                            FilterChip(
                                selected = selectedZone == zone,
                                onClick = { selectedZone = zone },
                                label = { Text(zone, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = NeonCyan,
                                    containerColor = ObsidianCard,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }

                if (filteredNfts.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        ) {
                            Text(
                                text = "No collectibles in this price zone right now. Try selecting All Zones.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(filteredNfts, key = { it.id }) { nft ->
                        val alreadyReserved = reservations.any {
                            (it.nftId == nft.id || it.nftTitle.equals(nft.title, ignoreCase = true)) && it.status == "RESERVED"
                        }
                        val dailyReserveLocked = !alreadyReserved && dailyReserveCooldownMs > 0L
                        val isBlocked = alreadyReserved || dailyReserveLocked

                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                                .clickable { onOpenNftDetail(nft) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NftArtworkImage(
                                        mediaResKey = nft.mediaResKey,
                                        localMediaUri = nft.localMediaUri,
                                        mediaType = nft.mediaType,
                                        contentDescription = nft.title,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = nft.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (nft.verified) {
                                                Spacer(modifier = Modifier.width(5.dp))
                                                Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(nft.collectionName, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            ChainBadge(nft.blockchain)
                                            Text(
                                                text = "${"%,.2f".format(nft.priceCrypto)} USDT",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = AcidMint
                                            )
                                        }
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            brush = if (isBlocked) {
                                                SolidColor(ObsidianElevated)
                                            } else {
                                                NovaPillGradient
                                            }
                                        )
                                        .clickable(enabled = !isBusy && !isBlocked && profile != null) {
                                            reservingNft = nft
                                        }
                                        .testTag("reserve_nft_button_${nft.id}")
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = when {
                                                alreadyReserved -> Icons.Rounded.BookmarkAdded
                                                dailyReserveLocked -> Icons.Rounded.Timer
                                                else -> Icons.Rounded.Gavel
                                            },
                                            contentDescription = null,
                                            tint = when {
                                                alreadyReserved -> AcidMint
                                                dailyReserveLocked -> AmberGold
                                                else -> ObsidianVoid
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                alreadyReserved -> "Reserved ✓ • Open My NFTs to Sell"
                                                dailyReserveLocked -> "Reserve Limit • Wait ${formatRemaining24h(dailyReserveCooldownMs)}"
                                                else -> "Instant Reserve NFT"
                                            },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = when {
                                                alreadyReserved -> AcidMint
                                                dailyReserveLocked -> AmberGold
                                                else -> ObsidianVoid
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (ownedNfts.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("No Owned NFTs Yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "Buy an NFT with USDT first. Once you own an NFT, reserve it here and sell within 24 hours to earn +${"%.1f".format(reserve24hProfitPercent)}% extra USDT profit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(ownedNfts, key = { it.id }) { nft ->
                        val activeRes = reservations.firstOrNull {
                            (it.nftId == nft.id || it.nftTitle.equals(nft.title, ignoreCase = true)) &&
                                (it.status == "RESERVED" || it.status == "COMPLETED") &&
                                it.isWithin24Hours(nowMillis)
                        }
                        val estBonusUsdt = nft.priceCrypto * (reserve24hProfitPercent / 100.0)
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (activeRes != null) AcidMint.copy(alpha = 0.65f) else ObsidianBorder,
                                    shape = RoundedCornerShape(18.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NftArtworkImage(
                                        mediaResKey = nft.mediaResKey,
                                        localMediaUri = nft.localMediaUri,
                                        mediaType = nft.mediaType,
                                        contentDescription = nft.title,
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = nft.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(nft.collectionName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text(
                                            text = "Value: ${"%,.2f".format(nft.priceCrypto)} USDT • 24H Profit: +${"%,.2f".format(estBonusUsdt)} USDT",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AcidMint
                                        )
                                    }
                                }

                                val isReservedNow = activeRes != null
                                val reserveLocked = !isReservedNow && dailyReserveCooldownMs > 0L
                                val sellLocked = dailySellCooldownMs > 0L
                                if (isReservedNow && reserve24hProfitPercent > 0.0) {
                                    Surface(
                                        color = AcidMint.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Reserved ✓ (${formatRemaining24h(activeRes.remaining24hMillis(nowMillis))}) • Tap Sell anytime for +${"%.1f".format(reserve24hProfitPercent)}% (+${"%,.2f".format(estBonusUsdt)} USDT)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AcidMint,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (profile != null) {
                                                onReserveOwnedNft(profile, nft)
                                            }
                                        },
                                        enabled = !isBusy && !isReservedNow && !reserveLocked && profile != null,
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("reserve_owned_nft_btn_${nft.id}")
                                    ) {
                                        Icon(
                                            if (isReservedNow) Icons.Rounded.BookmarkAdded else if (reserveLocked) Icons.Rounded.Timer else Icons.Rounded.Gavel,
                                            contentDescription = null,
                                            tint = when {
                                                isReservedNow -> AcidMint
                                                reserveLocked -> AmberGold
                                                else -> NeonCyan
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = when {
                                                isReservedNow -> "Reserved ✓"
                                                reserveLocked -> formatRemaining24h(dailyReserveCooldownMs)
                                                else -> "Reserve (+${"%.1f".format(reserve24hProfitPercent)}%)"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                isReservedNow -> AcidMint
                                                reserveLocked -> AmberGold
                                                else -> NeonCyan
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            sellingOwnedNft = nft to isReservedNow
                                        },
                                        enabled = !isBusy && !sellLocked && profile != null,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (sellLocked) ObsidianElevated else AcidMint,
                                            contentColor = if (sellLocked) AmberGold else ObsidianVoid,
                                            disabledContainerColor = ObsidianElevated,
                                            disabledContentColor = AmberGold
                                        ),
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .testTag("sell_owned_nft_btn_${nft.id}")
                                    ) {
                                        Icon(
                                            if (sellLocked) Icons.Rounded.Timer else Icons.Rounded.Sell,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = when {
                                                sellLocked -> formatRemaining24h(dailySellCooldownMs)
                                                reserve24hProfitPercent > 0.0 -> "Sell (+${"%.1f".format(reserve24hProfitPercent)}%)"
                                                else -> "Sell Now"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (reservations.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("No Active Reservations Yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "Reserve your own NFT (from My NFTs) or any drop, then sell within 24 hours to receive +${"%.1f".format(reserve24hProfitPercent)}% bonus USDT profit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(reservations, key = { it.id }) { res ->
                        val within24h = res.isWithin24Hours(nowMillis)
                        val remainingMs = res.remaining24hMillis(nowMillis)
                        val estBonusUsdt = res.reservedPrice * (reserve24hProfitPercent / 100.0)
                        val statusColor = when (res.status) {
                            "RESERVED" -> if (within24h) AcidMint else AmberGold
                            "SOLD_24H" -> AcidMint
                            "COMPLETED" -> NeonCyan
                            else -> CoralCrimson
                        }
                        val statusLabel = when (res.status) {
                            "SOLD_24H" -> "SOLD +24H PROFIT"
                            "RESERVED" -> if (res.isOwnedReserve) "OWNED RESERVE" else "RESERVED"
                            else -> res.status
                        }
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = if (res.status == "RESERVED" && within24h) AcidMint.copy(alpha = 0.45f) else ObsidianBorder,
                                    shape = RoundedCornerShape(16.dp)
                                )
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NftArtworkImage(
                                        mediaResKey = res.mediaResKey,
                                        localMediaUri = null,
                                        mediaType = "IMAGE",
                                        contentDescription = res.nftTitle,
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(res.nftTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${res.collectionName} • USDT", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Text(
                                            text = "Reserved: ${"%,.2f".format(res.reservedPrice)} ${res.currency}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonCyan
                                        )
                                    }
                                    Surface(
                                        color = statusColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                // 24H Window / Earned Profit Indicator
                                if (res.status == "SOLD_24H") {
                                    Surface(
                                        color = AcidMint.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "24H Profit Credited: +${"%,.2f".format(res.profitEarnedUsdt)} USDT (+${"%.1f".format(res.profitPercentApplied)}%) added to Withdrawable Earnings",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AcidMint,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                } else if (res.status == "RESERVED" || res.status == "COMPLETED") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = if (within24h) AcidMint else TextMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (within24h) {
                                                "24H Profit Window: ${formatRemaining24h(remainingMs)} • Est. +${"%,.2f".format(estBonusUsdt)} USDT (+${"%.1f".format(reserve24hProfitPercent)}%)"
                                            } else {
                                                "24H Profit Window Expired (standard sell rate applies)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (within24h) AcidMint else TextMuted
                                        )
                                    }
                                }

                                if (res.status == "RESERVED" && profile != null) {
                                    val matchingOwned = ownedNfts.firstOrNull {
                                        it.id == res.nftId || it.title.equals(res.nftTitle, ignoreCase = true)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        if (res.isOwnedReserve || matchingOwned != null) {
                                            Button(
                                                onClick = { onSellReservedOwnedNft(profile, res, matchingOwned) },
                                                enabled = !isBusy && dailySellCooldownMs == 0L,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (dailySellCooldownMs > 0L) ObsidianElevated else AcidMint,
                                                    contentColor = if (dailySellCooldownMs > 0L) AmberGold else ObsidianVoid
                                                ),
                                                shape = RoundedCornerShape(22.dp),
                                                modifier = Modifier
                                                    .weight(1.4f)
                                                    .height(44.dp)
                                                    .testTag("sell_reserve_now_${res.id}")
                                            ) {
                                                Text(
                                                    text = when {
                                                        dailySellCooldownMs > 0L -> "Sold Today (${formatRemaining24h(dailySellCooldownMs)})"
                                                        within24h && reserve24hProfitPercent > 0.0 -> "Sell Now (+${"%.1f".format(reserve24hProfitPercent)}%)"
                                                        else -> "Sell Now"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        } else {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .weight(1.3f)
                                                    .height(44.dp)
                                                    .clip(RoundedCornerShape(22.dp))
                                                    .background(
                                                        if (dailyReserveCooldownMs > 0L) SolidColor(ObsidianElevated) else NovaPillGradient
                                                    )
                                                    .clickable(enabled = !isBusy && dailyReserveCooldownMs == 0L) {
                                                        val match = nfts.firstOrNull { it.id == res.nftId }
                                                        onCompleteReservation(profile, res, match)
                                                    }
                                                    .testTag("complete_reserve_${res.id}")
                                            ) {
                                                Text(
                                                    if (dailyReserveCooldownMs > 0L) "Wait ${formatRemaining24h(dailyReserveCooldownMs)}" else "Complete Reserve",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (dailyReserveCooldownMs > 0L) AmberGold else ObsidianVoid
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onCancelReservation(res.id) },
                                            shape = RoundedCornerShape(22.dp),
                                            modifier = Modifier
                                                .weight(0.85f)
                                                .height(44.dp)
                                                .testTag("cancel_reserve_${res.id}")
                                        ) {
                                            Text("Cancel", color = CoralCrimson)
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

    reservingNft?.let { nft ->
        val lockedPriceUsdt = nft.priceCrypto
        val estBonusUsdt = lockedPriceUsdt * (reserve24hProfitPercent / 100.0)
        val mainWalletBal = profile?.usdcBalance ?: 0.0
        val hasEnoughBalance = mainWalletBal + 0.0001 >= lockedPriceUsdt
        val onReserveCooldown = dailyReserveCooldownMs > 0L

        ModalBottomSheet(
            onDismissRequest = { reservingNft = null },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Instant Reserve NFT", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    "${nft.title} • ${nft.collectionName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        .testTag("reserve_locked_price_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Official Market Price (Main Wallet)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = "${"%,.2f".format(lockedPriceUsdt)} USDT",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Your Main Wallet Balance", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = "${"%,.2f".format(mainWalletBal)} USDT",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (hasEnoughBalance) AcidMint else CoralCrimson
                            )
                        }
                        if (reserve24hProfitPercent > 0.0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Bonus Profit When You Sell (+${"%.1f".format(reserve24hProfitPercent)}%)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text(
                                    text = "+${"%,.2f".format(estBonusUsdt)} USDT",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AcidMint
                                )
                            }
                        }
                    }
                }
                Text(
                    when {
                        onReserveCooldown -> "24-hour Reserve limit active. Next Instant Reserve unlocks in ${formatRemaining24h(dailyReserveCooldownMs)}."
                        !hasEnoughBalance -> "Need ${"%,.2f".format((lockedPriceUsdt - mainWalletBal).coerceAtLeast(0.0))} more USDT in your Main Wallet to Reserve this NFT."
                        else -> "Instant Reserve adds this NFT immediately to your My NFTs list. When you Sell it anytime in 24H, your ${"%,.2f".format(lockedPriceUsdt)} USDT principal returns to Main Wallet and +${"%.1f".format(reserve24hProfitPercent)}% (+${"%,.2f".format(estBonusUsdt)} USDT) profit adds instantly to your Earnings Wallet."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!hasEnoughBalance || onReserveCooldown) AmberGold else AcidMint
                )
                Button(
                    onClick = {
                        if (profile != null && lockedPriceUsdt > 0.0) {
                            onReserveNft(profile, nft, lockedPriceUsdt)
                            reservingNft = null
                            selectedSubTab = 1
                        }
                    },
                    enabled = !isBusy && !onReserveCooldown && hasEnoughBalance && profile != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = ObsidianElevated
                    ),
                    contentPadding = PaddingValues(0.dp),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_reserve_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = if (!onReserveCooldown && hasEnoughBalance) NovaPillGradient else SolidColor(ObsidianElevated),
                                shape = RoundedCornerShape(26.dp)
                            )
                    ) {
                        Text(
                            text = when {
                                onReserveCooldown -> "Reserve Limit • Wait ${formatRemaining24h(dailyReserveCooldownMs)}"
                                !hasEnoughBalance -> "Insufficient Main Wallet USDT"
                                else -> "Confirm Instant Reserve (${"%,.2f".format(lockedPriceUsdt)} USDT)"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (!onReserveCooldown && hasEnoughBalance) ObsidianVoid else AmberGold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    // Separate Instant Sell Confirmation Dialog for My NFTs
    sellingOwnedNft?.let { (nft, _) ->
        val officialPrice = nft.priceCrypto
        val bonus24hUsdt = if (reserve24hProfitPercent > 0.0) {
            officialPrice * (reserve24hProfitPercent / 100.0)
        } else 0.0
        val effectiveFeePct = if (reserve24hProfitPercent > 0.0) 0.0 else commissionPercent
        val feeUsdt = officialPrice * (effectiveFeePct / 100.0)
        val principalReturnUsdt = (officialPrice - feeUsdt).coerceAtLeast(0.0)
        val onSellCooldown = dailySellCooldownMs > 0L

        AlertDialog(
            onDismissRequest = { sellingOwnedNft = null },
            containerColor = ObsidianSurface,
            title = { Text("Instant Sell: ${nft.title}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Principal → Main Wallet", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                Text("${"%,.2f".format(principalReturnUsdt)} USDT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NeonCyan)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (effectiveFeePct <= 0.0) "Marketplace Fee (0%)" else "Marketplace Fee (${"%.1f".format(effectiveFeePct)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    if (feeUsdt <= 0.0) "0.00 USDT" else "-${"%,.2f".format(feeUsdt)} USDT",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (feeUsdt <= 0.0) AcidMint else CoralCrimson
                                )
                            }
                            Surface(color = ObsidianBorder, modifier = Modifier.fillMaxWidth().height(1.dp)) {}
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Instant Profit (+${"%.1f".format(reserve24hProfitPercent)}%) → Earnings", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = AcidMint)
                                Text("+${"%,.2f".format(bonus24hUsdt)} USDT", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = AcidMint)
                            }
                        }
                    }
                    Text(
                        text = if (onSellCooldown) {
                            "24-hour Sell limit active. Next Sell unlocks in ${formatRemaining24h(dailySellCooldownMs)}."
                        } else {
                            "Instant Settlement: ${"%,.2f".format(principalReturnUsdt)} USDT returns to your Main Wallet and +${"%,.2f".format(bonus24hUsdt)} USDT (+${"%.1f".format(reserve24hProfitPercent)}%) adds immediately to your Earnings Wallet."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (onSellCooldown) AmberGold else AcidMint
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (profile != null) {
                            onSellOwnedNft(profile, nft)
                        }
                        sellingOwnedNft = null
                    },
                    enabled = !isBusy && !onSellCooldown && profile != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcidMint,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = ObsidianElevated,
                        disabledContentColor = AmberGold
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_sell_owned_nft_dialog_btn")
                ) {
                    Text(
                        if (onSellCooldown) "Wait ${formatRemaining24h(dailySellCooldownMs)}" else "Confirm Instant Sell",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { sellingOwnedNft = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

internal fun formatRemaining24h(remainingMillis: Long): String {
    if (remainingMillis <= 0L) return "Expired"
    val totalMinutes = remainingMillis / 60_000L
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return "${hours}h ${mins}m left"
}
