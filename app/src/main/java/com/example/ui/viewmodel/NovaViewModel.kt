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
import com.example.data.model.ReferralChainMember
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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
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

    @OptIn(ExperimentalCoroutinesApi::class)
    val referralChainMembers: StateFlow<List<ReferralChainMember>> =
        userProfileState
            .map { state -> (state as? UiState.Success)?.data?.referralCode?.trim()?.uppercase().orEmpty() }
            .distinctUntilChanged()
            .flatMapLatest { code ->
                if (code.isBlank()) {
                    flowOf(emptyList())
                } else if (isCloudBacked && repository != null) {
                    repository.observeReferralChainMembers(code)
                } else {
                    localStore.observeReferralChainMembers(code)
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    private val processingAutoSellStakeIds = mutableSetOf<String>()

    init {
        startAutoSellMaturityWatcher()
    }

    private fun startAutoSellMaturityWatcher() {
        val maturityTicker: Flow<Long> = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(30_000L)
            }
        }
        viewModelScope.launch {
            combine(
                userProfileState,
                ownedNftsState,
                activeStakes,
                maturityTicker
            ) { profileUi, ownedUi, stakes, nowMillis ->
                val profile = (profileUi as? UiState.Success)?.data
                val owned = (ownedUi as? UiState.Success)?.data
                if (profile != null && owned != null) {
                    val matured = stakes.filter { it.isAutoSellNftStake() && it.isMatured(nowMillis) }
                    Triple(profile, owned, matured)
                } else {
                    null
                }
            }.collect { payload ->
                if (payload == null) return@collect
                val (profile, ownedNfts, maturedStakes) = payload
                maturedStakes.forEach { stake ->
                    settleMaturedNftStake(profile, stake, ownedNfts)
                }
            }
        }
    }

    private suspend fun settleMaturedNftStake(
        profile: UserProfile,
        stake: ActiveStake,
        ownedNfts: List<NftItem>
    ) {
        if (stake.id in processingAutoSellStakeIds) return
        val freshStake = vaultFeaturesStore.findActiveStake(currentUserId, stake.id) ?: return
        val now = System.currentTimeMillis()
        if (!freshStake.isAutoSellNftStake() || !freshStake.isMatured(now)) return

        processingAutoSellStakeIds.add(freshStake.id)
        try {
            val unclaimedDays = freshStake.claimableDays(now)
            val unclaimedYield = freshStake.claimableUsdt(now)
            val targetNft = ownedNfts.firstOrNull { nft ->
                (freshStake.nftId.isNotBlank() && nft.id == freshStake.nftId) ||
                    freshStake.assetLabel.equals("NFT: ${nft.title}", ignoreCase = true)
            }

            if (targetNft != null) {
                val saleResult = if (isCloudBacked) {
                    repository!!.autoSellStakedNft(
                        profile = profile,
                        nft = targetNft,
                        unclaimedYieldUsdt = unclaimedYield,
                        unclaimedDays = unclaimedDays,
                        poolName = freshStake.poolName,
                        durationDays = freshStake.durationDays
                    )
                } else {
                    localStore.autoSellStakedNft(
                        uid = currentUserId,
                        nft = targetNft,
                        unclaimedYieldUsdt = unclaimedYield,
                        unclaimedDays = unclaimedDays,
                        poolName = freshStake.poolName,
                        durationDays = freshStake.durationDays
                    )
                }
                saleResult.onSuccess { (totalCredited, nftSaleAmount) ->
                    vaultFeaturesStore.markStakeAutoSold(
                        userId = currentUserId,
                        stakeId = freshStake.id,
                        autoSoldAmountUsdt = totalCredited,
                        unclaimedDaysCredited = unclaimedDays,
                        unclaimedUsdtCredited = unclaimedYield,
                        nowMillis = now
                    )
                    _statusMessage.value =
                        "${freshStake.durationDays}-Day Stake Complete! ${targetNft.title} auto-sold (${"%,.2f".format(nftSaleAmount)} USDT) & +${"%,.2f".format(totalCredited)} USDT credited to your wallet!"
                }.onFailure { err ->
                    Log.w(TAG, "Auto-sell failed for stake ${freshStake.id}: ${err.message}")
                }
            } else {
                // NFT was already transferred/sold earlier; settle any remaining unclaimed yield and close stake cleanly
                if (unclaimedYield > 0.0) {
                    val title = "${freshStake.durationDays}D Stake Final Yield (${unclaimedDays}d)"
                    val creditRes = if (isCloudBacked) {
                        repository!!.creditStakingDailyReward(profile, unclaimedYield, title, freshStake.poolName)
                    } else {
                        localStore.creditStakingDailyReward(currentUserId, unclaimedYield, title, freshStake.poolName)
                    }
                    if (creditRes.isSuccess) {
                        vaultFeaturesStore.markStakeAutoSold(
                            userId = currentUserId,
                            stakeId = freshStake.id,
                            autoSoldAmountUsdt = unclaimedYield,
                            unclaimedDaysCredited = unclaimedDays,
                            unclaimedUsdtCredited = unclaimedYield,
                            nowMillis = now
                        )
                        _statusMessage.value =
                            "${freshStake.durationDays}-Day Stake matured! Final +${"%,.2f".format(unclaimedYield)} USDT credited to your wallet."
                    }
                } else {
                    vaultFeaturesStore.markStakeAutoSold(
                        userId = currentUserId,
                        stakeId = freshStake.id,
                        autoSoldAmountUsdt = 0.0,
                        unclaimedDaysCredited = 0,
                        unclaimedUsdtCredited = 0.0,
                        nowMillis = now
                    )
                }
            }
        } finally {
            processingAutoSellStakeIds.remove(freshStake.id)
        }
    }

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

    val lastReserveAtMillis: StateFlow<Long> = combine(
        vaultFeaturesStore.lastReserveByUser,
        reservations,
        transactionsState
    ) { reserveMap, resList, txState ->
        val localMapMs = reserveMap[currentUserId] ?: 0L
        val localResMs = resList
            .filter { it.status != "CANCELLED" }
            .maxOfOrNull { it.createdAtMillis } ?: 0L
        val txMs = (txState as? UiState.Success)?.data
            ?.filter {
                it.txType == "PURCHASE" && (
                    it.title.startsWith("Instant Reserve:", ignoreCase = true) ||
                        it.counterpartyAddress.equals("LunaNFT Instant Reserve", ignoreCase = true)
                    )
            }
            ?.mapNotNull { it.createdAt?.toDate()?.time }
            ?.maxOrNull() ?: 0L
        maxOf(localMapMs, localResMs, txMs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0L)

    val lastSellAtMillis: StateFlow<Long> = combine(
        vaultFeaturesStore.lastSellByUser,
        transactionsState
    ) { sellMap, txState ->
        val localMs = sellMap[currentUserId] ?: 0L
        val txMs = (txState as? UiState.Success)?.data
            ?.filter { it.txType == "SALE" && !it.title.contains("Auto-Sold", ignoreCase = true) }
            ?.mapNotNull { it.createdAt?.toDate()?.time }
            ?.maxOrNull() ?: 0L
        maxOf(localMs, txMs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0L)

    private fun remainingReserveCooldownMillisNow(): Long {
        val nowMillis = System.currentTimeMillis()
        val storeMs = vaultFeaturesStore.remainingDailyReserveCooldownMillis(currentUserId, nowMillis)
        val syncedLastMs = lastReserveAtMillis.value
        val syncedMs = if (syncedLastMs > 0L) {
            (NftReservation.WINDOW_24H_MILLIS - (nowMillis - syncedLastMs).coerceAtLeast(0L)).coerceAtLeast(0L)
        } else 0L
        return maxOf(storeMs, syncedMs)
    }

    private fun remainingSellCooldownMillisNow(): Long {
        val nowMillis = System.currentTimeMillis()
        val storeMs = vaultFeaturesStore.remainingDailySellCooldownMillis(currentUserId, nowMillis)
        val syncedLastMs = lastSellAtMillis.value
        val syncedMs = if (syncedLastMs > 0L) {
            (NftReservation.WINDOW_24H_MILLIS - (nowMillis - syncedLastMs).coerceAtLeast(0L)).coerceAtLeast(0L)
        } else 0L
        return maxOf(storeMs, syncedMs)
    }

    private fun hasActive24hReserveInTransactions(nft: NftItem): Boolean {
        val nowMillis = System.currentTimeMillis()
        val txs = (transactionsState.value as? UiState.Success)?.data ?: return false
        return txs.any { tx ->
            val isReserveTx = tx.txType == "PURCHASE" && (
                tx.title.startsWith("Instant Reserve:", ignoreCase = true) ||
                    tx.counterpartyAddress.equals("LunaNFT Instant Reserve", ignoreCase = true)
                )
            if (!isReserveTx) return@any false
            val matchesNft = (tx.nftId != null && tx.nftId == nft.id) ||
                tx.title.equals("Instant Reserve: ${nft.title}", ignoreCase = true)
            if (!matchesNft) return@any false
            val ts = tx.createdAt?.toDate()?.time ?: return@any false
            (nowMillis - ts).coerceAtLeast(0L) <= NftReservation.WINDOW_24H_MILLIS
        }
    }

    fun sellOwnedNft(profile: UserProfile, nft: NftItem) {
        if (!checkAllowed(masterSettings.value.tradingEnabled, "Sell NFT")) return
        if (vaultFeaturesStore.isNftActivelyStaked(currentUserId, nft.id, nft.title)) {
            _statusMessage.value =
                "${nft.title} is currently staked and will automatically sell to your wallet after 30 days. Unstake first to sell manually."
            return
        }
        val cooldownMs = remainingSellCooldownMillisNow()
        if (cooldownMs > 0L) {
            _statusMessage.value =
                "24-hour Sell limit: You can sell 1 NFT every 24 hours. Please wait ${vaultFeaturesStore.formatCooldown(cooldownMs)}."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val eligibleReserve = vaultFeaturesStore.findEligible24hReservation(
                userId = currentUserId,
                nftId = nft.id,
                nftTitle = nft.title
            )
            val profitPct = if (masterSettings.value.reservesEnabled) {
                masterSettings.value.reserve24hSellProfitPercent.coerceIn(0.0, 100.0)
            } else {
                0.0
            }
            val feePct = if (profitPct > 0.0) 0.0 else platformConfig.value.commissionPercent
            val result = if (isCloudBacked) {
                repository!!.sellOwnedNft(profile, nft, nft.priceCrypto, feePct, profitPct)
            } else {
                localStore.sellOwnedNft(currentUserId, profile, nft, nft.priceCrypto, feePct, profitPct)
            }
            result.onSuccess { (principalReturnedUsdt, profitBonusUsdt) ->
                vaultFeaturesStore.recordDailyNftSale(currentUserId)
                if (eligibleReserve != null) {
                    vaultFeaturesStore.markReservationSoldWithProfit(
                        userId = currentUserId,
                        reservationId = eligibleReserve.id,
                        profitPercent = profitPct,
                        profitUsdt = profitBonusUsdt
                    )
                }
                _statusMessage.value = if (profitBonusUsdt > 0.0) {
                    "Sold ${nft.title} instantly! +${"%,.2f".format(profitBonusUsdt)} USDT (+${"%.1f".format(profitPct)}%) added to Earnings Wallet & ${"%,.2f".format(principalReturnedUsdt)} USDT returned to Main Wallet."
                } else {
                    "Sold ${nft.title} instantly! ${"%,.2f".format(principalReturnedUsdt)} USDT returned to Main Wallet. Next sell in 24H."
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
                _statusMessage.value = "Transfer request submitted (${"%,.2f".format(amount)} USDT to ${recipientAddress.trim().take(24)}). Waiting for Admin approval."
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
            val platformAddr = platformUsdtAddress.value
            val autoCredit = masterSettings.value.autoCreditVerifiedDeposits
            val result = if (isCloudBacked) {
                repository!!.depositFunds(
                    profile = profile,
                    symbol = "USDT",
                    amount = amount,
                    sourceMethod = sourceMethod,
                    chain = chain,
                    platformDepositAddress = platformAddr,
                    autoCreditEnabled = autoCredit
                )
            } else {
                val verifiedAmt = if (autoCredit && platformAddr.length >= 16 && com.example.data.remote.UsdtBlockchainVerifier.looksLikeTxHash(sourceMethod)) {
                    (com.example.data.remote.UsdtBlockchainVerifier.verifyUsdtTransfer(sourceMethod, platformAddr, chain)
                        as? com.example.data.remote.UsdtVerificationResult.Verified)?.transfer?.amountUsdt
                } else null
                localStore.depositFunds(
                    uid = currentUserId,
                    profile = profile,
                    symbol = "USDT",
                    amount = amount,
                    sourceMethod = sourceMethod,
                    chain = chain,
                    verifiedAmountUsdt = verifiedAmt
                )
            }
            result.onSuccess { outcome ->
                _statusMessage.value = outcome.detailMessage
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
            val minReq = maxOf(UserProfile.MIN_EARNINGS_WITHDRAW_USDT, masterSettings.value.minWithdrawalUsdt)
            val feePercent = masterSettings.value.withdrawalFeePercent.coerceIn(0.0, 50.0)
            val feeUsdt = UserProfile.calculateWithdrawalFeeUsdt(amount, feePercent)
            val netPayoutUsdt = (amount - feeUsdt).coerceAtLeast(0.0)
            val result = if (isCloudBacked) {
                repository!!.withdrawFunds(
                    profile = profile,
                    symbol = "USDT",
                    amount = amount,
                    destination = destination,
                    chain = chain,
                    minWithdrawalUsdt = minReq,
                    withdrawalFeePercent = feePercent
                )
            } else {
                localStore.withdrawFunds(
                    uid = currentUserId,
                    profile = profile,
                    symbol = "USDT",
                    amount = amount,
                    destination = destination,
                    chain = chain,
                    minWithdrawalUsdt = minReq,
                    withdrawalFeePercent = feePercent
                )
            }
            result.onSuccess {
                _statusMessage.value = "Earnings withdrawal submitted (${"%,.2f".format(amount)} USDT • ${UserProfile.formatFeePercent(feePercent)} fee: ${"%,.2f".format(feeUsdt)} USDT • Net: ${"%,.2f".format(netPayoutUsdt)} USDT). Place next withdrawal after this succeeds."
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
            val cfg = masterSettings.value
            val result = if (isCloudBacked) {
                repository!!.applyReferralCode(profile, code, 0L, cfg.referralWelcomeBonusUsdt)
            } else {
                localStore.applyReferralCode(
                    uid = currentUserId,
                    profile = profile,
                    code = code,
                    bonusPoints = 0L,
                    welcomeBonusUsdt = cfg.referralWelcomeBonusUsdt,
                    referrerBonusUsdt = cfg.referrerInviteBonusUsdt
                )
            }
            result.onSuccess { creditedNow ->
                _statusMessage.value = if (creditedNow) {
                    "Referral linked! +${"%.0f".format(cfg.referralWelcomeBonusUsdt)} USDT bonus credited to your Earnings Wallet."
                } else {
                    "Referral linked! Deposit 100+ USDT to unlock +${"%.0f".format(cfg.referralWelcomeBonusUsdt)} USDT in your Earnings Wallet."
                }
            }.onFailure { _statusMessage.value = it.localizedMessage ?: "Referral failed" }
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
        if (!checkAllowed(masterSettings.value.tradingEnabled && masterSettings.value.reservesEnabled, "Reserve NFT")) return
        val cooldownMs = remainingReserveCooldownMillisNow()
        if (cooldownMs > 0L) {
            _statusMessage.value =
                "24-hour Reserve limit: You can reserve 1 NFT every 24 hours. Please wait ${vaultFeaturesStore.formatCooldown(cooldownMs)}."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val profitPct = masterSettings.value.reserve24hSellProfitPercent.coerceIn(0.0, 100.0)
            val result = if (isCloudBacked) {
                repository!!.instantReserveDrop(profile, nft)
            } else {
                localStore.instantReserveDrop(currentUserId, profile, nft)
            }
            result.onSuccess { ownedNftId ->
                vaultFeaturesStore.recordInstantDropReserve(
                    userId = currentUserId,
                    nft = nft,
                    ownedNftId = ownedNftId
                )
                _statusMessage.value =
                    "Reserved ${nft.title} instantly! Added to My NFTs — sell anytime at your choice for +${"%.1f".format(profitPct)}% profit. Next reserve in 24H."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Instant Reserve failed"
            }
            _isBusy.value = false
        }
    }

    fun completeReservation(profile: UserProfile, reservation: NftReservation, matchingNft: NftItem?) {
        if (!checkAllowed(masterSettings.value.tradingEnabled && masterSettings.value.reservesEnabled, "Reserve NFT")) return
        val cooldownMs = remainingReserveCooldownMillisNow()
        if (cooldownMs > 0L) {
            _statusMessage.value =
                "24-hour Reserve limit: You can reserve 1 NFT every 24 hours. Please wait ${vaultFeaturesStore.formatCooldown(cooldownMs)}."
            return
        }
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
            val profitPct = masterSettings.value.reserve24hSellProfitPercent.coerceIn(0.0, 100.0)
            val result = if (isCloudBacked) {
                repository!!.instantReserveDrop(profile, targetNft.copy(priceCrypto = authoritativePrice))
            } else {
                localStore.instantReserveDrop(currentUserId, profile, targetNft.copy(priceCrypto = authoritativePrice))
            }
            result.onSuccess { ownedNftId ->
                vaultFeaturesStore.updateReservationStatus(currentUserId, reservation.id, "COMPLETED")
                vaultFeaturesStore.recordInstantDropReserve(
                    userId = currentUserId,
                    nft = targetNft.copy(priceCrypto = authoritativePrice),
                    ownedNftId = ownedNftId
                )
                _statusMessage.value =
                    "Reserve completed! ${targetNft.title} is now in My NFTs — tap Sell whenever you wish for +${"%.1f".format(profitPct)}% profit."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Insufficient Main Wallet USDT to complete reserve"
            }
            _isBusy.value = false
        }
    }

    fun reserveOwnedNft(profile: UserProfile, nft: NftItem) {
        if (!checkAllowed(masterSettings.value.reservesEnabled, "Reserve NFT")) return
        if (vaultFeaturesStore.findEligible24hReservation(currentUserId, nft.id, nft.title) != null ||
            hasActive24hReserveInTransactions(nft)
        ) {
            _statusMessage.value = "${nft.title} is already reserved! Tap Sell whenever you wish."
            return
        }
        val cooldownMs = remainingReserveCooldownMillisNow()
        if (cooldownMs > 0L) {
            _statusMessage.value =
                "24-hour Reserve limit: You can reserve 1 NFT every 24 hours. Please wait ${vaultFeaturesStore.formatCooldown(cooldownMs)}."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val profitPct = masterSettings.value.reserve24hSellProfitPercent.coerceIn(0.0, 100.0)
            val result = if (isCloudBacked) {
                repository!!.instantReserveOwnedNft(profile, nft)
            } else {
                localStore.instantReserveOwnedNft(currentUserId, profile, nft)
            }
            result.onSuccess {
                vaultFeaturesStore.createOwnedNftReservation(currentUserId, nft)
                vaultFeaturesStore.recordDailyReserve(currentUserId)
                _statusMessage.value =
                    "Reserved ${nft.title} instantly! Tap Sell whenever you choose for +${"%.1f".format(profitPct)}% profit. Next reserve in 24H."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Reserve failed"
            }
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
        durationDays: Int = pool.durationDays,
        stakedValueUsdt: Double = 0.0,
        nftId: String = ""
    ) {
        if (!checkAllowed(masterSettings.value.vaultsEnabled, "NFT Vaults")) return
        viewModelScope.launch {
            _isBusy.value = true
            val safeDays = durationDays.coerceAtLeast(1)
            val dailyPct = if (safeDays >= 30 && stakedValueUsdt > 0.0) {
                masterSettings.value.stake30dDailyYieldPercent.coerceIn(0.0, 50.0)
            } else {
                0.0
            }

            // If staking directly from USDT wallet balance, debit wallet first
            if (assetType == "USDT" && stakedValueUsdt > 0.0) {
                val debitResult = if (isCloudBacked) {
                    repository!!.debitUsdtForStake(profile, stakedValueUsdt, pool.name, safeDays)
                } else {
                    localStore.debitUsdtForStake(currentUserId, profile, stakedValueUsdt, pool.name, safeDays)
                }
                if (debitResult.isFailure) {
                    _statusMessage.value = debitResult.exceptionOrNull()?.localizedMessage ?: "Insufficient USDT balance to stake"
                    _isBusy.value = false
                    return@launch
                }
            }

            vaultFeaturesStore.createStake(
                userId = currentUserId,
                pool = pool,
                assetType = assetType,
                assetLabel = assetLabel,
                stakedNovaAmount = novaAmount,
                customDurationDays = safeDays,
                stakedValueUsdt = stakedValueUsdt,
                dailyYieldPercent = dailyPct,
                nftId = nftId
            ).onSuccess { created ->
                if (created.isAutoSellNftStake() && created.dailyYieldPercent > 0.0) {
                    _statusMessage.value =
                        "Staked $assetLabel for $safeDays days! Earning +${"%.1f".format(created.dailyYieldPercent)}%/day & auto-sells to your wallet after $safeDays days."
                } else if (created.dailyYieldPercent > 0.0 && created.dailyYieldUsdt() > 0.0) {
                    _statusMessage.value =
                        "Staked $assetLabel for $safeDays days! Earning +${"%.1f".format(created.dailyYieldPercent)}%/day (+${"%,.2f".format(created.dailyYieldUsdt())} USDT/day)."
                } else {
                    _statusMessage.value = "Staked $assetLabel in ${pool.name} for $safeDays day(s)."
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Staking failed"
            }
            _isBusy.value = false
        }
    }

    fun claimStakeLoyaltyPoints(profile: UserProfile, stakeId: String) {
        viewModelScope.launch {
            val stake = vaultFeaturesStore.findActiveStake(currentUserId, stakeId)
            if (stake == null) {
                _statusMessage.value = "Active stake not found."
                return@launch
            }
            if (stake.dailyYieldPercent > 0.0 && stake.stakedValueUsdt > 0.0) {
                val daysReady = stake.claimableDays()
                val claimUsdt = stake.claimableUsdt()
                if (daysReady <= 0 || claimUsdt <= 0.0) {
                    val waitMs = stake.nextClaimRemainingMillis()
                    _statusMessage.value = if (stake.daysClaimed >= stake.durationDays) {
                        "All ${stake.durationDays} daily rewards already claimed!"
                    } else {
                        "Next ${"%.1f".format(stake.dailyYieldPercent)}% USDT reward unlocks in ${vaultFeaturesStore.formatCooldown(waitMs)}."
                    }
                    return@launch
                }
                _isBusy.value = true
                val title = "30D Stake Daily Yield (${"%.1f".format(stake.dailyYieldPercent)}%/day • ${daysReady}d)"
                val creditRes = if (isCloudBacked) {
                    repository!!.creditStakingDailyReward(profile, claimUsdt, title, stake.poolName)
                } else {
                    localStore.creditStakingDailyReward(currentUserId, claimUsdt, title, stake.poolName)
                }
                creditRes.onSuccess {
                    vaultFeaturesStore.recordStakeDailyUsdtClaim(currentUserId, stakeId, daysReady, claimUsdt)
                    _statusMessage.value =
                        "Claimed +${"%,.2f".format(claimUsdt)} USDT (${daysReady}d × ${"%.1f".format(stake.dailyYieldPercent)}%/day) to Withdrawable Earnings!"
                }.onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to claim daily staking reward"
                }
                _isBusy.value = false
            } else {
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
    }

    fun unstakeFromPool(profile: UserProfile, stakeId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val existing = vaultFeaturesStore.findActiveStake(currentUserId, stakeId)
            val unclaimedUsdt = existing?.claimableUsdt() ?: 0.0
            vaultFeaturesStore.unstake(currentUserId, stakeId)
                .onSuccess { unstaked ->
                    val principalReturn = if (unstaked.assetType == "USDT") unstaked.stakedValueUsdt else 0.0
                    val totalReturn = principalReturn + unclaimedUsdt
                    if (totalReturn > 0.0) {
                        val returnTitle = if (principalReturn > 0.0) {
                            "Unstaked USDT Principal + Yield (${unstaked.poolName})"
                        } else {
                            "Final Stake Yield (${unstaked.poolName})"
                        }
                        if (isCloudBacked) {
                            repository!!.creditStakingDailyReward(profile, totalReturn, returnTitle, unstaked.poolName)
                        } else {
                            localStore.creditStakingDailyReward(currentUserId, totalReturn, returnTitle, unstaked.poolName)
                        }
                        _statusMessage.value = "Unstaked ${unstaked.assetLabel}! +${"%,.2f".format(totalReturn)} USDT credited to Withdrawable Earnings."
                    } else {
                        if (unstaked.assetType == "NOVA" && unstaked.stakedNovaAmount > 0L && !isCloudBacked) {
                            localStore.adminAdjustUserPoints(currentUserId, profile.novaPoints + unstaked.stakedNovaAmount)
                        }
                        _statusMessage.value = "Unstaked ${unstaked.assetLabel} with zero lock fee"
                    }
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Unstake failed" }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "NovaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
