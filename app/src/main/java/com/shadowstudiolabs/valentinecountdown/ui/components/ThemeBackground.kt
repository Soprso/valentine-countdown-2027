package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.shadowstudiolabs.valentinecountdown.domain.ThemeCatalogue

/**
 * Full-screen themed background using the selected theme's background image.
 *
 * Design decisions:
 *  – The background IMAGE is always visible edge-to-edge with no global overlay.
 *  – No dark colour filter is applied across the entire image.
 *  – Original artwork colours and details are preserved.
 *  – A VERY subtle gradient at the bottom (alpha ≤ 0.18) helps text readability
 *    only where content actually sits, without overwhelming the art.
 *  – Content passed via [content] sits on top of both layers.
 */
@Composable
fun ThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Background image — cover the whole screen, preserving original colours
        Image(
            painter = painterResource(ThemeCatalogue.backgroundRes(themeId)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Very subtle bottom gradient — only where content sits, barely perceptible
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.12f),
                            Color.Black.copy(alpha = 0.18f)
                        )
                    )
                )
        )

        content()
    }
}
