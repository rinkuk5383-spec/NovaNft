package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalNovaStore
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.remote.NovaRepository
import com.example.data.remote.safeFirebaseAuth
import com.example.data.remote.signOut
import com.example.ui.screens.AdminAuthScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.theme.NovaNftTheme
import com.example.ui.viewmodel.AdminViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Standalone LunaNFT Admin App Activity (independent Android package com.aistudio.galaxynft.admin.kxqvmr).
 */
class AdminActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NovaNftTheme {
                AdminAppRoot()
            }
        }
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
    var localAdminEmail by remember { mutableStateOf<String?>(null) }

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
        firebaseUser?.email.equals("rinkuk5383@gmail.com", ignoreCase = true) &&
        firebaseUser?.isEmailVerified == true

    val deniedMsg = if (firebaseUser != null && !isVerifiedGoogleAdmin && localAdminEmail == null) {
        "Access denied for ${firebaseUser?.email ?: "current user"}. Admin privileges require rinkuk5383@gmail.com."
    } else null

    when {
        isVerifiedGoogleAdmin -> {
            val uid = firebaseUser!!.uid
            key("admin_cloud_$uid") {
                AdminDashboardHost(
                    sessionKey = "admin_cloud_$uid",
                    isCloudAdmin = true,
                    adminActorId = uid,
                    firebaseUser = firebaseUser,
                    localStore = localStore,
                    onSignOut = {
                        localAdminEmail = null
                        signOut(credentialManager, scope)
                    }
                )
            }
        }
        localAdminEmail != null -> {
            val email = localAdminEmail!!
            key("admin_local_$email") {
                AdminDashboardHost(
                    sessionKey = "admin_local_$email",
                    isCloudAdmin = false,
                    adminActorId = email,
                    firebaseUser = null,
                    localStore = localStore,
                    onSignOut = { localAdminEmail = null }
                )
            }
        }
        else -> {
            AdminAuthScreen(
                accessDeniedMessage = deniedMsg,
                onAdminOtpSuccess = { email -> localAdminEmail = email },
                onGoogleAdminSuccess = { firebaseUser = safeFirebaseAuth(context)?.currentUser },
                onClearDeniedAndSignOut = { signOut(credentialManager, scope) }
            )
        }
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
    val announcementsState by viewModel.announcementsState.collectAsStateWithLifecycle()
    val installsState by viewModel.installsState.collectAsStateWithLifecycle()
    val allReservations by viewModel.allReservations.collectAsStateWithLifecycle()
    val allStakes by viewModel.allStakes.collectAsStateWithLifecycle()
    val platformUsdtAddress by viewModel.platformUsdtAddress.collectAsStateWithLifecycle()
    val platformUsdtNetwork by viewModel.platformUsdtNetwork.collectAsStateWithLifecycle()
    val masterSettings by viewModel.masterSettings.collectAsStateWithLifecycle()
    val graphOverrides by viewModel.graphOverrides.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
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
            announcementsState = announcementsState,
            installsState = installsState,
            allReservations = allReservations,
            allStakes = allStakes,
            platformUsdtAddress = platformUsdtAddress,
            platformUsdtNetwork = platformUsdtNetwork,
            masterSettings = masterSettings,
            graphOverrides = graphOverrides,
            modeBadge = if (isCloudAdmin) "CLOUD ADMIN" else "OTP ADMIN",
            onSignOut = onSignOut,
            onUpdateConfig = viewModel::updatePlatformConfig,
            onUpdateUsdtConfig = viewModel::updatePlatformUsdtConfig,
            onUpdateMasterSettings = viewModel::updateMasterSettings,
            onToggleUserFrozen = viewModel::toggleUserFrozen,
            onSetNftGraphTrend = viewModel::setNftGraphTrend,
            onSetGlobalGraphTrend = viewModel::setGlobalGraphTrend,
            onResetAllGraphsToAuto = viewModel::resetAllGraphsToAuto,
            onBulkAdjustAllNftPrices = viewModel::bulkAdjustAllNftPrices,
            onCreateNft = viewModel::createNft,
            onUpdateNftPrice = viewModel::updateNftPrice,
            onModerateNft = viewModel::moderateNft,
            onDeleteNft = viewModel::deleteNft,
            onAdjustUserPoints = viewModel::adjustUserPoints,
            onAdjustUserUsdt = viewModel::adjustUserUsdt,
            onAdjustUserEarnings = viewModel::adjustUserEarnings,
            onReviewDeposit = viewModel::reviewDeposit,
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
