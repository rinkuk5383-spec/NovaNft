package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.NftItem
import com.example.data.model.RegistrationDraft
import com.example.data.model.UiState
import com.example.data.remote.NovaRepository
import com.example.data.remote.signOut
import com.example.ui.components.TransactionPinDialog
import com.example.ui.components.Web3WalletConnectSheet
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateMintScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.MarketStatsScreen
import com.example.ui.screens.NftDetailScreen
import com.example.ui.screens.ProfileRewardsScreen
import com.example.ui.screens.WalletPortfolioScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.NovaNftTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.NovaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_EXPLORE = "explore"
const val ROUTE_MARKET = "market"
const val ROUTE_CREATE = "create"
const val ROUTE_WALLET = "wallet"
const val ROUTE_REWARDS = "rewards"

private data class NovaTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val novaTabs = listOf(
    NovaTab(ROUTE_EXPLORE, R.string.nav_explore, Icons.Rounded.Explore, Icons.Outlined.Explore),
    NovaTab(ROUTE_MARKET, R.string.nav_market, Icons.Rounded.ShowChart, Icons.Outlined.ShowChart),
    NovaTab(ROUTE_CREATE, R.string.nav_create, Icons.Rounded.AddCircle, Icons.Outlined.AddCircleOutline),
    NovaTab(ROUTE_WALLET, R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NovaTab(ROUTE_REWARDS, R.string.nav_rewards, Icons.Rounded.CardGiftcard, Icons.Outlined.CardGiftcard)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NovaNftTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingRegistration by remember { mutableStateOf<RegistrationDraft?>(null) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onSubmitRegistration = { draft -> pendingRegistration = draft },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            NovaAuthenticatedShell(
                currentUserId = uid,
                currentUser = user,
                initialRegistrationDraft = pendingRegistration
            )
        }
    }
}

