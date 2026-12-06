package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ActiveStake
import com.example.data.model.NftReservation
import com.example.data.model.UserProfile
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
internal fun AdminReservesStakesTab(
    reservations: List<NftReservation>,
    stakes: List<ActiveStake>,
    users: List<UserProfile>,
    onCancelCustomerReservation: (userId: String, reservationId: String) -> Unit,
    onReleaseCustomerStake: (userId: String, stakeId: String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
    val userMap = remember(users) { users.associateBy { it.userId } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                "Reserves (${reservations.size})" to 0,
                "Stakes (${stakes.size})" to 1
            ).forEach { (label, idx) ->
                val selected = mode == idx
                Surface(
                    color = if (selected) ObsidianElevated else ObsidianCard,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .border(1.dp, if (selected) NeonCyan else ObsidianBorder, RoundedCornerShape(22.dp))
                        .clickable { mode = idx }
                        .testTag("admin_rs_subtab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) NeonCyan else TextSecondary
                        )
                    }
                }
            }
        }

        if (mode == 0) {
            if (reservations.isEmpty()) {
                AdminEmptyBanner("No customer NFT reservations recorded yet.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(reservations, key = { it.id }) { res ->
                        val customer = userMap[res.userId]
                        val statusColor = when (res.status) {
                            "RESERVED" -> AmberGold
                            "COMPLETED" -> AcidMint
                            else -> CoralCrimson
                        }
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
                                        Text(res.nftTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "Customer: ${customer?.displayName ?: res.userId.take(10)} • USDT",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            "Offer: ${"%.2f".format(res.reservedPrice)} ${res.currency} ($${"%,.0f".format(res.priceUsd)})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonCyan
                                        )
                                    }
                                    Surface(
                                        color = statusColor.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = res.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (res.status == "RESERVED") {
                                    OutlinedButton(
                                        onClick = { onCancelCustomerReservation(res.userId, res.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cancel Reservation", color = CoralCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (stakes.isEmpty()) {
                AdminEmptyBanner("No customer NFT vaults recorded yet.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(stakes, key = { it.id }) { stake ->
                        val customer = userMap[stake.userId]
                        val active = stake.status == "ACTIVE"
                        Surface(
                            color = ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (active) AcidMint.copy(alpha = 0.5f) else ObsidianBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val cleanPoolName = stake.poolName
                                            .replace("LUNA", "NFT", ignoreCase = true)
                                            .replace("Solana", "VIP", ignoreCase = true)
                                            .replace("Polygon", "USDT", ignoreCase = true)
                                        val cleanAsset = stake.assetLabel
                                            .replace("LUNA", "NFT", ignoreCase = true)
                                        Text(cleanPoolName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "Customer: ${customer?.displayName ?: stake.userId.take(10)} • $cleanAsset",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            "USDT Verified • ${stake.durationDays}D NFT Vault",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold
                                        )
                                    }
                                    Surface(
                                        color = if (active) AcidMint.copy(alpha = 0.16f) else ObsidianElevated,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = stake.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) AcidMint else TextMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (active) {
                                    OutlinedButton(
                                        onClick = { onReleaseCustomerStake(stake.userId, stake.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Release / Unstake for Customer", color = NeonCyan)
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
private fun AdminEmptyBanner(message: String) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(18.dp)
        )
    }
}
