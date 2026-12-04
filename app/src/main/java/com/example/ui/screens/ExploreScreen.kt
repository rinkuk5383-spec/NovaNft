package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.NftFilterState
import com.example.data.model.NftItem
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.ChainBadge
import com.example.ui.components.NftArtworkImage
import com.example.ui.components.RarityBadge
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    profile: UserProfile?,
    nftsState: UiState<List<NftItem>>,
    filterState: NftFilterState,
    platformConfig: PlatformConfig,
    announcements: List<PlatformAnnouncement>,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onApplyFilters: (blockchain: String, rarity: String, listingType: String, maxPrice: Double) -> Unit,
    onResetFilters: () -> Unit,
    onOpenWalletConnect: () -> Unit,
    onOpenNftDetail: (NftItem) -> Unit,
    onOpenReserve: () -> Unit = {},
    onOpenEarn: () -> Unit = {},
    onOpenMint: () -> Unit = {},
    onOpenMarket: () -> Unit = {}
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 164.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("NovaNFT", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Live Marketplace", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }

                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenWalletConnect)
                        .testTag("explore_wallet_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "Connected wallet",
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = profile?.let { "${"%.2f".format(it.ethBalance)} ETH" } ?: "Connect",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }
        }

        if (announcements.isNotEmpty()) {
            val latest = announcements.first()
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    color = NeonViolet.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonViolet.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(latest.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(latest.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            FeaturedDropBanner(
                bannerTitle = platformConfig.featuredBannerTitle,
                commissionPercent = platformConfig.commissionPercent,
                onExploreFeatured = {
                    val featured = (nftsState as? UiState.Success)?.data?.firstOrNull { it.featured }
                        ?: NovaCatalog.showcaseNfts.first()
                    onOpenNftDetail(featured)
                }
            )
        }

        // NovaNFT Quick Actions Bar (Reserve, Stake, Mint, Market)
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ExploreQuickTile(
                    icon = Icons.Rounded.Gavel,
                    label = "Reserve",
                    accent = NeonCyan,
                    onClick = onOpenReserve,
                    modifier = Modifier.weight(1f).testTag("home_quick_reserve")
                )
                ExploreQuickTile(
                    icon = Icons.Rounded.WorkspacePremium,
                    label = "Stake",
                    accent = AcidMint,
                    onClick = onOpenEarn,
                    modifier = Modifier.weight(1f).testTag("home_quick_stake")
                )
                ExploreQuickTile(
                    icon = Icons.Rounded.AddCircleOutline,
                    label = "Mint",
                    accent = AmberGold,
                    onClick = onOpenMint,
                    modifier = Modifier.weight(1f).testTag("home_quick_mint")
                )
                ExploreQuickTile(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    label = "Market",
                    accent = NeonViolet,
                    onClick = onOpenMarket,
                    modifier = Modifier.weight(1f).testTag("home_quick_market")
                )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search NFTs, creators, collections", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("explore_search_input")
                )

                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .size(54.dp)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                        .clickable { showFilterSheet = true }
                        .testTag("explore_filter_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Filter marketplace", tint = NeonCyan)
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NovaCatalog.categories) { category ->
                    val selected = filterState.category == category
                    FilterChip(
                        selected = selected,
                        onClick = { onCategoryChange(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                            selectedLabelColor = NeonCyan,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = ObsidianBorder,
                            selectedBorderColor = NeonCyan
                        ),
                        modifier = Modifier.testTag("category_chip_$category")
                    )
                }
            }
        }

        when (nftsState) {
            is UiState.Loading -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
            }
            is UiState.Error -> {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        color = CoralCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = nftsState.message,
                            color = CoralCrimson,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (nftsState.data.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text("No collectibles match your filters", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(onClick = onResetFilters) {
                                    Text("Reset Filters", color = NeonCyan)
                                }
                            }
                        }
                    }
                } else {
                    items(nftsState.data, key = { it.id }) { nft ->
                        NftMarketplaceCard(
                            nft = nft,
                            onClick = { onOpenNftDetail(nft) }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        var tempChain by remember { mutableStateOf(filterState.blockchain) }
        var tempRarity by remember { mutableStateOf(filterState.rarity) }
        var tempListing by remember { mutableStateOf(filterState.listingType) }
        var tempMaxPrice by remember { mutableDoubleStateOf(filterState.maxPrice) }

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Marketplace Filters", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    TextButton(onClick = {
                        onResetFilters()
                        showFilterSheet = false
                    }) {
                        Text("Reset", color = NeonCyan)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text("Blockchain Network", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovaCatalog.blockchains.forEach { chain ->
                        FilterChip(
                            selected = tempChain == chain,
                            onClick = { tempChain = chain },
                            label = { Text(chain) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Rarity Tier", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovaCatalog.rarities.forEach { rarity ->
                        FilterChip(
                            selected = tempRarity == rarity,
                            onClick = { tempRarity = rarity },
                            label = { Text(rarity) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Listing Status", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All" to "All", "BUY_NOW" to "Buy Now", "AUCTION" to "Auction").forEach { (key, label) ->
                        FilterChip(
                            selected = tempListing == key,
                            onClick = { tempListing = key },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "Max Equivalent Price: ${"%.1f".format(tempMaxPrice)} ETH",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan
                )
                Slider(
                    value = tempMaxPrice.toFloat(),
                    onValueChange = { tempMaxPrice = it.toDouble() },
                    valueRange = 0.5f..10f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onApplyFilters(tempChain, tempRarity, tempListing, tempMaxPrice)
                        showFilterSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Apply Filters", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun FeaturedDropBanner(
    bannerTitle: String,
    commissionPercent: Double,
    onExploreFeatured: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .clickable(onClick = onExploreFeatured)
            .testTag("featured_drop_banner")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_nebula),
            contentDescription = bannerTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(ObsidianVoid.copy(alpha = 0.92f), ObsidianVoid.copy(alpha = 0.35f))
                    )
                )
        )
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Surface(
                color = NeonCyan.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "FEATURED DROP • ${"%.1f".format(commissionPercent)}% FEE",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Column {
                Text(bannerTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    "Explore verified 1/1 collectibles across Polygon, ETH, BNB & Solana",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
fun NftMarketplaceCard(
    nft: NftItem,
    onClick: () -> Unit
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("nft_card_${nft.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                NftArtworkImage(
                    mediaResKey = nft.mediaResKey,
                    localMediaUri = nft.localMediaUri,
                    mediaType = nft.mediaType,
                    contentDescription = nft.title,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = if (nft.listingType == "AUCTION") "AUCTION" else "BUY NOW",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (nft.listingType == "AUCTION") AmberGold else AcidMint,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = nft.collectionName,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (nft.verified) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = "Verified collection",
                        tint = NeonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Text(
                text = nft.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RarityBadge(nft.rarity)
                ChainBadge(nft.blockchain)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = ObsidianElevated,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (nft.listingType == "AUCTION") "Top Bid" else "Price",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    val shown = if (nft.listingType == "AUCTION" && nft.highestBid > 0) nft.highestBid else nft.priceCrypto
                    Text(
                        text = "${"%.2f".format(shown)} ${nft.currencySymbol}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreQuickTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

