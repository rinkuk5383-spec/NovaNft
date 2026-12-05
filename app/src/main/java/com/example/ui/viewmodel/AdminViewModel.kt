package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalNovaStore
import com.example.data.local.NovaVaultFeaturesStore
import com.example.data.model.ActiveStake
import com.example.data.model.AppInstallRecord
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.remote.NovaRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dedicated ViewModel for the standalone NovaNFT Admin app (AdminActivity).
 * Operates against Cloud Firestore when authenticated via verified admin Google Sign-In,
 * or against LocalNovaStore when authenticated via Admin OTP (zero unauthenticated Firestore calls).
 */
class AdminViewModel(
    private val repository: NovaRepository?,
    private val localStore: LocalNovaStore,
    private val vaultFeaturesStore: NovaVaultFeaturesStore,
    val isCloudAdmin: Boolean,
    private val adminActorId: String
) : ViewModel() {

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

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
        (if (isCloudAdmin && repository != null) repository.observeAllUsersForAdmin() else localStore.users)
            .toUiState("admin_users")

    val nftsState: StateFlow<UiState<List<NftItem>>> =
        (if (isCloudAdmin && repository != null) repository.observeAllNftsForAdmin() else localStore.nfts)
            .toUiState("admin_nfts")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        (if (isCloudAdmin && repository != null) repository.observeAllTransactionsForAdmin() else localStore.transactions)
            .toUiState("admin_transactions")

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

    fun adjustUserPoints(targetUserId: String, newPoints: Long) {
        viewModelScope.launch {
            val res = if (isCloudAdmin && repository != null) {
                repository.adminUpdateUserPoints(targetUserId, newPoints)
            } else {
                localStore.adminAdjustUserPoints(targetUserId, newPoints)
            }
            res.onSuccess { _statusMessage.value = "Updated user balance to $newPoints LUNA" }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Update failed" }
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
