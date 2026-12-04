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
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReserveScreen(
    profile: UserProfile?,
    nfts: List<NftItem>,
    reservations: List<NftReservation>,
    isBusy: Boolean,
    onReserveNft: (UserProfile, NftItem, Double) -> Unit,
    onCompleteReservation: (UserProfile, NftReservation, NftItem?) -> Unit,
    onCancelReservation: (String) -> Unit,
    onOpenNftDetail: (NftItem) -> Unit
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedZone by remember { mutableStateOf("All Zones") }
    var reservingNft by remember { mutableStateOf<NftItem?>(null) }

    val activeReservationsCount = reservations.count { it.status == "RESERVED" }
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
                        contentDescription = "NovaNFT Logo",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Reserve & Bidding", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Lock NFT offers & auction bids", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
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
                        Icon(Icons.Rounded.BookmarkAdded, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("$activeReservationsCount Active", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }
        }

        // Reserve Sub-tab switcher
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf("Reserve Drops" to 0, "My Reserves ($activeReservationsCount)" to 1).forEach { (title, idx) ->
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
                    val usdValue = nft.priceCrypto * NovaCatalog.usdPricePerToken(nft.currencySymbol)
                    val alreadyReserved = reservations.any { it.nftId == nft.id && it.status == "RESERVED" }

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
                                            text = "${"%.2f".format(nft.priceCrypto)} ${nft.currencySymbol} • $${"%,.0f".format(usdValue)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary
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
                                        brush = if (alreadyReserved) {
                                            androidx.compose.ui.graphics.SolidColor(ObsidianElevated)
                                        } else {
                                            NovaPillGradient
                                        }
                                    )
                                    .clickable(enabled = !isBusy && !alreadyReserved && profile != null) {
                                        reservingNft = nft
                                    }
                                    .testTag("reserve_nft_button_${nft.id}")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (alreadyReserved) Icons.Rounded.BookmarkAdded else Icons.Rounded.Gavel,
                                        contentDescription = null,
                                        tint = if (alreadyReserved) AcidMint else ObsidianVoid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (alreadyReserved) "Reserved in My Orders" else "Reserve / Place Offer",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (alreadyReserved) AcidMint else ObsidianVoid
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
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
                                "Reserve any collectible from Reserve Drops to hold your offer price before settling.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(reservations, key = { it.id }) { res ->
                    val statusColor = when (res.status) {
                        "RESERVED" -> AmberGold
                        "COMPLETED" -> AcidMint
                        else -> CoralCrimson
                    }
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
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
                                    Text("${res.collectionName} • ${res.blockchain}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(
                                        text = "Offer: ${"%.2f".format(res.reservedPrice)} ${res.currency} ($${"%,.0f".format(res.priceUsd)})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan
                                    )
                                }
                                Surface(
                                    color = statusColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = res.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (res.status == "RESERVED" && profile != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(NovaPillGradient)
                                            .clickable(enabled = !isBusy) {
                                                val match = nfts.firstOrNull { it.id == res.nftId }
                                                onCompleteReservation(profile, res, match)
                                            }
                                            .testTag("complete_reserve_${res.id}")
                                    ) {
                                        Text(
                                            "Buy & Settle",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ObsidianVoid
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onCancelReservation(res.id) },
                                        shape = RoundedCornerShape(22.dp),
                                        modifier = Modifier
                                            .weight(0.9f)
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

    reservingNft?.let { nft ->
        var offerText by remember(nft) { mutableStateOf("%.2f".format(nft.priceCrypto)) }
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
                Text("Reserve Collectible", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    "${nft.title} • ${nft.collectionName} (${nft.blockchain})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = offerText,
                    onValueChange = { offerText = it },
                    label = { Text("Offer Amount (${nft.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reserve_offer_amount_input")
                )
                Text(
                    "Reserving locks your marketplace offer transparently. You can settle or cancel anytime from My Reserves.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Button(
                    onClick = {
                        val parsed = offerText.toDoubleOrNull() ?: nft.priceCrypto
                        if (profile != null && parsed > 0.0) {
                            onReserveNft(profile, nft, parsed)
                            reservingNft = null
                            selectedSubTab = 1
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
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
                            .background(NovaPillGradient, RoundedCornerShape(26.dp))
                    ) {
                        Text(
                            "Confirm Reserve Offer",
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
