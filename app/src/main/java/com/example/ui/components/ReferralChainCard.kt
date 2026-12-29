package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppMasterSettings
import com.example.data.model.ReferralChainMember
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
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
fun ReferralChainNetworkCard(
    chainMembers: List<ReferralChainMember>,
    masterSettings: AppMasterSettings,
    modifier: Modifier = Modifier
) {
    var selectedLevel by remember { mutableIntStateOf(0) } // 0 = All, 1..4 = L1..L4

    val l1Target = masterSettings.chainLevelTarget(1)
    val l2Target = masterSettings.chainLevelTarget(2)
    val l3Target = masterSettings.chainLevelTarget(3)
    val l4Target = masterSettings.chainLevelTarget(4)
    val totalLevels = 4

    val level1 = remember(chainMembers) { chainMembers.filter { it.level == 1 } }
    val level2 = remember(chainMembers) { chainMembers.filter { it.level == 2 } }
    val level3 = remember(chainMembers) { chainMembers.filter { it.level == 3 } }
    val level4 = remember(chainMembers) { chainMembers.filter { it.level == 4 } }
    val activeCount = remember(chainMembers) { chainMembers.count { it.activeDepositor } }
    val totalTeamDeposit = remember(chainMembers) { chainMembers.sumOf { it.totalDepositedUsd } }
    val completedLevels = masterSettings.completedChainLevels(activeCount)
    val monthlySalaryUnlocked = completedLevels >= 4

    val filteredMembers = remember(chainMembers, selectedLevel) {
        when (selectedLevel) {
            1 -> level1
            2 -> level2
            3 -> level3
            4 -> level4
            else -> chainMembers
        }.sortedWith(compareBy<ReferralChainMember> { it.level }.thenByDescending { it.joinedAtMillis })
    }

    val l1BonusText = "%.0f".format(masterSettings.chainLevelCompletionBonusUsdt)
    val l2BonusText = "%.0f".format(masterSettings.chainLevel2RewardUsdt)
    val l3BonusText = "%.0f".format(masterSettings.chainLevel3RewardUsdt)
    val salaryText = "%.0f".format(masterSettings.chainMonthlySalaryUsdt)

    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, NeonViolet.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .testTag("referral_chain_network_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(NeonViolet.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountTree,
                            contentDescription = "4-Level Chain System",
                            tint = NeonViolet,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "4-Level Chain & Salary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (masterSettings.chainSystemEnabled) {
                                "$completedLevels/$totalLevels Levels Done • $activeCount/$l4Target Active"
                            } else {
                                "Chain rewards paused by Admin"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (masterSettings.chainSystemEnabled) AcidMint else AmberGold
                        )
                    }
                }
                Surface(
                    color = NeonCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "$${"%,.0f".format(totalTeamDeposit)} Vol",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Level 4 Exclusive Monthly Salary Banner ($250/Month ONLY at Level 4 = 256 Members)
            val salaryAccent = if (monthlySalaryUnlocked) AcidMint else AmberGold
            Surface(
                color = salaryAccent.copy(alpha = 0.10f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, salaryAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .testTag("chain_monthly_salary_banner")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (monthlySalaryUnlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                contentDescription = "Level 4 Monthly Salary Status",
                                tint = salaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Level 4 Only: $$salaryText USDT / Month Salary",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = salaryAccent
                                )
                                Text(
                                    text = if (monthlySalaryUnlocked) {
                                        "Level 4 ($l4Target Members) Complete! Monthly salary is ACTIVE."
                                    } else {
                                        val remaining = (l4Target - activeCount).coerceAtLeast(0)
                                        "Monthly salary is exclusively for Level 4 ($l4Target active) • $remaining more needed"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Surface(
                            color = salaryAccent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (monthlySalaryUnlocked) "ACTIVE" else "$completedLevels/$totalLevels",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = salaryAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (activeCount.toFloat() / l4Target.toFloat()).coerceIn(0f, 1f) },
                        color = salaryAccent,
                        trackColor = ObsidianElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            // 4-Level Geometric Matrix Ladder: L1=4 ($30), L2=16 ($100), L3=64 ($200), L4=256 ($250/Mo Salary)
            val levelRows = listOf(
                Triple(1, l1Target, "+$$l1BonusText Bonus"),
                Triple(2, l2Target, "+$$l2BonusText Bonus"),
                Triple(3, l3Target, "+$$l3BonusText Bonus"),
                Triple(4, l4Target, "$$salaryText / Month")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                levelRows.forEach { (lvl, target, rewardLabel) ->
                    val prevTarget = if (lvl == 1) 0 else masterSettings.chainLevelTarget(lvl - 1)
                    val filled = activeCount.coerceAtMost(target)
                    val isCompleted = activeCount >= target
                    val isCurrent = !isCompleted && (lvl == 1 || activeCount >= prevTarget)
                    ChainLevelMilestoneRow(
                        levelNumber = lvl,
                        filledCount = filled,
                        requiredCount = target,
                        rewardLabel = rewardLabel,
                        isCompleted = isCompleted,
                        isCurrent = isCurrent
                    )
                }
            }

            Text(
                text = "Matrix: L1 ($l1Target) = +$$l1BonusText • L2 ($l2Target) = +$$l2BonusText • L3 ($l3Target) = +$$l3BonusText • L4 ($l4Target) = $$salaryText/Month Salary (Monthly salary is for Level 4 only).",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            // Interactive Level Filter Chips (M3 FilterChip with horizontal scroll for compact screens)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                val filterItems = listOf(
                    0 to "All (${chainMembers.size})",
                    1 to "L1 (${level1.size})",
                    2 to "L2 (${level2.size})",
                    3 to "L3 (${level3.size})",
                    4 to "L4 (${level4.size})"
                )
                filterItems.forEach { (lvl, label) ->
                    val active = selectedLevel == lvl
                    FilterChip(
                        selected = active,
                        onClick = { selectedLevel = lvl },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonViolet,
                            selectedLabelColor = ObsidianVoid,
                            containerColor = ObsidianElevated,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("chain_filter_level_$lvl")
                    )
                }
            }

            HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))

            if (filteredMembers.isEmpty()) {
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = if (selectedLevel == 0) {
                                "No chain members yet"
                            } else {
                                "No Level $selectedLevel members yet"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Share your referral code above. L1 ($l1Target) = +$$l1BonusText • L2 ($l2Target) = +$$l2BonusText • L3 ($l3Target) = +$$l3BonusText • L4 ($l4Target) = $$salaryText/mo Salary (Level 4 only).",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    filteredMembers.take(25).forEach { member ->
                        ChainMemberRow(member = member)
                    }
                    if (filteredMembers.size > 25) {
                        Text(
                            text = "+${filteredMembers.size - 25} more members in your chain",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChainLevelMilestoneRow(
    levelNumber: Int,
    filledCount: Int,
    requiredCount: Int,
    rewardLabel: String,
    isCompleted: Boolean,
    isCurrent: Boolean
) {
    val accent = when {
        isCompleted -> AcidMint
        isCurrent -> NeonCyan
        else -> TextMuted
    }
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = if (isCompleted || isCurrent) 0.45f else 0.2f), RoundedCornerShape(14.dp))
            .testTag("chain_milestone_level_$levelNumber")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                    ) {
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Level $levelNumber Completed",
                                tint = AcidMint,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = "L$levelNumber",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = accent
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Level $levelNumber",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "$filledCount / $requiredCount Members",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCompleted) AcidMint else TextSecondary
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = rewardLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = when {
                            isCompleted -> "DONE"
                            isCurrent -> "ACTIVE"
                            else -> "LOCKED"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
            // Segmented slots bar (shows 4 distinct slots visually when requiredCount <= 8)
            if (requiredCount <= 8) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (slot in 1..requiredCount) {
                        val filled = slot <= filledCount
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (filled) accent else ObsidianBorder.copy(alpha = 0.6f))
                        )
                    }
                }
            } else {
                LinearProgressIndicator(
                    progress = { (filledCount.toFloat() / requiredCount.toFloat()).coerceIn(0f, 1f) },
                    color = accent,
                    trackColor = ObsidianBorder.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
private fun ChainMemberRow(member: ReferralChainMember) {
    val levelAccent = when (member.level) {
        1 -> AcidMint
        2 -> NeonCyan
        3 -> NeonViolet
        else -> AmberGold
    }
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(levelAccent.copy(alpha = 0.16f))
            ) {
                Text(
                    text = "L${member.level}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = levelAccent
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Text(
                        text = member.displayName.ifBlank { "Luna Collector" },
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Code: ${member.referralCode.ifBlank { "—" }}${if (member.level > 1 && member.level1UplineCode.isNotBlank()) " • via ${member.level1UplineCode}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    color = (if (member.activeDepositor) AcidMint else AmberGold).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        if (member.activeDepositor) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AcidMint, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            text = if (member.activeDepositor) "Active" else "Joined",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (member.activeDepositor) AcidMint else AmberGold
                        )
                    }
                }
                if (member.totalDepositedUsd > 0.0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "$${"%,.0f".format(member.totalDepositedUsd)} USDT",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            }
        }
    }
}
