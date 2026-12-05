package com.example.data.local

import android.content.Context
import com.example.data.model.ActiveStake
import com.example.data.model.CollectorTier
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.NovaCatalog
import com.example.data.model.StakePool
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Modular persistent store for NFT Reservations (Offers/Bidding) and
 * Transparent NFT & NOVA Loyalty Staking vaults.
 */
class NovaVaultFeaturesStore private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    private val _reservations = MutableStateFlow<List<NftReservation>>(emptyList())
    val reservations = _reservations.asStateFlow()

    private val _stakes = MutableStateFlow<List<ActiveStake>>(emptyList())
    val stakes = _stakes.asStateFlow()

    private val _platformUsdtAddress = MutableStateFlow(NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS)
    val platformUsdtAddress = _platformUsdtAddress.asStateFlow()

    private val _platformUsdtNetwork = MutableStateFlow(NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK)
    val platformUsdtNetwork = _platformUsdtNetwork.asStateFlow()

    init {
        synchronized(lock) {
            _reservations.value = parseReservations(prefs.getString(KEY_RESERVATIONS, null))
            _stakes.value = parseStakes(prefs.getString(KEY_STAKES, null))
            _platformUsdtAddress.value = prefs.getString(KEY_PLATFORM_USDT_ADDRESS, null)
                ?.takeIf { it.isNotBlank() } ?: NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS
            _platformUsdtNetwork.value = prefs.getString(KEY_PLATFORM_USDT_NETWORK, null)
                ?.takeIf { it.isNotBlank() } ?: NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK
        }
    }

    fun updatePlatformUsdtConfig(address: String, network: String): Result<Unit> = synchronized(lock) {
        val cleanAddr = address.trim()
        if (cleanAddr.length < 10) {
            return Result.failure(IllegalArgumentException("Enter a valid USDT deposit wallet address."))
        }
        val cleanNet = network.trim().ifBlank { NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK }
        _platformUsdtAddress.value = cleanAddr
        _platformUsdtNetwork.value = cleanNet
        prefs.edit()
            .putString(KEY_PLATFORM_USDT_ADDRESS, cleanAddr)
            .putString(KEY_PLATFORM_USDT_NETWORK, cleanNet)
            .apply()
        Result.success(Unit)
    }

    fun observeUserReservations(userId: String): Flow<List<NftReservation>> =
        reservations.map { list ->
            list.filter { it.userId == userId }.sortedByDescending { it.createdAtMillis }
        }

    fun observeUserStakes(userId: String): Flow<List<ActiveStake>> =
        stakes.map { list ->
            list.filter { it.userId == userId }.sortedByDescending { it.startedAtMillis }
        }

    fun createReservation(
        userId: String,
        nft: NftItem,
        offerPriceCrypto: Double
    ): Result<NftReservation> = synchronized(lock) {
        if (offerPriceCrypto <= 0.0) {
            return Result.failure(IllegalArgumentException("Enter a valid reserve offer amount"))
        }
        val existingActive = _reservations.value.firstOrNull {
            it.userId == userId && it.nftId == nft.id && it.status == "RESERVED"
        }
        if (existingActive != null) {
            return Result.failure(IllegalArgumentException("You already have an active reservation on ${nft.title}"))
        }
        val usdValue = offerPriceCrypto
        val item = NftReservation(
            id = "res_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = userId,
            nftId = nft.id,
            nftTitle = nft.title,
            collectionName = nft.collectionName,
            mediaResKey = nft.mediaResKey,
            blockchain = nft.blockchain,
            currency = "USDT",
            reservedPrice = offerPriceCrypto,
            priceUsd = usdValue,
            status = "RESERVED",
            createdAtMillis = System.currentTimeMillis()
        )
        _reservations.value = listOf(item) + _reservations.value
        persistLocked()
        Result.success(item)
    }

    fun updateReservationStatus(userId: String, reservationId: String, newStatus: String): Result<Unit> =
        synchronized(lock) {
            val current = _reservations.value.toMutableList()
            val idx = current.indexOfFirst { it.id == reservationId && it.userId == userId }
            if (idx < 0) return Result.failure(IllegalStateException("Reservation not found"))
            current[idx] = current[idx].copy(status = newStatus)
            _reservations.value = current
            persistLocked()
            Result.success(Unit)
        }

    fun createStake(
        userId: String,
        pool: StakePool,
        assetType: String,
        assetLabel: String,
        stakedNovaAmount: Long
    ): Result<ActiveStake> = synchronized(lock) {
        if (assetType == "NOVA" && stakedNovaAmount < pool.minNovaPoints) {
            return Result.failure(IllegalArgumentException("Minimum ${pool.minNovaPoints} LUNA required for this vault"))
        }
        val item = ActiveStake(
            id = "stk_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = userId,
            poolId = pool.id,
            poolName = pool.name,
            chain = pool.chain,
            assetType = assetType,
            assetLabel = assetLabel,
            stakedNovaAmount = if (assetType == "NOVA") stakedNovaAmount else 0L,
            durationDays = pool.durationDays,
            rewardPointsPerClaim = pool.rewardPointsPerClaim,
            claimedNovaTotal = 0L,
            status = "ACTIVE",
            startedAtMillis = System.currentTimeMillis(),
            lastClaimAtMillis = 0L
        )
        _stakes.value = listOf(item) + _stakes.value
        persistLocked()
        Result.success(item)
    }

    fun claimStakeLoyaltyReward(userId: String, stakeId: String): Result<Long> = synchronized(lock) {
        val current = _stakes.value.toMutableList()
        val idx = current.indexOfFirst { it.id == stakeId && it.userId == userId && it.status == "ACTIVE" }
        if (idx < 0) return Result.failure(IllegalStateException("Active stake not found"))
        val stake = current[idx]
        val bonus = stake.rewardPointsPerClaim
        current[idx] = stake.copy(
            claimedNovaTotal = stake.claimedNovaTotal + bonus,
            lastClaimAtMillis = System.currentTimeMillis()
        )
        _stakes.value = current
        persistLocked()
        Result.success(bonus)
    }

    fun unstake(userId: String, stakeId: String): Result<ActiveStake> = synchronized(lock) {
        val current = _stakes.value.toMutableList()
        val idx = current.indexOfFirst { it.id == stakeId && it.userId == userId && it.status == "ACTIVE" }
        if (idx < 0) return Result.failure(IllegalStateException("Active stake not found"))
        val updated = current[idx].copy(status = "UNSTAKED")
        current[idx] = updated
        _stakes.value = current
        persistLocked()
        Result.success(updated)
    }

    private fun persistLocked() {
        prefs.edit()
            .putString(KEY_RESERVATIONS, serializeReservations(_reservations.value))
            .putString(KEY_STAKES, serializeStakes(_stakes.value))
            .apply()
    }

    private fun serializeReservations(list: List<NftReservation>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("userId", r.userId)
                put("nftId", r.nftId)
                put("nftTitle", r.nftTitle)
                put("collectionName", r.collectionName)
                put("mediaResKey", r.mediaResKey)
                put("blockchain", r.blockchain)
                put("currency", r.currency)
                put("reservedPrice", r.reservedPrice)
                put("priceUsd", r.priceUsd)
                put("status", r.status)
                put("createdAtMillis", r.createdAtMillis)
            })
        }
        return arr.toString()
    }

    private fun parseReservations(raw: String?): List<NftReservation> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                NftReservation(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    nftId = o.optString("nftId"),
                    nftTitle = o.optString("nftTitle"),
                    collectionName = o.optString("collectionName"),
                    mediaResKey = o.optString("mediaResKey", "nft_art_1"),
                    blockchain = o.optString("blockchain", "Polygon"),
                    currency = o.optString("currency", "USDT"),
                    reservedPrice = o.optDouble("reservedPrice", 0.0),
                    priceUsd = o.optDouble("priceUsd", 0.0),
                    status = o.optString("status", "RESERVED"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
            }
        }.getOrElse { emptyList() }
    }

    private fun serializeStakes(list: List<ActiveStake>): String {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("userId", s.userId)
                put("poolId", s.poolId)
                put("poolName", s.poolName)
                put("chain", s.chain)
                put("assetType", s.assetType)
                put("assetLabel", s.assetLabel)
                put("stakedNovaAmount", s.stakedNovaAmount)
                put("durationDays", s.durationDays)
                put("rewardPointsPerClaim", s.rewardPointsPerClaim)
                put("claimedNovaTotal", s.claimedNovaTotal)
                put("status", s.status)
                put("startedAtMillis", s.startedAtMillis)
                put("lastClaimAtMillis", s.lastClaimAtMillis)
            })
        }
        return arr.toString()
    }

    private fun parseStakes(raw: String?): List<ActiveStake> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ActiveStake(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    poolId = o.optString("poolId"),
                    poolName = o.optString("poolName"),
                    chain = o.optString("chain", "Polygon"),
                    assetType = o.optString("assetType", "NOVA"),
                    assetLabel = o.optString("assetLabel"),
                    stakedNovaAmount = o.optLong("stakedNovaAmount", 0L),
                    durationDays = o.optInt("durationDays", 7),
                    rewardPointsPerClaim = o.optLong("rewardPointsPerClaim", 25L),
                    claimedNovaTotal = o.optLong("claimedNovaTotal", 0L),
                    status = o.optString("status", "ACTIVE"),
                    startedAtMillis = o.optLong("startedAtMillis", System.currentTimeMillis()),
                    lastClaimAtMillis = o.optLong("lastClaimAtMillis", 0L)
                )
            }
        }.getOrElse { emptyList() }
    }

    companion object {
        private const val PREFS_NAME = "novanft_vault_features_v1"
        private const val KEY_RESERVATIONS = "nft_reservations_json"
        private const val KEY_STAKES = "active_stakes_json"
        private const val KEY_PLATFORM_USDT_ADDRESS = "platform_usdt_deposit_address"
        private const val KEY_PLATFORM_USDT_NETWORK = "platform_usdt_deposit_network"

        @Volatile
        private var instance: NovaVaultFeaturesStore? = null

        fun getInstance(context: Context): NovaVaultFeaturesStore {
            return instance ?: synchronized(this) {
                instance ?: NovaVaultFeaturesStore(context).also { instance = it }
            }
        }

        val curatedStakePools: List<StakePool> = listOf(
            StakePool(
                id = "pool_flex_nova",
                name = "Flexible LUNA Collector Pool",
                collectionTag = "Open Access • Unstake Anytime",
                chain = "Polygon",
                durationDays = 7,
                rewardRateLabel = "+25 LUNA / check-in",
                rewardPointsPerClaim = 25L,
                minNovaPoints = 50L,
                supportsNftStake = true,
                mediaResKey = "nft_art_1"
            ),
            StakePool(
                id = "pool_creator_30d",
                name = "Luna Creator Gallery Vault",
                collectionTag = "Digital Art & Music NFTs",
                chain = "Ethereum",
                durationDays = 30,
                rewardRateLabel = "+60 LUNA / check-in",
                rewardPointsPerClaim = 60L,
                minNovaPoints = 150L,
                supportsNftStake = true,
                mediaResKey = "nft_art_2"
            ),
            StakePool(
                id = "pool_bnb_collectibles",
                name = "BNB Collectibles Loyalty Pool",
                collectionTag = "Verified Collectibles",
                chain = "BNB Chain",
                durationDays = 60,
                rewardRateLabel = "+110 LUNA / check-in",
                rewardPointsPerClaim = 110L,
                minNovaPoints = 250L,
                supportsNftStake = true,
                mediaResKey = "nft_art_3"
            ),
            StakePool(
                id = "pool_sol_genesis",
                name = "Solana Genesis Pass Vault",
                collectionTag = "Exclusive Collector Perks",
                chain = "Solana",
                durationDays = 90,
                rewardRateLabel = "+180 LUNA / check-in",
                rewardPointsPerClaim = 180L,
                minNovaPoints = 400L,
                supportsNftStake = true,
                mediaResKey = "nft_art_4"
            )
        )

        fun computeCollectorTier(ownedNftCount: Int, txCount: Int, novaPoints: Long): CollectorTier {
            val score = (ownedNftCount * 120L) + (txCount * 40L) + novaPoints
            return when {
                score >= 5000L -> CollectorTier(
                    level = 6,
                    title = "LV.6 Obsidian Sovereign",
                    nextLevelLabel = "Max Collector Tier Reached",
                    progress = 1f,
                    perkSummary = "Priority auction reserve & verified creator badge"
                )
                score >= 3000L -> CollectorTier(
                    level = 5,
                    title = "LV.5 Luna Luminary",
                    nextLevelLabel = "${5000L - score} pts to LV.6",
                    progress = ((score - 3000f) / 2000f).coerceIn(0f, 1f),
                    perkSummary = "Zero listing fee vouchers & exclusive drops"
                )
                score >= 1600L -> CollectorTier(
                    level = 4,
                    title = "LV.4 Cyber Curator",
                    nextLevelLabel = "${3000L - score} pts to LV.5",
                    progress = ((score - 1600f) / 1400f).coerceIn(0f, 1f),
                    perkSummary = "Featured mint showcase & loyalty pool boost"
                )
                score >= 700L -> CollectorTier(
                    level = 3,
                    title = "LV.3 Gallery Vanguard",
                    nextLevelLabel = "${1600L - score} pts to LV.4",
                    progress = ((score - 700f) / 900f).coerceIn(0f, 1f),
                    perkSummary = "Early drop access & collector badge"
                )
                score >= 250L -> CollectorTier(
                    level = 2,
                    title = "LV.2 Rising Collector",
                    nextLevelLabel = "${700L - score} pts to LV.3",
                    progress = ((score - 250f) / 450f).coerceIn(0f, 1f),
                    perkSummary = "Unlocked loyalty vaults & price alerts"
                )
                else -> CollectorTier(
                    level = 1,
                    title = "LV.1 Luna Explorer",
                    nextLevelLabel = "${(250L - score).coerceAtLeast(0L)} pts to LV.2",
                    progress = (score / 250f).coerceIn(0f, 1f),
                    perkSummary = "Collect, reserve, or mint NFTs to level up"
                )
            }
        }
    }
}
