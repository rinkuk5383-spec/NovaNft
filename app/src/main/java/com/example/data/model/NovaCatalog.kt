package com.example.data.model

import com.example.R
import java.security.MessageDigest

object NovaCatalog {

    val categories = listOf("All", "Trending", "Digital Art", "Music", "Collectibles", "New Drops")
    val blockchains = listOf("All", "Polygon", "BNB Chain", "Ethereum", "Solana")
    val mintBlockchains = listOf("Polygon", "BNB Chain", "Ethereum", "Solana")
    val rarities = listOf("All", "Common", "Rare", "Epic", "Legendary")

    fun currencyForChain(chain: String): String = when (chain) {
        "Polygon" -> "MATIC"
        "BNB Chain" -> "BNB"
        "Solana" -> "SOL"
        else -> "ETH"
    }

    fun usdPricePerToken(symbol: String): Double = when (symbol) {
        "ETH" -> 3420.0
        "MATIC" -> 0.78
        "BNB" -> 615.0
        "SOL" -> 188.0
        "USDC" -> 1.0
        else -> 1.0
    }

    fun drawableForKey(key: String): Int = when (key) {
        "img_hero_nebula" -> R.drawable.img_hero_nebula
        "img_nft_cyber_oni" -> R.drawable.img_nft_cyber_oni
        "img_nft_sonic_wave" -> R.drawable.img_nft_sonic_wave
        "img_nft_aurora_relic" -> R.drawable.img_nft_aurora_relic
        else -> R.drawable.img_nft_cyber_oni
    }

    val showcaseNfts: List<NftItem> = listOf(
        NftItem(
            id = "genesis_nebula_001",
            creatorId = "novalabs_studio",
            creatorName = "NovaLabs Studio",
            originCreator = "NovaLabs Studio",
            ownerId = "novalabs_vault",
            ownerName = "NovaVault Treasury",
            title = "Genesis Nebula #001",
            description = "Flagship crystalline prism artifact minted at NovaNFT Genesis with 7% creator royalty and multi-chain bridge metadata.",
            collectionName = "Genesis Nebula",
            category = "New Drops",
            rarity = "Legendary",
            mediaType = "Image",
            mediaResKey = "img_hero_nebula",
            ipfsCid = "ipfs://bafybeigdyrzt5sfp7udm7hu76uh7y26nf3efuylqabf3oclgtqy55fbzdi",
            blockchain = "Ethereum",
            listingType = "BUY_NOW",
            priceCrypto = 1.45,
            currencySymbol = "ETH",
            highestBid = 0.0,
            royaltyPercent = 7L,
            listed = true,
            verified = true,
            featured = true,
            visibility = "PUBLIC",
            traits = listOf("Edition:1/1", "Spectrum:Prism", "Tier:Genesis", "Utility:VIP Pass"),
            showcaseOnly = true
        ),
        NftItem(
            id = "cyber_guardian_404",
            creatorId = "kairo_3d",
            creatorName = "Kairo.eth",
            originCreator = "Kairo.eth",
            ownerId = "kairo_vault",
            ownerName = "Kairo Vault",
            title = "Cyber Guardian #404",
            description = "Obsidian armored cyber-sentinel with volumetric neon visor and verified ERC-721 provenance.",
            collectionName = "Cyber Sentinels",
            category = "Trending",
            rarity = "Epic",
            mediaType = "Image",
            mediaResKey = "img_nft_cyber_oni",
            ipfsCid = "ipfs://bafybeihdwdcefgh4dqkjv67uzcmw7ojee6xedzdetojuzjevtenxquvyku",
            blockchain = "Polygon",
            listingType = "AUCTION",
            priceCrypto = 420.0,
            currencySymbol = "MATIC",
            highestBid = 385.0,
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
            description = "Master stem & lossless spatial audio collectible wrapped in a holographic frequency torus.",
            collectionName = "Sonic Horizon",
            category = "Music",
            rarity = "Rare",
            mediaType = "Audio",
            mediaResKey = "img_nft_sonic_wave",
            ipfsCid = "ipfs://bafybeibxm2nsadl3fn6476f6n75o7y577z4s645x4c2y66v3d3c6m3y4q4",
            blockchain = "Solana",
            listingType = "BUY_NOW",
            priceCrypto = 4.2,
            currencySymbol = "SOL",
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
            description = "Fractured obsidian relic pulsing with emerald zero-fee staking energy on BNB Smart Chain.",
            collectionName = "Aurora Relics",
            category = "Collectibles",
            rarity = "Legendary",
            mediaType = "Video",
            mediaResKey = "img_nft_aurora_relic",
            ipfsCid = "ipfs://bafybeiemxf5abjwjbikoz4mc3a3dla6ual3jsgpdr4cjr3oz3evfyavhwq",
            blockchain = "BNB Chain",
            listingType = "BUY_NOW",
            priceCrypto = 1.85,
            currencySymbol = "BNB",
            highestBid = 0.0,
            royaltyPercent = 6L,
            listed = true,
            verified = true,
            featured = true,
            visibility = "PUBLIC",
            traits = listOf("Core:Emerald", "Mass:4.2T", "Boost:+15% NOVA", "Origin:Relic"),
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
            priceCrypto = 0.95,
            currencySymbol = "ETH",
            highestBid = 0.72,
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
            priceCrypto = 140.0,
            currencySymbol = "MATIC",
            highestBid = 0.0,
            royaltyPercent = 6L,
            listed = true,
            verified = false,
            featured = false,
            visibility = "PUBLIC",
            traits = listOf("Edition:Open", "Audio:Spatial", "Tempo:118 BPM"),
            showcaseOnly = true
        )
    )

