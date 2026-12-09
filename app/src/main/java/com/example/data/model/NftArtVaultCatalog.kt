package com.example.data.model

/**
 * Curated template saved inside the LunaNFT 150-NFT Art Vault.
 * Admins can browse, search, filter by animal theme (Monkey, Frog, Bear, Panda, Tiger),
 * publish single or batch NFTs to the live Customer App, or swap/replace old live NFTs anytime.
 */
data class VaultNftArtTemplate(
    val templateId: String,
    val editionNumber: Int,
    val animalTheme: String,
    val title: String,
    val collectionName: String,
    val category: String,
    val rarity: String,
    val blockchain: String,
    val priceUsdt: Double,
    val royaltyPercent: Int,
    val mediaResKey: String,
    val description: String,
    val traits: List<String>
)

object NftArtVaultCatalog {

    val animalThemes: List<String> = listOf("All", "Monkey", "Frog", "Bear", "Panda", "Tiger")

    private data class ThemeSpec(
        val theme: String,
        val baseKey: String,
        val collection: String,
        val count: Int,
        val prefixes: List<String>,
        val suffixes: List<String>,
        val loreLead: String
    )

    private val specs = listOf(
        ThemeSpec(
            theme = "Monkey",
            baseKey = "img_nft_cyber_monkey",
            collection = "Cyber Monkey Club",
            count = 40,
            prefixes = listOf(
                "Cyber Monkey", "Golden Ape", "Neon Chimp", "Obsidian Ape",
                "Samurai Monkey", "Royal Gorilla", "Laser Ape", "Astro Monkey",
                "Phantom Chimp", "Quantum Ape"
            ),
            suffixes = listOf(
                "Gold Visor", "Plasma Crown", "Holo Hoodie", "Diamond Teeth",
                "Laser Eyes", "Chrome Armor", "Emerald Chain", "Midnight Drip",
                "Solar Aura", "Void Shades", "Cyber Katana", "Nebula Jacket",
                "Titan Ring", "Prism Fur", "Electro Mask", "Vortex Core"
            ),
            loreLead = "Limited edition Monkey & Ape digital collectible from the Cyber Monkey Club vault"
        ),
        ThemeSpec(
            theme = "Frog",
            baseKey = "img_nft_neon_frog",
            collection = "Neon Frog Syndicate",
            count = 35,
            prefixes = listOf(
                "Neon Frog", "Cyber Pepe", "Emerald Toad", "Acid Hopper",
                "Samurai Frog", "Matrix Frog", "King Pepe", "Astro Frog",
                "Zen Hopper", "Holo Frog"
            ),
            suffixes = listOf(
                "Synth Beats", "Mint Glow", "Laser Shades", "Street Hoodie",
                "Gold Crown", "Toxic Aura", "Cyber Lily", "Quantum Rings",
                "Plasma Headphones", "Obsidian Cape", "Prism Eyes", "Viper Suit",
                "Diamond Pads", "Moonlight Halo"
            ),
            loreLead = "High-voltage Frog & Pepe collectible forged for the Neon Frog Syndicate drop"
        ),
        ThemeSpec(
            theme = "Bear",
            baseKey = "img_nft_obsidian_bear",
            collection = "Obsidian Bear Clan",
            count = 35,
            prefixes = listOf(
                "Obsidian Bear", "King Grizzly", "Cyber Kodiak", "Polar Titan",
                "Mecha Bear", "Royal Grizzly", "Shadow Bear", "Viking Bear",
                "Frost Kodiak", "Emperor Bear"
            ),
            suffixes = listOf(
                "Gold Crown", "Titan Plate", "Violet Scar", "Amber Eyes",
                "Cyber Claws", "Obsidian Fur", "Plasma Shield", "Apex Crest",
                "Imperial Armor", "Storm Aura", "Void Gauntlet", "Solar Mane",
                "Diamond Fang", "Iron Halo"
            ),
            loreLead = "Armored Grizzly & Cyber Bear relic from the royal Obsidian Bear Clan collection"
        ),
        ThemeSpec(
            theme = "Panda",
            baseKey = "img_nft_cyber_panda",
            collection = "Shadow Panda Guild",
            count = 20,
            prefixes = listOf(
                "Cyber Panda", "Ronin Panda", "Neon Panda", "Shogun Panda",
                "Astro Panda", "Jade Panda", "Stealth Panda", "Zen Panda"
            ),
            suffixes = listOf(
                "Mint Visor", "Dual Katana", "Bamboo Blade", "Tech Armor",
                "Cyan Aura", "Dragon Crest", "Holo Beads", "Phantom Mask",
                "Prism Cloak", "Nightfall Core"
            ),
            loreLead = "Cyberpunk Samurai Panda collectible from the exclusive Shadow Panda Guild"
        ),
        ThemeSpec(
            theme = "Tiger",
            baseKey = "img_nft_royal_tiger",
            collection = "Apex Tiger Dynasty",
            count = 20,
            prefixes = listOf(
                "Royal Tiger", "Cyber Bengal", "Solar Tiger", "Obsidian Tiger",
                "Mecha Saber", "Nova Tiger", "Golden Tiger", "Apex Predator"
            ),
            suffixes = listOf(
                "Fire Eyes", "Gold Exo", "Plasma Stripes", "Ion Claws",
                "Voltaic Roar", "Crimson Aura", "Diamond Fang", "Titan Collar",
                "Nebula Core", "Thunder Crest"
            ),
            loreLead = "Apex Cyber Tiger digital artifact engineered for the Royal Tiger Dynasty"
        )
    )

