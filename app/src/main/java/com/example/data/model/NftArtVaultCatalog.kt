package com.example.data.model

/**
 * Curated template saved inside the LunaNFT 180-NFT Multi-Art Vault.
 * Features 18 completely distinct NFT artwork themes (Wolf, Dragon, Cat, Phoenix, Shark, Fox,
 * Lion, Astronaut, Owl, Cobra, Eagle, Unicorn, Panther, Monkey, Frog, Bear, Panda, Tiger).
 * Every showcase NFT uses a 100% unique artwork image with zero duplicates.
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

    val animalThemes: List<String> = listOf(
        "All", "Wolf", "Dragon", "Cat", "Phoenix", "Shark", "Fox",
        "Lion", "Astronaut", "Owl", "Cobra", "Eagle", "Unicorn",
        "Panther", "Monkey", "Frog", "Bear", "Panda", "Tiger"
    )

    private data class ThemeSpec(
        val theme: String,
        val baseKey: String,
        val collection: String,
        val count: Int,
        val starterPriceUsdt: Double,
        val starterCategory: String,
        val prefixes: List<String>,
        val suffixes: List<String>,
        val loreLead: String
    )

    private val specs = listOf(
        ThemeSpec(
            theme = "Wolf",
            baseKey = "img_nft_cyber_wolf",
            collection = "Cyber Wolf Syndicate",
            count = 10,
            starterPriceUsdt = 145.0,
            starterCategory = "Trending",
            prefixes = listOf("Cyber Wolf", "Neon Lupus", "Alpha Fang", "Obsidian Wolf", "Hyper Wolf"),
            suffixes = listOf("Cyan Visor", "Titanium Jaw", "Solar Crest", "Nebula Fur", "Quantum Pulse"),
            loreLead = "Cybernetic alpha wolf collectible forged for the Cyber Wolf Syndicate"
        ),
        ThemeSpec(
            theme = "Dragon",
            baseKey = "img_nft_mecha_dragon",
            collection = "Mecha Dragon Dynasty",
            count = 10,
            starterPriceUsdt = 380.0,
            starterCategory = "New Drops",
            prefixes = listOf("Mecha Dragon", "Obsidian Wyrm", "Molten Drake", "Apex Dragon", "Gold Leviathan"),
            suffixes = listOf("Plasma Eyes", "Gold Scales", "Volcanic Core", "Titan Horns", "Emerald Fire"),
            loreLead = "Obsidian & molten gold mecha dragon artifact from the Mecha Dragon Dynasty"
        ),
        ThemeSpec(
            theme = "Cat",
            baseKey = "img_nft_samurai_cat",
            collection = "Samurai Cat Ronin",
            count = 10,
            starterPriceUsdt = 110.0,
            starterCategory = "Collectibles",
            prefixes = listOf("Samurai Cat", "Ronin Neko", "Shogun Feline", "Cyber Neko", "Neon Shogun"),
            suffixes = listOf("Crimson Armor", "Violet Visor", "Katana Crest", "Tokyo Nights", "Shadow Blade"),
            loreLead = "Lacquered ronin armored samurai cat collectible from Neon Tokyo 2077"
        ),
        ThemeSpec(
            theme = "Phoenix",
            baseKey = "img_nft_golden_phoenix",
            collection = "Golden Phoenix Realm",
            count = 10,
            starterPriceUsdt = 295.0,
            starterCategory = "Digital Art",
            prefixes = listOf("Golden Phoenix", "Solar Firebird", "Cosmic Phoenix", "Prism Wing", "Astral Phoenix"),
            suffixes = listOf("Amber Flames", "Crystal Plume", "Magenta Nova", "Stardust Trail", "Immortal Crest"),
            loreLead = "Holographic crystalline golden phoenix soaring through the cosmic vault"
        ),
        ThemeSpec(
            theme = "Shark",
            baseKey = "img_nft_diamond_shark",
            collection = "Diamond Shark Abyss",
            count = 10,
            starterPriceUsdt = 220.0,
            starterCategory = "Trending",
            prefixes = listOf("Diamond Shark", "Chrome Megalodon", "Abyssal Jaws", "Cyber Shark", "Prism Apex"),
            suffixes = listOf("Crystal Fin", "Electric Gills", "Liquid Chrome", "Deep Pulse", "Titanium Bite"),
            loreLead = "Faceted diamond & liquid chrome apex shark from the Deep Abyss Vault"
        ),
        ThemeSpec(
            theme = "Fox",
            baseKey = "img_nft_neon_fox",
            collection = "Kitsune Neon Clan",
            count = 10,
            starterPriceUsdt = 165.0,
            starterCategory = "Digital Art",
            prefixes = listOf("Neon Kitsune", "Nine-Tail Fox", "Cyber Kitsune", "Astral Fox", "Holo Vixen"),
            suffixes = listOf("Magenta Tails", "Ceramic Mask", "Turquoise Glow", "Spirit Circuit", "Starlight Aura"),
            loreLead = "Mystical nine-tailed cyber kitsune infused with neon magenta energy"
        ),
        ThemeSpec(
            theme = "Lion",
            baseKey = "img_nft_crystal_lion",
            collection = "Crystal Lion Empire",
            count = 10,
            starterPriceUsdt = 460.0,
            starterCategory = "New Drops",
            prefixes = listOf("Crystal Lion", "Sovereign Mane", "Emperor Leo", "Obsidian King", "Solar Lion"),
            suffixes = listOf("Amber Crown", "Faceted Mane", "Royal Sigil", "Gold Circuit", "Monarch Gaze"),
            loreLead = "Regal cyber lion crowned in obsidian metal and radiant amber crystal"
        ),
        ThemeSpec(
            theme = "Astronaut",
            baseKey = "img_nft_astro_astronaut",
            collection = "Nebula Voyagers",
            count = 10,
            starterPriceUsdt = 260.0,
            starterCategory = "New Drops",
            prefixes = listOf("Astro Voyager", "Nebula Explorer", "Cosmic Diver", "Orbit Commander", "Galaxy Pilot"),
            suffixes = listOf("Galaxy Visor", "Liquid Gold Suit", "Deep Starlight", "Zero-G Core", "Prism Helmet"),
            loreLead = "Deep-space obsidian and gold voyager reflecting an infinite spiral galaxy"
        ),
        ThemeSpec(
            theme = "Owl",
            baseKey = "img_nft_cosmic_owl",
            collection = "Cosmic Owl Order",
            count = 10,
            starterPriceUsdt = 135.0,
            starterCategory = "Collectibles",
            prefixes = listOf("Cosmic Owl", "Emerald Sentinel", "Titanium Owl", "Night Oracle", "Mecha Talon"),
            suffixes = listOf("Emerald Eyes", "Circuit Wings", "Starlight Perch", "Rune Bar", "Midnight Vision"),
            loreLead = "Brushed titanium mechanical owl with glowing emerald circuit plumage"
        ),
        ThemeSpec(
            theme = "Cobra",
            baseKey = "img_nft_emerald_cobra",
            collection = "Emerald Cobra Cartel",
            count = 10,
            starterPriceUsdt = 195.0,
            starterCategory = "Trending",
            prefixes = listOf("Emerald Cobra", "King Viper", "Cyber Serpent", "Obsidian Fang", "Venom Monarch"),
            suffixes = listOf("Crystal Hood", "Gold Circuits", "Jade Scales", "Neon Strike", "Obsidian Coil"),
            loreLead = "Cybernetic king cobra armored in obsidian plating and glowing emerald crystals"
        ),
        ThemeSpec(
            theme = "Eagle",
            baseKey = "img_nft_quantum_eagle",
            collection = "Quantum Eagle Squadron",
            count = 10,
            starterPriceUsdt = 240.0,
            starterCategory = "Collectibles",
            prefixes = listOf("Quantum Eagle", "Cobalt Raptor", "Platinum Hawk", "Aurora Falcon", "Sky Sovereign"),
            suffixes = listOf("Sapphire Eye", "Cobalt Armor", "Gold Feathers", "Aurora Sky", "Mach Wings"),
            loreLead = "Cobalt and platinum cyber eagle patrolling the northern aurora skies"
        ),
        ThemeSpec(
            theme = "Unicorn",
            baseKey = "img_nft_holo_unicorn",
            collection = "Holo Unicorn Sanctum",
            count = 10,
            starterPriceUsdt = 310.0,
            starterCategory = "Digital Art",
            prefixes = listOf("Holo Unicorn", "Prismatic Steed", "Pearl Pegasus", "Cyber Alicorn", "Violet Myth"),
            suffixes = listOf("Crystal Horn", "Pearl Chrome", "Violet Mane", "Cosmic Halo", "Prism Armor"),
            loreLead = "Prismatic cyber unicorn forged from liquid pearl-chrome and violet light"
        ),
        ThemeSpec(
            theme = "Panther",
            baseKey = "img_nft_crimson_panther",
            collection = "Stealth Panther Guild",
            count = 10,
            starterPriceUsdt = 275.0,
            starterCategory = "Trending",
            prefixes = listOf("Crimson Panther", "Stealth Shadow", "Carbon Jaguar", "Ruby Prowler", "Obsidian Claw"),
            suffixes = listOf("Ruby Eyes", "Carbon Weave", "Rose-Gold Runes", "Silent Fang", "Midnight Core"),
            loreLead = "Carbon-fiber stealth black panther etched with glowing ruby & rose-gold lines"
        ),
        ThemeSpec(
            theme = "Monkey",
            baseKey = "img_nft_cyber_monkey",
            collection = "Cyber Monkey Club",
            count = 10,
            starterPriceUsdt = 85.0,
            starterCategory = "Collectibles",
            prefixes = listOf("Cyber Monkey", "Golden Ape", "Neon Chimp", "Obsidian Ape", "Quantum Ape"),
            suffixes = listOf("Gold Visor", "Plasma Crown", "Holo Hoodie", "Diamond Teeth", "Chrome Armor"),
            loreLead = "Limited edition Monkey & Ape digital collectible from the Cyber Monkey Club vault"
        ),
        ThemeSpec(
            theme = "Frog",
            baseKey = "img_nft_neon_frog",
            collection = "Neon Frog Syndicate",
            count = 10,
            starterPriceUsdt = 65.0,
            starterCategory = "Collectibles",
            prefixes = listOf("Neon Frog", "Cyber Pepe", "Emerald Toad", "Acid Hopper", "King Pepe"),
            suffixes = listOf("Synth Beats", "Mint Glow", "Laser Shades", "Street Hoodie", "Gold Crown"),
            loreLead = "High-voltage Frog & Pepe collectible forged for the Neon Frog Syndicate drop"
        ),
        ThemeSpec(
            theme = "Bear",
            baseKey = "img_nft_obsidian_bear",
            collection = "Obsidian Bear Clan",
            count = 10,
            starterPriceUsdt = 175.0,
            starterCategory = "Collectibles",
            prefixes = listOf("Obsidian Bear", "King Grizzly", "Cyber Kodiak", "Polar Titan", "Mecha Bear"),
            suffixes = listOf("Gold Crown", "Titan Plate", "Violet Scar", "Amber Eyes", "Cyber Claws"),
            loreLead = "Armored Grizzly & Cyber Bear relic from the royal Obsidian Bear Clan collection"
        ),
        ThemeSpec(
            theme = "Panda",
            baseKey = "img_nft_cyber_panda",
            collection = "Shadow Panda Guild",
            count = 10,
            starterPriceUsdt = 125.0,
            starterCategory = "Digital Art",
            prefixes = listOf("Cyber Panda", "Ronin Panda", "Neon Panda", "Shogun Panda", "Jade Panda"),
            suffixes = listOf("Mint Visor", "Dual Katana", "Bamboo Blade", "Tech Armor", "Cyan Aura"),
            loreLead = "Cyberpunk Samurai Panda collectible from the exclusive Shadow Panda Guild"
        ),
        ThemeSpec(
            theme = "Tiger",
            baseKey = "img_nft_royal_tiger",
            collection = "Apex Tiger Dynasty",
            count = 10,
            starterPriceUsdt = 335.0,
            starterCategory = "New Drops",
            prefixes = listOf("Royal Tiger", "Cyber Bengal", "Solar Tiger", "Obsidian Tiger", "Nova Tiger"),
            suffixes = listOf("Fire Eyes", "Gold Exo", "Plasma Stripes", "Ion Claws", "Voltaic Roar"),
            loreLead = "Apex Cyber Tiger digital artifact engineered for the Royal Tiger Dynasty"
        )
    )

    private val priceTiers = listOf(
        28.0, 45.0, 65.0, 85.0, 110.0, 145.0, 175.0, 220.0,
        260.0, 310.0, 380.0, 460.0, 580.0, 740.0, 960.0
    )

    private val categories = listOf("Collectibles", "Trending", "Digital Art", "New Drops")
    private val chains = listOf("BNB Chain", "Polygon", "Ethereum", "Solana")

    /**
     * Full 180-piece NFT Art Vault saved permanently inside LunaNFT & Admin App.
     * 18 distinct artwork themes x 10 curated editions each = 180 unique NFT templates.
     */
    val allVaultArtTemplates: List<VaultNftArtTemplate> by lazy {
        val list = ArrayList<VaultNftArtTemplate>(180)
        var globalEdition = 1
        for (spec in specs) {
            for (i in 0 until spec.count) {
                val prefix = spec.prefixes[i % spec.prefixes.size]
                val suffix = spec.suffixes[(i * 3 + globalEdition) % spec.suffixes.size]
                val editionTag = "#%03d".format(globalEdition)
                val price = if (i == 0) spec.starterPriceUsdt else priceTiers[(i * 5 + globalEdition) % priceTiers.size]
                val rarity = when {
                    price >= 420.0 -> "Legendary"
                    price >= 190.0 -> "Epic"
                    price >= 95.0 -> "Rare"
                    else -> "Common"
                }
                val category = if (i == 0) spec.starterCategory else categories[(i + globalEdition) % categories.size]
                val chain = chains[(i + globalEdition) % chains.size]
                val royalty = 5 + ((i + globalEdition) % 6)
                // First edition of each theme uses pure un-tinted master artwork key
                val variantKey = if (i == 0) spec.baseKey else "${spec.baseKey}#v$globalEdition"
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
                        "Edition:$editionTag/180",
                        "Rarity:$rarity"
                    )
                )
                globalEdition++
            }
        }
        list
    }

    /**
     * Featured starter showcase pack: 18 completely DIFFERENT NFT artworks (1 per unique theme:
     * Wolf, Dragon, Cat, Phoenix, Shark, Fox, Lion, Astronaut, Owl, Cobra, Eagle, Unicorn,
     * Panther, Monkey, Frog, Bear, Panda, Tiger) — ZERO repeated artwork in the marketplace!
     */
    val featuredStarterShowcaseNfts: List<NftItem> by lazy {
        val picked = specs.mapNotNull { spec ->
            allVaultArtTemplates.firstOrNull { it.animalTheme == spec.theme }
        }
        picked.mapIndexed { idx, t ->
            NftItem(
                id = "showcase_${t.templateId}",
                creatorId = "lunalabs_vault",
                creatorName = "AetherNFT Art Studio",
                originCreator = "AetherNFT Art Studio",
                ownerId = "lunalabs_vault",
                ownerName = "AetherVault Treasury",
                title = t.title,
                description = t.description,
                collectionName = t.collectionName,
                category = t.category,
                rarity = t.rarity,
                mediaType = "Image",
                mediaResKey = t.mediaResKey,
                ipfsCid = "ipfs://bafybeigvault${t.templateId}",
                blockchain = t.blockchain,
                listingType = if (idx % 5 == 0) "AUCTION" else "BUY_NOW",
                priceCrypto = t.priceUsdt,
                currencySymbol = "USDT",
                highestBid = if (idx % 5 == 0) t.priceUsdt * 0.92 else 0.0,
                royaltyPercent = t.royaltyPercent.toLong(),
                listed = true,
                verified = true,
                featured = idx < 8,
                visibility = "PUBLIC",
                traits = t.traits,
                showcaseOnly = true
            )
        }
    }
}
