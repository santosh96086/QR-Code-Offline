package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Brand Core: Optical Blue + Rich Indigo-Purple + Luminous White
val BrandBlue = Color(0xFF2563EB)
val BrandBlueLight = Color(0xFF3B82F6)
val BrandBlueSoft = Color(0xFFDBEAFE)
val BrandBlueDeep = Color(0xFF1D4ED8)

val BrandPurple = Color(0xFF7C3AED)
val BrandPurpleLight = Color(0xFF8B5CF6)
val BrandPurpleSoft = Color(0xFFEDE9FE)
val BrandIndigo = Color(0xFF4F46E5)
val BrandIndigoDeep = Color(0xFF1E1B4B)

val BrandCyan = Color(0xFF06B6D4)

// Light Neutrals
val LightBackground = Color(0xFFF5F7FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEEF2FF)
val LightSurfaceContainer = Color(0xFFE8EEFF)
val LightOnBackground = Color(0xFF0F172A)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)

// Dark Neutrals (Deep Midnight Obsidian)
val DarkBackground = Color(0xFF0B1020)
val DarkSurface = Color(0xFF131B31)
val DarkSurfaceVariant = Color(0xFF1E2942)
val DarkSurfaceContainer = Color(0xFF1A233B)
val DarkOnBackground = Color(0xFFF1F5F9)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF334155)
val DarkOutlineVariant = Color(0xFF1E293B)

// Semantic Status
val StatusSafe = Color(0xFF10B981)
val StatusSafeContainerLight = Color(0xFFD1FAE5)
val StatusSafeContainerDark = Color(0xFF064E3B)

val StatusWarning = Color(0xFFF59E0B)
val StatusWarningContainerLight = Color(0xFFFEF3C7)
val StatusWarningContainerDark = Color(0xFF78350F)

val StatusDanger = Color(0xFFEF4444)
val StatusDangerContainerLight = Color(0xFFFEE2E2)
val StatusDangerContainerDark = Color(0xFF7F1D1D)

// Brand Gradients
val BrandGradientHorizontal = Brush.horizontalGradient(
    colors = listOf(BrandBlue, BrandIndigo, BrandPurple)
)

val BrandGradientDiagonal = Brush.linearGradient(
    colors = listOf(BrandBlueDeep, BrandIndigo, BrandPurple)
)

val BrandSplashGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF1D4ED8))
)

val WhatsAppGreen = Color(0xFF16A34A)
