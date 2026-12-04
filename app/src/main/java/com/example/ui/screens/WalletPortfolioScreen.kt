package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NftItem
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
    onOpenWalletConnect: () -> Unit,
    onOpenNftDetail: (NftItem) -> Unit,
    onToggleListing: (NftItem, Double, Boolean) -> Unit,
    onSendCrypto: (recipient: String, symbol: String, amount: Double, chain: String) -> Unit,
    onDepositFunds: (symbol: String, amount: Double, sourceMethod: String, chain: String) -> Unit,
    onWithdrawFunds: (symbol: String, amount: Double, destination: String, chain: String) -> Unit,
    onOpenMint: () -> Unit = {},
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var showReceiveSheet by remember { mutableStateOf(false) }
    var showSendSheet by remember { mutableStateOf(false) }
    var showDepositSheet by remember { mutableStateOf(false) }
    var showWithdrawSheet by remember { mutableStateOf(false) }
    var txFilter by remember { mutableStateOf("ALL") }
    var relistTarget by remember { mutableStateOf<NftItem?>(null) }

    val ownedNfts = (ownedNftsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    val tokensUsd = remember(profile) {
        if (profile == null) 0.0
        else (profile.ethBalance * NovaCatalog.usdPricePerToken("ETH")) +
            (profile.maticBalance * NovaCatalog.usdPricePerToken("MATIC")) +
            (profile.bnbBalance * NovaCatalog.usdPricePerToken("BNB")) +
            (profile.solBalance * NovaCatalog.usdPricePerToken("SOL")) +
            profile.usdcBalance
    }
    val nftsUsd = remember(ownedNfts) {
        ownedNfts.sumOf { it.priceCrypto * NovaCatalog.usdPricePerToken(it.currencySymbol) }
    }
    val totalPortfolioUsd = tokensUsd + nftsUsd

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
                    .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("MY ASSETS • PORTFOLIO", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = NeonCyan.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable(onClick = onOpenMint)
                                    .testTag("assets_mint_nft_button")
                            ) {
                                Text(
                                    text = "+ Mint NFT",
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
                                    text = profile?.connectedProvider ?: "NovaVault",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcidMint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$${"%,.2f".format(totalPortfolioUsd)}",
                        style = MaterialTheme.typography.displaySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Tokens $${"%,.0f".format(tokensUsd)} • ${ownedNfts.size} NFTs ($${"%,.0f".format(nftsUsd)})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            val addr = profile?.walletAddress ?: return@clickable
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Wallet Address", addr))
                            onNotify("Wallet address copied")
                        }
                    ) {
                        Text(
                            text = profile?.walletAddress?.let { "${it.take(10)}...${it.takeLast(6)}" } ?: "0x...",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy wallet address", tint = NeonCyan, modifier = Modifier.size(14.dp))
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
                            Text("Add Funds")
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
                            Text("Withdraw")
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
                            Text("Send", color = TextPrimary)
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
                            Text("Receive", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onOpenWalletConnect,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Link", color = TextPrimary)
                        }
                    }
                }
            }
        }

        item {
            Text("Crypto Balances", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        item {
            val balances = listOf(
                Triple("ETH", profile?.ethBalance ?: 0.0, "Ethereum"),
                Triple("MATIC", profile?.maticBalance ?: 0.0, "Polygon"),
                Triple("BNB", profile?.bnbBalance ?: 0.0, "BNB Chain"),
                Triple("SOL", profile?.solBalance ?: 0.0, "Solana"),
                Triple("USDC", profile?.usdcBalance ?: 0.0, "Multi-Chain")
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(balances) { (symbol, amount, chain) ->
                    val usd = amount * NovaCatalog.usdPricePerToken(symbol)
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .width(148.dp)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(symbol, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                            Text(chain, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("${"%.3f".format(amount)}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("$${"%,.2f".format(usd)}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }

        item {
            Text("My NFT Collection (${ownedNfts.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        if (ownedNfts.isEmpty()) {
            item {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text("Your Vault Is Ready", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Mint an NFT in the Mint tab or acquire a Genesis collectible from Explore.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(ownedNfts, key = { it.id }) { nft ->
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                        .clickable { onOpenNftDetail(nft) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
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
                                    text = "${"%.2f".format(nft.priceCrypto)} ${nft.currencySymbol}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NeonCyan
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { relistTarget = nft },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Sell, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (nft.listed) "Listed" else "List", color = TextPrimary)
                        }
                    }
                }
            }
        }

        item {
            Text("Transaction History", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("ALL", "DEPOSIT", "WITHDRAW", "PURCHASE", "MINT", "BID", "SEND", "REWARD")) { type ->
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
                Text("No transactions in this category yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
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
                            "REWARD", "DEPOSIT" -> Icons.Rounded.ArrowDownward
                            else -> Icons.Rounded.SwapHoriz
                        }
                        val tint = when (tx.txType) {
                            "REWARD", "DEPOSIT" -> AcidMint
                            "SEND", "WITHDRAW" -> CoralCrimson
                            else -> NeonCyan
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
                            Text("${tx.txType} • ${tx.chain} • ${tx.txHash.take(12)}...", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${"%.3f".format(tx.amount)} ${tx.currency}", style = MaterialTheme.typography.labelLarge, color = tint)
                            Text(tx.status, style = MaterialTheme.typography.labelSmall, color = AcidMint)
                        }
                    }
                }
            }
        }
    }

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
                Text("Receive Crypto & NFTs", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Scan QR or copy your multi-chain NovaVault address", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(modifier = Modifier.height(18.dp))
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
                            color = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Wallet Address", profile.walletAddress))
                            onNotify("Address copied to clipboard")
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy address", tint = NeonCyan)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showSendSheet && profile != null) {
        var recipient by remember { mutableStateOf("0x94F2c8B10e4D93a7481C501B82A4E023F91C1180") }
        var amountText by remember { mutableStateOf("0.25") }
        var selectedSymbol by remember { mutableStateOf("ETH") }
        var selectedChain by remember { mutableStateOf("Ethereum") }

        ModalBottomSheet(
            onDismissRequest = { showSendSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Send Crypto Transfer", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("ETH" to "Ethereum", "MATIC" to "Polygon", "BNB" to "BNB Chain", "SOL" to "Solana", "USDC" to "Polygon")) { (sym, chain) ->
                        FilterChip(
                            selected = selectedSymbol == sym,
                            onClick = {
                                selectedSymbol = sym
                                selectedChain = chain
                            },
                            label = { Text(sym) }
                        )
                    }
                }
                OutlinedTextField(
                    value = recipient,
                    onValueChange = { recipient = it },
                    label = { Text("Recipient 0x / Sol Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount ($selectedSymbol)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        onSendCrypto(recipient, selectedSymbol, amt, selectedChain)
                        showSendSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Authorize & Send", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDepositSheet && profile != null) {
        var depositAmount by remember { mutableStateOf("250") }
        var depositSymbol by remember { mutableStateOf("USDC") }
        var depositChain by remember { mutableStateOf("Polygon") }
        var depositMethod by remember { mutableStateOf("UPI / Bank Transfer") }

        ModalBottomSheet(
            onDismissRequest = { showDepositSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Add Funds (Deposit)", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("Select currency and deposit method to fund your NovaVault.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("USDC" to "Polygon", "ETH" to "Ethereum", "MATIC" to "Polygon", "BNB" to "BNB Chain", "SOL" to "Solana")) { (sym, chain) ->
                        FilterChip(
                            selected = depositSymbol == sym,
                            onClick = {
                                depositSymbol = sym
                                depositChain = chain
                            },
                            label = { Text(sym) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("UPI / Bank Transfer", "Debit / Credit Card", "External Crypto Wallet")) { method ->
                        FilterChip(
                            selected = depositMethod == method,
                            onClick = { depositMethod = method },
                            label = { Text(method) }
                        )
                    }
                }
                OutlinedTextField(
                    value = depositAmount,
                    onValueChange = { depositAmount = it },
                    label = { Text("Deposit Amount ($depositSymbol)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deposit_amount_input")
                )
                Button(
                    onClick = {
                        val amt = depositAmount.toDoubleOrNull() ?: 0.0
                        onDepositFunds(depositSymbol, amt, depositMethod, depositChain)
                        showDepositSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_deposit_button")
                ) {
                    Text("Confirm & Add Funds", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showWithdrawSheet && profile != null) {
        var withdrawAmount by remember { mutableStateOf("100") }
        var withdrawSymbol by remember { mutableStateOf("USDC") }
        var withdrawChain by remember { mutableStateOf("Polygon") }
        var withdrawDest by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showWithdrawSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text("Withdraw Funds", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("Transfer funds to your bank, UPI ID, or external Web3 wallet.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("USDC" to "Polygon", "ETH" to "Ethereum", "MATIC" to "Polygon", "BNB" to "BNB Chain", "SOL" to "Solana")) { (sym, chain) ->
                        FilterChip(
                            selected = withdrawSymbol == sym,
                            onClick = {
                                withdrawSymbol = sym
                                withdrawChain = chain
                            },
                            label = { Text(sym) }
                        )
                    }
                }
                OutlinedTextField(
                    value = withdrawDest,
                    onValueChange = { withdrawDest = it },
                    label = { Text("UPI ID / Bank Account / Wallet Address") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_destination_input")
                )
                OutlinedTextField(
                    value = withdrawAmount,
                    onValueChange = { withdrawAmount = it },
                    label = { Text("Withdraw Amount ($withdrawSymbol)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("withdraw_amount_input")
                )
                Button(
                    onClick = {
                        val amt = withdrawAmount.toDoubleOrNull() ?: 0.0
                        onWithdrawFunds(withdrawSymbol, amt, withdrawDest, withdrawChain)
                        showWithdrawSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = TextPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_withdraw_button")
                ) {
                    Text("Confirm Withdrawal", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    relistTarget?.let { nft ->
        var priceText by remember { mutableStateOf(nft.priceCrypto.toString()) }
        var listed by remember { mutableStateOf(nft.listed) }
        AlertDialog(
            onDismissRequest = { relistTarget = null },
            containerColor = ObsidianSurface,
            title = { Text("Manage Listing: ${nft.title}", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Listing Price (${nft.currencySymbol})") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = listed, onClick = { listed = true }, label = { Text("Listed for Sale") })
                        FilterChip(selected = !listed, onClick = { listed = false }, label = { Text("Vault (Unlisted)") })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onToggleListing(nft, priceText.toDoubleOrNull() ?: nft.priceCrypto, listed)
                        relistTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { relistTarget = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
