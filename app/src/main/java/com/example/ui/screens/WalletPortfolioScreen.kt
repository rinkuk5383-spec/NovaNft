package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.components.ChainBadge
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletPortfolioScreen(
    profile: UserProfile?,
    ownedNftsState: UiState<List<NftItem>>,
    transactionsState: UiState<List<WalletTransaction>>,
    reservations: List<NftReservation> = emptyList(),
    lastReserveAtMillis: Long = 0L,
    lastSellAtMillis: Long = 0L,
    reserve24hProfitPercent: Double = 3.0,
    commissionPercent: Double = 0.0,
    minWithdrawalUsdt: Double = UserProfile.MIN_EARNINGS_WITHDRAW_USDT,
    withdrawalFeePercent: Double = UserProfile.WITHDRAWAL_FEE_PERCENT,
    platformUsdtAddress: String = NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS,
    platformUsdtNetwork: String = NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK,
    onOpenWalletConnect: () -> Unit,
    onOpenNftDetail: (NftItem) -> Unit,
    onSellNft: (NftItem) -> Unit = {},
    onReserveOwnedNft: (NftItem) -> Unit = {},
    onSendCrypto: (recipient: String, symbol: String, amount: Double, chain: String) -> Unit,
    onDepositFunds: (symbol: String, amount: Double, sourceMethod: String, chain: String) -> Unit,
    onWithdrawFunds: (symbol: String, amount: Double, destination: String, chain: String) -> Unit,
    onOpenMint: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showReceiveSheet by remember { mutableStateOf(false) }
    var showSendSheet by remember { mutableStateOf(false) }
    var showDepositSheet by remember { mutableStateOf(false) }
    var showWithdrawSheet by remember { mutableStateOf(false) }
    var txFilter by remember { mutableStateOf("ALL") }
    var sellTarget by remember { mutableStateOf<NftItem?>(null) }

    val ownedNfts = (ownedNftsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    val usdtBalance = profile?.usdcBalance ?: 0.0
    val referralEarningsUsdt = profile?.referralEarningsUsdt ?: 0.0
    val nftSalesEarningsUsdt = profile?.nftSalesEarningsUsdt ?: 0.0
    val withdrawableEarningsUsdt = profile?.totalWithdrawableEarningsUsdt ?: 0.0
    val totalWalletCashUsdt = profile?.totalWalletUsdt ?: 0.0
    val effectiveMinWithdraw = maxOf(UserProfile.MIN_EARNINGS_WITHDRAW_USDT, minWithdrawalUsdt)
    val effectiveWithdrawFeePct = withdrawalFeePercent.coerceIn(0.0, 50.0)
    val feePctText = UserProfile.formatFeePercent(effectiveWithdrawFeePct)
    val hasPendingWithdrawal = remember(transactions) {
        transactions.any { it.txType == "WITHDRAW" && it.status.uppercase() == "PENDING" }
    }
    val pendingDepositUsdt = remember(transactions) {
        transactions
            .filter { it.txType == "DEPOSIT" && it.status.uppercase() == "PENDING" }
            .sumOf { it.amount }
            .coerceAtLeast(0.0)
    }
    var nowClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val latestReserveTxMillis = remember(transactions, lastReserveAtMillis, reservations) {
        val txMs = transactions
            .filter {
                it.txType == "PURCHASE" && (
                    it.title.startsWith("Instant Reserve:", ignoreCase = true) ||
                        it.counterpartyAddress.equals("LunaNFT Instant Reserve", ignoreCase = true)
                    )
            }
            .mapNotNull { it.createdAt?.toDate()?.time }
            .maxOrNull() ?: 0L
        val resMs = reservations
            .filter { it.status != "CANCELLED" }
            .maxOfOrNull { it.createdAtMillis } ?: 0L
        maxOf(lastReserveAtMillis, txMs, resMs)
    }
    val latestSaleTxMillis = remember(transactions, lastSellAtMillis) {
        val txMs = transactions
            .filter { it.txType == "SALE" && !it.title.contains("Auto-Sold", ignoreCase = true) }
            .mapNotNull { it.createdAt?.toDate()?.time }
            .maxOrNull() ?: 0L
        maxOf(lastSellAtMillis, txMs)
    }
    val dailyReserveCooldownMs = if (latestReserveTxMillis > 0L) {
        (NftReservation.WINDOW_24H_MILLIS - (nowClockMillis - latestReserveTxMillis).coerceAtLeast(0L)).coerceAtLeast(0L)
    } else 0L
    val dailySellCooldownMs = if (latestSaleTxMillis > 0L) {
        (NftReservation.WINDOW_24H_MILLIS - (nowClockMillis - latestSaleTxMillis).coerceAtLeast(0L)).coerceAtLeast(0L)
    } else 0L
    LaunchedEffect(dailyReserveCooldownMs > 0L || dailySellCooldownMs > 0L) {
        while (dailyReserveCooldownMs > 0L || dailySellCooldownMs > 0L) {
            delay(30_000L)
            nowClockMillis = System.currentTimeMillis()
        }
    }
    val canWithdrawNow = withdrawableEarningsUsdt >= effectiveMinWithdraw && !hasPendingWithdrawal
    val nftsUsdt = remember(ownedNfts) {
        ownedNfts.sumOf { it.priceCrypto }
    }
    val totalPortfolioUsdt = totalWalletCashUsdt + nftsUsdt

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ObsidianElevated, ObsidianCard, NeonViolet.copy(alpha = 0.22f))
                        )
                    )
                    .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("LUNAVAULT • USDT ONLY", style = MaterialTheme.typography.labelSmall, color = AcidMint)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = NeonCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable(onClick = onOpenMint)
                                    .testTag("assets_profile_button")
                            ) {
                                Text(
                                    text = "Profile",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = ObsidianVoid.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable(onClick = onOpenWalletConnect)
                            ) {
                                Text(
                                    text = when (val p = profile?.connectedProvider) {
                                        null, "", "LunaVault", "NovaVault" -> "AetherVault"
                                        else -> p
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcidMint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${"%,.2f".format(totalPortfolioUsdt)} USDT",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Main Wallet ${"%,.2f".format(usdtBalance)} USDT • Earnings ${"%,.2f".format(withdrawableEarningsUsdt)} USDT • ${ownedNfts.size} NFTs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (pendingDepositUsdt > 0.0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = AmberGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, AmberGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .testTag("wallet_incoming_deposit_badge")
                        ) {
                            Text(
                                text = "+${"%,.2f".format(pendingDepositUsdt)} USDT Incoming Payment • Verifying",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (profile != null) {
                        Surface(
                            color = NeonCyan.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Unique Wallet Number", profile.effectiveWalletNumber))
                                    onNotify("Wallet Number copied: ${profile.formattedWalletNumber}")
                                }
                                .testTag("wallet_unique_number_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Wallet ID: ${profile.formattedWalletNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy unique wallet number", tint = NeonCyan, modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            val addr = profile?.walletAddress ?: return@clickable
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("USDT Address", addr))
                            onNotify("USDT wallet address copied")
                        }
                    ) {
                        Text(
                            text = profile?.walletAddress?.let { "USDT Wallet: ${it.take(12)}...${it.takeLast(6)}" } ?: "USDT Wallet",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy USDT wallet address", tint = NeonCyan, modifier = Modifier.size(14.dp))
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showDepositSheet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_deposit_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Deposit USDT")
                        }
                        Button(
                            onClick = { showWithdrawSheet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = TextPrimary),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_withdraw_button")
                        ) {
                            Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Withdraw USDT")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showSendSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_send_button")
                        ) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Transfer", color = TextPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showReceiveSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_receive_button")
                        ) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("USDT QR", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wallet_history_button")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("History", color = AmberGold, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Withdrawable Earnings Wallet Card (Strictly Earnings Wallet • Min 100 USDT • Repeatable • 1 Pending at a Time • 2% Fee)
        item {
            Text("Earnings Wallet (Withdrawable)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        item {
            val hasBalance = withdrawableEarningsUsdt >= effectiveMinWithdraw
            val neededMore = (effectiveMinWithdraw - withdrawableEarningsUsdt).coerceAtLeast(0.0)
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        when {
                            hasPendingWithdrawal -> AmberGold.copy(alpha = 0.75f)
                            canWithdrawNow -> AcidMint.copy(alpha = 0.7f)
                            else -> AmberGold.copy(alpha = 0.5f)
                        },
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("withdrawable_earnings_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("EARNINGS WALLET (WITHDRAWABLE)", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                            Text(
                                text = "${"%,.2f".format(withdrawableEarningsUsdt)} USDT",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (canWithdrawNow) AcidMint else TextPrimary
                            )
                        }
                        Surface(
                            color = if (canWithdrawNow) AcidMint.copy(alpha = 0.18f) else AmberGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = when {
                                    hasPendingWithdrawal -> "1ST PENDING"
                                    hasBalance -> "MIN ${"%.0f".format(effectiveMinWithdraw)} • $feePctText FEE"
                                    else -> "MIN: ${"%.0f".format(effectiveMinWithdraw)} USDT"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (canWithdrawNow) AcidMint else AmberGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Main (Trade/P2P)", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${"%,.2f".format(usdtBalance)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Referral ($15/$5)", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${"%,.2f".format(referralEarningsUsdt)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan
                                )
                            }
                        }
                        Surface(
                            color = ObsidianElevated,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Trade Profit", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${"%,.2f".format(nftSalesEarningsUsdt)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AcidMint
                                )
                            }
                        }
                    }

                    Text(
                        text = when {
                            hasPendingWithdrawal ->
                                "Your previous withdrawal is pending approval. Place your next withdrawal only after the first withdrawal succeeds (otherwise rejected)."
                            hasBalance ->
                                "Ready! Withdraw ${"%.0f".format(effectiveMinWithdraw)}+ USDT from Earnings Wallet ($feePctText fee). Repeatable again whenever Earnings reaches ${"%.0f".format(effectiveMinWithdraw)} USDT."
                            else ->
                                "Need ${"%,.2f".format(neededMore)} more USDT in Earnings Wallet (Min ${"%.0f".format(effectiveMinWithdraw)} USDT). Trade with your Main Wallet USDT to earn profits; P2P & Deposits go to Main Wallet."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasPendingWithdrawal) AmberGold else TextSecondary
                    )

                    Button(
                        onClick = { showWithdrawSheet = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canWithdrawNow) AcidMint else ObsidianElevated,
                            contentColor = if (canWithdrawNow) ObsidianVoid else TextSecondary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("earnings_withdraw_cta_button")
                    ) {
                        Text(
                            text = when {
                                hasPendingWithdrawal -> "Previous Withdrawal Pending Approval"
                                hasBalance -> "Withdraw Earnings (${"%,.2f".format(withdrawableEarningsUsdt)} USDT)"
                                else -> "Earn ${"%,.2f".format(neededMore)} More USDT to Withdraw"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (ownedNfts.isNotEmpty()) {
            item {
                Text("My NFT Collection (${ownedNfts.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
            items(ownedNfts, key = { it.id }) { nft ->
                val active24hReserve = reservations.firstOrNull {
                    (it.nftId == nft.id || it.nftTitle.equals(nft.title, ignoreCase = true)) &&
                        (it.status == "RESERVED" || it.status == "COMPLETED") &&
                        it.isWithin24Hours()
                }
                val cooldown24hReserve = if (active24hReserve == null) {
                    reservations.firstOrNull {
                        (it.nftId == nft.id || it.nftTitle.equals(nft.title, ignoreCase = true)) &&
                            it.isWithin24Hours()
                    }
                } else null
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (active24hReserve != null) AcidMint.copy(alpha = 0.6f) else ObsidianBorder,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable { onOpenNftDetail(nft) }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NftArtworkImage(
                                mediaResKey = nft.mediaResKey,
                                localMediaUri = nft.localMediaUri,
                                mediaType = nft.mediaType,
                                contentDescription = nft.title,
                                modifier = Modifier
                                    .size(72.dp)
                                    .aspectRatio(1f)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(nft.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(nft.collectionName, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ChainBadge(nft.blockchain)
                                    Text(
                                        text = "${"%,.2f".format(nft.priceCrypto)} USDT",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AcidMint
                                    )
                                }
                            }
                        }

                        val hasTxReserve24h = transactions.any { tx ->
                            val isResTx = tx.txType == "PURCHASE" && (
                                tx.title.startsWith("Instant Reserve:", ignoreCase = true) ||
                                    tx.counterpartyAddress.equals("LunaNFT Instant Reserve", ignoreCase = true)
                                )
                            if (!isResTx) return@any false
                            val matchesNft = (tx.nftId != null && tx.nftId == nft.id) ||
                                tx.title.equals("Instant Reserve: ${nft.title}", ignoreCase = true)
                            if (!matchesNft) return@any false
                            val ts = tx.createdAt?.toDate()?.time ?: return@any false
                            (nowClockMillis - ts).coerceAtLeast(0L) <= NftReservation.WINDOW_24H_MILLIS
                        }
                        val isReserved24h = active24hReserve != null || hasTxReserve24h
                        val onReserveCooldown = !isReserved24h && dailyReserveCooldownMs > 0L
                        val onSellCooldown = dailySellCooldownMs > 0L

                        if (isReserved24h && reserve24hProfitPercent > 0.0) {
                            Surface(
                                color = AcidMint.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (active24hReserve != null) {
                                        "Reserved ✓ (${formatRemaining24h(active24hReserve.remaining24hMillis(nowClockMillis))}) • Sell anytime for +${"%.1f".format(reserve24hProfitPercent)}% Profit!"
                                    } else {
                                        "Reserved ✓ (24H Profit Active) • Sell anytime for +${"%.1f".format(reserve24hProfitPercent)}% Profit!"
                                    },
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
                                onClick = { onReserveOwnedNft(nft) },
                                enabled = !isReserved24h && !onReserveCooldown,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_reserve_nft_${nft.id}")
                            ) {
                                Text(
                                    text = when {
                                        isReserved24h -> "Reserved ✓"
                                        onReserveCooldown -> "Res • ${formatRemaining24h(dailyReserveCooldownMs)}"
                                        else -> "Reserve (+${"%.1f".format(reserve24hProfitPercent)}%)"
                                    },
                                    color = when {
                                        isReserved24h -> AcidMint
                                        onReserveCooldown -> AmberGold
                                        else -> NeonCyan
                                    },
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { sellTarget = nft },
                                enabled = !onSellCooldown,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (onSellCooldown) ObsidianElevated else AcidMint,
                                    contentColor = if (onSellCooldown) AmberGold else ObsidianVoid,
                                    disabledContainerColor = ObsidianElevated,
                                    disabledContentColor = AmberGold
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sell_or_list_nft_${nft.id}")
                            ) {
                                Icon(
                                    if (onSellCooldown) Icons.Rounded.History else Icons.Rounded.Sell,
                                    contentDescription = null,
                                    tint = if (onSellCooldown) AmberGold else ObsidianVoid,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = when {
                                        onSellCooldown -> formatRemaining24h(dailySellCooldownMs)
                                        reserve24hProfitPercent > 0.0 -> "Sell (+${"%.1f".format(reserve24hProfitPercent)}%)"
                                        else -> "Sell NFT"
                                    },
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

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("USDT Transaction History", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                TextButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("wallet_full_history_button")
                ) {
                    Text("Full History →", color = NeonCyan, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "DEPOSIT", "WITHDRAW", "PURCHASE", "SALE", "BID", "SEND", "REWARD")) { type ->
                    FilterChip(
                        selected = txFilter == type,
                        onClick = { txFilter = type },
                        label = { Text(type) }
                    )
                }
            }
        }

        val filteredTx = if (txFilter == "ALL") transactions else transactions.filter { it.txType == txFilter }
        if (filteredTx.isEmpty()) {
            item {
                Text("No USDT transactions in this category yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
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
                        val icon = when (tx.txType) {
                            "SEND", "WITHDRAW" -> Icons.Rounded.ArrowUpward
                            "REWARD", "DEPOSIT", "SALE" -> Icons.Rounded.ArrowDownward
                            else -> Icons.Rounded.SwapHoriz
                        }
                        val tint = when (tx.txType) {
                            "REWARD", "DEPOSIT", "SALE" -> AcidMint
                            "SEND", "WITHDRAW" -> CoralCrimson
                            else -> NeonCyan
                        }
                        val statusColor = when (tx.status.uppercase()) {
                            "PENDING" -> AmberGold
                            "REJECTED" -> CoralCrimson
                            else -> AcidMint
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(tint.copy(alpha = 0.14f))
                        ) {
                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tx.txType} • USDT • ${tx.counterpartyAddress.take(18)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val displayCurrency = if (tx.currency.equals("LUNA", ignoreCase = true)) "Pts" else "USDT"
                            Text("${"%,.2f".format(tx.amount)} $displayCurrency", style = MaterialTheme.typography.labelLarge, color = tint)
                            Text(tx.status, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = statusColor)
                        }
                    }
                }
            }
        }
    }

    // Receive USDT QR Sheet
    if (showReceiveSheet && profile != null) {
        ModalBottomSheet(
            onDismissRequest = { showReceiveSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text("Receive USDT", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Share your Unique Wallet Number for 0-fee P2P USDT transfers or scan QR", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = NeonCyan.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("UNIQUE WALLET NUMBER (TRANSFER ID)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                text = profile.formattedWalletNumber,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Unique Wallet Number", profile.effectiveWalletNumber))
                                onNotify("Wallet Number copied: ${profile.formattedWalletNumber}")
                            },
                            modifier = Modifier.testTag("qr_copy_wallet_number_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy unique wallet number", tint = NeonCyan)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                WalletQrCanvas(
                    address = profile.walletAddress,
                    modifier = Modifier.size(190.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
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
                        Text(
                            text = profile.walletAddress,
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidMint,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("USDT Address", profile.walletAddress))
                            onNotify("USDT address copied to clipboard")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy USDT address", tint = NeonCyan)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Customer-to-Customer USDT Transfer Sheet (Admin Approval • 0 Fee • Credits Recipient Main Wallet • No Referral Bonus)
    if (showSendSheet && profile != null) {
        val totalAvailableUsdt = profile.totalWalletUsdt
        var recipient by remember { mutableStateOf("") }
        var amountText by remember { mutableStateOf(if (totalAvailableUsdt >= 10.0) "10" else "") }
        val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
        val canSubmitTransfer = recipient.trim().length in 4..100 && parsedAmount >= 1.0 && parsedAmount <= totalAvailableUsdt + 0.0001

        ModalBottomSheet(
            onDismissRequest = { showSendSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Transfer USDT to User", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Surface(
                        color = NeonCyan.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "0% FEE • P2P",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    "Send USDT directly to another AetherNFT user using their 9-digit Wallet Number. P2P transfers credit recipient's Main Trading Wallet. Recipient trades to earn 100+ USDT in Earnings Wallet to withdraw.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Your Wallet ID", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                profile.formattedWalletNumber,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = NeonCyan
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Available to Transfer", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                "${"%,.2f".format(totalAvailableUsdt)} USDT",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcidMint
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Transfer Fee", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("0.00 USDT (Free)", style = MaterialTheme.typography.labelSmall, color = AcidMint, fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Approval Mode", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("Admin Verified (Escrow Protected)", style = MaterialTheme.typography.labelSmall, color = AmberGold, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient Unique Wallet Number *") },
                    placeholder = { Text("e.g. 482 917 305 (9-digit Wallet ID)") },
                    supportingText = { Text("Enter 9-digit Wallet Number (or Invite Code / Email)", color = TextSecondary) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("p2p_transfer_recipient_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (USDT) • Min 1.00 USDT *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    trailingIcon = {
                        TextButton(
                            onClick = { amountText = "%.2f".format(totalAvailableUsdt) },
                            modifier = Modifier.testTag("p2p_transfer_max_button")
                        ) {
                            Text("MAX", color = NeonCyan, fontWeight = FontWeight.Bold)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("p2p_transfer_amount_input")
                )
                if (parsedAmount > totalAvailableUsdt + 0.0001) {
                    Text(
                        "Entered amount exceeds your available ${"%,.2f".format(totalAvailableUsdt)} USDT balance.",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralCrimson
                    )
                }
                Button(
                    onClick = {
                        onSendCrypto(recipient.trim(), "USDT", parsedAmount, "Internal Transfer")
                        showSendSheet = false
                    },
                    enabled = canSubmitTransfer,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("p2p_transfer_submit_button")
                ) {
                    Text(
                        if (parsedAmount >= 1.0) "Submit Transfer (${"%,.2f".format(parsedAmount)} USDT)" else "Submit Transfer Request",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Note: Funds are safely held in pending escrow until Admin approves. If rejected, full USDT is automatically refunded to your wallet.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Deposit USDT Sheet (USDT Payment Mode: QR Code + Platform USDT Address + Customer USDT Address Input)
    if (showDepositSheet && profile != null) {
        var depositAmount by remember { mutableStateOf("250") }
        var selectedNetwork by remember(platformUsdtNetwork) { mutableStateOf(platformUsdtNetwork) }
        var senderUsdtAddress by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showDepositSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Deposit USDT (Payment Mode)", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text("Strictly USDT only — no other currency accepted.", style = MaterialTheme.typography.bodySmall, color = AcidMint)
                    }
                    Surface(
                        color = AcidMint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "USDT ONLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidMint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                val activeNetworkLabel = if (platformUsdtNetwork.contains("BEP20", ignoreCase = true)) {
                    "USDT BEP20 • BNB Smart Chain"
                } else {
                    "USDT • $platformUsdtNetwork"
                }

                // Active Receiving Network Indicator (locked to Admin receiving address network for safety)
                Surface(
                    color = AcidMint.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("ACTIVE DEPOSIT NETWORK", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(activeNetworkLabel, style = MaterialTheme.typography.titleSmall, color = AcidMint)
                        }
                        Surface(
                            color = ObsidianVoid,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = platformUsdtNetwork.substringBefore(" "),
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Real Scannable USDT QR Code + Copyable Platform USDT Address
                val hasDepositWallet = platformUsdtAddress.trim().length >= 10
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, (if (hasDepositWallet) AcidMint else AmberGold).copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                        .testTag("deposit_usdt_qr_card")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            if (hasDepositWallet) "Scan USDT QR Code ($platformUsdtNetwork)" else "USDT Deposit Wallet Setup Pending",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasDepositWallet) NeonCyan else AmberGold
                        )
                        if (platformUsdtAddress.trim().equals(NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS, ignoreCase = true)) {
                            Image(
                                painter = painterResource(id = R.drawable.img_official_usdt_qr),
                                contentDescription = "Official BNB Smart Chain USDT Deposit QR Code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(216.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.5.dp, AcidMint.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                                    .testTag("official_usdt_deposit_qr_image")
                            )
                        } else {
                            WalletQrCanvas(
                                address = platformUsdtAddress,
                                modifier = Modifier.size(196.dp)
                            )
                        }
                        Text(
                            text = if (hasDepositWallet) {
                                "Scannable with Binance, Trust Wallet & MetaMask"
                            } else {
                                "Official receiving USDT wallet has not been set by Admin yet. Please ask Admin to configure it in the Admin App."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasDepositWallet) TextSecondary else AmberGold
                        )
                        Surface(
                            color = ObsidianVoid,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("OFFICIAL USDT DEPOSIT ADDRESS ($platformUsdtNetwork)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        text = if (hasDepositWallet) platformUsdtAddress else "Not configured yet by Admin",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasDepositWallet) AcidMint else TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (!hasDepositWallet) {
                                            onNotify("Deposit wallet not configured by Admin yet")
                                        } else {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Platform USDT Address", platformUsdtAddress))
                                            onNotify("USDT deposit address copied")
                                        }
                                    },
                                    enabled = hasDepositWallet,
                                    modifier = Modifier.testTag("copy_platform_usdt_address")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy USDT address", tint = if (hasDepositWallet) NeonCyan else TextMuted)
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = AcidMint.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = "Auto-Credit Active: Send any USDT amount on $activeNetworkLabel to the address above, then paste your Transaction Hash (TxID) below. Your exact payment is verified on-chain and automatically added to your Wallet!",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcidMint,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = depositAmount,
                    onValueChange = { depositAmount = it },
                    label = { Text("Deposit Amount (USDT) — Auto-detected from TxID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_amount_input")
                )

                // 1-Tap Direct Wallet Transfer (MetaMask / Trust Wallet / Binance)
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "1-Tap Pay Directly via Wallet App",
                            style = MaterialTheme.typography.labelLarge,
                            color = NeonCyan
                        )
                        Text(
                            text = if (hasDepositWallet) {
                                "Opens your wallet with our USDT ($platformUsdtNetwork) address & amount pre-filled."
                            } else {
                                "Available once Admin configures the official receiving USDT wallet."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val amt = depositAmount.toDoubleOrNull() ?: 0.0
                                    com.example.ui.components.WalletDeepLinkHelper.payWithMetaMask(
                                        context = context,
                                        recipientAddress = platformUsdtAddress,
                                        networkLabel = platformUsdtNetwork,
                                        amountUsdt = amt,
                                        onStatus = onNotify
                                    )
                                },
                                enabled = hasDepositWallet,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonViolet.copy(alpha = 0.7f)),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("deposit_pay_metamask_button")
                            ) {
                                Text("MetaMask", style = MaterialTheme.typography.labelMedium, color = NeonViolet, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val amt = depositAmount.toDoubleOrNull() ?: 0.0
                                    com.example.ui.components.WalletDeepLinkHelper.payWithTrustWallet(
                                        context = context,
                                        recipientAddress = platformUsdtAddress,
                                        networkLabel = platformUsdtNetwork,
                                        amountUsdt = amt,
                                        onStatus = onNotify
                                    )
                                },
                                enabled = hasDepositWallet,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("deposit_pay_trustwallet_button")
                            ) {
                                Text("Trust Wallet", style = MaterialTheme.typography.labelMedium, color = NeonCyan, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    com.example.ui.components.WalletDeepLinkHelper.payWithBinance(
                                        context = context,
                                        recipientAddress = platformUsdtAddress,
                                        networkLabel = platformUsdtNetwork,
                                        onStatus = onNotify
                                    )
                                },
                                enabled = hasDepositWallet,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, AmberGold.copy(alpha = 0.75f)),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("deposit_pay_binance_button")
                            ) {
                                Text("Binance", style = MaterialTheme.typography.labelMedium, color = AmberGold, maxLines = 1)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = senderUsdtAddress,
                    onValueChange = { senderUsdtAddress = it },
                    label = { Text("Transaction Hash (TxID) or Sender Address *") },
                    placeholder = { Text("Paste 64-char TxID for instant auto-credit to wallet") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_usdt_address_input")
                )
                Button(
                    onClick = {
                        if (!hasDepositWallet) {
                            onNotify("Deposit wallet not configured by Admin yet")
                            return@Button
                        }
                        val amt = depositAmount.toDoubleOrNull() ?: 0.0
                        onDepositFunds("USDT", amt, senderUsdtAddress, selectedNetwork)
                        showDepositSheet = false
                    },
                    enabled = hasDepositWallet,
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_deposit_button")
                ) {
                    Text("Verify Payment & Auto-Credit Wallet", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Withdraw USDT Sheet (Earnings Wallet ONLY • Min 100 USDT • Repeatable • 1 Pending at a Time • 2% Fee)
    if (showWithdrawSheet && profile != null) {
        val minReq = effectiveMinWithdraw
        val availEarnings = profile.totalWithdrawableEarningsUsdt
        var withdrawAmount by remember {
            mutableStateOf(
                if (availEarnings >= minReq) {
                    "%.2f".format(availEarnings)
                } else {
                    ""
                }
            )
        }
        var withdrawNetwork by remember { mutableStateOf(NovaCatalog.usdtNetworks.first()) }
        var withdrawUsdtAddress by remember { mutableStateOf("") }
        val parsedAmount = withdrawAmount.toDoubleOrNull() ?: 0.0
        val estimatedFeeUsdt = UserProfile.calculateWithdrawalFeeUsdt(parsedAmount, effectiveWithdrawFeePct)
        val estimatedNetPayoutUsdt = (parsedAmount - estimatedFeeUsdt).coerceAtLeast(0.0)
        val meetsRules = !hasPendingWithdrawal &&
            availEarnings >= minReq &&
            parsedAmount >= minReq &&
            parsedAmount <= availEarnings + 0.0001

        ModalBottomSheet(
            onDismissRequest = { showWithdrawSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Withdraw Earnings USDT", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text(
                            when {
                                hasPendingWithdrawal ->
                                    "Previous withdrawal is PENDING — wait until it succeeds"
                                availEarnings >= minReq ->
                                    "Earnings Wallet: ${"%,.2f".format(availEarnings)} USDT • Min ${"%.0f".format(minReq)} USDT"
                                else ->
                                    "Earnings Wallet: ${"%,.2f".format(availEarnings)} USDT (Min ${"%.0f".format(minReq)} USDT required)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!hasPendingWithdrawal && availEarnings >= minReq) AcidMint else AmberGold
                        )
                    }
                    Surface(
                        color = if (hasPendingWithdrawal) AmberGold.copy(alpha = 0.2f) else AcidMint.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (hasPendingWithdrawal) "1ST PENDING" else "MIN ${"%.0f".format(minReq)} USDT",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasPendingWithdrawal) AmberGold else AcidMint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Breakdown Box inside Withdraw Sheet (Strictly Earnings Wallet vs Main Trading Wallet)
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Main Wallet (Trading / P2P Only)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("${"%,.2f".format(profile.usdcBalance)} USDT", style = MaterialTheme.typography.labelLarge, color = TextMuted)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Referral Earnings (Withdrawable)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("${"%,.2f".format(profile.referralEarningsUsdt)} USDT", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("NFT Trade Profit (Withdrawable)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("${"%,.2f".format(profile.nftSalesEarningsUsdt)} USDT", style = MaterialTheme.typography.labelLarge, color = AcidMint)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Withdrawable Earnings", style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text("${"%,.2f".format(availEarnings)} USDT", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = AcidMint)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Minimum Withdrawal", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("${"%.0f".format(minReq)} USDT (Repeatable)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NeonCyan)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Withdrawal Fee ($feePctText)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = if (parsedAmount > 0.0) "-${"%,.2f".format(estimatedFeeUsdt)} USDT ($feePctText)" else "$feePctText",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AmberGold
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Net Payout You Receive", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = "${"%,.2f".format(estimatedNetPayoutUsdt)} USDT",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AcidMint
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Withdrawal Rule", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                text = if (hasPendingWithdrawal) "Locked until 1st succeeds" else "1 pending at a time",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (hasPendingWithdrawal) AmberGold else AcidMint
                            )
                        }
                    }
                }

                if (hasPendingWithdrawal) {
                    Surface(
                        color = AmberGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AmberGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = "Your previous withdrawal is still PENDING approval. Place a new withdrawal only after your first withdrawal succeeds — duplicate requests are rejected.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Text("Select USDT Network", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(NovaCatalog.usdtNetworks) { net ->
                        FilterChip(
                            selected = withdrawNetwork == net,
                            onClick = { withdrawNetwork = net },
                            label = { Text(net) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonViolet.copy(alpha = 0.25f),
                                selectedLabelColor = NeonCyan
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = withdrawUsdtAddress,
                    onValueChange = { withdrawUsdtAddress = it },
                    label = { Text("Your USDT Withdrawal Address *") },
                    placeholder = { Text("Enter TRC20 / BEP20 / ERC20 USDT address") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_destination_input")
                )
                OutlinedTextField(
                    value = withdrawAmount,
                    onValueChange = { withdrawAmount = it },
                    label = { Text("Withdraw Amount (Min ${"%.0f".format(minReq)} • Max ${"%,.2f".format(availEarnings)} USDT) *") },
                    trailingIcon = {
                        TextButton(onClick = { withdrawAmount = "%.2f".format(availEarnings) }) {
                            Text("MAX", color = AcidMint, fontWeight = FontWeight.Bold)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input")
                )
                Button(
                    onClick = {
                        onWithdrawFunds("USDT", parsedAmount, withdrawUsdtAddress, withdrawNetwork)
                        showWithdrawSheet = false
                    },
                    enabled = meetsRules && withdrawUsdtAddress.trim().length >= 10,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcidMint,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = ObsidianElevated,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_withdraw_button")
                ) {
                    Text(
                        text = when {
                            hasPendingWithdrawal -> "Wait for Previous Withdrawal to Succeed"
                            availEarnings < minReq -> "Minimum ${"%.0f".format(minReq)} USDT Earnings Required"
                            parsedAmount < minReq -> "Enter at Least ${"%.0f".format(minReq)} USDT"
                            parsedAmount > availEarnings + 0.0001 -> "Exceeds Earnings Wallet Balance"
                            withdrawUsdtAddress.trim().length < 10 -> "Enter Valid USDT Address"
                            else -> "Confirm Withdrawal (Net ${"%,.2f".format(estimatedNetPayoutUsdt)} USDT)"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Separate Instant Sell Confirmation Dialog (Principal -> Main Wallet • +3% Profit -> Earnings Wallet)
    sellTarget?.let { nft ->
        val officialPrice = nft.priceCrypto
        val bonus24hUsdt = if (reserve24hProfitPercent > 0.0) {
            officialPrice * (reserve24hProfitPercent / 100.0)
        } else {
            0.0
        }
        val effectiveFeePct = if (reserve24hProfitPercent > 0.0) 0.0 else commissionPercent
        val feeUsdt = officialPrice * (effectiveFeePct / 100.0)
        val principalReturnUsdt = (officialPrice - feeUsdt).coerceAtLeast(0.0)
        val onSellCooldown = dailySellCooldownMs > 0L

        AlertDialog(
            onDismissRequest = { sellTarget = null },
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
                                Text(
                                    "${"%,.2f".format(principalReturnUsdt)} USDT",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    if (effectiveFeePct <= 0.0) "Marketplace Fee (0%)" else "Marketplace Fee (${"%.1f".format(effectiveFeePct)}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    if (feeUsdt <= 0.0) "0.00 USDT (Zero Fee)" else "-${"%,.2f".format(feeUsdt)} USDT",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (feeUsdt <= 0.0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (feeUsdt <= 0.0) AcidMint else CoralCrimson
                                )
                            }
                            Surface(color = ObsidianBorder, modifier = Modifier.fillMaxWidth().height(1.dp)) {}
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Instant Profit (+${"%.1f".format(reserve24hProfitPercent)}%) → Earnings", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = AcidMint)
                                Text(
                                    "+${"%,.2f".format(bonus24hUsdt)} USDT",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AcidMint
                                )
                            }
                        }
                    }

                    Surface(
                        color = (if (onSellCooldown) AmberGold else AcidMint).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                (if (onSellCooldown) AmberGold else AcidMint).copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                    ) {
                        Text(
                            text = if (onSellCooldown) {
                                "24H Sell Limit Active • Next Instant Sell available in ${formatRemaining24h(dailySellCooldownMs)}."
                            } else {
                                "Instant Payout: ${"%,.2f".format(principalReturnUsdt)} USDT returns to your Main Wallet and +${"%,.2f".format(bonus24hUsdt)} USDT (+${"%.1f".format(reserve24hProfitPercent)}%) adds immediately to your Earnings Wallet."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (onSellCooldown) AmberGold else AcidMint,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSellNft(nft)
                        sellTarget = null
                    },
                    enabled = !onSellCooldown,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcidMint,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = ObsidianElevated,
                        disabledContentColor = AmberGold
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("instant_sell_nft_button")
                ) {
                    Text(
                        if (onSellCooldown) "Wait ${formatRemaining24h(dailySellCooldownMs)}" else "Confirm Instant Sell",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { sellTarget = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
