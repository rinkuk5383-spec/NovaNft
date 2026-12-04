package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.NovaCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.NftArtworkImage
import com.example.ui.components.SmartContractDialog
import com.example.ui.theme.AcidMint
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateMintScreen(
    profile: UserProfile?,
    isBusy: Boolean,
    onMintClick: (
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
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var collectionName by remember { mutableStateOf("Nova Originals") }
    var category by remember { mutableStateOf("Digital Art") }
    var rarity by remember { mutableStateOf("Rare") }
    var mediaType by remember { mutableStateOf("Image") }
    var presetArtworkKey by remember { mutableStateOf("img_nft_cyber_oni") }
    var pickedMediaUri by remember { mutableStateOf<String?>(null) }
    var blockchain by remember { mutableStateOf("Polygon") }
    var listingType by remember { mutableStateOf("BUY_NOW") }
    var priceText by remember { mutableStateOf("0.45") }
    var royaltySlider by remember { mutableFloatStateOf(7f) }
    var ipfsProvider by remember { mutableStateOf("Pinata IPFS") }

    var traitKey by remember { mutableStateOf("") }
    var traitValue by remember { mutableStateOf("") }
    val traits = remember { mutableStateListOf("Edition:1/1", "Storage:IPFS") }
    var showContractDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedMediaUri = uri.toString()
        }
    }

    val previewCid = remember(title, blockchain, ipfsProvider) {
        NovaCatalog.generateIpfsCid("${title.ifBlank { "nova" }}:$blockchain:$ipfsProvider")
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("No-Code NFT Studio", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Mint to IPFS & multi-chain ERC-721 / Metaplex", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                TextButton(onClick = { showContractDialog = true }) {
                    Icon(Icons.Rounded.Code, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Contracts", color = NeonCyan)
                }
            }
        }

        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            }
                            .testTag("mint_media_picker")
                    ) {
                        NftArtworkImage(
                            mediaResKey = presetArtworkKey,
                            localMediaUri = pickedMediaUri,
                            mediaType = mediaType,
                            contentDescription = "NFT artwork preview",
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = ObsidianVoid.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick Device Media", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Or select studio artwork template:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "img_nft_cyber_oni" to "Cyber",
                            "img_nft_sonic_wave" to "Sonic",
                            "img_nft_aurora_relic" to "Relic",
                            "img_hero_nebula" to "Nebula"
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = pickedMediaUri == null && presetArtworkKey == key,
                                onClick = {
                                    pickedMediaUri = null
                                    presetArtworkKey = key
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Image", "Audio", "Video").forEach { type ->
                            FilterChip(
                                selected = mediaType == type,
                                onClick = { mediaType = type },
                                label = { Text(type) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("NFT Title *") },
                    placeholder = { Text("e.g. Quantum Prism #08") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mint_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    placeholder = { Text("Lore, utility, and creator unlockables...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = collectionName,
                        onValueChange = { collectionName = it },
                        label = { Text("Collection") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Price (${NovaCatalog.currencyForChain(blockchain)})") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
            }
        }

        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Blockchain & Listing", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NovaCatalog.mintBlockchains.forEach { chain ->
                            FilterChip(
                                selected = blockchain == chain,
                                onClick = { blockchain = chain },
                                label = { Text(chain) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BUY_NOW" to "Fixed Price", "AUCTION" to "Timed Auction").forEach { (key, label) ->
                            FilterChip(
                                selected = listingType == key,
                                onClick = { listingType = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Category & Rarity", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Digital Art", "Music", "Collectibles", "New Drops").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Common", "Rare", "Epic", "Legendary").forEach { rar ->
                            FilterChip(selected = rarity == rar, onClick = { rarity = rar }, label = { Text(rar) })
                        }
                    }
                    Text(
                        "Creator Royalty (EIP-2981): ${royaltySlider.roundToLong()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonCyan
                    )
                    Slider(
                        value = royaltySlider,
                        onValueChange = { royaltySlider = it },
                        valueRange = 5f..10f,
                        steps = 4,
                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                    )
                }
            }
        }

        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Properties / Traits", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        traits.forEach { trait ->
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { traits.remove(trait) }
                            ) {
                                Text(
                                    text = "$trait ×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = traitKey,
                            onValueChange = { traitKey = it },
                            label = { Text("Trait") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = traitValue,
                            onValueChange = { traitValue = it },
                            label = { Text("Value") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (traitKey.isNotBlank() && traitValue.isNotBlank() && traits.size < 12) {
                                    traits.add("${traitKey.trim()}:${traitValue.trim()}")
                                    traitKey = ""
                                    traitValue = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add trait", tint = NeonCyan)
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonViolet.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = AcidMint, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Decentralized IPFS Metadata", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Pinata IPFS", "NFT.Storage").forEach { provider ->
                            FilterChip(
                                selected = ipfsProvider == provider,
                                onClick = { ipfsProvider = provider },
                                label = { Text(provider) }
                            )
                        }
                    }
                    Text(
                        text = previewCid,
                        style = MaterialTheme.typography.labelSmall,
                        color = AcidMint
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.25
                    onMintClick(
                        title.ifBlank { "Nova Genesis Artifact" },
                        description.ifBlank { "Minted via NovaNFT No-Code Studio with decentralized IPFS metadata." },
                        collectionName,
                        category,
                        rarity,
                        mediaType,
                        presetArtworkKey,
                        pickedMediaUri,
                        blockchain,
                        listingType,
                        price,
                        royaltySlider.roundToLong().coerceIn(5L, 10L),
                        traits.toList()
                    )
                },
                enabled = !isBusy && profile != null,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("mint_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ObsidianVoid, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mint & Publish NFT (+100 NOVA)", style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showContractDialog) {
        SmartContractDialog(onDismiss = { showContractDialog = false })
    }
}
