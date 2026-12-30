package com.example.ui.components

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.model.MarketPoint
import com.example.data.model.NovaCatalog
import com.example.ui.theme.AcidMint
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralCrimson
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

@Composable
fun NftArtworkImage(
    mediaResKey: String,
    localMediaUri: String?,
    mediaType: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val variantNum = remember(mediaResKey) {
        mediaResKey.substringAfter("#v", "").toIntOrNull()
    }
    val variantFilter = remember(variantNum) {
        if (variantNum == null || variantNum <= 1) {
            null
        } else {
            val paletteIdx = (variantNum - 1) % 10
            val matrix = when (paletteIdx) {
                0 -> ColorMatrix() // Original studio master
                1 -> ColorMatrix(floatArrayOf(1.12f, 0f, 0f, 0f, 8f, 0f, 1.02f, 0f, 0f, 4f, 0f, 0f, 0.85f, 0f, -6f, 0f, 0f, 0f, 1f, 0f)) // Warm Gold
                2 -> ColorMatrix(floatArrayOf(0.86f, 0f, 0f, 0f, -4f, 0f, 1.08f, 0f, 0f, 6f, 0f, 0f, 1.18f, 0f, 10f, 0f, 0f, 0f, 1f, 0f)) // Cyber Cyan
                3 -> ColorMatrix(floatArrayOf(1.10f, 0f, 0f, 0f, 6f, 0f, 0.88f, 0f, 0f, -4f, 0f, 0f, 1.18f, 0f, 12f, 0f, 0f, 0f, 1f, 0f)) // Electric Violet
                4 -> ColorMatrix(floatArrayOf(0.85f, 0f, 0f, 0f, -6f, 0f, 1.16f, 0f, 0f, 10f, 0f, 0f, 0.94f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)) // Acid Emerald
                5 -> ColorMatrix(floatArrayOf(1.18f, 0f, 0f, 0f, 10f, 0f, 0.86f, 0f, 0f, -6f, 0f, 0f, 0.96f, 0f, 2f, 0f, 0f, 0f, 1f, 0f)) // Crimson Neon
                6 -> ColorMatrix(floatArrayOf(1.06f, 0f, 0f, 0f, 6f, 0f, 1.06f, 0f, 0f, 6f, 0f, 0f, 1.12f, 0f, 10f, 0f, 0f, 0f, 1f, 0f)) // Frost Diamond
                7 -> ColorMatrix(floatArrayOf(1.14f, 0f, 0f, 0f, 10f, 0f, 0.96f, 0f, 0f, 2f, 0f, 0f, 0.82f, 0f, -8f, 0f, 0f, 0f, 1f, 0f)) // Solar Sunset
                8 -> ColorMatrix(floatArrayOf(0.92f, 0f, 0f, 0f, 0f, 0f, 1.04f, 0f, 0f, 4f, 0f, 0f, 1.22f, 0f, 14f, 0f, 0f, 0f, 1f, 0f)) // Deep Plasma
                else -> ColorMatrix(floatArrayOf(1.12f, 0f, 0f, 0f, 8f, 0f, 0.92f, 0f, 0f, 0f, 0f, 0f, 1.10f, 0f, 8f, 0f, 0f, 0f, 1f, 0f)) // Rose Holo
            }
            ColorFilter.colorMatrix(matrix)
        }
    }

    val isPreview = LocalInspectionMode.current
    val drawableId = remember(mediaResKey) { NovaCatalog.drawableForKey(mediaResKey) }

    Box(modifier = modifier.clip(RoundedCornerShape(16.dp))) {
        if (!localMediaUri.isNullOrBlank()) {
            AsyncImage(
                model = localMediaUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val previewPainter = if (isPreview) painterResource(id = drawableId) else null
            AsyncImage(
                model = drawableId,
                contentDescription = contentDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                colorFilter = variantFilter,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (variantNum != null && variantNum > 0) {
            Surface(
                color = ObsidianVoid.copy(alpha = 0.72f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            ) {
                Text(
                    text = "#%03d".format(variantNum),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        if (mediaType != "Image") {
            Surface(
                color = ObsidianVoid.copy(alpha = 0.78f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (mediaType == "Audio") Icons.Rounded.GraphicEq else Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = mediaType.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun RarityBadge(rarity: String) {
    val color = when (rarity) {
        "Legendary" -> AmberGold
        "Epic" -> NeonViolet
        "Rare" -> NeonCyan
        else -> TextSecondary
    }
    Surface(
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
    ) {
        Text(
            text = rarity,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun ChainBadge(@Suppress("UNUSED_PARAMETER") chain: String) {
    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.border(1.dp, AcidMint.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(AcidMint)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "USDT",
                style = MaterialTheme.typography.labelSmall,
                color = AcidMint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun NeonLineChart(
    points: List<MarketPoint>,
    accentColor: Color = NeonCyan,
    unitSuffix: String = "ETH",
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex) }
    val selected = points.getOrElse(selectedIdx) { points.last() }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selected.label}: ${"%.2f".format(selected.value)} $unitSuffix",
                style = MaterialTheme.typography.labelLarge,
                color = accentColor
            )
            Text(
                text = "Tap chart to inspect",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size > 1) {
                            val step = size.width.toFloat() / (points.size - 1)
                            selectedIdx = ((offset.x / step) + 0.5f).toInt().coerceIn(0, points.lastIndex)
                        }
                    }
                }
        ) {
            val minVal = points.minOf { it.value } * 0.9f
            val maxVal = (points.maxOf { it.value } * 1.08f).coerceAtLeast(minVal + 0.1f)
            val range = maxVal - minVal
            val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width

            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(
                    color = ObsidianBorder.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { idx, p ->
                val x = idx * stepX
                val normY = ((p.value - minVal) / range).coerceIn(0f, 1f)
                val y = size.height - (normY * size.height * 0.85f) - (size.height * 0.08f)
                Offset(x, y)
            }

            val linePath = Path().apply {
                coords.forEachIndexed { idx, pt ->
                    if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                }
            }
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, size.height)
                lineTo(coords.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.32f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = accentColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val focus = coords.getOrElse(selectedIdx) { coords.last() }
            drawLine(
                color = accentColor.copy(alpha = 0.45f),
                start = Offset(focus.x, 0f),
                end = Offset(focus.x, size.height),
                strokeWidth = 1.5.dp.toPx()
            )
            drawCircle(color = ObsidianVoid, radius = 7.dp.toPx(), center = focus)
            drawCircle(color = accentColor, radius = 5.dp.toPx(), center = focus)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, point ->
                Text(
                    text = point.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == selectedIdx) accentColor else TextMuted
                )
            }
        }
    }
}

@Composable
fun WalletQrCanvas(
    address: String,
    modifier: Modifier = Modifier
) {
    val cleanAddress = address.trim()
    val qrMatrix = remember(cleanAddress) {
        if (cleanAddress.length < 10) {
            null
        } else {
            runCatching {
                val hints = mapOf(
                    EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                    EncodeHintType.MARGIN to 1,
                    EncodeHintType.CHARACTER_SET to "UTF-8"
                )
                QRCodeWriter().encode(cleanAddress, BarcodeFormat.QR_CODE, 0, 0, hints)
            }.getOrNull()
        }
    }

    Surface(
        color = if (qrMatrix != null) Color.White else ObsidianElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        if (qrMatrix == null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                Text(
                    text = "Wallet Not\nConfigured",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                val cols = qrMatrix.width.coerceAtLeast(1)
                val rows = qrMatrix.height.coerceAtLeast(1)
                val moduleSize = minOf(size.width / cols, size.height / rows)
                val offsetX = (size.width - moduleSize * cols) / 2f
                val offsetY = (size.height - moduleSize * rows) / 2f

                for (y in 0 until rows) {
                    for (x in 0 until cols) {
                        if (qrMatrix.get(x, y)) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(offsetX + x * moduleSize, offsetY + y * moduleSize),
                                size = Size(moduleSize + 0.4f, moduleSize + 0.4f)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun triggerBiometricPrompt(
    context: Context,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        onError("Biometric prompt requires Android 9+")
        return
    }
    try {
        val executor = context.mainExecutor
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton("Use PIN", executor) { _, _ -> }
            .build()
        prompt.authenticate(
            CancellationSignal(),
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onError(errString?.toString() ?: "Biometric auth unavailable")
                }
            }
        )
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Biometric hardware unavailable on this device")
    }
}

@Composable
fun TransactionPinDialog(
    title: String,
    subtitle: String,
    expectedPinHash: String?,
    biometricEnabled: Boolean,
    onDismiss: () -> Unit,
    onPinVerifiedOrSet: (String) -> Unit
) {
    val context = LocalContext.current
    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ObsidianBorder, RoundedCornerShape(24.dp))
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = NeonCyan)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close PIN dialog", tint = TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (expectedPinHash.isNullOrBlank()) "Create a 6-digit Transaction PIN to secure actions" else subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(6) { index ->
                        val filled = index < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) NeonCyan else ObsidianElevated)
                                .border(1.dp, if (filled) NeonCyan else ObsidianBorder, CircleShape)
                        )
                    }
                }

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(errorText!!, style = MaterialTheme.typography.bodyMedium, color = CoralCrimson)
                }

                Spacer(modifier = Modifier.height(18.dp))
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BIO", "0", "DEL")
                )
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        row.forEach { key ->
                            Surface(
                                color = ObsidianCard,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        errorText = null
                                        when (key) {
                                            "DEL" -> if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                            "BIO" -> if (biometricEnabled) {
                                                triggerBiometricPrompt(
                                                    context = context,
                                                    title = "AetherNFT Vault",
                                                    subtitle = "Confirm USDT transaction with biometrics",
                                                    onSuccess = { onPinVerifiedOrSet("BIOMETRIC") },
                                                    onError = { msg -> errorText = msg }
                                                )
                                            } else {
                                                errorText = "Enable Biometrics in Profile & Security"
                                            }
                                            else -> if (enteredPin.length < 6) {
                                                enteredPin += key
                                                if (enteredPin.length == 6) {
                                                    if (expectedPinHash.isNullOrBlank() || NovaCatalog.hashPin(enteredPin) == expectedPinHash) {
                                                        onPinVerifiedOrSet(enteredPin)
                                                    } else {
                                                        errorText = "Incorrect 6-digit PIN"
                                                        enteredPin = ""
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    when (key) {
                                        "DEL" -> Icon(Icons.Rounded.Backspace, contentDescription = "Backspace", tint = TextSecondary)
                                        "BIO" -> Icon(
                                            Icons.Rounded.Fingerprint,
                                            contentDescription = "Biometric unlock",
                                            tint = if (biometricEnabled) NeonCyan else TextMuted
                                        )
                                        else -> Text(
                                            text = key,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Web3WalletConnectSheet(
    currentProvider: String,
    currentAddress: String,
    onDismiss: () -> Unit,
    onConnectProvider: (provider: String, customAddress: String?) -> Unit
) {
    var customAddress by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text("Connect Web3 Wallet", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            val activeDisplayProvider = when (currentProvider) {
                "LunaVault", "NovaVault" -> "AetherVault"
                else -> currentProvider
            }
            Text(
                "Active: $activeDisplayProvider (${currentAddress.take(10)}...${currentAddress.takeLast(4)})",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan
            )
            Spacer(modifier = Modifier.height(14.dp))

            val providers = listOf(
                Triple("NovaVault", "Integrated USDT custody wallet (TRC20/BEP20/ERC20)", AmberGold),
                Triple("TronLink", "USDT TRC20 fast low-fee wallet", AcidMint),
                Triple("TrustWallet", "Multi-network USDT mobile wallet", NeonCyan),
                Triple("MetaMask", "USDT BEP20 & ERC20 EVM wallet", NeonViolet)
            )
            providers.forEach { (providerId, desc, color) ->
                val displayName = if (providerId == "NovaVault") "AetherVault" else providerId
                val active = currentProvider == providerId || (providerId == "NovaVault" && currentProvider == "LunaVault")
                Surface(
                    color = if (active) ObsidianElevated else ObsidianCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.dp, if (active) color else ObsidianBorder, RoundedCornerShape(16.dp))
                        .clickable {
                            onConnectProvider(providerId, customAddress.takeIf { it.isNotBlank() })
                            onDismiss()
                        }
                        .testTag("wallet_provider_$displayName")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = color)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (active) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Connected", tint = AcidMint)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = customAddress,
                onValueChange = { customAddress = it },
                label = { Text("Optional external USDT address (TRC20 / BEP20 / ERC20)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
fun SmartContractDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Verified, contentDescription = null, tint = NeonCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Audited Smart Contracts", color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NovaCatalog.smartContracts.forEach { spec ->
                    Surface(
                        color = ObsidianCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${spec.chain} • ${spec.standard}", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            Text(spec.contractAddress, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            Text(spec.royaltyEip, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = NeonCyan)
            }
        }
    )
}
