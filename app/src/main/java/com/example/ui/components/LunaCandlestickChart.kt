package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.NovaVaultFeaturesStore
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class OhlcCandle(
    val timestampLabel: String,
    val open: Float,
    val high: Float,
    val low: Float,
    val close: Float,
    val volume: Float
)

private val CandleBullGreen = Color(0xFF0ECB81)
private val CandleBearRed = Color(0xFFF6465D)
private val Ma7Yellow = Color(0xFFF0B90B)
private val Ma25Magenta = Color(0xFFE954D9)
private val Ma99Violet = Color(0xFF8A63D2)
private val TerminalSurface = Color(0xFF10141C)
private val TerminalGrid = Color(0xFF1E2532)
private val AxisTextGray = Color(0xFF848E9C)

/**
 * Generates deterministic, realistic OHLCV candlestick history anchored to the
 * real marketplace price so every timeframe reflects the asset's current USDT valuation.
 */
fun buildOhlcSeries(
    seedKey: String,
    currentPriceUsdt: Double,
    timeframe: String,
    candleCount: Int = 42,
    adminTrendPercent: Float = 0f
): List<OhlcCandle> {
    val anchor = currentPriceUsdt.toFloat().coerceAtLeast(1f)
    val seedHash = seedKey.hashCode() + timeframe.hashCode() * 31
    val volatility = when (timeframe) {
        "15m" -> 0.018f
        "1H" -> 0.028f
        "4H" -> 0.042f
        "1D" -> 0.062f
        else -> 0.075f
    }

    val clampedTrend = adminTrendPercent.coerceIn(-100f, 100f)
    val hasAdminTrend = abs(clampedTrend) > 0.5f

    val rawCloses = FloatArray(candleCount)
    if (!hasAdminTrend) {
        // Automatic organic market walk ending at currentPriceUsdt
        var level = 0.84f + ((abs(seedHash) % 14) * 0.01f)
        for (i in 0 until candleCount) {
            val wave1 = sin((i + (seedHash and 0xFF)) * 0.37).toFloat()
            val wave2 = sin((i * 1.13 + ((seedHash shr 8) and 0xFF)) * 0.71).toFloat()
            val drift = 0.0032f
            val delta = (wave1 * 0.6f + wave2 * 0.4f) * volatility + drift
            level = (level * (1f + delta)).coerceIn(0.48f, 1.45f)
            rawCloses[i] = level
        }
        val scale = anchor / rawCloses.last().coerceAtLeast(0.01f)
        for (i in 0 until candleCount) {
            rawCloses[i] = (rawCloses[i] * scale).coerceAtLeast(0.01f)
        }
    } else {
        // Admin 100% Up / 100% Down directional market curve with realistic candle pullbacks
        val startPrice = anchor
        val targetMultiplier = if (clampedTrend >= 0f) {
            1f + (clampedTrend / 100f)
        } else {
            (1f + (clampedTrend / 100f)).coerceAtLeast(0.02f)
        }
        val endPrice = (startPrice * targetMultiplier).coerceAtLeast(0.01f)
        val denom = (candleCount - 1).coerceAtLeast(1).toFloat()
        for (i in 0 until candleCount) {
            val t = i / denom
            val eased = t * t * (3f - 2f * t) // smoothstep progression
            val baseline = startPrice + (endPrice - startPrice) * eased
            val wave = (sin((i + (seedHash and 0xFF)) * 0.75).toFloat() * 0.55f +
                sin((i * 1.9 + ((seedHash shr 8) and 0xFF)) * 0.65).toFloat() * 0.45f)
            val noiseAmp = (1f - abs(t - 0.5f) * 1.4f).coerceIn(0.12f, 1f) * volatility * 0.85f
            val jittered = if (i == 0) startPrice else if (i == candleCount - 1) endPrice else {
                (baseline * (1f + wave * noiseAmp)).coerceAtLeast(0.01f)
            }
            rawCloses[i] = jittered
        }
    }

    val candles = ArrayList<OhlcCandle>(candleCount)
    for (i in 0 until candleCount) {
        val close = rawCloses[i].coerceAtLeast(0.01f)
        val open = if (i == 0) {
            if (hasAdminTrend) anchor else (close * (1f - volatility * 0.45f)).coerceAtLeast(0.01f)
        } else {
            candles[i - 1].close
        }
        val localAnchor = max(open, close).coerceAtLeast(0.05f)
        val wickJitterUp = (abs(sin((i * 3.1 + seedHash).toDouble())).toFloat() * 0.75f + 0.12f) * volatility * localAnchor
        val wickJitterDown = (abs(sin((i * 2.3 - seedHash).toDouble())).toFloat() * 0.75f + 0.12f) * volatility * localAnchor
        val high = max(open, close) + wickJitterUp
        val low = (min(open, close) - wickJitterDown).coerceAtLeast(0.01f)
        val bodyRatio = abs(close - open) / (localAnchor * volatility).coerceAtLeast(0.01f)
        val baseVol = (anchor * 8.5f).coerceAtLeast(120f)
        val vol = baseVol * (0.28f + bodyRatio * 1.45f + abs(sin((i * 1.7 + seedHash).toDouble())).toFloat() * 0.55f)

        val label = when (timeframe) {
            "15m" -> "%02d:%02d".format((i / 4) % 24, (i % 4) * 15)
            "1H" -> "%02d:00".format(i % 24)
            "4H" -> "D${(i / 6) + 1} %02dh".format((i % 6) * 4)
            "1D" -> "Day ${i + 1}"
            else -> "W${(i / 7) + 1} D${(i % 7) + 1}"
        }
        candles.add(OhlcCandle(label, open, high, low, close, vol))
    }
    return candles
}

