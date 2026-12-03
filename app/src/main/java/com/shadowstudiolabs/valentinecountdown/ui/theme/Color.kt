package com.shadowstudiolabs.valentinecountdown.ui.theme

import androidx.compose.ui.graphics.Color
import com.shadowstudiolabs.valentinecountdown.domain.ThemeCatalogue

/**
 * Runtime-resolved colour palette derived from the currently-selected theme.
 * All UI components read from this object so they stay in sync automatically.
 */
object ValentineColors {
    var frameStyle: String = "crimson_romance"
        internal set

    var primary: Color = Color(0xFF7B1025)
        internal set
    var secondary: Color = Color(0xFFC62845)
        internal set
    var accent: Color = Color(0xFFD8A64E)
        internal set
    var textPrimary: Color = Color(0xFFFFF0E4)
        internal set
    var surfaceTint: Color = Color(0xFF41101F)
        internal set
    var typePrimary: Color = Color(0xFFE9B65C)
        internal set
    var typeSecondary: Color = Color(0xFFFFF0E6)
        internal set
    var typeSupporting: Color = Color(0xFFD59A9F)
        internal set

    // Derived translucent surfaces
    val SurfaceCard get() = surfaceTint.copy(alpha = 0.30f)
    val SurfaceCardSolid get() = surfaceTint.copy(alpha = 0.58f)
    val SurfaceSubtle get() = surfaceTint.copy(alpha = 0.18f)
    val NavigationSurface get() = surfaceTint.copy(alpha = 0.86f)
    val Outline get() = accent.copy(alpha = 0.62f)
    val OutlineSoft get() = typeSecondary.copy(alpha = 0.18f)
    val TextSecondary get() = typeSecondary.copy(alpha = 0.9f)
    val TextMuted get() = typeSupporting.copy(alpha = 0.72f)

    /** Rebuild the resolved palette from the given theme id. */
    fun apply(themeId: String) {
        val t = ThemeCatalogue.byId(themeId)
        frameStyle = t.id
        primary = t.primary
        secondary = t.secondary
        accent = t.accent
        textPrimary = t.textPrimary
        surfaceTint = t.surfaceTint
        typePrimary = t.typePrimary
        typeSecondary = t.typeSecondary
        typeSupporting = t.typeSupporting
    }
}
