package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.valentinecountdown.navigation.Screen
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography

/**
 * Elegant bottom navigation bar with four evenly distributed items.
 * Hosted exclusively in Scaffold.bottomBar — never at the top.
 * Colours are pulled from the active theme via ValentineColors.
 * Uses navigationBarsPadding() to stay above the Android gesture area.
 */
@Composable
fun BottomNavBar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        ValentineColors.NavigationSurface.copy(alpha = 0.72f),
                        ValentineColors.NavigationSurface
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .border(1.dp, ValentineColors.OutlineSoft, RoundedCornerShape(24.dp))
            .height(68.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavItem(screen = Screen.Home, current = currentScreen, onNavigate = onNavigate, modifier = Modifier.weight(1f))
        NavItem(screen = Screen.Collection, current = currentScreen, onNavigate = onNavigate, modifier = Modifier.weight(1f))
        NavItem(screen = Screen.Wallpapers, current = currentScreen, onNavigate = onNavigate, modifier = Modifier.weight(1f))
        NavItem(screen = Screen.Settings, current = currentScreen, onNavigate = onNavigate, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun NavItem(
    screen: Screen,
    current: Screen,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier
) {
    val selected = screen == current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable { onNavigate(screen) }
            .padding(vertical = 3.dp, horizontal = 3.dp)
    ) {
        Icon(
            imageVector = if (selected) screen.activeIcon else screen.inactiveIcon,
            contentDescription = screen.label,
            tint = if (selected) ValentineColors.accent else ValentineColors.typeSecondary.copy(alpha = 0.88f),
            modifier = Modifier.size(if (selected) 23.dp else 22.dp)
        )
        Text(
            text = screen.label,
            style = ValentineTypography.LabelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) ValentineColors.accent else ValentineColors.typeSecondary.copy(alpha = 0.88f),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}
