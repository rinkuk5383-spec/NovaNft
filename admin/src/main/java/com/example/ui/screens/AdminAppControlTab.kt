package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppMasterSettings
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminAppControlTab(
    settings: AppMasterSettings,
    onUpdateSettings: (AppMasterSettings) -> Unit,
    onBulkAdjustAllNftPrices: (Float) -> Unit,
    onResetAllGraphsToAuto: () -> Unit,
    onRequestResetAllSettings: () -> Unit = {}
) {
    var draft by remember(settings) { mutableStateOf(settings) }
    var minWithdrawInput by remember(settings) { mutableStateOf("%.0f".format(settings.minWithdrawalUsdt)) }
    var withdrawFeeInput by remember(settings) { mutableStateOf("%.1f".format(settings.withdrawalFeePercent)) }
    var refWelcomeInput by remember(settings) { mutableStateOf("%.0f".format(settings.referralWelcomeBonusUsdt)) }
    var refInviteInput by remember(settings) { mutableStateOf("%.0f".format(settings.referrerInviteBonusUsdt)) }
    var chainL2Input by remember(settings) { mutableStateOf("%.0f".format(settings.chainLevel2BonusUsdt)) }
    var chainL3Input by remember(settings) { mutableStateOf("%.0f".format(settings.chainLevel3BonusUsdt)) }
    var chainMembersPerLevelInput by remember(settings) { mutableStateOf(settings.chainMembersPerLevel.toString()) }
    var chainLevelBonusInput by remember(settings) { mutableStateOf("%.0f".format(settings.chainLevelCompletionBonusUsdt)) }
    var chainLevel2RewardInput by remember(settings) { mutableStateOf("%.0f".format(settings.chainLevel2RewardUsdt)) }
    var chainLevel3RewardInput by remember(settings) { mutableStateOf("%.0f".format(settings.chainLevel3RewardUsdt)) }
    var chainMonthlySalaryInput by remember(settings) { mutableStateOf("%.0f".format(settings.chainMonthlySalaryUsdt)) }
    var refCommInput by remember(settings) { mutableStateOf("%.1f".format(settings.referralTradeCommissionPercent)) }
    var reserve24hProfitInput by remember(settings) { mutableStateOf("%.1f".format(settings.reserve24hSellProfitPercent)) }
    var stake30dDailyInput by remember(settings) { mutableStateOf("%.1f".format(settings.stake30dDailyYieldPercent)) }
    var latestVersionCodeInput by remember(settings) { mutableStateOf(settings.latestAppVersionCode.toString()) }
    var latestVersionNameInput by remember(settings) { mutableStateOf(settings.latestAppVersionName) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_app_control_tab")
    ) {
        // Header
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Full App Master Control",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Live switches apply immediately across the Customer App",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcidMint
                    )
                }
            }
        }

        // 1. Emergency Maintenance Kill-Switch
        item {
            val isMaint = draft.maintenanceMode
            Surface(
                color = if (isMaint) CoralCrimson.copy(alpha = 0.14f) else ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.5.dp,
                        color = if (isMaint) CoralCrimson else ObsidianBorder,
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = if (isMaint) CoralCrimson else AcidMint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (isMaint) "APP LOCKED (MAINTENANCE ON)" else "App Status: LIVE & OPEN",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMaint) CoralCrimson else AcidMint
                                )
                                Text(
                                    text = "Turn ON to pause the entire Customer App with a custom notice.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = draft.maintenanceMode,
                            onCheckedChange = { checked ->
                                draft = draft.copy(maintenanceMode = checked)
                                onUpdateSettings(draft)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = CoralCrimson,
                                uncheckedTrackColor = ObsidianElevated
                            ),
                            modifier = Modifier.testTag("admin_maintenance_switch")
                        )
                    }

                    OutlinedTextField(
                        value = draft.maintenanceMessage,
                        onValueChange = { draft = draft.copy(maintenanceMessage = it) },
                        label = { Text("Maintenance Screen Notice") },
                        maxLines = 2,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianVoid,
                            unfocusedContainerColor = ObsidianVoid,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2. Live Feature Switches (Module Kill-Switches)
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Customer App Modules (ON / OFF)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Text(
                        text = "Toggle any feature instantly. Disabled features block customer actions with an Admin notice.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    MasterSwitchRow(
                        title = "NFT Trading & Auctions",
                        subtitle = "Allow customers to Buy Now & place Auction bids",
                        checked = draft.tradingEnabled,
                        accent = AcidMint,
                        testTag = "admin_switch_trading"
                    ) {
                        draft = draft.copy(tradingEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "Bulk Buy NFT Mode",
                        subtitle = "Allow multi-edition & multi-NFT bulk sweep purchases",
                        checked = draft.bulkBuyEnabled,
                        accent = AcidMint,
                        testTag = "admin_switch_bulkbuy"
                    ) {
                        draft = draft.copy(bulkBuyEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "Customer NFT Minting",
                        subtitle = "Allow customers to create & publish their own NFTs",
                        checked = draft.mintingEnabled,
                        accent = NeonCyan,
                        testTag = "admin_switch_minting"
                    ) {
                        draft = draft.copy(mintingEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "USDT Deposits",
                        subtitle = "Allow customers to submit USDT deposits",
                        checked = draft.depositsEnabled,
                        accent = AcidMint,
                        testTag = "admin_switch_deposits"
                    ) {
                        draft = draft.copy(depositsEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "USDT Earnings Withdrawals",
                        subtitle = "Allow customers to withdraw Referral & NFT Sales earnings",
                        checked = draft.withdrawalsEnabled,
                        accent = AmberGold,
                        testTag = "admin_switch_withdrawals"
                    ) {
                        draft = draft.copy(withdrawalsEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "NFT Vaults (Earn Tab)",
                        subtitle = "Allow customers to vault owned NFTs",
                        checked = draft.vaultsEnabled,
                        accent = NeonViolet,
                        testTag = "admin_switch_vaults"
                    ) {
                        draft = draft.copy(vaultsEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "NFT Reserve Offers",
                        subtitle = "Allow customers to place reserve offers on NFTs",
                        checked = draft.reservesEnabled,
                        accent = NeonCyan,
                        testTag = "admin_switch_reserves"
                    ) {
                        draft = draft.copy(reservesEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "Referral Program & Bonuses",
                        subtitle = "Allow linking invite codes & referral USDT rewards",
                        checked = draft.referralsEnabled,
                        accent = AcidMint,
                        testTag = "admin_switch_referrals"
                    ) {
                        draft = draft.copy(referralsEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "4-Level Chain & Level 4 Salary",
                        subtitle = "L1(${draft.chainLevelTarget(1)})=$${"%.0f".format(draft.chainLevelCompletionBonusUsdt)} • L2(${draft.chainLevelTarget(2)})=$${"%.0f".format(draft.chainLevel2RewardUsdt)} • L3(${draft.chainLevelTarget(3)})=$${"%.0f".format(draft.chainLevel3RewardUsdt)} • L4(${draft.chainLevelTarget(4)})=$${"%.0f".format(draft.chainMonthlySalaryUsdt)}/mo",
                        checked = draft.chainSystemEnabled,
                        accent = NeonCyan,
                        testTag = "admin_switch_chain_system"
                    ) {
                        draft = draft.copy(chainSystemEnabled = it)
                        onUpdateSettings(draft)
                    }
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

                    MasterSwitchRow(
                        title = "Auto-Credit On-Chain Deposits",
                        subtitle = "Verify customer USDT TxID on blockchain & auto-credit exact amount to wallet",
                        checked = draft.autoCreditVerifiedDeposits,
                        accent = AcidMint,
                        testTag = "admin_switch_auto_credit_deposits"
                    ) {
                        draft = draft.copy(autoCreditVerifiedDeposits = it)
                        onUpdateSettings(draft)
                    }
                }
            }
        }

        // 3. Withdrawal & Referral Financial Limits
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Withdrawal, Referral & 24H Profit Rules", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = minWithdrawInput,
                            onValueChange = { minWithdrawInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Min Withdraw (USDT)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_min_withdraw_input")
                        )
                        OutlinedTextField(
                            value = withdrawFeeInput,
                            onValueChange = { withdrawFeeInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Withdraw Fee (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = refWelcomeInput,
                            onValueChange = { refWelcomeInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Join Bonus (USDT)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = refInviteInput,
                            onValueChange = { refInviteInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Referrer Bonus (USDT)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = chainMembersPerLevelInput,
                            onValueChange = { chainMembersPerLevelInput = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Matrix Base (4x)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_chain_members_per_level_input")
                        )
                        OutlinedTextField(
                            value = chainLevelBonusInput,
                            onValueChange = { chainLevelBonusInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("L1 (4) Bonus ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_chain_level_bonus_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = chainLevel2RewardInput,
                            onValueChange = { chainLevel2RewardInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("L2 (16) Bonus ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_chain_level2_reward_input")
                        )
                        OutlinedTextField(
                            value = chainLevel3RewardInput,
                            onValueChange = { chainLevel3RewardInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("L3 (64) Bonus ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_chain_level3_reward_input")
                        )
                    }
                    OutlinedTextField(
                        value = chainMonthlySalaryInput,
                        onValueChange = { chainMonthlySalaryInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Level 4 Only (256) Monthly Salary ($ / Month)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_chain_monthly_salary_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = chainL2Input,
                            onValueChange = { chainL2Input = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("L2 Chain Bonus ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_chain_l2_input")
                        )
                        OutlinedTextField(
                            value = chainL3Input,
                            onValueChange = { chainL3Input = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("L3 Chain Bonus ($)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_chain_l3_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = refCommInput,
                            onValueChange = { refCommInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Ref Trade Comm (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reserve24hProfitInput,
                            onValueChange = { reserve24hProfitInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("1/Day Reserve Profit (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_reserve_24h_profit_input")
                        )
                    }
                    OutlinedTextField(
                        value = stake30dDailyInput,
                        onValueChange = { stake30dDailyInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("30-Day Stake Daily Yield (% / Day)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_stake_30d_daily_input")
                    )
                    Text(
                        text = "Customers can reserve & sell 1 NFT/day for +${reserve24hProfitInput.ifBlank { "3.0" }}% USDT profit, and earn +${stake30dDailyInput.ifBlank { "5.0" }}% USDT/day on 30-day staking.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcidMint
                    )
                }
            }
        }

        // 4. Global Marketplace Price Pump / Dump Control
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Build, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("All NFTs Market Price Control", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = "Instantly pump or drop ALL live marketplace NFT USDT prices.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onBulkAdjustAllNftPrices(-50f) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-50%", color = CoralCrimson, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onBulkAdjustAllNftPrices(-20f) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-20%", color = CoralCrimson, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onBulkAdjustAllNftPrices(20f) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+20%", color = AcidMint, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onBulkAdjustAllNftPrices(50f) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+50%", color = AcidMint, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onBulkAdjustAllNftPrices(100f) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+100%", color = AcidMint, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onResetAllGraphsToAuto,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset All NFT Graphs to Automatic Mode", color = NeonCyan)
                    }
                }
            }
        }

        // 5. Official Support Contact & Frozen Accounts Summary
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
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = AcidMint, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Direct APK Distribution & Auto-Updater", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    OutlinedTextField(
                        value = draft.apkDownloadUrl,
                        onValueChange = { draft = draft.copy(apkDownloadUrl = it.trim()) },
                        label = { Text("Customer Direct APK Download URL") },
                        placeholder = { Text("https://your-domain.com/LunaNFT-Customer.apk") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_apk_download_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = latestVersionCodeInput,
                            onValueChange = { raw ->
                                val filtered = raw.filter(Char::isDigit).take(5)
                                latestVersionCodeInput = filtered
                                filtered.toIntOrNull()?.takeIf { it >= 1 }?.let { code ->
                                    draft = draft.copy(latestAppVersionCode = code)
                                }
                            },
                            label = { Text("Latest Version Code") },
                            placeholder = { Text("6") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_latest_version_code_input")
                        )
                        OutlinedTextField(
                            value = latestVersionNameInput,
                            onValueChange = { raw ->
                                val cleaned = raw.take(16)
                                latestVersionNameInput = cleaned
                                if (cleaned.isNotBlank()) {
                                    draft = draft.copy(latestAppVersionName = cleaned.trim())
                                }
                            },
                            label = { Text("Version Name") },
                            placeholder = { Text("2.4") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_latest_version_name_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val nextCode = ((latestVersionCodeInput.toIntOrNull() ?: draft.latestAppVersionCode) - 1).coerceAtLeast(1)
                                latestVersionCodeInput = nextCode.toString()
                                draft = draft.copy(latestAppVersionCode = nextCode)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_version_decrement_button")
                        ) {
                            Text("-1 Build", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = {
                                val nextCode = (latestVersionCodeInput.toIntOrNull() ?: draft.latestAppVersionCode) + 1
                                val curName = latestVersionNameInput.trim().ifBlank { draft.latestAppVersionName }
                                val parts = curName.split(".")
                                val nextName = if (parts.size == 2 && parts[0].toIntOrNull() != null && parts[1].toIntOrNull() != null) {
                                    "${parts[0]}.${parts[1].toInt() + 1}"
                                } else {
                                    curName
                                }
                                latestVersionCodeInput = nextCode.toString()
                                latestVersionNameInput = nextName
                                draft = draft.copy(
                                    latestAppVersionCode = nextCode,
                                    latestAppVersionName = nextName
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("admin_version_increment_button")
                        ) {
                            Text("+1 Next Version", color = NeonCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedTextField(
                        value = draft.updateReleaseNotes,
                        onValueChange = { draft = draft.copy(updateReleaseNotes = it) },
                        label = { Text("Update Release Notes (What's New)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_update_notes_input")
                    )
                    MasterSwitchRow(
                        title = "Force Update Required",
                        subtitle = "Prompt customers to update immediately when version code increases",
                        checked = draft.forceUpdateRequired,
                        accent = AmberGold,
                        testTag = "admin_switch_force_update"
                    ) {
                        draft = draft.copy(forceUpdateRequired = it)
                    }
                    val targetCode = (latestVersionCodeInput.toIntOrNull() ?: draft.latestAppVersionCode).coerceAtLeast(1)
                    val targetName = latestVersionNameInput.trim().ifBlank { draft.latestAppVersionName }
                    Text(
                        text = "Enter any Version Code & Version Name above, then tap the button below to publish that exact update alert live to all Customer phones.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Button(
                        onClick = {
                            val next = draft.copy(
                                apkDownloadUrl = draft.apkDownloadUrl.trim()
                                    .ifBlank { AppMasterSettings().apkDownloadUrl },
                                latestAppVersionCode = targetCode,
                                latestAppVersionName = targetName,
                                updateReleaseNotes = draft.updateReleaseNotes.trim()
                                    .ifBlank { "New LunaNFT v$targetName update is ready with latest improvements." }
                            )
                            draft = next
                            latestVersionCodeInput = targetCode.toString()
                            latestVersionNameInput = targetName
                            onUpdateSettings(next)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_quick_publish_v22_button")
                    ) {
                        Text(
                            "Publish v$targetName Update Alert (Build $targetCode) Live",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = draft.supportContact,
                        onValueChange = { draft = draft.copy(supportContact = it) },
                        label = { Text("Official Support Contact (Telegram / WhatsApp / Email)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = CoralCrimson, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Frozen Customer Accounts: ${draft.frozenUserIds.size} (manage per customer in Customers tab)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Save Master Rules Button
        item {
            Button(
                onClick = {
                    val updated = draft.copy(
                        minWithdrawalUsdt = (minWithdrawInput.toDoubleOrNull() ?: draft.minWithdrawalUsdt)
                            .coerceAtLeast(com.example.data.model.UserProfile.MIN_EARNINGS_WITHDRAW_USDT),
                        withdrawalFeePercent = (withdrawFeeInput.toDoubleOrNull() ?: draft.withdrawalFeePercent).coerceIn(0.0, 50.0),
                        referralWelcomeBonusUsdt = refWelcomeInput.toDoubleOrNull() ?: draft.referralWelcomeBonusUsdt,
                        referrerInviteBonusUsdt = refInviteInput.toDoubleOrNull() ?: draft.referrerInviteBonusUsdt,
                        chainLevel2BonusUsdt = chainL2Input.toDoubleOrNull() ?: draft.chainLevel2BonusUsdt,
                        chainLevel3BonusUsdt = chainL3Input.toDoubleOrNull() ?: draft.chainLevel3BonusUsdt,
                        chainMembersPerLevel = (chainMembersPerLevelInput.toIntOrNull() ?: draft.chainMembersPerLevel).coerceIn(2, 10),
                        chainLevelCompletionBonusUsdt = chainLevelBonusInput.toDoubleOrNull() ?: draft.chainLevelCompletionBonusUsdt,
                        chainLevel2RewardUsdt = chainLevel2RewardInput.toDoubleOrNull() ?: draft.chainLevel2RewardUsdt,
                        chainLevel3RewardUsdt = chainLevel3RewardInput.toDoubleOrNull() ?: draft.chainLevel3RewardUsdt,
                        chainMonthlySalaryUsdt = chainMonthlySalaryInput.toDoubleOrNull() ?: draft.chainMonthlySalaryUsdt,
                        referralTradeCommissionPercent = refCommInput.toDoubleOrNull() ?: draft.referralTradeCommissionPercent,
                        reserve24hSellProfitPercent = reserve24hProfitInput.toDoubleOrNull() ?: draft.reserve24hSellProfitPercent,
                        stake30dDailyYieldPercent = stake30dDailyInput.toDoubleOrNull() ?: draft.stake30dDailyYieldPercent,
                        apkDownloadUrl = draft.apkDownloadUrl.trim(),
                        latestAppVersionCode = (latestVersionCodeInput.toIntOrNull() ?: draft.latestAppVersionCode).coerceAtLeast(1),
                        latestAppVersionName = latestVersionNameInput.trim().ifBlank { draft.latestAppVersionName }
                    )
                    draft = updated
                    onUpdateSettings(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_master_controls_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save All Master App Controls", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Safe Factory Reset for Admin Settings
        item {
            Surface(
                color = AmberGold.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, AmberGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = AmberGold, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "Reset Admin Panel Settings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AmberGold
                            )
                            Text(
                                "If any setting goes wrong, restore default switches, fees, limits & Auto graphs without affecting customer data.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onRequestResetAllSettings,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_reset_all_settings_button")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset All Settings to Default", color = AmberGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MasterSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = accent,
                uncheckedTrackColor = ObsidianElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
