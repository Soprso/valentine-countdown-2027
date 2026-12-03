package com.shadowstudiolabs.valentinecountdown.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shadowstudiolabs.valentinecountdown.AppContainer
import com.shadowstudiolabs.valentinecountdown.BuildConfig
import com.shadowstudiolabs.valentinecountdown.R
import com.shadowstudiolabs.valentinecountdown.data.local.AppSettings
import com.shadowstudiolabs.valentinecountdown.domain.ThemeCatalogue
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-featured Settings screen.
 *  - Theme selector with thumbnail cards
 *  - Background music on/off toggle
 *  - About section with app name / developer / version
 *  - Privacy policy link (opens official page in browser)
 *
 * All content is padded by [innerPadding] from Scaffold.
 */
@Composable
fun SettingsScreen(
    container: AppContainer,
    innerPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val settings by container.appDataStore.settings.collectAsStateWithLifecycle(
        initialValue = AppSettings()
    )
    var currentThemeId by remember { mutableStateOf(settings.themeId) }
    val scope = rememberCoroutineScope()

    // Keep local state in sync when settings change externally
    LaunchedEffect(settings.themeId) {
        currentThemeId = settings.themeId
        ValentineColors.apply(currentThemeId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(innerPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))

        // ── Screen title ──
        Text(
            text = "Settings",
            style = ValentineTypography.DisplayLarge.copy(color = ValentineColors.typePrimary),
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(20.dp))

        // ═════════════════════════════════════════════
        // THEME SELECTION
        // ═══════════════════════════════════════════
        SettingsSectionTitle("Appearance")
        Spacer(Modifier.height(10.dp))

        ThemePickerGrid(
            selectedId = currentThemeId,
            onSelect = { newId ->
                currentThemeId = newId
                ValentineColors.apply(newId)
                container.audioManager.setTheme(newId)
                scope.launch {
                    container.appDataStore.setThemeId(newId)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(24.dp))

        // ════════════════════════════════════════════
        // MUSIC TOGGLE
        // ════════════════════════════════════════════
        SettingsSectionTitle("Audio")
        Spacer(Modifier.height(10.dp))

        MusicToggleRow(
            enabled = settings.musicEnabled,
            onToggle = { enabled ->
                scope.launch {
                    container.appDataStore.setMusicEnabled(enabled)
                }
            }
        )

        Spacer(Modifier.height(24.dp))

        // ════════════════════════════════════════════
        // ABOUT
        // ════════════════════════════════════════════
        SettingsSectionTitle("About")
        Spacer(Modifier.height(10.dp))

        AboutCard(container = container)

        Spacer(Modifier.height(24.dp))

        // ════════════════════════════════════════════
        // PRIVACY POLICY
        // ════════════════════════════════════════════
        SettingsSectionTitle("Legal")
        Spacer(Modifier.height(10.dp))

        PrivacyPolicyRow()

        // ════════════════════════════════════════════
        // DEVELOPER / TESTING (debug builds only)
        // ════════════════════════════════════════════
        if (BuildConfig.DEBUG) {
            Spacer(Modifier.height(24.dp))
            SettingsSectionTitle("Developer")
            Spacer(Modifier.height(10.dp))
            DailyGiftTestRow(onClick = { container.dailyGift.openTest() })
        }

        // Bottom spacer for scroll area
        Spacer(Modifier.height(24.dp))
    }
}

// ──────────────────────────────────────────────
// Theme Picker Grid
// ──────────────────────────────────────────────

@Composable
private fun ThemePickerGrid(
    selectedId: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val themes = ThemeCatalogue.allThemes
    // 2 columns — each card gets weight(1f) for equal width
    themes.chunked(2).forEach { rowThemes ->
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
        ) {
            rowThemes.forEach { theme ->
                ThemeCard(
                    theme = theme,
                    isSelected = theme.id == selectedId,
                    onClick = { onSelect(theme.id) }
                )
            }
            // Fill remaining spots if odd number of themes
            repeat(2 - rowThemes.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun RowScope.ThemeCard(
    theme: ThemeCatalogue.ThemeConfig,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(110.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ValentineColors.SurfaceCardSolid)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) ValentineColors.typePrimary else Color.White.copy(alpha = 0.15f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.BottomEnd
    ) {
        // Thumbnail image — original colours show through a dark overlay below
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(theme.backgroundRes),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Crop
            )
            // Semi-transparent dark overlay for readability of the label strip
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(16.dp))
            )
        }

        // Theme name at bottom
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
        ) {
            Text(
                text = theme.displayName,
                style = ValentineTypography.LabelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1
            )
        }

        // Selected indicator
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = "Selected",
                tint = ValentineColors.typePrimary,
                modifier = Modifier
                    .size(24.dp)
                    .padding(6.dp)
                    .align(Alignment.TopEnd)
            )
        }
    }
}

