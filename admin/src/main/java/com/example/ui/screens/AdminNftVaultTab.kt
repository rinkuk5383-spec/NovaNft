package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.NftArtVaultCatalog
import com.example.data.model.NftItem
import com.example.data.model.VaultNftArtTemplate
import com.example.ui.components.NftArtworkImage
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Admin 150-NFT Art Vault: stores 150 curated animal NFT arts (Monkey, Frog, Bear, Panda, Tiger).
 * Allows the Admin to publish single/batch NFTs to the live Customer App or 1-tap Replace an old NFT.
 */
@Composable
fun AdminNftVaultTab(
    liveNfts: List<NftItem>,
    onPublishVaultArt: (VaultNftArtTemplate) -> Unit,
    onReplaceOldNftWithVaultArt: (oldNftId: String, newTemplate: VaultNftArtTemplate) -> Unit,
    onBatchPublishVaultArts: (List<VaultNftArtTemplate>) -> Unit
) {
    val allTemplates = remember { NftArtVaultCatalog.allVaultArtTemplates }
    var selectedTheme by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var replacingWithTemplate by remember { mutableStateOf<VaultNftArtTemplate?>(null) }

    val liveKeySet = remember(liveNfts) {
        liveNfts.map { it.mediaResKey }.toSet()
    }
    val liveTitleSet = remember(liveNfts) {
        liveNfts.map { it.title.lowercase() }.toSet()
    }
    val replaceableLiveNfts = remember(liveNfts) {
        liveNfts.filterNot { it.showcaseOnly }
    }

    val filteredTemplates = remember(allTemplates, selectedTheme, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allTemplates.filter { t ->
            val themeOk = selectedTheme == "All" || t.animalTheme.equals(selectedTheme, ignoreCase = true)
            val queryOk = q.isBlank() ||
                t.title.lowercase().contains(q) ||
                t.collectionName.lowercase().contains(q) ||
                t.animalTheme.lowercase().contains(q) ||
                t.rarity.lowercase().contains(q)
            themeOk && queryOk
        }
    }

    val unpublishedInFilter = remember(filteredTemplates, liveKeySet, liveTitleSet) {
        filteredTemplates.filter { t ->
            t.mediaResKey !in liveKeySet && t.title.lowercase() !in liveTitleSet
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_nft_vault_list")
    ) {
        item {
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonViolet.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Collections, contentDescription = null, tint = NeonViolet)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "150 Saved NFT Art Vault",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Monkey (40) • Frog (35) • Bear (35) • Panda (20) • Tiger (20)",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                        }
                        Surface(
                            color = AcidMint.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "${allTemplates.size} SAVED",
                                style = MaterialTheme.typography.labelSmall,
                                color = AcidMint,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = "Publish any saved NFT to the Customer App in 1 tap, or tap \"Replace Old\" to remove an old live NFT and add a fresh Monkey / Frog / Bear art.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                val nextBatch = unpublishedInFilter.take(10)
                                if (nextBatch.isNotEmpty()) {
                                    onBatchPublishVaultArts(nextBatch)
                                }
                            },
                            enabled = unpublishedInFilter.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_vault_batch_publish_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Publish +${minOf(10, unpublishedInFilter.size)} ${if (selectedTheme == "All") "NFTs" else selectedTheme}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search NFT art vault", tint = NeonCyan) },
                placeholder = { Text("Search Monkey, Frog, Bear, Panda, Tiger, Rare...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_vault_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NftArtVaultCatalog.animalThemes) { theme ->
                    val count = if (theme == "All") allTemplates.size else allTemplates.count { it.animalTheme == theme }
                    val selected = selectedTheme == theme
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTheme = theme },
                        label = { Text("$theme ($count)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                            selectedLabelColor = NeonCyan,
                            containerColor = ObsidianElevated,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("admin_vault_filter_$theme")
                    )
                }
            }
        }

        items(filteredTemplates, key = { it.templateId }) { template ->
            val isLive = template.mediaResKey in liveKeySet || template.title.lowercase() in liveTitleSet
            Surface(
                color = ObsidianCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = if (isLive) AcidMint.copy(alpha = 0.45f) else ObsidianBorder,
                        shape = RoundedCornerShape(16.dp)
                    )
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NftArtworkImage(
                            mediaResKey = template.mediaResKey,
                            localMediaUri = null,
                            mediaType = "Image",
                            contentDescription = template.title,
                            modifier = Modifier.size(76.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = if (isLive) AcidMint.copy(alpha = 0.18f) else NeonViolet.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (isLive) "LIVE IN APP" else "IN VAULT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isLive) AcidMint else NeonViolet,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${template.animalTheme} • ${template.rarity}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberGold
                                )
                            }
                            Text(
                                text = template.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${template.collectionName} • ${template.blockchain}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${"%,.2f".format(template.priceUsdt)} USDT  •  Royalty ${template.royaltyPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = AcidMint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onPublishVaultArt(template) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLive) ObsidianElevated else NeonCyan,
                                contentColor = if (isLive) AcidMint else ObsidianVoid
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_vault_publish_${template.templateId}")
                        ) {
                            Icon(
                                imageVector = if (isLive) Icons.Rounded.CheckCircle else Icons.Rounded.Publish,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isLive) "Publish Copy" else "Publish Live",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = { replacingWithTemplate = template },
                            enabled = replaceableLiveNfts.isNotEmpty(),
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_vault_replace_${template.templateId}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Replace Old",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberGold
                            )
                        }
                    }
                }
            }
        }
    }

    // 1-Tap Swap Dialog: choose an old live NFT to delete and replace with the selected Vault NFT
    replacingWithTemplate?.let { newTemplate ->
        AlertDialog(
            onDismissRequest = { replacingWithTemplate = null },
            containerColor = ObsidianSurface,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Replace Old Live NFT", color = TextPrimary, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "New NFT: ${newTemplate.title} (${"%,.0f".format(newTemplate.priceUsdt)} USDT)",
                        color = AcidMint,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Select an old NFT below to delete it and immediately publish this new NFT in its place:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(replaceableLiveNfts, key = { it.id }) { oldNft ->
                            Surface(
                                color = ObsidianCard,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                                    .clickable {
                                        onReplaceOldNftWithVaultArt(oldNft.id, newTemplate)
                                        replacingWithTemplate = null
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    NftArtworkImage(
                                        mediaResKey = oldNft.mediaResKey,
                                        localMediaUri = oldNft.localMediaUri,
                                        mediaType = oldNft.mediaType,
                                        contentDescription = oldNft.title,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = oldNft.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${"%,.2f".format(oldNft.priceCrypto)} USDT • ${oldNft.collectionName}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text("SWAP", style = MaterialTheme.typography.labelSmall, color = AmberGold, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { replacingWithTemplate = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
