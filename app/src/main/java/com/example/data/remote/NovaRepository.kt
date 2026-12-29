package com.example.data.remote

import android.content.Context
import android.os.Build
import com.example.R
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NovaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    init {
        // Enable 100MB persistent local cache to minimize duplicate Firestore reads
        runCatching {
            db.firestoreSettings = firestoreSettings {
                setLocalCacheSettings(
                    persistentCacheSettings {
                        setSizeBytes(100L * 1024L * 1024L)
                    }
                )
            }
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Cannot observe another user's private profile." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observePublicNfts(): Flow<List<NftItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("nfts")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NftItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "nfts", uid)
        )
    }

    fun observeOwnedNfts(userId: String): Flow<List<NftItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("nfts")
                .whereEqualTo("ownerId", userId)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NftItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "nfts", uid)
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePriceAlerts(userId: String): Flow<List<PriceAlert>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/price_alerts"
        emitAll(
            db.collection("users").document(userId).collection("price_alerts")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PriceAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeRedemptions(userId: String): Flow<List<RewardRedemption>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/redemptions"
        emitAll(
            db.collection("users").document(userId).collection("redemptions")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RewardRedemption::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("platform_config").document("marketplace")
                .snapshots()
                .map { snap ->
                    snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformConfig()
                }
                .logFirestoreErrors(OperationType.GET, "platform_config/marketplace", uid)
        )
    }

    fun observeAnnouncements(): Flow<List<PlatformAnnouncement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .whereEqualTo("published", true)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlatformAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "announcements", uid)
        )
    }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        draft: com.example.data.model.RegistrationDraft? = null,
        deviceId: String? = null
    ): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "UID mismatch during profile initialization." }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val cleanUsername = draft?.username?.trim()?.takeIf { it.isNotBlank() }?.take(40)
            val cleanCountry = draft?.countryCode?.trim()?.takeIf { it.isNotBlank() }?.take(64)
            val cleanPhone = (draft?.phoneNumber?.trim()?.takeIf { it.isNotBlank() } ?: user.phoneNumber)?.take(24)
            val cleanPassHash = draft?.passwordHash?.trim()?.takeIf { it.isNotBlank() }?.take(128)
            val cleanRef = draft?.referralCode?.trim()?.uppercase()?.takeIf { it.length in 4..24 }

            if (!existing.exists()) {
                val safeName = (cleanUsername
                    ?: user.displayName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Luna Collector").take(60)
                val initialPoints = 0L
                val initialRefUsdt = 0.0
                val verifiedGoogleEmail = user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.take(120)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "username" to cleanUsername,
                    "email" to verifiedGoogleEmail,
                    "countryCode" to cleanCountry,
                    "phoneNumber" to cleanPhone,
                    "passwordHash" to cleanPassHash,
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "walletAddress" to NovaCatalog.generateWalletAddress(uid),
                    "walletNumber" to NovaCatalog.generateWalletNumber(uid),
                    "connectedProvider" to "LunaVault",
                    "ethBalance" to 0.0,
                    "maticBalance" to 0.0,
                    "bnbBalance" to 0.0,
                    "solBalance" to 0.0,
                    "usdcBalance" to 0.0,
                    "novaPoints" to initialPoints,
                    "referralCode" to NovaCatalog.generateReferralCode(uid),
                    "referredByCode" to cleanRef,
                    "invitedCount" to 0L,
                    "activeTradersCount" to 0L,
                    "commissionEarnedEth" to initialRefUsdt,
                    "checkInStreak" to 0L,
                    "lastCheckInDay" to 0L,
                    "biometricEnabled" to false,
                    "totalDepositedUsd" to 0.0,
                    "depositCount" to 0L,
                    "totalWithdrawnUsd" to 0.0,
                    "withdrawalCount" to 0L,
                    "referralEarningsUsdt" to initialRefUsdt,
                    "nftSalesEarningsUsdt" to 0.0,
                    "lastWithdrawalDay" to 0L,
                    "lastWithdrawalAtMillis" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else if (draft != null) {
                val verifiedGoogleEmail = user.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }?.take(120)
                val updates = mapOf(
                    "displayName" to cleanUsername?.take(60),
                    "username" to cleanUsername,
                    "email" to verifiedGoogleEmail,
                    "countryCode" to cleanCountry,
                    "phoneNumber" to cleanPhone,
                    "passwordHash" to cleanPassHash,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                if (updates.size > 1) {
                    docRef.update(updates).await()
                }
            }
            // Ensure non-PII /referral_chain/{uid} node exists for live 3-level chain visibility
            runCatching {
                val latestUserSnap = docRef.get().await()
                val myName = latestUserSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Luna Collector"
                val myRefCode = latestUserSnap.getString("referralCode")?.trim()?.uppercase().orEmpty()
                val myWalletNo = latestUserSnap.getString("walletNumber").orEmpty()
                val myL1Code = latestUserSnap.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                if (myRefCode.isNotBlank()) {
                    syncReferralChainNode(
                        uid = uid,
                        displayName = myName,
                        referralCode = myRefCode,
                        walletNumber = myWalletNo,
                        directReferrerCode = myL1Code,
                        totalDepositedUsd = 0.0,
                        isAdminSync = false
                    )
                }
            }
            val installRef = db.collection("app_installs").document(uid)
            val installSnap = installRef.get().await()
            val resolvedDeviceId = deviceId?.trim()?.takeIf { it.length >= 4 }?.take(120) ?: "inst_${uid.take(16)}"
            val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }.take(120)
            val countryLocale = Locale.getDefault().country.ifBlank { "GLOBAL" }.take(64)
            if (!installSnap.exists()) {
                installRef.set(
                    mapOf(
                        "installId" to resolvedDeviceId,
                        "userId" to uid,
                        "deviceModel" to deviceModel,
                        "countryLocale" to countryLocale,
                        "registered" to true,
                        "installedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existingInstallId = installSnap.getString("installId").orEmpty()
                val existingModel = installSnap.getString("deviceModel").orEmpty()
                if (existingInstallId != resolvedDeviceId || existingModel != deviceModel) {
                    installRef.update(
                        mapOf(
                            "installId" to resolvedDeviceId,
                            "deviceModel" to deviceModel,
                            "countryLocale" to countryLocale,
                            "registered" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun mintNft(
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
    ): Result<String> {
        val docRef = db.collection("nfts").document()
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 1..80) { "NFT title must be 1 to 80 characters." }
            val cleanCollection = collectionName.trim().ifBlank { "Luna Originals" }.take(80)
            require(priceCrypto >= 0.0) { "Price must be non-negative." }
            require(royaltyPercent in 0L..25L) { "Royalty must be 0% to 25%." }

            val currency = "USDT"
            val ipfsCid = NovaCatalog.generateIpfsCid("$uid:$cleanTitle")
            val payload = mapOf(
                "creatorId" to uid,
                "creatorName" to profile.displayName.take(80),
                "originCreator" to profile.displayName.take(80),
                "ownerId" to uid,
                "ownerName" to profile.displayName.take(80),
                "title" to cleanTitle,
                "description" to description.trim().take(600),
                "collectionName" to cleanCollection,
                "category" to category,
                "rarity" to rarity,
                "mediaType" to mediaType,
                "mediaResKey" to mediaResKey,
                "localMediaUri" to localMediaUri?.take(500),
                "ipfsCid" to ipfsCid,
                "blockchain" to blockchain,
                "listingType" to listingType,
                "priceCrypto" to priceCrypto,
                "currencySymbol" to currency,
                "highestBid" to if (listingType == "AUCTION") priceCrypto else 0.0,
                "royaltyPercent" to royaltyPercent,
                "listed" to true,
                "verified" to false,
                "featured" to false,
                "visibility" to "PUBLIC",
                "traits" to traits.take(12),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()

            val gasFee = 0.50
            recordTransactionInternal(
                uid = uid,
                txType = "MINT",
                title = "Minted $cleanTitle",
                amount = gasFee,
                currency = currency,
                gasFee = gasFee,
                chain = blockchain,
                counterpartyAddress = NovaCatalog.smartContracts.firstOrNull { it.chain.contains(blockchain.split(" ").first()) }?.contractAddress
                    ?: "0x94F2c8B10e4D93a7481C501B82A4E023F91C1180",
                nftId = docRef.id
            )
            db.collection("users").document(uid).update(
                mapOf(
                    "novaPoints" to FieldValue.increment(100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ipfsCid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun buyNft(profile: UserProfile, nft: NftItem): Result<Unit> {
        return try {
            val uid = requireUserId()
            val balance = balanceForSymbol(profile, "USDT")
            require(balance >= nft.priceCrypto) {
                "Insufficient USDT balance (need ${"%.2f".format(nft.priceCrypto)} USDT, have ${"%.2f".format(balance)} USDT)."
            }
            val balanceField = balanceFieldForSymbol("USDT")
            val newBalance = (balance - nft.priceCrypto).coerceAtLeast(0.0)

            var targetNftId = nft.id
            if (nft.showcaseOnly) {
                val newDocRef = db.collection("nfts").document()
                targetNftId = newDocRef.id
                val payload = mapOf(
                    "creatorId" to uid,
                    "creatorName" to nft.creatorName.take(80),
                    "originCreator" to nft.originCreator.ifBlank { nft.creatorName }.take(80),
                    "ownerId" to uid,
                    "ownerName" to profile.displayName.take(80),
                    "title" to nft.title.take(80),
                    "description" to nft.description.take(600),
                    "collectionName" to nft.collectionName.take(80),
                    "category" to nft.category,
                    "rarity" to nft.rarity,
                    "mediaType" to nft.mediaType,
                    "mediaResKey" to nft.mediaResKey,
                    "ipfsCid" to nft.ipfsCid,
                    "blockchain" to nft.blockchain,
                    "listingType" to nft.listingType,
                    "priceCrypto" to nft.priceCrypto,
                    "currencySymbol" to "USDT",
                    "highestBid" to 0.0,
                    "royaltyPercent" to nft.royaltyPercent,
                    "listed" to false,
                    "verified" to false,
                    "featured" to false,
                    "visibility" to "PUBLIC",
                    "traits" to nft.traits.take(12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                newDocRef.set(payload).await()
            } else {
                require(nft.ownerId != uid) { "You already own this NFT." }
                require(nft.listed && nft.listingType == "BUY_NOW") { "NFT is not available for instant buy." }
                db.collection("nfts").document(nft.id).update(
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to profile.displayName.take(80),
                        "listed" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("users").document(uid).update(
                mapOf(
                    balanceField to newBalance,
                    "novaPoints" to FieldValue.increment(75L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransactionInternal(
                uid = uid,
                txType = "PURCHASE",
                title = "Purchased ${nft.title}",
                amount = nft.priceCrypto,
                currency = "USDT",
                gasFee = 0.0,
                chain = nft.blockchain,
                counterpartyAddress = nft.ownerName,
                nftId = targetNftId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "nfts/${nft.id}")
            Result.failure(e)
        }
    }

    suspend fun buyNftsInBulk(
        profile: UserProfile,
        selections: List<Pair<NftItem, Int>>
    ): Result<Int> {
        return try {
            val uid = requireUserId()
            val valid = selections
                .map { (nft, qty) -> nft to qty.coerceIn(1, 50) }
                .filter { (nft, _) -> nft.showcaseOnly || nft.ownerId != uid }
            require(valid.isNotEmpty()) { "Select at least one eligible NFT for bulk purchase." }

            val totalUnits = valid.sumOf { it.second }
            val totalCostUsdt = valid.sumOf { it.first.priceCrypto * it.second }
            val balance = balanceForSymbol(profile, "USDT")
            require(balance >= totalCostUsdt) {
                "Insufficient USDT balance for bulk buy (need ${"%,.2f".format(totalCostUsdt)} USDT, have ${"%,.2f".format(balance)} USDT)."
            }
            val balanceField = balanceFieldForSymbol("USDT")
            val newBalance = (balance - totalCostUsdt).coerceAtLeast(0.0)

            var firstCreatedId = valid.first().first.id
            valid.forEach { (nft, qty) ->
                if (!nft.showcaseOnly && qty == 1 && nft.listed && nft.listingType == "BUY_NOW") {
                    db.collection("nfts").document(nft.id).update(
                        mapOf(
                            "ownerId" to uid,
                            "ownerName" to profile.displayName.take(80),
                            "listed" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    for (edition in 1..qty) {
                        val newDocRef = db.collection("nfts").document()
                        if (edition == 1) firstCreatedId = newDocRef.id
                        val editionTitle = if (qty > 1) "${nft.title.take(66)} #$edition/$qty" else nft.title.take(80)
                        val payload = mapOf(
                            "creatorId" to uid,
                            "creatorName" to nft.creatorName.take(80),
                            "originCreator" to nft.originCreator.ifBlank { nft.creatorName }.take(80),
                            "ownerId" to uid,
                            "ownerName" to profile.displayName.take(80),
                            "title" to editionTitle,
                            "description" to nft.description.take(600),
                            "collectionName" to nft.collectionName.take(80),
                            "category" to nft.category,
                            "rarity" to nft.rarity,
                            "mediaType" to nft.mediaType,
                            "mediaResKey" to nft.mediaResKey,
                            "ipfsCid" to nft.ipfsCid,
                            "blockchain" to nft.blockchain,
                            "listingType" to "BUY_NOW",
                            "priceCrypto" to nft.priceCrypto,
                            "currencySymbol" to "USDT",
                            "highestBid" to 0.0,
                            "royaltyPercent" to nft.royaltyPercent,
                            "listed" to false,
                            "verified" to false,
                            "featured" to false,
                            "visibility" to "PUBLIC",
                            "traits" to nft.traits.take(12),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        newDocRef.set(payload).await()
                    }
                }
            }

            db.collection("users").document(uid).update(
                mapOf(
                    balanceField to newBalance,
                    "novaPoints" to FieldValue.increment(75L * totalUnits),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val txTitle = if (valid.size == 1 && totalUnits > 1) {
                "Bulk Buy ${totalUnits}x ${valid.first().first.title}".take(95)
            } else {
                "Bulk Purchased $totalUnits NFTs"
            }
            recordTransactionInternal(
                uid = uid,
                txType = "PURCHASE",
                title = txTitle,
                amount = totalCostUsdt,
                currency = "USDT",
                gasFee = 0.0,
                chain = valid.first().first.blockchain,
                counterpartyAddress = "LunaNFT Bulk Order",
                nftId = firstCreatedId
            )
            Result.success(totalUnits)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "nfts/bulk")
            Result.failure(e)
        }
    }

    suspend fun placeBid(profile: UserProfile, nft: NftItem, bidAmount: Double): Result<Unit> {
        return try {
            val uid = requireUserId()
            val minBid = maxOf(nft.highestBid, nft.priceCrypto * 0.5)
            require(bidAmount > minBid) { "Bid must exceed ${"%.2f".format(minBid)} USDT." }
            val balance = balanceForSymbol(profile, "USDT")
            require(balance >= bidAmount) { "Insufficient USDT balance for bid." }

            if (!nft.showcaseOnly) {
                require(nft.ownerId != uid) { "Cannot bid on your own NFT." }
                db.collection("nfts").document(nft.id).update(
                    mapOf(
                        "highestBid" to bidAmount,
                        "highestBidderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("users").document(uid).update(
                mapOf(
                    "novaPoints" to FieldValue.increment(25L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransactionInternal(
                uid = uid,
                txType = "BID",
                title = "Bid on ${nft.title}",
                amount = bidAmount,
                currency = "USDT",
                gasFee = 0.0,
                chain = nft.blockchain,
                counterpartyAddress = nft.ownerName,
                nftId = nft.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "nfts/${nft.id}")
            Result.failure(e)
        }
    }

    suspend fun toggleNftListing(
        nft: NftItem,
        @Suppress("UNUSED_PARAMETER") newPrice: Double,
        listed: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(nft.ownerId == uid && !nft.showcaseOnly) { "Only your owned NFTs can be updated." }
            db.collection("nfts").document(nft.id).update(
                mapOf(
                    "listed" to listed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "nfts/${nft.id}")
            Result.failure(e)
        }
    }

    private suspend fun enforceReserve24hCooldown(uid: String) {
        val purchaseSnap = db.collection("users").document(uid)
            .collection("transactions")
            .whereEqualTo("txType", "PURCHASE")
            .limit(25)
            .get()
            .await()
        val nowMillis = System.currentTimeMillis()
        val latestReserveMs = purchaseSnap.documents
            .filter { doc ->
                val title = doc.getString("title").orEmpty()
                val cp = doc.getString("counterpartyAddress").orEmpty()
                title.startsWith("Instant Reserve:", ignoreCase = true) ||
                    cp.equals("LunaNFT Instant Reserve", ignoreCase = true)
            }
            .mapNotNull { it.getTimestamp("createdAt")?.toDate()?.time }
            .maxOrNull() ?: 0L
        if (latestReserveMs > 0L) {
            val elapsed = (nowMillis - latestReserveMs).coerceAtLeast(0L)
            val remainingMs = (com.example.data.model.NftReservation.WINDOW_24H_MILLIS - elapsed).coerceAtLeast(0L)
            if (remainingMs > 0L) {
                val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
                val hours = totalMinutes / 60L
                val minutes = totalMinutes % 60L
                val waitLabel = if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
                throw IllegalArgumentException(
                    "24-hour Reserve limit: You can reserve 1 NFT every 24 hours. Please wait $waitLabel."
                )
            }
        }
    }

    private suspend fun enforceSell24hCooldown(uid: String) {
        val saleSnap = db.collection("users").document(uid)
            .collection("transactions")
            .whereEqualTo("txType", "SALE")
            .limit(25)
            .get()
            .await()
        val nowMillis = System.currentTimeMillis()
        val latestManualSaleMs = saleSnap.documents
            .filter { doc ->
                val title = doc.getString("title").orEmpty()
                !title.contains("Auto-Sold", ignoreCase = true)
            }
            .mapNotNull { it.getTimestamp("createdAt")?.toDate()?.time }
            .maxOrNull() ?: 0L
        if (latestManualSaleMs > 0L) {
            val elapsed = (nowMillis - latestManualSaleMs).coerceAtLeast(0L)
            val remainingMs = (com.example.data.model.NftReservation.WINDOW_24H_MILLIS - elapsed).coerceAtLeast(0L)
            if (remainingMs > 0L) {
                val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
                val hours = totalMinutes / 60L
                val minutes = totalMinutes % 60L
                val waitLabel = if (hours > 0L) "${hours}h ${minutes}m" else "${minutes}m"
                throw IllegalArgumentException(
                    "24-hour Sell limit: You can sell 1 NFT every 24 hours. Please wait $waitLabel."
                )
            }
        }
    }

    suspend fun instantReserveDrop(
        profile: UserProfile,
        nft: NftItem
    ): Result<String> {
        return try {
            val uid = requireUserId()
            enforceReserve24hCooldown(uid)

            val lockedPriceUsdt = if (!nft.showcaseOnly && nft.id.isNotBlank()) {
                val snap = db.collection("nfts").document(nft.id).get().await()
                if (snap.exists()) (snap.getDouble("priceCrypto") ?: nft.priceCrypto) else nft.priceCrypto
            } else {
                nft.priceCrypto
            }
            require(lockedPriceUsdt > 0.0) { "NFT market price is invalid." }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val curUsdc = userSnap.getDouble("usdcBalance") ?: profile.usdcBalance
            require(curUsdc + 0.0001 >= lockedPriceUsdt) {
                "Insufficient Main Wallet USDT (need ${"%,.2f".format(lockedPriceUsdt)} USDT, available ${"%,.2f".format(curUsdc)} USDT)."
            }

            var targetNftId = nft.id
            if (!nft.showcaseOnly && nft.ownerId != uid && nft.listed && nft.listingType == "BUY_NOW") {
                db.collection("nfts").document(nft.id).update(
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to profile.displayName.take(80),
                        "listed" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val newDocRef = db.collection("nfts").document()
                targetNftId = newDocRef.id
                val payload = mapOf(
                    "creatorId" to uid,
                    "creatorName" to nft.creatorName.take(80),
                    "originCreator" to nft.originCreator.ifBlank { nft.creatorName }.take(80),
                    "ownerId" to uid,
                    "ownerName" to profile.displayName.take(80),
                    "title" to nft.title.take(80),
                    "description" to nft.description.take(600),
                    "collectionName" to nft.collectionName.take(80),
                    "category" to nft.category,
                    "rarity" to nft.rarity,
                    "mediaType" to nft.mediaType,
                    "mediaResKey" to nft.mediaResKey,
                    "ipfsCid" to nft.ipfsCid,
                    "blockchain" to nft.blockchain,
                    "listingType" to "BUY_NOW",
                    "priceCrypto" to lockedPriceUsdt,
                    "currencySymbol" to "USDT",
                    "highestBid" to 0.0,
                    "royaltyPercent" to nft.royaltyPercent,
                    "listed" to false,
                    "verified" to false,
                    "featured" to false,
                    "visibility" to "PUBLIC",
                    "traits" to nft.traits.take(12),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                newDocRef.set(payload).await()
            }

            userRef.update(
                mapOf(
                    "usdcBalance" to (curUsdc - lockedPriceUsdt).coerceAtLeast(0.0),
                    "novaPoints" to FieldValue.increment(75L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransactionInternal(
                uid = uid,
                txType = "PURCHASE",
                title = "Instant Reserve: ${nft.title}".take(100),
                amount = lockedPriceUsdt,
                currency = "USDT",
                gasFee = 0.0,
                chain = nft.blockchain,
                counterpartyAddress = "LunaNFT Instant Reserve",
                nftId = targetNftId
            )
            Result.success(targetNftId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${profile.userId}")
            Result.failure(e)
        }
    }

    suspend fun instantReserveOwnedNft(
        profile: UserProfile,
        nft: NftItem
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(!nft.showcaseOnly && nft.ownerId == uid) { "Only your owned NFTs can be reserved." }
            enforceReserve24hCooldown(uid)

            recordTransactionInternal(
                uid = uid,
                txType = "PURCHASE",
                title = "Instant Reserve: ${nft.title}".take(100),
                amount = 0.0,
                currency = "USDT",
                gasFee = 0.0,
                chain = nft.blockchain,
                counterpartyAddress = "LunaNFT Instant Reserve",
                nftId = nft.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/${profile.userId}/transactions")
            Result.failure(e)
        }
    }

    suspend fun sellOwnedNft(
        profile: UserProfile,
        nft: NftItem,
        @Suppress("UNUSED_PARAMETER") salePriceUsdt: Double,
        commissionPercent: Double,
        reserve24hProfitPercent: Double = 0.0
    ): Result<Pair<Double, Double>> {
        return try {
            val uid = requireUserId()
            require(!nft.showcaseOnly) { "Only your owned NFTs can be sold." }
            enforceSell24hCooldown(uid)

            val nftDocRef = db.collection("nfts").document(nft.id)
            val snap = nftDocRef.get().await()
            require(snap.exists()) { "NFT record not found." }
            val serverOwnerId = snap.getString("ownerId")
            require(serverOwnerId == uid) { "Only your owned NFTs can be sold." }
            val lockedPriceUsdt = snap.getDouble("priceCrypto") ?: nft.priceCrypto
            require(lockedPriceUsdt > 0.0) { "NFT market price is invalid." }

            val clampedProfitPct = reserve24hProfitPercent.coerceIn(0.0, 100.0)
            val feePct = if (clampedProfitPct > 0.0) 0.0 else commissionPercent.coerceIn(0.0, 20.0)
            val fee = lockedPriceUsdt * (feePct / 100.0)
            val principalReturnUsdt = (lockedPriceUsdt - fee).coerceAtLeast(0.0)
            val profitBonusUsdt = if (clampedProfitPct > 0.0) (lockedPriceUsdt * (clampedProfitPct / 100.0)) else 0.0

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val curUsdc = userSnap.getDouble("usdcBalance") ?: profile.usdcBalance
            val curSalesEarnings = userSnap.getDouble("nftSalesEarningsUsdt") ?: profile.nftSalesEarningsUsdt

            val batch = db.batch()
            batch.update(
                nftDocRef,
                mapOf(
                    "ownerId" to "luna_liquidity_pool",
                    "ownerName" to "LunaNFT Marketplace",
                    "listed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "usdcBalance" to (curUsdc + principalReturnUsdt),
                    "nftSalesEarningsUsdt" to (curSalesEarnings + profitBonusUsdt),
                    "lastSoldNftId" to nft.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            recordTransactionInternal(
                uid = uid,
                txType = "SALE",
                title = if (profitBonusUsdt > 0.0) {
                    "Sold ${nft.title} (+${"%.1f".format(clampedProfitPct)}% to Earnings)".take(100)
                } else {
                    "Sold ${nft.title}".take(100)
                },
                amount = principalReturnUsdt,
                currency = "USDT",
                gasFee = fee,
                chain = nft.blockchain,
                counterpartyAddress = "Main Wallet Principal Return",
                nftId = nft.id
            )
            if (profitBonusUsdt > 0.0) {
                recordTransactionInternal(
                    uid = uid,
                    txType = "REWARD",
                    title = "Instant Sell Profit (${nft.title} • +${"%.1f".format(clampedProfitPct)}%)".take(100),
                    amount = profitBonusUsdt,
                    currency = "USDT",
                    gasFee = 0.0,
                    chain = nft.blockchain,
                    counterpartyAddress = "Earnings Wallet Instant Credit",
                    nftId = nft.id
                )
            }
            Result.success(principalReturnUsdt to profitBonusUsdt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "nfts/${nft.id}")
            Result.failure(e)
        }
    }

    suspend fun autoSellStakedNft(
        profile: UserProfile,
        nft: NftItem,
        unclaimedYieldUsdt: Double,
        unclaimedDays: Int,
        poolName: String,
        durationDays: Int
    ): Result<Pair<Double, Double>> {
        return try {
            val uid = requireUserId()
            require(!nft.showcaseOnly) { "Only owned NFTs can be auto-sold." }
            val nftDocRef = db.collection("nfts").document(nft.id)
            val snap = nftDocRef.get().await()
            require(snap.exists()) { "Staked NFT record not found." }
            val serverOwnerId = snap.getString("ownerId")
            require(serverOwnerId == uid) { "NFT is no longer owned by this account." }
            val lockedPriceUsdt = (snap.getDouble("priceCrypto") ?: nft.priceCrypto).coerceAtLeast(0.0)
            require(lockedPriceUsdt > 0.0) { "NFT market price is invalid." }

            val safeYield = unclaimedYieldUsdt.coerceAtLeast(0.0)
            val totalCredited = lockedPriceUsdt + safeYield

            // Transfer matured NFT back to marketplace liquidity pool
            nftDocRef.update(
                mapOf(
                    "ownerId" to "luna_liquidity_pool",
                    "ownerName" to "LunaNFT Marketplace",
                    "listed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Credit full NFT sale value + any unclaimed daily staking rewards directly to customer wallet earnings
            val userRef = db.collection("users").document(uid)
            val latestUserSnap = userRef.get().await()
            val latestEarnings = latestUserSnap.getDouble("nftSalesEarningsUsdt") ?: profile.nftSalesEarningsUsdt
            userRef.update(
                mapOf(
                    "nftSalesEarningsUsdt" to (latestEarnings + totalCredited),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransactionInternal(
                uid = uid,
                txType = "SALE",
                title = "${durationDays}D Stake Auto-Sold: ${nft.title}".take(96),
                amount = lockedPriceUsdt,
                currency = "USDT",
                gasFee = 0.0,
                chain = nft.blockchain,
                counterpartyAddress = "LunaNFT 30D Auto-Sell Vault",
                nftId = nft.id
            )
            if (safeYield > 0.0) {
                recordTransactionInternal(
                    uid = uid,
                    txType = "REWARD",
                    title = "${durationDays}D Stake Final Yield (${unclaimedDays}d)".take(96),
                    amount = safeYield,
                    currency = "USDT",
                    gasFee = 0.0,
                    chain = nft.blockchain,
                    counterpartyAddress = poolName.take(80),
                    nftId = nft.id
                )
            }
            Result.success(totalCredited to lockedPriceUsdt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "nfts/${nft.id}")
            Result.failure(e)
        }
    }

    suspend fun sendCrypto(
        profile: UserProfile,
        recipientAddress: String,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        @Suppress("UNUSED_PARAMETER") chain: String
    ): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            val rawRecipient = recipientAddress.trim()
            val cleanRecipient = if (rawRecipient.isNotEmpty() && rawRecipient.all { it.isDigit() || it == ' ' || it == '-' }) {
                rawRecipient.filter { it.isDigit() }
            } else {
                rawRecipient
            }
            require(cleanRecipient.length in 4..100) {
                "Enter recipient's 9-digit Unique Wallet Number (or Invite Code / Email)."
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
            require(!isSelf) { "You cannot transfer USDT to your own account." }
            require(amount >= 1.0) { "Minimum USDT transfer amount is 1.00 USDT." }

            val userRef = db.collection("users").document(uid)
            val freshSnap = userRef.get().await()
            val curUsdc = freshSnap.getDouble("usdcBalance") ?: profile.usdcBalance
            val curSales = freshSnap.getDouble("nftSalesEarningsUsdt") ?: profile.nftSalesEarningsUsdt
            val curRef = freshSnap.getDouble("referralEarningsUsdt") ?: profile.referralEarningsUsdt
            val totalAvail = curUsdc + curSales + curRef
            require(amount <= totalAvail + 0.0001) {
                "Insufficient USDT balance (available: ${"%,.2f".format(totalAvail)} USDT)."
            }

            val deductUsdc = minOf(curUsdc, amount)
            val rem1 = (amount - deductUsdc).coerceAtLeast(0.0)
            val deductSales = minOf(curSales, rem1)
            val rem2 = (rem1 - deductSales).coerceAtLeast(0.0)
            val deductRef = minOf(curRef, rem2)

            userRef.update(
                mapOf(
                    "usdcBalance" to (curUsdc - deductUsdc).coerceAtLeast(0.0),
                    "nftSalesEarningsUsdt" to (curSales - deductSales).coerceAtLeast(0.0),
                    "referralEarningsUsdt" to (curRef - deductRef).coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransactionInternal(
                uid = uid,
                txType = "SEND",
                title = "P2P Transfer Request: ${"%,.2f".format(amount)} USDT",
                amount = amount,
                currency = "USDT",
                gasFee = 0.0,
                chain = "Internal Transfer",
                counterpartyAddress = cleanRecipient,
                nftId = null,
                status = "PENDING"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun depositFunds(
        profile: UserProfile,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        sourceMethod: String,
        chain: String,
        platformDepositAddress: String = "",
        autoCreditEnabled: Boolean = true
    ): Result<DepositOutcome> {
        val path = "users/${profile.userId}/transactions"
        return try {
            val uid = requireUserId()
            val cleanSource = sourceMethod.trim().take(100)
            require(cleanSource.length >= 8) { "Enter your blockchain TxID or USDT sender address." }

            // 1. Real On-Chain Auto-Verification when a 64-char TxID is provided & Auto-Credit is enabled
            if (autoCreditEnabled && platformDepositAddress.trim().length >= 16 && UsdtBlockchainVerifier.looksLikeTxHash(cleanSource)) {
                when (val verification = UsdtBlockchainVerifier.verifyUsdtTransfer(cleanSource, platformDepositAddress, chain)) {
                    is UsdtVerificationResult.Verified -> {
                        val verified = verification.transfer
                        val verifiedAmt = verified.amountUsdt
                        require(verifiedAmt > 0.0 && verifiedAmt <= 50_000.0) {
                            "Verified on-chain amount (${"%,.2f".format(verifiedAmt)} USDT) exceeds instant auto-credit limit. Submitted for Admin review."
                        }
                        val lockRef = db.collection("verified_deposits").document(verified.normalizedTxHash)
                        val existingClaim = runCatching { lockRef.get().await() }.getOrNull()
                        if (existingClaim != null && existingClaim.exists()) {
                            return Result.failure(IllegalStateException("This Transaction Hash (TxID) has already been credited to a wallet."))
                        }

                        val userRef = db.collection("users").document(uid)
                        val userSnap = userRef.get().await()
                        val curBal = userSnap.getDouble("usdcBalance") ?: profile.usdcBalance
                        val curDep = userSnap.getDouble("totalDepositedUsd") ?: profile.totalDepositedUsd
                        val curCount = userSnap.getLong("depositCount") ?: profile.depositCount
                        val nextBal = curBal + verifiedAmt
                        val nextDep = curDep + verifiedAmt
                        val nextCount = curCount + 1L

                        val txRef = userRef.collection("transactions").document()
                        val chainRef = db.collection("referral_chain").document(uid)
                        val chainSnap = runCatching { chainRef.get().await() }.getOrNull()

                        val batch = db.batch()
                        batch.set(
                            lockRef,
                            mapOf(
                                "userId" to uid,
                                "txHash" to verified.normalizedTxHash,
                                "amount" to verifiedAmt,
                                "recipientAddress" to verified.recipientAddress.take(100),
                                "chain" to chain.take(32),
                                "verifiedOnChain" to true,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        batch.update(
                            userRef,
                            mapOf(
                                "usdcBalance" to nextBal,
                                "totalDepositedUsd" to nextDep,
                                "depositCount" to nextCount,
                                "lastVerifiedDepositHash" to verified.normalizedTxHash,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        batch.set(
                            txRef,
                            mapOf(
                                "userId" to uid,
                                "txType" to "DEPOSIT",
                                "title" to "Auto-Verified Deposit: ${"%,.2f".format(verifiedAmt)} USDT ($chain)".take(100),
                                "amount" to verifiedAmt,
                                "currency" to "USDT",
                                "gasFee" to 0.0,
                                "chain" to chain.take(32),
                                "counterpartyAddress" to verified.recipientAddress.take(100),
                                "txHash" to verified.normalizedTxHash,
                                "status" to "CONFIRMED",
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        if (chainSnap != null && chainSnap.exists()) {
                            batch.update(
                                chainRef,
                                mapOf(
                                    "totalDepositedUsd" to nextDep,
                                    "activeDepositor" to (nextDep >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        batch.commit().await()
                        return Result.success(
                            DepositOutcome(
                                amountUsdt = verifiedAmt,
                                autoCredited = true,
                                detailMessage = "Payment verified on-chain! +${"%,.2f".format(verifiedAmt)} USDT automatically added to your Main Wallet."
                            )
                        )
                    }
                    is UsdtVerificationResult.NotVerified -> {
                        // Fall through to PENDING submission so customer sees incoming amount in wallet immediately
                        require(amount > 0.0) {
                            "${verification.reason} Enter the USDT amount you sent so we can track it in your wallet."
                        }
                    }
                }
            }

            require(amount > 0.0) { "Deposit amount must be greater than zero." }
            recordTransactionInternal(
                uid = uid,
                txType = "DEPOSIT",
                title = "Deposit Request: ${"%.2f".format(amount)} USDT ($chain)",
                amount = amount,
                currency = "USDT",
                gasFee = 0.0,
                chain = chain,
                counterpartyAddress = cleanSource,
                nftId = null,
                status = "PENDING"
            )
            Result.success(
                DepositOutcome(
                    amountUsdt = amount,
                    autoCredited = false,
                    detailMessage = "+${"%,.2f".format(amount)} USDT recorded as Incoming Deposit in your wallet. Auto-credits once on-chain/Admin verification completes."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun withdrawFunds(
        profile: UserProfile,
        @Suppress("UNUSED_PARAMETER") symbol: String,
        amount: Double,
        destination: String,
        chain: String,
        minWithdrawalUsdt: Double = UserProfile.MIN_EARNINGS_WITHDRAW_USDT,
        withdrawalFeePercent: Double = UserProfile.WITHDRAWAL_FEE_PERCENT
    ): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            val cleanDest = destination.trim().take(100)
            require(cleanDest.length >= 10) { "Enter a valid USDT withdrawal address." }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val txSnap = userRef.collection("transactions")
                .whereEqualTo("txType", "WITHDRAW")
                .limit(25)
                .get()
                .await()
            val hasPendingWithdrawal = txSnap.documents.any { doc ->
                (doc.getString("status") ?: "PENDING").uppercase() == "PENDING"
            }
            require(!hasPendingWithdrawal) {
                "Your previous withdrawal is still PENDING approval. You can place a new withdrawal only after your first withdrawal succeeds."
            }

            val nowMillis = System.currentTimeMillis()
            val todayKey = UserProfile.currentLocalDayKey(nowMillis)
            val curSales = userSnap.getDouble("nftSalesEarningsUsdt") ?: profile.nftSalesEarningsUsdt
            val curReferral = userSnap.getDouble("referralEarningsUsdt") ?: profile.referralEarningsUsdt
            val earningsAvailable = (curSales + curReferral).coerceAtLeast(0.0)
            val safeMin = minWithdrawalUsdt.coerceAtLeast(UserProfile.MIN_EARNINGS_WITHDRAW_USDT)
            val safeFeePct = withdrawalFeePercent.coerceIn(0.0, 50.0)
            val feeUsdt = UserProfile.calculateWithdrawalFeeUsdt(amount, safeFeePct)
            val netPayoutUsdt = (amount - feeUsdt).coerceAtLeast(0.0)

            require(amount >= safeMin) {
                "Minimum withdrawal from Earnings Wallet is ${"%.2f".format(safeMin)} USDT."
            }
            require(amount <= earningsAvailable + 0.0001) {
                "Insufficient Earnings Wallet balance (available ${"%.2f".format(earningsAvailable)} USDT). Trade with your Main Wallet USDT to earn profits before withdrawing."
            }

            // Deduct strictly from Earnings Wallet (NFT Sales Profit + Referral Bonus) — never Main Wallet
            val deductFromSales = minOf(curSales, amount)
            val remAfterSales = (amount - deductFromSales).coerceAtLeast(0.0)
            val deductFromReferral = minOf(curReferral, remAfterSales)

            val newSalesEarnings = (curSales - deductFromSales).coerceAtLeast(0.0)
            val newReferralEarnings = (curReferral - deductFromReferral).coerceAtLeast(0.0)

            userRef.update(
                mapOf(
                    "nftSalesEarningsUsdt" to newSalesEarnings,
                    "referralEarningsUsdt" to newReferralEarnings,
                    "lastWithdrawalDay" to todayKey,
                    "lastWithdrawalAtMillis" to nowMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransactionInternal(
                uid = uid,
                txType = "WITHDRAW",
                title = "Withdraw ${"%.2f".format(amount)} USDT • Net ${"%.2f".format(netPayoutUsdt)} USDT ($chain)".take(100),
                amount = amount,
                currency = "USDT",
                gasFee = feeUsdt.coerceIn(0.0, 10000.0),
                chain = chain,
                counterpartyAddress = cleanDest,
                nftId = null,
                status = "PENDING"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun connectWeb3Wallet(provider: String, customAddress: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val authedUid = requireUserId()
            val addr = customAddress?.trim()?.takeIf { it.length in 8..64 }
                ?: NovaCatalog.generateWalletAddress("$authedUid:$provider")
            db.collection("users").document(authedUid).update(
                mapOf(
                    "connectedProvider" to provider,
                    "walletAddress" to addr,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSecuritySettings(biometricEnabled: Boolean, newPin: String?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val authedUid = requireUserId()
            val updates = mutableMapOf<String, Any>(
                "biometricEnabled" to biometricEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newPin != null) {
                require(newPin.length == 6 && newPin.all { it.isDigit() }) { "PIN must be 6 digits." }
                updates["pinHash"] = NovaCatalog.hashPin(newPin)
            }
            db.collection("users").document(authedUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyCheckIn(profile: UserProfile, rewardPoints: Long): Result<Long> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            val today = System.currentTimeMillis() / 86_400_000L
            require(profile.lastCheckInDay < today) { "Today's check-in reward has already been claimed." }
            val nextStreak = if (profile.lastCheckInDay == today - 1L) profile.checkInStreak + 1L else 1L
            val bonus = rewardPoints + (nextStreak.coerceAtMost(7L) - 1L) * 10L

            db.collection("users").document(uid).update(
                mapOf(
                    "checkInStreak" to nextStreak,
                    "lastCheckInDay" to today,
                    "novaPoints" to FieldValue.increment(bonus),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            recordTransactionInternal(
                uid = uid,
                txType = "REWARD",
                title = "Day $nextStreak Check-In Bonus",
                amount = bonus.toDouble(),
                currency = "LUNA",
                gasFee = 0.0,
                chain = "Polygon",
                counterpartyAddress = "LunaRewardsVault",
                nftId = null
            )
            Result.success(bonus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyReferralCode(
        profile: UserProfile,
        code: String,
        @Suppress("UNUSED_PARAMETER") bonusPoints: Long = 0L,
        welcomeBonusUsdt: Double = 5.0
    ): Result<Boolean> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim().uppercase()
            require(cleanCode.length in 4..24) { "Enter a valid referral code." }
            require(cleanCode != profile.referralCode) { "You cannot apply your own referral code." }
            require(profile.referredByCode.isNullOrBlank()) { "Referral code already linked to your account." }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val curDeposited = userSnap.getDouble("totalDepositedUsd") ?: profile.totalDepositedUsd
            val curRefEarnings = userSnap.getDouble("referralEarningsUsdt") ?: profile.referralEarningsUsdt
            val curComm = userSnap.getDouble("commissionEarnedEth") ?: profile.commissionEarnedEth

            val qualifiesNow = curDeposited >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT
            val bonusNow = if (qualifiesNow) welcomeBonusUsdt.coerceAtLeast(0.0) else 0.0

            val updates = mutableMapOf<String, Any>(
                "referredByCode" to cleanCode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (bonusNow > 0.0) {
                updates["referralEarningsUsdt"] = curRefEarnings + bonusNow
                updates["commissionEarnedEth"] = curComm + bonusNow
            }
            userRef.update(updates).await()

            if (bonusNow > 0.0) {
                recordTransactionInternal(
                    uid = uid,
                    txType = "REWARD",
                    title = "Referral Deposit Bonus ($cleanCode • 100+ USDT)",
                    amount = bonusNow,
                    currency = "USDT",
                    gasFee = 0.0,
                    chain = "BEP20 (BNB)",
                    counterpartyAddress = cleanCode,
                    nftId = null
                )
            }
            runCatching {
                syncReferralChainNode(
                    uid = uid,
                    displayName = profile.displayName,
                    referralCode = profile.referralCode.trim().uppercase(),
                    walletNumber = profile.effectiveWalletNumber,
                    directReferrerCode = cleanCode,
                    totalDepositedUsd = 0.0,
                    isAdminSync = false
                )
            }
            Result.success(bonusNow > 0.0)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemReward(profile: UserProfile, reward: RewardOption): Result<String> {
        val path = "users/${profile.userId}/redemptions"
        return try {
            val uid = requireUserId()
            require(profile.novaPoints >= reward.costPoints) { "Not enough LUNA points." }
            val voucher = "LUNA-${reward.id.take(4).uppercase()}-${(1000..9999).random()}"
            val redemptionRef = db.collection("users").document(uid).collection("redemptions").document()
            redemptionRef.set(
                mapOf(
                    "userId" to uid,
                    "rewardId" to reward.id,
                    "rewardTitle" to reward.title.take(100),
                    "pointsSpent" to reward.costPoints,
                    "voucherCode" to voucher,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(uid).update(
                mapOf(
                    "novaPoints" to FieldValue.increment(-reward.costPoints),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(voucher)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        username: String?,
        phoneNumber: String?,
        countryCode: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid"
        return try {
            val authedUid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotBlank()) { "Display name cannot be empty." }
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            username?.trim()?.removePrefix("@")?.takeIf { it.isNotBlank() }?.take(40)?.let {
                updates["username"] = it
            }
            phoneNumber?.trim()?.takeIf { it.isNotBlank() }?.take(24)?.let {
                updates["phoneNumber"] = it
            }
            countryCode?.trim()?.takeIf { it.isNotBlank() }?.take(64)?.let {
                updates["countryCode"] = it
            }
            db.collection("users").document(authedUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addPriceAlert(collectionName: String, targetFloorEth: Double, condition: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docRef = db.collection("users").document(uid).collection("price_alerts").document()
        return try {
            val authedUid = requireUserId()
            require(targetFloorEth > 0.0) { "Target price must be greater than zero." }
            db.collection("users").document(authedUid).collection("price_alerts").document(docRef.id).set(
                mapOf(
                    "userId" to authedUid,
                    "collectionName" to collectionName.take(80),
                    "targetFloorEth" to targetFloorEth,
                    "condition" to condition,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePriceAlert(alert: PriceAlert, active: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/price_alerts/${alert.id}"
        return try {
            val authedUid = requireUserId()
            db.collection("users").document(authedUid).collection("price_alerts").document(alert.id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePriceAlert(alertId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val path = "users/$uid/price_alerts/$alertId"
        return try {
            val authedUid = requireUserId()
            db.collection("users").document(authedUid).collection("price_alerts").document(alertId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(limitCount: Long = 50L): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val safeLimit = limitCount.coerceIn(25L, 1000L)
        emitAll(
            db.collection("users")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(safeLimit)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { u ->
                                if (u.userId.isBlank()) u.copy(userId = doc.id) else u
                            }
                    }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users", uid)
        )
    }

    suspend fun fetchTotalUserCountForAdmin(): Long? {
        return runCatching {
            requireUserId()
            db.collection("users").count().get(AggregateSource.SERVER).await().count
        }.getOrNull()
    }

    suspend fun findUsersByQueryForAdmin(rawQuery: String): Result<List<UserProfile>> {
        return try {
            requireUserId()
            val clean = rawQuery.trim()
            if (clean.length < 3) return Result.success(emptyList())
            val lower = clean.lowercase()
            val upper = clean.uppercase()
            val digits = clean.filter { it.isDigit() }
            val matchedDocs = linkedMapOf<String, DocumentSnapshot>()

            // 1. Direct UID document lookup (1 read)
            if (clean.length in 10..128 && !clean.contains(" ") && !clean.contains("@")) {
                runCatching {
                    val direct = db.collection("users").document(clean).get().await()
                    if (direct.exists()) matchedDocs[direct.id] = direct
                }
            }
            // 2. Indexed 9-digit Unique Wallet Number lookup (1 read)
            if (digits.length >= 6) {
                runCatching {
                    db.collection("users")
                        .whereEqualTo("walletNumber", digits)
                        .limit(5)
                        .get()
                        .await()
                        .documents
                        .forEach { matchedDocs[it.id] = it }
                }
            }
            // 3. Indexed Email lookup (1 read)
            if (lower.contains("@")) {
                runCatching {
                    db.collection("users")
                        .whereEqualTo("email", lower)
                        .limit(5)
                        .get()
                        .await()
                        .documents
                        .forEach { matchedDocs[it.id] = it }
                }
            }
            // 4. Indexed Referral Code lookup (1 read)
            if (upper.length in 4..24 && !upper.contains(" ")) {
                runCatching {
                    db.collection("users")
                        .whereEqualTo("referralCode", upper)
                        .limit(5)
                        .get()
                        .await()
                        .documents
                        .forEach { matchedDocs[it.id] = it }
                }
            }
            // 5. Indexed Username & Phone & Wallet Address lookups (1 read each only if nothing found yet)
            if (matchedDocs.isEmpty()) {
                val cleanHandle = clean.removePrefix("@")
                runCatching {
                    db.collection("users")
                        .whereEqualTo("username", cleanHandle)
                        .limit(5)
                        .get()
                        .await()
                        .documents
                        .forEach { matchedDocs[it.id] = it }
                }
            }
            if (matchedDocs.isEmpty() && digits.length >= 7) {
                runCatching {
                    db.collection("users")
                        .whereEqualTo("phoneNumber", digits)
                        .limit(5)
                        .get()
                        .await()
                        .documents
                        .forEach { matchedDocs[it.id] = it }
                }
            }
            if (matchedDocs.isEmpty() && clean.length >= 16) {
                runCatching {
                    db.collection("users")
                        .whereEqualTo("walletAddress", clean)
                        .limit(5)
                        .get()
                        .await()
                        .documents
                        .forEach { matchedDocs[it.id] = it }
                }
            }

            val profiles = matchedDocs.values.mapNotNull { doc ->
                doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.let { u -> if (u.userId.isBlank()) u.copy(userId = doc.id) else u }
            }
            Result.success(profiles)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users")
            Result.failure(e)
        }
    }

    private suspend fun findRecipientDocForTransfer(rawTarget: String, senderUid: String): DocumentSnapshot? {
        val clean = rawTarget.trim()
        val queryKey = clean.lowercase()
        val queryUpper = clean.uppercase()
        val queryDigits = clean.filter { it.isDigit() }

        // 1. O(1) indexed lookup by 9-digit Unique Wallet Number
        if (queryDigits.length >= 6) {
            val byWalletNum = runCatching {
                db.collection("users")
                    .whereEqualTo("walletNumber", queryDigits)
                    .limit(2)
                    .get()
                    .await()
                    .documents
                    .firstOrNull { it.id != senderUid }
            }.getOrNull()
            if (byWalletNum != null) return byWalletNum
        }

        // 2. O(1) indexed lookup by Email
        if (queryKey.contains("@")) {
            val byEmail = runCatching {
                db.collection("users")
                    .whereEqualTo("email", queryKey)
                    .limit(2)
                    .get()
                    .await()
                    .documents
                    .firstOrNull { it.id != senderUid }
            }.getOrNull()
            if (byEmail != null) return byEmail
        }

        // 3. O(1) indexed lookup by Referral Code
        if (queryUpper.length in 4..24 && !queryUpper.contains(" ")) {
            val byRef = runCatching {
                db.collection("users")
                    .whereEqualTo("referralCode", queryUpper)
                    .limit(2)
                    .get()
                    .await()
                    .documents
                    .firstOrNull { it.id != senderUid }
            }.getOrNull()
            if (byRef != null) return byRef
        }

        // 4. O(1) indexed lookup by Username or Wallet Address or Direct UID
        if (clean.isNotEmpty()) {
            val handle = clean.removePrefix("@")
            val byUsername = runCatching {
                db.collection("users")
                    .whereEqualTo("username", handle)
                    .limit(2)
                    .get()
                    .await()
                    .documents
                    .firstOrNull { it.id != senderUid }
            }.getOrNull()
            if (byUsername != null) return byUsername

            if (clean.length >= 16) {
                val byWallet = runCatching {
                    db.collection("users")
                        .whereEqualTo("walletAddress", clean)
                        .limit(2)
                        .get()
                        .await()
                        .documents
                        .firstOrNull { it.id != senderUid }
                }.getOrNull()
                if (byWallet != null) return byWallet
            }

            if (clean != senderUid && !clean.contains(" ") && !clean.contains("@")) {
                val direct = runCatching {
                    db.collection("users").document(clean).get().await()
                }.getOrNull()
                if (direct != null && direct.exists()) return direct
            }
        }

        // 5. Bounded fallback ONLY for legacy users created before walletNumber field was stored
        val fallbackSnap = db.collection("users")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(200)
            .get()
            .await()
        return fallbackSnap.documents.firstOrNull { doc ->
            if (doc.id == senderUid) return@firstOrNull false
            val storedWalletNum = doc.getString("walletNumber")?.filter { it.isDigit() }.orEmpty()
            val derivedWalletNum = NovaCatalog.generateWalletNumber(doc.id)
            val refCode = doc.getString("referralCode")?.trim()?.lowercase().orEmpty()
            val email = doc.getString("email")?.trim()?.lowercase().orEmpty()
            val wallet = doc.getString("walletAddress")?.trim()?.lowercase().orEmpty()
            val username = doc.getString("username")?.trim()?.lowercase().orEmpty()
            (queryDigits.length >= 6 && (storedWalletNum == queryDigits || derivedWalletNum == queryDigits)) ||
                (queryKey.isNotEmpty() && (
                    refCode == queryKey ||
                        email == queryKey ||
                        wallet == queryKey ||
                        username == queryKey ||
                        doc.id.trim().lowercase() == queryKey
                    ))
        }
    }

    fun observeCustomerTransactionsForAdmin(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId).collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { tx ->
                                if (tx.userId.isBlank()) tx.copy(userId = userId) else tx
                            }
                    }.sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeAllNftsForAdmin(): Flow<List<NftItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("nfts")
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NftItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "nfts", uid)
        )
    }

    fun observeAllTransactionsForAdmin(limitCount: Long = 60L): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        val safeLimit = limitCount.coerceIn(30L, 1000L)
        val collectionGroupFlow = db.collectionGroup("transactions")
            .limit(safeLimit)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?.let { tx ->
                            val parentUid = doc.reference.parent.parent?.id
                            if (tx.userId.isBlank() && !parentUid.isNullOrBlank()) tx.copy(userId = parentUid) else tx
                        }
                }.sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                // Bounded fallback if collectionGroup fails
                val usersSnap = db.collection("users")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(40)
                    .get()
                    .await()
                val merged = mutableListOf<WalletTransaction>()
                for (userDoc in usersSnap.documents) {
                    val userTxsSnap = runCatching {
                        db.collection("users").document(userDoc.id).collection("transactions")
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(10)
                            .get()
                            .await()
                    }.getOrNull() ?: continue
                    userTxsSnap.documents.mapNotNullTo(merged) { doc ->
                        doc.toObject(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.let { tx ->
                                if (tx.userId.isBlank()) tx.copy(userId = userDoc.id) else tx
                            }
                    }
                }
                emit(merged.sortedByDescending { it.createdAt?.seconds ?: 0L })
            }
            .logFirestoreErrors(OperationType.LIST, "transactions", uid)
        emitAll(collectionGroupFlow)
    }

    fun observeAllAnnouncementsForAdmin(): Flow<List<PlatformAnnouncement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlatformAnnouncement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "announcements", uid)
        )
    }

    fun observeAllInstallsForAdmin(): Flow<List<AppInstallRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("app_installs")
                .orderBy("installedAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppInstallRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.installedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "app_installs", uid)
        )
    }

    suspend fun adminCreateNft(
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
        visibility: String,
        customDocId: String? = null
    ): Result<String> {
        val cleanDocId = customDocId?.trim()?.takeIf { it.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$")) }
        val docRef = if (cleanDocId != null) {
            db.collection("nfts").document(cleanDocId)
        } else {
            db.collection("nfts").document()
        }
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.isNotEmpty()) { "NFT title is required." }
            require(priceUsdt > 0.0) { "USDT price must be greater than zero." }
            val cleanCategory = if (category in listOf("Digital Art", "Music", "Collectibles", "New Drops", "Trending")) category else "Digital Art"
            val cleanRarity = if (rarity in listOf("Common", "Rare", "Epic", "Legendary")) rarity else "Rare"
            val cleanChain = if (blockchain in listOf("Polygon", "BNB Chain", "Ethereum", "Solana")) blockchain else "Polygon"
            val cleanListingType = if (listingType == "AUCTION") "AUCTION" else "BUY_NOW"
            val cleanVisibility = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"
            val ipfsCid = NovaCatalog.generateIpfsCid("$cleanTitle:$collectionName:${System.currentTimeMillis()}")
            val payload = mutableMapOf<String, Any>(
                "creatorId" to uid,
                "creatorName" to "LunaNFT Official",
                "originCreator" to "LunaNFT Official",
                "ownerId" to uid,
                "ownerName" to "LunaNFT Marketplace",
                "title" to cleanTitle.take(80),
                "description" to description.trim().ifBlank { "Official LunaNFT USDT-verified digital collectible." }.take(600),
                "collectionName" to collectionName.trim().ifBlank { "LunaNFT Genesis" }.take(80),
                "category" to cleanCategory,
                "rarity" to cleanRarity,
                "mediaType" to "Image",
                "mediaResKey" to mediaResKey.ifBlank { "img_nft_cyber_dragon" }.take(64),
                "ipfsCid" to ipfsCid,
                "blockchain" to cleanChain,
                "listingType" to cleanListingType,
                "priceCrypto" to priceUsdt,
                "currencySymbol" to "USDT",
                "highestBid" to 0.0,
                "royaltyPercent" to royaltyPercent.coerceIn(0, 25),
                "listed" to listed,
                "verified" to verified,
                "featured" to featured,
                "visibility" to cleanVisibility,
                "traits" to listOf("Edition: Official", "Rarity: $cleanRarity", "Currency: USDT"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!localMediaUri.isNullOrBlank()) {
                payload["localMediaUri"] = localMediaUri.take(500)
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateNftPrice(
        nftId: String,
        newPriceUsdt: Double,
        listingType: String
    ): Result<Unit> {
        val path = "nfts/$nftId"
        return try {
            requireUserId()
            require(newPriceUsdt > 0.0) { "USDT price must be greater than zero." }
            val cleanListingType = if (listingType == "AUCTION") "AUCTION" else "BUY_NOW"
            db.collection("nfts").document(nftId).update(
                mapOf(
                    "priceCrypto" to newPriceUsdt,
                    "listingType" to cleanListingType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpsertCatalogNftPrice(
        nft: NftItem,
        newPriceUsdt: Double,
        listingType: String
    ): Result<Unit> {
        return try {
            requireUserId()
            require(newPriceUsdt > 0.0) { "USDT price must be greater than zero." }
            val existing = db.collection("nfts").document(nft.id).get().await()
            if (existing.exists()) {
                adminUpdateNftPrice(nft.id, newPriceUsdt, listingType)
            } else {
                adminCreateNft(
                    title = nft.title,
                    description = nft.description,
                    collectionName = nft.collectionName,
                    category = nft.category,
                    rarity = nft.rarity,
                    blockchain = nft.blockchain,
                    listingType = listingType,
                    priceUsdt = newPriceUsdt,
                    royaltyPercent = nft.royaltyPercent.toInt(),
                    mediaResKey = nft.mediaResKey,
                    localMediaUri = nft.localMediaUri,
                    verified = true,
                    featured = nft.featured,
                    listed = true,
                    visibility = "PUBLIC",
                    customDocId = nft.id
                ).map { Unit }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "nfts/${nft.id}")
            Result.failure(e)
        }
    }

    suspend fun adminModerateNft(
        nftId: String,
        verified: Boolean,
        featured: Boolean,
        listed: Boolean,
        visibility: String
    ): Result<Unit> {
        val path = "nfts/$nftId"
        return try {
            requireUserId()
            val cleanVisibility = if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC"
            db.collection("nfts").document(nftId).update(
                mapOf(
                    "verified" to verified,
                    "featured" to featured,
                    "listed" to listed,
                    "visibility" to cleanVisibility,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteNft(nftId: String): Result<Unit> {
        val path = "nfts/$nftId"
        return try {
            requireUserId()
            db.collection("nfts").document(nftId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserPoints(targetUserId: String, newPoints: Long): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val safePoints = newPoints.coerceAtLeast(0L)
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "novaPoints" to safePoints,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserUsdt(targetUserId: String, newUsdtBalance: Double): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val safeUsdt = newUsdtBalance.coerceAtLeast(0.0)
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "usdcBalance" to safeUsdt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserEarnings(
        targetUserId: String,
        referralEarningsUsdt: Double,
        nftSalesEarningsUsdt: Double
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val safeRef = referralEarningsUsdt.coerceAtLeast(0.0)
            val safeSales = nftSalesEarningsUsdt.coerceAtLeast(0.0)
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "referralEarningsUsdt" to safeRef,
                    "nftSalesEarningsUsdt" to safeSales,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdatePlatformConfig(
        commissionPercent: Double,
        referralBonusPoints: Long,
        dailyCheckInPoints: Long,
        featuredBannerTitle: String
    ): Result<Unit> {
        val path = "platform_config/marketplace"
        return try {
            requireUserId()
            db.collection("platform_config").document("marketplace").set(
                mapOf(
                    "publicConfig" to true,
                    "commissionPercent" to commissionPercent.coerceIn(0.0, 20.0),
                    "referralBonusPoints" to referralBonusPoints.coerceIn(0L, 100000L),
                    "dailyCheckInPoints" to dailyCheckInPoints.coerceIn(0L, 10000L),
                    "featuredBannerTitle" to featuredBannerTitle.trim().ifBlank { "Genesis Nebula Drop" }.take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(title: String, message: String): Result<Unit> {
        val docRef = db.collection("announcements").document()
        return try {
            val uid = requireUserId()
            db.collection("announcements").document(docRef.id).set(
                mapOf(
                    "title" to title.trim().take(100),
                    "message" to message.trim().take(400),
                    "published" to true,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleAnnouncement(announcementId: String, published: Boolean): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).update(
                mapOf("published" to published)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAnnouncement(announcementId: String): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun syncReferralChainNode(
        uid: String,
        displayName: String,
        referralCode: String,
        walletNumber: String,
        directReferrerCode: String,
        totalDepositedUsd: Double = 0.0,
        isAdminSync: Boolean = false
    ) {
        val cleanCode = referralCode.trim().uppercase().take(24)
        if (uid.isBlank() || cleanCode.isBlank()) return
        val l1 = directReferrerCode.trim().uppercase().take(24).takeIf { it.isNotBlank() && it != cleanCode }.orEmpty()
        var l2 = ""
        var l3 = ""
        var l4 = ""
        if (l1.isNotBlank()) {
            val l1ChainDoc = runCatching {
                db.collection("referral_chain")
                    .whereEqualTo("referralCode", l1)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .firstOrNull { it.id != uid }
            }.getOrNull()
            if (l1ChainDoc != null) {
                l2 = l1ChainDoc.getString("level1UplineCode")?.trim()?.uppercase().orEmpty()
                    .takeIf { it.isNotBlank() && it != cleanCode && it != l1 }.orEmpty()
                l3 = l1ChainDoc.getString("level2UplineCode")?.trim()?.uppercase().orEmpty()
                    .takeIf { it.isNotBlank() && it != cleanCode && it != l1 && it != l2 }.orEmpty()
                l4 = l1ChainDoc.getString("level3UplineCode")?.trim()?.uppercase().orEmpty()
                    .takeIf { it.isNotBlank() && it != cleanCode && it != l1 && it != l2 && it != l3 }.orEmpty()
            } else if (isAdminSync) {
                val l1User = runCatching {
                    db.collection("users").whereEqualTo("referralCode", l1).limit(1).get().await().documents.firstOrNull()
                }.getOrNull()
                l2 = l1User?.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                    .takeIf { it.isNotBlank() && it != cleanCode && it != l1 }.orEmpty()
                if (l2.isNotBlank()) {
                    val l2User = runCatching {
                        db.collection("users").whereEqualTo("referralCode", l2).limit(1).get().await().documents.firstOrNull()
                    }.getOrNull()
                    l3 = l2User?.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                        .takeIf { it.isNotBlank() && it != cleanCode && it != l1 && it != l2 }.orEmpty()
                    if (l3.isNotBlank()) {
                        val l3User = runCatching {
                            db.collection("users").whereEqualTo("referralCode", l3).limit(1).get().await().documents.firstOrNull()
                        }.getOrNull()
                        l4 = l3User?.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                            .takeIf { it.isNotBlank() && it != cleanCode && it != l1 && it != l2 && it != l3 }.orEmpty()
                    }
                }
            }
        }
        val uplines = listOf(l1, l2, l3, l4).filter { it.isNotBlank() }.distinct().take(4)
        val chainRef = db.collection("referral_chain").document(uid)
        val existingSnap = runCatching { chainRef.get().await() }.getOrNull()
        val safeName = displayName.trim().ifBlank { "Luna Collector" }.take(60)
        val safeWalletNo = walletNumber.filter(Char::isDigit).take(16)
        if (existingSnap == null || !existingSnap.exists()) {
            val safeDeposit = if (isAdminSync) totalDepositedUsd.coerceAtLeast(0.0) else 0.0
            val activeDep = isAdminSync && safeDeposit >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT
            chainRef.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "referralCode" to cleanCode,
                    "walletNumber" to safeWalletNo,
                    "level1UplineCode" to l1,
                    "level2UplineCode" to l2,
                    "level3UplineCode" to l3,
                    "level4UplineCode" to l4,
                    "uplineCodes" to uplines,
                    "activeDepositor" to activeDep,
                    "totalDepositedUsd" to safeDeposit,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            val existingL1 = existingSnap.getString("level1UplineCode").orEmpty()
            val updateMap = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "walletNumber" to safeWalletNo,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isAdminSync) {
                if (l1.isNotBlank()) {
                    updateMap["level1UplineCode"] = l1
                    updateMap["level2UplineCode"] = l2
                    updateMap["level3UplineCode"] = l3
                    updateMap["level4UplineCode"] = l4
                    updateMap["uplineCodes"] = uplines
                }
                val safeDeposit = totalDepositedUsd.coerceAtLeast(0.0)
                updateMap["activeDepositor"] = safeDeposit >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT
                updateMap["totalDepositedUsd"] = safeDeposit
                chainRef.update(updateMap).await()
            } else if (existingL1.isBlank() && l1.isNotBlank()) {
                updateMap["level1UplineCode"] = l1
                updateMap["level2UplineCode"] = l2
                updateMap["level3UplineCode"] = l3
                updateMap["level4UplineCode"] = l4
                updateMap["uplineCodes"] = uplines
                chainRef.update(updateMap).await()
            }
        }
    }

    fun observeReferralChainMembers(myReferralCode: String): Flow<List<ReferralChainMember>> {
        val cleanCode = myReferralCode.trim().uppercase()
        if (cleanCode.isBlank()) return flow { emit(emptyList()) }
        return db.collection("referral_chain")
            .whereArrayContains("uplineCodes", cleanCode)
            .limit(400)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    val uid = doc.getString("userId") ?: doc.id
                    val l1 = doc.getString("level1UplineCode")?.trim()?.uppercase().orEmpty()
                    val l2 = doc.getString("level2UplineCode")?.trim()?.uppercase().orEmpty()
                    val l3 = doc.getString("level3UplineCode")?.trim()?.uppercase().orEmpty()
                    val l4 = doc.getString("level4UplineCode")?.trim()?.uppercase().orEmpty()
                    val level = when {
                        l1 == cleanCode -> 1
                        l2 == cleanCode -> 2
                        l3 == cleanCode -> 3
                        l4 == cleanCode -> 4
                        else -> return@mapNotNull null
                    }
                    val uplines = (doc.get("uplineCodes") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?: listOf(l1, l2, l3, l4).filter { it.isNotBlank() }
                    ReferralChainMember(
                        userId = uid,
                        displayName = doc.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Luna Collector",
                        referralCode = doc.getString("referralCode").orEmpty(),
                        walletNumber = doc.getString("walletNumber").orEmpty(),
                        level = level,
                        level1UplineCode = l1,
                        level2UplineCode = l2,
                        level3UplineCode = l3,
                        level4UplineCode = l4,
                        uplineCodes = uplines,
                        activeDepositor = doc.getBoolean("activeDepositor") ?: false,
                        totalDepositedUsd = (doc.getDouble("totalDepositedUsd") ?: 0.0).coerceAtLeast(0.0),
                        joinedAtMillis = doc.getTimestamp("joinedAt")?.toDate()?.time ?: System.currentTimeMillis()
                    )
                }.sortedWith(compareBy<ReferralChainMember> { it.level }.thenByDescending { it.joinedAtMillis })
            }
            .catch { emit(emptyList()) }
    }

    private suspend fun evaluateAndPayChainLevelMilestones(
        uplineUid: String,
        uplineRefCode: String,
        txChain: String,
        membersPerLevel: Int,
        level1RewardUsdt: Double,
        level2RewardUsdt: Double,
        level3RewardUsdt: Double,
        monthlySalaryUsdt: Double
    ) {
        val base = membersPerLevel.coerceIn(2, 10)
        val targets = listOf(base, base * base, base * base * base, base * base * base * base)
        if (uplineUid.isBlank() || uplineRefCode.isBlank()) return
        val activeChainCount = runCatching {
            db.collection("referral_chain")
                .whereArrayContains("uplineCodes", uplineRefCode)
                .limit(400)
                .get()
                .await()
                .documents
                .count { it.getBoolean("activeDepositor") == true }
        }.getOrDefault(0)
        val completedLevels = when {
            activeChainCount >= targets[3] -> 4
            activeChainCount >= targets[2] -> 3
            activeChainCount >= targets[1] -> 2
            activeChainCount >= targets[0] -> 1
            else -> 0
        }
        if (completedLevels <= 0) return

        val uplineRef = db.collection("users").document(uplineUid)
        val existingRewards = runCatching {
            uplineRef.collection("transactions")
                .whereEqualTo("txType", "REWARD")
                .limit(100)
                .get()
                .await()
                .documents
        }.getOrDefault(emptyList())
        val paidTags = existingRewards.mapNotNull { it.getString("counterpartyAddress")?.trim()?.uppercase() }.toSet()

        val payouts = mutableListOf<Pair<String, Pair<String, Double>>>()
        val levelBonuses = listOf(
            level1RewardUsdt.coerceAtLeast(0.0),
            level2RewardUsdt.coerceAtLeast(0.0),
            level3RewardUsdt.coerceAtLeast(0.0)
        )
        // One-time level completion bonuses for Levels 1, 2, 3 ($30, $100, $200)
        for (lvl in 1..minOf(completedLevels, 3)) {
            val bonus = levelBonuses[lvl - 1]
            val target = targets[lvl - 1]
            val tag = "CHAIN_LEVEL_$lvl"
            if (bonus > 0.0 && tag !in paidTags) {
                payouts += tag to ("Level $lvl Complete Reward ($target/$target Team)" to bonus)
            }
        }
        // Monthly Salary is EXCLUSIVELY for Level 4 (256 active members -> $250/month)
        val safeSalary = monthlySalaryUsdt.coerceAtLeast(0.0)
        if (completedLevels >= 4 && safeSalary > 0.0 && "CHAIN_MONTHLY_SALARY_1" !in paidTags) {
            payouts += "CHAIN_MONTHLY_SALARY_1" to ("Level 4 Monthly Salary (Month #1 • ${targets[3]} Team)" to safeSalary)
        }
        if (payouts.isEmpty()) return

        val totalCredit = payouts.sumOf { it.second.second }
        val latestSnap = uplineRef.get().await()
        val curRefEarn = latestSnap.getDouble("referralEarningsUsdt") ?: 0.0
        val curComm = latestSnap.getDouble("commissionEarnedEth") ?: 0.0
        uplineRef.update(
            mapOf(
                "referralEarningsUsdt" to (curRefEarn + totalCredit),
                "commissionEarnedEth" to (curComm + totalCredit),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        payouts.forEach { (tag, meta) ->
            recordTransactionInternal(
                uid = uplineUid,
                txType = "REWARD",
                title = meta.first.take(100),
                amount = meta.second,
                currency = "USDT",
                gasFee = 0.0,
                chain = txChain,
                counterpartyAddress = tag,
                nftId = null
            )
        }
    }

    suspend fun adminPayChainMonthlySalary(
        targetUid: String,
        salaryUsdt: Double = 250.0,
        membersPerLevel: Int = 4
    ): Result<Int> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val safeSalary = salaryUsdt.coerceAtLeast(1.0)
            val base = membersPerLevel.coerceIn(2, 10)
            val requiredMembers = base * base * base * base // Level 4 = 256 (Salary ONLY for Level 4)
            val userRef = db.collection("users").document(targetUid)
            val userSnap = userRef.get().await()
            require(userSnap.exists()) { "Customer profile not found." }
            val refCode = userSnap.getString("referralCode")?.trim()?.uppercase().orEmpty()
            require(refCode.isNotBlank()) { "Customer referral code missing." }

            val activeCount = db.collection("referral_chain")
                .whereArrayContains("uplineCodes", refCode)
                .limit(400)
                .get()
                .await()
                .documents
                .count { it.getBoolean("activeDepositor") == true }
            require(activeCount >= requiredMembers) {
                "Customer has $activeCount/$requiredMembers active chain members. Monthly salary is for Level 4 ($requiredMembers members) only."
            }

            val existingSalaryDocs = userRef.collection("transactions")
                .whereEqualTo("txType", "REWARD")
                .limit(100)
                .get()
                .await()
                .documents
                .filter { doc ->
                    doc.getString("counterpartyAddress")?.trim()?.uppercase()?.startsWith("CHAIN_MONTHLY_SALARY_") == true
                }
            val nowMs = System.currentTimeMillis()
            val latestPaidMs = existingSalaryDocs.maxOfOrNull { it.getTimestamp("createdAt")?.toDate()?.time ?: 0L } ?: 0L
            val cooldownMs = 28L * 24L * 60L * 60L * 1000L
            if (latestPaidMs > 0L && (nowMs - latestPaidMs) < cooldownMs) {
                val daysLeft = (((latestPaidMs + cooldownMs) - nowMs) / (24L * 60L * 60L * 1000L)).coerceAtLeast(1L)
                return Result.failure(IllegalStateException("Monthly salary already paid recently. Next payout unlocks in $daysLeft day(s)."))
            }

            val nextMonth = existingSalaryDocs.size + 1
            val curRefEarn = userSnap.getDouble("referralEarningsUsdt") ?: 0.0
            val curComm = userSnap.getDouble("commissionEarnedEth") ?: 0.0
            userRef.update(
                mapOf(
                    "referralEarningsUsdt" to (curRefEarn + safeSalary),
                    "commissionEarnedEth" to (curComm + safeSalary),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransactionInternal(
                uid = targetUid,
                txType = "REWARD",
                title = "Level 4 Monthly Salary (Month #$nextMonth)".take(100),
                amount = safeSalary,
                currency = "USDT",
                gasFee = 0.0,
                chain = "Chain Salary",
                counterpartyAddress = "CHAIN_MONTHLY_SALARY_$nextMonth",
                nftId = null
            )
            Result.success(nextMonth)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewDeposit(
        tx: WalletTransaction,
        targetStatus: String,
        welcomeBonusUsdt: Double = 5.0,
        referrerBonusUsdt: Double = 15.0,
        chainSystemEnabled: Boolean = true,
        chainLevel2BonusUsdt: Double = 5.0,
        chainLevel3BonusUsdt: Double = 2.0,
        chainMembersPerLevel: Int = 4,
        chainLevelCompletionBonusUsdt: Double = 30.0,
        chainLevel2RewardUsdt: Double = 100.0,
        chainLevel3RewardUsdt: Double = 200.0,
        chainMonthlySalaryUsdt: Double = 250.0
    ): Result<Double> {
        val txPath = "users/${tx.userId}/transactions/${tx.id}"
        return try {
            requireUserId()
            require(tx.txType == "DEPOSIT") { "Only deposit transactions can be reviewed." }
            val normalizedTarget = targetStatus.uppercase()
            require(normalizedTarget in listOf("CONFIRMED", "PENDING", "REJECTED")) {
                "Unsupported deposit status: $targetStatus"
            }
            val currentStatus = tx.status.uppercase()
            if (currentStatus == normalizedTarget) {
                return Result.success(tx.amount)
            }

            val txRef = db.collection("users").document(tx.userId).collection("transactions").document(tx.id)
            txRef.update(mapOf("status" to normalizedTarget)).await()

            val shouldCredit = currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED"
            val shouldReverseCredit = currentStatus == "CONFIRMED" && normalizedTarget != "CONFIRMED"
            if (shouldCredit || shouldReverseCredit) {
                val userRef = db.collection("users").document(tx.userId)
                val userSnap = userRef.get().await()
                val curBal = userSnap.getDouble("usdcBalance") ?: 0.0
                val curDep = userSnap.getDouble("totalDepositedUsd") ?: 0.0
                val curCount = userSnap.getLong("depositCount") ?: 0L
                val curRefEarn = userSnap.getDouble("referralEarningsUsdt") ?: 0.0
                val curComm = userSnap.getDouble("commissionEarnedEth") ?: 0.0
                val referredByCode = userSnap.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                val customerName = userSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: tx.userId.take(10)
                val customerRefCode = userSnap.getString("referralCode")?.trim()?.uppercase().orEmpty()
                val customerWalletNo = userSnap.getString("walletNumber").orEmpty()

                val nextBal = if (shouldCredit) curBal + tx.amount else (curBal - tx.amount).coerceAtLeast(0.0)
                val nextDep = if (shouldCredit) curDep + tx.amount else (curDep - tx.amount).coerceAtLeast(0.0)
                val nextCount = if (shouldCredit) curCount + 1L else (curCount - 1L).coerceAtLeast(0L)

                var nextRefEarn = curRefEarn
                var nextComm = curComm
                var grantReferralBonusNow = false

                // Credit referral & 4-level chain bonuses on first 100+ USDT deposit (never on P2P)
                if (shouldCredit &&
                    referredByCode.isNotBlank() &&
                    curDep < UserProfile.REFERRAL_MIN_DEPOSIT_USDT &&
                    nextDep >= UserProfile.REFERRAL_MIN_DEPOSIT_USDT
                ) {
                    val existingRewards = runCatching {
                        userRef.collection("transactions")
                            .whereEqualTo("txType", "REWARD")
                            .limit(25)
                            .get()
                            .await()
                    }.getOrNull()
                    val alreadyPaid = existingRewards?.documents?.any { doc ->
                        doc.getString("counterpartyAddress")?.trim()?.equals(referredByCode, ignoreCase = true) == true
                    } == true
                    if (!alreadyPaid) {
                        val safeWelcome = welcomeBonusUsdt.coerceAtLeast(0.0)
                        val safeReferrerBonus = referrerBonusUsdt.coerceAtLeast(0.0)
                        if (safeWelcome > 0.0) {
                            nextRefEarn += safeWelcome
                            nextComm += safeWelcome
                        }
                        if (safeWelcome > 0.0 || safeReferrerBonus > 0.0 || chainSystemEnabled) {
                            grantReferralBonusNow = true
                        }
                    }
                }

                userRef.update(
                    mapOf(
                        "usdcBalance" to nextBal,
                        "totalDepositedUsd" to nextDep,
                        "depositCount" to nextCount,
                        "referralEarningsUsdt" to nextRefEarn,
                        "commissionEarnedEth" to nextComm,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                // Keep /referral_chain/{uid} live with updated deposit status & 4-level uplines
                runCatching {
                    syncReferralChainNode(
                        uid = tx.userId,
                        displayName = customerName,
                        referralCode = customerRefCode,
                        walletNumber = customerWalletNo,
                        directReferrerCode = referredByCode,
                        totalDepositedUsd = nextDep,
                        isAdminSync = true
                    )
                }

                if (grantReferralBonusNow) {
                    val visitedUids = mutableSetOf(tx.userId)
                    val uplinesToEvaluate = mutableListOf<Pair<String, String>>() // uid to referralCode
                    val safeWelcome = welcomeBonusUsdt.coerceAtLeast(0.0)
                    if (safeWelcome > 0.0) {
                        recordTransactionInternal(
                            uid = tx.userId,
                            txType = "REWARD",
                            title = "Referral Deposit Bonus ($referredByCode • 100+ USDT)",
                            amount = safeWelcome,
                            currency = "USDT",
                            gasFee = 0.0,
                            chain = tx.chain,
                            counterpartyAddress = referredByCode,
                            nftId = null
                        )
                    }
                    // Level 1 (Direct Referrer)
                    val safeReferrerBonus = referrerBonusUsdt.coerceAtLeast(0.0)
                    val level1Doc = runCatching {
                        db.collection("users")
                            .whereEqualTo("referralCode", referredByCode)
                            .limit(1)
                            .get()
                            .await()
                            .documents
                            .firstOrNull { it.id !in visitedUids }
                    }.getOrNull()
                    if (level1Doc != null) {
                        visitedUids += level1Doc.id
                        uplinesToEvaluate += level1Doc.id to referredByCode
                        if (safeReferrerBonus > 0.0) {
                            val rRefEarn = level1Doc.getDouble("referralEarningsUsdt") ?: 0.0
                            val rComm = level1Doc.getDouble("commissionEarnedEth") ?: 0.0
                            val rInvited = level1Doc.getLong("invitedCount") ?: 0L
                            val rActive = level1Doc.getLong("activeTradersCount") ?: 0L
                            level1Doc.reference.update(
                                mapOf(
                                    "referralEarningsUsdt" to (rRefEarn + safeReferrerBonus),
                                    "commissionEarnedEth" to (rComm + safeReferrerBonus),
                                    "invitedCount" to (rInvited + 1L),
                                    "activeTradersCount" to (rActive + 1L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                            recordTransactionInternal(
                                uid = level1Doc.id,
                                txType = "REWARD",
                                title = "L1 Referral Bonus ($customerName • 100+ USDT)".take(100),
                                amount = safeReferrerBonus,
                                currency = "USDT",
                                gasFee = 0.0,
                                chain = tx.chain,
                                counterpartyAddress = customerRefCode.ifBlank { tx.userId.take(12) },
                                nftId = null
                            )
                        }

                        // Level 2, Level 3 & Level 4 Chain Upline Traversal (when Chain System is enabled)
                        if (chainSystemEnabled) {
                            val level2Code = level1Doc.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                            if (level2Code.isNotBlank()) {
                                val level2Doc = runCatching {
                                    db.collection("users")
                                        .whereEqualTo("referralCode", level2Code)
                                        .limit(1)
                                        .get()
                                        .await()
                                        .documents
                                        .firstOrNull { it.id !in visitedUids }
                                }.getOrNull()
                                if (level2Doc != null) {
                                    visitedUids += level2Doc.id
                                    uplinesToEvaluate += level2Doc.id to level2Code
                                    val safeL2Bonus = chainLevel2BonusUsdt.coerceAtLeast(0.0)
                                    if (safeL2Bonus > 0.0) {
                                        val l2RefEarn = level2Doc.getDouble("referralEarningsUsdt") ?: 0.0
                                        val l2Comm = level2Doc.getDouble("commissionEarnedEth") ?: 0.0
                                        val l2Active = level2Doc.getLong("activeTradersCount") ?: 0L
                                        level2Doc.reference.update(
                                            mapOf(
                                                "referralEarningsUsdt" to (l2RefEarn + safeL2Bonus),
                                                "commissionEarnedEth" to (l2Comm + safeL2Bonus),
                                                "activeTradersCount" to (l2Active + 1L),
                                                "updatedAt" to FieldValue.serverTimestamp()
                                            )
                                        ).await()
                                        recordTransactionInternal(
                                            uid = level2Doc.id,
                                            txType = "REWARD",
                                            title = "L2 Chain Bonus ($customerName • 100+ USDT)".take(100),
                                            amount = safeL2Bonus,
                                            currency = "USDT",
                                            gasFee = 0.0,
                                            chain = tx.chain,
                                            counterpartyAddress = customerRefCode.ifBlank { tx.userId.take(12) },
                                            nftId = null
                                        )
                                    }

                                    // Level 3 Upline
                                    val level3Code = level2Doc.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                                    if (level3Code.isNotBlank()) {
                                        val level3Doc = runCatching {
                                            db.collection("users")
                                                .whereEqualTo("referralCode", level3Code)
                                                .limit(1)
                                                .get()
                                                .await()
                                                .documents
                                                .firstOrNull { it.id !in visitedUids }
                                        }.getOrNull()
                                        if (level3Doc != null) {
                                            visitedUids += level3Doc.id
                                            uplinesToEvaluate += level3Doc.id to level3Code
                                            val safeL3Bonus = chainLevel3BonusUsdt.coerceAtLeast(0.0)
                                            if (safeL3Bonus > 0.0) {
                                                val l3RefEarn = level3Doc.getDouble("referralEarningsUsdt") ?: 0.0
                                                val l3Comm = level3Doc.getDouble("commissionEarnedEth") ?: 0.0
                                                val l3Active = level3Doc.getLong("activeTradersCount") ?: 0L
                                                level3Doc.reference.update(
                                                    mapOf(
                                                        "referralEarningsUsdt" to (l3RefEarn + safeL3Bonus),
                                                        "commissionEarnedEth" to (l3Comm + safeL3Bonus),
                                                        "activeTradersCount" to (l3Active + 1L),
                                                        "updatedAt" to FieldValue.serverTimestamp()
                                                    )
                                                ).await()
                                                recordTransactionInternal(
                                                    uid = level3Doc.id,
                                                    txType = "REWARD",
                                                    title = "L3 Chain Bonus ($customerName • 100+ USDT)".take(100),
                                                    amount = safeL3Bonus,
                                                    currency = "USDT",
                                                    gasFee = 0.0,
                                                    chain = tx.chain,
                                                    counterpartyAddress = customerRefCode.ifBlank { tx.userId.take(12) },
                                                    nftId = null
                                                )
                                            }

                                            // Level 4 Upline
                                            val level4Code = level3Doc.getString("referredByCode")?.trim()?.uppercase().orEmpty()
                                            if (level4Code.isNotBlank()) {
                                                val level4Doc = runCatching {
                                                    db.collection("users")
                                                        .whereEqualTo("referralCode", level4Code)
                                                        .limit(1)
                                                        .get()
                                                        .await()
                                                        .documents
                                                        .firstOrNull { it.id !in visitedUids }
                                                }.getOrNull()
                                                if (level4Doc != null) {
                                                    visitedUids += level4Doc.id
                                                    uplinesToEvaluate += level4Doc.id to level4Code
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Check 4-Level Chain Milestones (L1=4:$30, L2=16:$100, L3=64:$200, L4=256:$250/Month Salary ONLY at Level 4)
                    if (chainSystemEnabled) {
                        uplinesToEvaluate.forEach { (uplineUid, uplineCode) ->
                            runCatching {
                                evaluateAndPayChainLevelMilestones(
                                    uplineUid = uplineUid,
                                    uplineRefCode = uplineCode,
                                    txChain = tx.chain,
                                    membersPerLevel = chainMembersPerLevel,
                                    level1RewardUsdt = chainLevelCompletionBonusUsdt,
                                    level2RewardUsdt = chainLevel2RewardUsdt,
                                    level3RewardUsdt = chainLevel3RewardUsdt,
                                    monthlySalaryUsdt = chainMonthlySalaryUsdt
                                )
                            }
                        }
                    }
                }
            }
            Result.success(tx.amount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, txPath)
            Result.failure(e)
        }
    }

    suspend fun adminReviewWithdrawal(tx: WalletTransaction, targetStatus: String): Result<Double> {
        val txPath = "users/${tx.userId}/transactions/${tx.id}"
        return try {
            requireUserId()
            require(tx.txType == "WITHDRAW") { "Only withdrawal transactions can be reviewed." }
            val normalizedTarget = targetStatus.uppercase()
            require(normalizedTarget in listOf("CONFIRMED", "PENDING", "REJECTED")) {
                "Unsupported withdrawal status: $targetStatus"
            }
            val currentStatus = tx.status.uppercase()
            if (currentStatus == normalizedTarget) {
                return Result.success(tx.amount)
            }

            val txRef = db.collection("users").document(tx.userId).collection("transactions").document(tx.id)
            txRef.update(mapOf("status" to normalizedTarget)).await()

            val userRef = db.collection("users").document(tx.userId)
            val userSnap = userRef.get().await()
            val curUsdc = userSnap.getDouble("usdcBalance") ?: 0.0
            val curSalesEarnings = userSnap.getDouble("nftSalesEarningsUsdt") ?: 0.0
            val curReferralEarnings = userSnap.getDouble("referralEarningsUsdt") ?: 0.0
            val curWithdrawnUsd = userSnap.getDouble("totalWithdrawnUsd") ?: 0.0
            val curWithdrawCount = userSnap.getLong("withdrawalCount") ?: 0L
            val curLastWithdrawDay = userSnap.getLong("lastWithdrawalDay") ?: 0L
            val curLastWithdrawAtMs = userSnap.getLong("lastWithdrawalAtMillis") ?: 0L

            var nextUsdc = curUsdc
            var nextSalesEarnings = curSalesEarnings
            var nextReferralEarnings = curReferralEarnings
            var nextWithdrawnUsd = curWithdrawnUsd
            var nextWithdrawCount = curWithdrawCount
            var nextLastWithdrawDay = curLastWithdrawDay
            var nextLastWithdrawAtMs = curLastWithdrawAtMs

            // Adjust withdrawn stats when moving into/out of CONFIRMED
            if (currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED") {
                nextWithdrawnUsd = curWithdrawnUsd + tx.amount
                nextWithdrawCount = curWithdrawCount + 1L
            } else if (currentStatus == "CONFIRMED" && normalizedTarget != "CONFIRMED") {
                nextWithdrawnUsd = (curWithdrawnUsd - tx.amount).coerceAtLeast(0.0)
                nextWithdrawCount = (curWithdrawCount - 1L).coerceAtLeast(0L)
            }

            // Refund held USDT back to Earnings Wallet on REJECTED, or re-hold from Earnings Wallet if moving out of REJECTED
            if (currentStatus != "REJECTED" && normalizedTarget == "REJECTED") {
                nextSalesEarnings = curSalesEarnings + tx.amount
                nextLastWithdrawDay = 0L
                nextLastWithdrawAtMs = 0L
            } else if (currentStatus == "REJECTED" && normalizedTarget != "REJECTED") {
                val deductSales = minOf(curSalesEarnings, tx.amount)
                val rem1 = (tx.amount - deductSales).coerceAtLeast(0.0)
                val deductRef = minOf(curReferralEarnings, rem1)
                nextSalesEarnings = (curSalesEarnings - deductSales).coerceAtLeast(0.0)
                nextReferralEarnings = (curReferralEarnings - deductRef).coerceAtLeast(0.0)
            }

            userRef.update(
                mapOf(
                    "usdcBalance" to nextUsdc,
                    "nftSalesEarningsUsdt" to nextSalesEarnings,
                    "referralEarningsUsdt" to nextReferralEarnings,
                    "totalWithdrawnUsd" to nextWithdrawnUsd,
                    "withdrawalCount" to nextWithdrawCount,
                    "lastWithdrawalDay" to nextLastWithdrawDay,
                    "lastWithdrawalAtMillis" to nextLastWithdrawAtMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(tx.amount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, txPath)
            Result.failure(e)
        }
    }

    suspend fun adminReviewTransfer(tx: WalletTransaction, targetStatus: String): Result<String> {
        val txPath = "users/${tx.userId}/transactions/${tx.id}"
        return try {
            requireUserId()
            require(tx.txType == "SEND" && tx.chain == "Internal Transfer") {
                "Only customer-to-customer USDT transfers can be reviewed here."
            }
            val normalizedTarget = targetStatus.uppercase()
            require(normalizedTarget in listOf("CONFIRMED", "PENDING", "REJECTED")) {
                "Unsupported transfer status: $targetStatus"
            }
            val currentStatus = tx.status.uppercase()
            if (currentStatus == normalizedTarget) {
                return Result.success("Transfer is already $normalizedTarget")
            }

            val recipientDoc = findRecipientDocForTransfer(tx.counterpartyAddress, tx.userId)

            val senderRef = db.collection("users").document(tx.userId)
            val senderSnap = senderRef.get().await()
            val curSenderUsdc = senderSnap.getDouble("usdcBalance") ?: 0.0
            val curSenderSales = senderSnap.getDouble("nftSalesEarningsUsdt") ?: 0.0
            val curSenderRefEarn = senderSnap.getDouble("referralEarningsUsdt") ?: 0.0

            if (currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED") {
                require(recipientDoc != null) {
                    "Recipient '${tx.counterpartyAddress}' not found in registered accounts. Verify Unique Wallet Number or click Reject & Refund."
                }
                if (currentStatus == "REJECTED") {
                    val senderAvail = curSenderUsdc + curSenderSales + curSenderRefEarn
                    require(senderAvail + 0.0001 >= tx.amount) {
                        "Sender no longer has ${"%,.2f".format(tx.amount)} USDT available to re-approve this transfer."
                    }
                }
            }

            // Update sender balance when moving into or out of REJECTED
            if (currentStatus != "REJECTED" && normalizedTarget == "REJECTED") {
                senderRef.update(
                    mapOf(
                        "usdcBalance" to (curSenderUsdc + tx.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (currentStatus == "REJECTED" && normalizedTarget != "REJECTED") {
                val d1 = minOf(curSenderUsdc, tx.amount)
                val r1 = (tx.amount - d1).coerceAtLeast(0.0)
                val d2 = minOf(curSenderSales, r1)
                val r2 = (r1 - d2).coerceAtLeast(0.0)
                val d3 = minOf(curSenderRefEarn, r2)
                senderRef.update(
                    mapOf(
                        "usdcBalance" to (curSenderUsdc - d1).coerceAtLeast(0.0),
                        "nftSalesEarningsUsdt" to (curSenderSales - d2).coerceAtLeast(0.0),
                        "referralEarningsUsdt" to (curSenderRefEarn - d3).coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val txRef = db.collection("users").document(tx.userId).collection("transactions").document(tx.id)
            txRef.update(mapOf("status" to normalizedTarget)).await()

            var recipientLabel = tx.counterpartyAddress
            if (currentStatus != "CONFIRMED" && normalizedTarget == "CONFIRMED" && recipientDoc != null) {
                val recipientUsdc = recipientDoc.getDouble("usdcBalance") ?: 0.0
                recipientLabel = recipientDoc.getString("displayName")?.takeIf { it.isNotBlank() }
                    ?: recipientDoc.getString("email")
                    ?: recipientDoc.id.take(10)
                recipientDoc.reference.update(
                    mapOf(
                        "usdcBalance" to (recipientUsdc + tx.amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                val senderName = senderSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: tx.userId.take(10)
                val senderWalletNum = senderSnap.getString("walletNumber")?.takeIf { it.isNotBlank() }
                    ?: NovaCatalog.generateWalletNumber(tx.userId)
                recordTransactionInternal(
                    uid = recipientDoc.id,
                    txType = "REWARD",
                    title = "P2P Received ${"%,.2f".format(tx.amount)} USDT from $senderName (Main Wallet)".take(100),
                    amount = tx.amount,
                    currency = "USDT",
                    gasFee = 0.0,
                    chain = "Internal Transfer",
                    counterpartyAddress = senderWalletNum,
                    nftId = null,
                    status = "CONFIRMED"
                )
            } else if (currentStatus == "CONFIRMED" && normalizedTarget != "CONFIRMED" && recipientDoc != null) {
                val recipientUsdc = recipientDoc.getDouble("usdcBalance") ?: 0.0
                recipientLabel = recipientDoc.getString("displayName")?.takeIf { it.isNotBlank() }
                    ?: recipientDoc.id.take(10)
                recipientDoc.reference.update(
                    mapOf(
                        "usdcBalance" to (recipientUsdc - tx.amount).coerceAtLeast(0.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val msg = when (normalizedTarget) {
                "CONFIRMED" -> "Transfer approved! +${"%,.2f".format(tx.amount)} USDT credited to $recipientLabel"
                "PENDING" -> "Transfer moved to PENDING (${"%,.2f".format(tx.amount)} USDT)"
                else -> "Transfer rejected & ${"%,.2f".format(tx.amount)} USDT refunded to sender"
            }
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, txPath)
            Result.failure(e)
        }
    }

    suspend fun debitUsdtForStake(
        profile: UserProfile,
        amountUsdt: Double,
        poolName: String,
        durationDays: Int
    ): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            require(amountUsdt > 0.0) { "Stake amount must be greater than zero." }
            val currentBal = balanceForSymbol(profile, "USDT")
            require(currentBal >= amountUsdt) {
                "Insufficient USDT balance (have ${"%,.2f".format(currentBal)} USDT)."
            }
            db.collection("users").document(uid).update(
                mapOf(
                    "usdcBalance" to (currentBal - amountUsdt).coerceAtLeast(0.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransactionInternal(
                uid = uid,
                txType = "SEND",
                title = "Staked ${"%,.2f".format(amountUsdt)} USDT ($durationDays Days)",
                amount = amountUsdt,
                currency = "USDT",
                gasFee = 0.0,
                chain = "BEP20 (BNB)",
                counterpartyAddress = poolName.take(80),
                nftId = null
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun creditStakingDailyReward(
        profile: UserProfile,
        amountUsdt: Double,
        title: String,
        poolName: String
    ): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            require(amountUsdt > 0.0 && amountUsdt <= 100000.0) { "Invalid staking reward amount." }
            db.collection("users").document(uid).update(
                mapOf(
                    "nftSalesEarningsUsdt" to (profile.nftSalesEarningsUsdt + amountUsdt),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransactionInternal(
                uid = uid,
                txType = "REWARD",
                title = title.take(96),
                amount = amountUsdt,
                currency = "USDT",
                gasFee = 0.0,
                chain = "BEP20 (BNB)",
                counterpartyAddress = poolName.take(80),
                nftId = null
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun recordTransactionInternal(
        uid: String,
        txType: String,
        title: String,
        amount: Double,
        currency: String,
        gasFee: Double,
        chain: String,
        counterpartyAddress: String,
        nftId: String?,
        status: String = "CONFIRMED"
    ) {
        val txRef = db.collection("users").document(uid).collection("transactions").document()
        val payload = mapOf(
            "userId" to uid,
            "txType" to txType,
            "title" to title.take(100),
            "amount" to amount.coerceAtLeast(0.0),
            "currency" to currency.take(16),
            "gasFee" to gasFee.coerceAtLeast(0.0),
            "chain" to chain.take(32),
            "counterpartyAddress" to counterpartyAddress.take(100),
            "txHash" to NovaCatalog.generateTxHash("$uid:$title"),
            "nftId" to nftId,
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        txRef.set(payload).await()
    }

    private fun balanceForSymbol(profile: UserProfile, symbol: String): Double = when (symbol.uppercase()) {
        "USDT", "USDC" -> profile.usdcBalance
        "ETH" -> profile.ethBalance
        "MATIC" -> profile.maticBalance
        "BNB" -> profile.bnbBalance
        "SOL" -> profile.solBalance
        else -> profile.usdcBalance
    }

    private fun balanceFieldForSymbol(symbol: String): String = when (symbol.uppercase()) {
        "USDT", "USDC" -> "usdcBalance"
        "ETH" -> "ethBalance"
        "MATIC" -> "maticBalance"
        "BNB" -> "bnbBalance"
        "SOL" -> "solBalance"
        else -> "usdcBalance"
    }
}
