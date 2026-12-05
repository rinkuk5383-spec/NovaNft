package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.NftItem
import com.example.data.model.NovaCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.ChainBadge
import com.example.ui.components.LunaProCandlestickChart
import com.example.ui.components.NftArtworkImage
import com.example.ui.components.RarityBadge
import com.example.ui.components.TransactionPinDialog
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NftDetailScreen(
    nft: NftItem,
    profile: UserProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onBuyNow: (NftItem) -> Unit,
    onBuyBulk: (NftItem, Int) -> Unit = { item, _ -> onBuyNow(item) },
    onPlaceBid: (NftItem, Double) -> Unit,
    onSetPin: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showBidDialog by remember { mutableStateOf(false) }
    var pendingBidAmount by remember { mutableStateOf<Double?>(null) }
    var pendingActionType by remember { mutableStateOf<String?>(null) } // "BUY" or "BID"
    var bulkQty by remember(nft.id) { mutableIntStateOf(1) }

    val isOwnedByMe = profile?.userId == nft.ownerId && !nft.showcaseOnly
    val activePriceUsdt = if (nft.listingType == "AUCTION" && nft.highestBid > 0) nft.highestBid else nft.priceCrypto

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 154.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ObsidianCard)
                            .testTag("detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RarityBadge(nft.rarity)
                        ChainBadge(nft.blockchain)
                    }
                }
            }

            item {
                NftArtworkImage(
                    mediaResKey = nft.mediaResKey,
                    localMediaUri = nft.localMediaUri,
                    mediaType = nft.mediaType,
                    contentDescription = nft.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(nft.collectionName, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        if (nft.verified) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(nft.title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(nft.description, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OwnerInfoCard("Creator", nft.originCreator.ifBlank { nft.creatorName }, Modifier.weight(1f))
                    OwnerInfoCard("Owner", nft.ownerName, Modifier.weight(1f))
                }
            }

            item {
                LunaProCandlestickChart(
                    assetSymbol = nft.title.take(18),
                    currentPriceUsdt = activePriceUsdt,
                    seedKey = nft.id,
                    defaultTimeframe = "1H",
                    showHeaderStats = true
                )
            }

            if (nft.traits.isNotEmpty()) {
                item {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("On-Chain Traits & Royalty (${nft.royaltyPercent}%)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                nft.traits.forEach { trait ->
                                    Surface(
                                        color = ObsidianElevated,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                                    ) {
                                        Text(
                                            text = trait,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Provenance & IPFS Metadata", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("CID: ${nft.ipfsCid}", style = MaterialTheme.typography.labelSmall, color = AcidMint)
                        Text("Verified Collection • USDT Verified • Royalty ${nft.royaltyPercent}%", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("Listing • ${nft.listingType} • Verified=${nft.verified}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        }

        // Bottom Action Bar (with Bulk Buy Quantity Selector for Buy Now NFTs)
        Surface(
            color = ObsidianSurface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (!isOwnedByMe && nft.listed && nft.listingType != "AUCTION") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bulk Qty:", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                            listOf(1, 3, 5, 10).forEach { preset ->
                                val active = bulkQty == preset
                                Surface(
                                    color = if (active) NeonCyan else ObsidianElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { bulkQty = preset }
                                        .testTag("detail_bulk_qty_$preset")
                                ) {
                                    Text(
                                        text = "${preset}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) ObsidianVoid else TextPrimary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = ObsidianElevated,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { if (bulkQty > 1) bulkQty -= 1 }
                                    .testTag("detail_bulk_minus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = TextPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = "$bulkQty",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcidMint,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            Surface(
                                color = ObsidianElevated,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { if (bulkQty < 50) bulkQty += 1 }
                                    .testTag("detail_bulk_plus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = AcidMint, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = when {
                                nft.listingType == "AUCTION" -> "Current Bid"
                                bulkQty > 1 -> "Bulk Total ($bulkQty × ${"%,.2f".format(nft.priceCrypto)} USDT)"
                                else -> "Buy Now Price"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        val shownPrice = if (nft.listingType == "AUCTION" && nft.highestBid > 0) {
                            nft.highestBid
                        } else {
                            nft.priceCrypto * bulkQty
                        }
                        Text(
                            text = "${"%,.2f".format(shownPrice)} USDT",
                            style = MaterialTheme.typography.headlineSmall,
                            color = AcidMint
                        )
                    }

                    if (isOwnedByMe) {
                        Surface(
                            color = AcidMint.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "In Your Vault",
                                style = MaterialTheme.typography.titleMedium,
                                color = AcidMint,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    } else if (nft.listed) {
                        Button(
                            onClick = {
                                if (nft.listingType == "AUCTION") {
                                    showBidDialog = true
                                } else {
                                    pendingActionType = "BUY"
                                }
                            },
                            enabled = !isBusy && profile != null,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (nft.listingType == "AUCTION") AmberGold else if (bulkQty > 1) AcidMint else NeonCyan,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("nft_primary_trade_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ObsidianVoid, strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    if (nft.listingType == "AUCTION") Icons.Rounded.Gavel else Icons.Rounded.ShoppingBag,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    when {
                                        nft.listingType == "AUCTION" -> "Place Bid"
                                        bulkQty > 1 -> "Bulk Buy ${bulkQty}x"
                                        else -> "Buy Now"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBidDialog) {
        val suggested = (maxOf(nft.highestBid, nft.priceCrypto * 0.6) + 10.0)
        var bidText by remember { mutableStateOf("%.2f".format(suggested)) }
        AlertDialog(
            onDismissRequest = { showBidDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Place USDT Auction Bid", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = bidText,
                    onValueChange = { bidText = it },
                    label = { Text("Bid Amount (USDT)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingBidAmount = bidText.toDoubleOrNull() ?: suggested
                        showBidDialog = false
                        pendingActionType = "BID"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianVoid)
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBidDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (pendingActionType != null && profile != null) {
        TransactionPinDialog(
            title = "Authorize Trade",
            subtitle = "Confirm with 6-digit PIN or Biometrics",
            expectedPinHash = profile.pinHash,
            biometricEnabled = profile.biometricEnabled,
            onDismiss = { pendingActionType = null },
            onPinVerifiedOrSet = { pin ->
                if (profile.pinHash.isNullOrBlank() && pin.length == 6 && pin.all { it.isDigit() }) {
                    onSetPin(pin)
                }
                val action = pendingActionType
                pendingActionType = null
                if (action == "BUY") {
                    if (bulkQty > 1) {
                        onBuyBulk(nft, bulkQty)
                    } else {
                        onBuyNow(nft)
                    }
                } else if (action == "BID") {
                    onPlaceBid(nft, pendingBidAmount ?: (nft.highestBid + 0.1))
                }
            }
        )
    }
}

@Composable
private fun OwnerInfoCard(label: String, name: String, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
    }
}
