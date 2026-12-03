package com.shadowstudiolabs.valentinecountdown.ui.screen

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shadowstudiolabs.valentinecountdown.AppContainer
import com.shadowstudiolabs.valentinecountdown.R
import com.shadowstudiolabs.valentinecountdown.domain.CountdownState
import com.shadowstudiolabs.valentinecountdown.ui.components.CountdownDisplay
import com.shadowstudiolabs.valentinecountdown.ui.components.DidYouKnowCard
import com.shadowstudiolabs.valentinecountdown.ui.components.FallingRosePetals
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography
import com.shadowstudiolabs.valentinecountdown.ui.viewmodel.AppViewModelFactory
import com.shadowstudiolabs.valentinecountdown.ui.viewmodel.HomeViewModel
import kotlinx.coroutines.delay

/**
 * Premium Valentine's Day countdown home screen.
 *
 * Layout (top → bottom):
 *   1. Main heading: "Valentine's Day Countdown" (centered)
 *   2. Hero countdown: DAYS · HOURS · MINUTES · SECONDS (identical-width boxes)
 *   3. Did You Know? card
 *   4. Developer branding (small, at bottom above nav bar)
 *
 * FallingRosePetals animates over the background — Home screen only.
 *
 * All interactive content is padded by [innerPadding] from Scaffold so it
 * respects the status bar and bottom navigation bar. The background image
 * is rendered at the root level (ValentineRoot) so it persists across screens.
 */
@Composable
fun HomeScreen(
    container: AppContainer,
    innerPadding: androidx.compose.foundation.layout.PaddingValues
) {
    val vm: HomeViewModel = viewModel(factory = AppViewModelFactory(container))
    val countdown by vm.countdown.collectAsStateWithLifecycle()
    val themeId by vm.themeId.collectAsStateWithLifecycle()
    var titleVisible by remember { mutableStateOf(false) }

    // Apply theme colours to the global colour object so all components stay in sync
    LaunchedEffect(themeId) {
        ValentineColors.apply(themeId)
    }

    // One-shot entrance reveal each time the Home destination is opened.
    LaunchedEffect(Unit) {
        titleVisible = false
        delay(120)
        titleVisible = true
    }

    // Only tick while this screen is in the foreground (resumed lifecycle).
    LifecycleResumeEffect(Unit) {
        vm.startTicking()
        onPauseOrDispose { vm.stopTicking() }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val topGap = (maxHeight * 0.12f).coerceIn(64.dp, 116.dp)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Responsive breathing room keeps the hero group in the upper-middle.
            Spacer(Modifier.height(topGap))

            // ── Main heading ──
            AnimatedVisibility(
                visible = titleVisible,
                enter = fadeIn(animationSpec = tween(700)) +
                    scaleIn(
                        initialScale = 0.88f,
                        animationSpec = tween(700)
                    ) +
                    slideInVertically(
                        initialOffsetY = { it / 5 },
                        animationSpec = tween(700)
                    ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Valentine's Day Countdown",
                    style = ValentineTypography.DisplayLarge,
                    color = ValentineColors.typePrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
            Spacer(Modifier.height(22.dp))

            // ── Hero countdown display ──
            CountdownDisplay(state = countdown)
            Spacer(Modifier.height(24.dp))

            // ── Did You Know card ──
            DidYouKnowCard(modifier = Modifier.padding(horizontal = 20.dp))

            // Remaining space pushes branding toward the bottom
            Spacer(Modifier.weight(1f))

            // ── Developer branding (immediately above navigation bar) ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Valentine's Countdown by Shadow Studio Labs",
                    style = ValentineTypography.Brand,
                    color = ValentineColors.typePrimary.copy(alpha = 0.88f)
                )
            }
        }
    }

    // Falling rose petals — Home screen only, over the background
    FallingRosePetals(
        modifier = Modifier.fillMaxSize()
    )
}
