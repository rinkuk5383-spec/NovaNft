package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NftItem
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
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
fun AdminDashboardScreen(
    platformConfig: PlatformConfig,
    usersState: UiState<List<UserProfile>>,
    nftsState: UiState<List<NftItem>>,
    transactionsState: UiState<List<WalletTransaction>>,
    announcementsState: UiState<List<PlatformAnnouncement>>,
    onBack: () -> Unit,
    onUpdateConfig: (commission: Double, referralBonus: Long, checkInBonus: Long, bannerTitle: String) -> Unit,
    onModerateNft: (nftId: String, verified: Boolean, featured: Boolean, listed: Boolean, visibility: String) -> Unit,
    onDeleteNft: (nftId: String) -> Unit,
    onAdjustUserPoints: (userId: String, newPoints: Long) -> Unit,
    onPublishAnnouncement: (title: String, message: String) -> Unit,
    onToggleAnnouncement: (announcementId: String, published: Boolean) -> Unit,
    onDeleteAnnouncement: (announcementId: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview & Rules", "Users", "NFTs", "Transactions")

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val remoteNfts = (nftsState as? UiState.Success)?.data ?: emptyList()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()

    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var deletingNft by remember { mutableStateOf<NftItem?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Admin Control Center", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text("Live Firestore Governance", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                }
            }
            Surface(
                color = NeonViolet.copy(alpha = 0.22f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, NeonViolet.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADMIN", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                }
            }
        }

        // Scrollable Tab Row
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianSurface,
            contentColor = NeonCyan,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { index, title ->
                val badgeCount = when (index) {
                    1 -> if (users.isNotEmpty()) " (${users.size})" else ""
                    2 -> if (remoteNfts.isNotEmpty()) " (${remoteNfts.size})" else ""
                    3 -> if (transactions.isNotEmpty()) " (${transactions.size})" else ""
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
                        usersCount = users.size,
                        nftsCount = remoteNfts.size,
                        txCount = transactions.size,
                        announcements = announcements,
                        onUpdateConfig = onUpdateConfig,
                        onPublishAnnouncement = onPublishAnnouncement,
                        onToggleAnnouncement = onToggleAnnouncement,
                        onDeleteAnnouncement = onDeleteAnnouncement
                    )
                    1 -> AdminUsersTab(
                        usersState = usersState,
                        onQuickGrantPoints = { user, delta ->
                            onAdjustUserPoints(user.userId, (user.novaPoints + delta).coerceAtLeast(0L))
                        },
                        onEditUserPoints = { editingUser = it }
                    )
                    2 -> AdminNftsTab(
                        nftsState = nftsState,
                        onModerateNft = onModerateNft,
                        onRequestDeleteNft = { deletingNft = it }
                    )
                    3 -> AdminTransactionsTab(
                        transactionsState = transactionsState
                    )
                }
            }
        }
    }

    editingUser?.let { targetUser ->
        var pointsInput by remember(targetUser) { mutableStateOf(targetUser.novaPoints.toString()) }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            containerColor = ObsidianSurface,
            title = { Text("Adjust NOVA Points", color = TextPrimary) },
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
                        label = { Text("New NOVA Points Balance") },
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
                    "Permanently delete \"${nft.title}\" from Firestore? This cannot be undone.",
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
    usersCount: Int,
    nftsCount: Int,
    txCount: Int,
    announcements: List<PlatformAnnouncement>,
    onUpdateConfig: (commission: Double, referralBonus: Long, checkInBonus: Long, bannerTitle: String) -> Unit,
    onPublishAnnouncement: (title: String, message: String) -> Unit,
    onToggleAnnouncement: (announcementId: String, published: Boolean) -> Unit,
    onDeleteAnnouncement: (announcementId: String) -> Unit
) {
    var commissionText by remember(platformConfig) { mutableStateOf(platformConfig.commissionPercent.toString()) }
    var referralBonusText by remember(platformConfig) { mutableStateOf(platformConfig.referralBonusPoints.toString()) }
    var checkInText by remember(platformConfig) { mutableStateOf(platformConfig.dailyCheckInPoints.toString()) }
    var bannerText by remember(platformConfig) { mutableStateOf(platformConfig.featuredBannerTitle) }

    var announceTitle by remember { mutableStateOf("") }
    var announceMessage by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(
                        icon = Icons.Rounded.Group,
                        label = "Registered Users",
                        value = usersCount.toString(),
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Rounded.Collections,
                        label = "Minted NFTs",
                        value = nftsCount.toString(),
                        accent = NeonViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AdminKpiCard(
                        icon = Icons.Rounded.ReceiptLong,
                        label = "Live Txns",
                        value = txCount.toString(),
                        accent = AcidMint,
                        modifier = Modifier.weight(1f)
                    )
                    AdminKpiCard(
                        icon = Icons.Rounded.Settings,
                        label = "Platform Fee",
                        value = "${"%.1f".format(platformConfig.commissionPercent)}%",
                        accent = AmberGold,
                        modifier = Modifier.weight(1f)
                    )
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
                            label = { Text("Referral NOVA") },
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
    onQuickGrantPoints: (UserProfile, Long) -> Unit,
    onEditUserPoints: (UserProfile) -> Unit
) {
    var search by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AdminSearchBar(
            value = search,
            onValueChange = { search = it },
            placeholder = "Search user by name, email, phone, or wallet"
        )

        when (usersState) {
            is UiState.Loading -> AdminLoadingBox()
            is UiState.Error -> AdminErrorBanner(usersState.message)
            is UiState.Success -> {
                val q = search.trim().lowercase()
                val filtered = remember(usersState.data, q) {
                    if (q.isBlank()) usersState.data
                    else usersState.data.filter { u ->
                        u.displayName.lowercase().contains(q) ||
                            (u.username?.lowercase()?.contains(q) == true) ||
                            (u.email?.lowercase()?.contains(q) == true) ||
                            (u.phoneNumber?.contains(q) == true) ||
                            u.walletAddress.lowercase().contains(q)
                    }
                }

                if (filtered.isEmpty()) {
                    AdminEmptyCard("No registered users match your filter.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.userId.ifBlank { it.id } }) { user ->
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(NeonCyan.copy(alpha = 0.18f))
                                        ) {
                                            Text(
                                                text = (user.displayName.firstOrNull() ?: 'U').uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = NeonCyan
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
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
                                                    color = NeonCyan
                                                )
                                            }
                                        }
                                        Surface(
                                            color = AmberGold.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = "${user.novaPoints} NOVA",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = AmberGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            "Wallet: ${user.walletAddress.take(10)}... • ${user.connectedProvider}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            "${"%.2f".format(user.ethBalance)} ETH • Streak ${user.checkInStreak}d",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AcidMint
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { onQuickGrantPoints(user, 100L) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("+100 NOVA", color = AcidMint, style = MaterialTheme.typography.labelMedium)
                                        }
                                        OutlinedButton(
                                            onClick = { onQuickGrantPoints(user, 500L) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("+500 NOVA", color = NeonCyan, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Button(
                                            onClick = { onEditUserPoints(user) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated, contentColor = TextPrimary),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Set", style = MaterialTheme.typography.labelMedium)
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
                    AdminEmptyCard("No minted NFTs found in Firestore yet. Mint an NFT in the Mint tab to moderate it here.")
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
    transactionsState: UiState<List<WalletTransaction>>
) {
    var txTypeFilter by remember { mutableStateOf("All") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All", "MINT", "PURCHASE", "BID", "SEND", "REWARD")) { type ->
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
                            val accent = when (tx.txType) {
                                "PURCHASE", "MINT" -> NeonCyan
                                "BID" -> AmberGold
                                "REWARD" -> AcidMint
                                else -> NeonViolet
                            }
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
                                            "User: ${tx.userId.take(8)}... • ${tx.chain} • Gas ${tx.gasFee}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            "Hash: ${tx.txHash.take(16)}...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${"%.3f".format(tx.amount)} ${tx.currency}",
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ObsidianCard,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(value, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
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
