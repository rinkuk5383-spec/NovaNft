package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.NftFilterState
import com.example.data.model.NftItem
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.PriceAlert
import com.example.data.model.RewardOption
import com.example.data.model.RewardRedemption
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

class NovaViewModel(
    private val repository: NovaRepository,
    val currentUserId: String,
    currentUser: FirebaseUser,
    initialRegistrationDraft: com.example.data.model.RegistrationDraft? = null
) : ViewModel() {

    private val _filterState = MutableStateFlow(NftFilterState())
    val filterState: StateFlow<NftFilterState> = _filterState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    val isAdminUser: Boolean =
        currentUser.email.equals("rinkuk5383@gmail.com", ignoreCase = true) && currentUser.isEmailVerified

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser, initialRegistrationDraft)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to initialize profile" }
        }
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState("profile")

    val publicNftsState: StateFlow<UiState<List<NftItem>>> =
        repository.observePublicNfts()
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
                        val ethEquiv = nft.priceCrypto * NovaCatalog.usdPricePerToken(nft.currencySymbol) /
                            NovaCatalog.usdPricePerToken("ETH")
                        val matchesPrice = ethEquiv <= filter.maxPrice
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
        repository.observeOwnedNfts(currentUserId)
            .toUiState("owned_nfts")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId)
            .toUiState("transactions")

    val priceAlertsState: StateFlow<UiState<List<PriceAlert>>> =
        repository.observePriceAlerts(currentUserId)
            .toUiState("price_alerts")

    val redemptionsState: StateFlow<UiState<List<RewardRedemption>>> =
        repository.observeRedemptions(currentUserId)
            .toUiState("redemptions")

    val platformConfig: StateFlow<PlatformConfig> =
        repository.observePlatformConfig()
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
        repository.observeAnnouncements()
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

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAdminUser) {
            repository.observeAllUsersForAdmin().toUiState("admin_users")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminNftsState: StateFlow<UiState<List<NftItem>>> =
        if (isAdminUser) {
            repository.observeAllNftsForAdmin().toUiState("admin_nfts")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        if (isAdminUser) {
            repository.observeAllTransactionsForAdmin().toUiState("admin_transactions")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val adminAnnouncementsState: StateFlow<UiState<List<PlatformAnnouncement>>> =
        if (isAdminUser) {
            repository.observeAllAnnouncementsForAdmin().toUiState("admin_announcements")
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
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

    fun updateFilters(
        blockchain: String,
        rarity: String,
        listingType: String,
        maxPrice: Double
    ) {
        _filterState.update {
            it.copy(
                blockchain = blockchain,
                rarity = rarity,
                listingType = listingType,
                maxPrice = maxPrice
            )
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
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.mintNft(
                profile = profile,
                title = title,
                description = description,
                collectionName = collectionName,
                category = category,
                rarity = rarity,
                mediaType = mediaType,
                mediaResKey = mediaResKey,
                localMediaUri = localMediaUri,
                blockchain = blockchain,
                listingType = listingType,
                priceCrypto = priceCrypto,
                royaltyPercent = royaltyPercent,
                traits = traits
            )
            _isBusy.value = false
            result.onSuccess { cid ->
                _statusMessage.value = "Minted! Pinned to $cid (+100 NOVA)"
                onSuccess(cid)
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Minting failed"
            }
        }
    }

    fun buyNft(profile: UserProfile, nft: NftItem, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.buyNft(profile, nft)
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Acquired ${nft.title}! Added to My Collection (+75 NOVA)"
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Purchase failed"
            }
        }
    }

    fun placeBid(profile: UserProfile, nft: NftItem, bidAmount: Double, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.placeBid(profile, nft, bidAmount)
            _isBusy.value = false
            result.onSuccess {
                _statusMessage.value = "Bid of $bidAmount ${nft.currencySymbol} placed! (+25 NOVA)"
                onSuccess()
            }.onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Bid failed"
            }
        }
    }

    fun toggleListing(nft: NftItem, newPrice: Double, listed: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.toggleNftListing(nft, newPrice, listed)
                .onSuccess {
                    _statusMessage.value = if (listed) "Listed ${nft.title} for $newPrice ${nft.currencySymbol}" else "Removed ${nft.title} from sale"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
            _isBusy.value = false
        }
    }

    fun sendCrypto(
        profile: UserProfile,
        recipientAddress: String,
        symbol: String,
        amount: Double,
        chain: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.sendCrypto(profile, recipientAddress, symbol, amount, chain)
                .onSuccess {
                    _statusMessage.value = "Sent $amount $symbol to ${recipientAddress.take(10)}..."
                    onSuccess()
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Transfer failed" }
            _isBusy.value = false
        }
    }

    fun connectWeb3Wallet(provider: String, customAddress: String?) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.connectWeb3Wallet(provider, customAddress)
                .onSuccess { _statusMessage.value = "Connected to $provider" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Wallet connection failed" }
            _isBusy.value = false
        }
    }

    fun updateSecuritySettings(biometricEnabled: Boolean, newPin: String?) {
        viewModelScope.launch {
            repository.updateSecuritySettings(biometricEnabled, newPin)
                .onSuccess {
                    _statusMessage.value = if (newPin != null) "6-digit Transaction PIN updated" else "Security settings saved"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update security" }
        }
    }

    fun claimDailyCheckIn(profile: UserProfile) {
        viewModelScope.launch {
            val base = platformConfig.value.dailyCheckInPoints
            repository.claimDailyCheckIn(profile, base)
                .onSuccess { bonus -> _statusMessage.value = "Daily check-in claimed: +$bonus NOVA!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Already claimed today" }
        }
    }

    fun applyReferralCode(profile: UserProfile, code: String) {
        viewModelScope.launch {
            val bonus = platformConfig.value.referralBonusPoints
            repository.applyReferralCode(profile, code, bonus)
                .onSuccess { _statusMessage.value = "Referral linked! Earned +$bonus NOVA" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Referral failed" }
        }
    }

    fun redeemReward(profile: UserProfile, reward: RewardOption) {
        viewModelScope.launch {
            repository.redeemReward(profile, reward)
                .onSuccess { code -> _statusMessage.value = "Redeemed! Voucher: $code" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Redemption failed" }
        }
    }

    fun addPriceAlert(collectionName: String, targetFloorEth: Double, condition: String) {
        viewModelScope.launch {
            repository.addPriceAlert(collectionName, targetFloorEth, condition)
                .onSuccess { _statusMessage.value = "Price alert set for $collectionName" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to create alert" }
        }
    }

    fun togglePriceAlert(alert: PriceAlert, active: Boolean) {
        viewModelScope.launch {
            repository.togglePriceAlert(alert, active)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update alert" }
        }
    }

    fun deletePriceAlert(alertId: String) {
        viewModelScope.launch {
            repository.deletePriceAlert(alertId)
                .onSuccess { _statusMessage.value = "Price alert removed" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to delete alert" }
        }
    }

    fun adminModerateNft(
        nftId: String,
        verified: Boolean,
        featured: Boolean,
        listed: Boolean,
        visibility: String
    ) {
        viewModelScope.launch {
            repository.adminModerateNft(nftId, verified, featured, listed, visibility)
                .onSuccess { _statusMessage.value = "Updated listing moderation flags" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Admin update denied" }
        }
    }

    fun adminDeleteNft(nftId: String) {
        viewModelScope.launch {
            repository.adminDeleteNft(nftId)
                .onSuccess { _statusMessage.value = "NFT listing removed" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete denied" }
        }
    }

    fun adminAdjustUserPoints(targetUserId: String, newPoints: Long) {
        viewModelScope.launch {
            repository.adminUpdateUserPoints(targetUserId, newPoints)
                .onSuccess { _statusMessage.value = "Updated user NOVA balance to $newPoints" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "User update denied" }
        }
    }

    fun adminUpdatePlatformConfig(
        commissionPercent: Double,
        referralBonusPoints: Long,
        dailyCheckInPoints: Long,
        featuredBannerTitle: String
    ) {
        viewModelScope.launch {
            repository.adminUpdatePlatformConfig(commissionPercent, referralBonusPoints, dailyCheckInPoints, featuredBannerTitle)
                .onSuccess { _statusMessage.value = "Platform rules updated" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Admin update denied" }
        }
    }

    fun adminPublishAnnouncement(title: String, message: String) {
        viewModelScope.launch {
            repository.adminPublishAnnouncement(title, message)
                .onSuccess { _statusMessage.value = "Broadcast sent to marketplace" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Broadcast failed" }
        }
    }

    fun adminToggleAnnouncement(announcementId: String, published: Boolean) {
        viewModelScope.launch {
            repository.adminToggleAnnouncement(announcementId, published)
                .onSuccess {
                    _statusMessage.value = if (published) "Announcement published" else "Announcement hidden"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun adminDeleteAnnouncement(announcementId: String) {
        viewModelScope.launch {
            repository.adminDeleteAnnouncement(announcementId)
                .onSuccess { _statusMessage.value = "Announcement deleted" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    private companion object {
        const val TAG = "NovaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
