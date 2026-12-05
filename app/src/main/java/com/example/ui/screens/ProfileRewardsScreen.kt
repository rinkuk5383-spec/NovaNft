package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformConfig
import com.example.data.model.RewardOption
import com.example.data.model.RewardRedemption
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.TransactionPinDialog
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileRewardsScreen(
    profile: UserProfile?,
    platformConfig: PlatformConfig,
    redemptionsState: UiState<List<RewardRedemption>>,
    ownedCount: Int,
    txCount: Int,
    activeReservesCount: Int = 0,
    activeStakesCount: Int = 0,
    onOpenWalletConnect: () -> Unit,
    onOpenMarketStats: () -> Unit = {},
    onOpenMintNft: () -> Unit = {},
    onClaimDailyCheckIn: (UserProfile) -> Unit,
    onApplyReferralCode: (UserProfile, String) -> Unit,
    onRedeemReward: (UserProfile, RewardOption) -> Unit,
    onUpdateSecurity: (biometricEnabled: Boolean, newPin: String?) -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var referralInput by remember { mutableStateOf("") }
    var showPinSetupDialog by remember { mutableStateOf(false) }

    val todayEpoch = System.currentTimeMillis() / 86_400_000L
    val checkedInToday = (profile?.lastCheckInDay ?: 0L) >= todayEpoch
    val redemptions = (redemptionsState as? UiState.Success)?.data ?: emptyList()
    val tier = remember(ownedCount, txCount, profile?.novaPoints) {
        NovaVaultFeaturesStore.computeCollectorTier(ownedCount, txCount, profile?.novaPoints ?: 0L)
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(NeonCyan.copy(alpha = 0.16f))
                                .border(1.5.dp, NeonCyan, CircleShape)
                        ) {
                            Text(
                                text = (profile?.displayName?.firstOrNull() ?: 'N').uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = NeonCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(profile?.displayName ?: "Luna Collector", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                Surface(
                                    color = AmberGold.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.border(1.dp, AmberGold.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                ) {
                                    Text(
                                        text = "LV.${tier.level}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            val uname = profile?.username
                            if (!uname.isNullOrBlank()) {
                                Text("@$uname", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            Text(profile?.email ?: "Verified Luna Account", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            val phone = profile?.phoneNumber
                            if (!phone.isNullOrBlank()) {
                                Text(
                                    "${profile.countryCode ?: ""} $phone".trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        IconButton(onClick = onSignOut, modifier = Modifier.testTag("sign_out_button")) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out", tint = CoralCrimson)
                        }
                    }

                    // Collector Level Progress
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tier.title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text(tier.nextLevelLabel, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        }
                        LinearProgressIndicator(
                            progress = { tier.progress },
                            color = NeonCyan,
                            trackColor = ObsidianElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(tier.perkSummary, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }

                    // Quick Mine Metrics Strip
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MineMetricPill("NFTs", "$ownedCount", NeonCyan, Modifier.weight(1f))
                        MineMetricPill("Stakes", "$activeStakesCount", AcidMint, Modifier.weight(1f))
                        MineMetricPill("Reserves", "$activeReservesCount", AmberGold, Modifier.weight(1f))
                        MineMetricPill("Earnings", "$${"%.0f".format(profile?.totalWithdrawableEarningsUsdt ?: 0.0)}", NeonViolet, Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenMarketStats,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mine_open_market_button")
                        ) {
                            Text("Market Stats", color = NeonCyan)
                        }
                        OutlinedButton(
                            onClick = onOpenMintNft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mine_open_mint_button")
                        ) {
                            Text("Mint NFT", color = AcidMint)
                        }
                    }
                }
            }
        }

        // Daily Check-in Streak
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AmberGold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Daily Check-In Streak", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${profile?.checkInStreak ?: 0} Day Streak", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                            }
                        }
                        Button(
                            onClick = { profile?.let(onClaimDailyCheckIn) },
                            enabled = profile != null && !checkedInToday,
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("daily_checkin_button")
                        ) {
                            Text(if (checkedInToday) "Claimed" else "Check In")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val streakMod = ((profile?.checkInStreak ?: 0L) % 7L).toInt()
                        val activeDays = if ((profile?.checkInStreak ?: 0L) > 0 && streakMod == 0) 7 else streakMod
                        (1..7).forEach { day ->
                            val done = day <= activeDays
                            Surface(
                                color = if (done) AmberGold.copy(alpha = 0.22f) else ObsidianElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .size(38.dp)
                                    .border(1.dp, if (done) AmberGold else ObsidianBorder, RoundedCornerShape(10.dp))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("D$day", style = MaterialTheme.typography.labelSmall, color = if (done) AmberGold else TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Referral Dashboard
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Referral & Affiliate Rewards", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        "Earn USDT referral commissions (+10 USDT welcome / +15 USDT per invite + 5% trade commission) and NFT sales earnings. Withdraw once total earnings reach 100 USDT.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReferralStatTile("Referral", "${"%.2f".format(profile?.referralEarningsUsdt ?: 0.0)} USDT", Modifier.weight(1f))
                        ReferralStatTile("NFT Sales", "${"%.2f".format(profile?.nftSalesEarningsUsdt ?: 0.0)} USDT", Modifier.weight(1f))
                        ReferralStatTile("Withdrawable", "${"%.2f".format(profile?.totalWithdrawableEarningsUsdt ?: 0.0)} USDT", Modifier.weight(1f))
                    }
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("YOUR INVITE CODE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(profile?.referralCode ?: "LUNA0000", style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                            }
                            IconButton(onClick = {
                                val code = profile?.referralCode ?: return@IconButton
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Referral Code", code))
                                onNotify("Referral code copied")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy referral code", tint = NeonCyan)
                            }
                            IconButton(onClick = {
                                val code = profile?.referralCode ?: return@IconButton
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Join me on LunaNFT USDT Marketplace! Use code $code to earn USDT referral rewards: https://lunanft.app/invite/$code")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share LunaNFT Invite"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share invite link", tint = AcidMint)
                            }
                        }
                    }

                    if (profile?.referredByCode.isNullOrBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = referralInput,
                                onValueChange = { referralInput = it },
                                label = { Text("Have a friend's code?") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (profile != null && referralInput.isNotBlank()) {
                                        onApplyReferralCode(profile, referralInput)
                                        referralInput = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Apply")
                            }
                        }
                    } else {
                        Text(
                            "Referred by ${profile?.referredByCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidMint
                        )
                    }
                }
            }
        }

        // Security & Web3 Wallet
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Security & USDT Wallet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    OutlinedButton(
                        onClick = onOpenWalletConnect,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wallet: ${profile?.connectedProvider ?: "LunaVault"} (Switch / Link)", color = TextPrimary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = NeonCyan)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Biometric Vault Lock", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Fingerprint / Face unlock for trades", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        Switch(
                            checked = profile?.biometricEnabled == true,
                            onCheckedChange = { enabled -> onUpdateSecurity(enabled, null) },
                            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianVoid, checkedTrackColor = NeonCyan)
                        )
                    }

                    Button(
                        onClick = { showPinSetupDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated, contentColor = TextPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_pin_button")
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (profile?.pinHash.isNullOrBlank()) "Set 6-Digit Transaction PIN" else "Update 6-Digit Transaction PIN")
                    }
                }
            }
        }

        // Trading Milestones
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Trading Milestones", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    MilestoneRow("Collector Vault (Own 3+ NFTs)", ownedCount, 3)
                    MilestoneRow("Active Trader (5+ Transactions)", txCount, 5)
                }
            }
        }

        // Reward Redemption Center
        item {
            Text("Reward Redemption Center", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }

        items(NovaCatalog.rewardOptions) { reward ->
            val canAfford = (profile?.novaPoints ?: 0L) >= reward.costPoints
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(30.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reward.badge, style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Text(reward.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(reward.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { profile?.let { onRedeemReward(it, reward) } },
                        enabled = profile != null && canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("${reward.costPoints} pts")
                    }
                }
            }
        }

        if (redemptions.isNotEmpty()) {
            item {
                Text("Redeemed Vouchers", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
            items(redemptions, key = { it.id }) { item ->
                Surface(
                    color = AcidMint.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, AcidMint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AcidMint)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.rewardTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Code: ${item.voucherCode}", style = MaterialTheme.typography.labelSmall, color = AcidMint)
                        }
                        Text(item.status, style = MaterialTheme.typography.labelSmall, color = AcidMint)
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        TransactionPinDialog(
            title = "Set Transaction PIN",
            subtitle = "Enter a new 6-digit PIN",
            expectedPinHash = null,
            biometricEnabled = false,
            onDismiss = { showPinSetupDialog = false },
            onPinVerifiedOrSet = { pin ->
                onUpdateSecurity(profile?.biometricEnabled == true, pin)
                showPinSetupDialog = false
            }
        )
    }
}

@Composable
private fun ReferralStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        }
    }
}

@Composable
private fun MilestoneRow(title: String, current: Int, goal: Int) {
    val progress = (current.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            Text("${current.coerceAtMost(goal)}/$goal", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = if (progress >= 1f) AcidMint else NeonCyan,
            trackColor = ObsidianElevated,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun MineMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

