package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ActiveStake
import com.example.data.model.AppInstallRecord
import com.example.data.model.AppMasterSettings
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.WarningAmber
import com.example.data.model.NftArtVaultCatalog
import com.example.data.model.NftGraphOverride
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VaultNftArtTemplate
import com.example.data.model.WalletTransaction
import com.example.ui.components.LunaProCandlestickChart
import com.example.ui.components.NftArtworkImage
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
    selectedCustomerTransactionsState: UiState<List<WalletTransaction>> = UiState.Success(emptyList()),
    announcementsState: UiState<List<PlatformAnnouncement>>,
    installsState: UiState<List<AppInstallRecord>>,
    allReservations: List<NftReservation> = emptyList(),
    allStakes: List<ActiveStake> = emptyList(),
    platformUsdtAddress: String = NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS,
    platformUsdtNetwork: String = NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK,
    masterSettings: AppMasterSettings = AppMasterSettings(),
    graphOverrides: Map<String, NftGraphOverride> = emptyMap(),
    totalCloudUsersCount: Long? = null,
    usersLimit: Long = 50L,
    transactionsLimit: Long = 60L,
    isSearchingCloudUser: Boolean = false,
    modeBadge: String = "ADMIN",
    onSignOut: () -> Unit,
    onSelectCustomerLedger: (String?) -> Unit = {},
    onLoadMoreUsers: () -> Unit = {},
    onLoadMoreTransactions: () -> Unit = {},
    onSearchCloudUser: (String) -> Unit = {},
    onUpdateConfig: (commission: Double, referralBonus: Long, checkInBonus: Long, bannerTitle: String) -> Unit,
    onUpdateUsdtConfig: (address: String, network: String) -> Unit = { _, _ -> },
    onUpdateMasterSettings: (AppMasterSettings) -> Unit = {},
    onToggleUserFrozen: (userId: String, frozen: Boolean) -> Unit = { _, _ -> },
    onToggleDeviceBlocked: (deviceId: String, blocked: Boolean) -> Unit = { _, _ -> },
    onBlockDeviceAndFreezeUsers: (deviceId: String, userIds: List<String>, blocked: Boolean) -> Unit = { _, _, _ -> },
    onSetNftGraphTrend: (assetKey: String, trendPercent: Float, manualMode: Boolean) -> Unit = { _, _, _ -> },
    onSetGlobalGraphTrend: (Float) -> Unit = {},
    onResetAllGraphsToAuto: () -> Unit = {},
    onResetAllAdminSettings: () -> Unit = {},
    onBulkAdjustAllNftPrices: (Float) -> Unit = {},
    onCreateNft: (
        title: String,
        description: String,
        collectionName: String,
        category: String,
        rarity: String,
        blockchain: String,
        listingType: String,
        priceUsdt: Double,
        royaltyPercent: Int,
        mediaResKey: String,
        localMediaUri: String?,
        verified: Boolean,
        featured: Boolean,
        listed: Boolean,
        visibility: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onPublishVaultArt: (VaultNftArtTemplate) -> Unit = {},
    onReplaceOldNftWithVaultArt: (oldNftId: String, newTemplate: VaultNftArtTemplate) -> Unit = { _, _ -> },
    onBatchPublishVaultArts: (List<VaultNftArtTemplate>) -> Unit = {},
    onUpdateNftPrice: (nftId: String, newPriceUsdt: Double, listingType: String) -> Unit = { _, _, _ -> },
    onModerateNft: (nftId: String, verified: Boolean, featured: Boolean, listed: Boolean, visibility: String) -> Unit,
    onDeleteNft: (nftId: String) -> Unit,
    onAdjustUserPoints: (userId: String, newPoints: Long) -> Unit,
    onAdjustUserUsdt: (userId: String, newUsdtBalance: Double) -> Unit = { _, _ -> },
    onAdjustUserEarnings: (userId: String, referralUsdt: Double, nftSalesUsdt: Double) -> Unit = { _, _, _ -> },
    onReviewDeposit: (tx: WalletTransaction, targetStatus: String) -> Unit = { _, _ -> },
    onReviewWithdrawal: (tx: WalletTransaction, targetStatus: String) -> Unit = { _, _ -> },
    onReviewTransfer: (tx: WalletTransaction, targetStatus: String) -> Unit = { _, _ -> },
    onPayChainMonthlySalary: (userId: String) -> Unit = {},
    onPublishAnnouncement: (title: String, message: String) -> Unit,
    onToggleAnnouncement: (announcementId: String, published: Boolean) -> Unit,
    onDeleteAnnouncement: (announcementId: String) -> Unit,
    onCancelCustomerReservation: (userId: String, reservationId: String) -> Unit = { _, _ -> },
    onReleaseCustomerStake: (userId: String, stakeId: String) -> Unit = { _, _ -> }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var tabBackStack by remember { mutableStateOf<List<Int>>(emptyList()) }
    val tabs = listOf("Control Center", "App Control", "Live Graph", "NFT Control", "Customers", "Reserves & Vaults", "Transactions", "Art Vault")

    fun navigateToTab(targetTab: Int) {
        if (targetTab == selectedTab) return
        tabBackStack = if (targetTab == 0) {
            emptyList()
        } else {
            (tabBackStack + selectedTab).takeLast(12)
        }
        selectedTab = targetTab
    }

    fun goBackTab() {
        if (tabBackStack.isNotEmpty()) {
            selectedTab = tabBackStack.last()
            tabBackStack = tabBackStack.dropLast(1)
        } else if (selectedTab != 0) {
            selectedTab = 0
        }
    }

    BackHandler(enabled = selectedTab != 0) {
        goBackTab()
    }

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val remoteNfts = (nftsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val installs = (installsState as? UiState.Success)?.data ?: emptyList()
    val pendingDeposits = remember(transactions) {
        transactions.filter { it.txType == "DEPOSIT" && it.status == "PENDING" }
    }
    val pendingWithdrawals = remember(transactions) {
        transactions.filter { it.txType == "WITHDRAW" && it.status == "PENDING" }
    }
    val pendingTransfers = remember(transactions) {
        transactions.filter { it.txType == "SEND" && it.chain == "Internal Transfer" && it.status == "PENDING" }
    }
    val multiAccountDevices = remember(installs) {
        installs
            .filter { it.installId.isNotBlank() && !it.userId.isNullOrBlank() }
            .groupBy { it.installId }
            .mapValues { (_, list) -> list.distinctBy { it.userId } }
            .filterValues { it.size >= 2 }
    }

    val summary = remember(users, remoteNfts, transactions, installs, allReservations, allStakes, totalCloudUsersCount) {
        val depositTxs = transactions.filter { it.txType == "DEPOSIT" && it.status == "CONFIRMED" }
        val withdrawTxs = transactions.filter { it.txType == "WITHDRAW" && it.status == "CONFIRMED" }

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

        val trueRegisteredCount = maxOf(users.size, totalCloudUsersCount?.toInt() ?: 0)
        AdminAnalyticsSummary(
            totalDownloads = maxOf(installs.size, trueRegisteredCount),
            totalRegistered = trueRegisteredCount,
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
    var editingUsdtUser by remember { mutableStateOf<UserProfile?>(null) }
    var editingEarningsUser by remember { mutableStateOf<UserProfile?>(null) }
    var ledgerUser by remember { mutableStateOf<UserProfile?>(null) }
    var deletingNft by remember { mutableStateOf<NftItem?>(null) }
    var editingPriceNft by remember { mutableStateOf<NftItem?>(null) }
    var graphInspectNft by remember { mutableStateOf<NftItem?>(null) }
    var showCreateNftSheet by remember { mutableStateOf(false) }
    var showResetSettingsDialog by remember { mutableStateOf(false) }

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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (selectedTab != 0) {
                    IconButton(
                        onClick = { goBackTab() },
                        modifier = Modifier.testTag("admin_topbar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonCyan
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                } else {
                    Icon(
                        Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column {
                    Text(
                        text = if (selectedTab == 0) "AetherNFT Admin" else tabs[selectedTab],
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (selectedTab == 0) "USDT Marketplace • $modeBadge" else "AetherNFT Admin • $modeBadge",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { showCreateNftSheet = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_topbar_add_nft_button")
                ) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add NFT", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = { showResetSettingsDialog = true },
                    modifier = Modifier.testTag("admin_topbar_reset_button")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset Admin Settings", tint = AmberGold)
                }
                IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_sign_out_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out admin", tint = CoralCrimson)
                }
            }
        }

        if (pendingDeposits.isNotEmpty()) {
            val latestDeposit = pendingDeposits.first()
            Surface(
                color = AmberGold.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .border(1.dp, AmberGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .clickable { navigateToTab(6) }
                    .testTag("admin_pending_deposit_alert_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = "New USDT Deposit Alert",
                        tint = AmberGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${pendingDeposits.size} Pending USDT Deposit Alert",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Latest: +${"%,.2f".format(latestDeposit.amount)} ${latestDeposit.currency.ifBlank { "USDT" }} • Tap to verify & approve",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = AmberGold,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Review",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianVoid,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (pendingWithdrawals.isNotEmpty()) {
            val latestWithdrawal = pendingWithdrawals.first()
            Surface(
                color = CoralCrimson.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .border(1.dp, CoralCrimson.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .clickable { navigateToTab(6) }
                    .testTag("admin_pending_withdrawal_alert_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "Pending USDT Withdrawal Alert",
                        tint = CoralCrimson,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${pendingWithdrawals.size} Pending USDT Withdrawal Request(s)",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoralCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Latest: ${"%,.2f".format(latestWithdrawal.amount)} USDT to ${latestWithdrawal.counterpartyAddress.take(18)} • Tap to approve or reject",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = CoralCrimson,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Review",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianVoid,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (pendingTransfers.isNotEmpty()) {
            val latestTransfer = pendingTransfers.first()
            Surface(
                color = NeonCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .border(1.dp, NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .clickable { navigateToTab(6) }
                    .testTag("admin_pending_transfer_alert_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Pending P2P USDT Transfer Alert",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${pendingTransfers.size} Pending P2P USDT Transfer(s)",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Latest: ${"%,.2f".format(latestTransfer.amount)} USDT → ${latestTransfer.counterpartyAddress.take(20)} • Tap to approve or reject",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = NeonCyan,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Review",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianVoid,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (multiAccountDevices.isNotEmpty()) {
            val totalMultiProfiles = multiAccountDevices.values.sumOf { it.size }
            Surface(
                color = CoralCrimson.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .border(1.dp, CoralCrimson.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .clickable { navigateToTab(4) }
                    .testTag("admin_multi_account_alert_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Multi-Account Device Warning",
                        tint = CoralCrimson,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Multi-Account Alert: ${multiAccountDevices.size} Phone(s)",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoralCrimson,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$totalMultiProfiles profiles detected on same device(s) • Tap to inspect & block",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        color = CoralCrimson,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Block",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianVoid,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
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
                    3 -> " (${remoteNfts.size})"
                    4 -> " (${users.size})"
                    5 -> " (${allReservations.size + allStakes.size})"
                    6 -> {
                        val pendingTotal = pendingDeposits.size + pendingWithdrawals.size + pendingTransfers.size
                        if (pendingTotal > 0) " ($pendingTotal Pending)" else " (${transactions.size})"
                    }
                    7 -> " (${NftArtVaultCatalog.allVaultArtTemplates.size})"
                    else -> ""
                }
                Tab(
                    selected = selectedTab == index,
                    onClick = { navigateToTab(index) },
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
                        usersState = usersState,
                        transactionsState = transactionsState,
                        liveNfts = remoteNfts,
                        announcements = announcements,
                        pendingDeposits = pendingDeposits,
                        pendingWithdrawals = pendingWithdrawals,
                        pendingTransfers = pendingTransfers,
                        users = users,
                        transactions = transactions,
                        onOpenCustomerLedger = { customer ->
                            ledgerUser = customer
                            onSelectCustomerLedger(customer.userId)
                        },
                        onReviewDeposit = onReviewDeposit,
                        onReviewWithdrawal = onReviewWithdrawal,
                        onReviewTransfer = onReviewTransfer,
                        onOpenCreateNft = { showCreateNftSheet = true },
                        onJumpToTab = { navigateToTab(it) },
                        onUpdateConfig = onUpdateConfig,
                        onUpdateUsdtConfig = onUpdateUsdtConfig,
                        onPublishAnnouncement = onPublishAnnouncement,
                        onToggleAnnouncement = onToggleAnnouncement,
                        onDeleteAnnouncement = onDeleteAnnouncement
                    )
                    1 -> AdminAppControlTab(
                        settings = masterSettings,
                        onUpdateSettings = onUpdateMasterSettings,
                        onBulkAdjustAllNftPrices = onBulkAdjustAllNftPrices,
                        onResetAllGraphsToAuto = onResetAllGraphsToAuto,
                        onRequestResetAllSettings = { showResetSettingsDialog = true }
                    )
                    2 -> AdminMarketGraphTab(
                        liveNfts = remoteNfts,
                        graphOverrides = graphOverrides,
                        globalGraphBiasPercent = masterSettings.globalGraphBiasPercent,
                        onSetNftGraphTrend = onSetNftGraphTrend,
                        onSetGlobalGraphTrend = onSetGlobalGraphTrend,
                        onResetAllGraphsToAuto = onResetAllGraphsToAuto,
                        onOpenCreateNft = { showCreateNftSheet = true },
                        onEditNftPrice = { editingPriceNft = it },
                        onApplyDirectPriceChange = { nft, nextPrice ->
                            onUpdateNftPrice(nft.id, nextPrice, nft.listingType)
                        }
                    )
                    3 -> AdminNftsTab(
                        nftsState = nftsState,
                        users = users,
                        onOpenCreateNft = { showCreateNftSheet = true },
                        onInspectNftGraph = { graphInspectNft = it },
                        onEditNftPrice = { editingPriceNft = it },
                        onModerateNft = onModerateNft,
                        onRequestDeleteNft = { deletingNft = it }
                    )
                    4 -> AdminUsersTab(
                        usersState = usersState,
                        transactions = transactions,
                        allNfts = remoteNfts,
                        installs = installs,
                        frozenUserIds = masterSettings.frozenUserIds,
                        blockedDeviceIds = masterSettings.blockedDeviceIds,
                        totalCloudUsersCount = totalCloudUsersCount,
                        usersLimit = usersLimit,
                        isSearchingCloudUser = isSearchingCloudUser,
                        onLoadMoreUsers = onLoadMoreUsers,
                        onSearchCloudUser = onSearchCloudUser,
                        onQuickGrantPoints = { user, delta ->
                            onAdjustUserPoints(user.userId, (user.novaPoints + delta).coerceAtLeast(0L))
                        },
                        onEditUserPoints = { editingUser = it },
                        onEditUserUsdt = { editingUsdtUser = it },
                        onEditUserEarnings = { editingEarningsUser = it },
                        onToggleUserFrozen = onToggleUserFrozen,
                        onToggleDeviceBlocked = onToggleDeviceBlocked,
                        onBlockDeviceAndFreezeUsers = onBlockDeviceAndFreezeUsers,
                        onOpenFullLedger = { customer ->
                            ledgerUser = customer
                            onSelectCustomerLedger(customer.userId)
                        }
                    )
                    5 -> AdminReservesStakesTab(
                        reservations = allReservations,
                        stakes = allStakes,
                        users = users,
                        onCancelCustomerReservation = onCancelCustomerReservation,
                        onReleaseCustomerStake = onReleaseCustomerStake
                    )
                    6 -> AdminTransactionsTab(
                        transactionsState = transactionsState,
                        users = users,
                        transactionsLimit = transactionsLimit,
                        onLoadMoreTransactions = onLoadMoreTransactions,
                        onReviewDeposit = onReviewDeposit,
                        onReviewWithdrawal = onReviewWithdrawal,
                        onReviewTransfer = onReviewTransfer
                    )
                    7 -> AdminNftVaultTab(
                        liveNfts = remoteNfts,
                        onPublishVaultArt = onPublishVaultArt,
                        onReplaceOldNftWithVaultArt = onReplaceOldNftWithVaultArt,
                        onBatchPublishVaultArts = onBatchPublishVaultArts
                    )
                }
            }
        }
    }

    if (showCreateNftSheet) {
        AdminCreateNftSheet(
            onDismiss = { showCreateNftSheet = false },
            onCreateNft = onCreateNft
        )
    }

    graphInspectNft?.let { nft ->
        AdminNftGraphSheet(
            nft = nft,
            currentOverride = graphOverrides[nft.id],
            onSetNftGraphTrend = onSetNftGraphTrend,
            onDismiss = { graphInspectNft = null }
        )
    }

    ledgerUser?.let { customer ->
        AdminCustomerLedgerSheet(
            customer = customer,
            allTransactions = transactions,
            directTransactionsState = selectedCustomerTransactionsState,
            allNfts = remoteNfts,
            allUsers = users,
            masterSettings = masterSettings,
            onModerateNft = onModerateNft,
            onInspectNftGraph = { graphInspectNft = it },
            onDeleteNft = { deletingNft = it },
            onReviewDeposit = onReviewDeposit,
            onReviewWithdrawal = onReviewWithdrawal,
            onReviewTransfer = onReviewTransfer,
            onPayChainMonthlySalary = onPayChainMonthlySalary,
            onDismiss = {
                ledgerUser = null
                onSelectCustomerLedger(null)
            }
        )
    }

    editingUsdtUser?.let { targetUser ->
        var usdtInput by remember(targetUser) { mutableStateOf("%.2f".format(targetUser.usdcBalance)) }
        AlertDialog(
            onDismissRequest = { editingUsdtUser = null },
            containerColor = ObsidianSurface,
            title = { Text("Adjust Customer USDT Balance", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${targetUser.displayName} (${targetUser.email ?: targetUser.userId.take(10)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = usdtInput,
                        onValueChange = { usdtInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("New Trading Balance (USDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(-100.0 to "-100", 100.0 to "+100", 500.0 to "+500").forEach { (delta, lbl) ->
                            OutlinedButton(
                                onClick = {
                                    val cur = usdtInput.toDoubleOrNull() ?: targetUser.usdcBalance
                                    usdtInput = "%.2f".format((cur + delta).coerceAtLeast(0.0))
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(lbl, color = if (delta < 0) CoralCrimson else AcidMint, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = usdtInput.toDoubleOrNull() ?: targetUser.usdcBalance
                        onAdjustUserUsdt(targetUser.userId, parsed)
                        editingUsdtUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid)
                ) {
                    Text("Save USDT")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingUsdtUser = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    editingEarningsUser?.let { targetUser ->
        var refEarnInput by remember(targetUser) { mutableStateOf("%.2f".format(targetUser.referralEarningsUsdt)) }
        var salesEarnInput by remember(targetUser) { mutableStateOf("%.2f".format(targetUser.nftSalesEarningsUsdt)) }
        AlertDialog(
            onDismissRequest = { editingEarningsUser = null },
            containerColor = ObsidianSurface,
            title = { Text("Edit Withdrawable Earnings", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${targetUser.displayName} • Total Withdrawable: ${"%,.2f".format((refEarnInput.toDoubleOrNull() ?: 0.0) + (salesEarnInput.toDoubleOrNull() ?: 0.0))} USDT",
                        style = MaterialTheme.typography.bodySmall,
                        color = AcidMint
                    )
                    OutlinedTextField(
                        value = refEarnInput,
                        onValueChange = { refEarnInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Referral Earnings (USDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = salesEarnInput,
                        onValueChange = { salesEarnInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("NFT Sales Earnings (USDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val r = refEarnInput.toDoubleOrNull() ?: targetUser.referralEarningsUsdt
                        val s = salesEarnInput.toDoubleOrNull() ?: targetUser.nftSalesEarningsUsdt
                        onAdjustUserEarnings(targetUser.userId, r, s)
                        editingEarningsUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianVoid)
                ) {
                    Text("Save Earnings")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingEarningsUser = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    editingPriceNft?.let { targetNft ->
        var priceInput by remember(targetNft) { mutableStateOf("%.2f".format(targetNft.priceCrypto)) }
        var listingMode by remember(targetNft) { mutableStateOf(targetNft.listingType) }
        AlertDialog(
            onDismissRequest = { editingPriceNft = null },
            containerColor = ObsidianSurface,
            title = { Text("Update NFT Price (USDT)", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(targetNft.title, style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Price (USDT)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BUY_NOW" to "Buy Now", "AUCTION" to "Auction").forEach { (key, label) ->
                            FilterChip(
                                selected = listingMode == key,
                                onClick = { listingMode = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = priceInput.toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            onUpdateNftPrice(targetNft.id, parsed, listingMode)
                            editingPriceNft = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid)
                ) {
                    Text("Update Price")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPriceNft = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    editingUser?.let { targetUser ->
        var pointsInput by remember(targetUser) { mutableStateOf(targetUser.novaPoints.toString()) }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            containerColor = ObsidianSurface,
            title = { Text("Adjust Reward Points", color = TextPrimary) },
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
                        label = { Text("New Reward Points Balance") },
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

    if (showResetSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showResetSettingsDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Reset All Admin Settings?", color = AmberGold) },
            text = {
                Text(
                    "This will safely restore all Admin Panel settings back to default:\n" +
                        "• Maintenance Mode OFF (App LIVE)\n" +
                        "• All Customer App Modules ON\n" +
                        "• Default Fees, Bonuses, Limits & Support Contact\n" +
                        "• All Market Graphs set to Auto (0%)\n" +
                        "• Default Platform USDT Deposit Config\n\n" +
                        "Customer profiles, balances, NFTs, and transactions will NOT be deleted.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllAdminSettings()
                        showResetSettingsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianVoid),
                    modifier = Modifier.testTag("admin_confirm_reset_settings_button")
                ) {
                    Text("Reset Settings", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetSettingsDialog = false }) {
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
    usersState: UiState<List<UserProfile>>,
    transactionsState: UiState<List<WalletTransaction>>,
    liveNfts: List<NftItem>,
    announcements: List<PlatformAnnouncement>,
    pendingDeposits: List<WalletTransaction>,
    pendingWithdrawals: List<WalletTransaction>,
    pendingTransfers: List<WalletTransaction>,
    users: List<UserProfile>,
    transactions: List<WalletTransaction>,
    onOpenCustomerLedger: (UserProfile) -> Unit,
    onReviewDeposit: (tx: WalletTransaction, targetStatus: String) -> Unit,
    onReviewWithdrawal: (tx: WalletTransaction, targetStatus: String) -> Unit,
    onReviewTransfer: (tx: WalletTransaction, targetStatus: String) -> Unit,
    onOpenCreateNft: () -> Unit,
    onJumpToTab: (Int) -> Unit,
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

    val indexAvgUsdt = remember(liveNfts) {
        val pool = liveNfts + NovaCatalog.showcaseNfts
        if (pool.isEmpty()) 145.0 else pool.map { it.priceCrypto }.average()
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (usersState is UiState.Error) {
            item {
                AdminErrorBanner("Customers sync error: ${usersState.message}")
            }
        }
        if (transactionsState is UiState.Error) {
            item {
                AdminErrorBanner("Ledger sync error: ${transactionsState.message}")
            }
        }

        // Live Registered Customers & Quick Ledger Preview
        item {
            val txByUser = remember(transactions) { transactions.groupBy { it.userId } }
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonViolet.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .testTag("admin_overview_customers_preview")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Live Customer Profiles & Ledger (${users.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                "Tap any customer to inspect full profile & transactions",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        TextButton(onClick = { onJumpToTab(4) }) {
                            Text("All →", color = NeonCyan)
                        }
                    }
                    when (usersState) {
                        is UiState.Loading -> AdminLoadingBox()
                        is UiState.Error -> Text(usersState.message, color = CoralCrimson, style = MaterialTheme.typography.bodySmall)
                        is UiState.Success -> {
                            if (users.isEmpty()) {
                                Text(
                                    "No customers signed in to AetherNFT Cloud yet. Once a customer logs in with Google on AetherNFT, their profile and ledger will appear here live.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                users.take(5).forEach { customer ->
                                    val cTxs = txByUser[customer.userId].orEmpty()
                                    val cDep = maxOf(
                                        customer.totalDepositedUsd,
                                        cTxs.filter { it.txType == "DEPOSIT" }.sumOf { it.amount }
                                    )
                                    val cWd = maxOf(
                                        customer.totalWithdrawnUsd,
                                        cTxs.filter { it.txType == "WITHDRAW" }.sumOf { it.amount }
                                    )
                                    Surface(
                                        color = ObsidianElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                            .clickable { onOpenCustomerLedger(customer) }
                                            .testTag("overview_customer_row_${customer.userId}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(10.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(NeonCyan.copy(alpha = 0.2f))
                                                    .border(1.dp, NeonCyan, CircleShape)
                                            ) {
                                                Text(
                                                    (customer.displayName.firstOrNull() ?: 'U').uppercase(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = NeonCyan
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    customer.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    listOfNotNull(
                                                        customer.email?.takeIf { it.isNotBlank() },
                                                        customer.phoneNumber?.takeIf { it.isNotBlank() }
                                                    ).joinToString(" • ").ifBlank { customer.referralCode },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "In: $${"%,.0f".format(cDep)} • Out: $${"%,.0f".format(cWd)} • ${cTxs.size} txns",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AcidMint
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    "${"%,.0f".format(customer.usdcBalance)} USDT",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AmberGold
                                                )
                                                Text("Ledger →", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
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

        // Admin Quick Control Hub
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .testTag("admin_quick_control_hub")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Quick Admin Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminQuickActionButton(
                            icon = Icons.Rounded.Tune,
                            label = "App Control",
                            accent = CoralCrimson,
                            onClick = { onJumpToTab(1) },
                            modifier = Modifier.weight(1f).testTag("admin_quick_app_control")
                        )
                        AdminQuickActionButton(
                            icon = Icons.AutoMirrored.Rounded.ShowChart,
                            label = "100% Graph",
                            accent = NeonCyan,
                            onClick = { onJumpToTab(2) },
                            modifier = Modifier.weight(1f).testTag("admin_quick_graph")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AdminQuickActionButton(
                            icon = Icons.Rounded.AddCircleOutline,
                            label = "Add New NFT",
                            accent = AcidMint,
                            onClick = onOpenCreateNft,
                            modifier = Modifier.weight(1f).testTag("admin_quick_add_nft")
                        )
                        AdminQuickActionButton(
                            icon = Icons.Rounded.Collections,
                            label = "Monitor NFTs",
                            accent = AmberGold,
                            onClick = { onJumpToTab(3) },
                            modifier = Modifier.weight(1f).testTag("admin_quick_monitor_nfts")
                        )
                        AdminQuickActionButton(
                            icon = Icons.Rounded.Group,
                            label = "Customers",
                            accent = NeonViolet,
                            onClick = { onJumpToTab(4) },
                            modifier = Modifier.weight(1f).testTag("admin_quick_customers")
                        )
                    }
                }
            }
        }

        if (pendingDeposits.isNotEmpty()) {
            item {
                val userById = remember(users) { users.associateBy { it.userId } }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, AmberGold.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                        .testTag("admin_pending_deposits_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Pending USDT Deposit Approvals (${pendingDeposits.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AmberGold
                            )
                            TextButton(onClick = { onJumpToTab(6) }) {
                                Text("View All →", color = NeonCyan)
                            }
                        }
                        pendingDeposits.take(5).forEach { tx ->
                            val customerName = userById[tx.userId]?.displayName ?: tx.userId.take(12)
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(customerName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${tx.chain} • Ref: ${tx.counterpartyAddress.take(22)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Text(
                                            "+${"%,.2f".format(tx.amount)} USDT",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = AcidMint
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { onReviewDeposit(tx, "CONFIRMED") },
                                            colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("approve_deposit_${tx.id}")
                                        ) {
                                            Text("Approve (+USDT)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onReviewDeposit(tx, "REJECTED") },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(0.75f)
                                                .testTag("reject_deposit_${tx.id}")
                                        ) {
                                            Text("Reject", color = CoralCrimson, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pendingWithdrawals.isNotEmpty()) {
            item {
                val context = LocalContext.current
                val userById = remember(users) { users.associateBy { it.userId } }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, CoralCrimson.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                        .testTag("admin_pending_withdrawals_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Pending USDT Withdrawal Approvals (${pendingWithdrawals.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CoralCrimson
                            )
                            TextButton(onClick = { onJumpToTab(6) }) {
                                Text("View All →", color = NeonCyan)
                            }
                        }
                        pendingWithdrawals.take(5).forEach { tx ->
                            val customerName = userById[tx.userId]?.displayName ?: tx.userId.take(12)
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(customerName, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    "${tx.chain} • ${tx.counterpartyAddress}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("USDT Address", tx.counterpartyAddress))
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy withdrawal address", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                "-${"%,.2f".format(tx.amount)} USDT",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = CoralCrimson
                                            )
                                            if (tx.gasFee > 0.0) {
                                                val netPay = (tx.amount - tx.gasFee).coerceAtLeast(0.0)
                                                Text(
                                                    "Pay Net: ${"%,.2f".format(netPay)} (Fee ${"%,.2f".format(tx.gasFee)})",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = AcidMint
                                                )
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { onReviewWithdrawal(tx, "CONFIRMED") },
                                            colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("approve_withdrawal_${tx.id}")
                                        ) {
                                            Text("Approve (Paid)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onReviewWithdrawal(tx, "REJECTED") },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .testTag("reject_withdrawal_${tx.id}")
                                        ) {
                                            Text("Reject & Refund", color = CoralCrimson, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pendingTransfers.isNotEmpty()) {
            item {
                val context = LocalContext.current
                val userById = remember(users) { users.associateBy { it.userId } }
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, NeonCyan.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                        .testTag("admin_pending_transfers_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Pending P2P Wallet Transfers (${pendingTransfers.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                            TextButton(onClick = { onJumpToTab(6) }) {
                                Text("View All →", color = NeonCyan)
                            }
                        }
                        pendingTransfers.take(5).forEach { tx ->
                            val senderProfile = userById[tx.userId]
                            val senderName = senderProfile?.displayName ?: tx.userId.take(12)
                            val senderIdLabel = senderProfile?.formattedWalletNumber ?: NovaCatalog.formatWalletNumber(NovaCatalog.generateWalletNumber(tx.userId))
                            val matchedRecipient = resolveTransferRecipient(users, tx.userId, tx.counterpartyAddress)
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "From: $senderName (ID: $senderIdLabel)",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = if (matchedRecipient != null) {
                                                        "To: ${matchedRecipient.displayName} (ID: ${matchedRecipient.formattedWalletNumber})"
                                                    } else {
                                                        "To: ${tx.counterpartyAddress} (Not Registered!)"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (matchedRecipient != null) AcidMint else CoralCrimson,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        cm.setPrimaryClip(ClipData.newPlainText("Recipient Target", tx.counterpartyAddress))
                                                    }
                                                ) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy recipient target", tint = NeonCyan, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                        Text(
                                            "${"%,.2f".format(tx.amount)} USDT",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NeonCyan
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Button(
                                            onClick = { onReviewTransfer(tx, "CONFIRMED") },
                                            colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("approve_transfer_${tx.id}")
                                        ) {
                                            Text("Approve & Credit", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onReviewTransfer(tx, "REJECTED") },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .testTag("reject_transfer_${tx.id}")
                                        ) {
                                            Text("Reject & Refund", color = CoralCrimson, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Embedded Live Binance-Style Market Graph Preview right on Control Center
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Live Market Candlestick Graph", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    TextButton(onClick = { onJumpToTab(2) }) {
                        Text("All NFT Charts →", color = NeonCyan)
                    }
                }
                LunaProCandlestickChart(
                    assetSymbol = "AETHERNFT INDEX / USDT",
                    currentPriceUsdt = indexAvgUsdt,
                    seedKey = "admin_overview_index",
                    defaultTimeframe = "1H",
                    showHeaderStats = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_overview_candlestick_chart")
                )
            }
        }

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
                        label = "Active Vaults",
                        value = summary.activeStakesCount.toString(),
                        subValue = "${summary.activeStakesCount} vaulted NFTs",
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
                    OutlinedTextField(
                        value = commissionText,
                        onValueChange = { commissionText = it },
                        label = { Text("Platform Fee %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onUpdateConfig(
                                commissionText.toDoubleOrNull() ?: 0.0,
                                0L,
                                0L,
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
                        if (usdtAddressInput.trim().equals(NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS, ignoreCase = true)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_official_usdt_qr),
                                contentDescription = "Official BNB Smart Chain USDT QR Preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, AcidMint.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                            )
                        } else {
                            WalletQrCanvas(
                                address = usdtAddressInput.trim(),
                                modifier = Modifier.size(104.dp)
                            )
                        }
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
                        placeholder = { Text("Paste your official receiving USDT wallet address") },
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
    allNfts: List<NftItem>,
    installs: List<AppInstallRecord> = emptyList(),
    frozenUserIds: Set<String> = emptySet(),
    blockedDeviceIds: Set<String> = emptySet(),
    totalCloudUsersCount: Long? = null,
    usersLimit: Long = 50L,
    isSearchingCloudUser: Boolean = false,
    onLoadMoreUsers: () -> Unit = {},
    onSearchCloudUser: (String) -> Unit = {},
    onQuickGrantPoints: (UserProfile, Long) -> Unit,
    onEditUserPoints: (UserProfile) -> Unit,
    onEditUserUsdt: (UserProfile) -> Unit,
    onEditUserEarnings: (UserProfile) -> Unit = {},
    onToggleUserFrozen: (userId: String, frozen: Boolean) -> Unit = { _, _ -> },
    onToggleDeviceBlocked: (deviceId: String, blocked: Boolean) -> Unit = { _, _ -> },
    onBlockDeviceAndFreezeUsers: (deviceId: String, userIds: List<String>, blocked: Boolean) -> Unit = { _, _, _ -> },
    onOpenFullLedger: (UserProfile) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var fundFilter by remember { mutableStateOf("All") }

    val txByUser = remember(transactions) { transactions.groupBy { it.userId } }
    val nftCountByUser = remember(allNfts) { allNfts.groupingBy { it.ownerId }.eachCount() }
    val installByUserId = remember(installs) {
        installs.filter { !it.userId.isNullOrBlank() }.associateBy { it.userId!! }
    }
    val usersByDeviceId = remember(installs) {
        installs
            .filter { it.installId.isNotBlank() && !it.userId.isNullOrBlank() }
            .groupBy { it.installId }
            .mapValues { (_, list) -> list.distinctBy { it.userId } }
    }
    val multiAccountDevices = remember(usersByDeviceId) {
        usersByDeviceId.filterValues { it.size >= 2 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdminSearchBar(
            value = search,
            onValueChange = { search = it },
            placeholder = "Search by name, Wallet ID, email, mobile, device ID"
        )

        if (search.trim().length >= 3) {
            OutlinedButton(
                onClick = { onSearchCloudUser(search) },
                enabled = !isSearchingCloudUser,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_cloud_search_user_button")
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSearchingCloudUser) "Searching Cloud Database..." else "Search '${search.trim()}' Across All Cloud Users",
                    color = NeonCyan,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val loadedUsersCount = (usersState as? UiState.Success)?.data?.size ?: 0
        val totalLabel = if (totalCloudUsersCount != null && totalCloudUsersCount > 0L) {
            "Loaded $loadedUsersCount of $totalCloudUsersCount total customers • Smart Low-Read Mode"
        } else {
            "Loaded $loadedUsersCount customers • Smart Low-Read Mode"
        }
        Text(
            text = totalLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "Multi-Account", "Blocked Devices", "Added Funds", "Withdrew", "No Deposits")) { mode ->
                val chipAccent = when (mode) {
                    "Multi-Account", "Blocked Devices", "Withdrew" -> CoralCrimson
                    "Added Funds" -> AcidMint
                    else -> NeonCyan
                }
                val labelText = when (mode) {
                    "Multi-Account" -> "Multi-Account (${multiAccountDevices.size})"
                    "Blocked Devices" -> "Blocked Devices (${blockedDeviceIds.size})"
                    else -> mode
                }
                FilterChip(
                    selected = fundFilter == mode,
                    onClick = { fundFilter = mode },
                    label = { Text(labelText) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = chipAccent.copy(alpha = 0.22f),
                        selectedLabelColor = chipAccent,
                        containerColor = ObsidianCard,
                        labelColor = if (mode == "Added Funds" || mode == "Withdrew" || mode == "Multi-Account" || mode == "Blocked Devices") chipAccent.copy(alpha = 0.85f) else TextSecondary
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
                Text("Red = Withdrew / Multi-Account", style = MaterialTheme.typography.labelSmall, color = CoralCrimson)
            }
        }

        when (usersState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBanner(usersState.message)
            is UiState.Success -> {
                val allUsersMap = remember(usersState.data) {
                    usersState.data.associateBy { it.userId }
                }
                val q = search.trim().lowercase()
                val filtered = remember(usersState.data, q, fundFilter, txByUser, installByUserId, usersByDeviceId, blockedDeviceIds) {
                    usersState.data.filter { u ->
                        val uTxs = txByUser[u.userId].orEmpty()
                        val hasDeposit = u.depositCount > 0L || u.totalDepositedUsd > 0.0 || uTxs.any { it.txType == "DEPOSIT" }
                        val hasWithdraw = u.withdrawalCount > 0L || u.totalWithdrawnUsd > 0.0 || uTxs.any { it.txType == "WITHDRAW" }
                        val devId = installByUserId[u.userId]?.installId.orEmpty()
                        val devModel = installByUserId[u.userId]?.deviceModel.orEmpty()
                        val isMultiOnDevice = devId.isNotBlank() && (usersByDeviceId[devId]?.size ?: 0) >= 2
                        val isDevBlocked = devId.isNotBlank() && devId in blockedDeviceIds
                        val qDigits = q.filter { it.isDigit() }
                        val matchesQ = q.isBlank() ||
                            u.displayName.lowercase().contains(q) ||
                            (u.username?.lowercase()?.contains(q) == true) ||
                            (u.email?.lowercase()?.contains(q) == true) ||
                            (u.phoneNumber?.contains(q) == true) ||
                            u.effectiveWalletNumber.contains(if (qDigits.isNotEmpty()) qDigits else q) ||
                            u.formattedWalletNumber.contains(q) ||
                            u.referralCode.lowercase().contains(q) ||
                            u.walletAddress.lowercase().contains(q) ||
                            devId.lowercase().contains(q) ||
                            devModel.lowercase().contains(q)
                        val matchesFund = when (fundFilter) {
                            "Multi-Account" -> isMultiOnDevice
                            "Blocked Devices" -> isDevBlocked
                            "Added Funds" -> hasDeposit
                            "Withdrew" -> hasWithdraw
                            "No Deposits" -> !hasDeposit
                            else -> true
                        }
                        matchesQ && matchesFund
                    }
                }

                if (filtered.isEmpty() && multiAccountDevices.isEmpty() && blockedDeviceIds.isEmpty()) {
                    AdminEmptyCard("No registered customers match this filter yet.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Dedicated Multi-Account Device Detection & Block Control Panel
                        if (multiAccountDevices.isNotEmpty() || blockedDeviceIds.isNotEmpty()) {
                            item(key = "multi_account_devices_panel") {
                                Surface(
                                    color = ObsidianCard,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, CoralCrimson.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                                        .testTag("admin_multi_account_devices_panel")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = CoralCrimson)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Multi-Account & Device Block Control",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${multiAccountDevices.size} phone(s) with 2+ profiles • ${blockedDeviceIds.size} blocked device(s)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = CoralCrimson
                                                )
                                            }
                                        }

                                        val panelDeviceIds = (multiAccountDevices.keys + blockedDeviceIds).distinct()
                                        panelDeviceIds.forEach { devId ->
                                            val linkedRecords = usersByDeviceId[devId].orEmpty()
                                            val linkedUserIds = linkedRecords.mapNotNull { it.userId?.takeIf { uid -> uid.isNotBlank() } }.distinct()
                                            val model = linkedRecords.firstOrNull { it.deviceModel.isNotBlank() }?.deviceModel ?: "Android Device"
                                            val isDevBlocked = devId in blockedDeviceIds
                                            val profileLabels = linkedUserIds.map { uid ->
                                                val u = allUsersMap[uid]
                                                u?.email?.takeIf { it.isNotBlank() }
                                                    ?: u?.displayName?.takeIf { it.isNotBlank() }
                                                    ?: uid.take(12)
                                            }

                                            Surface(
                                                color = ObsidianVoid,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(
                                                        1.dp,
                                                        if (isDevBlocked) CoralCrimson else AmberGold.copy(alpha = 0.5f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                            ) {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.padding(10.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = model,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = TextPrimary,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "ID: $devId • ${linkedUserIds.size} profile(s)",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = NeonCyan
                                                            )
                                                        }
                                                        Surface(
                                                            color = if (isDevBlocked) CoralCrimson.copy(alpha = 0.22f) else AmberGold.copy(alpha = 0.2f),
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                text = if (isDevBlocked) "BLOCKED" else "MULTI-LOGIN",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isDevBlocked) CoralCrimson else AmberGold,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                            )
                                                        }
                                                    }

                                                    if (profileLabels.isNotEmpty()) {
                                                        Text(
                                                            text = "Profiles on this phone: ${profileLabels.joinToString(", ")}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextSecondary
                                                        )
                                                    }

                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Button(
                                                            onClick = { onToggleDeviceBlocked(devId, !isDevBlocked) },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = if (isDevBlocked) AcidMint else CoralCrimson,
                                                                contentColor = ObsidianVoid
                                                            ),
                                                            shape = RoundedCornerShape(10.dp),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(40.dp)
                                                                .testTag("admin_block_device_btn_$devId")
                                                        ) {
                                                            Text(
                                                                text = if (isDevBlocked) "Unblock Device" else "Block Device",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        if (linkedUserIds.isNotEmpty()) {
                                                            OutlinedButton(
                                                                onClick = { onBlockDeviceAndFreezeUsers(devId, linkedUserIds, !isDevBlocked) },
                                                                shape = RoundedCornerShape(10.dp),
                                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                                modifier = Modifier
                                                                    .weight(1.2f)
                                                                    .height(40.dp)
                                                            ) {
                                                                Text(
                                                                    text = if (isDevBlocked) "Unblock + Unfreeze All" else "Block + Freeze All",
                                                                    color = if (isDevBlocked) AcidMint else CoralCrimson,
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    maxLines = 1
                                                                )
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
                                    .clickable { onOpenFullLedger(user) }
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
                                            Text(
                                                "Wallet ID: ${user.formattedWalletNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            color = AmberGold.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "${"%,.0f".format(user.usdcBalance)} USDT",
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

                                    val ownedCount = nftCountByUser[user.userId] ?: 0
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "NFTs Owned: $ownedCount • Ref: ${user.referralCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold
                                        )
                                        Text(
                                            "${"%,.2f".format(user.usdcBalance)} USDT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AcidMint
                                        )
                                    }

                                    val userInstall = installByUserId[user.userId]
                                    val userDeviceId = userInstall?.installId.orEmpty()
                                    val sameDevicePeers = if (userDeviceId.isNotBlank()) usersByDeviceId[userDeviceId].orEmpty() else emptyList()
                                    val isMultiDeviceUser = sameDevicePeers.size >= 2
                                    val isDeviceBlocked = userDeviceId.isNotBlank() && userDeviceId in blockedDeviceIds

                                    if (userDeviceId.isNotBlank()) {
                                        Surface(
                                            color = if (isDeviceBlocked || isMultiDeviceUser) CoralCrimson.copy(alpha = 0.14f) else ObsidianVoid,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(
                                                    1.dp,
                                                    if (isDeviceBlocked || isMultiDeviceUser) CoralCrimson.copy(alpha = 0.65f) else ObsidianBorder,
                                                    RoundedCornerShape(10.dp)
                                                )
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${userInstall?.deviceModel?.ifBlank { "Android Phone" } ?: "Android Phone"} • $userDeviceId",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isDeviceBlocked || isMultiDeviceUser) CoralCrimson else TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (isMultiDeviceUser) {
                                                        Text(
                                                            text = "MULTI-ACCOUNT: ${sameDevicePeers.size} profiles logged in on this phone!",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = CoralCrimson,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    } else if (isDeviceBlocked) {
                                                        Text(
                                                            text = "DEVICE BLOCKED BY ADMIN",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = CoralCrimson,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    val isFrozen = user.userId in frozenUserIds
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { onOpenFullLedger(user) },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1.3f)
                                                .testTag("customer_ledger_button_${user.userId}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Ledger & NFTs", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { onEditUserUsdt(user) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(0.95f)
                                        ) {
                                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = AcidMint, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("USDT", color = AcidMint, style = MaterialTheme.typography.labelSmall)
                                        }
                                        OutlinedButton(
                                            onClick = { onEditUserEarnings(user) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1.05f)
                                        ) {
                                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = AmberGold, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Earn", color = AmberGold, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { onToggleUserFrozen(user.userId, !isFrozen) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .weight(1.1f)
                                                .testTag("customer_freeze_button_${user.userId}")
                                        ) {
                                            Icon(
                                                if (isFrozen) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                                contentDescription = null,
                                                tint = if (isFrozen) AcidMint else CoralCrimson,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isFrozen) "Unfreeze" else "Freeze",
                                                color = if (isFrozen) AcidMint else CoralCrimson,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1
                                            )
                                        }
                                        if (userDeviceId.isNotBlank()) {
                                            Button(
                                                onClick = { onToggleDeviceBlocked(userDeviceId, !isDeviceBlocked) },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isDeviceBlocked) AcidMint else CoralCrimson,
                                                    contentColor = ObsidianVoid
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .weight(1.25f)
                                                    .testTag("customer_block_device_button_${user.userId}")
                                            ) {
                                                Icon(
                                                    if (isDeviceBlocked) Icons.Rounded.CheckCircle else Icons.Rounded.PhoneAndroid,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (isDeviceBlocked) "Unblock Phone" else "Block Device",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = { onEditUserPoints(user) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated, contentColor = TextPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(0.75f)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Pts", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        val hasMoreUsers = (totalCloudUsersCount != null && usersState.data.size < totalCloudUsersCount) ||
                            usersState.data.size >= usersLimit.toInt()
                        if (hasMoreUsers && usersLimit < 1000L) {
                            item(key = "load_more_users_cta") {
                                OutlinedButton(
                                    onClick = onLoadMoreUsers,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_load_more_users_button")
                                ) {
                                    Text(
                                        text = "Load More Customers (+50) • Currently ${usersState.data.size}",
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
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
    users: List<UserProfile>,
    onOpenCreateNft: () -> Unit,
    onInspectNftGraph: (NftItem) -> Unit,
    onEditNftPrice: (NftItem) -> Unit,
    onModerateNft: (nftId: String, verified: Boolean, featured: Boolean, listed: Boolean, visibility: String) -> Unit,
    onRequestDeleteNft: (NftItem) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }
    val userById = remember(users) { users.associateBy { it.userId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Prominent Add New NFT Action Banner
        Button(
            onClick = onOpenCreateNft,
            colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_nfts_tab_add_button")
        ) {
            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add New Marketplace NFT (USDT)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }

        AdminSearchBar(
            value = search,
            onValueChange = { search = it },
            placeholder = "Search NFTs by title, customer owner, collection"
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "Customer Owned", "Listed", "Verified", "Featured", "Private", "Catalog")) { mode ->
                val accent = if (mode == "Customer Owned") AmberGold else NeonCyan
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { filterMode = mode },
                    label = { Text(mode) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.22f),
                        selectedLabelColor = accent,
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
                val combinedNfts = remember(nftsState.data) {
                    val liveIds = nftsState.data.map { it.id }.toSet()
                    nftsState.data + NovaCatalog.showcaseNfts.filterNot { it.id in liveIds }
                }
                val q = search.trim().lowercase()
                val filtered = remember(combinedNfts, q, filterMode, userById) {
                    combinedNfts.filter { nft ->
                        val isCustomerOwned = !nft.showcaseOnly &&
                            nft.ownerName != "LunaNFT Marketplace" &&
                            nft.ownerName != "AetherNFT Marketplace" &&
                            nft.ownerId != "luna_liquidity_pool"
                        val ownerEmail = userById[nft.ownerId]?.email.orEmpty()
                        val matchesQ = q.isBlank() ||
                            nft.title.lowercase().contains(q) ||
                            nft.collectionName.lowercase().contains(q) ||
                            nft.ownerName.lowercase().contains(q) ||
                            ownerEmail.lowercase().contains(q) ||
                            nft.creatorName.lowercase().contains(q) ||
                            nft.blockchain.lowercase().contains(q)
                        val matchesMode = when (filterMode) {
                            "Customer Owned" -> isCustomerOwned
                            "Listed" -> nft.listed
                            "Verified" -> nft.verified
                            "Featured" -> nft.featured
                            "Private" -> nft.visibility == "PRIVATE"
                            "Catalog" -> nft.showcaseOnly
                            else -> true
                        }
                        matchesQ && matchesMode
                    }
                }

                if (filtered.isEmpty()) {
                    AdminEmptyCard("No NFTs match this filter. Tap 'Add New Marketplace NFT' above to publish a new NFT in USDT.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { nft ->
                            val isCustomerOwned = !nft.showcaseOnly &&
                                nft.ownerName != "LunaNFT Marketplace" &&
                                nft.ownerName != "AetherNFT Marketplace" &&
                                nft.ownerId != "luna_liquidity_pool"
                            val ownerProfile = userById[nft.ownerId]
                            val badgeText = when {
                                nft.showcaseOnly -> "CATALOG"
                                isCustomerOwned -> "CUSTOMER OWNED"
                                else -> "ADMIN LISTED"
                            }
                            val badgeColor = when {
                                nft.showcaseOnly -> NeonCyan
                                isCustomerOwned -> AmberGold
                                else -> AcidMint
                            }

                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (isCustomerOwned) AmberGold.copy(alpha = 0.55f) else ObsidianBorder,
                                        RoundedCornerShape(16.dp)
                                    )
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                        ) {
                                            NftArtworkImage(
                                                mediaResKey = nft.mediaResKey,
                                                localMediaUri = nft.localMediaUri,
                                                mediaType = nft.mediaType,
                                                contentDescription = nft.title,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = nft.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (nft.verified) {
                                                    Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = NeonCyan, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Surface(
                                                color = badgeColor.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "$badgeText • ${"%,.2f".format(nft.priceCrypto)} USDT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = "Owner: ${nft.ownerName}${ownerProfile?.email?.let { " ($it)" } ?: ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isCustomerOwned) AmberGold else TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${nft.collectionName} • USDT • ${nft.visibility}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (!nft.showcaseOnly) {
                                            IconButton(onClick = { onRequestDeleteNft(nft) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete NFT", tint = CoralCrimson)
                                            }
                                        }
                                    }

                                    // Graph & Price Action Row
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = { onInspectNftGraph(nft) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Live Graph", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onEditNftPrice(nft) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = AcidMint, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Edit USDT", color = AcidMint, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    if (!nft.showcaseOnly) {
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
}

@Composable
private fun AdminTransactionsTab(
    transactionsState: UiState<List<WalletTransaction>>,
    users: List<UserProfile>,
    transactionsLimit: Long = 60L,
    onLoadMoreTransactions: () -> Unit = {},
    onReviewDeposit: (tx: WalletTransaction, targetStatus: String) -> Unit,
    onReviewWithdrawal: (tx: WalletTransaction, targetStatus: String) -> Unit,
    onReviewTransfer: (tx: WalletTransaction, targetStatus: String) -> Unit
) {
    val context = LocalContext.current
    var txTypeFilter by remember { mutableStateOf("All") }
    val userMap = remember(users) { users.associateBy { it.userId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "PENDING", "DEPOSIT", "WITHDRAW", "SALE", "PURCHASE", "BID", "SEND", "REWARD")) { type ->
                val chipAccent = if (type == "PENDING") AmberGold else NeonCyan
                FilterChip(
                    selected = txTypeFilter == type,
                    onClick = { txTypeFilter = type },
                    label = { Text(type) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = chipAccent.copy(alpha = 0.2f),
                        selectedLabelColor = chipAccent,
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
                    when (txTypeFilter) {
                        "All" -> transactionsState.data
                        "PENDING" -> transactionsState.data.filter { it.status == "PENDING" }
                        else -> transactionsState.data.filter { it.txType == txTypeFilter }
                    }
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
                                "DEPOSIT", "REWARD", "SALE" -> AcidMint
                                "WITHDRAW", "SEND" -> CoralCrimson
                                "PURCHASE" -> NeonCyan
                                "BID" -> AmberGold
                                else -> NeonViolet
                            }
                            val statusColor = when (tx.status.uppercase()) {
                                "PENDING" -> AmberGold
                                "REJECTED" -> CoralCrimson
                                else -> AcidMint
                            }
                            val txCardColor = when {
                                tx.status == "PENDING" -> ObsidianCard
                                tx.txType == "DEPOSIT" -> ProfileGreenSurface
                                tx.txType == "WITHDRAW" -> ProfileRedSurface
                                else -> ObsidianCard
                            }
                            val txBorderColor = when {
                                tx.status == "PENDING" -> AmberGold.copy(alpha = 0.85f)
                                tx.txType == "DEPOSIT" -> AcidMint.copy(alpha = 0.75f)
                                tx.txType == "WITHDRAW" -> CoralCrimson.copy(alpha = 0.75f)
                                else -> ObsidianBorder
                            }
                            Surface(
                                color = txCardColor,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (tx.status == "PENDING" || tx.txType == "DEPOSIT" || tx.txType == "WITHDRAW") 1.5.dp else 1.dp,
                                        color = txBorderColor,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                            Text(tx.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor)
                                        }
                                    }
                                    if (tx.txType == "DEPOSIT") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            if (tx.status != "CONFIRMED") {
                                                Button(
                                                    onClick = { onReviewDeposit(tx, "CONFIRMED") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_approve_deposit_${tx.id}")
                                                ) {
                                                    Text("Approve (+USDT)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            if (tx.status != "PENDING") {
                                                OutlinedButton(
                                                    onClick = { onReviewDeposit(tx, "PENDING") },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_pending_deposit_${tx.id}")
                                                ) {
                                                    Text("Mark Pending", color = AmberGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            if (tx.status != "REJECTED") {
                                                OutlinedButton(
                                                    onClick = { onReviewDeposit(tx, "REJECTED") },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(0.8f)
                                                        .testTag("tx_reject_deposit_${tx.id}")
                                                ) {
                                                    Text("Reject", color = CoralCrimson, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                    if (tx.txType == "WITHDRAW") {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Payout Wallet (${tx.chain}): ${tx.counterpartyAddress}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("USDT Address", tx.counterpartyAddress))
                                                },
                                                modifier = Modifier.testTag("tx_copy_withdraw_addr_${tx.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy withdrawal wallet address",
                                                    tint = NeonCyan,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (tx.gasFee > 0.0) {
                                            val netPay = (tx.amount - tx.gasFee).coerceAtLeast(0.0)
                                            Text(
                                                text = "Pay Customer Net: ${"%,.2f".format(netPay)} USDT • Fee: ${"%,.2f".format(tx.gasFee)} USDT",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AcidMint
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            if (tx.status != "CONFIRMED") {
                                                Button(
                                                    onClick = { onReviewWithdrawal(tx, "CONFIRMED") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_approve_withdraw_${tx.id}")
                                                ) {
                                                    Text("Approve", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            if (tx.status != "PENDING") {
                                                OutlinedButton(
                                                    onClick = { onReviewWithdrawal(tx, "PENDING") },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_pending_withdraw_${tx.id}")
                                                ) {
                                                    Text("Mark Pending", color = AmberGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            if (tx.status != "REJECTED") {
                                                OutlinedButton(
                                                    onClick = { onReviewWithdrawal(tx, "REJECTED") },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_reject_withdraw_${tx.id}")
                                                ) {
                                                    Text("Reject & Refund", color = CoralCrimson, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                    if (tx.txType == "SEND" && tx.chain == "Internal Transfer") {
                                        val matchedRecipient = resolveTransferRecipient(users, tx.userId, tx.counterpartyAddress)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (matchedRecipient != null) {
                                                    "P2P Recipient: ${matchedRecipient.displayName} (ID: ${matchedRecipient.formattedWalletNumber})"
                                                } else {
                                                    "P2P Target (Not Found): ${tx.counterpartyAddress}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (matchedRecipient != null) AcidMint else CoralCrimson,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                    cm.setPrimaryClip(ClipData.newPlainText("Recipient Target", tx.counterpartyAddress))
                                                },
                                                modifier = Modifier.testTag("tx_copy_transfer_target_${tx.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy transfer recipient target",
                                                    tint = NeonCyan,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            if (tx.status != "CONFIRMED") {
                                                Button(
                                                    onClick = { onReviewTransfer(tx, "CONFIRMED") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_approve_transfer_${tx.id}")
                                                ) {
                                                    Text("Approve & Credit", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            if (tx.status != "PENDING") {
                                                OutlinedButton(
                                                    onClick = { onReviewTransfer(tx, "PENDING") },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_pending_transfer_${tx.id}")
                                                ) {
                                                    Text("Mark Pending", color = AmberGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                            if (tx.status != "REJECTED") {
                                                OutlinedButton(
                                                    onClick = { onReviewTransfer(tx, "REJECTED") },
                                                    shape = RoundedCornerShape(10.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("tx_reject_transfer_${tx.id}")
                                                ) {
                                                    Text("Reject & Refund", color = CoralCrimson, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (transactionsState.data.size >= transactionsLimit.toInt() && transactionsLimit < 1000L) {
                            item(key = "load_more_transactions_cta") {
                                OutlinedButton(
                                    onClick = onLoadMoreTransactions,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_load_more_transactions_button")
                                ) {
                                    Text(
                                        text = "Load More Transactions (+60) • Loaded ${transactionsState.data.size}",
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveTransferRecipient(
    users: List<UserProfile>,
    senderUserId: String,
    targetQuery: String
): UserProfile? {
    val key = targetQuery.trim().lowercase()
    val digits = targetQuery.filter { it.isDigit() }
    if (key.isEmpty() && digits.isEmpty()) return null
    return users.firstOrNull { u ->
        u.userId != senderUserId && (
            (digits.length >= 6 && u.effectiveWalletNumber == digits) ||
                (key.isNotEmpty() && (
                    u.referralCode.trim().lowercase() == key ||
                        u.email?.trim()?.lowercase() == key ||
                        u.walletAddress.trim().lowercase() == key ||
                        u.username?.trim()?.lowercase() == key ||
                        u.userId.trim().lowercase() == key
                    ))
            )
    }
}

@Composable
private fun AdminQuickActionButton(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
