package com.example.data.model

import com.example.R
import java.security.MessageDigest

object NovaCatalog {

    val categories = listOf("All", "Trending", "Digital Art", "Music", "Collectibles", "New Drops")
    val blockchains = listOf("All", "Polygon", "BNB Chain", "Ethereum", "Solana")
    val mintBlockchains = listOf("Polygon", "BNB Chain", "Ethereum", "Solana")
    val rarities = listOf("All", "Common", "Rare", "Epic", "Legendary")

    val usdtNetworks = listOf("BEP20 (BNB)", "TRC20 (Tron)", "ERC20 (Ethereum)")
    const val DEFAULT_PLATFORM_USDT_ADDRESS = "0x6dD003C9D950707801898c5270b5736035b4A3e2"
    const val DEFAULT_PLATFORM_USDT_NETWORK = "BEP20 (BNB)"
    const val LEGACY_PLACEHOLDER_USDT_ADDRESS = "TLunaNFT7xK9pQ2mV4rW8sN3bH6yJ5cD9eF2"

    /** LunaNFT operates strictly in USDT across all chains and listings. */
    fun currencyForChain(@Suppress("UNUSED_PARAMETER") chain: String): String = "USDT"

    fun usdPricePerToken(symbol: String): Double = when (symbol.uppercase()) {
        "USDT", "USDC" -> 1.0
        "ETH" -> 3420.0
        "MATIC" -> 0.78
        "BNB" -> 615.0
        "SOL" -> 188.0
        else -> 1.0
    }

    val allBaseArtKeys: List<String> = listOf(
        "img_nft_cyber_monkey",
        "img_nft_neon_frog",
        "img_nft_obsidian_bear",
        "img_nft_cyber_panda",
        "img_nft_royal_tiger",
        "img_hero_nebula",
        "img_nft_cyber_oni",
        "img_nft_sonic_wave",
        "img_nft_aurora_relic"
    )

    fun drawableForKey(key: String): Int = when (key.substringBefore("#")) {
        "img_nft_cyber_monkey" -> R.drawable.img_nft_cyber_monkey
        "img_nft_neon_frog" -> R.drawable.img_nft_neon_frog
        "img_nft_obsidian_bear" -> R.drawable.img_nft_obsidian_bear
        "img_nft_cyber_panda" -> R.drawable.img_nft_cyber_panda
        "img_nft_royal_tiger" -> R.drawable.img_nft_royal_tiger
        "img_hero_nebula" -> R.drawable.img_hero_nebula
        "img_nft_cyber_oni" -> R.drawable.img_nft_cyber_oni
        "img_nft_sonic_wave" -> R.drawable.img_nft_sonic_wave
        "img_nft_aurora_relic" -> R.drawable.img_nft_aurora_relic
        else -> R.drawable.img_nft_cyber_monkey
    }

