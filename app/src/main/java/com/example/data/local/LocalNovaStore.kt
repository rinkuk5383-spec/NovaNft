package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import com.example.data.model.AppInstallRecord
import com.example.data.model.NftItem
import com.example.data.model.NovaCatalog
import com.example.data.model.PlatformAnnouncement
import com.example.data.model.PlatformConfig
import com.example.data.model.PriceAlert
import com.example.data.model.ReferralChainMember
import com.example.data.model.RewardOption
import com.example.data.model.RewardRedemption
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import java.util.Locale
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID

/**
 * Persistent on-device store for direct OTP registration/login and instant Customer <-> Admin sync
 * without forcing users to create or sign into a Gmail/Google account.
 */
class LocalNovaStore private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()

    private val _activeLocalUserId = MutableStateFlow<String?>(null)
    val activeLocalUserId: StateFlow<String?> = _activeLocalUserId.asStateFlow()

    private val _users = MutableStateFlow<List<UserProfile>>(emptyList())
    val users: StateFlow<List<UserProfile>> = _users.asStateFlow()

    private val _nfts = MutableStateFlow<List<NftItem>>(emptyList())
    val nfts: StateFlow<List<NftItem>> = _nfts.asStateFlow()

    private val _transactions = MutableStateFlow<List<WalletTransaction>>(emptyList())
    val transactions: StateFlow<List<WalletTransaction>> = _transactions.asStateFlow()

    private val _alerts = MutableStateFlow<List<PriceAlert>>(emptyList())
    val alerts: StateFlow<List<PriceAlert>> = _alerts.asStateFlow()

    private val _redemptions = MutableStateFlow<List<RewardRedemption>>(emptyList())
    val redemptions: StateFlow<List<RewardRedemption>> = _redemptions.asStateFlow()

    private val _platformConfig = MutableStateFlow(PlatformConfig())
    val platformConfig: StateFlow<PlatformConfig> = _platformConfig.asStateFlow()

    private val _announcements = MutableStateFlow<List<PlatformAnnouncement>>(emptyList())
    val announcements: StateFlow<List<PlatformAnnouncement>> = _announcements.asStateFlow()

    private val _installs = MutableStateFlow<List<AppInstallRecord>>(emptyList())
    val installs: StateFlow<List<AppInstallRecord>> = _installs.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        synchronized(lock) {
            _activeLocalUserId.value = prefs.getString(KEY_ACTIVE_UID, null)
            _users.value = parseUsers(prefs.getString(KEY_USERS, null))
            _nfts.value = parseNfts(prefs.getString(KEY_NFTS, null))
            _transactions.value = parseTransactions(prefs.getString(KEY_TXS, null))
            _alerts.value = parseAlerts(prefs.getString(KEY_ALERTS, null))
            _redemptions.value = parseRedemptions(prefs.getString(KEY_REDEMPTIONS, null))
            _platformConfig.value = parseConfig(prefs.getString(KEY_CONFIG, null))
            _announcements.value = parseAnnouncements(prefs.getString(KEY_ANNOUNCEMENTS, null))
            _installs.value = parseInstalls(prefs.getString(KEY_INSTALLS, null))
        }
    }

    private fun persistLocked() {
        prefs.edit()
            .putString(KEY_ACTIVE_UID, _activeLocalUserId.value)
            .putString(KEY_USERS, serializeUsers(_users.value))
            .putString(KEY_NFTS, serializeNfts(_nfts.value))
            .putString(KEY_TXS, serializeTransactions(_transactions.value))
            .putString(KEY_ALERTS, serializeAlerts(_alerts.value))
            .putString(KEY_REDEMPTIONS, serializeRedemptions(_redemptions.value))
            .putString(KEY_CONFIG, serializeConfig(_platformConfig.value))
            .putString(KEY_ANNOUNCEMENTS, serializeAnnouncements(_announcements.value))
            .putString(KEY_INSTALLS, serializeInstalls(_installs.value))
            .apply()
    }

    fun getOrCreateDeviceInstallId(): String = synchronized(lock) {
        val existing = prefs.getString(KEY_DEVICE_INSTALL_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = "inst_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        prefs.edit().putString(KEY_DEVICE_INSTALL_ID, generated).apply()
        generated
    }

    fun recordCustomerAppDownload(registeredUserId: String? = null) {
        synchronized(lock) {
            val installId = getOrCreateDeviceInstallId()
            val now = Timestamp.now()
            val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }.take(120)
            val locale = Locale.getDefault().country.ifBlank { "GLOBAL" }.take(64)
            val currentList = _installs.value.toMutableList()
            val idx = currentList.indexOfFirst { it.installId == installId }
            if (idx < 0) {
                currentList.add(
                    0,
                    AppInstallRecord(
                        id = installId,
                        installId = installId,
                        userId = registeredUserId,
                        deviceModel = model,
                        countryLocale = locale,
                        registered = !registeredUserId.isNullOrBlank(),
                        installedAt = now,
                        updatedAt = now
                    )
                )
            } else if (!registeredUserId.isNullOrBlank()) {
                val prev = currentList[idx]
                currentList[idx] = prev.copy(
                    userId = registeredUserId,
                    registered = true,
                    updatedAt = now
                )
            }
            _installs.value = currentList
            persistLocked()
        }
    }

    fun registerWithOtp(
        username: String,
        password: String,
        email: String,
        countryCode: String,
        phoneNumber: String?,
        referralCode: String?
    ): Result<UserProfile> = synchronized(lock) {
        val cleanUser = username.trim().take(40)
        val cleanEmail = email.trim().lowercase().take(120)
        val cleanPhone = phoneNumber?.trim()?.takeIf { it.isNotBlank() }?.take(24)
        val cleanCountry = countryCode.trim().take(64)
        val cleanRef = referralCode?.trim()?.uppercase()?.takeIf { it.length in 4..24 }

        val duplicate = _users.value.firstOrNull {
            it.email.equals(cleanEmail, ignoreCase = true) ||
                it.username.equals(cleanUser, ignoreCase = true)
        }
        if (duplicate != null) {
            return Result.failure(IllegalArgumentException("Account with this username or email already exists. Please log in."))
        }

        val uid = "otp_${shortHash("$cleanEmail:${System.currentTimeMillis()}")}"
        val now = Timestamp.now()
        val profile = UserProfile(
            id = uid,
            userId = uid,
            displayName = cleanUser.take(60),
            username = cleanUser,
            email = cleanEmail,
            countryCode = cleanCountry,
            phoneNumber = cleanPhone,
            passwordHash = NovaCatalog.hashPassword(password),
            walletAddress = NovaCatalog.generateWalletAddress(uid),
            walletNumber = NovaCatalog.generateWalletNumber(uid),
            connectedProvider = "LunaVault",
            ethBalance = 0.0,
            maticBalance = 0.0,
            bnbBalance = 0.0,
            solBalance = 0.0,
            usdcBalance = 0.0,
            novaPoints = 0L,
            referralCode = NovaCatalog.generateReferralCode(uid),
            referredByCode = cleanRef,
            invitedCount = 0L,
            activeTradersCount = 0L,
            commissionEarnedEth = 0.0,
            checkInStreak = 0L,
            lastCheckInDay = 0L,
            biometricEnabled = false,
            pinHash = null,
            createdAt = now,
            updatedAt = now
        )

        val updatedUsers = _users.value.toMutableList()
        updatedUsers.add(0, profile)
        _users.value = updatedUsers
        _activeLocalUserId.value = uid

        // Mark this device install as registered (or create a fresh install record if new user on same device)
        val installId = getOrCreateDeviceInstallId()
        val installsList = _installs.value.toMutableList()
        val existingIdx = installsList.indexOfFirst { it.installId == installId && !it.registered }
        val model = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }.take(120)
        val locale = Locale.getDefault().country.ifBlank { "GLOBAL" }.take(64)
        if (existingIdx >= 0) {
            installsList[existingIdx] = installsList[existingIdx].copy(
                userId = uid,
                registered = true,
                updatedAt = now
            )
        } else {
            val regInstallId = "inst_${uid.takeLast(12)}"
            if (installsList.none { it.userId == uid }) {
                installsList.add(
                    0,
                    AppInstallRecord(
                        id = regInstallId,
                        installId = regInstallId,
                        userId = uid,
                        deviceModel = model,
                        countryLocale = locale,
                        registered = true,
                        installedAt = now,
                        updatedAt = now
                    )
                )
            }
        }
        _installs.value = installsList

        // Referral bonus (+15 USDT referrer, +5 USDT joiner) unlocks in Earnings Wallet only after 100+ USDT deposit is approved (not on signup or P2P)
        persistLocked()
        Result.success(_users.value.firstOrNull { it.userId == uid } ?: profile)
    }

    fun loginWithCredentials(identifier: String, password: String): Result<UserProfile> = synchronized(lock) {
        val cleanId = identifier.trim()
        val passHash = NovaCatalog.hashPassword(password)
        val matched = _users.value.firstOrNull { user ->
            user.email.equals(cleanId, ignoreCase = true) ||
                user.username.equals(cleanId, ignoreCase = true) ||
                (!user.phoneNumber.isNullOrBlank() && user.phoneNumber == cleanId)
        } ?: return Result.failure(IllegalArgumentException("Account not found. Please Sign up first with OTP."))

        if (matched.passwordHash != passHash) {
            return Result.failure(IllegalArgumentException("Incorrect password. Use Forgot Password? to reset via OTP."))
        }
        _activeLocalUserId.value = matched.userId
        persistLocked()
        Result.success(matched)
    }

    fun resetPasswordByIdentifier(identifier: String, newPassword: String): Result<Unit> = synchronized(lock) {
        val cleanId = identifier.trim()
        val idx = _users.value.indexOfFirst {
            it.email.equals(cleanId, ignoreCase = true) ||
                it.username.equals(cleanId, ignoreCase = true) ||
                (!it.phoneNumber.isNullOrBlank() && it.phoneNumber == cleanId)
        }
        if (idx < 0) {
            return Result.failure(IllegalArgumentException("No registered account found for $cleanId."))
        }
        val list = _users.value.toMutableList()
        list[idx] = list[idx].copy(
            passwordHash = NovaCatalog.hashPassword(newPassword),
            updatedAt = Timestamp.now()
        )
        _users.value = list
        persistLocked()
        Result.success(Unit)
    }

    fun signOutLocal() {
        synchronized(lock) {
            _activeLocalUserId.value = null
            persistLocked()
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        _users.map { list -> list.firstOrNull { it.userId == userId } }

    fun observePublicNfts(): Flow<List<NftItem>> =
        _nfts.map { list -> list.filter { it.visibility == "PUBLIC" } }

    fun observeOwnedNfts(userId: String): Flow<List<NftItem>> =
        _nfts.map { list -> list.filter { it.ownerId == userId } }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> =
        _transactions.map { list ->
            list.filter { it.userId == userId }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observePriceAlerts(userId: String): Flow<List<PriceAlert>> =
        _alerts.map { list -> list.filter { it.userId == userId } }

    fun observeRedemptions(userId: String): Flow<List<RewardRedemption>> =
        _redemptions.map { list -> list.filter { it.userId == userId } }

    fun observePublishedAnnouncements(): Flow<List<PlatformAnnouncement>> =
        _announcements.map { list -> list.filter { it.published } }

    fun mintNft(
        uid: String,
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
        traits: List<String>
    ): Result<String> = synchronized(lock) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("NFT title is required."))
        val currency = "USDT"
        val ipfsCid = NovaCatalog.generateIpfsCid("$uid:$cleanTitle")
        val id = "nft_${UUID.randomUUID().toString().take(12)}"
        val now = Timestamp.now()
        val item = NftItem(
            id = id,
            creatorId = uid,
            creatorName = profile.displayName.take(80),
            originCreator = profile.displayName.take(80),
            ownerId = uid,
            ownerName = profile.displayName.take(80),
            title = cleanTitle.take(80),
            description = description.trim().take(600),
            collectionName = collectionName.trim().ifBlank { "Luna Originals" }.take(80),
            category = category,
            rarity = rarity,
            mediaType = mediaType,
            mediaResKey = mediaResKey,
            localMediaUri = localMediaUri?.take(500),
            ipfsCid = ipfsCid,
            blockchain = blockchain,
            listingType = listingType,
            priceCrypto = priceCrypto.coerceAtLeast(0.0),
            currencySymbol = currency,
            highestBid = if (listingType == "AUCTION") priceCrypto else 0.0,
            royaltyPercent = royaltyPercent.coerceIn(0L, 25L),
            listed = true,
            verified = false,
            featured = false,
            visibility = "PUBLIC",
            traits = traits.take(12),
            createdAt = now,
            updatedAt = now,
            showcaseOnly = false
        )
        _nfts.value = listOf(item) + _nfts.value
        val gasFee = 0.50
        updateUserLocked(uid) { it.copy(novaPoints = it.novaPoints + 100L, updatedAt = now) }
        appendTxLocked(
            uid = uid,
            txType = "MINT",
            title = "Minted $cleanTitle",
            amount = gasFee,
            currency = currency,
            gasFee = gasFee,
            chain = blockchain,
            counterparty = "0x94F2c8B10e4D93a7481C501B82A4E023F91C1180",
            nftId = id
        )
        persistLocked()
        Result.success(ipfsCid)
    }

    fun buyNft(uid: String, profile: UserProfile, nft: NftItem): Result<Unit> = synchronized(lock) {
        val currentBal = balanceForSymbol(profile, "USDT")
        if (currentBal < nft.priceCrypto) {
            return Result.failure(IllegalArgumentException("Insufficient USDT balance (need ${"%.2f".format(nft.priceCrypto)} USDT)."))
        }
        val now = Timestamp.now()
        var targetId = nft.id
        if (nft.showcaseOnly) {
            targetId = "nft_${UUID.randomUUID().toString().take(12)}"
            val ownedCopy = nft.copy(
                id = targetId,
                creatorId = uid,
                ownerId = uid,
                ownerName = profile.displayName,
                currencySymbol = "USDT",
                listed = false,
                showcaseOnly = false,
                createdAt = now,
                updatedAt = now
            )
            _nfts.value = listOf(ownedCopy) + _nfts.value
        } else {
            if (nft.ownerId == uid) return Result.failure(IllegalArgumentException("You already own this NFT."))
            val sellerUid = nft.ownerId
            val feePct = _platformConfig.value.commissionPercent.coerceIn(0.0, 20.0)
            val sellerNetUsdt = (nft.priceCrypto * (1.0 - feePct / 100.0)).coerceAtLeast(0.0)
            _nfts.value = _nfts.value.map {
                if (it.id == nft.id) it.copy(ownerId = uid, ownerName = profile.displayName, currencySymbol = "USDT", listed = false, updatedAt = now)
                else it
            }
            if (_users.value.any { it.userId == sellerUid }) {
                updateUserLocked(sellerUid) { seller ->
                    seller.copy(
                        nftSalesEarningsUsdt = seller.nftSalesEarningsUsdt + sellerNetUsdt,
                        updatedAt = now
                    )
                }
                appendTxLocked(
                    uid = sellerUid,
                    txType = "SALE",
                    title = "Sold ${nft.title}",
                    amount = sellerNetUsdt,
                    currency = "USDT",
                    gasFee = nft.priceCrypto - sellerNetUsdt,
                    chain = nft.blockchain,
                    counterparty = profile.displayName,
                    nftId = nft.id
                )
            }
        }
        updateUserLocked(uid) { user ->
            withUpdatedBalance(user, "USDT", (currentBal - nft.priceCrypto).coerceAtLeast(0.0))
                .copy(novaPoints = user.novaPoints + 75L, updatedAt = now)
        }
        // Credit 5% referral commission to referrer if buyer was invited
        val refCode = profile.referredByCode
        if (!refCode.isNullOrBlank()) {
            val referrer = _users.value.firstOrNull { it.referralCode.equals(refCode, ignoreCase = true) && it.userId != uid }
            if (referrer != null) {
                val refCommission = (nft.priceCrypto * 0.05).coerceAtLeast(0.0)
                if (refCommission > 0.0) {
                    updateUserLocked(referrer.userId) { r ->
                        r.copy(
                            activeTradersCount = r.activeTradersCount + 1L,
                            referralEarningsUsdt = r.referralEarningsUsdt + refCommission,
                            commissionEarnedEth = r.commissionEarnedEth + refCommission,
                            updatedAt = now
                        )
                    }
                    appendTxLocked(
                        uid = referrer.userId,
                        txType = "REWARD",
                        title = "Referral Trade Commission (${nft.title})",
                        amount = refCommission,
                        currency = "USDT",
                        gasFee = 0.0,
                        chain = nft.blockchain,
                        counterparty = profile.displayName,
                        nftId = targetId
                    )
                }
            }
        }
        appendTxLocked(
            uid = uid,
            txType = "PURCHASE",
            title = "Purchased ${nft.title}",
            amount = nft.priceCrypto,
            currency = "USDT",
            gasFee = 0.0,
            chain = nft.blockchain,
            counterparty = nft.ownerName,
            nftId = targetId
        )
        persistLocked()
        Result.success(Unit)
    }

    private fun checkLocalReserve24hCooldownLocked(uid: String): String? {
        val nowMillis = System.currentTimeMillis()
        val latestReserveMs = _transactions.value
            .filter {
                it.userId == uid &&
                    it.txType == "PURCHASE" &&
                    (
                        it.title.startsWith("Instant Reserve:", ignoreCase = true) ||
                            it.counterpartyAddress.equals("LunaNFT Instant Reserve", ignoreCase = true)
                        )
            }
            .mapNotNull { it.createdAt?.toDate()?.time }
            .maxOrNull() ?: 0L
        if (latestReserveMs <= 0L) return null
        val elapsed = (nowMillis - latestReserveMs).coerceAtLeast(0L)
        val remainingMs = (com.example.data.model.NftReservation.WINDOW_24H_MILLIS - elapsed).coerceAtLeast(0L)
        if (remainingMs <= 0L) return null
        val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        val waitLabel = if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
        return "24-hour Reserve limit: You can reserve 1 NFT every 24 hours. Please wait $waitLabel."
    }

    private fun checkLocalSell24hCooldownLocked(uid: String): String? {
        val nowMillis = System.currentTimeMillis()
        val latestManualSaleMs = _transactions.value
            .filter {
                it.userId == uid &&
                    it.txType == "SALE" &&
                    !it.title.contains("Auto-Sold", ignoreCase = true)
            }
            .mapNotNull { it.createdAt?.toDate()?.time }
            .maxOrNull() ?: 0L
        if (latestManualSaleMs <= 0L) return null
        val elapsed = (nowMillis - latestManualSaleMs).coerceAtLeast(0L)
        val remainingMs = (com.example.data.model.NftReservation.WINDOW_24H_MILLIS - elapsed).coerceAtLeast(0L)
        if (remainingMs <= 0L) return null
        val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        val waitLabel = if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
        return "24-hour Sell limit: You can sell 1 NFT every 24 hours. Please wait $waitLabel."
    }

    fun instantReserveDrop(
        uid: String,
        profile: UserProfile,
        nft: NftItem
    ): Result<String> = synchronized(lock) {
        checkLocalReserve24hCooldownLocked(uid)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val lockedPriceUsdt = nft.priceCrypto
        if (lockedPriceUsdt <= 0.0) return Result.failure(IllegalArgumentException("NFT market price is invalid."))
        val latest = _users.value.firstOrNull { it.userId == uid } ?: profile
        if (latest.usdcBalance + 0.0001 < lockedPriceUsdt) {
            return Result.failure(
                IllegalArgumentException(
                    "Insufficient Main Wallet USDT (need ${"%,.2f".format(lockedPriceUsdt)} USDT, available ${"%,.2f".format(latest.usdcBalance)} USDT)."
                )
            )
        }
        val now = Timestamp.now()
        var targetNftId = nft.id
        val existingIdx = _nfts.value.indexOfFirst { it.id == nft.id && !it.showcaseOnly && it.ownerId != uid && it.listed }
        if (existingIdx >= 0) {
            _nfts.value = _nfts.value.mapIndexed { idx, item ->
                if (idx == existingIdx) {
                    item.copy(
                        ownerId = uid,
                        ownerName = latest.displayName.take(80),
                        listed = false,
                        currencySymbol = "USDT",
                        updatedAt = now
                    )
                } else item
            }
        } else {
            targetNftId = "nft_res_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val ownedCopy = nft.copy(
                id = targetNftId,
                creatorId = uid,
                ownerId = uid,
                ownerName = latest.displayName.take(80),
                priceCrypto = lockedPriceUsdt,
                currencySymbol = "USDT",
                listingType = "BUY_NOW",
                listed = false,
                showcaseOnly = false,
                createdAt = now,
                updatedAt = now
            )
            _nfts.value = listOf(ownedCopy) + _nfts.value
        }

        updateUserLocked(uid) { user ->
            user.copy(
                usdcBalance = (user.usdcBalance - lockedPriceUsdt).coerceAtLeast(0.0),
                novaPoints = user.novaPoints + 75L,
                updatedAt = now
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "PURCHASE",
            title = "Instant Reserve: ${nft.title}".take(100),
            amount = lockedPriceUsdt,
            currency = "USDT",
            gasFee = 0.0,
            chain = nft.blockchain,
            counterparty = "LunaNFT Instant Reserve",
            nftId = targetNftId
        )
        persistLocked()
        Result.success(targetNftId)
    }

    fun instantReserveOwnedNft(
        uid: String,
        @Suppress("UNUSED_PARAMETER") profile: UserProfile,
        nft: NftItem
    ): Result<Unit> = synchronized(lock) {
        checkLocalReserve24hCooldownLocked(uid)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val authoritativeNft = _nfts.value.firstOrNull { it.id == nft.id }
            ?: return Result.failure(IllegalArgumentException("NFT record not found in your wallet."))
        if (authoritativeNft.ownerId != uid) {
            return Result.failure(IllegalArgumentException("Only your owned NFTs can be reserved."))
        }
        appendTxLocked(
            uid = uid,
            txType = "PURCHASE",
            title = "Instant Reserve: ${authoritativeNft.title}".take(100),
            amount = 0.0,
            currency = "USDT",
            gasFee = 0.0,
            chain = authoritativeNft.blockchain,
            counterparty = "LunaNFT Instant Reserve",
            nftId = authoritativeNft.id
        )
        persistLocked()
        Result.success(Unit)
    }

    fun sellOwnedNft(
        uid: String,
        profile: UserProfile,
        nft: NftItem,
        @Suppress("UNUSED_PARAMETER") salePriceUsdt: Double,
        commissionPercent: Double,
        reserve24hProfitPercent: Double = 0.0
    ): Result<Pair<Double, Double>> = synchronized(lock) {
        checkLocalSell24hCooldownLocked(uid)?.let {
            return Result.failure(IllegalArgumentException(it))
        }
        val authoritativeNft = _nfts.value.firstOrNull { it.id == nft.id }
            ?: return Result.failure(IllegalArgumentException("NFT record not found in your wallet."))
        if (authoritativeNft.ownerId != uid) return Result.failure(IllegalArgumentException("Only your owned NFTs can be sold."))
        val lockedPriceUsdt = authoritativeNft.priceCrypto
        if (lockedPriceUsdt <= 0.0) return Result.failure(IllegalArgumentException("NFT market price is invalid."))
        val now = Timestamp.now()
        val clampedProfitPct = reserve24hProfitPercent.coerceIn(0.0, 100.0)
        val feePct = if (clampedProfitPct > 0.0) 0.0 else commissionPercent.coerceIn(0.0, 20.0)
        val fee = lockedPriceUsdt * (feePct / 100.0)
        val principalReturnUsdt = (lockedPriceUsdt - fee).coerceAtLeast(0.0)
        val profitBonusUsdt = if (clampedProfitPct > 0.0) (lockedPriceUsdt * (clampedProfitPct / 100.0)) else 0.0
        _nfts.value = _nfts.value.map {
            if (it.id == authoritativeNft.id) {
                it.copy(
                    ownerId = "luna_liquidity_pool",
                    ownerName = "LunaNFT Marketplace",
                    listed = true,
                    currencySymbol = "USDT",
                    updatedAt = now
                )
            } else it
        }
        updateUserLocked(uid) { user ->
            user.copy(
                usdcBalance = user.usdcBalance + principalReturnUsdt,
                nftSalesEarningsUsdt = user.nftSalesEarningsUsdt + profitBonusUsdt,
                updatedAt = now
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "SALE",
            title = if (profitBonusUsdt > 0.0) {
                "Sold ${authoritativeNft.title} (+${"%.1f".format(clampedProfitPct)}% to Earnings)".take(100)
            } else {
                "Sold ${authoritativeNft.title}".take(100)
            },
            amount = principalReturnUsdt,
            currency = "USDT",
            gasFee = fee,
            chain = authoritativeNft.blockchain,
            counterparty = "Main Wallet Principal Return",
            nftId = authoritativeNft.id
        )
        if (profitBonusUsdt > 0.0) {
            appendTxLocked(
                uid = uid,
                txType = "REWARD",
                title = "Instant Sell Profit (${authoritativeNft.title} • +${"%.1f".format(clampedProfitPct)}%)".take(100),
                amount = profitBonusUsdt,
                currency = "USDT",
                gasFee = 0.0,
                chain = authoritativeNft.blockchain,
                counterparty = "Earnings Wallet Instant Credit",
                nftId = authoritativeNft.id
            )
        }
        persistLocked()
        Result.success(principalReturnUsdt to profitBonusUsdt)
    }

    fun autoSellStakedNft(
        uid: String,
        nft: NftItem,
        unclaimedYieldUsdt: Double,
        unclaimedDays: Int,
        poolName: String,
        durationDays: Int
    ): Result<Pair<Double, Double>> = synchronized(lock) {
        val authoritativeNft = _nfts.value.firstOrNull { it.id == nft.id }
            ?: return Result.failure(IllegalArgumentException("Staked NFT record not found in your wallet."))
        if (authoritativeNft.ownerId != uid) {
            return Result.failure(IllegalArgumentException("NFT is no longer owned by this account."))
        }
        val lockedPriceUsdt = authoritativeNft.priceCrypto.coerceAtLeast(0.0)
        if (lockedPriceUsdt <= 0.0) {
            return Result.failure(IllegalArgumentException("NFT market price is invalid."))
        }
        val now = Timestamp.now()
        val safeYield = unclaimedYieldUsdt.coerceAtLeast(0.0)
        val totalCredited = lockedPriceUsdt + safeYield

        _nfts.value = _nfts.value.map {
            if (it.id == authoritativeNft.id) {
                it.copy(
                    ownerId = "luna_liquidity_pool",
                    ownerName = "LunaNFT Marketplace",
                    listed = true,
                    currencySymbol = "USDT",
                    updatedAt = now
                )
            } else it
        }
        updateUserLocked(uid) { user ->
            user.copy(
                nftSalesEarningsUsdt = user.nftSalesEarningsUsdt + totalCredited,
                updatedAt = now
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "SALE",
            title = "${durationDays}D Stake Auto-Sold: ${authoritativeNft.title}".take(96),
            amount = lockedPriceUsdt,
            currency = "USDT",
            gasFee = 0.0,
            chain = authoritativeNft.blockchain,
            counterparty = "LunaNFT 30D Auto-Sell Vault",
            nftId = authoritativeNft.id
        )
        if (safeYield > 0.0) {
            appendTxLocked(
                uid = uid,
                txType = "REWARD",
                title = "${durationDays}D Stake Final Yield (${unclaimedDays}d)".take(96),
                amount = safeYield,
                currency = "USDT",
                gasFee = 0.0,
                chain = authoritativeNft.blockchain,
                counterparty = poolName.take(80),
                nftId = authoritativeNft.id
            )
        }
        persistLocked()
        Result.success(totalCredited to lockedPriceUsdt)
    }

    fun debitUsdtForStake(
        uid: String,
        profile: UserProfile,
        amountUsdt: Double,
        poolName: String,
        durationDays: Int
    ): Result<Unit> = synchronized(lock) {
        if (amountUsdt <= 0.0) return Result.failure(IllegalArgumentException("Stake amount must be greater than zero."))
        if (profile.usdcBalance < amountUsdt) {
            return Result.failure(IllegalArgumentException("Insufficient USDT balance."))
        }
        val now = Timestamp.now()
        updateUserLocked(uid) { user ->
            user.copy(
                usdcBalance = (user.usdcBalance - amountUsdt).coerceAtLeast(0.0),
                updatedAt = now
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "SEND",
            title = "Staked ${"%,.2f".format(amountUsdt)} USDT ($durationDays Days)",
            amount = amountUsdt,
            currency = "USDT",
            gasFee = 0.0,
            chain = "BEP20 (BNB)",
            counterparty = poolName.take(80),
            nftId = null
        )
        persistLocked()
        Result.success(Unit)
    }

    fun creditStakingDailyReward(
        uid: String,
        amountUsdt: Double,
        title: String,
        poolName: String
    ): Result<Unit> = synchronized(lock) {
        if (amountUsdt <= 0.0) return Result.failure(IllegalArgumentException("Invalid staking reward amount."))
        val now = Timestamp.now()
        updateUserLocked(uid) { user ->
            user.copy(
                nftSalesEarningsUsdt = user.nftSalesEarningsUsdt + amountUsdt,
                updatedAt = now
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "REWARD",
            title = title.take(96),
            amount = amountUsdt,
            currency = "USDT",
            gasFee = 0.0,
            chain = "BEP20 (BNB)",
            counterparty = poolName.take(80),
            nftId = null
        )
        persistLocked()
        Result.success(Unit)
    }

    fun buyNftsInBulk(
        uid: String,
        profile: UserProfile,
        selections: List<Pair<NftItem, Int>>
    ): Result<Int> = synchronized(lock) {
        val valid = selections
            .map { (nft, qty) -> nft to qty.coerceIn(1, 50) }
            .filter { (nft, _) -> nft.showcaseOnly || nft.ownerId != uid }
        if (valid.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one eligible NFT for bulk purchase."))
        }
        val totalUnits = valid.sumOf { it.second }
        val totalCostUsdt = valid.sumOf { it.first.priceCrypto * it.second }
        val latest = _users.value.firstOrNull { it.userId == uid } ?: profile
        val currentBal = balanceForSymbol(latest, "USDT")
        if (currentBal < totalCostUsdt) {
            return Result.failure(
                IllegalArgumentException(
                    "Insufficient USDT balance for bulk buy (need ${"%,.2f".format(totalCostUsdt)} USDT, have ${"%,.2f".format(currentBal)} USDT)."
                )
            )
        }
        val now = Timestamp.now()
        val feePct = _platformConfig.value.commissionPercent.coerceIn(0.0, 20.0)
        val newlyAdded = mutableListOf<NftItem>()
        var updatedList = _nfts.value

        valid.forEach { (nft, qty) ->
            if (!nft.showcaseOnly && qty == 1) {
                val sellerUid = nft.ownerId
                val sellerNetUsdt = (nft.priceCrypto * (1.0 - feePct / 100.0)).coerceAtLeast(0.0)
                updatedList = updatedList.map {
                    if (it.id == nft.id) it.copy(ownerId = uid, ownerName = latest.displayName, currencySymbol = "USDT", listed = false, updatedAt = now)
                    else it
                }
                if (_users.value.any { it.userId == sellerUid }) {
                    updateUserLocked(sellerUid) { seller ->
                        seller.copy(nftSalesEarningsUsdt = seller.nftSalesEarningsUsdt + sellerNetUsdt, updatedAt = now)
                    }
                    appendTxLocked(
                        uid = sellerUid,
                        txType = "SALE",
                        title = "Sold ${nft.title}",
                        amount = sellerNetUsdt,
                        currency = "USDT",
                        gasFee = nft.priceCrypto - sellerNetUsdt,
                        chain = nft.blockchain,
                        counterparty = latest.displayName,
                        nftId = nft.id
                    )
                }
            } else {
                for (edition in 1..qty) {
                    val newId = "nft_${UUID.randomUUID().toString().take(12)}"
                    val editionTitle = if (qty > 1) "${nft.title.take(66)} #$edition/$qty" else nft.title.take(80)
                    newlyAdded.add(
                        nft.copy(
                            id = newId,
                            title = editionTitle,
                            creatorId = uid,
                            ownerId = uid,
                            ownerName = latest.displayName,
                            currencySymbol = "USDT",
                            listed = false,
                            showcaseOnly = false,
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }
        }
        _nfts.value = newlyAdded + updatedList

        updateUserLocked(uid) { user ->
            withUpdatedBalance(user, "USDT", (currentBal - totalCostUsdt).coerceAtLeast(0.0))
                .copy(novaPoints = user.novaPoints + (75L * totalUnits), updatedAt = now)
        }

        val refCode = latest.referredByCode
        if (!refCode.isNullOrBlank()) {
            val referrer = _users.value.firstOrNull { it.referralCode.equals(refCode, ignoreCase = true) && it.userId != uid }
            if (referrer != null) {
                val refCommission = (totalCostUsdt * 0.05).coerceAtLeast(0.0)
                if (refCommission > 0.0) {
                    updateUserLocked(referrer.userId) { r ->
                        r.copy(
                            activeTradersCount = r.activeTradersCount + 1L,
                            referralEarningsUsdt = r.referralEarningsUsdt + refCommission,
                            commissionEarnedEth = r.commissionEarnedEth + refCommission,
                            updatedAt = now
                        )
                    }
                    appendTxLocked(
                        uid = referrer.userId,
                        txType = "REWARD",
                        title = "Referral Bulk Commission ($totalUnits NFTs)",
                        amount = refCommission,
                        currency = "USDT",
                        gasFee = 0.0,
                        chain = valid.first().first.blockchain,
                        counterparty = latest.displayName,
                        nftId = null
                    )
                }
            }
        }

        val txTitle = if (valid.size == 1 && totalUnits > 1) {
            "Bulk Buy ${totalUnits}x ${valid.first().first.title}".take(95)
        } else {
            "Bulk Purchased $totalUnits NFTs"
        }
        appendTxLocked(
            uid = uid,
            txType = "PURCHASE",
            title = txTitle,
            amount = totalCostUsdt,
            currency = "USDT",
            gasFee = 0.0,
            chain = valid.first().first.blockchain,
            counterparty = "LunaNFT Bulk Order",
            nftId = valid.first().first.id
        )
        persistLocked()
        Result.success(totalUnits)
    }

    fun placeBid(uid: String, profile: UserProfile, nft: NftItem, bidAmount: Double): Result<Unit> = synchronized(lock) {
        val minBid = maxOf(nft.highestBid, nft.priceCrypto * 0.5)
        if (bidAmount <= minBid) {
            return Result.failure(IllegalArgumentException("Bid must exceed ${"%.2f".format(minBid)} USDT."))
        }
        if (balanceForSymbol(profile, "USDT") < bidAmount) {
            return Result.failure(IllegalArgumentException("Insufficient USDT balance for bid."))
        }
        val now = Timestamp.now()
        if (!nft.showcaseOnly) {
            if (nft.ownerId == uid) return Result.failure(IllegalArgumentException("Cannot bid on your own NFT."))
            _nfts.value = _nfts.value.map {
                if (it.id == nft.id) it.copy(highestBid = bidAmount, highestBidderId = uid, updatedAt = now) else it
            }
        }
        updateUserLocked(uid) { it.copy(novaPoints = it.novaPoints + 25L, updatedAt = now) }
        appendTxLocked(
            uid = uid,
            txType = "BID",
            title = "Bid on ${nft.title}",
            amount = bidAmount,
            currency = "USDT",
            gasFee = 0.0,
            chain = nft.blockchain,
            counterparty = nft.ownerName,
            nftId = nft.id
        )
        persistLocked()
        Result.success(Unit)
    }

    fun toggleNftListing(
        uid: String,
        nft: NftItem,
        @Suppress("UNUSED_PARAMETER") newPrice: Double,
        listed: Boolean
    ): Result<Unit> = synchronized(lock) {
        if (nft.ownerId != uid) return Result.failure(IllegalArgumentException("Only your owned NFTs can be updated."))
        _nfts.value = _nfts.value.map {
            if (it.id == nft.id) it.copy(listed = listed, updatedAt = Timestamp.now())
            else it
        }
        persistLocked()
        Result.success(Unit)
    }

    fun sendCrypto(
        uid: String,
        profile: UserProfile,
        recipientAddress: String,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        @Suppress("UNUSED_PARAMETER") chain: String
    ): Result<Unit> = synchronized(lock) {
        val rawRecipient = recipientAddress.trim()
        val cleanRecipient = if (rawRecipient.isNotEmpty() && rawRecipient.all { it.isDigit() || it == ' ' || it == '-' }) {
            rawRecipient.filter { it.isDigit() }
        } else {
            rawRecipient
        }
        if (cleanRecipient.length !in 4..100) {
            return Result.failure(IllegalArgumentException("Enter recipient's 9-digit Unique Wallet Number (or Invite Code / Email)."))
        }
        val normalizedTarget = cleanRecipient.lowercase()
        val isSelf = listOfNotNull(
            profile.effectiveWalletNumber.takeIf { it.isNotBlank() },
            profile.referralCode.takeIf { it.isNotBlank() },
            profile.email?.takeIf { it.isNotBlank() },
            profile.walletAddress.takeIf { it.isNotBlank() },
            profile.username?.takeIf { it.isNotBlank() },
            uid
        ).any { it.trim().lowercase() == normalizedTarget }
        if (isSelf) {
            return Result.failure(IllegalArgumentException("You cannot transfer USDT to your own account."))
        }
        if (amount < 1.0) {
            return Result.failure(IllegalArgumentException("Minimum USDT transfer amount is 1.00 USDT."))
        }
        val currentUser = _users.value.firstOrNull { it.userId == uid } ?: profile
        val totalAvail = currentUser.totalWithdrawableUsdt
        if (amount > totalAvail + 0.0001) {
            return Result.failure(
                IllegalArgumentException("Insufficient USDT balance (available: ${"%,.2f".format(totalAvail)} USDT).")
            )
        }
        val d1 = minOf(currentUser.usdcBalance, amount)
        val r1 = (amount - d1).coerceAtLeast(0.0)
        val d2 = minOf(currentUser.nftSalesEarningsUsdt, r1)
        val r2 = (r1 - d2).coerceAtLeast(0.0)
        val d3 = minOf(currentUser.referralEarningsUsdt, r2)

        updateUserLocked(uid) { user ->
            user.copy(
                usdcBalance = (user.usdcBalance - d1).coerceAtLeast(0.0),
                nftSalesEarningsUsdt = (user.nftSalesEarningsUsdt - d2).coerceAtLeast(0.0),
                referralEarningsUsdt = (user.referralEarningsUsdt - d3).coerceAtLeast(0.0),
                updatedAt = Timestamp.now()
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "SEND",
            title = "P2P Transfer Request: ${"%,.2f".format(amount)} USDT",
            amount = amount,
            currency = "USDT",
            gasFee = 0.0,
            chain = "Internal Transfer",
            counterparty = cleanRecipient,
            nftId = null,
            status = "PENDING"
        )
        persistLocked()
        Result.success(Unit)
    }

    fun depositFunds(
        uid: String,
        @Suppress("UNUSED_PARAMETER") profile: UserProfile,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        sourceMethod: String,
        chain: String,
        verifiedAmountUsdt: Double? = null
    ): Result<com.example.data.remote.DepositOutcome> = synchronized(lock) {
        val cleanSource = sourceMethod.trim()
        if (cleanSource.length < 8) return Result.failure(IllegalArgumentException("Enter your blockchain TxID or USDT sender address."))
        if (verifiedAmountUsdt != null && verifiedAmountUsdt > 0.0) {
            val now = Timestamp.now()
            updateUserLocked(uid) { u ->
                u.copy(
                    usdcBalance = u.usdcBalance + verifiedAmountUsdt,
                    totalDepositedUsd = u.totalDepositedUsd + verifiedAmountUsdt,
                    depositCount = u.depositCount + 1L,
                    updatedAt = now
                )
            }
            appendTxLocked(
                uid = uid,
                txType = "DEPOSIT",
                title = "Auto-Verified Deposit: ${"%,.2f".format(verifiedAmountUsdt)} USDT ($chain)",
                amount = verifiedAmountUsdt,
                currency = "USDT",
                gasFee = 0.0,
                chain = chain,
                counterparty = cleanSource,
                nftId = null,
                status = "CONFIRMED"
            )
            persistLocked()
            return Result.success(
                com.example.data.remote.DepositOutcome(
                    amountUsdt = verifiedAmountUsdt,
                    autoCredited = true,
                    detailMessage = "Payment verified on-chain! +${"%,.2f".format(verifiedAmountUsdt)} USDT automatically added to your Main Wallet."
                )
            )
        }
        if (amount <= 0.0) return Result.failure(IllegalArgumentException("Deposit amount must be greater than zero."))
        appendTxLocked(
            uid = uid,
            txType = "DEPOSIT",
            title = "Deposit Request: ${"%.2f".format(amount)} USDT ($chain)",
            amount = amount,
            currency = "USDT",
            gasFee = 0.0,
            chain = chain,
            counterparty = cleanSource,
            nftId = null,
            status = "PENDING"
        )
        persistLocked()
        Result.success(
            com.example.data.remote.DepositOutcome(
                amountUsdt = amount,
                autoCredited = false,
                detailMessage = "+${"%,.2f".format(amount)} USDT recorded as Incoming Deposit in your wallet."
            )
        )
    }

    private fun computeChainMembersLocked(usersList: List<UserProfile>, cleanCode: String): List<ReferralChainMember> {
        if (cleanCode.isBlank()) return emptyList()
        val byRefCode = usersList.associateBy { it.referralCode.trim().uppercase() }
        val result = mutableListOf<ReferralChainMember>()
        val l1Users = usersList.filter { it.referredByCode?.trim()?.uppercase() == cleanCode }
        val l1Codes = l1Users.map { it.referralCode.trim().uppercase() }.filter { it.isNotBlank() }.toSet()
        l1Users.forEach { u ->
            result += ReferralChainMember(
                userId = u.userId,
                displayName = u.displayName,
                referralCode = u.referralCode,
                walletNumber = u.effectiveWalletNumber,
                level = 1,
                level1UplineCode = cleanCode,
                uplineCodes = listOf(cleanCode),
                activeDepositor = u.totalDepositedUsd >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT,
                totalDepositedUsd = u.totalDepositedUsd,
                joinedAtMillis = u.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        val l2Users = if (l1Codes.isNotEmpty()) {
            usersList.filter {
                val parent = it.referredByCode?.trim()?.uppercase().orEmpty()
                parent in l1Codes && it.referralCode.trim().uppercase() != cleanCode
            }
        } else emptyList()
        val l2Codes = l2Users.map { it.referralCode.trim().uppercase() }.filter { it.isNotBlank() }.toSet()
        l2Users.forEach { u ->
            val l1 = u.referredByCode?.trim()?.uppercase().orEmpty()
            result += ReferralChainMember(
                userId = u.userId,
                displayName = u.displayName,
                referralCode = u.referralCode,
                walletNumber = u.effectiveWalletNumber,
                level = 2,
                level1UplineCode = l1,
                level2UplineCode = cleanCode,
                uplineCodes = listOf(l1, cleanCode),
                activeDepositor = u.totalDepositedUsd >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT,
                totalDepositedUsd = u.totalDepositedUsd,
                joinedAtMillis = u.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        val l3Users = if (l2Codes.isNotEmpty()) {
            usersList.filter {
                val parent = it.referredByCode?.trim()?.uppercase().orEmpty()
                val code = it.referralCode.trim().uppercase()
                parent in l2Codes && code != cleanCode && code !in l1Codes
            }
        } else emptyList()
        val l3Codes = l3Users.map { it.referralCode.trim().uppercase() }.filter { it.isNotBlank() }.toSet()
        l3Users.forEach { u ->
            val l1 = u.referredByCode?.trim()?.uppercase().orEmpty()
            val l2Parent = byRefCode[l1]?.referredByCode?.trim()?.uppercase().orEmpty()
            result += ReferralChainMember(
                userId = u.userId,
                displayName = u.displayName,
                referralCode = u.referralCode,
                walletNumber = u.effectiveWalletNumber,
                level = 3,
                level1UplineCode = l1,
                level2UplineCode = l2Parent,
                level3UplineCode = cleanCode,
                uplineCodes = listOf(l1, l2Parent, cleanCode).filter { it.isNotBlank() },
                activeDepositor = u.totalDepositedUsd >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT,
                totalDepositedUsd = u.totalDepositedUsd,
                joinedAtMillis = u.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        if (l3Codes.isNotEmpty()) {
            usersList.filter {
                val parent = it.referredByCode?.trim()?.uppercase().orEmpty()
                val code = it.referralCode.trim().uppercase()
                parent in l3Codes && code != cleanCode && code !in l1Codes && code !in l2Codes
            }.forEach { u ->
                val l1 = u.referredByCode?.trim()?.uppercase().orEmpty()
                val l2Parent = byRefCode[l1]?.referredByCode?.trim()?.uppercase().orEmpty()
                val l3Parent = byRefCode[l2Parent]?.referredByCode?.trim()?.uppercase().orEmpty()
                result += ReferralChainMember(
                    userId = u.userId,
                    displayName = u.displayName,
                    referralCode = u.referralCode,
                    walletNumber = u.effectiveWalletNumber,
                    level = 4,
                    level1UplineCode = l1,
                    level2UplineCode = l2Parent,
                    level3UplineCode = l3Parent,
                    level4UplineCode = cleanCode,
                    uplineCodes = listOf(l1, l2Parent, l3Parent, cleanCode).filter { it.isNotBlank() },
                    activeDepositor = u.totalDepositedUsd >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT,
                    totalDepositedUsd = u.totalDepositedUsd,
                    joinedAtMillis = u.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
        }
        return result.sortedWith(compareBy<ReferralChainMember> { it.level }.thenByDescending { it.joinedAtMillis })
    }

    fun observeReferralChainMembers(myReferralCode: String): Flow<List<ReferralChainMember>> {
        val cleanCode = myReferralCode.trim().uppercase()
        return _users.map { usersList -> computeChainMembersLocked(usersList, cleanCode) }
    }

    private fun evaluateLocalChainMilestonesLocked(
        uplineUid: String,
        uplineRefCode: String,
        txChain: String,
        membersPerLevel: Int,
        level1RewardUsdt: Double,
        level2RewardUsdt: Double,
        level3RewardUsdt: Double,
        monthlySalaryUsdt: Double,
        now: Timestamp
    ) {
        val base = membersPerLevel.coerceIn(2, 10)
        val targets = listOf(base, base * base, base * base * base, base * base * base * base)
        val activeCount = computeChainMembersLocked(_users.value, uplineRefCode).count { it.activeDepositor }
        val completedLevels = when {
            activeCount >= targets[3] -> 4
            activeCount >= targets[2] -> 3
            activeCount >= targets[1] -> 2
            activeCount >= targets[0] -> 1
            else -> 0
        }
        if (completedLevels <= 0) return
        val paidTags = _transactions.value
            .filter { it.userId == uplineUid && it.txType == "REWARD" }
            .map { it.counterpartyAddress.trim().uppercase() }
            .toSet()
        val levelBonuses = listOf(
            level1RewardUsdt.coerceAtLeast(0.0),
            level2RewardUsdt.coerceAtLeast(0.0),
            level3RewardUsdt.coerceAtLeast(0.0)
        )
        for (lvl in 1..minOf(completedLevels, 3)) {
            val bonus = levelBonuses[lvl - 1]
            val target = targets[lvl - 1]
            val tag = "CHAIN_LEVEL_$lvl"
            if (bonus > 0.0 && tag !in paidTags) {
                updateUserLocked(uplineUid) {
                    it.copy(
                        referralEarningsUsdt = it.referralEarningsUsdt + bonus,
                        commissionEarnedEth = it.commissionEarnedEth + bonus,
                        updatedAt = now
                    )
                }
                appendTxLocked(
                    uid = uplineUid,
                    txType = "REWARD",
                    title = "Level $lvl Complete Reward ($target/$target Team)".take(100),
                    amount = bonus,
                    currency = "USDT",
                    gasFee = 0.0,
                    chain = txChain,
                    counterparty = tag,
                    nftId = null
                )
            }
        }
        val safeSalary = monthlySalaryUsdt.coerceAtLeast(0.0)
        if (completedLevels >= 4 && safeSalary > 0.0 && "CHAIN_MONTHLY_SALARY_1" !in paidTags) {
            updateUserLocked(uplineUid) {
                it.copy(
                    referralEarningsUsdt = it.referralEarningsUsdt + safeSalary,
                    commissionEarnedEth = it.commissionEarnedEth + safeSalary,
                    updatedAt = now
                )
            }
            appendTxLocked(
                uid = uplineUid,
                txType = "REWARD",
                title = "Level 4 Monthly Salary (Month #1 • ${targets[3]} Team)",
                amount = safeSalary,
                currency = "USDT",
                gasFee = 0.0,
                chain = txChain,
                counterparty = "CHAIN_MONTHLY_SALARY_1",
                nftId = null
            )
        }
    }

    fun adminPayChainMonthlySalary(
        targetUid: String,
        salaryUsdt: Double = 250.0,
        membersPerLevel: Int = 4
    ): Result<Int> = synchronized(lock) {
        val user = _users.value.firstOrNull { it.userId == targetUid }
            ?: return Result.failure(IllegalArgumentException("Customer profile not found."))
        val safeSalary = salaryUsdt.coerceAtLeast(1.0)
        val base = membersPerLevel.coerceIn(2, 10)
        val requiredMembers = base * base * base * base
        val activeCount = computeChainMembersLocked(_users.value, user.referralCode.trim().uppercase()).count { it.activeDepositor }
        if (activeCount < requiredMembers) {
            return Result.failure(IllegalStateException("Customer has $activeCount/$requiredMembers active chain members. Monthly salary is for Level 4 ($requiredMembers members) only."))
        }
        val existingSalaries = _transactions.value.filter {
            it.userId == targetUid && it.txType == "REWARD" &&
                it.counterpartyAddress.trim().uppercase().startsWith("CHAIN_MONTHLY_SALARY_")
        }
        val nextMonth = existingSalaries.size + 1
        val now = Timestamp.now()
        updateUserLocked(targetUid) {
            it.copy(
                referralEarningsUsdt = it.referralEarningsUsdt + safeSalary,
                commissionEarnedEth = it.commissionEarnedEth + safeSalary,
                updatedAt = now
            )
        }
        appendTxLocked(
            uid = targetUid,
            txType = "REWARD",
            title = "Level 4 Monthly Salary (Month #$nextMonth)",
            amount = safeSalary,
            currency = "USDT",
            gasFee = 0.0,
            chain = "Chain Salary",
            counterparty = "CHAIN_MONTHLY_SALARY_$nextMonth",
            nftId = null
        )
        persistLocked()
        Result.success(nextMonth)
    }

    fun adminReviewDeposit(
        txId: String,
        targetStatus: String,
        welcomeBonusUsdt: Double = 5.0,
        referrerBonusUsdt: Double = 15.0,
        chainSystemEnabled: Boolean = true,
        chainLevel2BonusUsdt: Double = 0.0,
        chainLevel3BonusUsdt: Double = 0.0,
        chainMembersPerLevel: Int = 4,
        chainLevelCompletionBonusUsdt: Double = 30.0,
        chainLevel2RewardUsdt: Double = 100.0,
        chainLevel3RewardUsdt: Double = 200.0,
        chainMonthlySalaryUsdt: Double = 250.0
    ): Result<Double> = synchronized(lock) {
        val tx = _transactions.value.firstOrNull { it.id == txId && it.txType == "DEPOSIT" }
            ?: return Result.failure(IllegalArgumentException("Deposit request not found."))
        val normalizedTarget = targetStatus.uppercase()
        if (normalizedTarget !in listOf("CONFIRMED", "PENDING", "REJECTED")) {
            return Result.failure(IllegalArgumentException("Unsupported deposit status: $targetStatus"))
        }
        val currentStatus = tx.status.uppercase()
        if (currentStatus == normalizedTarget) return Result.success(tx.amount)

        val now = Timestamp.now()
        _transactions.value = _transactions.value.map {
            if (it.id == txId) it.copy(status = normalizedTarget) else it
        }
        val shouldCredit = currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED"
        val shouldReverseCredit = currentStatus == "CONFIRMED" && normalizedTarget != "CONFIRMED"
        if (shouldCredit || shouldReverseCredit) {
            val prevUser = _users.value.firstOrNull { it.userId == tx.userId }
            val curDep = prevUser?.totalDepositedUsd ?: 0.0
            val nextDep = if (shouldCredit) curDep + tx.amount else (curDep - tx.amount).coerceAtLeast(0.0)
            val refCode = prevUser?.referredByCode?.trim()?.uppercase().orEmpty()
            val alreadyPaid = refCode.isNotBlank() && _transactions.value.any {
                it.userId == tx.userId && it.txType == "REWARD" && it.counterpartyAddress.equals(refCode, ignoreCase = true)
            }
            val grantReferralBonus = shouldCredit &&
                refCode.isNotBlank() &&
                !alreadyPaid &&
                curDep < UserProfile.REFERRAL_MIN_DEPOSIT_USDT &&
                nextDep >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT
            val safeWelcome = if (grantReferralBonus) welcomeBonusUsdt.coerceAtLeast(0.0) else 0.0

            updateUserLocked(tx.userId) { user ->
                user.copy(
                    usdcBalance = if (shouldCredit) user.usdcBalance + tx.amount else (user.usdcBalance - tx.amount).coerceAtLeast(0.0),
                    totalDepositedUsd = nextDep,
                    depositCount = if (shouldCredit) user.depositCount + 1L else (user.depositCount - 1L).coerceAtLeast(0L),
                    referralEarningsUsdt = user.referralEarningsUsdt + safeWelcome,
                    commissionEarnedEth = user.commissionEarnedEth + safeWelcome,
                    updatedAt = now
                )
            }

            if (grantReferralBonus) {
                val visited = mutableSetOf(tx.userId)
                val uplines = mutableListOf<Pair<String, String>>()
                if (safeWelcome > 0.0) {
                    appendTxLocked(
                        uid = tx.userId,
                        txType = "REWARD",
                        title = "Referral Deposit Bonus ($refCode • 100+ USDT)",
                        amount = safeWelcome,
                        currency = "USDT",
                        gasFee = 0.0,
                        chain = tx.chain,
                        counterparty = refCode,
                        nftId = null
                    )
                }
                val level1 = _users.value.firstOrNull { it.referralCode.equals(refCode, ignoreCase = true) && it.userId !in visited }
                val safeReferrerBonus = referrerBonusUsdt.coerceAtLeast(0.0)
                if (level1 != null) {
                    visited += level1.userId
                    uplines += level1.userId to level1.referralCode.trim().uppercase()
                    if (safeReferrerBonus > 0.0) {
                        updateUserLocked(level1.userId) {
                            it.copy(
                                invitedCount = it.invitedCount + 1L,
                                activeTradersCount = it.activeTradersCount + 1L,
                                referralEarningsUsdt = it.referralEarningsUsdt + safeReferrerBonus,
                                commissionEarnedEth = it.commissionEarnedEth + safeReferrerBonus,
                                updatedAt = now
                            )
                        }
                        appendTxLocked(
                            uid = level1.userId,
                            txType = "REWARD",
                            title = "L1 Referral Bonus (${prevUser?.displayName ?: tx.userId.take(10)} • 100+ USDT)".take(100),
                            amount = safeReferrerBonus,
                            currency = "USDT",
                            gasFee = 0.0,
                            chain = tx.chain,
                            counterparty = prevUser?.referralCode ?: tx.userId.take(12),
                            nftId = null
                        )
                    }
                    if (chainSystemEnabled) {
                        val l2Code = level1.referredByCode?.trim()?.uppercase().orEmpty()
                        val level2 = if (l2Code.isNotBlank()) {
                            _users.value.firstOrNull { it.referralCode.equals(l2Code, ignoreCase = true) && it.userId !in visited }
                        } else null
                        if (level2 != null) {
                            visited += level2.userId
                            uplines += level2.userId to level2.referralCode.trim().uppercase()
                            val safeL2 = chainLevel2BonusUsdt.coerceAtLeast(0.0)
                            if (safeL2 > 0.0) {
                                updateUserLocked(level2.userId) {
                                    it.copy(
                                        activeTradersCount = it.activeTradersCount + 1L,
                                        referralEarningsUsdt = it.referralEarningsUsdt + safeL2,
                                        commissionEarnedEth = it.commissionEarnedEth + safeL2,
                                        updatedAt = now
                                    )
                                }
                                appendTxLocked(
                                    uid = level2.userId,
                                    txType = "REWARD",
                                    title = "L2 Chain Bonus (${prevUser?.displayName ?: tx.userId.take(10)} • 100+ USDT)".take(100),
                                    amount = safeL2,
                                    currency = "USDT",
                                    gasFee = 0.0,
                                    chain = tx.chain,
                                    counterparty = prevUser?.referralCode ?: tx.userId.take(12),
                                    nftId = null
                                )
                            }
                            val l3Code = level2.referredByCode?.trim()?.uppercase().orEmpty()
                            val level3 = if (l3Code.isNotBlank()) {
                                _users.value.firstOrNull { it.referralCode.equals(l3Code, ignoreCase = true) && it.userId !in visited }
                            } else null
                            if (level3 != null) {
                                visited += level3.userId
                                uplines += level3.userId to level3.referralCode.trim().uppercase()
                                val safeL3 = chainLevel3BonusUsdt.coerceAtLeast(0.0)
                                if (safeL3 > 0.0) {
                                    updateUserLocked(level3.userId) {
                                        it.copy(
                                            activeTradersCount = it.activeTradersCount + 1L,
                                            referralEarningsUsdt = it.referralEarningsUsdt + safeL3,
                                            commissionEarnedEth = it.commissionEarnedEth + safeL3,
                                            updatedAt = now
                                        )
                                    }
                                    appendTxLocked(
                                        uid = level3.userId,
                                        txType = "REWARD",
                                        title = "L3 Chain Bonus (${prevUser?.displayName ?: tx.userId.take(10)} • 100+ USDT)".take(100),
                                        amount = safeL3,
                                        currency = "USDT",
                                        gasFee = 0.0,
                                        chain = tx.chain,
                                        counterparty = prevUser?.referralCode ?: tx.userId.take(12),
                                        nftId = null
                                    )
                                }
                                val l4Code = level3.referredByCode?.trim()?.uppercase().orEmpty()
                                val level4 = if (l4Code.isNotBlank()) {
                                    _users.value.firstOrNull { it.referralCode.equals(l4Code, ignoreCase = true) && it.userId !in visited }
                                } else null
                                if (level4 != null) {
                                    visited += level4.userId
                                    uplines += level4.userId to level4.referralCode.trim().uppercase()
                                }
                            }
                        }
                    }
                }
                if (chainSystemEnabled) {
                    uplines.forEach { (uUid, uCode) ->
                        evaluateLocalChainMilestonesLocked(
                            uplineUid = uUid,
                            uplineRefCode = uCode,
                            txChain = tx.chain,
                            membersPerLevel = chainMembersPerLevel,
                            level1RewardUsdt = chainLevelCompletionBonusUsdt,
                            level2RewardUsdt = chainLevel2RewardUsdt,
                            level3RewardUsdt = chainLevel3RewardUsdt,
                            monthlySalaryUsdt = chainMonthlySalaryUsdt,
                            now = now
                        )
                    }
                }
            }
        }
        persistLocked()
        Result.success(tx.amount)
    }

    fun withdrawFunds(
        uid: String,
        profile: UserProfile,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        destination: String,
        chain: String,
        minWithdrawalUsdt: Double = UserProfile.MIN_EARNINGS_WITHDRAW_USDT,
        withdrawalFeePercent: Double = UserProfile.WITHDRAWAL_FEE_PERCENT
    ): Result<Unit> = synchronized(lock) {
        val cleanDest = destination.trim()
        if (cleanDest.length < 10) return Result.failure(IllegalArgumentException("Enter a valid USDT withdrawal address."))
        val latest = _users.value.firstOrNull { it.userId == uid } ?: profile
        val nowMillis = System.currentTimeMillis()
        val todayKey = UserProfile.currentLocalDayKey(nowMillis)
        val hasPendingWithdrawal = _transactions.value.any {
            it.userId == uid && it.txType == "WITHDRAW" && it.status.uppercase() == "PENDING"
        }
        if (hasPendingWithdrawal) {
            return Result.failure(
                IllegalArgumentException(
                    "Your previous withdrawal is still PENDING approval. You can place a new withdrawal only after your first withdrawal succeeds."
                )
            )
        }
        val earningsAvailable = latest.totalWithdrawableEarningsUsdt
        val safeMin = minWithdrawalUsdt.coerceAtLeast(UserProfile.MIN_EARNINGS_WITHDRAW_USDT)
        val safeFeePct = withdrawalFeePercent.coerceIn(0.0, 50.0)
        val feeUsdt = UserProfile.calculateWithdrawalFeeUsdt(amount, safeFeePct)
        val netPayoutUsdt = (amount - feeUsdt).coerceAtLeast(0.0)
        if (amount < safeMin) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal from Earnings Wallet is ${"%.2f".format(safeMin)} USDT."))
        }
        if (amount > earningsAvailable + 0.0001) {
            return Result.failure(
                IllegalArgumentException(
                    "Insufficient Earnings Wallet balance (available ${"%.2f".format(earningsAvailable)} USDT). Trade with your Main Wallet USDT to earn profits before withdrawing."
                )
            )
        }
        val deductFromSales = minOf(latest.nftSalesEarningsUsdt, amount)
        val remAfterSales = (amount - deductFromSales).coerceAtLeast(0.0)
        val deductFromReferral = minOf(latest.referralEarningsUsdt, remAfterSales)

        val newSalesEarnings = (latest.nftSalesEarningsUsdt - deductFromSales).coerceAtLeast(0.0)
        val newReferralEarnings = (latest.referralEarningsUsdt - deductFromReferral).coerceAtLeast(0.0)
        val now = Timestamp.now()
        updateUserLocked(uid) { user ->
            user.copy(
                nftSalesEarningsUsdt = newSalesEarnings,
                referralEarningsUsdt = newReferralEarnings,
                lastWithdrawalDay = todayKey,
                lastWithdrawalAtMillis = nowMillis,
                updatedAt = now
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "WITHDRAW",
            title = "Withdraw ${"%.2f".format(amount)} USDT • Net ${"%.2f".format(netPayoutUsdt)} USDT ($chain)".take(100),
            amount = amount,
            currency = "USDT",
            gasFee = feeUsdt.coerceIn(0.0, 10000.0),
            chain = chain,
            counterparty = cleanDest,
            nftId = null,
            status = "PENDING"
        )
        persistLocked()
        Result.success(Unit)
    }

    fun adminReviewWithdrawal(txId: String, targetStatus: String): Result<Double> = synchronized(lock) {
        val tx = _transactions.value.firstOrNull { it.id == txId && it.txType == "WITHDRAW" }
            ?: return Result.failure(IllegalArgumentException("Withdrawal request not found."))
        val normalizedTarget = targetStatus.uppercase()
        if (normalizedTarget !in listOf("CONFIRMED", "PENDING", "REJECTED")) {
            return Result.failure(IllegalArgumentException("Unsupported withdrawal status: $targetStatus"))
        }
        val currentStatus = tx.status.uppercase()
        if (currentStatus == normalizedTarget) return Result.success(tx.amount)

        val now = Timestamp.now()
        _transactions.value = _transactions.value.map {
            if (it.id == txId) it.copy(status = normalizedTarget) else it
        }
        updateUserLocked(tx.userId) { user ->
            var nextSales = user.nftSalesEarningsUsdt
            var nextRef = user.referralEarningsUsdt
            var nextWithdrawnUsd = user.totalWithdrawnUsd
            var nextWithdrawCount = user.withdrawalCount
            var nextLastWithdrawDay = user.lastWithdrawalDay
            var nextLastWithdrawAtMs = user.lastWithdrawalAtMillis

            if (currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED") {
                nextWithdrawnUsd += tx.amount
                nextWithdrawCount += 1L
            } else if (currentStatus == "CONFIRMED" && normalizedTarget != "CONFIRMED") {
                nextWithdrawnUsd = (nextWithdrawnUsd - tx.amount).coerceAtLeast(0.0)
                nextWithdrawCount = (nextWithdrawCount - 1L).coerceAtLeast(0L)
            }

            if (currentStatus != "REJECTED" && normalizedTarget == "REJECTED") {
                nextSales += tx.amount
                nextLastWithdrawDay = 0L
                nextLastWithdrawAtMs = 0L
            } else if (currentStatus == "REJECTED" && normalizedTarget != "REJECTED") {
                val d1 = minOf(nextSales, tx.amount)
                val r1 = (tx.amount - d1).coerceAtLeast(0.0)
                val d2 = minOf(nextRef, r1)
                nextSales = (nextSales - d1).coerceAtLeast(0.0)
                nextRef = (nextRef - d2).coerceAtLeast(0.0)
            }

            user.copy(
                nftSalesEarningsUsdt = nextSales,
                referralEarningsUsdt = nextRef,
                totalWithdrawnUsd = nextWithdrawnUsd,
                withdrawalCount = nextWithdrawCount,
                lastWithdrawalDay = nextLastWithdrawDay,
                lastWithdrawalAtMillis = nextLastWithdrawAtMs,
                updatedAt = now
            )
        }
        persistLocked()
        Result.success(tx.amount)
    }

    fun adminReviewTransfer(txId: String, targetStatus: String): Result<String> = synchronized(lock) {
        val tx = _transactions.value.firstOrNull {
            it.id == txId && it.txType == "SEND" && it.chain == "Internal Transfer"
        } ?: return Result.failure(IllegalArgumentException("P2P transfer request not found."))
        val normalizedTarget = targetStatus.uppercase()
        if (normalizedTarget !in listOf("CONFIRMED", "PENDING", "REJECTED")) {
            return Result.failure(IllegalArgumentException("Unsupported transfer status: $targetStatus"))
        }
        val currentStatus = tx.status.uppercase()
        if (currentStatus == normalizedTarget) return Result.success("Transfer is already $normalizedTarget")

        val queryKey = tx.counterpartyAddress.trim().lowercase()
        val queryDigits = tx.counterpartyAddress.filter { it.isDigit() }
        val recipient = _users.value.firstOrNull { u ->
            u.userId != tx.userId && (
                (queryDigits.length >= 6 && u.effectiveWalletNumber == queryDigits) ||
                    (queryKey.isNotEmpty() && (
                        u.referralCode.trim().lowercase() == queryKey ||
                            u.email?.trim()?.lowercase() == queryKey ||
                            u.walletAddress.trim().lowercase() == queryKey ||
                            u.username?.trim()?.lowercase() == queryKey ||
                            u.userId.trim().lowercase() == queryKey
                        ))
                )
        }
        if (currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED" && recipient == null) {
            return Result.failure(
                IllegalArgumentException("Recipient '${tx.counterpartyAddress}' not found in registered accounts. Verify Unique Wallet Number or Reject & Refund.")
            )
        }

        val now = Timestamp.now()
        _transactions.value = _transactions.value.map {
            if (it.id == txId) it.copy(status = normalizedTarget) else it
        }

        if (currentStatus != "REJECTED" && normalizedTarget == "REJECTED") {
            updateUserLocked(tx.userId) { user ->
                user.copy(usdcBalance = user.usdcBalance + tx.amount, updatedAt = now)
            }
        } else if (currentStatus == "REJECTED" && normalizedTarget != "REJECTED") {
            updateUserLocked(tx.userId) { user ->
                val d1 = minOf(user.usdcBalance, tx.amount)
                val r1 = (tx.amount - d1).coerceAtLeast(0.0)
                val d2 = minOf(user.nftSalesEarningsUsdt, r1)
                val r2 = (r1 - d2).coerceAtLeast(0.0)
                val d3 = minOf(user.referralEarningsUsdt, r2)
                user.copy(
                    usdcBalance = (user.usdcBalance - d1).coerceAtLeast(0.0),
                    nftSalesEarningsUsdt = (user.nftSalesEarningsUsdt - d2).coerceAtLeast(0.0),
                    referralEarningsUsdt = (user.referralEarningsUsdt - d3).coerceAtLeast(0.0),
                    updatedAt = now
                )
            }
        }

        var recipientLabel = tx.counterpartyAddress
        if (currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED" && recipient != null) {
            recipientLabel = recipient.displayName.ifBlank { recipient.email ?: recipient.userId.take(10) }
            updateUserLocked(recipient.userId) { u ->
                u.copy(usdcBalance = u.usdcBalance + tx.amount, updatedAt = now)
            }
            val sender = _users.value.firstOrNull { it.userId == tx.userId }
            val senderName = sender?.displayName?.ifBlank { tx.userId.take(10) } ?: tx.userId.take(10)
            val senderWalletNum = sender?.effectiveWalletNumber ?: NovaCatalog.generateWalletNumber(tx.userId)
            appendTxLocked(
                uid = recipient.userId,
                txType = "REWARD",
                title = "P2P Received ${"%,.2f".format(tx.amount)} USDT from $senderName (Main Wallet)".take(100),
                amount = tx.amount,
                currency = "USDT",
                gasFee = 0.0,
                chain = "Internal Transfer",
                counterparty = senderWalletNum,
                nftId = null,
                status = "CONFIRMED"
            )
        } else if (currentStatus == "CONFIRMED" && normalizedTarget != "CONFIRMED" && recipient != null) {
            recipientLabel = recipient.displayName.ifBlank { recipient.userId.take(10) }
            updateUserLocked(recipient.userId) { u ->
                u.copy(usdcBalance = (u.usdcBalance - tx.amount).coerceAtLeast(0.0), updatedAt = now)
            }
        }

        persistLocked()
        val msg = when (normalizedTarget) {
            "CONFIRMED" -> "Transfer approved! +${"%,.2f".format(tx.amount)} USDT credited to $recipientLabel"
            "PENDING" -> "Transfer moved to PENDING (${"%,.2f".format(tx.amount)} USDT)"
            else -> "Transfer rejected & ${"%,.2f".format(tx.amount)} USDT refunded to sender"
        }
        Result.success(msg)
    }

    fun connectWeb3Wallet(uid: String, provider: String, customAddress: String?): Result<Unit> = synchronized(lock) {
        val addr = customAddress?.trim()?.takeIf { it.length in 8..64 }
            ?: NovaCatalog.generateWalletAddress("$uid:$provider")
        updateUserLocked(uid) { it.copy(connectedProvider = provider, walletAddress = addr, updatedAt = Timestamp.now()) }
        persistLocked()
        Result.success(Unit)
    }

    fun updateSecuritySettings(uid: String, biometricEnabled: Boolean, newPin: String?): Result<Unit> = synchronized(lock) {
        val pinHash = if (newPin != null) {
            if (newPin.length != 6 || !newPin.all { it.isDigit() }) {
                return Result.failure(IllegalArgumentException("PIN must be 6 digits."))
            }
            NovaCatalog.hashPin(newPin)
        } else null
        updateUserLocked(uid) {
            it.copy(
                biometricEnabled = biometricEnabled,
                pinHash = pinHash ?: it.pinHash,
                updatedAt = Timestamp.now()
            )
        }
        persistLocked()
        Result.success(Unit)
    }

    fun claimDailyCheckIn(uid: String, profile: UserProfile, rewardPoints: Long): Result<Long> = synchronized(lock) {
        val today = System.currentTimeMillis() / 86_400_000L
        if (profile.lastCheckInDay >= today) {
            return Result.failure(IllegalArgumentException("Today's check-in reward has already been claimed."))
        }
        val nextStreak = if (profile.lastCheckInDay == today - 1L) profile.checkInStreak + 1L else 1L
        val bonus = rewardPoints + (nextStreak.coerceAtMost(7L) - 1L) * 10L
        updateUserLocked(uid) {
            it.copy(
                checkInStreak = nextStreak,
                lastCheckInDay = today,
                novaPoints = it.novaPoints + bonus,
                updatedAt = Timestamp.now()
            )
        }
        appendTxLocked(
            uid = uid,
            txType = "REWARD",
            title = "Day $nextStreak Check-In Bonus",
            amount = bonus.toDouble(),
            currency = "Pts",
            gasFee = 0.0,
            chain = "USDT",
            counterparty = "LunaRewardsVault",
            nftId = null
        )
        persistLocked()
        Result.success(bonus)
    }

    fun applyReferralCode(
        uid: String,
        profile: UserProfile,
        code: String,
        @Suppress("UNUSED_PARAMETER") bonusPoints: Long = 0L,
        welcomeBonusUsdt: Double = 5.0,
        referrerBonusUsdt: Double = 15.0
    ): Result<Boolean> = synchronized(lock) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.length !in 4..24) return Result.failure(IllegalArgumentException("Enter a valid referral code."))
        if (cleanCode == profile.referralCode) return Result.failure(IllegalArgumentException("Cannot apply your own referral code."))
        if (!profile.referredByCode.isNullOrBlank()) return Result.failure(IllegalArgumentException("Referral code already linked."))
        val latest = _users.value.firstOrNull { it.userId == uid } ?: profile
        val qualifiesNow = latest.totalDepositedUsd >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT
        val bonusNow = if (qualifiesNow) welcomeBonusUsdt.coerceAtLeast(0.0) else 0.0
        val now = Timestamp.now()
        updateUserLocked(uid) {
            it.copy(
                referredByCode = cleanCode,
                referralEarningsUsdt = it.referralEarningsUsdt + bonusNow,
                commissionEarnedEth = it.commissionEarnedEth + bonusNow,
                updatedAt = now
            )
        }
        if (bonusNow > 0.0) {
            appendTxLocked(
                uid = uid,
                txType = "REWARD",
                title = "Referral Deposit Bonus ($cleanCode • 100+ USDT)",
                amount = bonusNow,
                currency = "USDT",
                gasFee = 0.0,
                chain = "BEP20 (BNB)",
                counterparty = cleanCode,
                nftId = null
            )
            val referrer = _users.value.firstOrNull { it.referralCode.equals(cleanCode, ignoreCase = true) && it.userId != uid }
            val safeReferrerBonus = referrerBonusUsdt.coerceAtLeast(0.0)
            if (referrer != null && safeReferrerBonus > 0.0) {
                updateUserLocked(referrer.userId) {
                    it.copy(
                        invitedCount = it.invitedCount + 1L,
                        activeTradersCount = it.activeTradersCount + 1L,
                        referralEarningsUsdt = it.referralEarningsUsdt + safeReferrerBonus,
                        commissionEarnedEth = it.commissionEarnedEth + safeReferrerBonus,
                        updatedAt = now
                    )
                }
                appendTxLocked(
                    uid = referrer.userId,
                    txType = "REWARD",
                    title = "Referral Bonus (${profile.displayName} deposited 100+ USDT)".take(100),
                    amount = safeReferrerBonus,
                    currency = "USDT",
                    gasFee = 0.0,
                    chain = "BEP20 (BNB)",
                    counterparty = profile.referralCode,
                    nftId = null
                )
            }
        }
        persistLocked()
        Result.success(bonusNow > 0.0)
    }

    fun updateUserProfile(
        uid: String,
        displayName: String,
        username: String?,
        phoneNumber: String?,
        countryCode: String?
    ): Result<Unit> = synchronized(lock) {
        val cleanName = displayName.trim().take(60)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        val cleanUsername = username?.trim()?.removePrefix("@")?.takeIf { it.isNotBlank() }?.take(40)
        val cleanPhone = phoneNumber?.trim()?.takeIf { it.isNotBlank() }?.take(24)
        val cleanCountry = countryCode?.trim()?.takeIf { it.isNotBlank() }?.take(64)
        updateUserLocked(uid) { current ->
            current.copy(
                displayName = cleanName,
                username = cleanUsername ?: current.username,
                phoneNumber = cleanPhone ?: current.phoneNumber,
                countryCode = cleanCountry ?: current.countryCode,
                updatedAt = Timestamp.now()
            )
        }
        persistLocked()
        Result.success(Unit)
    }

    fun redeemReward(uid: String, profile: UserProfile, reward: RewardOption): Result<String> = synchronized(lock) {
        if (profile.novaPoints < reward.costPoints) {
            return Result.failure(IllegalArgumentException("Not enough reward points."))
        }
        val voucher = "LUNA-${reward.id.take(4).uppercase()}-${(1000..9999).random()}"
        val redemption = RewardRedemption(
            id = "red_${UUID.randomUUID().toString().take(10)}",
            userId = uid,
            rewardId = reward.id,
            rewardTitle = reward.title,
            pointsSpent = reward.costPoints,
            voucherCode = voucher,
            status = "ACTIVE",
            createdAt = Timestamp.now()
        )
        _redemptions.value = listOf(redemption) + _redemptions.value
        updateUserLocked(uid) { it.copy(novaPoints = (it.novaPoints - reward.costPoints).coerceAtLeast(0L), updatedAt = Timestamp.now()) }
        persistLocked()
        Result.success(voucher)
    }

    fun addPriceAlert(uid: String, collectionName: String, targetFloorEth: Double, condition: String): Result<Unit> = synchronized(lock) {
        if (targetFloorEth <= 0.0) return Result.failure(IllegalArgumentException("Target price must be positive."))
        val now = Timestamp.now()
        val alert = PriceAlert(
            id = "alert_${UUID.randomUUID().toString().take(10)}",
            userId = uid,
            collectionName = collectionName.take(80),
            targetFloorEth = targetFloorEth,
            condition = condition,
            active = true,
            createdAt = now,
            updatedAt = now
        )
        _alerts.value = listOf(alert) + _alerts.value
        persistLocked()
        Result.success(Unit)
    }

    fun togglePriceAlert(alertId: String, active: Boolean): Result<Unit> = synchronized(lock) {
        _alerts.value = _alerts.value.map { if (it.id == alertId) it.copy(active = active, updatedAt = Timestamp.now()) else it }
        persistLocked()
        Result.success(Unit)
    }

    fun deletePriceAlert(alertId: String): Result<Unit> = synchronized(lock) {
        _alerts.value = _alerts.value.filterNot { it.id == alertId }
        persistLocked()
        Result.success(Unit)
    }

    // --- Admin Controls (Shared on-device for standalone NovaNFT Admin app) ---
    fun adminUpdateConfig(commission: Double, referralBonus: Long, checkInBonus: Long, bannerTitle: String): Result<Unit> = synchronized(lock) {
        _platformConfig.value = PlatformConfig(
            id = "marketplace",
            publicConfig = true,
            commissionPercent = commission.coerceIn(0.0, 20.0),
            referralBonusPoints = referralBonus.coerceIn(0L, 100000L),
            dailyCheckInPoints = checkInBonus.coerceIn(0L, 10000L),
            featuredBannerTitle = bannerTitle.trim().ifBlank { "Genesis Nebula Drop" }.take(100),
            updatedAt = Timestamp.now()
        )
        persistLocked()
        Result.success(Unit)
    }

    fun adminCreateNft(
        adminActorId: String,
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
    ): Result<NftItem> = synchronized(lock) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("NFT title is required."))
        if (priceUsdt <= 0.0) return Result.failure(IllegalArgumentException("USDT price must be greater than zero."))
        val now = Timestamp.now()
        val id = "admin_nft_${UUID.randomUUID().toString().take(12)}"
        val ipfsCid = NovaCatalog.generateIpfsCid("$cleanTitle:$collectionName:${now.seconds}")
        val newNft = NftItem(
            id = id,
            creatorId = adminActorId.ifBlank { "luna_admin" },
            creatorName = "AetherNFT Official",
            originCreator = "AetherNFT Official",
            ownerId = adminActorId.ifBlank { "luna_admin" },
            ownerName = "AetherNFT Marketplace",
            title = cleanTitle.take(80),
            description = description.trim().ifBlank { "Official AetherNFT USDT-verified digital collectible." }.take(600),
            collectionName = collectionName.trim().ifBlank { "AetherNFT Genesis" }.take(80),
            category = if (category in NovaCatalog.categories.drop(1)) category else "Digital Art",
            rarity = if (rarity in NovaCatalog.rarities.drop(1)) rarity else "Rare",
            mediaType = "Image",
            mediaResKey = mediaResKey.ifBlank { "img_nft_cyber_dragon" },
            localMediaUri = localMediaUri?.take(500),
            ipfsCid = ipfsCid,
            blockchain = if (blockchain in NovaCatalog.blockchains.drop(1)) blockchain else "Polygon",
            listingType = if (listingType == "AUCTION") "AUCTION" else "BUY_NOW",
            priceCrypto = priceUsdt,
            currencySymbol = "USDT",
            highestBid = 0.0,
            royaltyPercent = royaltyPercent.coerceIn(0, 25).toLong(),
            listed = listed,
            verified = verified,
            featured = featured,
            visibility = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
            traits = listOf("Edition: Official", "Rarity: $rarity", "Currency: USDT"),
            showcaseOnly = false,
            createdAt = now,
            updatedAt = now
        )
        _nfts.value = listOf(newNft) + _nfts.value
        persistLocked()
        Result.success(newNft)
    }

    fun adminUpdateNftPrice(nftId: String, newPriceUsdt: Double, listingType: String): Result<Unit> = synchronized(lock) {
        if (newPriceUsdt <= 0.0) return Result.failure(IllegalArgumentException("Price must be greater than zero."))
        _nfts.value = _nfts.value.map {
            if (it.id == nftId) it.copy(
                priceCrypto = newPriceUsdt,
                currencySymbol = "USDT",
                listingType = if (listingType == "AUCTION") "AUCTION" else "BUY_NOW",
                updatedAt = Timestamp.now()
            ) else it
        }
        persistLocked()
        Result.success(Unit)
    }

    fun adminUpsertCatalogNftPrice(
        adminActorId: String,
        nft: NftItem,
        newPriceUsdt: Double,
        listingType: String
    ): Result<Unit> = synchronized(lock) {
        if (newPriceUsdt <= 0.0) return Result.failure(IllegalArgumentException("Price must be greater than zero."))
        val exists = _nfts.value.any { it.id == nft.id }
        if (exists) {
            return adminUpdateNftPrice(nft.id, newPriceUsdt, listingType)
        }
        val now = Timestamp.now()
        val liveCopy = nft.copy(
            creatorId = adminActorId,
            ownerId = adminActorId,
            ownerName = "LunaNFT Marketplace",
            priceCrypto = newPriceUsdt,
            currencySymbol = "USDT",
            listingType = if (listingType == "AUCTION") "AUCTION" else "BUY_NOW",
            listed = true,
            verified = true,
            visibility = "PUBLIC",
            showcaseOnly = false,
            createdAt = now,
            updatedAt = now
        )
        _nfts.value = listOf(liveCopy) + _nfts.value
        persistLocked()
        Result.success(Unit)
    }

    fun adminModerateNft(nftId: String, verified: Boolean, featured: Boolean, listed: Boolean, visibility: String): Result<Unit> = synchronized(lock) {
        _nfts.value = _nfts.value.map {
            if (it.id == nftId) it.copy(
                verified = verified,
                featured = featured,
                listed = listed,
                visibility = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                updatedAt = Timestamp.now()
            ) else it
        }
        persistLocked()
        Result.success(Unit)
    }

    fun adminDeleteNft(nftId: String): Result<Unit> = synchronized(lock) {
        _nfts.value = _nfts.value.filterNot { it.id == nftId }
        persistLocked()
        Result.success(Unit)
    }

    fun adminAdjustUserPoints(userId: String, newPoints: Long): Result<Unit> = synchronized(lock) {
        updateUserLocked(userId) { it.copy(novaPoints = newPoints.coerceAtLeast(0L), updatedAt = Timestamp.now()) }
        persistLocked()
        Result.success(Unit)
    }

    fun adminAdjustUserUsdt(userId: String, newUsdtBalance: Double): Result<Unit> = synchronized(lock) {
        val safeUsdt = newUsdtBalance.coerceAtLeast(0.0)
        updateUserLocked(userId) { it.copy(usdcBalance = safeUsdt, updatedAt = Timestamp.now()) }
        persistLocked()
        Result.success(Unit)
    }

    fun adminAdjustUserEarnings(
        userId: String,
        referralEarningsUsdt: Double,
        nftSalesEarningsUsdt: Double
    ): Result<Unit> = synchronized(lock) {
        updateUserLocked(userId) {
            it.copy(
                referralEarningsUsdt = referralEarningsUsdt.coerceAtLeast(0.0),
                nftSalesEarningsUsdt = nftSalesEarningsUsdt.coerceAtLeast(0.0),
                updatedAt = Timestamp.now()
            )
        }
        persistLocked()
        Result.success(Unit)
    }

    fun adminBulkAdjustAllNftPrices(percentChange: Float): Result<Int> = synchronized(lock) {
        val factor = (1.0 + (percentChange.coerceIn(-95f, 100f) / 100.0)).coerceAtLeast(0.05)
        var count = 0
        _nfts.value = _nfts.value.map { nft ->
            if (!nft.showcaseOnly) {
                count++
                val nextPrice = (nft.priceCrypto * factor).coerceAtLeast(1.0)
                nft.copy(priceCrypto = kotlin.math.round(nextPrice * 100.0) / 100.0, updatedAt = Timestamp.now())
            } else nft
        }
        persistLocked()
        Result.success(count)
    }

    fun adminPublishAnnouncement(title: String, message: String, createdBy: String): Result<Unit> = synchronized(lock) {
        val ann = PlatformAnnouncement(
            id = "ann_${UUID.randomUUID().toString().take(10)}",
            title = title.trim().take(100),
            message = message.trim().take(400),
            published = true,
            createdBy = createdBy,
            createdAt = Timestamp.now()
        )
        _announcements.value = listOf(ann) + _announcements.value
        persistLocked()
        Result.success(Unit)
    }

    fun adminToggleAnnouncement(id: String, published: Boolean): Result<Unit> = synchronized(lock) {
        _announcements.value = _announcements.value.map { if (it.id == id) it.copy(published = published) else it }
        persistLocked()
        Result.success(Unit)
    }

    fun adminDeleteAnnouncement(id: String): Result<Unit> = synchronized(lock) {
        _announcements.value = _announcements.value.filterNot { it.id == id }
        persistLocked()
        Result.success(Unit)
    }

    private fun updateUserLocked(uid: String, transform: (UserProfile) -> UserProfile) {
        _users.value = _users.value.map { if (it.userId == uid) transform(it) else it }
    }

    private fun appendTxLocked(
        uid: String,
        txType: String,
        title: String,
        amount: Double,
        currency: String,
        gasFee: Double,
        chain: String,
        counterparty: String,
        nftId: String?,
        status: String = "CONFIRMED"
    ) {
        val tx = WalletTransaction(
            id = "tx_${UUID.randomUUID().toString().take(12)}",
            userId = uid,
            txType = txType,
            title = title.take(100),
            amount = amount.coerceAtLeast(0.0),
            currency = currency.take(16),
            gasFee = gasFee.coerceAtLeast(0.0),
            chain = chain.take(32),
            counterpartyAddress = counterparty.take(100),
            txHash = NovaCatalog.generateTxHash("$uid:$title:${System.currentTimeMillis()}"),
            nftId = nftId,
            status = status,
            createdAt = Timestamp.now()
        )
        _transactions.value = listOf(tx) + _transactions.value
    }

    private fun balanceForSymbol(profile: UserProfile, symbol: String): Double = when (symbol.uppercase()) {
        "USDT", "USDC" -> profile.usdcBalance
        "ETH" -> profile.ethBalance
        "MATIC" -> profile.maticBalance
        "BNB" -> profile.bnbBalance
        "SOL" -> profile.solBalance
        else -> profile.usdcBalance
    }

    private fun withUpdatedBalance(profile: UserProfile, symbol: String, newValue: Double): UserProfile = when (symbol.uppercase()) {
        "USDT", "USDC" -> profile.copy(usdcBalance = newValue)
        "ETH" -> profile.copy(ethBalance = newValue)
        "MATIC" -> profile.copy(maticBalance = newValue)
        "BNB" -> profile.copy(bnbBalance = newValue)
        "SOL" -> profile.copy(solBalance = newValue)
        else -> profile.copy(usdcBalance = newValue)
    }

    private fun shortHash(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(16)
    }

    // --- JSON Serialization Helpers ---
    private fun serializeUsers(list: List<UserProfile>): String {
        val arr = JSONArray()
        list.forEach { u ->
            arr.put(JSONObject().apply {
                put("id", u.id)
                put("userId", u.userId)
                put("displayName", u.displayName)
                put("username", u.username ?: "")
                put("email", u.email ?: "")
                put("countryCode", u.countryCode ?: "")
                put("phoneNumber", u.phoneNumber ?: "")
                put("passwordHash", u.passwordHash ?: "")
                put("walletAddress", u.walletAddress)
                put("walletNumber", u.effectiveWalletNumber)
                put("connectedProvider", u.connectedProvider)
                put("ethBalance", u.ethBalance)
                put("maticBalance", u.maticBalance)
                put("bnbBalance", u.bnbBalance)
                put("solBalance", u.solBalance)
                put("usdcBalance", u.usdcBalance)
                put("novaPoints", u.novaPoints)
                put("referralCode", u.referralCode)
                put("referredByCode", u.referredByCode ?: "")
                put("invitedCount", u.invitedCount)
                put("activeTradersCount", u.activeTradersCount)
                put("commissionEarnedEth", u.commissionEarnedEth)
                put("checkInStreak", u.checkInStreak)
                put("lastCheckInDay", u.lastCheckInDay)
                put("biometricEnabled", u.biometricEnabled)
                put("pinHash", u.pinHash ?: "")
                put("totalDepositedUsd", u.totalDepositedUsd)
                put("depositCount", u.depositCount)
                put("totalWithdrawnUsd", u.totalWithdrawnUsd)
                put("withdrawalCount", u.withdrawalCount)
                put("referralEarningsUsdt", u.referralEarningsUsdt)
                put("nftSalesEarningsUsdt", u.nftSalesEarningsUsdt)
                put("lastWithdrawalDay", u.lastWithdrawalDay)
                put("lastWithdrawalAtMillis", u.lastWithdrawalAtMillis)
                put("createdAtSec", u.createdAt?.seconds ?: 0L)
            })
        }
        return arr.toString()
    }

    private fun parseUsers(raw: String?): List<UserProfile> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val sec = o.optLong("createdAtSec", 0L)
                val ts = if (sec > 0L) Timestamp(sec, 0) else null
                UserProfile(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    displayName = o.optString("displayName", "Luna Collector"),
                    username = o.optString("username").takeIf { it.isNotBlank() },
                    email = o.optString("email").takeIf { it.isNotBlank() },
                    countryCode = o.optString("countryCode").takeIf { it.isNotBlank() },
                    phoneNumber = o.optString("phoneNumber").takeIf { it.isNotBlank() },
                    passwordHash = o.optString("passwordHash").takeIf { it.isNotBlank() },
                    walletAddress = o.optString("walletAddress", "T0000...0000"),
                    walletNumber = o.optString("walletNumber").takeIf { it.isNotBlank() },
                    connectedProvider = o.optString("connectedProvider", "LunaVault"),
                    ethBalance = o.optDouble("ethBalance", 0.0),
                    maticBalance = o.optDouble("maticBalance", 0.0),
                    bnbBalance = o.optDouble("bnbBalance", 0.0),
                    solBalance = o.optDouble("solBalance", 0.0),
                    usdcBalance = o.optDouble("usdcBalance", 0.0),
                    novaPoints = o.optLong("novaPoints", 0L),
                    referralCode = o.optString("referralCode", "LUNA1000"),
                    referredByCode = o.optString("referredByCode").takeIf { it.isNotBlank() },
                    invitedCount = o.optLong("invitedCount", 0L),
                    activeTradersCount = o.optLong("activeTradersCount", 0L),
                    commissionEarnedEth = o.optDouble("commissionEarnedEth", 0.0),
                    checkInStreak = o.optLong("checkInStreak", 0L),
                    lastCheckInDay = o.optLong("lastCheckInDay", 0L),
                    biometricEnabled = o.optBoolean("biometricEnabled", false),
                    pinHash = o.optString("pinHash").takeIf { it.isNotBlank() },
                    totalDepositedUsd = o.optDouble("totalDepositedUsd", 0.0),
                    depositCount = o.optLong("depositCount", 0L),
                    totalWithdrawnUsd = o.optDouble("totalWithdrawnUsd", 0.0),
                    withdrawalCount = o.optLong("withdrawalCount", 0L),
                    referralEarningsUsdt = o.optDouble("referralEarningsUsdt", 0.0),
                    nftSalesEarningsUsdt = o.optDouble("nftSalesEarningsUsdt", 0.0),
                    lastWithdrawalDay = o.optLong("lastWithdrawalDay", 0L),
                    lastWithdrawalAtMillis = o.optLong("lastWithdrawalAtMillis", 0L),
                    createdAt = ts,
                    updatedAt = ts
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeNfts(list: List<NftItem>): String {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("creatorId", n.creatorId)
                put("creatorName", n.creatorName)
                put("originCreator", n.originCreator)
                put("ownerId", n.ownerId)
                put("ownerName", n.ownerName)
                put("title", n.title)
                put("description", n.description)
                put("collectionName", n.collectionName)
                put("category", n.category)
                put("rarity", n.rarity)
                put("mediaType", n.mediaType)
                put("mediaResKey", n.mediaResKey)
                put("localMediaUri", n.localMediaUri ?: "")
                put("ipfsCid", n.ipfsCid)
                put("blockchain", n.blockchain)
                put("listingType", n.listingType)
                put("priceCrypto", n.priceCrypto)
                put("currencySymbol", n.currencySymbol)
                put("highestBid", n.highestBid)
                put("highestBidderId", n.highestBidderId ?: "")
                put("royaltyPercent", n.royaltyPercent)
                put("listed", n.listed)
                put("verified", n.verified)
                put("featured", n.featured)
                put("visibility", n.visibility)
                put("traits", JSONArray(n.traits))
                put("createdAtSec", n.createdAt?.seconds ?: 0L)
            })
        }
        return arr.toString()
    }

    private fun parseNfts(raw: String?): List<NftItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val tArr = o.optJSONArray("traits") ?: JSONArray()
                val traits = (0 until tArr.length()).map { tArr.optString(it) }
                val sec = o.optLong("createdAtSec", 0L)
                val ts = if (sec > 0L) Timestamp(sec, 0) else null
                NftItem(
                    id = o.optString("id"),
                    creatorId = o.optString("creatorId"),
                    creatorName = o.optString("creatorName"),
                    originCreator = o.optString("originCreator"),
                    ownerId = o.optString("ownerId"),
                    ownerName = o.optString("ownerName"),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    collectionName = o.optString("collectionName"),
                    category = o.optString("category", "Digital Art"),
                    rarity = o.optString("rarity", "Rare"),
                    mediaType = o.optString("mediaType", "Image"),
                    mediaResKey = o.optString("mediaResKey", "img_nft_cyber_oni"),
                    localMediaUri = o.optString("localMediaUri").takeIf { it.isNotBlank() },
                    ipfsCid = o.optString("ipfsCid"),
                    blockchain = o.optString("blockchain", "Polygon"),
                    listingType = o.optString("listingType", "BUY_NOW"),
                    priceCrypto = o.optDouble("priceCrypto", 0.0),
                    currencySymbol = o.optString("currencySymbol", "ETH"),
                    highestBid = o.optDouble("highestBid", 0.0),
                    highestBidderId = o.optString("highestBidderId").takeIf { it.isNotBlank() },
                    royaltyPercent = o.optLong("royaltyPercent", 7L),
                    listed = o.optBoolean("listed", true),
                    verified = o.optBoolean("verified", false),
                    featured = o.optBoolean("featured", false),
                    visibility = o.optString("visibility", "PUBLIC"),
                    traits = traits,
                    createdAt = ts,
                    updatedAt = ts,
                    showcaseOnly = false
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeTransactions(list: List<WalletTransaction>): String {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("userId", t.userId)
                put("txType", t.txType)
                put("title", t.title)
                put("amount", t.amount)
                put("currency", t.currency)
                put("gasFee", t.gasFee)
                put("chain", t.chain)
                put("counterpartyAddress", t.counterpartyAddress)
                put("txHash", t.txHash)
                put("nftId", t.nftId ?: "")
                put("status", t.status)
                put("createdAtSec", t.createdAt?.seconds ?: 0L)
            })
        }
        return arr.toString()
    }

    private fun parseTransactions(raw: String?): List<WalletTransaction> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val sec = o.optLong("createdAtSec", 0L)
                WalletTransaction(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    txType = o.optString("txType", "PURCHASE"),
                    title = o.optString("title"),
                    amount = o.optDouble("amount", 0.0),
                    currency = o.optString("currency", "ETH"),
                    gasFee = o.optDouble("gasFee", 0.0),
                    chain = o.optString("chain", "Polygon"),
                    counterpartyAddress = o.optString("counterpartyAddress"),
                    txHash = o.optString("txHash"),
                    nftId = o.optString("nftId").takeIf { it.isNotBlank() },
                    status = o.optString("status", "CONFIRMED"),
                    createdAt = if (sec > 0L) Timestamp(sec, 0) else null
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeAlerts(list: List<PriceAlert>): String {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("userId", a.userId)
                put("collectionName", a.collectionName)
                put("targetFloorEth", a.targetFloorEth)
                put("condition", a.condition)
                put("active", a.active)
            })
        }
        return arr.toString()
    }

    private fun parseAlerts(raw: String?): List<PriceAlert> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PriceAlert(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    collectionName = o.optString("collectionName"),
                    targetFloorEth = o.optDouble("targetFloorEth", 1.0),
                    condition = o.optString("condition", "BELOW"),
                    active = o.optBoolean("active", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeRedemptions(list: List<RewardRedemption>): String {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("userId", r.userId)
                put("rewardId", r.rewardId)
                put("rewardTitle", r.rewardTitle)
                put("pointsSpent", r.pointsSpent)
                put("voucherCode", r.voucherCode)
                put("status", r.status)
            })
        }
        return arr.toString()
    }

    private fun parseRedemptions(raw: String?): List<RewardRedemption> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RewardRedemption(
                    id = o.optString("id"),
                    userId = o.optString("userId"),
                    rewardId = o.optString("rewardId"),
                    rewardTitle = o.optString("rewardTitle"),
                    pointsSpent = o.optLong("pointsSpent", 0L),
                    voucherCode = o.optString("voucherCode"),
                    status = o.optString("status", "ACTIVE")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeConfig(c: PlatformConfig): String = JSONObject().apply {
        put("commissionPercent", c.commissionPercent)
        put("referralBonusPoints", c.referralBonusPoints)
        put("dailyCheckInPoints", c.dailyCheckInPoints)
        put("featuredBannerTitle", c.featuredBannerTitle)
    }.toString()

    private fun parseConfig(raw: String?): PlatformConfig {
        if (raw.isNullOrBlank()) return PlatformConfig()
        return runCatching {
            val o = JSONObject(raw)
            PlatformConfig(
                id = "marketplace",
                publicConfig = true,
                commissionPercent = o.optDouble("commissionPercent", 0.0),
                referralBonusPoints = o.optLong("referralBonusPoints", 0L),
                dailyCheckInPoints = o.optLong("dailyCheckInPoints", 50L),
                featuredBannerTitle = o.optString("featuredBannerTitle", "Genesis Nebula Drop")
            )
        }.getOrDefault(PlatformConfig())
    }

    private fun serializeAnnouncements(list: List<PlatformAnnouncement>): String {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("title", a.title)
                put("message", a.message)
                put("published", a.published)
                put("createdBy", a.createdBy)
                put("createdAtSec", a.createdAt?.seconds ?: 0L)
            })
        }
        return arr.toString()
    }

    private fun parseAnnouncements(raw: String?): List<PlatformAnnouncement> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val sec = o.optLong("createdAtSec", 0L)
                PlatformAnnouncement(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    message = o.optString("message"),
                    published = o.optBoolean("published", true),
                    createdBy = o.optString("createdBy"),
                    createdAt = if (sec > 0L) Timestamp(sec, 0) else null
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeInstalls(list: List<AppInstallRecord>): String {
        val arr = JSONArray()
        list.forEach { rec ->
            arr.put(JSONObject().apply {
                put("id", rec.id)
                put("installId", rec.installId)
                put("userId", rec.userId ?: "")
                put("deviceModel", rec.deviceModel)
                put("countryLocale", rec.countryLocale)
                put("registered", rec.registered)
                put("installedAtSec", rec.installedAt?.seconds ?: 0L)
            })
        }
        return arr.toString()
    }

    private fun parseInstalls(raw: String?): List<AppInstallRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val sec = o.optLong("installedAtSec", 0L)
                val ts = if (sec > 0L) Timestamp(sec, 0) else null
                AppInstallRecord(
                    id = o.optString("id"),
                    installId = o.optString("installId"),
                    userId = o.optString("userId").takeIf { it.isNotBlank() },
                    deviceModel = o.optString("deviceModel", "Android Device"),
                    countryLocale = o.optString("countryLocale", "GLOBAL"),
                    registered = o.optBoolean("registered", false),
                    installedAt = ts,
                    updatedAt = ts
                )
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "novanft_local_otp_store"
        private const val KEY_ACTIVE_UID = "active_local_uid"
        private const val KEY_DEVICE_INSTALL_ID = "device_install_id"
        private const val KEY_USERS = "users_json"
        private const val KEY_NFTS = "nfts_json"
        private const val KEY_TXS = "txs_json"
        private const val KEY_ALERTS = "alerts_json"
        private const val KEY_REDEMPTIONS = "redemptions_json"
        private const val KEY_CONFIG = "config_json"
        private const val KEY_ANNOUNCEMENTS = "announcements_json"
        private const val KEY_INSTALLS = "installs_json"

        @Volatile
        private var instance: LocalNovaStore? = null

        fun getInstance(context: Context): LocalNovaStore =
            instance ?: synchronized(this) {
                instance ?: LocalNovaStore(context).also { instance = it }
            }
    }
}
