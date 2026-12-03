package com.shadowstudiolabs.valentinecountdown.domain

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.ui.graphics.Color
import com.shadowstudiolabs.valentinecountdown.R

/**
 * Complete visual configuration for each Valentine's Day theme.
 * Every visual property—background image, music, colours, surface tint—is defined here.
 */
object ThemeCatalogue {

    const val DEFAULT_THEME = "crimson_romance"

    data class ThemeConfig(
        val id: String,
        val displayName: String,
        val description: String,
        @DrawableRes val backgroundRes: Int,
        @RawRes val musicRes: Int,
        val primary: Color,
        val secondary: Color,
        val accent: Color,
        val textPrimary: Color,
        val surfaceTint: Color,       // subtle translucent colour for cards/slots
        val typePrimary: Color,
        val typeSecondary: Color,
        val typeSupporting: Color,
        val surfaceAlpha: Float = 0.35f
    )

    val allThemes: List<ThemeConfig> = listOf(
        ThemeConfig(
            id = "crimson_romance",
            displayName = "Crimson Romance",
            description = "Elegant, romantic & passionate",
            backgroundRes = R.drawable.bg_crimson_romance,
            musicRes = R.raw.music_crimson_romance,
            primary = Color(0xFF7B1025),
            secondary = Color(0xFFC62845),
            accent = Color(0xFFD8A64E),
            textPrimary = Color(0xFFFFF0E4),
            surfaceTint = Color(0xFF41101F),
            typePrimary = Color(0xFFE9B65C),
            typeSecondary = Color(0xFFFFF0E6),
            typeSupporting = Color(0xFFD59A9F)
        ),
        ThemeConfig(
            id = "cupids_kingdom",
            displayName = "Cupid's Kingdom",
            description = "Dreamy, magical & soft",
            backgroundRes = R.drawable.bg_cupids_kingdom,
            musicRes = R.raw.music_cupids_kingdom,
            primary = Color(0xFFD98DBD),
            secondary = Color(0xFFF4C4DC),
            accent = Color(0xFFC69B58),
            textPrimary = Color(0xFFFFF9F2),
            surfaceTint = Color(0xFF593A61),
            typePrimary = Color(0xFF7A2E59),
            typeSecondary = Color(0xFFFFF8F5),
            typeSupporting = Color(0xFFE8C7D9)
        ),
        ThemeConfig(
            id = "teddy_love",
            displayName = "Teddy Love",
            description = "Cozy, cute & warm",
            backgroundRes = R.drawable.bg_midnight_love,
            musicRes = R.raw.music_teddy_love,
            primary = Color(0xFF243E78),
            secondary = Color(0xFF8195D0),
            accent = Color(0xFFF4C78B),
            textPrimary = Color(0xFFFFF9F2),
            surfaceTint = Color(0xFF202D55),
            typePrimary = Color(0xFF4A2923),
            typeSecondary = Color(0xFFFFF5E8),
            typeSupporting = Color(0xFFE5C6B5)
        ),
        ThemeConfig(
            id = "midnight_love",
            displayName = "Midnight Love",
            description = "Cinematic, mysterious & luxurious",
            backgroundRes = R.drawable.bg_teddy_love,
            musicRes = R.raw.music_midnight_love,
            primary = Color(0xFF080F2B),
            secondary = Color(0xFF21183B),
            accent = Color(0xFFD6A65D),
            textPrimary = Color(0xFFF8F0E8),
            surfaceTint = Color(0xFF151329),
            typePrimary = Color(0xFFD7DDF7),
            typeSecondary = Color(0xFFFFF9F0),
            typeSupporting = Color(0xFFB6B7D2)
        )
    )

    fun byId(id: String): ThemeConfig = allThemes.firstOrNull { it.id == id } ?: allThemes[0]

    /** Background drawable resource ID for a given theme id. */
    fun backgroundRes(themeId: String): Int = byId(themeId).backgroundRes

    /** Music raw resource ID for a given theme id. */
    fun musicRes(themeId: String): Int = byId(themeId).musicRes

    /** Human-readable name for a theme id. */
    fun nameFor(themeId: String): String = byId(themeId).displayName
}
