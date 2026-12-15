package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.TextPrimary
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.ui.components.InAppUpdateDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import androidx.compose.material.icons.rounded.Lock
import com.example.data.local.AppSecurityShield
import com.example.data.local.DeviceFingerprintUtil
import com.example.data.local.LocalNovaStore
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.local.SecurityTamperBlockedScreen
import com.example.data.model.NftItem
import com.example.data.model.RegistrationDraft
import com.example.data.model.UiState
import com.example.data.remote.NovaRepository
import com.example.data.remote.signOut
import com.example.ui.components.TransactionPinDialog
import com.example.ui.components.Web3WalletConnectSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateMintScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.MarketStatsScreen
import com.example.ui.screens.NftDetailScreen
import com.example.ui.screens.ProfileRewardsScreen
import com.example.ui.screens.WalletPortfolioScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NovaNftTheme
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.NovaViewModel
import com.example.data.remote.safeFirebaseAuth
import com.google.firebase.auth.FirebaseAuth
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WorkspacePremium
import com.example.ui.screens.ReserveScreen
import com.example.ui.screens.StakeScreen
import com.example.ui.screens.TransactionHistoryScreen
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

const val ROUTE_EXPLORE = "explore"
const val ROUTE_EARN = "earn"
const val ROUTE_RESERVE = "reserve"
const val ROUTE_MARKET = "market"
const val ROUTE_HISTORY = "history"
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
    NovaTab(ROUTE_EXPLORE, R.string.nav_explore, Icons.Rounded.Home, Icons.Outlined.Home),
    NovaTab(ROUTE_EARN, R.string.nav_earn, Icons.Rounded.WorkspacePremium, Icons.Outlined.WorkspacePremium),
    NovaTab(ROUTE_RESERVE, R.string.nav_reserve, Icons.Rounded.BookmarkAdded, Icons.Outlined.BookmarkBorder),
    NovaTab(ROUTE_WALLET, R.string.nav_wallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NovaTab(ROUTE_REWARDS, R.string.nav_rewards, Icons.Rounded.Person, Icons.Outlined.PersonOutline)
)

