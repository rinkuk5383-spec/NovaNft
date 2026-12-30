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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.NovaCatalog
import com.example.ui.components.NftArtworkImage
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminCreateNftSheet(
    onDismiss: () -> Unit,
    onCreateNft: (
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
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var collectionName by remember { mutableStateOf("AetherNFT Official Drop") }
    var description by remember { mutableStateOf("") }
    var priceUsdtText by remember { mutableStateOf("120") }
    var royaltyText by remember { mutableStateOf("5") }
    var category by remember { mutableStateOf("New Drops") }
    var rarity by remember { mutableStateOf("Legendary") }
    var blockchain by remember { mutableStateOf("USDT") }
    var listingType by remember { mutableStateOf("BUY_NOW") }
    var selectedArtworkKey by remember { mutableStateOf(NovaCatalog.allBaseArtKeys.first()) }
    var pickedPhotoUri by remember { mutableStateOf<String?>(null) }
    var verified by remember { mutableStateOf(true) }
    var featured by remember { mutableStateOf(true) }
    var listed by remember { mutableStateOf(true) }
    var isPublic by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val artworkKeys = remember {
        NovaCatalog.allBaseArtKeys
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri.toString()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("admin_create_nft_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = NeonCyan
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AcidMint, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add New Marketplace NFT",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Publishes immediately to AetherNFT Customer App in USDT",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            }

            // Artwork Preview + Gallery Picker
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, AcidMint.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                ) {
                    NftArtworkImage(
                        mediaResKey = selectedArtworkKey,
                        localMediaUri = pickedPhotoUri,
                        mediaType = "Image",
                        contentDescription = "New NFT Artwork Preview",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pick_nft_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pickedPhotoUri != null) "Change Photo" else "Pick Artwork Photo",
                            color = NeonCyan
                        )
                    }
                    if (pickedPhotoUri != null) {
                        Text(
                            text = "Custom photo selected (tap preset below to reset)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AcidMint
                        )
                    } else {
                        Text(
                            text = "Or tap a curated AetherNFT artwork below:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(artworkKeys) { resKey ->
                    val isSelected = pickedPhotoUri == null && selectedArtworkKey == resKey
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) AcidMint else ObsidianBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                pickedPhotoUri = null
                                selectedArtworkKey = resKey
                            }
                    ) {
                        NftArtworkImage(
                            mediaResKey = resKey,
                            localMediaUri = null,
                            mediaType = "Image",
                            contentDescription = resKey,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isSelected) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Selected artwork",
                                tint = AcidMint,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMsg = null
                },
                label = { Text("NFT Title *") },
                placeholder = { Text("e.g. Luna Phoenix #001", color = TextMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_create_nft_title_input")
            )

            OutlinedTextField(
                value = collectionName,
                onValueChange = { collectionName = it },
                label = { Text("Collection Name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_create_nft_collection_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = priceUsdtText,
                    onValueChange = {
                        priceUsdtText = it.filter { ch -> ch.isDigit() || ch == '.' }
                        errorMsg = null
                    },
                    label = { Text("Price (USDT) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedBorderColor = AcidMint,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = AcidMint,
                        unfocusedTextColor = AcidMint
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("admin_create_nft_price_input")
                )
                OutlinedTextField(
                    value = royaltyText,
                    onValueChange = { royaltyText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Royalty %") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ObsidianCard,
                        unfocusedContainerColor = ObsidianCard,
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.weight(0.9f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (Optional)") },
                placeholder = { Text("Official AetherNFT collectible priced in USDT", color = TextMuted) },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianCard,
                    unfocusedContainerColor = ObsidianCard,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Text("Listing Mode", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("BUY_NOW" to "Buy Now (USDT)", "AUCTION" to "Live Auction").forEach { (key, label) ->
                    FilterChip(
                        selected = listingType == key,
                        onClick = { listingType = key },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AcidMint.copy(alpha = 0.22f),
                            selectedLabelColor = AcidMint,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("New Drops", "Trending", "Digital Art", "Collectibles", "Music").forEach { item ->
                    FilterChip(
                        selected = category == item,
                        onClick = { category = item },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            Text("Rarity Tier", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Common", "Rare", "Epic", "Legendary").forEach { item ->
                    FilterChip(
                        selected = rarity == item,
                        onClick = { rarity = item },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberGold.copy(alpha = 0.22f),
                            selectedLabelColor = AmberGold,
                            containerColor = ObsidianCard,
                            labelColor = TextSecondary
                        )
                    )
                }
            }

            // Admin Publishing Flags
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        AdminToggleItem("Verified Badge", verified) { verified = it }
                        AdminToggleItem("Featured Slider", featured) { featured = it }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        AdminToggleItem("Listed For Sale", listed) { listed = it }
                        AdminToggleItem("Public Visible", isPublic) { isPublic = it }
                    }
                }
            }

            if (errorMsg != null) {
                Surface(
                    color = CoralCrimson.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel", color = TextSecondary)
                }
                Button(
                    onClick = {
                        val parsedPrice = priceUsdtText.toDoubleOrNull()
                        val parsedRoyalty = (royaltyText.toIntOrNull() ?: 5).coerceIn(0, 25)
                        when {
                            title.trim().isEmpty() -> errorMsg = "Please enter an NFT title."
                            parsedPrice == null || parsedPrice <= 0.0 -> errorMsg = "Enter a valid USDT price greater than 0."
                            else -> {
                                onCreateNft(
                                    title.trim(),
                                    description.trim(),
                                    collectionName.trim(),
                                    category,
                                    rarity,
                                    blockchain,
                                    listingType,
                                    parsedPrice,
                                    parsedRoyalty,
                                    selectedArtworkKey,
                                    pickedPhotoUri,
                                    verified,
                                    featured,
                                    listed,
                                    if (isPublic) "PUBLIC" else "PRIVATE"
                                )
                                onDismiss()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.7f)
                        .height(50.dp)
                        .testTag("admin_publish_nft_confirm_button")
                ) {
                    Text("Publish NFT (USDT)", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun AdminToggleItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        Spacer(modifier = Modifier.width(6.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = AcidMint,
                uncheckedTrackColor = ObsidianElevated
            )
        )
    }
}
