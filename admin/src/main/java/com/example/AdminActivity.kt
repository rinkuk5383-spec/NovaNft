package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AntiCameraForensicWatermark
import com.example.data.local.AppSecurityShield
import com.example.data.local.LocalNovaStore
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.local.ScreenPrivacyCurtain
import com.example.data.local.SecurityIntegrityReport
import com.example.data.local.SecurityTamperBlockedScreen
import com.example.data.model.UiState
import com.example.data.remote.NovaRepository
import com.example.data.remote.safeFirebaseAuth
import com.example.data.remote.signOut
import com.example.ui.notifications.AdminDepositNotifier
import com.example.ui.screens.AdminAuthScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NovaNftTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

private val AUTHORIZED_ADMIN_EMAILS = setOf(
    "hinamittal648@gmail.com",
    "sonamnft648@gmail.com"
)

/**
 * Standalone LunaNFT Admin App Activity (independent Android package com.novanft.marketplace.admin).
 */
class AdminActivity : ComponentActivity() {
    private var integrityReportState = mutableStateOf(
        SecurityIntegrityReport(isCompromised = false, primaryReason = null, signals = emptyList())
    )
    private var isScreenRecordingState = mutableStateOf(false)
    private var isAppBackgroundedState = mutableStateOf(false)
    private var unregisterRecordingGuard: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSecurityShield.applyScreenProtection(this)
        enableEdgeToEdge()
        integrityReportState.value = AppSecurityShield.inspectRuntimeIntegrity(this)
        unregisterRecordingGuard = AppSecurityShield.registerScreenRecordingGuard(this) { recording ->
            isScreenRecordingState.value = recording
        }
        setContent {
            NovaNftTheme {
                val integrityReport = integrityReportState.value
                val isRecording = isScreenRecordingState.value
                val isBackgrounded = isAppBackgroundedState.value
                if (integrityReport.isCompromised) {
                    SecurityTamperBlockedScreen(
                        report = integrityReport,
                        onExitApp = { finishAffinity() }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AdminAppRoot()
                        AntiCameraForensicWatermark(
                            viewerLabel = safeFirebaseAuth(this@AdminActivity)?.currentUser?.email
                                ?.substringBefore("@")
                                ?.uppercase()
                                ?: "ADMIN SECURE"
                        )
                        if (isRecording || isBackgrounded) {
                            ScreenPrivacyCurtain(
                                reason = if (isRecording) {
                                    "Screen recording is blocked in AetherNFT Admin."
                                } else {
                                    "AetherNFT Admin Privacy Shield is active."
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppSecurityShield.applyScreenProtection(this)
        isAppBackgroundedState.value = false
        integrityReportState.value = AppSecurityShield.inspectRuntimeIntegrity(this)
    }

    override fun onPause() {
        isAppBackgroundedState.value = true
        super.onPause()
    }

    override fun onDestroy() {
        unregisterRecordingGuard?.invoke()
        unregisterRecordingGuard = null
        super.onDestroy()
    }
}

@Composable
private fun AdminAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val localStore = remember(context) { LocalNovaStore.getInstance(context) }

    val authInstance = remember(context) { safeFirebaseAuth(context) }
    var firebaseUser by remember { mutableStateOf(authInstance?.currentUser) }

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

    val isVerifiedGoogleAdmin = firebaseUser != null &&
        firebaseUser?.isEmailVerified == true &&
        firebaseUser?.email?.trim()?.lowercase() in AUTHORIZED_ADMIN_EMAILS

    var lastDeniedEmail by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(firebaseUser?.uid, isVerifiedGoogleAdmin) {
        val current = firebaseUser
        if (current != null && !isVerifiedGoogleAdmin) {
            lastDeniedEmail = current.email ?: current.uid
            signOut(credentialManager, scope)
        } else if (isVerifiedGoogleAdmin) {
            lastDeniedEmail = null
        }
    }

    val deniedEmailToShow = if (firebaseUser != null && !isVerifiedGoogleAdmin) {
        firebaseUser?.email ?: "current user"
    } else {
        lastDeniedEmail
    }

    val deniedMsg = if (deniedEmailToShow != null && !isVerifiedGoogleAdmin) {
        "Access denied for $deniedEmailToShow — This Gmail is not authorized for Admin access. Please sign in with an authorized Admin Gmail."
    } else null

    if (isVerifiedGoogleAdmin) {
        val uid = firebaseUser!!.uid
        key("admin_cloud_$uid") {
            AdminDashboardHost(
                sessionKey = "admin_cloud_$uid",
                isCloudAdmin = true,
                adminActorId = uid,
                firebaseUser = firebaseUser,
                localStore = localStore,
                onSignOut = {
                    lastDeniedEmail = null
                    signOut(credentialManager, scope)
                }
            )
        }
    } else {
        AdminAuthScreen(
            accessDeniedMessage = deniedMsg,
            onGoogleAdminSuccess = {
                lastDeniedEmail = null
                firebaseUser = safeFirebaseAuth(context)?.currentUser
            },
            onClearDeniedAndSignOut = {
                lastDeniedEmail = null
                signOut(credentialManager, scope)
            }
        )
    }
}

@Composable
private fun AdminDashboardHost(
    sessionKey: String,
    isCloudAdmin: Boolean,
    adminActorId: String,
    firebaseUser: FirebaseUser?,
    localStore: LocalNovaStore,
    onSignOut: () -> Unit
) {
    val viewModel: AdminViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val vaultStore = NovaVaultFeaturesStore.getInstance(app)
                val repo = if (isCloudAdmin && firebaseUser != null) {
                    val dbId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    vaultStore.attachCloudSync(db, isAdminWriter = true)
                    NovaRepository(db = db)
                } else {
                    null
                }
                AdminViewModel(
                    repository = repo,
                    localStore = localStore,
                    vaultFeaturesStore = vaultStore,
                    isCloudAdmin = isCloudAdmin,
                    adminActorId = adminActorId
                )
            }
        }
    )

    val platformConfig by viewModel.platformConfig.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val nftsState by viewModel.nftsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val selectedCustomerTransactionsState by viewModel.selectedCustomerTransactionsState.collectAsStateWithLifecycle()
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val installsState by viewModel.installsState.collectAsStateWithLifecycle()
    val allReservations by viewModel.allReservations.collectAsStateWithLifecycle()
    val allStakes by viewModel.allStakes.collectAsStateWithLifecycle()
    val platformUsdtAddress by viewModel.platformUsdtAddress.collectAsStateWithLifecycle()
    val platformUsdtNetwork by viewModel.platformUsdtNetwork.collectAsStateWithLifecycle()
    val masterSettings by viewModel.masterSettings.collectAsStateWithLifecycle()
    val graphOverrides by viewModel.graphOverrides.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val usersLimit by viewModel.usersLimit.collectAsStateWithLifecycle()
    val transactionsLimit by viewModel.transactionsLimit.collectAsStateWithLifecycle()
    val totalCloudUsersCount by viewModel.totalCloudUsersCount.collectAsStateWithLifecycle()
    val isSearchingCloudUser by viewModel.isSearchingCloudUser.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Permission handled gracefully; in-app banner still alerts Admin even if denied */ }

    LaunchedEffect(Unit) {
        AdminDepositNotifier.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(transactionsState) {
        val txs = (transactionsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val pendingDeposits = txs.filter { it.txType == "DEPOSIT" && it.status == "PENDING" }
        val newlyArrivedDeposits = AdminDepositNotifier.notifyNewPendingDeposits(context, pendingDeposits)
        if (newlyArrivedDeposits.isNotEmpty()) {
            val latest = newlyArrivedDeposits.first()
            snackbarHostState.showSnackbar(
                "New USDT Deposit Alert: +${"%,.2f".format(latest.amount)} ${latest.currency.ifBlank { "USDT" }} waiting for approval!"
            )
        }
        val pendingWithdrawals = txs.filter { it.txType == "WITHDRAW" && it.status == "PENDING" }
        val newlyArrivedWithdrawals = AdminDepositNotifier.notifyNewPendingWithdrawals(context, pendingWithdrawals)
        if (newlyArrivedWithdrawals.isNotEmpty()) {
            val latest = newlyArrivedWithdrawals.first()
            snackbarHostState.showSnackbar(
                "New USDT Withdrawal Request: ${"%,.2f".format(latest.amount)} ${latest.currency.ifBlank { "USDT" }} waiting for approval!"
            )
        }
        val pendingTransfers = txs.filter {
            it.txType == "SEND" && it.chain == "Internal Transfer" && it.status == "PENDING"
        }
        val newlyArrivedTransfers = AdminDepositNotifier.notifyNewPendingTransfers(context, pendingTransfers)
        if (newlyArrivedTransfers.isNotEmpty()) {
            val latest = newlyArrivedTransfers.first()
            snackbarHostState.showSnackbar(
                "New P2P Transfer Request: ${"%,.2f".format(latest.amount)} USDT to ${latest.counterpartyAddress.take(18)} waiting for approval!"
            )
        }
    }

    LaunchedEffect(installsState) {
        val installs = (installsState as? UiState.Success)?.data ?: return@LaunchedEffect
        val multiDevices = installs
            .filter { it.installId.isNotBlank() && !it.userId.isNullOrBlank() }
            .groupBy { it.installId }
            .mapValues { (_, list) -> list.distinctBy { it.userId } }
            .filterValues { it.size >= 2 }
            .toList()
        val newlyDetected = AdminDepositNotifier.notifyMultiAccountDevices(context, multiDevices)
        if (newlyDetected.isNotEmpty()) {
            val first = newlyDetected.first()
            val model = first.second.firstOrNull { it.deviceModel.isNotBlank() }?.deviceModel ?: "Phone"
            snackbarHostState.showSnackbar(
                "Multi-Account Alert: ${first.second.size} profiles on same $model (${first.first})!"
            )
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AdminDashboardScreen(
            platformConfig = platformConfig,
            usersState = usersState,
            nftsState = nftsState,
            transactionsState = transactionsState,
            selectedCustomerTransactionsState = selectedCustomerTransactionsState,
            announcementsState = announcementsState,
            installsState = installsState,
            allReservations = allReservations,
            allStakes = allStakes,
            platformUsdtAddress = platformUsdtAddress,
            platformUsdtNetwork = platformUsdtNetwork,
            masterSettings = masterSettings,
            graphOverrides = graphOverrides,
            totalCloudUsersCount = totalCloudUsersCount,
            usersLimit = usersLimit,
            transactionsLimit = transactionsLimit,
            isSearchingCloudUser = isSearchingCloudUser,
            modeBadge = "CLOUD ADMIN",
            onSignOut = onSignOut,
            onSelectCustomerLedger = viewModel::selectCustomerLedger,
            onLoadMoreUsers = viewModel::loadMoreUsers,
            onLoadMoreTransactions = viewModel::loadMoreTransactions,
            onSearchCloudUser = viewModel::searchCustomerInCloud,
            onUpdateConfig = viewModel::updatePlatformConfig,
            onUpdateUsdtConfig = viewModel::updatePlatformUsdtConfig,
            onUpdateMasterSettings = viewModel::updateMasterSettings,
            onToggleUserFrozen = viewModel::toggleUserFrozen,
            onToggleDeviceBlocked = viewModel::toggleDeviceBlocked,
            onBlockDeviceAndFreezeUsers = viewModel::blockDeviceAndFreezeUsers,
            onSetNftGraphTrend = viewModel::setNftGraphTrend,
            onSetGlobalGraphTrend = viewModel::setGlobalGraphTrend,
            onResetAllGraphsToAuto = viewModel::resetAllGraphsToAuto,
            onResetAllAdminSettings = viewModel::resetAllAdminSettingsToDefaults,
            onBulkAdjustAllNftPrices = viewModel::bulkAdjustAllNftPrices,
            onCreateNft = viewModel::createNft,
            onPublishVaultArt = viewModel::publishVaultArt,
            onReplaceOldNftWithVaultArt = viewModel::replaceOldNftWithVaultArt,
            onBatchPublishVaultArts = viewModel::batchPublishVaultArts,
            onUpdateNftPrice = viewModel::updateNftPrice,
            onModerateNft = viewModel::moderateNft,
            onDeleteNft = viewModel::deleteNft,
            onAdjustUserPoints = viewModel::adjustUserPoints,
            onAdjustUserUsdt = viewModel::adjustUserUsdt,
            onAdjustUserEarnings = viewModel::adjustUserEarnings,
            onReviewDeposit = viewModel::reviewDeposit,
            onReviewWithdrawal = viewModel::reviewWithdrawal,
            onReviewTransfer = viewModel::reviewTransfer,
            onPayChainMonthlySalary = viewModel::payChainMonthlySalary,
            onPublishAnnouncement = viewModel::publishAnnouncement,
            onToggleAnnouncement = viewModel::toggleAnnouncement,
            onDeleteAnnouncement = viewModel::deleteAnnouncement,
            onCancelCustomerReservation = viewModel::cancelCustomerReservation,
            onReleaseCustomerStake = viewModel::releaseCustomerStake
        )
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}