    val showcaseNfts: List<NftItem> = listOf(
        NftItem(
            id = "genesis_nebula_001",
            creatorId = "lunalabs_studio",
            creatorName = "LunaLabs Studio",
            originCreator = "LunaLabs Studio",
            ownerId = "lunalabs_vault",
            ownerName = "LunaVault Treasury",
            title = "Genesis Nebula #001",
            description = "Flagship crystalline prism artifact minted at LunaNFT Genesis with 7% creator royalty and instant USDT settlement.",
            collectionName = "Genesis Nebula",
            category = "New Drops",
            rarity = "Legendary",
            mediaType = "Image",
            mediaResKey = "img_hero_nebula",
            ipfsCid = "ipfs://bafybeigdyrzt5sfp7udm7hu76uh7y26nf3efuylqabf3oclgtqy55fbzdi",
            blockchain = "Ethereum",
            listingType = "BUY_NOW",
            priceCrypto = 650.0,
            currencySymbol = "USDT",
            highestBid = 0.0,
            royaltyPercent = 7L,
            listed = true,
            verified = true,
            featured = true,
            visibility = "PUBLIC",
            traits = listOf("Edition:1/1", "Spectrum:Prism", "Tier:Genesis", "Currency:USDT"),
            showcaseOnly = true
        ),
        NftItem(
            id = "cyber_guardian_404",
            creatorId = "kairo_3d",
            creatorName = "Kairo.art",
            originCreator = "Kairo.art",
            ownerId = "kairo_vault",
            ownerName = "Kairo Vault",
            title = "Cyber Guardian #404",
            description = "Obsidian armored cyber-sentinel with volumetric neon visor, verified provenance, and USDT-only auction bidding.",
            collectionName = "Cyber Sentinels",
            category = "Trending",
            rarity = "Epic",
            mediaType = "Image",
            mediaResKey = "img_nft_cyber_oni",
            ipfsCid = "ipfs://bafybeihdwdcefgh4dqkjv67uzcmw7ojee6xedzdetojuzjevtenxquvyku",
            blockchain = "Polygon",
            listingType = "AUCTION",
            priceCrypto = 420.0,
            currencySymbol = "USDT",
            highestBid = 340.0,
            royaltyPercent = 8L,
            listed = true,
            verified = true,
            featured = true,
            visibility = "PUBLIC",
            traits = listOf("Armor:Carbon", "Visor:CyanPulse", "Faction:Vanguard", "Rank:S"),
            showcaseOnly = true
        ),
        NftItem(
            id = "synthwave_echo_012",
            creatorId = "lyra_audio",
            creatorName = "Lyra Sound",
            originCreator = "Lyra Sound",
            ownerId = "lyra_vault",
            ownerName = "Lyra Vault",
            title = "Synthwave Echoes #12",
            description = "Master stem & lossless spatial audio collectible wrapped in a holographic frequency torus, traded exclusively in USDT.",
            collectionName = "Sonic Horizon",
            category = "Music",
            rarity = "Rare",
            mediaType = "Audio",
            mediaResKey = "img_nft_sonic_wave",
            ipfsCid = "ipfs://bafybeibxm2nsadl3fn6476f6n75o7y577z4s645x4c2y66v3d3c6m3y4q4",
            blockchain = "Solana",
            listingType = "BUY_NOW",
            priceCrypto = 185.0,
            currencySymbol = "USDT",
            highestBid = 0.0,
            royaltyPercent = 10L,
            listed = true,
            verified = true,
            featured = false,
            visibility = "PUBLIC",
            traits = listOf("BPM:128", "Format:FLAC+3D", "Stems:Included", "Key:F# Minor"),
            showcaseOnly = true
        ),
        NftItem(
            id = "aurora_monolith_007",
            creatorId = "obsidian_dao",
            creatorName = "Obsidian DAO",
            originCreator = "Obsidian DAO",
            ownerId = "obsidian_vault",
            ownerName = "Obsidian Treasury",
            title = "Aurora Monolith #07",
            description = "Fractured obsidian relic pulsing with emerald energy and USDT marketplace liquidity.",
            collectionName = "Aurora Relics",
            category = "Collectibles",
            rarity = "Legendary",
            mediaType = "Video",
            mediaResKey = "img_nft_aurora_relic",
            ipfsCid = "ipfs://bafybeiemxf5abjwjbikoz4mc3a3dla6ual3jsgpdr4cjr3oz3evfyavhwq",
            blockchain = "BNB Chain",
            listingType = "BUY_NOW",
            priceCrypto = 920.0,
            currencySymbol = "USDT",
            highestBid = 0.0,
            royaltyPercent = 6L,
            listed = true,
            verified = true,
            featured = true,
            visibility = "PUBLIC",
            traits = listOf("Core:Emerald", "Mass:4.2T", "Tier:VIP", "Origin:Relic"),
            showcaseOnly = true
        ),
        NftItem(
            id = "neon_sentinel_882",
            creatorId = "vektor_lab",
            creatorName = "Vektor Lab",
            originCreator = "Vektor Lab",
            ownerId = "vektor_vault",
            ownerName = "Vektor Treasury",
            title = "Neon Sentinel #882",
            description = "Limited kinetic digital art series featuring high-contrast studio shaders and on-chain trait verification.",
            collectionName = "Cyber Sentinels",
            category = "Digital Art",
            rarity = "Rare",
            mediaType = "Image",
            mediaResKey = "img_nft_cyber_oni",
            ipfsCid = "ipfs://bafybeiczsscdsbs7ffqz55asqdf3smv6klcw3gofszvwlyarci47bgf354",
            blockchain = "Ethereum",
            listingType = "AUCTION",
            priceCrypto = 480.0,
            currencySymbol = "USDT",
            highestBid = 390.0,
            royaltyPercent = 5L,
            listed = true,
            verified = true,
            featured = false,
            visibility = "PUBLIC",
            traits = listOf("Shader:Octane", "Palette:Violet", "Mint:#882/1000"),
            showcaseOnly = true
        ),
        NftItem(
            id = "pulse_frequency_099",
            creatorId = "pulse_collective",
            creatorName = "Pulse Collective",
            originCreator = "Pulse Collective",
            ownerId = "pulse_vault",
            ownerName = "Pulse Vault",
            title = "Pulse Frequency #99",
            description = "Generative harmonic vinyl artifact granting holders early access to live spatial listening rooms.",
            collectionName = "Sonic Horizon",
            category = "Music",
            rarity = "Common",
            mediaType = "Audio",
            mediaResKey = "img_nft_sonic_wave",
            ipfsCid = "ipfs://bafybeig7k7z5w7k5n7r2s7b5n7u5w7y5z5c5v5b5n5m5k5j5h5g5f5d5s",
            blockchain = "Polygon",
            listingType = "BUY_NOW",
            priceCrypto = 115.0,
            currencySymbol = "USDT",
            highestBid = 0.0,
            royaltyPercent = 6L,
            listed = true,
            verified = false,
            featured = false,
            visibility = "PUBLIC",
            traits = listOf("Edition:Open", "Audio:Spatial", "Tempo:118 BPM"),
            showcaseOnly = true
        )
    ) + NftArtVaultCatalog.featuredStarterShowcaseNfts