    val topCollections: List<CollectionStat> = listOf(
        CollectionStat(1, "Genesis Nebula", "Ethereum", 1.42, 412.8, 18.4, 2480, true, "img_hero_nebula"),
        CollectionStat(2, "Cyber Sentinels", "Polygon", 0.68, 289.5, 11.2, 5120, true, "img_nft_cyber_oni"),
        CollectionStat(3, "Aurora Relics", "BNB Chain", 0.94, 194.2, -3.4, 1840, true, "img_nft_aurora_relic"),
        CollectionStat(4, "Sonic Horizon", "Solana", 0.51, 148.6, 24.9, 3290, true, "img_nft_sonic_wave")
    )

    val volume24hPoints: List<MarketPoint> = listOf(
        MarketPoint("00h", 42f),
        MarketPoint("04h", 58f),
        MarketPoint("08h", 51f),
        MarketPoint("12h", 79f),
        MarketPoint("16h", 94f),
        MarketPoint("20h", 86f),
        MarketPoint("Now", 118f)
    )

    val volume7dPoints: List<MarketPoint> = listOf(
        MarketPoint("Mon", 310f),
        MarketPoint("Tue", 420f),
        MarketPoint("Wed", 390f),
        MarketPoint("Thu", 560f),
        MarketPoint("Fri", 680f),
        MarketPoint("Sat", 620f),
        MarketPoint("Sun", 845f)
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
            title = "Zero-Gas Mint Voucher",
            subtitle = "Covers 100% gas fees on your next 3 Polygon mints",
            costPoints = 350L,
            badge = "MINTING"
        ),
        RewardOption(
            id = "mystery_crate_epic",
            title = "Neon Mystery Relic Box",
            subtitle = "Unlocks an exclusive collector trait badge & airdrop boost",
            costPoints = 900L,
            badge = "COLLECTIBLE"
        )
    )

    val smartContracts: List<SmartContractSpec> = listOf(
        SmartContractSpec(
            standard = "ERC-721A + ERC-2981",
            chain = "Polygon PoS",
            contractAddress = "0x94F2c8B10e4D93a7481C501B82A4E023F91C1180",
            ipfsGateway = "https://gateway.pinata.cloud/ipfs/",
            royaltyEip = "EIP-2981 On-Chain Royalties (5%–10%)"
        ),
        SmartContractSpec(
            standard = "BEP-721 + MarketplaceV2",
            chain = "BNB Smart Chain",
            contractAddress = "0x38B91E40C72A55F0918432C1A0B94D22110E9A74",
            ipfsGateway = "https://nftstorage.link/ipfs/",
            royaltyEip = "Atomic Royalty Split Escrow"
        ),
        SmartContractSpec(
            standard = "ERC-1155 Multi-Token",
            chain = "Ethereum Mainnet",
            contractAddress = "0x71C7656EC7ab88b098defB751B7401B5f6d8976F1",
            ipfsGateway = "https://gateway.pinata.cloud/ipfs/",
            royaltyEip = "EIP-2981 Verified"
        ),
        SmartContractSpec(
            standard = "Metaplex Token Metadata",
            chain = "Solana",
            contractAddress = "NovaM1ntProgram9xK4qP2zV7wR8sN3mB5tY6uL1cH",
            ipfsGateway = "https://nftstorage.link/ipfs/",
            royaltyEip = "Metaplex Creator Basis Points"
        )
    )

    fun priceHistoryFor(nft: NftItem): List<MarketPoint> {
        val base = nft.priceCrypto.toFloat().coerceAtLeast(0.2f)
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
        val hash = sha256Hex("novavault:$uid").take(40)
        return "0x$hash"
    }

    fun generateReferralCode(uid: String): String {
        val suffix = sha256Hex("ref:$uid").take(6).uppercase()
        return "NOVA$suffix"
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
