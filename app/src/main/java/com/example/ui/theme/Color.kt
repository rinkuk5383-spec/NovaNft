package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianVoid = Color(0xFF000000)
val ObsidianSurface = Color(0xFF0A0C10)
val ObsidianCard = Color(0xFF12151C)
val ObsidianElevated = Color(0xFF1B1F2A)
val ObsidianBorder = Color(0xFF282D3B)

val NeonCyan = Color(0xFF7BE8FF)
val NeonViolet = Color(0xFF9F85FF)
val AcidMint = Color(0xFF10B981)
val AmberGold = Color(0xFFF59E0B)
val CoralCrimson = Color(0xFFF43F5E)
val ProfileGreenSurface = Color(0xFF0A291F)
val ProfileRedSurface = Color(0xFF2C0F19)
val NovaPeach = Color(0xFFFFD8C2)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFA0A8B8)
val TextMuted = Color(0xFF6B7280)

val NovaPillGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF7BE8FF), Color(0xFFDFF7FF), Color(0xFFFFD8C2))
)

val NovaPrimaryGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF7BE8FF), Color(0xFFDFF7FF), Color(0xFFFFD8C2))
)

val NovaCardGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF161A24), Color(0xFF0B0D12))
)

val NovaMintGradient = Brush.linearGradient(
    colors = listOf(AcidMint, NeonCyan)
)
