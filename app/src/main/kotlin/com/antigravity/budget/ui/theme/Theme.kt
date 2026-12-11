package com.antigravity.budget.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.antigravity.budget.model.ThemeMode

@Composable
fun AntigravityBudgetTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val agColors = if (useDark) AntigravityDarkColors else AntigravityLightColors

    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = agColors.accent,
            onPrimary = agColors.canvas,
            background = agColors.canvas,
            onBackground = agColors.textPrimary,
            surface = agColors.surface,
            onSurface = agColors.textPrimary,
            surfaceVariant = agColors.surfaceElevated,
            onSurfaceVariant = agColors.textSecondary,
            outline = agColors.border,
            error = agColors.danger
        )
    } else {
        lightColorScheme(
            primary = agColors.accent,
            onPrimary = agColors.surface,
            background = agColors.canvas,
            onBackground = agColors.textPrimary,
            surface = agColors.surface,
            onSurface = agColors.textPrimary,
            surfaceVariant = agColors.surfaceElevated,
            onSurfaceVariant = agColors.textSecondary,
            outline = agColors.border,
            error = agColors.danger
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalAntigravityColors provides agColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = AntigravityTypography,
            content = content
        )
    }
}

object AntigravityTheme {
    val colors: AntigravityColors
        @Composable
        get() = LocalAntigravityColors.current
}
