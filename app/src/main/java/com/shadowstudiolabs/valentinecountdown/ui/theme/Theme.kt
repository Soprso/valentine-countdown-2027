package com.shadowstudiolabs.valentinecountdown.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun ValentineTheme(
    themeId: String,
    content: @Composable () -> Unit
) {
    // Apply theme colours to global palette for all components
    ValentineColors.apply(themeId)

    val scheme = darkColorScheme(
        primary = ValentineColors.primary,
        onPrimary = Color.White,
        primaryContainer = ValentineColors.primary.copy(alpha = 0.2f),
        secondary = ValentineColors.secondary,
        onSecondary = Color.White,
        background = ValentineColors.surfaceTint,
        onBackground = ValentineColors.textPrimary,
        surface = ValentineColors.SurfaceCardSolid,
        onSurface = ValentineColors.textPrimary,
        surfaceVariant = ValentineColors.SurfaceCard.copy(alpha = 0.7f),
        onSurfaceVariant = ValentineColors.textPrimary,
        outline = ValentineColors.accent.copy(alpha = 0.4f)
    )

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(34.dp)
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = ValentineTypography.Material,
        shapes = shapes,
        content = content
    )
}
