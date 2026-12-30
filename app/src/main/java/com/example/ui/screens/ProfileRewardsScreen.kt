package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.model.AppMasterSettings
import com.example.data.model.PlatformConfig
import com.example.data.model.ReferralChainMember
import com.example.data.model.UserProfile
import com.example.ui.components.ReferralChainNetworkCard
import com.example.ui.components.TransactionPinDialog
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
import com.example.BuildConfig
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private const val APP_REFER_DOWNLOAD_BASE_URL = "lunanft://join?ref="

@Composable
fun ProfileRewardsScreen(
    profile: UserProfile?,
    platformConfig: PlatformConfig,
    masterSettings: AppMasterSettings = AppMasterSettings(),
    referralChainMembers: List<ReferralChainMember> = emptyList(),
    ownedCount: Int,
    txCount: Int,
    activeReservesCount: Int = 0,
    activeStakesCount: Int = 0,
    onOpenWalletConnect: () -> Unit,
    onOpenMarketStats: () -> Unit = {},
    onOpenMintNft: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onUpdateProfile: (displayName: String, username: String?, phoneNumber: String?, countryCode: String?) -> Unit = { _, _, _, _ -> },
    onApplyReferralCode: (UserProfile, String) -> Unit,
    onUpdateSecurity: (biometricEnabled: Boolean, newPin: String?) -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    var referralInput by remember { mutableStateOf("") }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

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
        // Profile Header Card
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
                                text = (profile?.displayName?.firstOrNull() ?: 'L').uppercase(),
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
                                Text(profile?.displayName ?: "Aether Collector", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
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
                            Text(profile?.email ?: "Verified AetherNFT Account", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            val phone = profile?.phoneNumber
                            if (!phone.isNullOrBlank()) {
                                Text(
                                    "${profile.countryCode ?: ""} $phone".trim(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showEditProfileDialog = true },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = NeonCyan)
                        }
                        IconButton(onClick = { showLogoutConfirmDialog = true }, modifier = Modifier.testTag("sign_out_button")) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Log out", tint = CoralCrimson)
                        }
                    }

                    if (profile != null) {
                        Surface(
                            color = NeonCyan.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .clickable {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Unique Wallet Number", profile.effectiveWalletNumber))
                                    onNotify("Wallet Number copied: ${profile.formattedWalletNumber}")
                                }
                                .testTag("profile_wallet_number_copy")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column {
                                    Text(
                                        "UNIQUE WALLET NUMBER (P2P TRANSFER ID)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = profile.formattedWalletNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonCyan
                                    )
                                }
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy unique wallet number", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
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

                    // Quick Profile Metrics Strip
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MineMetricPill("NFTs", "$ownedCount", NeonCyan, Modifier.weight(1f))
                        MineMetricPill("Vaults", "$activeStakesCount", AcidMint, Modifier.weight(1f))
                        MineMetricPill("Reserves", "$activeReservesCount", AmberGold, Modifier.weight(1f))
                        MineMetricPill("Earnings", "$${"%.0f".format(profile?.totalWithdrawableEarningsUsdt ?: 0.0)}", NeonViolet, Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showEditProfileDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan.copy(alpha = 0.16f), contentColor = NeonCyan),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_edit_cta_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showLogoutConfirmDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson.copy(alpha = 0.18f), contentColor = CoralCrimson),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_top_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Log Out", fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_open_history_button")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = AmberGold, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("History", color = AmberGold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenMarketStats,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mine_open_market_button")
                        ) {
                            Text("Market", color = NeonCyan, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenMintNft,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_open_assets_button")
                        ) {
                            Text("Assets", color = AcidMint, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Referral & Affiliate USDT Program
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Refer, Level Bonus & Salary", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    val withdrawFeeLabel = UserProfile.formatFeePercent(masterSettings.withdrawalFeePercent)
                    val referrerRewardLabel = "%.0f".format(masterSettings.referrerInviteBonusUsdt)
                    val joinRewardLabel = "%.0f".format(masterSettings.referralWelcomeBonusUsdt)
                    Text(
                        "Direct Referral: Referrer gets $${referrerRewardLabel} & Joining User gets $${joinRewardLabel} on 100+ USDT deposit. Plus Level Bonus (L1 $30, L2 $100, L3 $200) & Level 4 Monthly Salary ($250/mo). No daily check-in and no other extra bonuses. Withdraw anytime at 100+ USDT ($withdrawFeeLabel fee).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReferralStatTile("Referral", "${"%.2f".format(profile?.referralEarningsUsdt ?: 0.0)} USDT", Modifier.weight(1f))
                        ReferralStatTile("NFT Profit", "${"%.2f".format(profile?.nftSalesEarningsUsdt ?: 0.0)} USDT", Modifier.weight(1f))
                        ReferralStatTile("Earnings", "${"%.2f".format(profile?.totalWithdrawableEarningsUsdt ?: 0.0)} USDT", Modifier.weight(1f))
                    }
                    val referCode = profile?.referralCode ?: "AETHER00"
                    val configuredApkUrl = masterSettings.apkDownloadUrl.trim()
                    val referDownloadLink = remember(configuredApkUrl, referCode) {
                        if (configuredApkUrl.isNotBlank() && !configuredApkUrl.endsWith(".apk", ignoreCase = true)) {
                            val parsed = runCatching { Uri.parse(configuredApkUrl) }.getOrNull()
                            if (parsed != null && !parsed.scheme.isNullOrBlank() && !parsed.host.isNullOrBlank()) {
                                val normalizedBase = if (parsed.path.isNullOrEmpty()) {
                                    parsed.buildUpon().path("/").appendQueryParameter("ref", referCode).build().toString()
                                } else {
                                    parsed.buildUpon().appendQueryParameter("ref", referCode).build().toString()
                                }
                                normalizedBase
                            } else {
                                "$APP_REFER_DOWNLOAD_BASE_URL$referCode"
                            }
                        } else {
                            "$APP_REFER_DOWNLOAD_BASE_URL$referCode"
                        }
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
                                Text(referCode, style = MaterialTheme.typography.titleLarge, color = NeonCyan)
                            }
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Referral Code", referCode))
                                onNotify("Referral code copied")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy referral code", tint = NeonCyan)
                            }
                        }
                    }

                    // Dedicated Shareable Direct APK Download & Referral Link
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .testTag("refer_download_link_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = AcidMint, modifier = Modifier.size(16.dp))
                                Text(
                                    "REFER & EARN $${referrerRewardLabel} (${referrerRewardLabel} USDT) • DIRECT APK LINK",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AcidMint
                                )
                            }
                            Surface(
                                color = AcidMint.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Referrer gets $${referrerRewardLabel} (${referrerRewardLabel} USDT) • Joining User gets $${joinRewardLabel} (${joinRewardLabel} USDT) on 100+ USDT deposit",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AcidMint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Text(
                                text = referDownloadLink,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("AetherNFT APK Download Link", referDownloadLink))
                                        onNotify("Referral link copied (Referrer $${referrerRewardLabel} • Joining $${joinRewardLabel})")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("copy_refer_link_button")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Copy Link", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = {
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Download AetherNFT Android APK directly (No Play Store needed)!\nJoin with my referral link & deposit 100+ USDT: Joining User gets $${joinRewardLabel} (${joinRewardLabel} USDT) & Referrer gets $${referrerRewardLabel} (${referrerRewardLabel} USDT)!\n$referDownloadLink\nInvite Code: $referCode"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share AetherNFT Referral Link"))
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("share_refer_link_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Share APK", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (configuredApkUrl.startsWith("https://", ignoreCase = true) || configuredApkUrl.startsWith("http://", ignoreCase = true)) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(configuredApkUrl)))
                                        }.onFailure {
                                            onNotify("Unable to open APK download link")
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("direct_apk_download_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = AcidMint, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Download Latest AetherNFT APK", color = AcidMint, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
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

        // Level Bonus (L1 $30 / L2 $100 / L3 $200) & Level 4 Monthly Salary ($250/mo)
        if (masterSettings.chainSystemEnabled) {
            item {
                ReferralChainNetworkCard(
                    chainMembers = referralChainMembers,
                    masterSettings = masterSettings
                )
            }
        }

        // Security & USDT Wallet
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
                        Text("Wallet: ${profile?.connectedProvider ?: "AetherVault"} (Switch / Link)", color = TextPrimary)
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

        // Official Marketplace Terms & Support
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AcidMint.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = AcidMint)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Marketplace Rules & Support", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    ProfileInfoRow("Currency Mode", "100% USDT (TRC20 / BEP20 / ERC20)")
                    ProfileInfoRow("Marketplace Fee", "${"%.1f".format(platformConfig.commissionPercent)}%")
                    ProfileInfoRow("24H Reserve Profit", "+${"%.1f".format(masterSettings.reserve24hSellProfitPercent)}% Profit USDT")
                    ProfileInfoRow("Direct Referral", "$15 Referrer / $5 Joining User (100+ USDT Deposit)")
                    ProfileInfoRow("Min Withdrawal", "${"%.0f".format(maxOf(UserProfile.MIN_EARNINGS_WITHDRAW_USDT, masterSettings.minWithdrawalUsdt))} USDT (Earnings Wallet • Repeatable)")
                    ProfileInfoRow("Withdrawal Rule", "1 Pending at a Time • ${UserProfile.formatFeePercent(masterSettings.withdrawalFeePercent)} Fee")
                    ProfileInfoRow("P2P Transfer Rule", "0% Fee → Main Wallet")
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Official Support", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = masterSettings.supportContact,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = NeonCyan
                                )
                            }
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Support Contact", masterSettings.supportContact))
                                onNotify("Support contact copied")
                            }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy support contact", tint = NeonCyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // In-App Auto-Updater & Version Status Card
        item {
            val hasUpdate = masterSettings.latestAppVersionCode > BuildConfig.VERSION_CODE
            val updateUrl = masterSettings.apkDownloadUrl.trim()
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (hasUpdate) AmberGold.copy(alpha = 0.65f) else NeonCyan.copy(alpha = 0.35f),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("profile_auto_updater_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = if (hasUpdate) AmberGold else NeonCyan
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("App Version & Auto-Updater", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Surface(
                            color = (if (hasUpdate) AmberGold else AcidMint).copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (hasUpdate) "v${masterSettings.latestAppVersionName} Ready" else "Up to Date",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasUpdate) AmberGold else AcidMint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    ProfileInfoRow("Installed Version", "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                    ProfileInfoRow("Latest Release", "v${masterSettings.latestAppVersionName} (Build ${masterSettings.latestAppVersionCode})")
                    if (hasUpdate && masterSettings.updateReleaseNotes.isNotBlank()) {
                        Text(
                            text = masterSettings.updateReleaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = {
                            if (hasUpdate) {
                                if (updateUrl.isBlank()) {
                                    onNotify("Download link not configured by Admin yet")
                                } else {
                                    val safeUrl = if (updateUrl.startsWith("http://", true) || updateUrl.startsWith("https://", true)) {
                                        updateUrl
                                    } else {
                                        "https://$updateUrl"
                                    }
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                                    }.onFailure {
                                        onNotify("Unable to open update link")
                                    }
                                }
                            } else {
                                onNotify("AetherNFT v${BuildConfig.VERSION_NAME} is already up to date")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasUpdate) AmberGold else ObsidianElevated,
                            contentColor = if (hasUpdate) ObsidianVoid else NeonCyan
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_check_update_button")
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasUpdate) "Download Update v${masterSettings.latestAppVersionName}" else "Check for Updates",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Dedicated Full-Width Log Out Action
        item {
            Button(
                onClick = { showLogoutConfirmDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCrimson.copy(alpha = 0.16f),
                    contentColor = CoralCrimson
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(1.dp, CoralCrimson.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .testTag("profile_bottom_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Log Out of AetherNFT?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "You can sign back in anytime with 1 click using your phone Gmail.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralCrimson, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_logout_dialog_button")
                ) {
                    Text("Log Out", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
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

    if (showEditProfileDialog && profile != null) {
        var nameInput by remember(profile) { mutableStateOf(profile.displayName) }
        var usernameInput by remember(profile) { mutableStateOf(profile.username.orEmpty()) }
        var countryInput by remember(profile) { mutableStateOf(profile.countryCode ?: "+91") }
        var phoneInput by remember(profile) { mutableStateOf(profile.phoneNumber.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = ObsidianSurface,
            title = { Text("Edit Profile", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_name_input")
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' } },
                        label = { Text("Username") },
                        prefix = { Text("@", color = NeonCyan) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_username_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = countryInput,
                            onValueChange = { countryInput = it.take(10) },
                            label = { Text("Code") },
                            singleLine = true,
                            modifier = Modifier.weight(0.38f)
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() || ch == ' ' || ch == '-' }.take(20) },
                            label = { Text("Phone Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.62f)
                                .testTag("edit_profile_phone_input")
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.trim().isNotBlank()) {
                            onUpdateProfile(
                                nameInput.trim(),
                                usernameInput.trim().ifBlank { null },
                                phoneInput.trim().ifBlank { null },
                                countryInput.trim().ifBlank { null }
                            )
                            showEditProfileDialog = false
                        } else {
                            onNotify("Please enter your name")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("Save Changes", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = TextPrimary)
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