private fun movingAverage(values: List<Float>, period: Int): List<Float> {
    if (values.isEmpty()) return emptyList()
    val result = ArrayList<Float>(values.size)
    var sum = 0f
    for (i in values.indices) {
        sum += values[i]
        if (i >= period) sum -= values[i - period]
        val count = min(i + 1, period)
        result.add(sum / count)
    }
    return result
}

private fun exponentialMovingAverage(values: List<Float>, period: Int): List<Float> {
    if (values.isEmpty()) return emptyList()
    val k = 2f / (period + 1f)
    val result = ArrayList<Float>(values.size)
    var ema = values.first()
    result.add(ema)
    for (i in 1 until values.size) {
        ema = values[i] * k + ema * (1f - k)
        result.add(ema)
    }
    return result
}

private fun formatChartPrice(price: Float): String {
    return when {
        price >= 1000f -> "%,.2f".format(price)
        price >= 10f -> "%.2f".format(price)
        price >= 1f -> "%.3f".format(price)
        else -> "%.6f".format(price)
    }
}

private fun formatCompactVol(vol: Float): String {
    return when {
        vol >= 1_000_000f -> "%.2fM".format(vol / 1_000_000f)
        vol >= 1_000f -> "%.2fK".format(vol / 1_000f)
        else -> "%.0f".format(vol)
    }
}

