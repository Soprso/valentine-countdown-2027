package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors

/** Small hand-drawn crown used for premium badges and unlock prompts. */
@Composable
fun CrownIcon(
    modifier: Modifier = Modifier,
    color: Color = ValentineColors.accent
) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val light = lerp(color, Color.White, 0.58f)
        val dark = lerp(color, Color.Black, 0.32f)
        val crown = Path().apply {
            moveTo(w * 0.10f, h * 0.70f)
            lineTo(w * 0.06f, h * 0.25f)
            lineTo(w * 0.32f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.13f)
            lineTo(w * 0.68f, h * 0.46f)
            lineTo(w * 0.94f, h * 0.25f)
            lineTo(w * 0.90f, h * 0.70f)
            close()
        }
        drawPath(
            path = crown,
            brush = Brush.linearGradient(
                colors = listOf(light, color, dark),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )
        drawPath(
            path = crown,
            color = dark.copy(alpha = 0.55f),
            style = Stroke(width = (w * 0.045f).coerceAtLeast(1f))
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.11f, h * 0.74f),
            size = Size(w * 0.78f, h * 0.13f),
            cornerRadius = CornerRadius(w * 0.045f, h * 0.045f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = w * 0.045f,
            center = Offset(w * 0.5f, h * 0.57f)
        )
        drawCircle(
            color = light,
            radius = w * 0.027f,
            center = Offset(w * 0.22f, h * 0.62f)
        )
        drawCircle(
            color = light,
            radius = w * 0.027f,
            center = Offset(w * 0.78f, h * 0.62f)
        )
    }
}

/** Compact dark badge with a gold crown, placed on premium tiles. */
@Composable
fun PremiumCrownBadge(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .background(Color.Black.copy(alpha = 0.52f), CircleShape)
            .border(1.dp, ValentineColors.accent.copy(alpha = 0.82f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        CrownIcon(
            modifier = Modifier.size(size * 0.62f),
            color = ValentineColors.accent
        )
    }
}

/** A small "PREMIUM" pill used in unlock prompts. */
@Composable
fun PremiumLabel(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(Color.Black.copy(alpha = 0.34f), RoundedCornerShape(50))
            .border(1.dp, ValentineColors.accent.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        CrownIcon(
            modifier = Modifier.size(11.dp),
            color = ValentineColors.accent
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "PREMIUM",
            color = ValentineColors.accent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}