    val topCollections: List<CollectionStat> = listOf(
        CollectionStat(1, "Cyber Monkey Club", "USDT Verified", 120.0, 214500.0, 28.6, 4020, true, "img_nft_cyber_monkey"),
        CollectionStat(2, "Neon Frog Syndicate", "USDT Verified", 75.0, 162400.0, 22.1, 3580, true, "img_nft_neon_frog"),
        CollectionStat(3, "Obsidian Bear Clan", "USDT Verified", 240.0, 138900.0, 15.8, 2940, true, "img_nft_obsidian_bear"),
        CollectionStat(4, "Shadow Panda Guild", "USDT Verified", 155.0, 96200.0, 19.4, 2110, true, "img_nft_cyber_panda"),
        CollectionStat(5, "Apex Tiger Dynasty", "USDT Verified", 310.0, 88700.0, 12.9, 1890, true, "img_nft_royal_tiger"),
        CollectionStat(6, "Genesis Nebula", "USDT Verified", 620.0, 148500.0, 18.4, 2480, true, "img_hero_nebula")
    )

    val volume24hPoints: List<MarketPoint> = listOf(
        MarketPoint("00h", 14200f),
        MarketPoint("04h", 19800f),
        MarketPoint("08h", 17400f),
        MarketPoint("12h", 26900f),
        MarketPoint("16h", 32400f),
        MarketPoint("20h", 29600f),
        MarketPoint("Now", 41800f)
    )