@Composable
private fun NovaAuthenticatedShell(
    currentUserId: String,
    currentUser: FirebaseUser,
    initialRegistrationDraft: RegistrationDraft?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: NovaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NovaViewModel(
                    repository = NovaRepository(db = db),
                    currentUserId = currentUserId,
                    currentUser = currentUser,
                    initialRegistrationDraft = initialRegistrationDraft
                )
            }
        }
    )

    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val filteredNftsState by viewModel.filteredNftsState.collectAsStateWithLifecycle()
    val publicNftsState by viewModel.publicNftsState.collectAsStateWithLifecycle()
    val ownedNftsState by viewModel.ownedNftsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val alertsState by viewModel.priceAlertsState.collectAsStateWithLifecycle()
    val redemptionsState by viewModel.redemptionsState.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
    val adminNftsState by viewModel.adminNftsState.collectAsStateWithLifecycle()
    val adminTransactionsState by viewModel.adminTransactionsState.collectAsStateWithLifecycle()
    val adminAnnouncementsState by viewModel.adminAnnouncementsState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val allNfts = (publicNftsState as? UiState.Success)?.data ?: emptyList()
    val ownedCount = (ownedNftsState as? UiState.Success)?.data?.size ?: 0
    val txCount = (transactionsState as? UiState.Success)?.data?.size ?: 0

    var selectedNftId by remember { mutableStateOf<String?>(null) }
    var fallbackSelectedNft by remember { mutableStateOf<NftItem?>(null) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showWalletConnectSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_EXPLORE

    val activeNft = selectedNftId?.let { id ->
        allNfts.firstOrNull { it.id == id }
            ?: (ownedNftsState as? UiState.Success)?.data?.firstOrNull { it.id == id }
            ?: fallbackSelectedNft
    }

    if (activeNft != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            NftDetailScreen(
                nft = activeNft,
                profile = profile,
                isBusy = isBusy,
                onBack = {
                    selectedNftId = null
                    fallbackSelectedNft = null
                },
                onBuyNow = { nft ->
                    if (profile != null) {
                        viewModel.buyNft(profile, nft) {
                            selectedNftId = null
                            fallbackSelectedNft = null
                        }
                    }
                },
                onPlaceBid = { nft, bid ->
                    if (profile != null) {
                        viewModel.placeBid(profile, nft, bid)
                    }
                },
                onSetPin = { pin ->
                    viewModel.unlockApp()
                    viewModel.updateSecuritySettings(profile?.biometricEnabled == true, pin)
                }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp)
            )
        }
    } else if (showAdminDashboard && viewModel.isAdminUser) {
        Box(modifier = Modifier.fillMaxSize()) {
            AdminDashboardScreen(
                platformConfig = platformConfig,
                usersState = adminUsersState,
                nftsState = adminNftsState,
                transactionsState = adminTransactionsState,
                announcementsState = adminAnnouncementsState,
                onBack = { showAdminDashboard = false },
                onUpdateConfig = viewModel::adminUpdatePlatformConfig,
                onModerateNft = viewModel::adminModerateNft,
                onDeleteNft = viewModel::adminDeleteNft,
                onAdjustUserPoints = viewModel::adminAdjustUserPoints,
                onPublishAnnouncement = viewModel::adminPublishAnnouncement,
                onToggleAnnouncement = viewModel::adminToggleAnnouncement,
                onDeleteAnnouncement = viewModel::adminDeleteAnnouncement
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    } else {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = ObsidianVoid,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            novaTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(ROUTE_EXPLORE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = ObsidianElevated,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = ObsidianSurface) {
                            novaTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(ROUTE_EXPLORE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NeonCyan,
                                        selectedTextColor = NeonCyan,
                                        indicatorColor = ObsidianElevated,
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .statusBarsPadding()
                            .widthIn(max = 900.dp)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_EXPLORE
                        ) {
                            composable(ROUTE_EXPLORE) {
                                ExploreScreen(
                                    profile = profile,
                                    nftsState = filteredNftsState,
                                    filterState = filterState,
                                    platformConfig = platformConfig,
                                    announcements = announcements,
                                    isAdminUser = viewModel.isAdminUser,
                                    onSearchChange = viewModel::updateSearch,
                                    onCategoryChange = viewModel::updateCategory,
                                    onApplyFilters = viewModel::updateFilters,
                                    onResetFilters = viewModel::resetFilters,
                                    onOpenWalletConnect = { showWalletConnectSheet = true },
                                    onOpenAdminPanel = { showAdminDashboard = true },
                                    onOpenNftDetail = { nft ->
                                        fallbackSelectedNft = nft
                                        selectedNftId = nft.id
                                    }
                                )
                            }
                            composable(ROUTE_MARKET) {
                                MarketStatsScreen(
                                    alertsState = alertsState,
                                    onAddAlert = viewModel::addPriceAlert,
                                    onToggleAlert = viewModel::togglePriceAlert,
                                    onDeleteAlert = viewModel::deletePriceAlert
                                )
                            }
                            composable(ROUTE_CREATE) {
                                CreateMintScreen(
                                    profile = profile,
                                    isBusy = isBusy,
                                    onMintClick = { title, desc, col, cat, rar, mediaType, resKey, uri, chain, listing, price, royalty, traits ->
                                        if (profile != null) {
                                            viewModel.mintNft(
                                                profile = profile,
                                                title = title,
                                                description = desc,
                                                collectionName = col,
                                                category = cat,
                                                rarity = rar,
                                                mediaType = mediaType,
                                                mediaResKey = resKey,
                                                localMediaUri = uri,
                                                blockchain = chain,
                                                listingType = listing,
                                                priceCrypto = price,
                                                royaltyPercent = royalty,
                                                traits = traits
                                            ) {
                                                navController.navigate(ROUTE_EXPLORE) {
                                                    popUpTo(ROUTE_EXPLORE) { saveState = true }
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_WALLET) {
                                WalletPortfolioScreen(
                                    profile = profile,
                                    ownedNftsState = ownedNftsState,
                                    transactionsState = transactionsState,
                                    onOpenWalletConnect = { showWalletConnectSheet = true },
                                    onOpenNftDetail = { nft ->
                                        fallbackSelectedNft = nft
                                        selectedNftId = nft.id
                                    },
                                    onToggleListing = viewModel::toggleListing,
                                    onSendCrypto = { recipient, symbol, amount, chain ->
                                        if (profile != null) {
                                            viewModel.sendCrypto(profile, recipient, symbol, amount, chain)
                                        }
                                    },
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                            composable(ROUTE_REWARDS) {
                                ProfileRewardsScreen(
                                    profile = profile,
                                    platformConfig = platformConfig,
                                    redemptionsState = redemptionsState,
                                    ownedCount = ownedCount,
                                    txCount = txCount,
                                    isAdminUser = viewModel.isAdminUser,
                                    onOpenWalletConnect = { showWalletConnectSheet = true },
                                    onClaimDailyCheckIn = viewModel::claimDailyCheckIn,
                                    onApplyReferralCode = viewModel::applyReferralCode,
                                    onRedeemReward = viewModel::redeemReward,
                                    onUpdateSecurity = { bio, pin ->
                                        viewModel.unlockApp()
                                        viewModel.updateSecuritySettings(bio, pin)
                                    },
                                    onOpenAdminPanel = { showAdminDashboard = true },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    },
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWalletConnectSheet && profile != null) {
        Web3WalletConnectSheet(
            currentProvider = profile.connectedProvider,
            currentAddress = profile.walletAddress,
            onDismiss = { showWalletConnectSheet = false },
            onConnectProvider = viewModel::connectWeb3Wallet
        )
    }

    // Optional Vault Lock on launch when user has configured a PIN or biometric lock
    if (profile != null && !isAppUnlocked && (!profile.pinHash.isNullOrBlank() || profile.biometricEnabled)) {
        TransactionPinDialog(
            title = "Unlock NovaVault",
            subtitle = "Enter your 6-digit PIN or verify biometrics",
            expectedPinHash = profile.pinHash,
            biometricEnabled = profile.biometricEnabled,
            onDismiss = {},
            onPinVerifiedOrSet = { viewModel.unlockApp() }
        )
    }
}