/**
 * Pure Customer App entry point (NovaNFT).
 * Completely separated from the Admin Panel (which lives in standalone AdminActivity).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSecurityShield.applyScreenProtection(this)
        enableEdgeToEdge()
        val integrityReport = AppSecurityShield.inspectRuntimeIntegrity(this)
        val initialReferralCode = intent?.data?.getQueryParameter("ref")?.trim()
            ?.uppercase()
            ?.takeIf { it.matches(Regex("^[A-Z0-9_\\-]{4,24}$")) }
        setContent {
            NovaNftTheme {
                if (integrityReport.isCompromised) {
                    SecurityTamperBlockedScreen(
                        report = integrityReport,
                        onExitApp = { finishAffinity() }
                    )
                } else {
                    var showSplash by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        delay(5000L)
                        showSplash = false
                    }
                    if (showSplash) {
                        LunaSplashScreen()
                    } else {
                        AppNavigation(initialReferralCode = initialReferralCode)
                    }
                }
            }
        }
    }
}

@Composable
private fun LunaSplashScreen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("luna_splash_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_novanft_foreground),
                contentDescription = "LunaNFT",
                modifier = Modifier
                    .size(116.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Text(
                text = "LunaNFT",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            CircularProgressIndicator(
                color = NeonCyan,
                strokeWidth = 3.dp,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "Processing Loading...",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun AppNavigation(initialReferralCode: String? = null) {
    val context = LocalContext.current
    val localStore = remember(context) { LocalNovaStore.getInstance(context) }

    LaunchedEffect(localStore) {
        localStore.recordCustomerAppDownload()
    }

    val authInstance = remember(context) { safeFirebaseAuth(context) }
    var firebaseUser by remember { mutableStateOf(authInstance?.currentUser) }
    var pendingRegistration by remember { mutableStateOf<RegistrationDraft?>(null) }

    DisposableEffect(authInstance) {
        if (authInstance == null) {
            onDispose { }
        } else {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                firebaseUser = auth.currentUser
            }
            authInstance.addAuthStateListener(listener)
            onDispose { authInstance.removeAuthStateListener(listener) }
        }
    }

    val activeUser = firebaseUser
    val currentDeviceId = remember(context) { DeviceFingerprintUtil.getDeviceId(context) }
    val localVaultStore = remember(context) { NovaVaultFeaturesStore.getInstance(context) }
    val cachedSettings by localVaultStore.masterSettings.collectAsStateWithLifecycle()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val authScope = rememberCoroutineScope()
    var boundPrimaryEmail by remember(context) { mutableStateOf(DeviceFingerprintUtil.getBoundPrimaryEmail(context)) }
    var wrongGmailAlert by remember { mutableStateOf<String?>(null) }

    val signedInEmail = activeUser?.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
    val isWrongGmailOnThisPhone = activeUser != null &&
        boundPrimaryEmail != null &&
        signedInEmail != null &&
        !boundPrimaryEmail.equals(signedInEmail, ignoreCase = true)

    LaunchedEffect(activeUser?.uid, isWrongGmailOnThisPhone) {
        if (activeUser != null) {
            if (isWrongGmailOnThisPhone) {
                val expected = boundPrimaryEmail ?: ""
                wrongGmailAlert = "गलत Gmail चुना गया ($signedInEmail)। इस फ़ोन पर पहले से $expected रजिस्टर है, इसलिए नया अकाउंट नहीं बनाया गया। कृपया $expected से ही लॉग इन करें।\n\nWrong Gmail selected ($signedInEmail). This phone is bound to $expected — no new account was created. Please sign in with $expected."
                signOut(credentialManager, authScope) {
                    firebaseUser = null
                }
            } else if (signedInEmail != null) {
                wrongGmailAlert = null
                boundPrimaryEmail = DeviceFingerprintUtil.bindPrimaryEmailIfUnset(context, signedInEmail)
            }
        }
    }

    if (activeUser == null && currentDeviceId in cachedSettings.blockedDeviceIds) {
        DeviceBlockedFullScreen(
            deviceId = currentDeviceId,
            supportContact = cachedSettings.supportContact,
            onSignOut = null
        )
        return
    }

    if (activeUser == null || isWrongGmailOnThisPhone) {
        AuthScreen(
            localStore = localStore,
            initialReferralCode = initialReferralCode,
            boundPrimaryEmail = boundPrimaryEmail,
            externalAuthError = wrongGmailAlert,
            onClearExternalError = { wrongGmailAlert = null },
            onSubmitRegistration = { draft -> pendingRegistration = draft },
            onLocalAuthSuccess = {},
            onGoogleAuthSuccess = { firebaseUser = safeFirebaseAuth(context)?.currentUser }
        )
    } else {
        key("cloud_${activeUser.uid}") {
            NovaAuthenticatedShell(
                currentUserId = activeUser.uid,
                firebaseUser = activeUser,
                localStore = localStore,
                initialRegistrationDraft = pendingRegistration
            )
        }
    }
}

@Composable
private fun DeviceBlockedFullScreen(
    deviceId: String,
    supportContact: String,
    onSignOut: (() -> Unit)?
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .statusBarsPadding()
            .padding(24.dp)
            .testTag("customer_device_blocked_screen")
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Device Blocked",
                    tint = CoralCrimson,
                    modifier = Modifier.size(52.dp)
                )
                Text(
                    text = "Device Blocked",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = CoralCrimson
                )
                Text(
                    text = "This device has been restricted by LunaNFT Administration due to multiple accounts or a security policy violation.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = ObsidianVoid,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Device ID: $deviceId",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "Support: $supportContact",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                if (onSignOut != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    androidx.compose.material3.OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Sign Out", color = CoralCrimson)
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaAuthenticatedShell(
    currentUserId: String,
    firebaseUser: FirebaseUser?,
    localStore: LocalNovaStore,
    initialRegistrationDraft: RegistrationDraft?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val vmKey = if (firebaseUser != null) "cloud_$currentUserId" else "local_$currentUserId"

    val viewModel: NovaViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val vaultStore = NovaVaultFeaturesStore.getInstance(app)
                val repo = if (firebaseUser != null) {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    vaultStore.attachCloudSync(db, isAdminWriter = false)
                    NovaRepository(db = db)
                } else {
                    null
                }
                val deviceId = DeviceFingerprintUtil.getDeviceId(app)
                NovaViewModel(
                    repository = repo,
                    localStore = localStore,
                    vaultFeaturesStore = vaultStore,
                    currentUserId = currentUserId,
                    firebaseUser = firebaseUser,
                    initialRegistrationDraft = initialRegistrationDraft,
                    currentDeviceId = deviceId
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
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val reservations by viewModel.reservations.collectAsStateWithLifecycle()
    val activeStakes by viewModel.activeStakes.collectAsStateWithLifecycle()
    val lastReserveAtMillis by viewModel.lastReserveAtMillis.collectAsStateWithLifecycle()
    val lastSellAtMillis by viewModel.lastSellAtMillis.collectAsStateWithLifecycle()
    val platformUsdtAddress by viewModel.platformUsdtAddress.collectAsStateWithLifecycle()
    val platformUsdtNetwork by viewModel.platformUsdtNetwork.collectAsStateWithLifecycle()
    val masterSettings by viewModel.masterSettings.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()

    val currentDeviceId = remember(context) { DeviceFingerprintUtil.getDeviceId(context) }
    val isDeviceBlocked = currentDeviceId in masterSettings.blockedDeviceIds
    val isAccountFrozen = currentUserId in masterSettings.frozenUserIds

    if (isDeviceBlocked) {
        DeviceBlockedFullScreen(
            deviceId = currentDeviceId,
            supportContact = masterSettings.supportContact,
            onSignOut = { signOut(credentialManager, scope) }
        )
        return
    }

    if (masterSettings.maintenanceMode) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .statusBarsPadding()
                .padding(24.dp)
        ) {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        tint = CoralCrimson,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "Scheduled Maintenance",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = masterSettings.maintenanceMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Support: ${masterSettings.supportContact}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                }
            }
        }
        return
    }

    val profile = (profileState as? UiState.Success)?.data
    val allNfts = (publicNftsState as? UiState.Success)?.data ?: emptyList()
    val ownedNfts = (ownedNftsState as? UiState.Success)?.data ?: emptyList()
    val ownedCount = ownedNfts.size
    val txCount = (transactionsState as? UiState.Success)?.data?.size ?: 0

    var selectedNftId by remember { mutableStateOf<String?>(null) }
    var fallbackSelectedNft by remember { mutableStateOf<NftItem?>(null) }
    var showWalletConnectSheet by remember { mutableStateOf(false) }
    var dismissedUpdateVersionCode by rememberSaveable { mutableIntStateOf(0) }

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
                onBuyBulk = { nft, qty ->
                    if (profile != null) {
                        viewModel.buyNftsInBulk(profile, listOf(nft to qty)) {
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
    } else {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
        ) {
            val useRail = maxWidth >= 600.dp
            val navigateToTab: (String) -> Unit = { route ->
                if (route == ROUTE_EXPLORE) {
                    if (!navController.popBackStack(ROUTE_EXPLORE, inclusive = false)) {
                        navController.navigate(ROUTE_EXPLORE) {
                            popUpTo(navController.graph.startDestinationId) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                } else {
                    navController.navigate(route) {
                        popUpTo(ROUTE_EXPLORE) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }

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
                                    onClick = { navigateToTab(tab.route) },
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
                                    onClick = { navigateToTab(tab.route) },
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

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .statusBarsPadding()
                            .widthIn(max = 900.dp)
                    ) {
                        if (isAccountFrozen) {
                            Surface(
                                color = CoralCrimson.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = CoralCrimson, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = " Account frozen by Admin • Contact ${masterSettings.supportContact}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoralCrimson,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                    onSearchChange = viewModel::updateSearch,
                                    onCategoryChange = viewModel::updateCategory,
                                    onApplyFilters = viewModel::updateFilters,
                                    onResetFilters = viewModel::resetFilters,
                                    onOpenWalletConnect = { showWalletConnectSheet = true },
                                    onOpenNftDetail = { nft ->
                                        fallbackSelectedNft = nft
                                        selectedNftId = nft.id
                                    },
                                    onOpenReserve = {
                                        navController.navigate(ROUTE_RESERVE) {
                                            popUpTo(ROUTE_EXPLORE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenEarn = {
                                        navController.navigate(ROUTE_EARN) {
                                            popUpTo(ROUTE_EXPLORE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenMint = {
                                        navController.navigate(ROUTE_REWARDS) {
                                            popUpTo(ROUTE_EXPLORE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenMarket = {
                                        navController.navigate(ROUTE_MARKET) { launchSingleTop = true }
                                    },
                                    onOpenRewards = {
                                        navController.navigate(ROUTE_REWARDS) {
                                            popUpTo(ROUTE_EXPLORE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenWallet = {
                                        navigateToTab(ROUTE_WALLET)
                                    },
                                    onOpenHistory = {
                                        navController.navigate(ROUTE_HISTORY) { launchSingleTop = true }
                                    },
                                    reserve24hProfitPercent = masterSettings.reserve24hSellProfitPercent,
                                    isBusy = isBusy,
                                    onBulkBuy = { selections ->
                                        if (profile != null) {
                                            viewModel.buyNftsInBulk(profile, selections)
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_EARN) {
                                StakeScreen(
                                    profile = profile,
                                    ownedNfts = ownedNfts,
                                    stakes = activeStakes,
                                    stake30dDailyYieldPercent = masterSettings.stake30dDailyYieldPercent,
                                    isBusy = isBusy,
                                    onStakeInPool = { p, pool, type, label, pts, days, valueUsdt, nftId ->
                                        viewModel.stakeInPool(p, pool, type, label, pts, days, valueUsdt, nftId)
                                    },
                                    onClaimRewards = viewModel::claimStakeLoyaltyPoints,
                                    onUnstake = viewModel::unstakeFromPool
                                )
                            }
                            composable(ROUTE_RESERVE) {
                                ReserveScreen(
                                    profile = profile,
                                    nfts = allNfts,
                                    ownedNfts = ownedNfts,
                                    reservations = reservations,
                                    lastReserveAtMillis = lastReserveAtMillis,
                                    lastSellAtMillis = lastSellAtMillis,
                                    reserve24hProfitPercent = masterSettings.reserve24hSellProfitPercent,
                                    commissionPercent = platformConfig.commissionPercent,
                                    isBusy = isBusy,
                                    onReserveNft = viewModel::reserveNft,
                                    onReserveOwnedNft = viewModel::reserveOwnedNft,
                                    onSellOwnedNft = viewModel::sellOwnedNft,
                                    onCompleteReservation = viewModel::completeReservation,
                                    onSellReservedOwnedNft = viewModel::sellReservedOwnedNft,
                                    onCancelReservation = viewModel::cancelReservation,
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
                                    onDeleteAlert = viewModel::deletePriceAlert,
                                    onBack = {
                                        if (!navController.popBackStack()) {
                                            navigateToTab(ROUTE_EXPLORE)
                                        }
                                    }
                                )
                            }
                            composable(ROUTE_HISTORY) {
                                TransactionHistoryScreen(
                                    transactionsState = transactionsState,
                                    onBack = {
                                        if (!navController.popBackStack()) {
                                            navigateToTab(ROUTE_EXPLORE)
                                        }
                                    }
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
                                    reservations = reservations,
                                    lastReserveAtMillis = lastReserveAtMillis,
                                    lastSellAtMillis = lastSellAtMillis,
                                    reserve24hProfitPercent = masterSettings.reserve24hSellProfitPercent,
                                    commissionPercent = platformConfig.commissionPercent,
                                    minWithdrawalUsdt = masterSettings.minWithdrawalUsdt,
                                    withdrawalFeePercent = masterSettings.withdrawalFeePercent,
                                    platformUsdtAddress = platformUsdtAddress,
                                    platformUsdtNetwork = platformUsdtNetwork,
                                    onOpenWalletConnect = { showWalletConnectSheet = true },
                                    onOpenNftDetail = { nft ->
                                        fallbackSelectedNft = nft
                                        selectedNftId = nft.id
                                    },
                                    onSellNft = { nft ->
                                        if (profile != null) {
                                            viewModel.sellOwnedNft(profile, nft)
                                        }
                                    },
                                    onReserveOwnedNft = { nft ->
                                        if (profile != null) {
                                            viewModel.reserveOwnedNft(profile, nft)
                                        }
                                    },
                                    onSendCrypto = { recipient, symbol, amount, chain ->
                                        if (profile != null) {
                                            viewModel.sendCrypto(profile, recipient, symbol, amount, chain)
                                        }
                                    },
                                    onDepositFunds = { symbol, amount, source, chain ->
                                        if (profile != null) {
                                            viewModel.depositFunds(profile, symbol, amount, source, chain)
                                        }
                                    },
                                    onWithdrawFunds = { symbol, amount, destination, chain ->
                                        if (profile != null) {
                                            viewModel.withdrawFunds(profile, symbol, amount, destination, chain)
                                        }
                                    },
                                    onOpenMint = {
                                        navigateToTab(ROUTE_REWARDS)
                                    },
                                    onOpenHistory = {
                                        navController.navigate(ROUTE_HISTORY) { launchSingleTop = true }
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
                                    masterSettings = masterSettings,
                                    ownedCount = ownedCount,
                                    txCount = txCount,
                                    activeReservesCount = reservations.count { it.status == "RESERVED" },
                                    activeStakesCount = activeStakes.count { it.status == "ACTIVE" },
                                    onOpenWalletConnect = { showWalletConnectSheet = true },
                                    onOpenMarketStats = {
                                        navController.navigate(ROUTE_MARKET) { launchSingleTop = true }
                                    },
                                    onOpenMintNft = {
                                        navigateToTab(ROUTE_WALLET)
                                    },
                                    onOpenHistory = {
                                        navController.navigate(ROUTE_HISTORY) { launchSingleTop = true }
                                    },
                                    onUpdateProfile = { name, uname, phone, code ->
                                        viewModel.updateUserProfile(name, uname, phone, code)
                                    },
                                    onApplyReferralCode = viewModel::applyReferralCode,
                                    onUpdateSecurity = { bio, pin ->
                                        viewModel.unlockApp()
                                        viewModel.updateSecuritySettings(bio, pin)
                                    },
                                    onSignOut = {
                                        localStore.signOutLocal()
                                        if (firebaseUser != null) {
                                            signOut(credentialManager, scope)
                                        }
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
    }

    if (showWalletConnectSheet && profile != null) {
        Web3WalletConnectSheet(
            currentProvider = profile.connectedProvider,
            currentAddress = profile.walletAddress,
            onDismiss = { showWalletConnectSheet = false },
            onConnectProvider = viewModel::connectWeb3Wallet
        )
    }

    if (profile != null && !isAppUnlocked && (!profile.pinHash.isNullOrBlank() || profile.biometricEnabled)) {
        TransactionPinDialog(
            title = "Unlock LunaVault",
            subtitle = "Enter your 6-digit PIN or verify biometrics",
            expectedPinHash = profile.pinHash,
            biometricEnabled = profile.biometricEnabled,
            onDismiss = {},
            onPinVerifiedOrSet = { viewModel.unlockApp() }
        )
    }

    val isUpdateAvailable = masterSettings.latestAppVersionCode > BuildConfig.VERSION_CODE
    val shouldPromptUpdate = isUpdateAvailable &&
        (masterSettings.forceUpdateRequired || dismissedUpdateVersionCode < masterSettings.latestAppVersionCode)
    if (shouldPromptUpdate) {
        InAppUpdateDialog(
            settings = masterSettings,
            onDismissLater = { dismissedUpdateVersionCode = masterSettings.latestAppVersionCode },
            onDownloadFailed = { err -> scope.launch { snackbarHostState.showSnackbar(err) } }
        )
    }
}
