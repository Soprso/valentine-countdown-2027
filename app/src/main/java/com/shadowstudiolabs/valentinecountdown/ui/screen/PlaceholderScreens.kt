package com.shadowstudiolabs.valentinecountdown.ui.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.valentinecountdown.R
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography

@Composable
fun CollectionPlaceholder(
    onBack: () -> Unit,
    innerPadding: androidx.compose.foundation.layout.PaddingValues
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Collection\nComing soon!",
            style = ValentineTypography.DisplayLarge,
            color = ValentineColors.typePrimary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WallpapersPlaceholder(
    onBack: () -> Unit,
    innerPadding: androidx.compose.foundation.layout.PaddingValues
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Wallpapers\nComing soon!",
            style = ValentineTypography.DisplayLarge,
            color = ValentineColors.typePrimary,
            textAlign = TextAlign.Center
        )
    }
}
