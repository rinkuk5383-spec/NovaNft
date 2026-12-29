package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalNovaStore
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.model.ActiveStake
import com.example.data.model.AppInstallRecord
import com.example.data.model.AppMasterSettings
import com.example.data.model.NftGraphOverride
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.VaultNftArtTemplate
import com.example.data.model.WalletTransaction
import com.example.data.remote.NovaRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dedicated ViewModel for the standalone LunaNFT Admin app (AdminActivity).
 * Lives strictly inside the :admin module, completely separated from the Customer App (:app).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: NovaRepository?,
    private val localStore: LocalNovaStore,
    private val vaultFeaturesStore: NovaVaultFeaturesStore,
    val isCloudAdmin: Boolean,
    private val adminActorId: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedLedgerUserId = MutableStateFlow<String?>(null)
    private val _usersLimit = MutableStateFlow(50L)
    val usersLimit: StateFlow<Long> = _usersLimit.asStateFlow()

    private val _transactionsLimit = MutableStateFlow(60L)
    val transactionsLimit: StateFlow<Long> = _transactionsLimit.asStateFlow()

    private val _totalCloudUsersCount = MutableStateFlow<Long?>(null)
    val totalCloudUsersCount: StateFlow<Long?> = _totalCloudUsersCount.asStateFlow()

    private val _cloudSearchedUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    private val _isSearchingCloudUser = MutableStateFlow(false)
    val isSearchingCloudUser: StateFlow<Boolean> = _isSearchingCloudUser.asStateFlow()

    init {
        refreshTotalCloudUserCount()
    }

    fun refreshTotalCloudUserCount() {
        if (!isCloudAdmin || repository == null) return
        viewModelScope.launch {
            val count = repository.fetchTotalUserCountForAdmin()
            if (count != null) {
                _totalCloudUsersCount.value = count
            }
        }
    }

    fun loadMoreUsers() {
        _usersLimit.value = (_usersLimit.value + 50L).coerceAtMost(1000L)
    }

    fun loadMoreTransactions() {
        _transactionsLimit.value = (_transactionsLimit.value + 60L).coerceAtMost(1000L)
    }

    fun searchCustomerInCloud(query: String) {
        val clean = query.trim()
        if (clean.length < 3) {
            _statusMessage.value = "Enter at least 3 characters (9-digit Wallet ID, email, username, or referral code)."
            return
        }
        if (!isCloudAdmin || repository == null) return
        viewModelScope.launch {
            _isSearchingCloudUser.value = true
            repository.findUsersByQueryForAdmin(clean)
                .onSuccess { found ->
                    if (found.isEmpty()) {
                        _statusMessage.value = "No cloud customer found for '$clean'."
                    } else {
                        val merged = (found + _cloudSearchedUsers.value).distinctBy { it.userId.ifBlank { it.id } }
                        _cloudSearchedUsers.value = merged
                        _statusMessage.value = "Found ${found.size} customer(s) in Cloud."
                    }
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Cloud search failed"
                }
            _isSearchingCloudUser.value = false
        }
    }

    val platformConfig: StateFlow<PlatformConfig> =
        (if (isCloudAdmin && repository != null) repository.observePlatformConfig() else localStore.platformConfig)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(PlatformConfig())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformConfig())

    val usersState: StateFlow<UiState<List<UserProfile>>> =
        combine(
            _usersLimit.flatMapLatest { limit ->
                if (isCloudAdmin && repository != null) repository.observeAllUsersForAdmin(limit) else localStore.users
            },
            _cloudSearchedUsers
        ) { liveUsers, searched ->
            if (searched.isEmpty()) liveUsers
            else (liveUsers + searched).distinctBy { it.userId.ifBlank { it.id } }
        }.toUiState("admin_users")

    val nftsState: StateFlow<UiState<List<NftItem>>> =
        (if (isCloudAdmin && repository != null) repository.observeAllNftsForAdmin() else localStore.nfts)
            .toUiState("admin_nfts")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        _transactionsLimit
            .flatMapLatest { limit ->
                if (isCloudAdmin && repository != null) repository.observeAllTransactionsForAdmin(limit) else localStore.transactions
            }
            .toUiState("admin_transactions")

    val selectedCustomerTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        _selectedLedgerUserId
            .flatMapLatest { targetUid ->
                if (targetUid.isNullOrBlank()) {
                    flowOf(UiState.Success(emptyList()))
                } else if (isCloudAdmin && repository != null) {
                    repository.observeCustomerTransactionsForAdmin(targetUid)
                        .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            val root = firestoreError ?: error
                            Log.w(TAG, "Admin customer ledger observe failed ($targetUid)", root)
                            emit(UiState.Error(root.message ?: "Failed to load customer ledger"))
                        }
                } else {
                    localStore.observeTransactions(targetUid)
                        .map<List<WalletTransaction>, UiState<List<WalletTransaction>>> { UiState.Success(it) }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    fun selectCustomerLedger(userId: String?) {
        _selectedLedgerUserId.value = userId
    }

    val announcementsState: StateFlow<UiState<List<PlatformAnnouncement>>> =
        (if (isCloudAdmin && repository != null) repository.observeAllAnnouncementsForAdmin() else localStore.announcements)
            .toUiState("admin_announcements")

    val installsState: StateFlow<UiState<List<AppInstallRecord>>> =
        (if (isCloudAdmin && repository != null) repository.observeAllInstallsForAdmin() else localStore.installs)
            .toUiState("admin_installs")

    val allReservations: StateFlow<List<NftReservation>> = vaultFeaturesStore.reservations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allStakes: StateFlow<List<ActiveStake>> = vaultFeaturesStore.stakes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val platformUsdtAddress: StateFlow<String> = vaultFeaturesStore.platformUsdtAddress
    val platformUsdtNetwork: StateFlow<String> = vaultFeaturesStore.platformUsdtNetwork
    val masterSettings: StateFlow<AppMasterSettings> = vaultFeaturesStore.masterSettings
    val graphOverrides: StateFlow<Map<String, NftGraphOverride>> = vaultFeaturesStore.graphOverrides

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Admin observe failed ($label)", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun updatePlatformConfig(
        commissionPercent: Double,
        referralBonusPoints: Long,
        dailyCheckInPoints: Long,
        featuredBannerTitle: String
    ) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminUpdatePlatformConfig(commissionPercent, referralBonusPoints, dailyCheckInPoints, featuredBannerTitle)
            } else {
                localStore.adminUpdateConfig(commissionPercent, referralBonusPoints, dailyCheckInPoints, featuredBannerTitle)
            }
            res.onSuccess { _statusMessage.value = "Platform rules updated" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update rules" }
        }
    }

    fun updatePlatformUsdtConfig(address: String, network: String) {
        viewModelScope.launch {
            vaultFeaturesStore.updatePlatformUsdtConfig(address, network)
                .onSuccess { _statusMessage.value = "USDT deposit QR & address updated ($network)" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Invalid USDT address" }
        }
    }

    fun createNft(
        title: String,
        description: String,
        collectionName: String,
        category: String,
        rarity: String,
        blockchain: String,
        listingType: String,
        priceUsdt: Double,
        royaltyPercent: Int,
        mediaResKey: String,
        localMediaUri: String?,
        verified: Boolean,
        featured: Boolean,
        listed: Boolean,
        visibility: String
    ) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminCreateNft(
                    title = title,
                    description = description,
                    collectionName = collectionName,
                    category = category,
                    rarity = rarity,
                    blockchain = blockchain,
                    listingType = listingType,
                    priceUsdt = priceUsdt,
                    royaltyPercent = royaltyPercent,
                    mediaResKey = mediaResKey,
                    localMediaUri = localMediaUri,
                    verified = verified,
                    featured = featured,
                    listed = listed,
                    visibility = visibility
                ).map { Unit }
            } else {
                localStore.adminCreateNft(
                    adminActorId = adminActorId,
                    title = title,
                    description = description,
                    collectionName = collectionName,
                    category = category,
                    rarity = rarity,
                    blockchain = blockchain,
                    listingType = listingType,
                    priceUsdt = priceUsdt,
                    royaltyPercent = royaltyPercent,
                    mediaResKey = mediaResKey,
                    localMediaUri = localMediaUri,
                    verified = verified,
                    featured = featured,
                    listed = listed,
                    visibility = visibility
                ).map { Unit }
            }
            res.onSuccess { _statusMessage.value = "New NFT published to LunaNFT marketplace (${"%,.2f".format(priceUsdt)} USDT)" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to publish NFT" }
        }
    }

    fun updateNftPrice(nftId: String, newPriceUsdt: Double, listingType: String) {
        viewModelScope.launch {
            val liveNfts = (nftsState.value as? UiState.Success)?.data.orEmpty()
            val isAlreadyLive = liveNfts.any { it.id == nftId && !it.showcaseOnly }
            val catalogNft = if (!isAlreadyLive) {
                NovaCatalog.showcaseNfts.firstOrNull { it.id == nftId }
            } else null

            val res = if (catalogNft != null) {
                if (isCloudAdmin && repository != null) {
                    repository.adminUpsertCatalogNftPrice(catalogNft, newPriceUsdt, listingType)
                } else {
                    localStore.adminUpsertCatalogNftPrice(adminActorId, catalogNft, newPriceUsdt, listingType)
                }
            } else {
                if (isCloudAdmin && repository != null) {
                    repository.adminUpdateNftPrice(nftId, newPriceUsdt, listingType)
                } else {
                    localStore.adminUpdateNftPrice(nftId, newPriceUsdt, listingType)
                }
            }
            res.onSuccess {
                _statusMessage.value = "NFT price updated live to ${"%,.2f".format(newPriceUsdt)} USDT!"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update NFT price"
            }
        }
    }

    fun moderateNft(
        nftId: String,
        verified: Boolean,
        featured: Boolean,
        listed: Boolean,
        visibility: String
    ) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminModerateNft(nftId, verified, featured, listed, visibility)
            } else {
                localStore.adminModerateNft(nftId, verified, featured, listed, visibility)
            }
            res.onSuccess { _statusMessage.value = "NFT moderation updated" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteNft(nftId: String) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminDeleteNft(nftId)
            } else {
                localStore.adminDeleteNft(nftId)
            }
            res.onSuccess { _statusMessage.value = "NFT listing removed" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun publishVaultArt(template: VaultNftArtTemplate) {
        createNft(
            title = template.title,
            description = template.description,
            collectionName = template.collectionName,
            category = template.category,
            rarity = template.rarity,
            blockchain = template.blockchain,
            listingType = "BUY_NOW",
            priceUsdt = template.priceUsdt,
            royaltyPercent = template.royaltyPercent,
            mediaResKey = template.mediaResKey,
            localMediaUri = null,
            verified = true,
            featured = template.rarity == "Legendary",
            listed = true,
            visibility = "PUBLIC"
        )
    }

    fun replaceOldNftWithVaultArt(oldNftId: String, newTemplate: VaultNftArtTemplate) {
        viewModelScope.launch {
            val delRes = if (isCloudAdmin && repository != null) {
                repository.adminDeleteNft(oldNftId)
            } else {
                localStore.adminDeleteNft(oldNftId)
            }
            if (delRes.isFailure) {
                _statusMessage.value = delRes.exceptionOrNull()?.localizedMessage ?: "Failed to remove old NFT"
                return@launch
            }
            val addRes = if (isCloudAdmin && repository != null) {
                repository.adminCreateNft(
                    title = newTemplate.title,
                    description = newTemplate.description,
                    collectionName = newTemplate.collectionName,
                    category = newTemplate.category,
                    rarity = newTemplate.rarity,
                    blockchain = newTemplate.blockchain,
                    listingType = "BUY_NOW",
                    priceUsdt = newTemplate.priceUsdt,
                    royaltyPercent = newTemplate.royaltyPercent,
                    mediaResKey = newTemplate.mediaResKey,
                    localMediaUri = null,
                    verified = true,
                    featured = newTemplate.rarity == "Legendary",
                    listed = true,
                    visibility = "PUBLIC"
                ).map { Unit }
            } else {
                localStore.adminCreateNft(
                    adminActorId = adminActorId,
                    title = newTemplate.title,
                    description = newTemplate.description,
                    collectionName = newTemplate.collectionName,
                    category = newTemplate.category,
                    rarity = newTemplate.rarity,
                    blockchain = newTemplate.blockchain,
                    listingType = "BUY_NOW",
                    priceUsdt = newTemplate.priceUsdt,
                    royaltyPercent = newTemplate.royaltyPercent,
                    mediaResKey = newTemplate.mediaResKey,
                    localMediaUri = null,
                    verified = true,
                    featured = newTemplate.rarity == "Legendary",
                    listed = true,
                    visibility = "PUBLIC"
                ).map { Unit }
            }
            addRes
                .onSuccess { _statusMessage.value = "Old NFT replaced with ${newTemplate.title}!" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Old NFT removed, but failed to publish new NFT" }
        }
    }

    fun batchPublishVaultArts(templates: List<VaultNftArtTemplate>) {
        if (templates.isEmpty()) return
        viewModelScope.launch {
            var published = 0
            templates.forEach { t ->
                val res = if (isCloudAdmin && repository != null) {
                    repository.adminCreateNft(
                        title = t.title,
                        description = t.description,
                        collectionName = t.collectionName,
                        category = t.category,
                        rarity = t.rarity,
                        blockchain = t.blockchain,
                        listingType = "BUY_NOW",
                        priceUsdt = t.priceUsdt,
                        royaltyPercent = t.royaltyPercent,
                        mediaResKey = t.mediaResKey,
                        localMediaUri = null,
                        verified = true,
                        featured = t.rarity == "Legendary",
                        listed = true,
                        visibility = "PUBLIC"
                    )
                } else {
                    localStore.adminCreateNft(
                        adminActorId = adminActorId,
                        title = t.title,
                        description = t.description,
                        collectionName = t.collectionName,
                        category = t.category,
                        rarity = t.rarity,
                        blockchain = t.blockchain,
                        listingType = "BUY_NOW",
                        priceUsdt = t.priceUsdt,
                        royaltyPercent = t.royaltyPercent,
                        mediaResKey = t.mediaResKey,
                        localMediaUri = null,
                        verified = true,
                        featured = t.rarity == "Legendary",
                        listed = true,
                        visibility = "PUBLIC"
                    )
                }
                if (res.isSuccess) published++
            }
            _statusMessage.value = "Published $published new NFT arts from Vault to Customer App!"
        }
    }

    fun adjustUserPoints(targetUserId: String, newPoints: Long) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminUpdateUserPoints(targetUserId, newPoints)
            } else {
                localStore.adminAdjustUserPoints(targetUserId, newPoints)
            }
            res.onSuccess { _statusMessage.value = "Updated user reward points to $newPoints" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun adjustUserUsdt(targetUserId: String, newUsdtBalance: Double) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminUpdateUserUsdt(targetUserId, newUsdtBalance)
            } else {
                localStore.adminAdjustUserUsdt(targetUserId, newUsdtBalance)
            }
            res.onSuccess { _statusMessage.value = "Updated customer USDT balance to ${"%,.2f".format(newUsdtBalance)} USDT" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "USDT balance update failed" }
        }
    }

    fun adjustUserEarnings(targetUserId: String, referralEarningsUsdt: Double, nftSalesEarningsUsdt: Double) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminUpdateUserEarnings(targetUserId, referralEarningsUsdt, nftSalesEarningsUsdt)
            } else {
                localStore.adminAdjustUserEarnings(targetUserId, referralEarningsUsdt, nftSalesEarningsUsdt)
            }
            val total = referralEarningsUsdt.coerceAtLeast(0.0) + nftSalesEarningsUsdt.coerceAtLeast(0.0)
            res.onSuccess { _statusMessage.value = "Updated withdrawable earnings to ${"%,.2f".format(total)} USDT" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Earnings update failed" }
        }
    }

    fun reviewDeposit(tx: WalletTransaction, targetStatus: String) {
        viewModelScope.launch {
            val normalized = targetStatus.uppercase()
            val cfg = masterSettings.value
            val res = if (isCloudAdmin && repository != null) {
                repository.adminReviewDeposit(
                    tx = tx,
                    targetStatus = normalized,
                    welcomeBonusUsdt = cfg.referralWelcomeBonusUsdt,
                    referrerBonusUsdt = cfg.referrerInviteBonusUsdt,
                    chainSystemEnabled = cfg.chainSystemEnabled,
                    chainLevel2BonusUsdt = cfg.chainLevel2BonusUsdt,
                    chainLevel3BonusUsdt = cfg.chainLevel3BonusUsdt,
                    chainMembersPerLevel = cfg.chainMembersPerLevel,
                    chainLevelCompletionBonusUsdt = cfg.chainLevelCompletionBonusUsdt,
                    chainLevel2RewardUsdt = cfg.chainLevel2RewardUsdt,
                    chainLevel3RewardUsdt = cfg.chainLevel3RewardUsdt,
                    chainMonthlySalaryUsdt = cfg.chainMonthlySalaryUsdt
                )
            } else {
                localStore.adminReviewDeposit(
                    txId = tx.id,
                    targetStatus = normalized,
                    welcomeBonusUsdt = cfg.referralWelcomeBonusUsdt,
                    referrerBonusUsdt = cfg.referrerInviteBonusUsdt,
                    chainSystemEnabled = cfg.chainSystemEnabled,
                    chainLevel2BonusUsdt = cfg.chainLevel2BonusUsdt,
                    chainLevel3BonusUsdt = cfg.chainLevel3BonusUsdt,
                    chainMembersPerLevel = cfg.chainMembersPerLevel,
                    chainLevelCompletionBonusUsdt = cfg.chainLevelCompletionBonusUsdt,
                    chainLevel2RewardUsdt = cfg.chainLevel2RewardUsdt,
                    chainLevel3RewardUsdt = cfg.chainLevel3RewardUsdt,
                    chainMonthlySalaryUsdt = cfg.chainMonthlySalaryUsdt
                )
            }
            res.onSuccess { amountUsdt ->
                _statusMessage.value = when (normalized) {
                    "CONFIRMED" -> "Deposit approved! +${"%,.2f".format(amountUsdt)} USDT credited (4-Level Chain L1:$30 / L2:$100 / L3:$200 / L4:$250/mo auto-checked)"
                    "PENDING" -> "Deposit moved to PENDING (${"%,.2f".format(amountUsdt)} USDT)"
                    else -> "Deposit request rejected (${"%,.2f".format(amountUsdt)} USDT)"
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Deposit review failed"
            }
        }
    }

    fun payChainMonthlySalary(targetUid: String) {
        viewModelScope.launch {
            val cfg = masterSettings.value
            val salary = cfg.chainMonthlySalaryUsdt.coerceAtLeast(1.0)
            val res = if (isCloudAdmin && repository != null) {
                repository.adminPayChainMonthlySalary(
                    targetUid = targetUid,
                    salaryUsdt = salary,
                    membersPerLevel = cfg.chainMembersPerLevel
                )
            } else {
                localStore.adminPayChainMonthlySalary(
                    targetUid = targetUid,
                    salaryUsdt = salary,
                    membersPerLevel = cfg.chainMembersPerLevel
                )
            }
            res.onSuccess { monthNum ->
                _statusMessage.value = "Level 4 Monthly Salary (Month #$monthNum): +${"%.0f".format(salary)} USDT credited to Earnings Wallet"
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Monthly salary payout failed"
            }
        }
    }

    fun reviewWithdrawal(tx: WalletTransaction, targetStatus: String) {
        viewModelScope.launch {
            val normalized = targetStatus.uppercase()
            val res = if (isCloudAdmin && repository != null) {
                repository.adminReviewWithdrawal(tx, normalized)
            } else {
                localStore.adminReviewWithdrawal(tx.id, normalized)
            }
            res.onSuccess { amountUsdt ->
                _statusMessage.value = when (normalized) {
                    "CONFIRMED" -> "Withdrawal approved! ${"%,.2f".format(amountUsdt)} USDT marked PAID"
                    "PENDING" -> "Withdrawal moved to PENDING (${"%,.2f".format(amountUsdt)} USDT)"
                    else -> "Withdrawal rejected & ${"%,.2f".format(amountUsdt)} USDT refunded to customer's Earnings Wallet"
                }
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Withdrawal review failed"
            }
        }
    }

    fun reviewTransfer(tx: WalletTransaction, targetStatus: String) {
        viewModelScope.launch {
            val normalized = targetStatus.uppercase()
            val res = if (isCloudAdmin && repository != null) {
                repository.adminReviewTransfer(tx, normalized)
            } else {
                localStore.adminReviewTransfer(tx.id, normalized)
            }
            res.onSuccess { message ->
                _statusMessage.value = message
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Transfer review failed"
            }
        }
    }

    fun updateMasterSettings(settings: AppMasterSettings) {
        viewModelScope.launch {
            vaultFeaturesStore.updateMasterSettings(settings)
                .onSuccess { _statusMessage.value = "App master controls saved & applied live" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to save controls" }
        }
    }

    fun toggleUserFrozen(userId: String, frozen: Boolean) {
        viewModelScope.launch {
            vaultFeaturesStore.toggleUserFrozen(userId, frozen)
                .onSuccess {
                    _statusMessage.value = if (frozen) "Customer account frozen" else "Customer account unfrozen"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update account status" }
        }
    }

    fun toggleDeviceBlocked(deviceId: String, blocked: Boolean) {
        viewModelScope.launch {
            vaultFeaturesStore.toggleDeviceBlocked(deviceId, blocked)
                .onSuccess {
                    _statusMessage.value = if (blocked) {
                        "Device $deviceId BLOCKED across all profiles!"
                    } else {
                        "Device $deviceId unblocked"
                    }
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update device block status" }
        }
    }

    fun blockDeviceAndFreezeUsers(deviceId: String, userIds: List<String>, blocked: Boolean) {
        viewModelScope.launch {
            vaultFeaturesStore.blockDeviceAndFreezeUsers(deviceId, userIds, blocked)
                .onSuccess {
                    _statusMessage.value = if (blocked) {
                        "Device $deviceId BLOCKED & ${userIds.size} linked profile(s) frozen!"
                    } else {
                        "Device $deviceId unblocked & linked profile(s) unfrozen"
                    }
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update device block status" }
        }
    }

    fun setNftGraphTrend(assetKey: String, trendPercent: Float, manualMode: Boolean) {
        viewModelScope.launch {
            vaultFeaturesStore.setGraphOverride(assetKey, trendPercent, manualMode)
                .onSuccess {
                    val modeLabel = if (!manualMode) "AUTO" else "${if (trendPercent >= 0f) "+" else ""}${"%.0f".format(trendPercent)}%"
                    _statusMessage.value = "Graph updated ($modeLabel) across Customer & Admin apps"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to update graph" }
        }
    }

    fun setGlobalGraphTrend(percent: Float) {
        viewModelScope.launch {
            vaultFeaturesStore.setGlobalGraphBias(percent)
                .onSuccess {
                    val label = if (kotlin.math.abs(percent) < 0.5f) "AUTO (0%)" else "${if (percent > 0f) "+" else ""}${"%.0f".format(percent)}%"
                    _statusMessage.value = "Global market graph set to $label"
                }
        }
    }

    fun resetAllGraphsToAuto() {
        viewModelScope.launch {
            vaultFeaturesStore.resetAllGraphOverrides()
                .onSuccess { _statusMessage.value = "All NFT graphs reset to Automatic mode" }
        }
    }

    fun resetAllAdminSettingsToDefaults() {
        viewModelScope.launch {
            val defaultSettings = AppMasterSettings()
            val defaultConfig = PlatformConfig()
            vaultFeaturesStore.updateMasterSettings(defaultSettings)
            vaultFeaturesStore.resetAllGraphOverrides()
            val currentUsdtAddr = vaultFeaturesStore.platformUsdtAddress.value.trim()
            if (currentUsdtAddr.length >= 10) {
                vaultFeaturesStore.updatePlatformUsdtConfig(
                    currentUsdtAddr,
                    NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK
                )
            }
            val cfgRes = if (isCloudAdmin && repository != null) {
                repository.adminUpdatePlatformConfig(
                    commissionPercent = defaultConfig.commissionPercent,
                    referralBonusPoints = defaultConfig.referralBonusPoints,
                    dailyCheckInPoints = defaultConfig.dailyCheckInPoints,
                    featuredBannerTitle = defaultConfig.featuredBannerTitle
                )
            } else {
                localStore.adminUpdateConfig(
                    commission = defaultConfig.commissionPercent,
                    referralBonus = defaultConfig.referralBonusPoints,
                    checkInBonus = defaultConfig.dailyCheckInPoints,
                    bannerTitle = defaultConfig.featuredBannerTitle
                )
            }
            cfgRes
                .onSuccess {
                    _statusMessage.value = "All Admin settings reset to default (App LIVE, Auto graphs, default fees & limits)"
                }
                .onFailure {
                    _statusMessage.value = "App controls reset to default (fee config warning: ${it.localizedMessage ?: "retry"})"
                }
        }
    }

    fun bulkAdjustAllNftPrices(percentChange: Float) {
        viewModelScope.launch {
            if (isCloudAdmin && repository != null) {
                val nfts = (nftsState.value as? UiState.Success)?.data.orEmpty()
                val factor = (1.0 + (percentChange.coerceIn(-95f, 100f) / 100.0)).coerceAtLeast(0.05)
                var updated = 0
                nfts.filterNot { it.showcaseOnly }.forEach { nft ->
                    val nextPrice = kotlin.math.round((nft.priceCrypto * factor).coerceAtLeast(1.0) * 100.0) / 100.0
                    if (repository.adminUpdateNftPrice(nft.id, nextPrice, nft.listingType).isSuccess) {
                        updated++
                    }
                }
                _statusMessage.value = "Adjusted $updated NFT prices by ${if (percentChange >= 0f) "+" else ""}${"%.0f".format(percentChange)}%"
            } else {
                localStore.adminBulkAdjustAllNftPrices(percentChange)
                    .onSuccess { count ->
                        _statusMessage.value = "Adjusted $count NFT prices by ${if (percentChange >= 0f) "+" else ""}${"%.0f".format(percentChange)}%"
                    }
                    .onFailure { _statusMessage.value = it.localizedMessage ?: "Bulk price update failed" }
            }
        }
    }

    fun publishAnnouncement(title: String, message: String) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminPublishAnnouncement(title, message)
            } else {
                localStore.adminPublishAnnouncement(title, message, adminActorId)
            }
            res.onSuccess { _statusMessage.value = "Announcement broadcast live" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Broadcast failed" }
        }
    }

    fun toggleAnnouncement(id: String, published: Boolean) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminToggleAnnouncement(id, published)
            } else {
                localStore.adminToggleAnnouncement(id, published)
            }
            res.onSuccess { _statusMessage.value = if (published) "Announcement visible" else "Announcement hidden" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Toggle failed" }
        }
    }

    fun deleteAnnouncement(id: String) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminDeleteAnnouncement(id)
            } else {
                localStore.adminDeleteAnnouncement(id)
            }
            res.onSuccess { _statusMessage.value = "Announcement deleted" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun cancelCustomerReservation(userId: String, reservationId: String) {
        viewModelScope.launch {
            vaultFeaturesStore.updateReservationStatus(userId, reservationId, "CANCELLED")
                .onSuccess { _statusMessage.value = "Customer reservation cancelled" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Unable to cancel reservation" }
        }
    }

    fun releaseCustomerStake(userId: String, stakeId: String) {
        viewModelScope.launch {
            vaultFeaturesStore.unstake(userId, stakeId)
                .onSuccess { unstaked ->
                    if (unstaked.assetType == "NOVA" && unstaked.stakedNovaAmount > 0L) {
                        val user = localStore.users.value.firstOrNull { it.userId == userId }
                        if (user != null) {
                            localStore.adminAdjustUserPoints(userId, user.novaPoints + unstaked.stakedNovaAmount)
                        }
                    }
                    _statusMessage.value = "Released stake for customer"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Unable to release stake" }
        }
    }

    private companion object {
        const val TAG = "AdminViewModel"
    }
}
