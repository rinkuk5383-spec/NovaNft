package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalNovaStore
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.model.ActiveStake
import com.example.data.model.AppMasterSettings
import com.example.data.model.NftFilterState
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.PriceAlert
import com.example.data.model.RegistrationDraft
import com.example.data.model.RewardOption
import com.example.data.model.RewardRedemption
import com.example.data.model.StakePool
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.remote.NovaRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pure Customer App ViewModel.
 * Routes automatically to Cloud Firestore when authenticated via Google Sign-In,
 * or to LocalNovaStore when registered/logged in via in-app OTP (zero unauthenticated Firestore calls).
 */
class NovaViewModel(
    private val repository: NovaRepository?,
    private val localStore: LocalNovaStore,
    private val vaultFeaturesStore: NovaVaultFeaturesStore,
    val currentUserId: String,
    firebaseUser: FirebaseUser?,
    initialRegistrationDraft: RegistrationDraft? = null,
    val currentDeviceId: String = ""
) : ViewModel() {

    val isCloudBacked: Boolean = firebaseUser != null && repository != null

    private val _filterState = MutableStateFlow(NftFilterState())
    val filterState: StateFlow<NftFilterState> = _filterState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    init {
        if (firebaseUser != null && repository != null) {
            viewModelScope.launch {
                repository.ensureUserProfile(
                    user = firebaseUser,
                    draft = initialRegistrationDraft,
                    deviceId = currentDeviceId.takeIf { it.isNotBlank() }
                ).onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to initialize profile" }
            }
        }
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        (if (isCloudBacked) repository!!.observeUserProfile(currentUserId) else localStore.observeUserProfile(currentUserId))
            .toUiState("profile")

    val publicNftsState: StateFlow<UiState<List<NftItem>>> =
        (if (isCloudBacked) repository!!.observePublicNfts() else localStore.observePublicNfts())
            .map { remoteNfts ->
                (remoteNfts + NovaCatalog.showcaseNfts).distinctBy { it.id }
            }
            .toUiState("marketplace")

    val filteredNftsState: StateFlow<UiState<List<NftItem>>> =
        combine(publicNftsState, filterState) { state, filter ->
            when (state) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> state
                is UiState.Success -> {
                    val q = filter.searchQuery.trim().lowercase()
                    val list = state.data.filter { nft ->
                        val matchesQuery = q.isBlank() ||
                            nft.title.lowercase().contains(q) ||
                            nft.collectionName.lowercase().contains(q) ||
                            nft.creatorName.lowercase().contains(q)
                        val matchesCategory = filter.category == "All" ||
                            (filter.category == "Trending" && (nft.featured || nft.category == "Trending")) ||
                            nft.category == filter.category
                        val matchesChain = filter.blockchain == "All" || nft.blockchain == filter.blockchain
                        val matchesRarity = filter.rarity == "All" || nft.rarity == filter.rarity
                        val matchesListing = filter.listingType == "All" || nft.listingType == filter.listingType
                        val matchesPrice = nft.priceCrypto <= filter.maxPrice
                        matchesQuery && matchesCategory && matchesChain && matchesRarity && matchesListing && matchesPrice
                    }
                    UiState.Success(list)
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ownedNftsState: StateFlow<UiState<List<NftItem>>> =
        (if (isCloudBacked) repository!!.observeOwnedNfts(currentUserId) else localStore.observeOwnedNfts(currentUserId))
            .toUiState("owned_nfts")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        (if (isCloudBacked) repository!!.observeTransactions(currentUserId) else localStore.observeTransactions(currentUserId))
            .toUiState("transactions")

    val priceAlertsState: StateFlow<UiState<List<PriceAlert>>> =
        (if (isCloudBacked) repository!!.observePriceAlerts(currentUserId) else localStore.observePriceAlerts(currentUserId))
            .toUiState("price_alerts")

    val redemptionsState: StateFlow<UiState<List<RewardRedemption>>> =
        (if (isCloudBacked) repository!!.observeRedemptions(currentUserId) else localStore.observeRedemptions(currentUserId))
            .toUiState("redemptions")

    val platformConfig: StateFlow<PlatformConfig> =
        (if (isCloudBacked) repository!!.observePlatformConfig() else localStore.platformConfig)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(PlatformConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = PlatformConfig()
            )

    val announcements: StateFlow<List<PlatformAnnouncement>> =
        (if (isCloudBacked) repository!!.observeAnnouncements() else localStore.observePublishedAnnouncements())
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val reservations: StateFlow<List<NftReservation>> =
        vaultFeaturesStore.observeUserReservations(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val activeStakes: StateFlow<List<ActiveStake>> =
        vaultFeaturesStore.observeUserStakes(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val platformUsdtAddress: StateFlow<String> = vaultFeaturesStore.platformUsdtAddress
    val platformUsdtNetwork: StateFlow<String> = vaultFeaturesStore.platformUsdtNetwork
    val masterSettings: StateFlow<AppMasterSettings> = vaultFeaturesStore.masterSettings

    private fun checkAllowed(featureEnabled: Boolean, featureName: String): Boolean {
        val settings = masterSettings.value
        if (currentDeviceId.isNotBlank() && currentDeviceId in settings.blockedDeviceIds) {
            _statusMessage.value = "This device has been blocked by Admin. Contact ${settings.supportContact}"
            return false
        }
        if (currentUserId in settings.frozenUserIds) {
            _statusMessage.value = "Account frozen by Admin. Contact ${settings.supportContact}"
            return false
        }
        if (settings.maintenanceMode) {
            _statusMessage.value = settings.maintenanceMessage
            return false
        }
        if (!featureEnabled) {
            _statusMessage.value = "$featureName is temporarily paused by Admin."
            return false
        }
        return true
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun unlockApp() {
        _isAppUnlocked.value = true
    }

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun updateSearch(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun updateCategory(category: String) {
        _filterState.update { it.copy(category = category) }
    }

    fun updateFilters(blockchain: String, rarity: String, listingType: String, maxPrice: Double) {
        _filterState.update {
            it.copy(blockchain = blockchain, rarity = rarity, listingType = listingType, maxPrice = maxPrice)
        }
    }

    fun resetFilters() {
        _filterState.value = NftFilterState()
    }

    fun mintNft(
        profile: UserProfile,
        title: String,
        description: String,
        collectionName: String,
        category: String,
        rarity: String,
        mediaType: String,
        mediaResKey: String,
        localMediaUri: String?,
        blockchain: String,
        listingType: String,
        priceCrypto: Double,
        royaltyPercent: Long,
        traits: List<String>,
        onSuccess: (String) -> Unit = {}
    ) {
        if (!checkAllowed(masterSettings.value.mintingEnabled, "NFT Minting")) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) {
                repository!!.mintNft(
                    profile, title, description, collectionName, category, rarity,
                    mediaType, mediaResKey, localMediaUri, blockchain, listingType,
                    priceCrypto, royaltyPercent, traits
                )
            } else {
                localStore.mintNft(
                    currentUserId, profile, title, description, collectionName, category, rarity,
                    mediaType, mediaResKey, localMediaUri, blockchain, listingType,
                    priceCrypto, royaltyPercent, traits
                )
            }
            _isBusy.value = false
            result.onSuccess { cid ->
                _statusMessage.value = "Minted! Pinned to $cid"
                onSuccess(cid)
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Minting failed"
            }
        }
    }

    fun buyNft(profile: UserProfile, nft: NftItem, onSuccess: () -> Unit = {}) {
        if (!checkAllowed(masterSettings.value.tradingEnabled, "NFT Trading")) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) repository!!.buyNft(profile, nft) else localStore.buyNft(currentUserId, profile, nft)
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Acquired ${nft.title}! Added to your Assets"
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Purchase failed"
            }
        }
    }

    fun buyNftsInBulk(
        profile: UserProfile,
        selections: List<Pair<NftItem, Int>>,
        onSuccess: () -> Unit = {}
    ) {
        if (!checkAllowed(masterSettings.value.tradingEnabled && masterSettings.value.bulkBuyEnabled, "Bulk Buy NFT")) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) {
                repository!!.buyNftsInBulk(profile, selections)
            } else {
                localStore.buyNftsInBulk(currentUserId, profile, selections)
            }
            _isBusy.value = false
            result.onSuccess { totalUnits ->
                _statusMessage.value = "Bulk order complete! $totalUnits NFT${if (totalUnits > 1) "s" else ""} added to your Assets"
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Bulk purchase failed"
            }
        }
    }

    fun placeBid(profile: UserProfile, nft: NftItem, bidAmount: Double, onSuccess: () -> Unit = {}) {
        if (!checkAllowed(masterSettings.value.tradingEnabled, "NFT Auctions")) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) repository!!.placeBid(profile, nft, bidAmount) else localStore.placeBid(currentUserId, profile, nft, bidAmount)
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Bid of ${"%.2f".format(bidAmount)} USDT placed!"
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Bid failed"
            }
        }
    }

    fun toggleListing(nft: NftItem, @Suppress("UNUSED_PARAMETER") newPrice: Double, listed: Boolean) {
        if (!checkAllowed(masterSettings.value.tradingEnabled, "NFT Listing")) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) {
                repository!!.toggleNftListing(nft, nft.priceCrypto, listed)
            } else {
                localStore.toggleNftListing(currentUserId, nft, nft.priceCrypto, listed)
            }
            result.onSuccess {
                _statusMessage.value = if (listed) "Listed ${nft.title} at ${"%,.2f".format(nft.priceCrypto)} USDT" else "Removed ${nft.title} from sale"
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
            _isBusy.value = false
        }
    }

    fun sellOwnedNft(profile: UserProfile, nft: NftItem) {
        if (!checkAllowed(masterSettings.value.tradingEnabled, "NFT Sales")) return
        viewModelScope.launch {
            _isBusy.value = true
            val feePct = platformConfig.value.commissionPercent
            val eligibleReserve = vaultFeaturesStore.findEligible24hReservation(
                userId = currentUserId,
                nftId = nft.id,
                nftTitle = nft.title
            )
            val profitPct = if (eligibleReserve != null) {
                masterSettings.value.reserve24hSellProfitPercent.coerceIn(0.0, 100.0)
            } else {
                0.0
            }
            val result = if (isCloudBacked) {
                repository!!.sellOwnedNft(profile, nft, nft.priceCrypto, feePct, profitPct)
            } else {
                localStore.sellOwnedNft(currentUserId, profile, nft, nft.priceCrypto, feePct, profitPct)
            }
            result.onSuccess { (totalCredited, profitBonusUsdt) ->
                if (eligibleReserve != null && profitBonusUsdt > 0.0) {
                    vaultFeaturesStore.markReservationSoldWithProfit(
                        userId = currentUserId,
                        reservationId = eligibleReserve.id,
                        profitPercent = profitPct,
                        profitUsdt = profitBonusUsdt
                    )
                    _statusMessage.value =
                        "Sold ${nft.title}! +${"%,.2f".format(totalCredited)} USDT (includes +${"%,.2f".format(profitBonusUsdt)} USDT • ${"%.1f".format(profitPct)}% 24H Reserve Profit) added to Withdrawable Earnings!"
                } else {
                    _statusMessage.value = "Sold ${nft.title}! +${"%,.2f".format(totalCredited)} USDT added to Withdrawable Earnings."
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Sale failed"
            }
            _isBusy.value = false
        }
    }

    fun sendCrypto(
        profile: UserProfile,
        recipientAddress: String,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        chain: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!checkAllowed(masterSettings.value.withdrawalsEnabled, "USDT Transfers")) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) {
                repository!!.sendCrypto(profile, recipientAddress, "USDT", amount, chain)
            } else {
                localStore.sendCrypto(currentUserId, profile, recipientAddress, "USDT", amount, chain)
            }
            result.onSuccess {
                _statusMessage.value = "Sent ${"%.2f".format(amount)} USDT to ${recipientAddress.take(10)}..."
                onSuccess()
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Transfer failed" }
            _isBusy.value = false
        }
    }

    fun depositFunds(
        profile: UserProfile,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        sourceMethod: String,
        chain: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!checkAllowed(masterSettings.value.depositsEnabled, "USDT Deposits")) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) {
                repository!!.depositFunds(profile, "USDT", amount, sourceMethod, chain)
            } else {
                localStore.depositFunds(currentUserId, profile, "USDT", amount, sourceMethod, chain)
            }
            result.onSuccess {
                _statusMessage.value = "Deposit request submitted (${"%,.2f".format(amount)} USDT • $chain). Admin will verify & credit your wallet."
                onSuccess()
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Deposit request failed" }
            _isBusy.value = false
        }
    }

    fun withdrawFunds(
        profile: UserProfile,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        destination: String,
        chain: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!checkAllowed(masterSettings.value.withdrawalsEnabled, "USDT Withdrawals")) return
        viewModelScope.launch {
            _isBusy.value = true
            val cfg = masterSettings.value
            val result = if (isCloudBacked) {
                repository!!.withdrawFunds(
                    profile = profile,
                    symbol = "USDT",
                    amount = amount,
                    destination = destination,
                    chain = chain,
                    minWithdrawalUsdt = cfg.minWithdrawalUsdt,
                    withdrawalFeeUsdt = cfg.withdrawalFeeUsdt
                )
            } else {
                localStore.withdrawFunds(
                    uid = currentUserId,
                    profile = profile,
                    symbol = "USDT",
                    amount = amount,
                    destination = destination,
                    chain = chain,
                    minWithdrawalUsdt = cfg.minWithdrawalUsdt,
                    withdrawalFeeUsdt = cfg.withdrawalFeeUsdt
                )
            }
            result.onSuccess {
                _statusMessage.value = "USDT withdrawal processed: ${"%,.2f".format(amount)} USDT to ${destination.take(14)}"
                onSuccess()
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Withdrawal failed" }
            _isBusy.value = false
        }
    }

    fun connectWeb3Wallet(provider: String, customAddress: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) {
                repository!!.connectWeb3Wallet(provider, customAddress)
            } else {
                localStore.connectWeb3Wallet(currentUserId, provider, customAddress)
            }
            result.onSuccess { _statusMessage.value = "Connected to $provider" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Wallet connection failed" }
            _isBusy.value = false
        }
    }

    fun updateSecuritySettings(biometricEnabled: Boolean, newPin: String?) {
        viewModelScope.launch {
            val result = if (isCloudBacked) {
                repository!!.updateSecuritySettings(biometricEnabled, newPin)
            } else {
                localStore.updateSecuritySettings(currentUserId, biometricEnabled, newPin)
            }
            result.onSuccess {
                _statusMessage.value = if (newPin != null) "6-digit Transaction PIN updated" else "Security settings saved"
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update security" }
        }
    }

    fun updateUserProfile(
        displayName: String,
        username: String?,
        phoneNumber: String?,
        countryCode: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (isCloudBacked) {
                repository!!.updateUserProfile(displayName, username, phoneNumber, countryCode)
            } else {
                localStore.updateUserProfile(currentUserId, displayName, username, phoneNumber, countryCode)
            }
            result.onSuccess {
                _statusMessage.value = "Profile updated successfully"
                onSuccess()
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update profile"
            }
            _isBusy.value = false
        }
    }

    fun claimDailyCheckIn(profile: UserProfile) {
        viewModelScope.launch {
            val base = platformConfig.value.dailyCheckInPoints
            val result = if (isCloudBacked) {
                repository!!.claimDailyCheckIn(profile, base)
            } else {
                localStore.claimDailyCheckIn(currentUserId, profile, base)
            }
            result.onSuccess { _statusMessage.value = "Daily check-in claimed!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Already claimed today" }
        }
    }

    fun applyReferralCode(profile: UserProfile, code: String) {
        if (!checkAllowed(masterSettings.value.referralsEnabled, "Referral Program")) return
        viewModelScope.launch {
            val bonus = platformConfig.value.referralBonusPoints
            val cfg = masterSettings.value
            val result = if (isCloudBacked) {
                repository!!.applyReferralCode(profile, code, bonus, cfg.referralWelcomeBonusUsdt)
            } else {
                localStore.applyReferralCode(
                    uid = currentUserId,
                    profile = profile,
                    code = code,
                    bonusPoints = bonus,
                    welcomeBonusUsdt = cfg.referralWelcomeBonusUsdt,
                    referrerBonusUsdt = cfg.referrerInviteBonusUsdt
                )
            }
            result.onSuccess { _statusMessage.value = "Referral linked! Welcome USDT bonus credited" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Referral failed" }
        }
    }

    fun redeemReward(profile: UserProfile, reward: RewardOption) {
        viewModelScope.launch {
            val result = if (isCloudBacked) {
                repository!!.redeemReward(profile, reward)
            } else {
                localStore.redeemReward(currentUserId, profile, reward)
            }
            result.onSuccess { code -> _statusMessage.value = "Redeemed! Voucher: $code" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Redemption failed" }
        }
    }

    fun addPriceAlert(collectionName: String, targetFloorEth: Double, condition: String) {
        viewModelScope.launch {
            val result = if (isCloudBacked) {
                repository!!.addPriceAlert(collectionName, targetFloorEth, condition)
            } else {
                localStore.addPriceAlert(currentUserId, collectionName, targetFloorEth, condition)
            }
            result.onSuccess { _statusMessage.value = "Price alert set for $collectionName" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to create alert" }
        }
    }

    fun togglePriceAlert(alert: PriceAlert, active: Boolean) {
        viewModelScope.launch {
            val result = if (isCloudBacked) {
                repository!!.togglePriceAlert(alert, active)
            } else {
                localStore.togglePriceAlert(alert.id, active)
            }
            result.onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update alert" }
        }
    }

    fun deletePriceAlert(alertId: String) {
        viewModelScope.launch {
            val result = if (isCloudBacked) {
                repository!!.deletePriceAlert(alertId)
            } else {
                localStore.deletePriceAlert(alertId)
            }
            result.onSuccess { _statusMessage.value = "Price alert removed" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete alert" }
        }
    }

    fun reserveNft(profile: UserProfile, nft: NftItem, @Suppress("UNUSED_PARAMETER") offerPriceCrypto: Double) {
        if (!checkAllowed(masterSettings.value.reservesEnabled, "NFT Reserves")) return
        val lockedPrice = nft.priceCrypto
        viewModelScope.launch {
            _isBusy.value = true
            vaultFeaturesStore.createReservation(currentUserId, nft, lockedPrice)
                .onSuccess {
                    _statusMessage.value = "Reserved ${nft.title} at ${"%,.2f".format(lockedPrice)} USDT"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Reservation failed" }
            _isBusy.value = false
        }
    }

    fun completeReservation(profile: UserProfile, reservation: NftReservation, matchingNft: NftItem?) {
        if (!checkAllowed(masterSettings.value.tradingEnabled && masterSettings.value.reservesEnabled, "NFT Settlement")) return
        viewModelScope.launch {
            _isBusy.value = true
            val targetNft = matchingNft ?: NftItem(
                id = reservation.nftId,
                title = reservation.nftTitle,
                collectionName = reservation.collectionName,
                mediaResKey = reservation.mediaResKey,
                blockchain = reservation.blockchain,
                currencySymbol = "USDT",
                priceCrypto = reservation.reservedPrice,
                listed = true
            )
            val authoritativePrice = matchingNft?.priceCrypto ?: reservation.reservedPrice
            val result = if (isCloudBacked) {
                repository!!.buyNft(profile, targetNft.copy(priceCrypto = authoritativePrice))
            } else {
                localStore.buyNft(currentUserId, profile, targetNft.copy(priceCrypto = authoritativePrice))
            }
            result.onSuccess {
                vaultFeaturesStore.updateReservationStatus(currentUserId, reservation.id, "COMPLETED")
                _statusMessage.value = "Reservation settled! ${reservation.nftTitle} is now in your Assets."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Insufficient balance to settle reservation"
            }
            _isBusy.value = false
        }
    }

    fun reserveOwnedNft(profile: UserProfile, nft: NftItem) {
        if (!checkAllowed(masterSettings.value.reservesEnabled, "NFT Reserves")) return
        viewModelScope.launch {
            _isBusy.value = true
            val profitPct = masterSettings.value.reserve24hSellProfitPercent.coerceIn(0.0, 100.0)
            vaultFeaturesStore.createOwnedNftReservation(currentUserId, nft)
                .onSuccess {
                    _statusMessage.value =
                        "Reserved ${nft.title} for 24H Profit! Sell within 24 hours to earn +${"%.1f".format(profitPct)}% extra USDT profit."
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Unable to reserve NFT" }
            _isBusy.value = false
        }
    }

    fun sellReservedOwnedNft(profile: UserProfile, @Suppress("UNUSED_PARAMETER") reservation: NftReservation, ownedNft: NftItem?) {
        if (ownedNft == null) {
            _statusMessage.value = "Owned NFT not found in your wallet."
            return
        }
        sellOwnedNft(profile, ownedNft)
    }

    fun cancelReservation(reservationId: String) {
        viewModelScope.launch {
            vaultFeaturesStore.updateReservationStatus(currentUserId, reservationId, "CANCELLED")
                .onSuccess { _statusMessage.value = "Reservation cancelled" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Unable to cancel reservation" }
        }
    }

    fun stakeInPool(
        profile: UserProfile,
        pool: StakePool,
        assetType: String,
        assetLabel: String,
        novaAmount: Long,
        durationDays: Int = pool.durationDays
    ) {
        if (!checkAllowed(masterSettings.value.vaultsEnabled, "NFT Vaults")) return
        viewModelScope.launch {
            _isBusy.value = true
            val safeDays = durationDays.coerceAtLeast(1)
            vaultFeaturesStore.createStake(currentUserId, pool, assetType, assetLabel, novaAmount, safeDays)
                .onSuccess {
                    _statusMessage.value = "Staked $assetLabel in ${pool.name} for $safeDays day(s) (Unlimited Staking)"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Staking failed" }
            _isBusy.value = false
        }
    }

    fun claimStakeLoyaltyPoints(profile: UserProfile, stakeId: String) {
        viewModelScope.launch {
            vaultFeaturesStore.claimStakeLoyaltyReward(currentUserId, stakeId)
                .onSuccess { bonus ->
                    if (!isCloudBacked) {
                        localStore.adminAdjustUserPoints(currentUserId, profile.novaPoints + bonus)
                    }
                    _statusMessage.value = "Vault reward updated!"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Unable to claim rewards" }
        }
    }

    fun unstakeFromPool(profile: UserProfile, stakeId: String) {
        viewModelScope.launch {
            vaultFeaturesStore.unstake(currentUserId, stakeId)
                .onSuccess { unstaked ->
                    if (unstaked.assetType == "NOVA" && unstaked.stakedNovaAmount > 0L && !isCloudBacked) {
                        localStore.adminAdjustUserPoints(currentUserId, profile.novaPoints + unstaked.stakedNovaAmount)
                    }
                    _statusMessage.value = "Unstaked ${unstaked.assetLabel} with zero lock fee"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Unstake failed" }
        }
    }

    private companion object {
        const val TAG = "NovaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
