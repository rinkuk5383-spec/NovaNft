package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveStake
import com.example.data.model.AppInstallRecord
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.components.WalletQrCanvas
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
import com.example.ui.theme.ProfileGreenSurface
import com.example.ui.theme.ProfileRedSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class AdminAnalyticsSummary(
    val totalDownloads: Int,
    val totalRegistered: Int,
    val depositorUsersCount: Int,
    val totalDepositTxCount: Int,
    val totalDepositedUsd: Double,
    val withdrawerUsersCount: Int,
    val totalWithdrawalTxCount: Int,
    val totalWithdrawnUsd: Double,
    val activeReservesCount: Int,
    val totalReservedUsd: Double,
    val activeStakesCount: Int,
    val totalStakedNova: Long,
    val totalNfts: Int,
    val totalTransactions: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    platformConfig: PlatformConfig,
    usersState: UiState<List<UserProfile>>,
    nftsState: UiState<List<NftItem>>,
    transactionsState: UiState<List<WalletTransaction>>,
    announcementsState: UiState<List<PlatformAnnouncement>>,
    installsState: UiState<List<AppInstallRecord>>,
    allReservations: List<NftReservation> = emptyList(),
    allStakes: List<ActiveStake> = emptyList(),
    platformUsdtAddress: String = NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS,
    platformUsdtNetwork: String = NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK,
    modeBadge: String = "ADMIN",
    onSignOut: () -> Unit,
    onUpdateConfig: (commission: Double, referralBonus: Long, checkInBonus: Long, bannerTitle: String) -> Unit,
    onUpdateUsdtConfig: (address: String, network: String) -> Unit = { _, _ -> },
    onModerateNft: (nftId: String, verified: Boolean, featured: Boolean, listed: Boolean, visibility: String) -> Unit,
    onDeleteNft: (nftId: String) -> Unit,
    onAdjustUserPoints: (userId: String, newPoints: Long) -> Unit,
    onPublishAnnouncement: (title: String, message: String) -> Unit,
    onToggleAnnouncement: (announcementId: String, published: Boolean) -> Unit,
    onDeleteAnnouncement: (announcementId: String) -> Unit,
    onCancelCustomerReservation: (userId: String, reservationId: String) -> Unit = { _, _ -> },
    onReleaseCustomerStake: (userId: String, stakeId: String) -> Unit = { _, _ -> }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Analytics & Rules", "Customer Ledger", "Reserves & Stakes", "NFTs", "Transactions")

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val remoteNfts = (nftsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val installs = (installsState as? UiState.Success)?.data ?: emptyList()

    val summary = remember(users, remoteNfts, transactions, installs, allReservations, allStakes) {
        val depositTxs = transactions.filter { it.txType == "DEPOSIT" }
        val withdrawTxs = transactions.filter { it.txType == "WITHDRAW" }

        val depositorIds = (
            users.filter { it.depositCount > 0L || it.totalDepositedUsd > 0.0 }.map { it.userId } +
                depositTxs.map { it.userId }
            ).filter { it.isNotBlank() }.toSet()

        val withdrawerIds = (
            users.filter { it.withdrawalCount > 0L || it.totalWithdrawnUsd > 0.0 }.map { it.userId } +
                withdrawTxs.map { it.userId }
            ).filter { it.isNotBlank() }.toSet()

        val totalDepositedUsd = maxOf(
            users.sumOf { it.totalDepositedUsd },
            depositTxs.sumOf { it.amount * NovaCatalog.usdPricePerToken(it.currency) }
        )
        val totalWithdrawnUsd = maxOf(
            users.sumOf { it.totalWithdrawnUsd },
            withdrawTxs.sumOf { it.amount * NovaCatalog.usdPricePerToken(it.currency) }
        )
        val activeRes = allReservations.filter { it.status == "RESERVED" }
        val activeStk = allStakes.filter { it.status == "ACTIVE" }

        AdminAnalyticsSummary(
            totalDownloads = maxOf(installs.size, users.size),
            totalRegistered = users.size,
            depositorUsersCount = depositorIds.size,
            totalDepositTxCount = maxOf(users.sumOf { it.depositCount }.toInt(), depositTxs.size),
            totalDepositedUsd = totalDepositedUsd,
            withdrawerUsersCount = withdrawerIds.size,
            totalWithdrawalTxCount = maxOf(users.sumOf { it.withdrawalCount }.toInt(), withdrawTxs.size),
            totalWithdrawnUsd = totalWithdrawnUsd,
            activeReservesCount = activeRes.size,
            totalReservedUsd = activeRes.sumOf { it.priceUsd },
            activeStakesCount = activeStk.size,
            totalStakedNova = activeStk.sumOf { it.stakedNovaAmount },
            totalNfts = remoteNfts.size,
            totalTransactions = transactions.size
        )
    }

    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var ledgerUser by remember { mutableStateOf<UserProfile?>(null) }
    var deletingNft by remember { mutableStateOf<NftItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("LunaNFT Admin", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("USDT Marketplace & Customer Analytics", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    color = NeonViolet.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.border(1.dp, NeonViolet.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = modeBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_sign_out_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out admin", tint = CoralCrimson)
                }
            }
        }

        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianSurface,
            contentColor = NeonCyan,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { index, title ->
                val badgeCount = when (index) {
                    1 -> " (${users.size})"
                    2 -> " (${allReservations.size + allStakes.size})"
                    3 -> " (${remoteNfts.size})"
                    4 -> " (${transactions.size})"
                    else -> ""
                }
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = "$title$badgeCount",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedTab == index) NeonCyan else TextSecondary
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_$index")
                )
            }
        }

        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxSize()
            ) {
                when (selectedTab) {
                    0 -> AdminOverviewAndRulesTab(
                        platformConfig = platformConfig,
                        platformUsdtAddress = platformUsdtAddress,
                        platformUsdtNetwork = platformUsdtNetwork,
                        summary = summary,
                        announcements = announcements,
                        onUpdateConfig = onUpdateConfig,
                        onUpdateUsdtConfig = onUpdateUsdtConfig,
                        onPublishAnnouncement = onPublishAnnouncement,
                        onToggleAnnouncement = onToggleAnnouncement,
                        onDeleteAnnouncement = onDeleteAnnouncement
                    )
                    1 -> AdminUsersTab(
                        usersState = usersState,
                        transactions = transactions,
                        onQuickGrantPoints = { user, delta ->
                            onAdjustUserPoints(user.userId, (user.novaPoints + delta).coerceAtLeast(0L))
                        },
                        onEditUserPoints = { editingUser = it },
                        onOpenFullLedger = { ledgerUser = it }
                    )
                    2 -> AdminReservesStakesTab(
                        reservations = allReservations,
                        stakes = allStakes,
                        users = users,
                        onCancelCustomerReservation = onCancelCustomerReservation,
                        onReleaseCustomerStake = onReleaseCustomerStake
                    )
                    3 -> AdminNftsTab(
                        nftsState = nftsState,
                        onModerateNft = onModerateNft,
                        onRequestDeleteNft = { deletingNft = it }
                    )
                    4 -> AdminTransactionsTab(
                        transactionsState = transactionsState,
                        users = users
                    )
                }
            }
        }
    }

    ledgerUser?.let { customer ->
        AdminCustomerLedgerSheet(
            customer = customer,
            allTransactions = transactions,
            onDismiss = { ledgerUser = null }
        )
    }

    editingUser?.let { targetUser ->
        var pointsInput by remember(targetUser) { mutableStateOf(targetUser.novaPoints.toString()) }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            containerColor = ObsidianSurface,
            title = { Text("Adjust LUNA Points", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${targetUser.displayName} (${targetUser.email ?: targetUser.userId.take(10)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = pointsInput,
                        onValueChange = { pointsInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("New LUNA Points Balance") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = pointsInput.toLongOrNull() ?: targetUser.novaPoints
                        onAdjustUserPoints(targetUser.userId, parsed)
                        editingUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid)
                ) {
                    Text("Save Balance")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingUser = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    deletingNft?.let { nft ->
        AlertDialog(
            onDismissRequest = { deletingNft = null },
            containerColor = ObsidianSurface,
            title = { Text("Remove NFT Listing?", color = TextPrimary) },
            text = {
                Text(
                    "Permanently delete \"${nft.title}\"? This cannot be undone.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNft(nft.id)
                        deletingNft = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson, contentColor = TextPrimary)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingNft = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminOverviewAndRulesTab(
    platformConfig: PlatformConfig,
    platformUsdtAddress: String,
    platformUsdtNetwork: String,
    summary: AdminAnalyticsSummary,
    announcements: List<PlatformAnnouncement>,
    onUpdateConfig: (commission: Double, referralBonus: Long, checkInBonus: Long, bannerTitle: String) -> Unit,
    onUpdateUsdtConfig: (address: String, network: String) -> Unit,
    onPublishAnnouncement: (title: String, message: String) -> Unit,
    onToggleAnnouncement: (announcementId: String, published: Boolean) -> Unit,
    onDeleteAnnouncement: (announcementId: String) -> Unit
) {
    var commissionText by remember(platformConfig) { mutableStateOf(platformConfig.commissionPercent.toString()) }
    var referralBonusText by remember(platformConfig) { mutableStateOf(platformConfig.referralBonusPoints.toString()) }
    var checkInText by remember(platformConfig) { mutableStateOf(platformConfig.dailyCheckInPoints.toString()) }
    var bannerText by remember(platformConfig) { mutableStateOf(platformConfig.featuredBannerTitle) }

    var usdtAddressInput by remember(platformUsdtAddress) { mutableStateOf(platformUsdtAddress) }
    var usdtNetworkInput by remember(platformUsdtNetwork) { mutableStateOf(platformUsdtNetwork) }

    var announceTitle by remember { mutableStateOf("") }
    var announceMessage by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Core Customer & Fund Counting Dashboard
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Live Customer & Fund Counting", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(
                        icon = Icons.Rounded.DownloadDone,
                        label = "App Downloads",
                        value = summary.totalDownloads.toString(),
                        subValue = "${summary.totalRegistered} registered",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Rounded.Group,
                        label = "Registered Users",
                        value = summary.totalRegistered.toString(),
                        subValue = if (summary.totalDownloads > 0) {
                            "${(summary.totalRegistered * 100 / summary.totalDownloads)}% signup rate"
                        } else "0% signup rate",
                        accent = NeonViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(
                        icon = Icons.Rounded.AddCard,
                        label = "Users Added Funds",
                        value = summary.depositorUsersCount.toString(),
                        subValue = "${summary.totalDepositTxCount} txns • ${"%,.0f".format(summary.totalDepositedUsd)} USDT",
                        accent = AcidMint,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Rounded.AccountBalance,
                        label = "Users Withdrew",
                        value = summary.withdrawerUsersCount.toString(),
                        subValue = "${summary.totalWithdrawalTxCount} txns • ${"%,.0f".format(summary.totalWithdrawnUsd)} USDT",
                        accent = CoralCrimson,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(
                        icon = Icons.Rounded.BookmarkAdded,
                        label = "Active Reserves",
                        value = summary.activeReservesCount.toString(),
                        subValue = "${"%,.0f".format(summary.totalReservedUsd)} USDT reserved",
                        accent = AmberGold,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Rounded.WorkspacePremium,
                        label = "Active Stakes",
                        value = summary.activeStakesCount.toString(),
                        subValue = "${summary.totalStakedNova} LUNA staked",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("NET PLATFORM USDT FLOW", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            val netFlow = summary.totalDepositedUsd - summary.totalWithdrawnUsd
                            Text(
                                text = "${if (netFlow >= 0) "+" else "-"}${"%,.2f".format(kotlin.math.abs(netFlow))} USDT",
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (netFlow >= 0) AcidMint else CoralCrimson
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("NFTs: ${summary.totalNfts} • Txns: ${summary.totalTransactions}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("Fee: ${"%.1f".format(platformConfig.commissionPercent)}%", style = MaterialTheme.typography.labelSmall, color = AmberGold)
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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Marketplace Fee & Reward Rules", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    OutlinedTextField(
                        value = bannerText,
                        onValueChange = { bannerText = it },
                        label = { Text("Featured Banner Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_banner_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = commissionText,
                            onValueChange = { commissionText = it },
                            label = { Text("Fee %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = referralBonusText,
                            onValueChange = { referralBonusText = it },
                            label = { Text("Referral LUNA") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = checkInText,
                            onValueChange = { checkInText = it },
                            label = { Text("Check-In") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onUpdateConfig(
                                commissionText.toDoubleOrNull() ?: 2.5,
                                referralBonusText.toLongOrNull() ?: 250L,
                                checkInText.toLongOrNull() ?: 50L,
                                bannerText
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_rules_button")
                    ) {
                        Text("Save Platform Rules")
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
                    .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = AcidMint)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("USDT Payment Mode (Customer Deposit QR)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("All customer NFT trades, deposits & withdrawals run strictly in USDT.", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WalletQrCanvas(
                            address = usdtAddressInput.ifBlank { NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS },
                            modifier = Modifier.size(104.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Active Network", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(NovaCatalog.usdtNetworks) { net ->
                                    val selected = usdtNetworkInput == net
                                    FilterChip(
                                        selected = selected,
                                        onClick = { usdtNetworkInput = net },
                                        label = { Text(net.substringBefore(" ")) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AcidMint,
                                            selectedLabelColor = ObsidianVoid,
                                            containerColor = ObsidianElevated,
                                            labelColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("admin_usdt_net_${net.substringBefore(" ")}")
                                    )
                                }
                            }
                            Text(
                                text = "Preview QR encodes this live receiving USDT address for customer deposits.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                    OutlinedTextField(
                        value = usdtAddressInput,
                        onValueChange = { usdtAddressInput = it },
                        label = { Text("Platform Receiving USDT Address ($usdtNetworkInput)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_usdt_address_input")
                    )
                    Button(
                        onClick = {
                            if (usdtAddressInput.trim().length >= 10) {
                                onUpdateUsdtConfig(usdtAddressInput.trim(), usdtNetworkInput)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_save_usdt_config_button")
                    ) {
                        Text("Save USDT QR & Receiving Address")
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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Campaign, contentDescription = null, tint = NeonViolet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Broadcast Push Announcement", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    OutlinedTextField(
                        value = announceTitle,
                        onValueChange = { announceTitle = it },
                        label = { Text("Announcement Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_announce_title_input")
                    )
                    OutlinedTextField(
                        value = announceMessage,
                        onValueChange = { announceMessage = it },
                        label = { Text("Message") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_announce_message_input")
                    )
                    Button(
                        onClick = {
                            if (announceTitle.isNotBlank() && announceMessage.isNotBlank()) {
                                onPublishAnnouncement(announceTitle, announceMessage)
                                announceTitle = ""
                                announceMessage = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = TextPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_publish_announcement_button")
                    ) {
                        Text("Send Announcement")
                    }
                }
            }
        }

        if (announcements.isNotEmpty()) {
            item {
                Text("Published Broadcasts (${announcements.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            items(announcements, key = { it.id }) { ann ->
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ann.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(ann.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Switch(
                            checked = ann.published,
                            onCheckedChange = { onToggleAnnouncement(ann.id, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = NeonCyan)
                        )
                        IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete announcement", tint = CoralCrimson)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    usersState: UiState<List<UserProfile>>,
    transactions: List<WalletTransaction>,
    onQuickGrantPoints: (UserProfile, Long) -> Unit,
    onEditUserPoints: (UserProfile) -> Unit,
    onOpenFullLedger: (UserProfile) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var fundFilter by remember { mutableStateOf("All") }

    val txByUser = remember(transactions) { transactions.groupBy { it.userId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdminSearchBar(
            value = search,
            onValueChange = { search = it },
            placeholder = "Search customer by name, email, mobile, or wallet"
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "Added Funds", "Withdrew", "No Deposits")) { mode ->
                val chipAccent = when (mode) {
                    "Added Funds" -> AcidMint
                    "Withdrew" -> CoralCrimson
                    else -> NeonCyan
                }
                FilterChip(
                    selected = fundFilter == mode,
                    onClick = { fundFilter = mode },
                    label = { Text(mode) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = chipAccent.copy(alpha = 0.22f),
                        selectedLabelColor = chipAccent,
                        containerColor = ObsidianCard,
                        labelColor = if (mode == "Added Funds" || mode == "Withdrew") chipAccent.copy(alpha = 0.85f) else TextSecondary
                    )
                )
            }
        }

        // Color status legend for Admin
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(AcidMint)
                )
                Text("Green = Fund Added", style = MaterialTheme.typography.labelSmall, color = AcidMint)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(CoralCrimson)
                )
                Text("Red = Withdrew", style = MaterialTheme.typography.labelSmall, color = CoralCrimson)
            }
        }

        when (usersState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBanner(usersState.message)
            is UiState.Success -> {
                val q = search.trim().lowercase()
                val filtered = remember(usersState.data, q, fundFilter, txByUser) {
                    usersState.data.filter { u ->
                        val uTxs = txByUser[u.userId].orEmpty()
                        val hasDeposit = u.depositCount > 0L || u.totalDepositedUsd > 0.0 || uTxs.any { it.txType == "DEPOSIT" }
                        val hasWithdraw = u.withdrawalCount > 0L || u.totalWithdrawnUsd > 0.0 || uTxs.any { it.txType == "WITHDRAW" }
                        val matchesQ = q.isBlank() ||
                            u.displayName.lowercase().contains(q) ||
                            (u.username?.lowercase()?.contains(q) == true) ||
                            (u.email?.lowercase()?.contains(q) == true) ||
                            (u.phoneNumber?.contains(q) == true) ||
                            u.referralCode.lowercase().contains(q) ||
                            u.walletAddress.lowercase().contains(q)
                        val matchesFund = when (fundFilter) {
                            "Added Funds" -> hasDeposit
                            "Withdrew" -> hasWithdraw
                            "No Deposits" -> !hasDeposit
                            else -> true
                        }
                        matchesQ && matchesFund
                    }
                }

                if (filtered.isEmpty()) {
                    AdminEmptyCard("No registered customers match this filter yet.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
                            val uTxs = txByUser[user.userId].orEmpty()
                            val depCount = maxOf(user.depositCount.toInt(), uTxs.count { it.txType == "DEPOSIT" })
                            val depUsd = maxOf(
                                user.totalDepositedUsd,
                                uTxs.filter { it.txType == "DEPOSIT" }.sumOf { it.amount * NovaCatalog.usdPricePerToken(it.currency) }
                            )
                            val wdCount = maxOf(user.withdrawalCount.toInt(), uTxs.count { it.txType == "WITHDRAW" })
                            val wdUsd = maxOf(
                                user.totalWithdrawnUsd,
                                uTxs.filter { it.txType == "WITHDRAW" }.sumOf { it.amount * NovaCatalog.usdPricePerToken(it.currency) }
                            )

                            val fundVisualStatus = resolveCustomerFundVisualStatus(
                                user = user,
                                userTransactions = uTxs,
                                activeFilter = fundFilter
                            )
                            val cardContainerColor = when (fundVisualStatus) {
                                CustomerFundVisualStatus.DEPOSITED -> ProfileGreenSurface
                                CustomerFundVisualStatus.WITHDRAWN -> ProfileRedSurface
                                CustomerFundVisualStatus.NONE -> ObsidianCard
                            }
                            val cardBorderColor = when (fundVisualStatus) {
                                CustomerFundVisualStatus.DEPOSITED -> AcidMint.copy(alpha = 0.85f)
                                CustomerFundVisualStatus.WITHDRAWN -> CoralCrimson.copy(alpha = 0.85f)
                                CustomerFundVisualStatus.NONE -> ObsidianBorder
                            }
                            val profileAccent = when (fundVisualStatus) {
                                CustomerFundVisualStatus.DEPOSITED -> AcidMint
                                CustomerFundVisualStatus.WITHDRAWN -> CoralCrimson
                                CustomerFundVisualStatus.NONE -> NeonCyan
                            }
                            val statusLabel = when (fundVisualStatus) {
                                CustomerFundVisualStatus.DEPOSITED -> "FUND ADDED"
                                CustomerFundVisualStatus.WITHDRAWN -> "WITHDREW"
                                CustomerFundVisualStatus.NONE -> null
                            }

                            Surface(
                                color = cardContainerColor,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (fundVisualStatus == CustomerFundVisualStatus.NONE) 1.dp else 1.5.dp,
                                        color = cardBorderColor,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .testTag("customer_profile_card_${user.userId}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(profileAccent.copy(alpha = 0.24f))
                                                .border(1.5.dp, profileAccent, CircleShape)
                                        ) {
                                            Text(
                                                text = (user.displayName.firstOrNull() ?: 'U').uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = profileAccent
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    user.displayName,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (statusLabel != null) {
                                                    Surface(
                                                        color = profileAccent.copy(alpha = 0.2f),
                                                        shape = RoundedCornerShape(6.dp),
                                                        modifier = Modifier.border(
                                                            1.dp,
                                                            profileAccent.copy(alpha = 0.65f),
                                                            RoundedCornerShape(6.dp)
                                                        )
                                                    ) {
                                                        Text(
                                                            text = statusLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = profileAccent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            val handleAndEmail = listOfNotNull(
                                                user.username?.takeIf { it.isNotBlank() }?.let { "@$it" },
                                                user.email?.takeIf { it.isNotBlank() }
                                            ).joinToString(" • ")
                                            if (handleAndEmail.isNotBlank()) {
                                                Text(handleAndEmail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            }
                                            if (!user.phoneNumber.isNullOrBlank()) {
                                                Text(
                                                    "${user.countryCode ?: ""} ${user.phoneNumber}".trim(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = profileAccent
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = AmberGold.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "${user.novaPoints} LUNA",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = AmberGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    // Per-customer Deposit & Withdrawal Ledger Strip
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Surface(
                                            color = AcidMint.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                Text("Fund Added ($depCount)", style = MaterialTheme.typography.labelSmall, color = AcidMint)
                                                Text("$${"%,.2f".format(depUsd)}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            }
                                        }
                                        Surface(
                                            color = CoralCrimson.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                Text("Withdrawn ($wdCount)", style = MaterialTheme.typography.labelSmall, color = CoralCrimson)
                                                Text("$${"%,.2f".format(wdUsd)}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Ref: ${user.referralCode} • Wallet ${user.walletAddress.take(10)}...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            "${"%,.2f".format(user.usdcBalance)} USDT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AcidMint
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { onOpenFullLedger(user) },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .testTag("customer_ledger_button_${user.userId}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Full Ledger", style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onQuickGrantPoints(user, 100L) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("+100", color = AcidMint, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Button(
                                            onClick = { onEditUserPoints(user) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated, contentColor = TextPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(0.9f)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Pts", style = MaterialTheme.typography.labelMedium)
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
}

@Composable
private fun AdminNftsTab(
    nftsState: UiState<List<NftItem>>,
    onModerateNft: (nftId: String, verified: Boolean, featured: Boolean, listed: Boolean, visibility: String) -> Unit,
    onRequestDeleteNft: (NftItem) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdminSearchBar(
            value = search,
            onValueChange = { search = it },
            placeholder = "Search minted NFTs by title, collection, or chain"
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "Verified", "Unverified", "Featured", "Private")) { mode ->
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { filterMode = mode },
                    label = { Text(mode) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan,
                        containerColor = ObsidianCard,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        when (nftsState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBanner(nftsState.message)
            is UiState.Success -> {
                val q = search.trim().lowercase()
                val filtered = remember(nftsState.data, q, filterMode) {
                    nftsState.data.filter { nft ->
                        val matchesQ = q.isBlank() ||
                            nft.title.lowercase().contains(q) ||
                            nft.collectionName.lowercase().contains(q) ||
                            nft.creatorName.lowercase().contains(q) ||
                            nft.blockchain.lowercase().contains(q)
                        val matchesMode = when (filterMode) {
                            "Verified" -> nft.verified
                            "Unverified" -> !nft.verified
                            "Featured" -> nft.featured
                            "Private" -> nft.visibility == "PRIVATE"
                            else -> true
                        }
                        matchesQ && matchesMode
                    }
                }

                if (filtered.isEmpty()) {
                    AdminEmptyCard("No minted NFTs found yet. Customer-minted NFTs appear here for moderation.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { nft ->
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(nft.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                if (nft.verified) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Text(
                                                "${nft.collectionName} • ${nft.blockchain} • ${"%.2f".format(nft.priceCrypto)} ${nft.currencySymbol}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                            Text("Creator: ${nft.creatorName} • Visibility: ${nft.visibility}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                        IconButton(onClick = { onRequestDeleteNft(nft) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete NFT", tint = CoralCrimson)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompactAdminSwitch("Verified", nft.verified) {
                                            onModerateNft(nft.id, it, nft.featured, nft.listed, nft.visibility)
                                        }
                                        CompactAdminSwitch("Featured", nft.featured) {
                                            onModerateNft(nft.id, nft.verified, it, nft.listed, nft.visibility)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompactAdminSwitch("Listed", nft.listed) {
                                            onModerateNft(nft.id, nft.verified, nft.featured, it, nft.visibility)
                                        }
                                        CompactAdminSwitch("Public", nft.visibility == "PUBLIC") { isPub ->
                                            onModerateNft(nft.id, nft.verified, nft.featured, nft.listed, if (isPub) "PUBLIC" else "PRIVATE")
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
}

@Composable
private fun AdminTransactionsTab(
    transactionsState: UiState<List<WalletTransaction>>,
    users: List<UserProfile>
) {
    var txTypeFilter by remember { mutableStateOf("All") }
    val userMap = remember(users) { users.associateBy { it.userId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "DEPOSIT", "WITHDRAW", "MINT", "PURCHASE", "BID", "SEND", "REWARD")) { type ->
                FilterChip(
                    selected = txTypeFilter == type,
                    onClick = { txTypeFilter = type },
                    label = { Text(type) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                        selectedLabelColor = NeonCyan,
                        containerColor = ObsidianCard,
                        labelColor = TextSecondary
                    )
                )
            }
        }

        when (transactionsState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBanner(transactionsState.message)
            is UiState.Success -> {
                val filtered = remember(transactionsState.data, txTypeFilter) {
                    if (txTypeFilter == "All") transactionsState.data
                    else transactionsState.data.filter { it.txType == txTypeFilter }
                }

                if (filtered.isEmpty()) {
                    AdminEmptyCard("No transactions recorded for this filter yet.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { "${it.userId}_${it.id}_${it.txHash}" }) { tx ->
                            val customer = userMap[tx.userId]
                            val accent = when (tx.txType) {
                                "DEPOSIT", "REWARD" -> AcidMint
                                "WITHDRAW", "SEND" -> CoralCrimson
                                "PURCHASE", "MINT" -> NeonCyan
                                "BID" -> AmberGold
                                else -> NeonViolet
                            }
                            val txCardColor = when (tx.txType) {
                                "DEPOSIT" -> ProfileGreenSurface
                                "WITHDRAW" -> ProfileRedSurface
                                else -> ObsidianCard
                            }
                            val txBorderColor = when (tx.txType) {
                                "DEPOSIT" -> AcidMint.copy(alpha = 0.75f)
                                "WITHDRAW" -> CoralCrimson.copy(alpha = 0.75f)
                                else -> ObsidianBorder
                            }
                            Surface(
                                color = txCardColor,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (tx.txType == "DEPOSIT" || tx.txType == "WITHDRAW") 1.5.dp else 1.dp,
                                        color = txBorderColor,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Surface(
                                        color = accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = tx.txType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${customer?.displayName ?: tx.userId.take(10)} • ${tx.chain} • ${tx.counterpartyAddress.take(18)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "Hash: ${tx.txHash.take(16)}...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${"%.2f".format(tx.amount)} ${tx.currency}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = accent
                                        )
                                        Text(tx.status, style = MaterialTheme.typography.labelSmall, color = AcidMint)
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

@Composable
private fun CompactAdminSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        Spacer(modifier = Modifier.width(6.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = NeonCyan)
        )
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    subValue: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(value, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subValue, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AdminSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextMuted) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = TextSecondary)
                }
            }
        },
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
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun AdminLoadingBox() {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().height(180.dp)) {
        CircularProgressIndicator(color = NeonCyan)
    }
}

@Composable
private fun AdminErrorBanner(message: String) {
    Surface(
        color = CoralCrimson.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(message, color = CoralCrimson, modifier = Modifier.padding(14.dp))
    }
}

@Composable
private fun AdminEmptyCard(message: String) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(18.dp))
    }
}
