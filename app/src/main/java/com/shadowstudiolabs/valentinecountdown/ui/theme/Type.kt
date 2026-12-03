package com.shadowstudiolabs.valentinecountdown.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.valentinecountdown.R

/** One consistent, elegant Valentine's typeface, bundled for offline use. */
private val loraFont = FontFamily(
    Font(R.font.lora_variable, FontWeight.Normal),
    Font(R.font.lora_variable, FontWeight.Medium),
    Font(R.font.lora_variable, FontWeight.SemiBold),
    Font(R.font.lora_variable, FontWeight.Bold)
)

object ValentineTypography {

    // ── Heading styles (theme-aware colours are applied at call sites) ──
    val DisplayLarge = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        letterSpacing = 0.8.sp
    )

    val SectionHeading = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        letterSpacing = 2.0.sp
    )

    val Subtitle = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 1.0.sp
    )

    // ── Body / supporting text ──
    val BodyRegular = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp
    )

    val LabelSmall = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 1.5.sp
    )

    // ── Countdown numerals ──
    val CountValue = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Bold,
        fontSize = 38.sp,
        letterSpacing = -1.0.sp
    )

    val CountLabel = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 2.0.sp
    )

    // ── Branding ──
    val Brand = TextStyle(
        fontFamily = loraFont,
        fontWeight = FontWeight.Light,
        fontSize = 9.sp,
        letterSpacing = 1.0.sp
    )

    val Material = Typography(
        displayLarge = DisplayLarge,
        headlineLarge = SectionHeading,
        bodyLarge = BodyRegular,
        labelSmall = LabelSmall
    )
}
