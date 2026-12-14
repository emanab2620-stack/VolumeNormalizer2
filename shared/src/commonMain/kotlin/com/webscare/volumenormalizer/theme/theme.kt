package com.webscare.volumenormalizer.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp

/** Prototype radii: --r-sm 12px, --r-md 20px, --r-pill 999px. */
object AppRadius {
    val Sm = 12.dp
    val Md = 20.dp
    val Pill = RoundedCornerShape(percent = 50)
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppRadius.Sm),
    small = RoundedCornerShape(AppRadius.Sm),
    medium = RoundedCornerShape(AppRadius.Md),
    large = RoundedCornerShape(AppRadius.Md),
    extraLarge = RoundedCornerShape(AppRadius.Md)
)

/** Built from the tokens, so it follows [AppColors.isDark]. */
private fun appColorScheme(dark: Boolean): ColorScheme {
    // Buttons and filled areas use AccentFill; olive Accent is for text and icons (done per screen).
    val primary = AppColors.AccentFill
    val onPrimary = AppColors.OnAccent
    val container = AppColors.Raised
    val onContainer = AppColors.Text
    val background = AppColors.Background
    val onBackground = AppColors.Text
    val surface = AppColors.Surface
    val onSurface = AppColors.Text
    val onSurfaceVariant = AppColors.Muted
    val outline = AppColors.Line
    val error = AppColors.Danger

    return if (dark) {
        darkColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = container, onPrimaryContainer = onContainer,
            background = background, onBackground = onBackground,
            surface = surface, onSurface = onSurface,
            surfaceVariant = AppColors.Raised, onSurfaceVariant = onSurfaceVariant,
            outline = outline, outlineVariant = outline,
            scrim = AppColors.Scrim, error = error
        )
    } else {
        lightColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = container, onPrimaryContainer = onContainer,
            background = background, onBackground = onBackground,
            surface = surface, onSurface = onSurface,
            surfaceVariant = AppColors.Raised, onSurfaceVariant = onSurfaceVariant,
            outline = outline, outlineVariant = outline,
            scrim = AppColors.Scrim, error = error
        )
    }
}

@Composable
fun AppTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // Switch the tokens before any child reads a colour.
    remember(darkTheme) {
        AppColors.isDark = darkTheme
        darkTheme
    }

    MaterialTheme(
        colorScheme = appColorScheme(darkTheme),
        typography = appTypography(),
        shapes = AppShapes,
        content = content
    )
}