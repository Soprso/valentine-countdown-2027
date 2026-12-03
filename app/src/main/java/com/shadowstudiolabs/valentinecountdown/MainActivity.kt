package com.shadowstudiolabs.valentinecountdown

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadowstudiolabs.valentinecountdown.navigation.AppNavigation
import com.shadowstudiolabs.valentinecountdown.ui.components.ThemeBackground
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTheme

class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        container = (application as ValentineApplication).container
        container.audioManager.startSession()

        setContent {
            ValentineRoot(container)
        }

        // Consent gate first, then AdMob initialisation and rewarded preload.
        container.adsCoordinator.start(this)
    }

    override fun onStart() {
        super.onStart()
        container.audioManager.onForeground()
        // Re-check the daily Standard gift on every foreground entry so a new
        // local calendar day is honoured without waiting for a process restart.
        container.dailyGift.onAppForeground()
    }

    override fun onStop() {
        container.audioManager.onBackground()
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) {
            container.audioManager.release()
        }
        super.onDestroy()
    }
}

/**
 * Root theme container.
 *
 * The selected theme's background image is rendered ONCE here, behind the entire
 * application navigation structure. This ensures the same background persists
 * across all screens (Home, Collection, Wallpapers, Settings) without being
 * reloaded or changed during navigation.
 *
 * Structure:
 *   ThemeBackground (selected theme image, edge-to-edge)
 *     FloatingHearts (decorative, behind content)
 *       Scaffold
 *         bottomBar → BottomNavBar
 *         content → NavHost (Home / Collection / Wallpapers / Settings)
 */
@Composable
private fun ValentineRoot(container: AppContainer) {
    val settings by container.appDataStore.settings.collectAsStateWithLifecycle(
        initialValue = com.shadowstudiolabs.valentinecountdown.data.local.AppSettings()
    )
    val giftState by container.dailyGift.state.collectAsStateWithLifecycle()
    // Apply theme colours to the global palette so every component picks them up immediately
    ValentineColors.apply(settings.themeId)

    ThemeBackground(themeId = settings.themeId) {
        ValentineTheme(themeId = settings.themeId) {
            AppNavigation(container = container)
        }
    }

    // Hosted at the root so the automatic reward appears whatever tab is open.
    if (giftState.visible && giftState.card != null) {
        com.shadowstudiolabs.valentinecountdown.ui.components.DailyGiftDialog(
            state = giftState,
            onClaim = container.dailyGift::claim,
            onDismiss = container.dailyGift::dismiss
        )
    }
}
