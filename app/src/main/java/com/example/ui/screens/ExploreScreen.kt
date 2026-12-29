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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LunaTopSlide(
    val id: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val accent: Color,
    val icon: ImageVector,
    val imageRes: Int,
    val onClick: () -> Unit
)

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
    onOpenMarket: () -> Unit = {},
    onOpenRewards: () -> Unit = {},
    onOpenWallet: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    reserve24hProfitPercent: Double = 3.0,
    isBusy: Boolean = false,
    onBulkBuy: (List<Pair<NftItem, Int>>) -> Unit = {}
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    var showNoticeBoardSheet by remember { mutableStateOf(false) }
    var bulkMode by remember { mutableStateOf(false) }
    var bulkCart by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var bulkNftLookup by remember { mutableStateOf<Map<String, NftItem>>(emptyMap()) }
    var showBulkConfirmSheet by remember { mutableStateOf(false) }

    val visibleNfts = (nftsState as? UiState.Success)?.data.orEmpty()
    val selectedBulkPairs = remember(bulkCart, bulkNftLookup, visibleNfts) {
        val visibleById = visibleNfts.associateBy { it.id }
        bulkCart.entries.mapNotNull { (id, qty) ->
            val nft = visibleById[id] ?: bulkNftLookup[id]
            if (nft != null && qty > 0) nft to qty else null
        }
    }
    val totalBulkUnits = remember(selectedBulkPairs) { selectedBulkPairs.sumOf { it.second } }
    val totalBulkCostUsdt = remember(selectedBulkPairs) {
        selectedBulkPairs.sumOf { (nft, qty) -> nft.priceCrypto * qty }
    }

    val featuredNft = remember(nftsState) {
        (nftsState as? UiState.Success)?.data?.firstOrNull { it.featured }
            ?: (nftsState as? UiState.Success)?.data?.firstOrNull()
            ?: NovaCatalog.showcaseNfts.first()
    }

    val topSlides = remember(announcements, platformConfig, featuredNft, profile?.referralCode) {
        buildList {
            // 0. Official 100% Real Platform & Upcoming Own Blockchain Slide
            add(
                LunaTopSlide(
                    id = "official_real_blockchain_slide",
                    badge = "100% REAL OFFICIAL PLATFORM",
                    title = "Own Official Blockchain Launching Soon",
                    subtitle = "100% रियल NFT प्लेटफॉर्म • फेक प्रोजेक्ट्स से सावधान रहें — जल्द ही हमारी खुद की ब्लॉकचेन लॉन्च होने वाली है!",
                    ctaLabel = "Verified",
                    accent = AcidMint,
                    icon = Icons.Rounded.Verified,
                    imageRes = R.drawable.img_hero_nebula,
                    onClick = { showNoticeBoardSheet = true }
                )
            )

            // 1. Live Admin Notice / Announcement slides (or default LunaNFT Notice)
            if (announcements.isNotEmpty()) {
                announcements.take(3).forEachIndexed { idx, ann ->
                    add(
                        LunaTopSlide(
                            id = "notice_${ann.id}_$idx",
                            badge = "NEW NOTICE • UPDATE",
                            title = ann.title,
                            subtitle = ann.message,
                            ctaLabel = "USDT Only",
                            accent = NeonCyan,
                            icon = Icons.Rounded.Campaign,
                            imageRes = R.drawable.img_hero_nebula,
                            onClick = onOpenWallet
                        )
                    )
                }
            } else {
                add(
                    LunaTopSlide(
                        id = "notice_welcome",
                        badge = "LUNANFT NOTICE",
                        title = "100% USDT Marketplace Live",
                        subtitle = "Buy, sell, reserve & withdraw NFTs exclusively in USDT (TRC20 / BEP20 / ERC20).",
                        ctaLabel = "USDT Wallet",
                        accent = NeonCyan,
                        icon = Icons.Rounded.Campaign,
                        imageRes = R.drawable.img_hero_nebula,
                        onClick = onOpenWallet
                    )
                )
            }

            // 2. New / Featured NFT Drop slide
            add(
                LunaTopSlide(
                    id = "nft_drop_${featuredNft.id}",
                    badge = "NEW NFT DROP • ${"%,.0f".format(featuredNft.priceCrypto)} USDT",
                    title = platformConfig.featuredBannerTitle.ifBlank { featuredNft.title },
                    subtitle = "${featuredNft.title} • ${featuredNft.collectionName} (${"%.1f".format(platformConfig.commissionPercent)}% fee)",
                    ctaLabel = "View NFT",
                    accent = AmberGold,
                    icon = Icons.Rounded.AutoAwesome,
                    imageRes = NovaCatalog.drawableForKey(featuredNft.mediaResKey),
                    onClick = { onOpenNftDetail(featuredNft) }
                )
            )

            // 3. Referral & Invite Promo slide
            add(
                LunaTopSlide(
                    id = "referral_promo",
                    badge = "REFER & EARN +15 USDT",
                    title = "Refer Friends • Earn +15 USDT",
                    subtitle = "Share code ${profile?.referralCode ?: "LUNA1000"} — Referrer earns +15 USDT ($15) & joining user earns +5 USDT ($5) on 100+ USDT deposit.",
                    ctaLabel = "Invite Now",
                    accent = AcidMint,
                    icon = Icons.Rounded.CardGiftcard,
                    imageRes = R.drawable.img_nft_aurora_relic,
                    onClick = onOpenRewards
                )
            )

            // 4. USDT QR Deposit & Withdrawal slide
            add(
                LunaTopSlide(
                    id = "usdt_vault_slide",
                    badge = "USDT PAYMENT MODE",
                    title = "Scan USDT QR or Enter Address",
                    subtitle = "Add USDT via QR code & address or withdraw directly to your USDT wallet.",
                    ctaLabel = "Deposit / Withdraw",
                    accent = NeonViolet,
                    icon = Icons.Rounded.QrCode2,
                    imageRes = R.drawable.img_nft_sonic_wave,
                    onClick = onOpenWallet
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 164.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (bulkMode && totalBulkUnits > 0) 112.dp else 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
        // LunaNFT Brand Header + USDT Wallet Pill
        item(span = { GridItemSpan(maxLineSpan) }) {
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
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "LunaNFT",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text("USDT NFT Marketplace", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .size(44.dp)
                            .border(
                                1.dp,
                                if (announcements.isNotEmpty()) NeonCyan.copy(alpha = 0.65f) else ObsidianBorder,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { showNoticeBoardSheet = true }
                            .testTag("home_notice_board_bell")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notice Board",
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            if (announcements.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 8.dp, end = 8.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(CoralCrimson)
                                )
                            }
                        }
                    }

                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .border(1.dp, AcidMint.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenWallet)
                            .testTag("explore_wallet_chip")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AccountBalanceWallet,
                                contentDescription = "USDT balance",
                                tint = AcidMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = profile?.let { "${"%,.2f".format(it.usdcBalance)} USDT" } ?: "0.00 USDT",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Top Auto-Scrolling Banner Slider (Announcements, Referrals, New NFTs, USDT Payment)
        item(span = { GridItemSpan(maxLineSpan) }) {
            LunaTopBannerSlider(slides = topSlides)
        }

        // Official 100% Real Platform Authenticity, Anti-Fake Warning & Upcoming Own Blockchain Banner
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.2.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(AcidMint.copy(alpha = 0.75f), NeonCyan.copy(alpha = 0.75f), AmberGold.copy(alpha = 0.75f))
                        ),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .testTag("official_authenticity_trust_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    AcidMint.copy(alpha = 0.11f),
                                    ObsidianCard,
                                    AmberGold.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "100% Real Official Platform",
                                tint = AcidMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "100% REAL OFFICIAL PLATFORM",
                                style = MaterialTheme.typography.labelLarge,
                                color = AcidMint,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            color = NeonCyan.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "OWN BLOCKCHAIN SOON",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = "यह NFT मार्केट का 100% रियल और ऑफिशियल प्लेटफॉर्म है। हमें पता है हमारे नाम से बहुत सारे फेक प्रोजेक्ट आए हैं और आगे भी आते रहेंगे — कृपया फेक ऐप्स व फेक लिंक्स से सावधान रहें।",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )

                    Surface(
                        color = AmberGold.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = "🚀 जल्द ही हमारी खुद की ऑफिशियल ब्लॉकचेन (Own Blockchain) भी लॉन्च होने वाली है! • Beware of fake copycat projects — stay safe on the official LunaNFT app & website.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Quick Actions Bar (Reserve, Vaults, History, Market, Profile)
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                    label = "Vaults",
                    accent = AcidMint,
                    onClick = onOpenEarn,
                    modifier = Modifier.weight(1f).testTag("home_quick_stake")
                )
                ExploreQuickTile(
                    icon = Icons.Rounded.History,
                    label = "History",
                    accent = NeonCyan,
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f).testTag("home_quick_history")
                )
                ExploreQuickTile(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    label = "Market",
                    accent = NeonViolet,
                    onClick = onOpenMarket,
                    modifier = Modifier.weight(1f).testTag("home_quick_market")
                )
                ExploreQuickTile(
                    icon = Icons.Rounded.Person,
                    label = "Profile",
                    accent = AmberGold,
                    onClick = onOpenRewards,
                    modifier = Modifier.weight(1f).testTag("home_quick_profile")
                )
            }
        }

        // Notice Board Card (Live Admin Notices + Official Platform Updates)
        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .clickable { showNoticeBoardSheet = true }
                    .testTag("home_notice_board_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = NeonCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = "Notice Board",
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Notice Board",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Surface(
                                color = if (announcements.isNotEmpty()) CoralCrimson.copy(alpha = 0.18f) else AcidMint.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (announcements.isNotEmpty()) "${announcements.size} Live" else "Official",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (announcements.isNotEmpty()) CoralCrimson else AcidMint,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "View All →",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NeonCyan
                        )
                    }

                    if (announcements.isNotEmpty()) {
                        announcements.take(2).forEach { ann ->
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = ann.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ann.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "24H Reserve Profit: +${"%.1f".format(reserve24hProfitPercent)}% USDT Bonus",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AcidMint
                                )
                                Text(
                                    text = "100% USDT Marketplace • 1 reserve per NFT every 24H • Unlimited Staking available for any duration.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search & Filter Bar
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search LunaNFT items, collections", color = TextMuted) },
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
                    color = if (bulkMode) AcidMint else ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .height(54.dp)
                        .border(
                            1.dp,
                            if (bulkMode) AcidMint else AcidMint.copy(alpha = 0.55f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            bulkMode = !bulkMode
                            if (!bulkMode) {
                                bulkCart = emptyMap()
                                bulkNftLookup = emptyMap()
                            }
                        }
                        .testTag("explore_bulk_mode_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ShoppingCart,
                            contentDescription = "Bulk Buy NFTs",
                            tint = if (bulkMode) ObsidianVoid else AcidMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (bulkMode && totalBulkUnits > 0) "Bulk ($totalBulkUnits)" else "Bulk",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (bulkMode) ObsidianVoid else AcidMint
                        )
                    }
                }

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

        // Category Chips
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

        // Bulk Buy Mode Helper Banner
        if (bulkMode) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    color = AcidMint.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .testTag("explore_bulk_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bulk Buy Mode Active",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcidMint
                            )
                            Text(
                                text = "Tap Buy Now NFTs to select & set 1–50x quantity (USDT)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val eligibleVisible = visibleNfts.filter { nft ->
                            nft.listed && nft.listingType == "BUY_NOW" && (nft.showcaseOnly || nft.ownerId != profile?.userId)
                        }
                        if (eligibleVisible.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    val updatedCart = bulkCart.toMutableMap()
                                    val updatedLookup = bulkNftLookup.toMutableMap()
                                    eligibleVisible.forEach { nft ->
                                        if ((updatedCart[nft.id] ?: 0) == 0) {
                                            updatedCart[nft.id] = 1
                                        }
                                        updatedLookup[nft.id] = nft
                                    }
                                    bulkCart = updatedCart
                                    bulkNftLookup = updatedLookup
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Select All", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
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
                        val isBulkEligible = nft.listed &&
                            nft.listingType == "BUY_NOW" &&
                            (nft.showcaseOnly || nft.ownerId != profile?.userId)
                        val selectedQty = bulkCart[nft.id] ?: 0
                        NftMarketplaceCard(
                            nft = nft,
                            bulkMode = bulkMode,
                            bulkEligible = isBulkEligible,
                            selectedQty = selectedQty,
                            onClick = { onOpenNftDetail(nft) },
                            onToggleBulkSelect = {
                                if (isBulkEligible) {
                                    val updated = bulkCart.toMutableMap()
                                    val lookup = bulkNftLookup.toMutableMap()
                                    if (selectedQty > 0) {
                                        updated.remove(nft.id)
                                    } else {
                                        updated[nft.id] = 1
                                        lookup[nft.id] = nft
                                    }
                                    bulkCart = updated
                                    bulkNftLookup = lookup
                                } else {
                                    onOpenNftDetail(nft)
                                }
                            },
                            onChangeBulkQty = { newQty ->
                                val updated = bulkCart.toMutableMap()
                                val lookup = bulkNftLookup.toMutableMap()
                                if (newQty <= 0) {
                                    updated.remove(nft.id)
                                } else {
                                    updated[nft.id] = newQty.coerceIn(1, 50)
                                    lookup[nft.id] = nft
                                }
                                bulkCart = updated
                                bulkNftLookup = lookup
                            }
                        )
                    }
                }
            }
        }
        }

        // Floating Sticky Bulk Checkout Bar
        if (bulkMode && selectedBulkPairs.isNotEmpty()) {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .border(1.4.dp, AcidMint.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                    .testTag("explore_bulk_checkout_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$totalBulkUnits NFT${if (totalBulkUnits > 1) "s" else ""} • ${selectedBulkPairs.size} item${if (selectedBulkPairs.size > 1) "s" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${"%,.2f".format(totalBulkCostUsdt)} USDT",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = AcidMint
                        )
                    }

                    TextButton(
                        onClick = {
                            bulkCart = emptyMap()
                            bulkNftLookup = emptyMap()
                        }
                    ) {
                        Text("Clear", color = TextSecondary)
                    }

                    Button(
                        onClick = { showBulkConfirmSheet = true },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcidMint,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("explore_bulk_checkout_button")
                    ) {
                        Icon(
                            Icons.Rounded.ShoppingCartCheckout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bulk Buy", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Bulk Purchase Confirmation Bottom Sheet
    if (showBulkConfirmSheet && selectedBulkPairs.isNotEmpty()) {
        val availableBalance = profile?.usdcBalance ?: 0.0
        val hasEnoughUsdt = availableBalance >= totalBulkCostUsdt
        val bonusLuna = totalBulkUnits * 75L

        ModalBottomSheet(
            onDismissRequest = { showBulkConfirmSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Bulk Buy Order",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "USDT Only • Instant Multi-NFT Settlement",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                    Surface(
                        color = AcidMint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "$totalBulkUnits NFTs",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AcidMint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Selected items breakdown
                selectedBulkPairs.forEach { (nft, qty) ->
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = nft.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${"%,.2f".format(nft.priceCrypto)} USDT × $qty = ${"%,.2f".format(nft.priceCrypto * qty)} USDT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcidMint
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    color = ObsidianElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable {
                                            val updated = bulkCart.toMutableMap()
                                            if (qty <= 1) updated.remove(nft.id) else updated[nft.id] = qty - 1
                                            bulkCart = updated
                                            if (updated.isEmpty()) showBulkConfirmSheet = false
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = TextPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    text = "${qty}x",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                Surface(
                                    color = ObsidianElevated,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clickable {
                                            val updated = bulkCart.toMutableMap()
                                            updated[nft.id] = (qty + 1).coerceAtMost(50)
                                            bulkCart = updated
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = AcidMint, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Cost & Wallet Summary
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total NFTs", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("$totalBulkUnits Editions", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Available USDT Balance", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text(
                                text = "${"%,.2f".format(availableBalance)} USDT",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (hasEnoughUsdt) NeonCyan else CoralCrimson
                            )
                        }
                        HorizontalDivider(color = ObsidianBorder)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Payable", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "${"%,.2f".format(totalBulkCostUsdt)} USDT",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = AcidMint
                            )
                        }
                    }
                }

                if (!hasEnoughUsdt) {
                    Surface(
                        color = CoralCrimson.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "Need ${"%,.2f".format(totalBulkCostUsdt - availableBalance)} more USDT",
                                style = MaterialTheme.typography.labelMedium,
                                color = CoralCrimson,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                showBulkConfirmSheet = false
                                onOpenWallet()
                            }) {
                                Text("Deposit USDT", color = NeonCyan, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { showBulkConfirmSheet = false },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Button(
                        onClick = {
                            onBulkBuy(selectedBulkPairs)
                            showBulkConfirmSheet = false
                            bulkCart = emptyMap()
                            bulkNftLookup = emptyMap()
                            bulkMode = false
                        },
                        enabled = !isBusy && hasEnoughUsdt,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AcidMint,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.7f)
                            .height(50.dp)
                            .testTag("confirm_bulk_buy_button")
                    ) {
                        Text(
                            text = if (isBusy) "Processing..." else "Confirm Bulk Buy",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }

    if (showFilterSheet) {
        var tempRarity by remember { mutableStateOf(filterState.rarity) }
        var tempListing by remember { mutableStateOf(filterState.listingType) }
        var tempMaxPrice by remember { mutableDoubleStateOf(filterState.maxPrice.coerceIn(50.0, 5000.0)) }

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
                    "Max Price: ${"%,.0f".format(tempMaxPrice)} USDT",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan
                )
                Slider(
                    value = tempMaxPrice.toFloat(),
                    onValueChange = { tempMaxPrice = it.toDouble() },
                    valueRange = 50f..5000f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onApplyFilters("All", tempRarity, tempListing, tempMaxPrice)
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

    if (showNoticeBoardSheet) {
        val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
        ModalBottomSheet(
            onDismissRequest = { showNoticeBoardSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = "Notice Board",
                            tint = NeonCyan,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "Notice Board",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Official LunaNFT Announcements & Platform Updates",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                    }
                    IconButton(onClick = { showNoticeBoardSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Notice Board", tint = TextSecondary)
                    }
                }

                if (announcements.isNotEmpty()) {
                    announcements.forEach { ann ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = ann.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberGold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ann.createdAt?.toDate()?.let { createdDate ->
                                        Text(
                                            text = dateFormatter.format(createdDate),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                                Text(
                                    text = ann.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "Welcome to LunaNFT",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            Text(
                                text = "All official platform announcements published by Admin will appear here instantly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Official Platform Guidelines Notice
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Text(
                            text = "Platform Rules & Highlights",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcidMint
                        )
                        Text(
                            text = "• 1 NFT / Day Reserve & Sell: Reserve 1 NFT per day and sell 1 NFT per day for +${"%.1f".format(reserve24hProfitPercent)}% USDT profit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "• 30-Day Staking: Stake your NFT or USDT for 30 days to earn 5.0% USDT per day (150% in 30 days).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "• 100% USDT Marketplace: Deposits and withdrawals are processed securely in USDT.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun LunaTopBannerSlider(slides: List<LunaTopSlide>) {
    if (slides.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { slides.size })

    LaunchedEffect(slides.size) {
        if (slides.size > 1) {
            while (true) {
                delay(4200L)
                val next = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("luna_top_slider")
    ) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp)
        ) { page ->
            val slide = slides[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.2.dp, slide.accent.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                    .clickable(onClick = slide.onClick)
                    .testTag("top_slide_$page")
            ) {
                Image(
                    painter = painterResource(id = slide.imageRes),
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.94f),
                                    ObsidianVoid.copy(alpha = 0.72f),
                                    ObsidianVoid.copy(alpha = 0.25f)
                                )
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = slide.accent.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(0.8.dp, slide.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(slide.icon, contentDescription = null, tint = slide.accent, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = slide.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = slide.accent
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(NovaPillGradient)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = slide.ctaLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ObsidianVoid
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Slide indicator dots
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            repeat(slides.size) { index ->
                val active = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(6.dp)
                        .width(if (active) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (active) NeonCyan else ObsidianBorder)
                )
            }
        }
    }
}

@Composable
fun NftMarketplaceCard(
    nft: NftItem,
    onClick: () -> Unit,
    bulkMode: Boolean = false,
    bulkEligible: Boolean = true,
    selectedQty: Int = 0,
    onToggleBulkSelect: () -> Unit = {},
    onChangeBulkQty: (Int) -> Unit = {}
) {
    val isSelected = bulkMode && selectedQty > 0
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) AcidMint else ObsidianBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable {
                if (bulkMode) onToggleBulkSelect() else onClick()
            }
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
                if (bulkMode && bulkEligible) {
                    Surface(
                        color = if (isSelected) AcidMint else ObsidianVoid.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .border(
                                1.dp,
                                if (isSelected) AcidMint else AcidMint.copy(alpha = 0.65f),
                                RoundedCornerShape(10.dp)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                contentDescription = if (isSelected) "Selected for bulk buy" else "Add to bulk order",
                                tint = if (isSelected) ObsidianVoid else AcidMint,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isSelected) "${selectedQty}x" else "Add",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) ObsidianVoid else AcidMint
                            )
                        }
                    }
                }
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
                        text = "${"%,.2f".format(shown)} USDT",
                        style = MaterialTheme.typography.labelLarge,
                        color = AcidMint
                    )
                }
            }
            if (isSelected) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = AcidMint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { onChangeBulkQty(selectedQty - 1) }
                                .testTag("bulk_qty_minus_${nft.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = TextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "${selectedQty}x • ${"%,.0f".format(nft.priceCrypto * selectedQty)} USDT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AcidMint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = AcidMint,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .size(28.dp)
                                .clickable { onChangeBulkQty((selectedQty + 1).coerceAtMost(50)) }
                                .testTag("bulk_qty_plus_${nft.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = ObsidianVoid, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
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
