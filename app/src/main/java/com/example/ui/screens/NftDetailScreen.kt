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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.NftItem
import com.example.data.model.NovaCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.ChainBadge
import com.example.ui.components.NeonLineChart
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
    onPlaceBid: (NftItem, Double) -> Unit,
    onSetPin: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showBidDialog by remember { mutableStateOf(false) }
    var pendingBidAmount by remember { mutableStateOf<Double?>(null) }
    var pendingActionType by remember { mutableStateOf<String?>(null) } // "BUY" or "BID"

    val isOwnedByMe = profile?.userId == nft.ownerId && !nft.showcaseOnly
    val historyPoints = remember(nft.id, nft.priceCrypto) { NovaCatalog.priceHistoryFor(nft) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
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
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Price History (7D)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        NeonLineChart(
                            points = historyPoints,
                            accentColor = NeonCyan,
                            unitSuffix = nft.currencySymbol
                        )
                    }
                }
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
                        Text("Mint Event • ${nft.blockchain} • Royalty ${nft.royaltyPercent}%", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("Listing • ${nft.listingType} • Verified=${nft.verified}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
            }
        }

        // Bottom Action Bar
        Surface(
            color = ObsidianSurface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column {
                    Text(
                        text = if (nft.listingType == "AUCTION") "Current Bid" else "Buy Now Price",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    val shownPrice = if (nft.listingType == "AUCTION" && nft.highestBid > 0) nft.highestBid else nft.priceCrypto
                    Text(
                        text = "${"%.2f".format(shownPrice)} ${nft.currencySymbol}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NeonCyan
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
                            containerColor = if (nft.listingType == "AUCTION") AmberGold else NeonCyan,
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
                            Text(if (nft.listingType == "AUCTION") "Place Bid" else "Buy Now")
                        }
                    }
                }
            }
        }
    }

    if (showBidDialog) {
        val suggested = (maxOf(nft.highestBid, nft.priceCrypto * 0.6) + 0.15)
        var bidText by remember { mutableStateOf("%.2f".format(suggested)) }
        AlertDialog(
            onDismissRequest = { showBidDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Place Auction Bid", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = bidText,
                    onValueChange = { bidText = it },
                    label = { Text("Bid Amount (${nft.currencySymbol})") },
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
                    onBuyNow(nft)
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
