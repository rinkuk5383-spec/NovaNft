package com.example.data.local

import android.content.Context
import android.util.Log
import com.example.data.model.ActiveStake
import com.example.data.model.AppMasterSettings
import com.example.data.model.CollectorTier
import com.example.data.model.NftGraphOverride
import com.example.data.model.NftItem
import com.example.data.model.NftReservation
import com.example.data.model.NovaCatalog
import com.example.data.model.StakePool
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Modular persistent store for NFT Reservations, NFT Vaults,
 * and Admin Master Controls / Live Graph Overrides (synced live over Firestore across separate APKs).
 */
class NovaVaultFeaturesStore private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()
    private var cloudDb: FirebaseFirestore? = null
    private var cloudAdminWriter: Boolean = false
    private val cloudListeners = mutableListOf<ListenerRegistration>()

    private val _reservations = MutableStateFlow<List<NftReservation>>(emptyList())
    val reservations = _reservations.asStateFlow()

    private val _stakes = MutableStateFlow<List<ActiveStake>>(emptyList())
    val stakes = _stakes.asStateFlow()

    private val _platformUsdtAddress = MutableStateFlow(NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS)
    val platformUsdtAddress = _platformUsdtAddress.asStateFlow()

    private val _platformUsdtNetwork = MutableStateFlow(NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK)
    val platformUsdtNetwork = _platformUsdtNetwork.asStateFlow()

    private val _masterSettings = MutableStateFlow(AppMasterSettings())
    val masterSettings = _masterSettings.asStateFlow()

    private val _graphOverrides = MutableStateFlow<Map<String, NftGraphOverride>>(emptyMap())
    val graphOverrides = _graphOverrides.asStateFlow()

    init {
        synchronized(lock) {
            _reservations.value = parseReservations(prefs.getString(KEY_RESERVATIONS, null))
            _stakes.value = parseStakes(prefs.getString(KEY_STAKES, null))
            val cachedAddr = prefs.getString(KEY_PLATFORM_USDT_ADDRESS, null)
                ?.trim()
                ?.takeIf { it.isNotBlank() && it != NovaCatalog.LEGACY_PLACEHOLDER_USDT_ADDRESS }
            _platformUsdtAddress.value = cachedAddr ?: NovaCatalog.DEFAULT_PLATFORM_USDT_ADDRESS
            _platformUsdtNetwork.value = if (cachedAddr == null) {
                NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK
            } else {
                prefs.getString(KEY_PLATFORM_USDT_NETWORK, null)
                    ?.takeIf { it.isNotBlank() } ?: NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK
            }
            _masterSettings.value = parseMasterSettings(prefs.getString(KEY_MASTER_SETTINGS, null))
            _graphOverrides.value = parseGraphOverrides(prefs.getString(KEY_GRAPH_OVERRIDES, null))
        }
    }

    fun attachCloudSync(db: FirebaseFirestore, isAdminWriter: Boolean) {
        synchronized(lock) {
            if (cloudDb === db && cloudListeners.isNotEmpty()) {
                if (isAdminWriter) cloudAdminWriter = true
                return
            }
            cloudListeners.forEach { runCatching { it.remove() } }
            cloudListeners.clear()
            cloudDb = db
            cloudAdminWriter = isAdminWriter

            val controlsRef = db.collection("admin_controls")

        cloudListeners += controlsRef.document("master_settings")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w("NovaVaultFeaturesStore", "master_settings sync warning: ${err.message}")
                    return@addSnapshotListener
                }
                val raw = snap?.getString("payloadJson") ?: return@addSnapshotListener
                synchronized(lock) {
                    val parsed = parseMasterSettings(raw)
                    _masterSettings.value = parsed
                    prefs.edit().putString(KEY_MASTER_SETTINGS, serializeMasterSettings(parsed)).apply()
                }
            }

        cloudListeners += controlsRef.document("graph_overrides")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w("NovaVaultFeaturesStore", "graph_overrides sync warning: ${err.message}")
                    return@addSnapshotListener
                }
                val raw = snap?.getString("payloadJson") ?: return@addSnapshotListener
                synchronized(lock) {
                    val parsed = parseGraphOverrides(raw)
                    _graphOverrides.value = parsed
                    prefs.edit().putString(KEY_GRAPH_OVERRIDES, serializeGraphOverrides(parsed)).apply()
                }
            }

        cloudListeners += controlsRef.document("usdt_config")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.w("NovaVaultFeaturesStore", "usdt_config sync warning: ${err.message}")
                    return@addSnapshotListener
                }
                val raw = snap?.getString("payloadJson") ?: return@addSnapshotListener
                runCatching {
                    val o = JSONObject(raw)
                    val addr = o.optString("address").trim()
                    val net = o.optString("network").trim()
                    if (addr.length >= 10 && addr != NovaCatalog.LEGACY_PLACEHOLDER_USDT_ADDRESS) {
                        synchronized(lock) {
                            _platformUsdtAddress.value = addr
                            _platformUsdtNetwork.value = net.ifBlank { NovaCatalog.DEFAULT_PLATFORM_USDT_NETWORK }
                            prefs.edit()
                                .putString(KEY_PLATFORM_USDT_ADDRESS, _platformUsdtAddress.value)
                                .putString(KEY_PLATFORM_USDT_NETWORK, _platformUsdtNetwork.value)
                                .apply()
                        }
                    }
                }
            }
        }
    }

    private fun pushCloudControlLocked(docId: String, payloadJson: String) {
        val db = cloudDb ?: return
        if (!cloudAdminWriter) return
        val safeJson = payloadJson.take(15500)
        db.collection("admin_controls").document(docId)
            .set(
                mapOf(
                    "payloadJson" to safeJson,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnFailureListener { err ->
                Log.w("NovaVaultFeaturesStore", "Failed syncing $docId: ${err.message}")
            }
    }

    fun updateMasterSettings(settings: AppMasterSettings): Result<Unit> = synchronized(lock) {
        val clean = settings.copy(
            maintenanceMessage = settings.maintenanceMessage.trim()
                .ifBlank { "LunaNFT is undergoing scheduled maintenance. Please check back shortly." }
                .take(220),
            minWithdrawalUsdt = settings.minWithdrawalUsdt.coerceIn(1.0, 100000.0),
            withdrawalFeeUsdt = settings.withdrawalFeeUsdt.coerceIn(0.0, 500.0),
            referralWelcomeBonusUsdt = settings.referralWelcomeBonusUsdt.coerceIn(0.0, 1000.0),
            referrerInviteBonusUsdt = settings.referrerInviteBonusUsdt.coerceIn(0.0, 1000.0),
            referralTradeCommissionPercent = settings.referralTradeCommissionPercent.coerceIn(0.0, 50.0),
            reserve24hSellProfitPercent = settings.reserve24hSellProfitPercent.coerceIn(0.0, 100.0),
            globalGraphBiasPercent = settings.globalGraphBiasPercent.coerceIn(-100f, 100f),
            supportContact = settings.supportContact.trim().ifBlank { "support@lunanft.app" }.take(120)
        )
        _masterSettings.value = clean
        val json = serializeMasterSettings(clean)
        prefs.edit().putString(KEY_MASTER_SETTINGS, json).apply()
        pushCloudControlLocked("master_settings", json)
        Result.success(Unit)
    }

    fun toggleUserFrozen(userId: String, frozen: Boolean): Result<Unit> = synchronized(lock) {
        val current = _masterSettings.value
        val updatedIds = if (frozen) current.frozenUserIds + userId else current.frozenUserIds - userId
        val next = current.copy(frozenUserIds = updatedIds)
        _masterSettings.value = next
        val json = serializeMasterSettings(next)
        prefs.edit().putString(KEY_MASTER_SETTINGS, json).apply()
        pushCloudControlLocked("master_settings", json)
        Result.success(Unit)
    }

    fun toggleDeviceBlocked(deviceId: String, blocked: Boolean): Result<Unit> = synchronized(lock) {
        val cleanId = deviceId.trim()
        if (cleanId.length < 4) return Result.failure(IllegalArgumentException("Invalid device ID"))
        val current = _masterSettings.value
        val updatedDevices = if (blocked) current.blockedDeviceIds + cleanId else current.blockedDeviceIds - cleanId
        val next = current.copy(blockedDeviceIds = updatedDevices)
        _masterSettings.value = next
        val json = serializeMasterSettings(next)
        prefs.edit().putString(KEY_MASTER_SETTINGS, json).apply()
        pushCloudControlLocked("master_settings", json)
        Result.success(Unit)
    }

    fun blockDeviceAndFreezeUsers(
        deviceId: String,
        userIds: Collection<String>,
        blocked: Boolean
    ): Result<Unit> = synchronized(lock) {
        val cleanId = deviceId.trim()
        if (cleanId.length < 4) return Result.failure(IllegalArgumentException("Invalid device ID"))
        val current = _masterSettings.value
        val updatedDevices = if (blocked) current.blockedDeviceIds + cleanId else current.blockedDeviceIds - cleanId
        val cleanUsers = userIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val updatedFrozen = if (blocked) current.frozenUserIds + cleanUsers else current.frozenUserIds - cleanUsers
        val next = current.copy(
            blockedDeviceIds = updatedDevices,
            frozenUserIds = updatedFrozen
        )
        _masterSettings.value = next
        val json = serializeMasterSettings(next)
        prefs.edit().putString(KEY_MASTER_SETTINGS, json).apply()
        pushCloudControlLocked("master_settings", json)
        Result.success(Unit)
    }

    fun setGraphOverride(assetKey: String, trendPercent: Float, manualMode: Boolean): Result<Unit> = synchronized(lock) {
        val clamped = trendPercent.coerceIn(-100f, 100f)
        val next = _graphOverrides.value.toMutableMap()
        if (!manualMode && clamped == 0f) {
            next.remove(assetKey)
        } else {
            next[assetKey] = NftGraphOverride(
                assetKey = assetKey,
                trendPercent = clamped,
                manualMode = manualMode,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        _graphOverrides.value = next
        val json = serializeGraphOverrides(next)
        prefs.edit().putString(KEY_GRAPH_OVERRIDES, json).apply()
        pushCloudControlLocked("graph_overrides", json)
        Result.success(Unit)
    }

    fun setGlobalGraphBias(percent: Float): Result<Unit> = synchronized(lock) {
        val next = _masterSettings.value.copy(globalGraphBiasPercent = percent.coerceIn(-100f, 100f))
        _masterSettings.value = next
        val json = serializeMasterSettings(next)
        prefs.edit().putString(KEY_MASTER_SETTINGS, json).apply()
        pushCloudControlLocked("master_settings", json)
        Result.success(Unit)
    }

    fun resetAllGraphOverrides(): Result<Unit> = synchronized(lock) {
        _graphOverrides.value = emptyMap()
        val next = _masterSettings.value.copy(globalGraphBiasPercent = 0f)
        _masterSettings.value = next
        val masterJson = serializeMasterSettings(next)
        prefs.edit()
            .putString(KEY_GRAPH_OVERRIDES, "{}")
            .putString(KEY_MASTER_SETTINGS, masterJson)
            .apply()
        pushCloudControlLocked("graph_overrides", "{}")
        pushCloudControlLocked("master_settings", masterJson)
        Result.success(Unit)
    }

    fun effectiveGraphBiasFor(assetKey: String): Float {
        val perAsset = _graphOverrides.value[assetKey]
        if (perAsset != null && perAsset.manualMode) {
            return perAsset.trendPercent.coerceIn(-100f, 100f)
        }
        return _masterSettings.value.globalGraphBiasPercent.coerceIn(-100f, 100f)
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
        val json = JSONObject().apply {
            put("address", cleanAddr)
            put("network", cleanNet)
        }.toString()
        pushCloudControlLocked("usdt_config", json)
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

    fun remainingReserveCooldownMillis(
        userId: String,
        nftId: String,
        nftTitle: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): Long = synchronized(lock) {
        val latest = _reservations.value
            .filter {
                it.userId == userId &&
                    (it.nftId == nftId || (nftTitle.isNotBlank() && it.nftTitle.equals(nftTitle, ignoreCase = true)))
            }
            .maxByOrNull { it.createdAtMillis } ?: return 0L
        val elapsed = nowMillis - latest.createdAtMillis
        (NftReservation.WINDOW_24H_MILLIS - elapsed).coerceAtLeast(0L)
    }

    private fun formatCooldown(ms: Long): String {
        val totalMinutes = (ms / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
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
            it.userId == userId &&
                (it.nftId == nft.id || it.nftTitle.equals(nft.title, ignoreCase = true)) &&
                it.status == "RESERVED"
        }
        if (existingActive != null) {
            return Result.failure(IllegalArgumentException("You already have an active reservation on ${nft.title}"))
        }
        val cooldownMs = remainingReserveCooldownMillis(userId, nft.id, nft.title)
        if (cooldownMs > 0L) {
            return Result.failure(
                IllegalArgumentException(
                    "You can reserve ${nft.title} only once in 24 hours. Please wait ${formatCooldown(cooldownMs)}."
                )
            )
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

    fun createOwnedNftReservation(
        userId: String,
        nft: NftItem
    ): Result<NftReservation> = synchronized(lock) {
        if (nft.ownerId != userId) {
            return Result.failure(IllegalArgumentException("Only your owned NFTs can be reserved for 24H sell profit."))
        }
        val existingActive = _reservations.value.firstOrNull {
            it.userId == userId &&
                (it.nftId == nft.id || it.nftTitle.equals(nft.title, ignoreCase = true)) &&
                it.status == "RESERVED" &&
                it.isWithin24Hours()
        }
        if (existingActive != null) {
            return Result.failure(IllegalArgumentException("${nft.title} is already reserved for the 24H profit window."))
        }
        val cooldownMs = remainingReserveCooldownMillis(userId, nft.id, nft.title)
        if (cooldownMs > 0L) {
            return Result.failure(
                IllegalArgumentException(
                    "You can reserve ${nft.title} only once in 24 hours. Please wait ${formatCooldown(cooldownMs)}."
                )
            )
        }
        val price = nft.priceCrypto.coerceAtLeast(1.0)
        val item = NftReservation(
            id = "res_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = userId,
            nftId = nft.id,
            nftTitle = nft.title,
            collectionName = nft.collectionName,
            mediaResKey = nft.mediaResKey,
            blockchain = nft.blockchain,
            currency = "USDT",
            reservedPrice = price,
            priceUsd = price,
            status = "RESERVED",
            createdAtMillis = System.currentTimeMillis(),
            isOwnedReserve = true
        )
        _reservations.value = listOf(item) + _reservations.value
        persistLocked()
        Result.success(item)
    }

    fun findEligible24hReservation(
        userId: String,
        nftId: String,
        nftTitle: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): NftReservation? = synchronized(lock) {
        _reservations.value.firstOrNull {
            it.userId == userId &&
                (it.nftId == nftId || (nftTitle.isNotBlank() && it.nftTitle.equals(nftTitle, ignoreCase = true))) &&
                (it.status == "RESERVED" || it.status == "COMPLETED") &&
                it.isWithin24Hours(nowMillis)
        }
    }

    fun markReservationSoldWithProfit(
        userId: String,
        reservationId: String,
        profitPercent: Double,
        profitUsdt: Double
    ): Result<Unit> = synchronized(lock) {
        val current = _reservations.value.toMutableList()
        val idx = current.indexOfFirst { it.id == reservationId && it.userId == userId }
        if (idx < 0) return Result.failure(IllegalStateException("Reservation not found"))
        current[idx] = current[idx].copy(
            status = "SOLD_24H",
            profitPercentApplied = profitPercent,
            profitEarnedUsdt = profitUsdt
        )
        _reservations.value = current
        persistLocked()
        Result.success(Unit)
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
        stakedNovaAmount: Long,
        customDurationDays: Int = pool.durationDays
    ): Result<ActiveStake> = synchronized(lock) {
        val safeDays = customDurationDays.coerceAtLeast(1)
        val item = ActiveStake(
            id = "stk_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            userId = userId,
            poolId = pool.id,
            poolName = pool.name,
            chain = "USDT",
            assetType = assetType,
            assetLabel = assetLabel,
            stakedNovaAmount = if (assetType == "NOVA") stakedNovaAmount else 0L,
            durationDays = safeDays,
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
                put("isOwnedReserve", r.isOwnedReserve)
                put("profitPercentApplied", r.profitPercentApplied)
                put("profitEarnedUsdt", r.profitEarnedUsdt)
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
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    isOwnedReserve = o.optBoolean("isOwnedReserve", false),
                    profitPercentApplied = o.optDouble("profitPercentApplied", 0.0),
                    profitEarnedUsdt = o.optDouble("profitEarnedUsdt", 0.0)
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

    private fun serializeMasterSettings(s: AppMasterSettings): String {
        val obj = JSONObject().apply {
            put("maintenanceMode", s.maintenanceMode)
            put("maintenanceMessage", s.maintenanceMessage)
            put("tradingEnabled", s.tradingEnabled)
            put("bulkBuyEnabled", s.bulkBuyEnabled)
            put("mintingEnabled", s.mintingEnabled)
            put("depositsEnabled", s.depositsEnabled)
            put("withdrawalsEnabled", s.withdrawalsEnabled)
            put("vaultsEnabled", s.vaultsEnabled)
            put("reservesEnabled", s.reservesEnabled)
            put("referralsEnabled", s.referralsEnabled)
            put("minWithdrawalUsdt", s.minWithdrawalUsdt)
            put("withdrawalFeeUsdt", s.withdrawalFeeUsdt)
            put("referralWelcomeBonusUsdt", s.referralWelcomeBonusUsdt)
            put("referrerInviteBonusUsdt", s.referrerInviteBonusUsdt)
            put("referralTradeCommissionPercent", s.referralTradeCommissionPercent)
            put("reserve24hSellProfitPercent", s.reserve24hSellProfitPercent)
            put("globalGraphBiasPercent", s.globalGraphBiasPercent.toDouble())
            put("supportContact", s.supportContact)
            put("apkDownloadUrl", s.apkDownloadUrl)
            put("latestAppVersionCode", s.latestAppVersionCode)
            put("latestAppVersionName", s.latestAppVersionName)
            put("updateReleaseNotes", s.updateReleaseNotes)
            put("forceUpdateRequired", s.forceUpdateRequired)
            val frozenArr = JSONArray()
            s.frozenUserIds.forEach { frozenArr.put(it) }
            put("frozenUserIds", frozenArr)
            val blockedDevArr = JSONArray()
            s.blockedDeviceIds.forEach { blockedDevArr.put(it) }
            put("blockedDeviceIds", blockedDevArr)
        }
        return obj.toString()
    }

    private fun parseMasterSettings(raw: String?): AppMasterSettings {
        if (raw.isNullOrBlank()) return AppMasterSettings()
        return runCatching {
            val o = JSONObject(raw)
            val frozenArr = o.optJSONArray("frozenUserIds")
            val frozen = mutableSetOf<String>()
            if (frozenArr != null) {
                for (i in 0 until frozenArr.length()) {
                    frozenArr.optString(i)?.takeIf { it.isNotBlank() }?.let(frozen::add)
                }
            }
            val blockedDevArr = o.optJSONArray("blockedDeviceIds")
            val blockedDevices = mutableSetOf<String>()
            if (blockedDevArr != null) {
                for (i in 0 until blockedDevArr.length()) {
                    blockedDevArr.optString(i)?.takeIf { it.isNotBlank() }?.let(blockedDevices::add)
                }
            }
            AppMasterSettings(
                maintenanceMode = o.optBoolean("maintenanceMode", false),
                maintenanceMessage = o.optString("maintenanceMessage", "LunaNFT is undergoing scheduled maintenance. Please check back shortly."),
                tradingEnabled = o.optBoolean("tradingEnabled", true),
                bulkBuyEnabled = o.optBoolean("bulkBuyEnabled", true),
                mintingEnabled = o.optBoolean("mintingEnabled", true),
                depositsEnabled = o.optBoolean("depositsEnabled", true),
                withdrawalsEnabled = o.optBoolean("withdrawalsEnabled", true),
                vaultsEnabled = o.optBoolean("vaultsEnabled", true),
                reservesEnabled = o.optBoolean("reservesEnabled", true),
                referralsEnabled = o.optBoolean("referralsEnabled", true),
                minWithdrawalUsdt = o.optDouble("minWithdrawalUsdt", 100.0).coerceAtLeast(1.0),
                withdrawalFeeUsdt = o.optDouble("withdrawalFeeUsdt", 1.0).coerceAtLeast(0.0),
                referralWelcomeBonusUsdt = o.optDouble("referralWelcomeBonusUsdt", 10.0).coerceAtLeast(0.0),
                referrerInviteBonusUsdt = o.optDouble("referrerInviteBonusUsdt", 15.0).coerceAtLeast(0.0),
                referralTradeCommissionPercent = o.optDouble("referralTradeCommissionPercent", 5.0).coerceIn(0.0, 50.0),
                reserve24hSellProfitPercent = o.optDouble("reserve24hSellProfitPercent", 8.0).coerceIn(0.0, 100.0),
                globalGraphBiasPercent = o.optDouble("globalGraphBiasPercent", 0.0).toFloat().coerceIn(-100f, 100f),
                supportContact = o.optString("supportContact", "support@lunanft.app"),
                apkDownloadUrl = o.optString("apkDownloadUrl", "https://lunanft-official.netlify.app").ifBlank { "https://lunanft-official.netlify.app" },
                latestAppVersionCode = o.optInt("latestAppVersionCode", 1).coerceAtLeast(1),
                latestAppVersionName = o.optString("latestAppVersionName", "1.0").ifBlank { "1.0" },
                updateReleaseNotes = o.optString(
                    "updateReleaseNotes",
                    "Performance improvements, faster cloud sync, and security upgrades."
                ),
                forceUpdateRequired = o.optBoolean("forceUpdateRequired", false),
                frozenUserIds = frozen,
                blockedDeviceIds = blockedDevices
            )
        }.getOrDefault(AppMasterSettings())
    }

    private fun serializeGraphOverrides(map: Map<String, NftGraphOverride>): String {
        val root = JSONObject()
        map.forEach { (key, item) ->
            root.put(
                key,
                JSONObject().apply {
                    put("assetKey", item.assetKey)
                    put("trendPercent", item.trendPercent.toDouble())
                    put("manualMode", item.manualMode)
                    put("updatedAtMillis", item.updatedAtMillis)
                }
            )
        }
        return root.toString()
    }

    private fun parseGraphOverrides(raw: String?): Map<String, NftGraphOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, NftGraphOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val o = root.optJSONObject(key) ?: continue
                result[key] = NftGraphOverride(
                    assetKey = o.optString("assetKey", key),
                    trendPercent = o.optDouble("trendPercent", 0.0).toFloat().coerceIn(-100f, 100f),
                    manualMode = o.optBoolean("manualMode", false),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val PREFS_NAME = "novanft_vault_features_v1"
        private const val KEY_RESERVATIONS = "nft_reservations_json"
        private const val KEY_STAKES = "active_stakes_json"
        private const val KEY_PLATFORM_USDT_ADDRESS = "platform_usdt_deposit_address"
        private const val KEY_PLATFORM_USDT_NETWORK = "platform_usdt_deposit_network"
        private const val KEY_MASTER_SETTINGS = "app_master_settings_json"
        private const val KEY_GRAPH_OVERRIDES = "nft_graph_overrides_json"

        @Volatile
        private var instance: NovaVaultFeaturesStore? = null

        fun getInstance(context: Context): NovaVaultFeaturesStore {
            return instance ?: synchronized(this) {
                instance ?: NovaVaultFeaturesStore(context).also { instance = it }
            }
        }

        val curatedStakePools: List<StakePool> = listOf(
            StakePool(
                id = "pool_flex_nft",
                name = "Flexible NFT Vault",
                collectionTag = "Any Owned NFT • Unvault Anytime",
                chain = "USDT",
                durationDays = 7,
                rewardRateLabel = "Priority Drop Access • 0% Lock Fee",
                rewardPointsPerClaim = 25L,
                minNovaPoints = 0L,
                supportsNftStake = true,
                mediaResKey = "img_nft_cyber_oni"
            ),
            StakePool(
                id = "pool_creator_30d",
                name = "Digital Art NFT Vault",
                collectionTag = "Digital Art & Music NFTs",
                chain = "USDT",
                durationDays = 30,
                rewardRateLabel = "VIP Collector Tier Boost",
                rewardPointsPerClaim = 60L,
                minNovaPoints = 0L,
                supportsNftStake = true,
                mediaResKey = "img_nft_sonic_wave"
            ),
            StakePool(
                id = "pool_verified_collectibles",
                name = "Verified Collectibles Vault",
                collectionTag = "Verified LunaNFT Collectibles",
                chain = "USDT",
                durationDays = 60,
                rewardRateLabel = "Fee Discount & Early Access",
                rewardPointsPerClaim = 110L,
                minNovaPoints = 0L,
                supportsNftStake = true,
                mediaResKey = "img_nft_aurora_relic"
            ),
            StakePool(
                id = "pool_genesis_vip",
                name = "Genesis VIP NFT Vault",
                collectionTag = "Exclusive Collector Perks",
                chain = "USDT",
                durationDays = 90,
                rewardRateLabel = "Featured Listing Priority",
                rewardPointsPerClaim = 180L,
                minNovaPoints = 0L,
                supportsNftStake = true,
                mediaResKey = "img_hero_nebula"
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