    val volume7dPoints: List<MarketPoint> = listOf(
        MarketPoint("Mon", 110000f),
        MarketPoint("Tue", 142000f),
        MarketPoint("Wed", 134000f),
        MarketPoint("Thu", 189000f),
        MarketPoint("Fri", 228000f),
        MarketPoint("Sat", 212000f),
        MarketPoint("Sun", 295000f)
    )

    val rewardOptions: List<RewardOption> = listOf(
        RewardOption(
            id = "fee_pass_50",
            title = "50% Fee Discount Pass",
            subtitle = "Cuts marketplace commission in half for 7 days",
            costPoints = 500L,
            badge = "TRADING"
        ),
        RewardOption(
            id = "gas_rebate_polygon",
            title = "Zero-Fee Mint Voucher",
            subtitle = "Covers 100% minting fees on your next 3 LunaNFT drops",
            costPoints = 350L,
            badge = "MINTING"
        ),
        RewardOption(
            id = "mystery_crate_epic",
            title = "Luna Mystery Relic Box",
            subtitle = "Unlocks an exclusive collector trait badge & airdrop boost",
            costPoints = 900L,
            badge = "COLLECTIBLE"
        )
    )

    val smartContracts: List<SmartContractSpec> = listOf(
        SmartContractSpec(
            standard = "TRC-20 USDT Settlement",
            chain = "USDT (TRC20)",
            contractAddress = "TLunaNFT7xK9pQ2mV4rW8sN3bH6yJ5cD9eF2",
            ipfsGateway = "https://gateway.pinata.cloud/ipfs/",
            royaltyEip = "Automated Creator Royalties (5%–10%)"
        ),
        SmartContractSpec(
            standard = "BEP-20 USDT Escrow",
            chain = "USDT (BEP20)",
            contractAddress = "0x38B91E40C72A55F0918432C1A0B94D22110E9A74",
            ipfsGateway = "https://nftstorage.link/ipfs/",
            royaltyEip = "Instant USDT Royalty Split"
        )
    )

    fun priceHistoryFor(nft: NftItem): List<MarketPoint> {
        val base = nft.priceCrypto.toFloat().coerceAtLeast(10f)
        return listOf(
            MarketPoint("D-6", base * 0.68f),
            MarketPoint("D-5", base * 0.74f),
            MarketPoint("D-4", base * 0.71f),
            MarketPoint("D-3", base * 0.85f),
            MarketPoint("D-2", base * 0.92f),
            MarketPoint("D-1", base * 0.96f),
            MarketPoint("Now", base)
        )
    }

    fun generateWalletAddress(uid: String): String {
        val hash = sha256Hex("lunavault:$uid").take(33)
        return "T$hash"
    }

    fun generateWalletNumber(uid: String): String {
        val cleanUid = uid.trim().ifBlank { "default" }
        val hex = sha256Hex("luna_pay_id:$cleanUid").take(15)
        val numeric = hex.toLong(16) and Long.MAX_VALUE
        val nineDigit = 100_000_000L + (numeric % 900_000_000L)
        return nineDigit.toString()
    }

    fun formatWalletNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length == 9) {
            "${digits.substring(0, 3)} ${digits.substring(3, 6)} ${digits.substring(6, 9)}"
        } else {
            raw
        }
    }

    fun generateReferralCode(uid: String): String {
        val suffix = sha256Hex("ref:$uid").take(6).uppercase()
        return "LUNA$suffix"
    }

    fun generateIpfsCid(seed: String): String {
        val hash = sha256Hex("ipfs:$seed:${System.currentTimeMillis()}").take(46)
        return "ipfs://bafybeig$hash"
    }

    fun generateTxHash(seed: String): String {
        return "0x" + sha256Hex("tx:$seed:${System.nanoTime()}").take(48)
    }

    fun hashPin(pin: String): String = sha256Hex("novapin:$pin")

    fun hashPassword(password: String): String = sha256Hex("novapass:$password")

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