@Composable
fun LunaProCandlestickChart(
    assetSymbol: String,
    currentPriceUsdt: Double,
    seedKey: String,
    modifier: Modifier = Modifier,
    defaultTimeframe: String = "1H",
    showHeaderStats: Boolean = true,
    overrideTrendPercent: Float? = null
) {
    val context = LocalContext.current
    val vaultStore = remember(context) { NovaVaultFeaturesStore.getInstance(context) }
    val graphOverrides by vaultStore.graphOverrides.collectAsStateWithLifecycle()
    val masterSettings by vaultStore.masterSettings.collectAsStateWithLifecycle()

    val effectiveTrendPercent = overrideTrendPercent ?: run {
        val specific = graphOverrides[seedKey]
        if (specific != null && specific.manualMode) specific.trendPercent
        else masterSettings.globalGraphBiasPercent
    }

    val timeframes = listOf("15m", "1H", "4H", "1D", "7D")
    val indicators = listOf("MA", "EMA", "BOLL", "SAR")

    var selectedTimeframe by remember(defaultTimeframe) { mutableStateOf(defaultTimeframe) }
    var selectedIndicator by remember { mutableStateOf("MA") }
    var inspectedIndex by remember { mutableStateOf<Int?>(null) }

    val candles = remember(seedKey, currentPriceUsdt, selectedTimeframe, effectiveTrendPercent) {
        buildOhlcSeries(
            seedKey = seedKey,
            currentPriceUsdt = currentPriceUsdt,
            timeframe = selectedTimeframe,
            candleCount = 42,
            adminTrendPercent = effectiveTrendPercent
        )
    }

    val closes = remember(candles) { candles.map { it.close } }
    val volumes = remember(candles) { candles.map { it.volume } }

    val ma7 = remember(closes) { movingAverage(closes, 7) }
    val ma25 = remember(closes) { movingAverage(closes, 25) }
    val ma99 = remember(closes) { movingAverage(closes, 38) }

    val ema7 = remember(closes) { exponentialMovingAverage(closes, 7) }
    val ema25 = remember(closes) { exponentialMovingAverage(closes, 25) }

    val volMa5 = remember(volumes) { movingAverage(volumes, 5) }
    val volMa10 = remember(volumes) { movingAverage(volumes, 10) }

    val activeCandle = inspectedIndex?.let { candles.getOrNull(it) } ?: candles.lastOrNull()
    val firstOpen = candles.firstOrNull()?.open ?: currentPriceUsdt.toFloat()
    val latestClose = candles.lastOrNull()?.close ?: currentPriceUsdt.toFloat()
    val pctChange = if (firstOpen > 0f) ((latestClose - firstOpen) / firstOpen) * 100f else 0f
    val isBullishOverall = pctChange >= 0f

    val activeIdx = inspectedIndex ?: (candles.size - 1).coerceAtLeast(0)
    val activeMa7 = (if (selectedIndicator == "EMA") ema7 else ma7).getOrNull(activeIdx) ?: latestClose
    val activeMa25 = (if (selectedIndicator == "EMA") ema25 else ma25).getOrNull(activeIdx) ?: latestClose
    val activeMa99 = ma99.getOrNull(activeIdx) ?: latestClose
    val activeVol = volumes.getOrNull(activeIdx) ?: 0f
    val activeVolMa5 = volMa5.getOrNull(activeIdx) ?: 0f
    val activeVolMa10 = volMa10.getOrNull(activeIdx) ?: 0f

    Surface(
        color = TerminalSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
            .testTag("luna_candlestick_chart")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pro Trading Header Strip
            if (showHeaderStats) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$assetSymbol / USDT",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${formatChartPrice(latestClose)} USDT",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isBullishOverall) CandleBullGreen else CandleBearRed
                            )
                            Text(
                                text = "${if (isBullishOverall) "+" else ""}${"%.2f".format(pctChange)}%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isBullishOverall) CandleBullGreen else CandleBearRed
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        timeframes.forEach { tf ->
                            val selected = selectedTimeframe == tf
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) ObsidianElevated else Color.Transparent)
                                    .border(
                                        1.dp,
                                        if (selected) Ma7Yellow.copy(alpha = 0.65f) else Color.Transparent,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        selectedTimeframe = tf
                                        inspectedIndex = null
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                                    .testTag("candle_tf_$tf")
                            ) {
                                Text(
                                    text = tf,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) Ma7Yellow else AxisTextGray
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = TerminalGrid)
            }

            // Moving Average / Indicator Legend Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val p1 = if (selectedIndicator == "EMA") "EMA(7)" else if (selectedIndicator == "BOLL") "UP" else "MA(7)"
                val p2 = if (selectedIndicator == "EMA") "EMA(25)" else if (selectedIndicator == "BOLL") "MB" else "MA(25)"
                val p3 = if (selectedIndicator == "BOLL") "DN" else "MA(99)"

                Text(
                    text = "$p1: ${formatChartPrice(activeMa7)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                    color = Ma7Yellow,
                    maxLines = 1
                )
                Text(
                    text = "$p2: ${formatChartPrice(activeMa25)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                    color = Ma25Magenta,
                    maxLines = 1
                )
                Text(
                    text = "$p3: ${formatChartPrice(activeMa99)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                    color = Ma99Violet,
                    maxLines = 1
                )
            }

            // Selected OHLC inspector banner if user tapped/dragged a candle
            if (inspectedIndex != null && activeCandle != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianCard)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${activeCandle.timestampLabel}  O:${formatChartPrice(activeCandle.open)}  H:${formatChartPrice(activeCandle.high)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                        color = TextPrimary
                    )
                    Text(
                        text = "L:${formatChartPrice(activeCandle.low)}  C:${formatChartPrice(activeCandle.close)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                        color = if (activeCandle.close >= activeCandle.open) CandleBullGreen else CandleBearRed
                    )
                }
            }

            // Main Candlestick + Moving Averages Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .pointerInput(candles) {
                        detectTapGestures { offset ->
                            val chartW = (size.width - 66.dp.toPx()).coerceAtLeast(1f)
                            val idx = ((offset.x / chartW) * candles.size).toInt().coerceIn(0, candles.lastIndex)
                            inspectedIndex = if (inspectedIndex == idx) null else idx
                        }
                    }
                    .pointerInput(candles) {
                        detectHorizontalDragGestures(
                            onDragEnd = { inspectedIndex = null },
                            onDragCancel = { inspectedIndex = null }
                        ) { change, _ ->
                            val chartW = (size.width - 66.dp.toPx()).coerceAtLeast(1f)
                            val idx = ((change.position.x / chartW) * candles.size).toInt().coerceIn(0, candles.lastIndex)
                            inspectedIndex = idx
                        }
                    }
            ) {
                if (candles.isEmpty()) return@Canvas

                val rightAxisWidth = 64.dp.toPx()
                val chartWidth = (size.width - rightAxisWidth).coerceAtLeast(1f)
                val topPad = 14.dp.toPx()
                val bottomPad = 12.dp.toPx()
                val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                var minPrice = Float.MAX_VALUE
                var maxPrice = Float.MIN_VALUE
                var highIdx = 0
                var lowIdx = 0
                candles.forEachIndexed { idx, c ->
                    if (c.high > maxPrice) {
                        maxPrice = c.high
                        highIdx = idx
                    }
                    if (c.low < minPrice) {
                        minPrice = c.low
                        lowIdx = idx
                    }
                }
                val priceRange = (maxPrice - minPrice).coerceAtLeast(0.01f)
                val paddedMin = minPrice - priceRange * 0.08f
                val paddedMax = maxPrice + priceRange * 0.08f
                val paddedRange = (paddedMax - paddedMin).coerceAtLeast(0.01f)

                fun priceToY(p: Float): Float {
                    return topPad + plotHeight * (1f - ((p - paddedMin) / paddedRange))
                }

                // 1. Subtle horizontal & vertical terminal grid lines + right axis labels
                val gridRows = 4
                val axisPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#848E9C")
                    textSize = 9.5.sp.toPx()
                    typeface = android.graphics.Typeface.MONOSPACE
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
                for (r in 0..gridRows) {
                    val frac = r.toFloat() / gridRows
                    val y = topPad + plotHeight * frac
                    drawLine(
                        color = TerminalGrid,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.8.dp.toPx()
                    )
                    val axisPrice = paddedMax - paddedRange * frac
                    drawContext.canvas.nativeCanvas.drawText(
                        formatChartPrice(axisPrice),
                        size.width - 4.dp.toPx(),
                        y - 3.dp.toPx(),
                        axisPaint
                    )
                }
                val vGridCols = 3
                for (c in 1..vGridCols) {
                    val x = chartWidth * (c.toFloat() / (vGridCols + 1))
                    drawLine(
                        color = TerminalGrid,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }

                // 2. Subtle LUNANFT centered watermark
                val watermarkPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.argb(18, 255, 255, 255)
                    textSize = 22.sp.toPx()
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
                    textAlign = android.graphics.Paint.Align.CENTER
                    letterSpacing = 0.16f
                }
                drawContext.canvas.nativeCanvas.drawText(
                    "AETHERNFT",
                    chartWidth * 0.5f,
                    size.height * 0.52f,
                    watermarkPaint
                )

                // 3. Draw Candlesticks (wicks + bodies)
                val stepX = chartWidth / candles.size
                val candleBodyWidth = (stepX * 0.62f).coerceIn(2.5.dp.toPx(), 10.dp.toPx())
                val wickWidth = 1.3.dp.toPx()

                candles.forEachIndexed { idx, c ->
                    val centerX = stepX * idx + stepX * 0.5f
                    val isBull = c.close >= c.open
                    val color = if (isBull) CandleBullGreen else CandleBearRed

                    val highY = priceToY(c.high)
                    val lowY = priceToY(c.low)
                    val openY = priceToY(c.open)
                    val closeY = priceToY(c.close)

                    // Wick
                    drawLine(
                        color = color,
                        start = Offset(centerX, highY),
                        end = Offset(centerX, lowY),
                        strokeWidth = wickWidth
                    )
                    // Body
                    val bodyTop = min(openY, closeY)
                    val bodyHeight = abs(closeY - openY).coerceAtLeast(1.5.dp.toPx())
                    drawRect(
                        color = color,
                        topLeft = Offset(centerX - candleBodyWidth / 2f, bodyTop),
                        size = Size(candleBodyWidth, bodyHeight)
                    )
                }

                // 4. Overlay Technical Indicators (MA / EMA / BOLL / SAR)
                fun drawCurve(series: List<Float>, strokeColor: Color) {
                    if (series.size < 2) return
                    val path = Path()
                    series.forEachIndexed { idx, value ->
                        val x = stepX * idx + stepX * 0.5f
                        val y = priceToY(value)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                when (selectedIndicator) {
                    "MA" -> {
                        drawCurve(ma7, Ma7Yellow)
                        drawCurve(ma25, Ma25Magenta)
                        drawCurve(ma99, Ma99Violet)
                    }
                    "EMA" -> {
                        drawCurve(ema7, Ma7Yellow)
                        drawCurve(ema25, Ma25Magenta)
                    }
                    "BOLL" -> {
                        val period = 14
                        val upper = ArrayList<Float>(closes.size)
                        val mid = ArrayList<Float>(closes.size)
                        val lower = ArrayList<Float>(closes.size)
                        for (i in closes.indices) {
                            val start = max(0, i - period + 1)
                            val slice = closes.subList(start, i + 1)
                            val mean = slice.average().toFloat()
                            val variance = slice.map { (it - mean) * (it - mean) }.average().toFloat()
                            val std = sqrt(variance)
                            mid.add(mean)
                            upper.add(mean + std * 1.9f)
                            lower.add((mean - std * 1.9f).coerceAtLeast(0.01f))
                        }
                        drawCurve(upper, Ma7Yellow)
                        drawCurve(mid, Ma25Magenta)
                        drawCurve(lower, Ma99Violet)
                    }
                    "SAR" -> {
                        candles.forEachIndexed { idx, c ->
                            val x = stepX * idx + stepX * 0.5f
                            val isBull = c.close >= c.open
                            val dotY = if (isBull) priceToY(c.low) + 6.dp.toPx() else priceToY(c.high) - 6.dp.toPx()
                            drawCircle(
                                color = if (isBull) Ma7Yellow else Ma25Magenta,
                                radius = 2.dp.toPx(),
                                center = Offset(x, dotY.coerceIn(topPad, size.height - bottomPad))
                            )
                        }
                    }
                }

                // 5. Peak High & Trough Low Callout Labels with leader lines (just like Binance screenshot)
                val calloutPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.WHITE
                    textSize = 9.5.sp.toPx()
                    typeface = android.graphics.Typeface.MONOSPACE
                }
                val highX = stepX * highIdx + stepX * 0.5f
                val highY = priceToY(maxPrice)
                val highRight = highIdx < candles.size / 2
                val highEndX = if (highRight) highX + 18.dp.toPx() else highX - 18.dp.toPx()
                drawLine(Color.White.copy(alpha = 0.8f), Offset(highX, highY), Offset(highEndX, highY), 1.dp.toPx())
                calloutPaint.textAlign = if (highRight) android.graphics.Paint.Align.LEFT else android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    formatChartPrice(maxPrice),
                    highEndX + if (highRight) 3.dp.toPx() else -3.dp.toPx(),
                    highY + 3.dp.toPx(),
                    calloutPaint
                )

                val lowX = stepX * lowIdx + stepX * 0.5f
                val lowY = priceToY(minPrice)
                val lowRight = lowIdx < candles.size * 0.65f
                val lowEndX = if (lowRight) lowX + 18.dp.toPx() else lowX - 18.dp.toPx()
                drawLine(Color.White.copy(alpha = 0.8f), Offset(lowX, lowY), Offset(lowEndX, lowY), 1.dp.toPx())
                calloutPaint.textAlign = if (lowRight) android.graphics.Paint.Align.LEFT else android.graphics.Paint.Align.RIGHT
                drawContext.canvas.nativeCanvas.drawText(
                    formatChartPrice(minPrice),
                    lowEndX + if (lowRight) 3.dp.toPx() else -3.dp.toPx(),
                    lowY + 3.dp.toPx(),
                    calloutPaint
                )

                // 6. Dashed Horizontal Current Price Line + Right Highlight Pill
                val currentY = priceToY(latestClose).coerceIn(topPad, size.height - bottomPad)
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(0f, currentY),
                    end = Offset(size.width, currentY),
                    strokeWidth = 0.9.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )

                val pillW = 62.dp.toPx()
                val pillH = 16.dp.toPx()
                val pillLeft = size.width - pillW - 2.dp.toPx()
                val pillTop = (currentY - pillH / 2f).coerceIn(2f, size.height - pillH - 2f)
                drawRoundRect(
                    color = Color(0xFF1F2735),
                    topLeft = Offset(pillLeft, pillTop),
                    size = Size(pillW, pillH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                drawRoundRect(
                    color = AxisTextGray.copy(alpha = 0.6f),
                    topLeft = Offset(pillLeft, pillTop),
                    size = Size(pillW, pillH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
                val pillPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.WHITE
                    textSize = 9.sp.toPx()
                    typeface = android.graphics.Typeface.MONOSPACE
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                drawContext.canvas.nativeCanvas.drawText(
                    formatChartPrice(latestClose),
                    pillLeft + pillW / 2f,
                    pillTop + pillH * 0.72f,
                    pillPaint
                )

                // 7. Interactive Crosshair when user inspects a candle
                inspectedIndex?.let { selIdx ->
                    val selCandle = candles.getOrNull(selIdx) ?: return@let
                    val cx = stepX * selIdx + stepX * 0.5f
                    val cy = priceToY(selCandle.close)
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, size.height),
                        strokeWidth = 0.9.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 3.5.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }
            }

            HorizontalDivider(color = TerminalGrid)

            // Volume Legend Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Vol: ${formatCompactVol(activeVol)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                    color = AxisTextGray
                )
                Text(
                    text = "MA(5): ${formatCompactVol(activeVolMa5)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                    color = Ma7Yellow
                )
                Text(
                    text = "MA(10): ${formatCompactVol(activeVolMa10)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 10.sp),
                    color = Ma99Violet
                )
            }

            // Lower Volume Histogram + Vol MA(5)/MA(10) Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
            ) {
                if (candles.isEmpty()) return@Canvas

                val rightAxisWidth = 64.dp.toPx()
                val chartWidth = (size.width - rightAxisWidth).coerceAtLeast(1f)
                val maxVol = (volumes.maxOrNull() ?: 1f).coerceAtLeast(1f)
                val stepX = chartWidth / candles.size
                val barW = (stepX * 0.62f).coerceIn(2.dp.toPx(), 10.dp.toPx())
                val topPad = 4.dp.toPx()
                val bottomPad = 4.dp.toPx()
                val h = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Max Volume right-side label
                val volAxisPaint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.parseColor("#848E9C")
                    textSize = 9.sp.toPx()
                    typeface = android.graphics.Typeface.MONOSPACE
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
                drawContext.canvas.nativeCanvas.drawText(
                    formatCompactVol(maxVol),
                    size.width - 4.dp.toPx(),
                    topPad + 10.dp.toPx(),
                    volAxisPaint
                )

                candles.forEachIndexed { idx, c ->
                    val cx = stepX * idx + stepX * 0.5f
                    val barH = (c.volume / maxVol) * h
                    val color = if (c.close >= c.open) CandleBullGreen.copy(alpha = 0.85f) else CandleBearRed.copy(alpha = 0.85f)
                    drawRect(
                        color = color,
                        topLeft = Offset(cx - barW / 2f, size.height - bottomPad - barH),
                        size = Size(barW, barH)
                    )
                }

                fun drawVolCurve(series: List<Float>, color: Color) {
                    if (series.size < 2) return
                    val path = Path()
                    series.forEachIndexed { idx, v ->
                        val x = stepX * idx + stepX * 0.5f
                        val y = size.height - bottomPad - (v / maxVol) * h
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path, color = color, style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round))
                }
                drawVolCurve(volMa5, Ma7Yellow)
                drawVolCurve(volMa10, Ma99Violet)
            }

            // Bottom Timestamp Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(0, candles.size / 3, (candles.size * 2) / 3, candles.lastIndex).forEach { i ->
                    Text(
                        text = candles.getOrNull(i)?.timestampLabel ?: "",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = 9.5.sp),
                        color = AxisTextGray
                    )
                }
            }

            HorizontalDivider(color = TerminalGrid)

            // Bottom Indicator Bar: MA | EMA | BOLL | SAR (matches screenshot)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                indicators.forEach { ind ->
                    val selected = selectedIndicator == ind
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { selectedIndicator = ind }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("candle_indicator_$ind")
                    ) {
                        Text(
                            text = ind,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) TextPrimary else AxisTextGray
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(2.dp)
                                .background(if (selected) Ma7Yellow else Color.Transparent)
                        )
                    }
                }
            }
        }
    }
}