// ──────────────────────────────────────────────
// Music Toggle Row
// ──────────────────────────────────────────────

@Composable
private fun MusicToggleRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ValentineColors.SurfaceCardSolid)
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(
            imageVector = if (enabled) Icons.Default.MusicNote else Icons.Default.VolumeOff,
            contentDescription = null,
            tint = if (enabled) ValentineColors.typePrimary else ValentineColors.TextMuted,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Background Music",
                style = ValentineTypography.SectionHeading.copy(color = ValentineColors.typeSecondary),
                fontSize = 14.sp
            )
            Text(
                text = if (enabled) "Playing" else "Paused",
                style = ValentineTypography.BodyRegular.copy(color = ValentineColors.TextSecondary),
                fontSize = 11.sp
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ValentineColors.typePrimary,
                checkedTrackColor = ValentineColors.primary.copy(alpha = 0.5f),
                uncheckedThumbColor = ValentineColors.TextMuted,
                uncheckedTrackColor = ValentineColors.surfaceTint.copy(alpha = 0.5f)
            )
        )
    }
}

// ──────────────────────────────────────────────
// About Card
// ──────────────────────────────────────────────

@Composable
private fun AboutCard(container: AppContainer) {
    val versionName = try {
        container.application.packageManager
            .getPackageInfo(container.application.packageName, 0)
            .versionName ?: "—"
    } catch (_: Exception) { "—" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ValentineColors.SurfaceCardSolid)
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        // Logo + app name row
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size(42.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Valentine's Countdown",
                    style = ValentineTypography.SectionHeading.copy(color = ValentineColors.typeSecondary),
                    fontSize = 16.sp
                )
                Text(
                    text = "by Shadow Studio Labs  ·  v$versionName",
                    style = ValentineTypography.BodyRegular.copy(color = ValentineColors.TextSecondary),
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ──────────────────────────────────────────────
// Privacy Policy Row
// ──────────────────────────────────────────────

private const val PRIVACY_POLICY_URL =
    "https://shadow-studio-labs.netlify.app/privacy/valentine-countdown"

@Composable
private fun PrivacyPolicyRow() {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ValentineColors.SurfaceCardSolid)
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            .clickable {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL))
                runCatching { context.startActivity(intent) }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PrivacyTip,
                contentDescription = null,
                tint = ValentineColors.typePrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Privacy Policy",
                style = ValentineTypography.BodyRegular.copy(color = ValentineColors.typeSecondary),
                fontSize = 14.sp
            )
        }
    }
}

// ──────────────────────────────────────────────
// Developer testing row (debug only)
// ──────────────────────────────────────────────

@Composable
private fun DailyGiftTestRow(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ValentineColors.SurfaceCardSolid)
            .border(
                1.dp,
                ValentineColors.accent.copy(alpha = 0.45f),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(
                    ValentineColors.accent.copy(alpha = 0.18f),
                    RoundedCornerShape(11.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CardGiftcard,
                contentDescription = null,
                tint = ValentineColors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "TEST DAILY GIFT POPUP",
                style = ValentineTypography.LabelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = ValentineColors.accent
            )
            Text(
                text = "Preview only · never changes your progress",
                style = ValentineTypography.BodyRegular.copy(
                    fontSize = 11.sp,
                    color = ValentineColors.typeSupporting
                ),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

// ──────────────────────────────────────────────
// Shared helpers
// ──────────────────────────────────────────────

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        style = ValentineTypography.LabelSmall.copy(
            color = ValentineColors.typePrimary,
            letterSpacing = 2.5.sp
        ),
        modifier = Modifier.padding(horizontal = 20.dp)
    )
}
