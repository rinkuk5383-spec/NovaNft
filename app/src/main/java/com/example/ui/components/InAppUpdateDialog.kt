package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.model.AppMasterSettings
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun InAppUpdateDialog(
    settings: AppMasterSettings,
    onDismissLater: () -> Unit,
    onDownloadFailed: (String) -> Unit
) {
    val context = LocalContext.current
    val downloadUrl = settings.apkDownloadUrl.trim()
    val isMandatory = settings.forceUpdateRequired

    AlertDialog(
        onDismissRequest = {
            if (!isMandatory) onDismissLater()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory
        ),
        containerColor = ObsidianSurface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = "App update available",
                tint = NeonCyan,
                modifier = Modifier.size(34.dp)
            )
        },
        title = {
            Text(
                text = if (isMandatory) "Mandatory Update Required" else "New AetherNFT Update Available",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = ObsidianCard,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Column {
                            Text("Current", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        Text("→", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Latest", style = MaterialTheme.typography.labelSmall, color = AcidMint)
                            Text(
                                "v${settings.latestAppVersionName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AcidMint
                            )
                        }
                    }
                }

                Text(
                    text = settings.updateReleaseNotes.ifBlank {
                        "A newer version of AetherNFT is ready with latest improvements and security updates."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                if (isMandatory) {
                    Text(
                        text = "Please update now to continue using AetherNFT.",
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (downloadUrl.isBlank()) {
                        onDownloadFailed("Download link not configured by Admin yet")
                        return@Button
                    }
                    val safeUrl = if (downloadUrl.startsWith("http://", true) || downloadUrl.startsWith("https://", true)) {
                        downloadUrl
                    } else {
                        "https://$downloadUrl"
                    }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                    }.onFailure {
                        onDownloadFailed("Unable to open update download link")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AcidMint, contentColor = ObsidianVoid),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("in_app_update_download_button")
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Download Update", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = if (!isMandatory) {
            {
                TextButton(
                    onClick = onDismissLater,
                    modifier = Modifier.testTag("in_app_update_later_button")
                ) {
                    Text("Later", color = TextSecondary)
                }
            }
        } else {
            null
        }
    )
}
