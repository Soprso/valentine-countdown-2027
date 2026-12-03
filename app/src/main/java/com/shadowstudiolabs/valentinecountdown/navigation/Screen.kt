package com.shadowstudiolabs.valentinecountdown.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.ui.graphics.vector.ImageVector
import com.shadowstudiolabs.valentinecountdown.R

sealed class Screen(
    val route: String,
    val label: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    data object Home : Screen(
        route = "home",
        label = "Home",
        activeIcon = Icons.Filled.Home,
        inactiveIcon = Icons.Outlined.Home
    )

    data object Collection : Screen(
        route = "collection",
        label = "Collection",
        activeIcon = Icons.Filled.Favorite,
        inactiveIcon = Icons.Outlined.FavoriteBorder
    )

    data object Wallpapers : Screen(
        route = "wallpapers",
        label = "Wallpapers",
        activeIcon = Icons.Outlined.Wallpaper,
        inactiveIcon = Icons.Outlined.Wallpaper
    )

    data object Settings : Screen(
        route = "settings",
        label = "Settings",
        activeIcon = Icons.Outlined.Settings,
        inactiveIcon = Icons.Outlined.Settings
    )

    companion object {
        val entries = listOf(Home, Collection, Wallpapers, Settings)
    }
}
