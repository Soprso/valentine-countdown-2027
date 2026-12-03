package com.shadowstudiolabs.valentinecountdown.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shadowstudiolabs.valentinecountdown.AppContainer
import com.shadowstudiolabs.valentinecountdown.ui.screen.CollectionScreen
import com.shadowstudiolabs.valentinecountdown.ui.screen.HomeScreen
import com.shadowstudiolabs.valentinecountdown.ui.screen.SettingsScreen
import com.shadowstudiolabs.valentinecountdown.ui.screen.WallpapersScreen
import com.shadowstudiolabs.valentinecountdown.ui.components.BottomNavBar
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors

/**
 * Main application navigation using Jetpack Compose [Scaffold] architecture.
 *
 * Structure:
 *   Scaffold
 *     ├─ bottomBar → BottomNavBar (always at bottom, above system nav bar)
 *     └─ content   → NavHost (padded by innerPadding)
 *
 * The ThemeBackground and FloatingHearts are rendered at the root level
 * (ValentineRoot), so the same background persists across all screens.
 */
@Composable
fun AppNavigation(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute: String = backStackEntry?.destination?.route ?: "home"

    // Resolve active nav item deterministically (no reliance on entries list)
    val activeScreen = when (currentRoute) {
        "collection" -> Screen.Collection
        "wallpapers" -> Screen.Wallpapers
        "settings" -> Screen.Settings
        else -> Screen.Home
    }

    // Scaffold provides a single, consistent edge-to-edge layout strategy.
    // innerPadding accounts for status bar and bottom navigation bar safe areas.
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            BottomNavBar(
                currentScreen = activeScreen,
                onNavigate = { screen ->
                    if (navController.currentBackStackEntry?.destination?.route != screen.route) {
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 8 } },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { -it / 8 } },
                popExitTransition = { fadeOut(tween(160)) }
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(container = container, innerPadding = innerPadding)
                }
                composable(Screen.Collection.route) {
                    CollectionScreen(container = container)
                }
                composable(Screen.Wallpapers.route) {
                    WallpapersScreen(container = container)
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(container = container, innerPadding = innerPadding)
                }
            }
        }
    }
}
