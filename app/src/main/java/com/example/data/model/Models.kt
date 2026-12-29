package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class RegistrationDraft(
    val username: String? = null,
    val email: String? = null,
    val countryCode: String? = null,
    val phoneNumber: String? = null,
    val passwordHash: String? = null,
    val referralCode: String? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Luna Collector",
    val username: String? = null,
    val email: String? = null,
    val countryCode: String? = null,
    val phoneNumber: String? = null,
    val passwordHash: String? = null,
    val photoUrl: String? = null,
    val walletAddress: String = "0x0000...0000",
    val walletNumber: String? = null,
    val connectedProvider: String = "LunaVault",
    val ethBalance: Double = 0.0,
    val maticBalance: Double = 0.0,
    val bnbBalance: Double = 0.0,
    val solBalance: Double = 0.0,
    val usdcBalance: Double = 0.0,
    val novaPoints: Long = 0L,
    val referralCode: String = "LUNA1000",
    val referredByCode: String? = null,
    val invitedCount: Long = 0L,
    val activeTradersCount: Long = 0L,
    val commissionEarnedEth: Double = 0.0,
    val checkInStreak: Long = 0L,
    val lastCheckInDay: Long = 0L,
    val biometricEnabled: Boolean = false,
    val pinHash: String? = null,
    val totalDepositedUsd: Double = 0.0,
    val depositCount: Long = 0L,
    val totalWithdrawnUsd: Double = 0.0,
    val withdrawalCount: Long = 0L,
    val referralEarningsUsdt: Double = 0.0,
    val nftSalesEarningsUsdt: Double = 0.0,
    val lastWithdrawalDay: Long = 0L,
    val lastWithdrawalAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:com.google.firebase.firestore.Exclude
    val effectiveWalletNumber: String
        get() = walletNumber?.filter { it.isDigit() }?.takeIf { it.length >= 6 }
            ?: NovaCatalog.generateWalletNumber(userId.ifBlank { id })

    @get:com.google.firebase.firestore.Exclude
    val formattedWalletNumber: String
        get() = NovaCatalog.formatWalletNumber(effectiveWalletNumber)

    @get:com.google.firebase.firestore.Exclude
    val totalWithdrawableEarningsUsdt: Double
        get() = (referralEarningsUsdt + nftSalesEarningsUsdt).coerceAtLeast(0.0)

    @get:com.google.firebase.firestore.Exclude
    val totalWalletUsdt: Double
        get() = (usdcBalance + referralEarningsUsdt + nftSalesEarningsUsdt).coerceAtLeast(0.0)

    @get:com.google.firebase.firestore.Exclude
    val totalWithdrawableUsdt: Double
        get() = totalWithdrawableEarningsUsdt

    fun hasPriorWithdrawal(nonRejectedWithdrawCount: Int = 0): Boolean =
        withdrawalCount > 0L || lastWithdrawalAtMillis > 0L || nonRejectedWithdrawCount > 0

    fun currentMaxWithdrawalLimitUsdt(@Suppress("UNUSED_PARAMETER") nonRejectedWithdrawCount: Int = 0): Double =
        REPEAT_WITHDRAWAL_MAX_USDT

    fun withdrawalCooldownRemainingMs(
        @Suppress("UNUSED_PARAMETER") nowMillis: Long = System.currentTimeMillis(),
        @Suppress("UNUSED_PARAMETER") nonRejectedWithdrawCount: Int = 0,
        @Suppress("UNUSED_PARAMETER") firstNonRejectedTxMillis: Long = 0L
    ): Long = 0L

    companion object {
        const val MIN_EARNINGS_WITHDRAW_USDT: Double = 100.0
        const val REFERRAL_MIN_DEPOSIT_USDT: Double = 100.0
        const val FIRST_WITHDRAWAL_MAX_USDT: Double = 1_000_000_000.0
        const val REPEAT_WITHDRAWAL_MAX_USDT: Double = 1_000_000_000.0
        const val FIRST_WITHDRAWAL_UNLOCK_DELAY_MS: Long = 0L
        const val WITHDRAWAL_COOLDOWN_MS: Long = 0L
        const val WITHDRAWAL_FEE_PERCENT: Double = 2.0
        const val MAX_WITHDRAWALS_PER_DAY: Int = Int.MAX_VALUE

        fun calculateWithdrawalFeeUsdt(
            amount: Double,
            feePercent: Double = WITHDRAWAL_FEE_PERCENT
        ): Double {
            val safeAmount = amount.coerceAtLeast(0.0)
            val safePct = feePercent.coerceIn(0.0, 50.0)
            return kotlin.math.round(safeAmount * safePct) / 100.0
        }

        fun calculateNetWithdrawalUsdt(
            amount: Double,
            feePercent: Double = WITHDRAWAL_FEE_PERCENT
        ): Double = (amount.coerceAtLeast(0.0) - calculateWithdrawalFeeUsdt(amount, feePercent)).coerceAtLeast(0.0)

        fun formatFeePercent(feePercent: Double = WITHDRAWAL_FEE_PERCENT): String {
            val safe = feePercent.coerceIn(0.0, 50.0)
            return if (safe % 1.0 == 0.0) "${safe.toInt()}%" else "${"%.1f".format(safe)}%"
        }

        fun formatWithdrawalCooldown(remainingMs: Long): String {
            val totalMinutes = ((remainingMs.coerceAtLeast(0L) + 59_999L) / 60_000L)
            val hours = totalMinutes / 60L
            val minutes = totalMinutes % 60L
            return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes.coerceAtLeast(1L)}m"
        }

        fun currentLocalDayKey(nowMillis: Long = System.currentTimeMillis()): Long {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = nowMillis }
            val year = cal.get(java.util.Calendar.YEAR).toLong()
            val month = (cal.get(java.util.Calendar.MONTH) + 1).toLong()
            val day = cal.get(java.util.Calendar.DAY_OF_MONTH).toLong()
            return year * 10000L + month * 100L + day
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AppInstallRecord(
    @DocumentId val id: String = "",
    val installId: String = "",
    val userId: String? = null,
    val deviceModel: String = "",
    val countryLocale: String = "",
    val registered: Boolean = false,
    @ServerTimestamp val installedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NftItem(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val originCreator: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val collectionName: String = "",
    val category: String = "Digital Art",
    val rarity: String = "Rare",
    val mediaType: String = "Image",
    val mediaResKey: String = "img_nft_cyber_oni",
    val localMediaUri: String? = null,
    val ipfsCid: String = "",
    val blockchain: String = "Polygon",
    val listingType: String = "BUY_NOW",
    val priceCrypto: Double = 0.0,
    val currencySymbol: String = "USDT",
    val highestBid: Double = 0.0,
    val highestBidderId: String? = null,
    val royaltyPercent: Long = 7L,
    val listed: Boolean = true,
    val verified: Boolean = false,
    val featured: Boolean = false,
    val visibility: String = "PUBLIC",
    val traits: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @get:com.google.firebase.firestore.Exclude val showcaseOnly: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "PURCHASE",
    val title: String = "",
    val amount: Double = 0.0,
    val currency: String = "USDT",
    val gasFee: Double = 0.0,
    val chain: String = "Polygon",
    val counterpartyAddress: String = "",
    val txHash: String = "",
    val nftId: String? = null,
    val status: String = "CONFIRMED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PriceAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val collectionName: String = "",
    val targetFloorEth: Double = 1.0,
    val condition: String = "BELOW",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RewardRedemption(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rewardId: String = "",
    val rewardTitle: String = "",
    val pointsSpent: Long = 0L,
    val voucherCode: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "marketplace",
    val publicConfig: Boolean = true,
    val commissionPercent: Double = 0.0,
    val referralBonusPoints: Long = 0L,
    val dailyCheckInPoints: Long = 50L,
    val featuredBannerTitle: String = "Genesis Nebula Drop",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val published: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CollectionStat(
    val rank: Int,
    val name: String,
    val chain: String,
    val floorEth: Double,
    val volume24hEth: Double,
    val change24hPercent: Double,
    val ownersCount: Int,
    val verified: Boolean,
    val coverResKey: String
)

data class RewardOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val costPoints: Long,
    val badge: String
)

data class MarketPoint(
    val label: String,
    val value: Float
)

data class NftFilterState(
    val searchQuery: String = "",
    val category: String = "All",
    val blockchain: String = "All",
    val rarity: String = "All",
    val listingType: String = "All",
    val maxPrice: Double = 5000.0
)

data class SmartContractSpec(
    val standard: String,
    val chain: String,
    val contractAddress: String,
    val ipfsGateway: String,
    val royaltyEip: String
)

data class NftReservation(
    val id: String,
    val userId: String,
    val nftId: String,
    val nftTitle: String,
    val collectionName: String,
    val mediaResKey: String,
    val blockchain: String,
    val currency: String,
    val reservedPrice: Double,
    val priceUsd: Double,
    val status: String = "RESERVED", // RESERVED | COMPLETED | SOLD_24H | CANCELLED
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isOwnedReserve: Boolean = false,
    val profitPercentApplied: Double = 0.0,
    val profitEarnedUsdt: Double = 0.0
) {
    fun remaining24hMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        ((createdAtMillis + WINDOW_24H_MILLIS) - nowMillis).coerceAtLeast(0L)

    fun isWithin24Hours(nowMillis: Long = System.currentTimeMillis()): Boolean =
        nowMillis <= (createdAtMillis + WINDOW_24H_MILLIS)

    companion object {
        const val WINDOW_24H_MILLIS: Long = 24L * 60L * 60L * 1000L
    }
}

data class StakePool(
    val id: String,
    val name: String,
    val collectionTag: String,
    val chain: String,
    val durationDays: Int,
    val rewardRateLabel: String, // e.g., "+35 NOVA / cycle" (transparent loyalty points)
    val rewardPointsPerClaim: Long,
    val minNovaPoints: Long,
    val supportsNftStake: Boolean = true,
    val mediaResKey: String = "nft_art_1"
)

data class ActiveStake(
    val id: String,
    val userId: String,
    val poolId: String,
    val poolName: String,
    val chain: String,
    val assetType: String, // "NOVA" | "NFT" | "USDT"
    val assetLabel: String,
    val stakedNovaAmount: Long,
    val durationDays: Int,
    val rewardPointsPerClaim: Long,
    val claimedNovaTotal: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE | UNSTAKED | AUTO_SOLD
    val startedAtMillis: Long = System.currentTimeMillis(),
    val lastClaimAtMillis: Long = 0L,
    val stakedValueUsdt: Double = 0.0,
    val dailyYieldPercent: Double = 0.0,
    val claimedUsdtTotal: Double = 0.0,
    val daysClaimed: Int = 0,
    val nftId: String = "",
    val autoSoldAmountUsdt: Double = 0.0,
    val settledAtMillis: Long = 0L
) {
    fun isAutoSellNftStake(): Boolean = assetType == "NFT" && durationDays >= 30

    fun maturityAtMillis(): Long = startedAtMillis + (durationDays.coerceAtLeast(1).toLong() * DAY_MILLIS)

    fun isMatured(nowMillis: Long = System.currentTimeMillis()): Boolean =
        status == "ACTIVE" && nowMillis >= maturityAtMillis()

    fun remainingMaturityMillis(nowMillis: Long = System.currentTimeMillis()): Long =
        (maturityAtMillis() - nowMillis).coerceAtLeast(0L)

    fun dailyYieldUsdt(): Double = (stakedValueUsdt * (dailyYieldPercent / 100.0)).coerceAtLeast(0.0)

    fun totalProjectedUsdt(): Double = dailyYieldUsdt() * durationDays.coerceAtLeast(0)

    fun elapsedFullDays(nowMillis: Long = System.currentTimeMillis()): Int =
        ((nowMillis - startedAtMillis).coerceAtLeast(0L) / DAY_MILLIS).toInt().coerceIn(0, durationDays.coerceAtLeast(0))

    fun claimableDays(nowMillis: Long = System.currentTimeMillis()): Int =
        (elapsedFullDays(nowMillis) - daysClaimed).coerceAtLeast(0)

    fun claimableUsdt(nowMillis: Long = System.currentTimeMillis()): Double =
        claimableDays(nowMillis) * dailyYieldUsdt()

    fun nextClaimRemainingMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (daysClaimed >= durationDays || dailyYieldPercent <= 0.0) return 0L
        val nextUnlockAt = startedAtMillis + ((daysClaimed + 1L) * DAY_MILLIS)
        return (nextUnlockAt - nowMillis).coerceAtLeast(0L)
    }

    companion object {
        const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L
    }
}

data class CollectorTier(
    val level: Int,
    val title: String,
    val nextLevelLabel: String,
    val progress: Float,
    val perkSummary: String
)

data class AppMasterSettings(
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "LunaNFT is undergoing scheduled maintenance. Please check back shortly.",
    val tradingEnabled: Boolean = true,
    val bulkBuyEnabled: Boolean = true,
    val mintingEnabled: Boolean = true,
    val depositsEnabled: Boolean = true,
    val withdrawalsEnabled: Boolean = true,
    val vaultsEnabled: Boolean = true,
    val reservesEnabled: Boolean = true,
    val referralsEnabled: Boolean = true,
    val chainSystemEnabled: Boolean = true,
    val autoCreditVerifiedDeposits: Boolean = true,
    val minWithdrawalUsdt: Double = UserProfile.MIN_EARNINGS_WITHDRAW_USDT,
    val withdrawalFeeUsdt: Double = 0.0,
    val withdrawalFeePercent: Double = UserProfile.WITHDRAWAL_FEE_PERCENT,
    val referralWelcomeBonusUsdt: Double = 5.0,
    val referrerInviteBonusUsdt: Double = 15.0,
    val chainLevel2BonusUsdt: Double = 5.0,
    val chainLevel3BonusUsdt: Double = 2.0,
    val chainMembersPerLevel: Int = 4,
    val chainLevelCompletionBonusUsdt: Double = 30.0,
    val chainLevel2RewardUsdt: Double = 100.0,
    val chainLevel3RewardUsdt: Double = 200.0,
    val chainMonthlySalaryUsdt: Double = 250.0,
    val referralTradeCommissionPercent: Double = 5.0,
    val reserve24hSellProfitPercent: Double = 3.0,
    val stake30dDailyYieldPercent: Double = 5.0,
    val globalGraphBiasPercent: Float = 0f,
    val supportContact: String = "support@lunanft.app",
    val apkDownloadUrl: String = "",
    val latestAppVersionCode: Int = 7,
    val latestAppVersionName: String = "2.5",
    val updateReleaseNotes: String = "v2.5 Update: 22 Unique NFT Artworks, 1-Click Multi-ID Phone Gmail Login, and 4-Level Chain Plan (L1:4=$30, L2:16=$100, L3:64=$200, L4:256=$250/Month Salary).",
    val forceUpdateRequired: Boolean = false,
    val frozenUserIds: Set<String> = emptySet(),
    val blockedDeviceIds: Set<String> = emptySet()
) {
    /** Geometric 4-level team matrix: L1=4, L2=16, L3=64, L4=256 (for default base=4). */
    fun chainLevelTarget(level: Int): Int {
        val base = chainMembersPerLevel.coerceIn(2, 10)
        return when (level) {
            1 -> base
            2 -> base * base
            3 -> base * base * base
            4 -> base * base * base * base
            else -> base * base * base * base
        }
    }

    /** One-time milestone bonus for L1 ($30), L2 ($100), L3 ($200); L4 unlocks $250/month salary only. */
    fun chainLevelMilestoneBonusUsdt(level: Int): Double = when (level) {
        1 -> chainLevelCompletionBonusUsdt.coerceAtLeast(0.0)
        2 -> chainLevel2RewardUsdt.coerceAtLeast(0.0)
        3 -> chainLevel3RewardUsdt.coerceAtLeast(0.0)
        else -> 0.0
    }

    fun completedChainLevels(activeMembers: Int): Int = when {
        activeMembers >= chainLevelTarget(4) -> 4
        activeMembers >= chainLevelTarget(3) -> 3
        activeMembers >= chainLevelTarget(2) -> 2
        activeMembers >= chainLevelTarget(1) -> 1
        else -> 0
    }
}

data class ReferralChainMember(
    val userId: String = "",
    val displayName: String = "Luna Collector",
    val referralCode: String = "",
    val walletNumber: String = "",
    val level: Int = 1,
    val level1UplineCode: String = "",
    val level2UplineCode: String = "",
    val level3UplineCode: String = "",
    val level4UplineCode: String = "",
    val uplineCodes: List<String> = emptyList(),
    val activeDepositor: Boolean = false,
    val totalDepositedUsd: Double = 0.0,
    val joinedAtMillis: Long = System.currentTimeMillis()
)

data class NftGraphOverride(
    val assetKey: String,
    val trendPercent: Float = 0f,
    val manualMode: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)


