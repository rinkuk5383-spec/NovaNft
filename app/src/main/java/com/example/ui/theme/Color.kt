package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianVoid = Color(0xFF070912)
val ObsidianSurface = Color(0xFF0E1324)
val ObsidianCard = Color(0xFF131A30)
val ObsidianElevated = Color(0xFF1A2340)
val ObsidianBorder = Color(0xFF273257)

val NeonCyan = Color(0xFF00F0FF)
val NeonViolet = Color(0xFF8B5CF6)
val AcidMint = Color(0xFF10B981)
val AmberGold = Color(0xFFF59E0B)
val CoralCrimson = Color(0xFFF43F5E)
val ProfileGreenSurface = Color(0xFF0A291F)
val ProfileRedSurface = Color(0xFF2C0F19)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

val NovaPrimaryGradient = Brush.linearGradient(
    colors = listOf(NeonCyan, NeonViolet)
)

val NovaCardGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF151E3B), Color(0xFF0D1224))
)

val NovaMintGradient = Brush.linearGradient(
    colors = listOf(AcidMint, NeonCyan)
)