    private val priceTiers = listOf(
        18.0, 25.0, 32.0, 45.0, 58.0, 75.0, 95.0, 120.0,
        155.0, 190.0, 240.0, 310.0, 420.0, 560.0, 780.0, 1150.0
    )

    private val categories = listOf("Collectibles", "Trending", "Digital Art", "New Drops")
    private val chains = listOf("BNB Chain", "Polygon", "Ethereum", "Solana")

    /**
     * Full 150-piece NFT Art Vault saved permanently inside LunaNFT & Admin App.
     * 40 Monkeys + 35 Frogs + 35 Bears + 20 Pandas + 20 Tigers = 150 unique NFT Arts.
     */
    val allVaultArtTemplates: List<VaultNftArtTemplate> by lazy {
        val list = ArrayList<VaultNftArtTemplate>(150)
        var globalEdition = 1
        for (spec in specs) {
            for (i in 0 until spec.count) {
                val prefix = spec.prefixes[i % spec.prefixes.size]
                val suffix = spec.suffixes[(i * 3 + globalEdition) % spec.suffixes.size]
                val editionTag = "#%03d".format(globalEdition)
                val price = priceTiers[(i * 5 + globalEdition) % priceTiers.size]
                val rarity = when {
                    price >= 560.0 -> "Legendary"
                    price >= 190.0 -> "Epic"
                    price >= 58.0 -> "Rare"
                    else -> "Common"
                }
                val category = categories[(i + globalEdition) % categories.size]
                val chain = chains[(i + globalEdition) % chains.size]
                val royalty = 5 + ((i + globalEdition) % 6)
                val variantKey = "${spec.baseKey}#v$globalEdition"
                val id = "vault_${spec.theme.lowercase()}_%03d".format(globalEdition)
                list += VaultNftArtTemplate(
                    templateId = id,
                    editionNumber = globalEdition,
                    animalTheme = spec.theme,
                    title = "$prefix $editionTag • $suffix",
                    collectionName = spec.collection,
                    category = category,
                    rarity = rarity,
                    blockchain = chain,
                    priceUsdt = price,
                    royaltyPercent = royalty,
                    mediaResKey = variantKey,
                    description = "${spec.loreLead}. Edition $editionTag featuring $suffix trait on $chain with $royalty% creator royalty.",
                    traits = listOf(
                        "Theme:${spec.theme}",
                        "Trait:$suffix",
                        "Edition:$editionTag/150",
                        "Rarity:$rarity"
                    )
                )
                globalEdition++
            }
        }
        list
    }

    /**
     * Featured starter showcase pack (15 distinct Animal NFTs: 3 Monkeys, 3 Frogs, 3 Bears, 3 Pandas, 3 Tigers)
     * displayed immediately inside the Customer App alongside Admin-published live drops.
     */
    val featuredStarterShowcaseNfts: List<NftItem> by lazy {
        val picked = listOf("Monkey", "Frog", "Bear", "Panda", "Tiger").flatMap { theme ->
            allVaultArtTemplates.filter { it.animalTheme == theme }.take(3)
        }
        picked.mapIndexed { idx, t ->
            NftItem(
                id = "showcase_${t.templateId}",
                creatorId = "lunalabs_vault",
                creatorName = "LunaNFT Art Studio",
                originCreator = "LunaNFT Art Studio",
                ownerId = "lunalabs_vault",
                ownerName = "LunaVault Treasury",
                title = t.title,
                description = t.description,
                collectionName = t.collectionName,
                category = t.category,
                rarity = t.rarity,
                mediaType = "Image",
                mediaResKey = t.mediaResKey,
                ipfsCid = "ipfs://bafybeigvault${t.templateId}",
                blockchain = t.blockchain,
                listingType = if (idx % 4 == 0) "AUCTION" else "BUY_NOW",
                priceCrypto = t.priceUsdt,
                currencySymbol = "USDT",
                highestBid = if (idx % 4 == 0) t.priceUsdt * 0.92 else 0.0,
                royaltyPercent = t.royaltyPercent.toLong(),
                listed = true,
                verified = true,
                featured = idx < 6,
                visibility = "PUBLIC",
                traits = t.traits,
                showcaseOnly = true
            )
        }
    }
}
