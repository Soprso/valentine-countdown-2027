package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shadowstudiolabs.valentinecountdown.domain.CountdownState
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineColors
import com.shadowstudiolabs.valentinecountdown.ui.theme.ValentineTypography

/**
 * Premium countdown display with four glass-effect slots: Days · Hours · Minutes · Seconds.
 * On Valentine's Day (Feb 14) it shows a celebration message instead.
 *
 * All four units use identical fixed widths so every box is the same size
 * regardless of label length. The complete group is centered on screen.
 */
@Composable
fun CountdownDisplay(state: CountdownState) {
    when (state) {
        is CountdownState.Celebrating -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Valentine's Day",
                    style = ValentineTypography.DisplayLarge,
                    color = ValentineColors.typePrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "is Here! ❤️",
                    style = ValentineTypography.SectionHeading,
                    color = ValentineColors.typeSecondary.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
            }
        }

        is CountdownState.Counting -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Four identical-width boxes — centered as a group
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        CountSlot(label = "DAYS", value = state.days.toString())
                        CountSlot(label = "HOURS", value = state.hours.toString())
                        CountSlot(label = "MINUTES", value = state.minutes.toString())
                        CountSlot(label = "SECONDS", value = state.seconds.toString())
                    }
                }

                // Subtle divider
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun CountSlot(label: String, value: String) {
    // Subtle scale flash when the number changes
    val scale = remember { Animatable(1f) }
    LaunchedEffect(value) {
        scale.animateTo(1.06f, animationSpec = tween(100))
        scale.animateTo(1f, animationSpec = tween(200))
    }
    val shineTransition = rememberInfiniteTransition(label = "countdownShine")
    val shinePosition = shineTransition.animateFloat(
        initialValue = -1.4f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shinePosition"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .height(88.dp)
            .clip(RoundedCornerShape(16.dp))
            .drawBehind {
                val frameColors = when (ValentineColors.frameStyle) {
                    "cupids_kingdom" -> listOf(
                        Color(0xFFB52C4B), Color(0xFFFFF7EF),
                        Color(0xFFB52C4B), Color(0xFFFFF7EF),
                        Color(0xFFB52C4B)
                    )
                    "teddy_love" -> listOf(
                        Color(0xFFC75A63), Color(0xFFFFF2DE),
                        Color(0xFFC75A63), Color(0xFFFFF2DE),
                        Color(0xFFC75A63)
                    )
                    "midnight_love" -> listOf(
                        Color(0xFF8E5B1D), Color(0xFFFFE5A6),
                        Color(0xFFC58A35), Color(0xFFFFF0C2),
                        Color(0xFF8E5B1D)
                    )
                    else -> listOf(
                        Color(0xFF3A1713), Color(0xFF8B442D),
                        Color(0xFF4B2118), Color(0xFFB66A43),
                        Color(0xFF32110F)
                    )
                }
                val frameBrush = when (ValentineColors.frameStyle) {
                    "cupids_kingdom" -> Brush.sweepGradient(
                        0f to frameColors[0], 0.16f to frameColors[0],
                        0.16f to frameColors[1], 0.33f to frameColors[1],
                        0.33f to frameColors[2], 0.50f to frameColors[2],
                        0.50f to frameColors[3], 0.67f to frameColors[3],
                        0.67f to frameColors[4], 0.84f to frameColors[4],
                        0.84f to frameColors[0], 1f to frameColors[0]
                    )
                    "teddy_love" -> Brush.sweepGradient(
                        0f to frameColors[0], 0.16f to frameColors[0],
                        0.16f to frameColors[1], 0.33f to frameColors[1],
                        0.33f to frameColors[2], 0.50f to frameColors[2],
                        0.50f to frameColors[3], 0.67f to frameColors[3],
                        0.67f to frameColors[4], 0.84f to frameColors[4],
                        0.84f to frameColors[0], 1f to frameColors[0]
                    )
                    else -> Brush.linearGradient(frameColors)
                }
                drawRoundRect(
                    brush = frameBrush,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 8.dp.toPx())
                )
                drawRoundRect(
                    color = ValentineColors.OutlineSoft,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )
                // A narrow moving diagonal reflection keeps the frame alive without flashing.
                val shineColor = when (ValentineColors.frameStyle) {
                    "cupids_kingdom" -> Color.White.copy(alpha = 0.34f)
                    "teddy_love" -> Color(0xFFFFE2D2).copy(alpha = 0.30f)
                    else -> Color(0xFFFFE0A0).copy(alpha = 0.32f)
                }
                val x = size.width * shinePosition.value
                drawLine(
                    color = shineColor,
                    start = androidx.compose.ui.geometry.Offset(x + size.height, 0f),
                    end = androidx.compose.ui.geometry.Offset(x - size.height, size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }
            .padding(3.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ValentineColors.SurfaceCardSolid.copy(alpha = 0.92f),
                            ValentineColors.surfaceTint.copy(alpha = 0.72f)
                        )
                    )
                )
                .border(1.dp, ValentineColors.OutlineSoft, RoundedCornerShape(13.dp))
                .drawBehind {
                    val surfaceShine = when (ValentineColors.frameStyle) {
                        "cupids_kingdom" -> Color.White.copy(alpha = 0.11f)
                        "teddy_love" -> Color(0xFFFFE2D2).copy(alpha = 0.10f)
                        else -> Color(0xFFFFE0A0).copy(alpha = 0.10f)
                    }
                    val x = size.width * shinePosition.value
                    drawLine(
                        color = surfaceShine,
                        start = androidx.compose.ui.geometry.Offset(x + size.height, 0f),
                        end = androidx.compose.ui.geometry.Offset(x - size.height, size.height),
                        strokeWidth = 12.dp.toPx()
                    )
                }
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value.padStart(2, '0'),
                style = ValentineTypography.CountValue,
                color = ValentineColors.typeSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = ValentineTypography.CountLabel.copy(
                    fontSize = 8.sp,
                    letterSpacing = 1.2.sp
                ),
                color = ValentineColors.typeSupporting,
                textAlign = TextAlign.Center
            )
        }
    }
}
