package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NftItem
import com.example.data.model.NovaCatalog
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.ui.components.NftArtworkImage
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ProfileGreenSurface
import com.example.ui.theme.ProfileRedSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Locale

internal enum class CustomerFundVisualStatus {
    DEPOSITED,
    WITHDRAWN,
    NONE
}

internal fun resolveCustomerFundVisualStatus(
    user: UserProfile,
    userTransactions: List<WalletTransaction>,
    activeFilter: String = "All"
): CustomerFundVisualStatus {
    val depositTxs = userTransactions.filter { it.txType == "DEPOSIT" }
    val withdrawTxs = userTransactions.filter { it.txType == "WITHDRAW" }

    val hasDeposit = user.depositCount > 0L || user.totalDepositedUsd > 0.0 || depositTxs.isNotEmpty()
    val hasWithdraw = user.withdrawalCount > 0L || user.totalWithdrawnUsd > 0.0 || withdrawTxs.isNotEmpty()

    if (activeFilter == "Added Funds" && hasDeposit) return CustomerFundVisualStatus.DEPOSITED
    if (activeFilter == "Withdrew" && hasWithdraw) return CustomerFundVisualStatus.WITHDRAWN

    return when {
        hasDeposit && !hasWithdraw -> CustomerFundVisualStatus.DEPOSITED
        hasWithdraw && !hasDeposit -> CustomerFundVisualStatus.WITHDRAWN
        hasDeposit && hasWithdraw -> {
            val latestDepositSec = depositTxs.maxOfOrNull { it.createdAt?.seconds ?: 0L } ?: 0L
            val latestWithdrawSec = withdrawTxs.maxOfOrNull { it.createdAt?.seconds ?: 0L } ?: 0L
            when {
                latestWithdrawSec > latestDepositSec -> CustomerFundVisualStatus.WITHDRAWN
                latestDepositSec > latestWithdrawSec -> CustomerFundVisualStatus.DEPOSITED
                user.totalWithdrawnUsd > user.totalDepositedUsd -> CustomerFundVisualStatus.WITHDRAWN
                else -> CustomerFundVisualStatus.DEPOSITED
            }
        }
        else -> CustomerFundVisualStatus.NONE
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCustomerLedgerSheet(
    customer: UserProfile,
    allTransactions: List<WalletTransaction>,
    directTransactionsState: com.example.data.model.UiState<List<WalletTransaction>> = com.example.data.model.UiState.Success(emptyList()),
    allNfts: List<NftItem> = emptyList(),
    onModerateNft: (nftId: String, verified: Boolean, featured: Boolean, listed: Boolean, visibility: String) -> Unit = { _, _, _, _, _ -> },
    onInspectNftGraph: (NftItem) -> Unit = {},
    onDeleteNft: (NftItem) -> Unit = {},
    onDismiss: () -> Unit
) {
    val directTxs = (directTransactionsState as? com.example.data.model.UiState.Success)?.data.orEmpty()
    val customerTxs = remember(customer.userId, allTransactions, directTxs) {
        (directTxs + allTransactions.filter { it.userId == customer.userId })
            .distinctBy { it.id.ifBlank { "${it.txHash}_${it.createdAt?.seconds}" } }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val customerOwnedNfts = remember(customer.userId, allNfts) {
        allNfts.filter { it.ownerId == customer.userId }
    }
    val depositTxs = remember(customerTxs) { customerTxs.filter { it.txType == "DEPOSIT" } }
    val withdrawTxs = remember(customerTxs) { customerTxs.filter { it.txType == "WITHDRAW" } }

    val fundStatus = remember(customer, customerTxs) {
        resolveCustomerFundVisualStatus(customer, customerTxs)
    }
    val profileCardColor = when (fundStatus) {
        CustomerFundVisualStatus.DEPOSITED -> ProfileGreenSurface
        CustomerFundVisualStatus.WITHDRAWN -> ProfileRedSurface
        CustomerFundVisualStatus.NONE -> ObsidianCard
    }
    val profileBorderColor = when (fundStatus) {
        CustomerFundVisualStatus.DEPOSITED -> AcidMint.copy(alpha = 0.85f)
        CustomerFundVisualStatus.WITHDRAWN -> CoralCrimson.copy(alpha = 0.85f)
        CustomerFundVisualStatus.NONE -> ObsidianBorder
    }
    val profileAccentColor = when (fundStatus) {
        CustomerFundVisualStatus.DEPOSITED -> AcidMint
        CustomerFundVisualStatus.WITHDRAWN -> CoralCrimson
        CustomerFundVisualStatus.NONE -> NeonCyan
    }
    val statusBadgeText = when (fundStatus) {
        CustomerFundVisualStatus.DEPOSITED -> "FUND ADDED"
        CustomerFundVisualStatus.WITHDRAWN -> "WITHDREW"
        CustomerFundVisualStatus.NONE -> "REGISTERED"
    }

    val effectiveDepositedUsd = remember(customer, depositTxs) {
        maxOf(
            customer.totalDepositedUsd,
            depositTxs.sumOf { it.amount * NovaCatalog.usdPricePerToken(it.currency) }
        )
    }
    val effectiveDepositCount = maxOf(customer.depositCount.toInt(), depositTxs.size)

    val effectiveWithdrawnUsd = remember(customer, withdrawTxs) {
        maxOf(
            customer.totalWithdrawnUsd,
            withdrawTxs.sumOf { it.amount * NovaCatalog.usdPricePerToken(it.currency) }
        )
    }
    val effectiveWithdrawalCount = maxOf(customer.withdrawalCount.toInt(), withdrawTxs.size)

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val joinedText = customer.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Registered"

    val usdtBalance = customer.usdcBalance

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("admin_ledger_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = NeonCyan
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Customer Full Ledger & NFT Oversight",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                color = profileCardColor,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, profileBorderColor, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(profileAccentColor.copy(alpha = 0.24f))
                                .border(1.5.dp, profileAccentColor, CircleShape)
                        ) {
                            Text(
                                text = (customer.displayName.firstOrNull() ?: 'U').uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = profileAccentColor
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            customer.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = profileAccentColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.border(1.dp, profileAccentColor.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        ) {
                            Text(
                                text = statusBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = profileAccentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    LedgerMetaRow("Username", customer.username?.let { "@$it" } ?: "—")
                    LedgerMetaRow("Email", customer.email ?: "—")
                    LedgerMetaRow(
                        "Mobile No.",
                        if (!customer.phoneNumber.isNullOrBlank()) {
                            "${customer.countryCode ?: ""} ${customer.phoneNumber}".trim()
                        } else "—"
                    )
                    LedgerMetaRow("Joined On", joinedText)
                    LedgerMetaRow("Referral Code", "${customer.referralCode} (Invited: ${customer.invitedCount})")
                    if (!customer.referredByCode.isNullOrBlank()) {
                        LedgerMetaRow("Referred By", customer.referredByCode)
                    }
                    LedgerMetaRow("Wallet", "${customer.walletAddress.take(14)}... (${customer.connectedProvider})")
                    LedgerMetaRow("Trading USDT", "${"%,.2f".format(usdtBalance)} USDT")
                    LedgerMetaRow("Referral Earnings", "${"%,.2f".format(customer.referralEarningsUsdt)} USDT")
                    LedgerMetaRow("NFT Sales Earnings", "${"%,.2f".format(customer.nftSalesEarningsUsdt)} USDT")
                    LedgerMetaRow("Withdrawable Earnings", "${"%,.2f".format(customer.totalWithdrawableEarningsUsdt)} USDT (Min 100)")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                LedgerSummaryBox(
                    label = "Fund Added ($effectiveDepositCount)",
                    value = "$${"%,.2f".format(effectiveDepositedUsd)}",
                    accent = AcidMint,
                    modifier = Modifier.weight(1f)
                )
                LedgerSummaryBox(
                    label = "Withdrawn ($effectiveWithdrawalCount)",
                    value = "$${"%,.2f".format(effectiveWithdrawnUsd)}",
                    accent = CoralCrimson,
                    modifier = Modifier.weight(1f)
                )
            }

            // Customer NFT Holdings Oversight Section
            Text(
                "Customer Owned NFTs (${customerOwnedNfts.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NeonCyan
            )
            if (customerOwnedNfts.isEmpty()) {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "This customer does not hold any NFTs yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    customerOwnedNfts.forEach { nft ->
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        NftArtworkImage(
                                            mediaResKey = nft.mediaResKey,
                                            localMediaUri = nft.localMediaUri,
                                            mediaType = nft.mediaType,
                                            contentDescription = nft.title,
                                            modifier = Modifier.size(46.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = nft.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${"%,.2f".format(nft.priceCrypto)} USDT • ${if (nft.listed) "LISTED" else "VAULTED"} • ${nft.visibility}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AcidMint
                                        )
                                    }
                                    IconButton(onClick = { onInspectNftGraph(nft) }) {
                                        Icon(Icons.AutoMirrored.Rounded.ShowChart, contentDescription = "View NFT chart", tint = NeonCyan)
                                    }
                                    IconButton(onClick = { onDeleteNft(nft) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove NFT", tint = CoralCrimson)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            onModerateNft(nft.id, nft.verified, nft.featured, !nft.listed, nft.visibility)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = if (nft.listed) "Unlist" else "List",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val nextVis = if (nft.visibility == "PUBLIC") "PRIVATE" else "PUBLIC"
                                            onModerateNft(nft.id, nft.verified, nft.featured, nft.listed, nextVis)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (nft.visibility == "PUBLIC") Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = NeonCyan,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (nft.visibility == "PUBLIC") "Hide" else "Make Public",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeonCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                "All Account Activity (${customerTxs.size})",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            if (customerTxs.isEmpty()) {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No deposits, withdrawals, or trades recorded for this customer yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                ) {
                    items(customerTxs, key = { "${it.id}_${it.txHash}" }) { tx ->
                        val accent = when (tx.txType) {
                            "DEPOSIT", "REWARD" -> AcidMint
                            "WITHDRAW", "SEND" -> CoralCrimson
                            "BID" -> AmberGold
                            else -> NeonCyan
                        }
                        val timeStr = tx.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: ""
                        Surface(
                            color = ObsidianVoid,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ObsidianBorder.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(10.dp)
                            ) {
                                Surface(
                                    color = accent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = tx.txType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tx.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${tx.counterpartyAddress.take(24)} • $timeStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    "${"%.2f".format(tx.amount)} ${tx.currency}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun LedgerMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(modifier = Modifier.width(10.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LedgerSummaryBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
    }
}
