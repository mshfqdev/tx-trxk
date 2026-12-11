package com.antigravity.budget.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AntigravityColors(
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val groceryAccent: Color,
    val eatingOutAccent: Color,
    val isDark: Boolean
)

val AntigravityDarkColors = AntigravityColors(
    canvas = Color(0xFF05070A),
    surface = Color(0xFF10141D),
    surfaceElevated = Color(0xFF1B2230),
    border = Color(0xFF252D3D),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFF8E98AD),
    accent = Color(0xFF4D8BFF),
    accentSoft = Color(0x1F4D8BFF),
    positive = Color(0xFF34C759),
    warning = Color(0xFFFFB020),
    danger = Color(0xFFFF5A5F),
    groceryAccent = Color(0xFF34C759),
    eatingOutAccent = Color(0xFF4D8BFF),
    isDark = true
)

val AntigravityLightColors = AntigravityColors(
    canvas = Color(0xFFF7F8FA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFEEF1F6),
    border = Color(0xFFDFE4EE),
    textPrimary = Color(0xFF0F141E),
    textSecondary = Color(0xFF5B657A),
    accent = Color(0xFF1A64F0),
    accentSoft = Color(0x141A64F0),
    positive = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    groceryAccent = Color(0xFF16A34A),
    eatingOutAccent = Color(0xFF1A64F0),
    isDark = false
)

val LocalAntigravityColors = staticCompositionLocalOf { AntigravityDarkColors }
