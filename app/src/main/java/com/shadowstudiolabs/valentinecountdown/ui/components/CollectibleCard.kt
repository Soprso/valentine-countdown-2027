package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.shadowstudiolabs.valentinecountdown.domain.CardRarity
import com.shadowstudiolabs.valentinecountdown.domain.CollectibleCard

@Composable
fun CollectibleCard(
    card: CollectibleCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: Boolean = false,
    showBadge: Boolean = true
) {
    val radius = if (preview) 22.dp else 14.dp
    val badgeColors = card.rarity.badgeColors()
    val frameScale = when (card.rarity) {
        CardRarity.LEGENDARY -> 1.10f
        CardRarity.MYTHIC -> 1.05f
        else -> 1f
    }
    val hasSunburst = card.rarity == CardRarity.LEGENDARY ||
        card.rarity == CardRarity.MYTHIC
    val rockPhase = ((card.id.hashCode() and 0x7fffffff) % 360).toFloat()
    val rockTransition = rememberInfiniteTransition(label = "cardRock-${card.id}")
    val rockAngle = rockTransition.animateFloat(
        initialValue = rockPhase,
        targetValue = rockPhase + 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cardRockPhase"
    )
    val rockingDegrees = kotlin.math.sin(
        Math.toRadians(rockAngle.value.toDouble())
    ).toFloat() * 1.5f

    Box(modifier = modifier) {
        if (hasSunburst) {
            SunburstRays(
                rarity = card.rarity,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Inset only the animated rarities so the rays can visibly bleed
        // around the complete stationary card silhouette.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (hasSunburst) if (preview) 10.dp else 7.dp else 0.dp)
                .clip(RoundedCornerShape(radius))
                .graphicsLayer { rotationZ = rockingDegrees }
                .clickable(onClick = onClick)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(radius))
                    .background(Color.Black.copy(alpha = 0.12f))
            ) {
                AsyncImage(
                    model = androidx.compose.ui.platform.LocalContext.current.cardImageRequest(card),
                    contentDescription = card.displayName,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }

            AsyncImage(
                model = "file:///android_asset/${card.rarity.frameAssetPath}",
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(frameScale)
            )

            if (showBadge) {
                Text(
                    text = card.rarity.displayName.uppercase(),
                    color = Color.White,
                    fontSize = if (preview) 10.sp else 7.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(if (preview) 14.dp else 9.dp)
                        .background(
                            Brush.linearGradient(badgeColors),
                            RoundedCornerShape(4.dp)
                        )
                        .border(
                            0.7.dp,
                            badgeColors.last().copy(alpha = 0.82f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Broad filled sunbeams. Each ray is built from three nested tapered wedges:
 * a wide feathered base, a brighter middle, and a restrained luminous core.
 * This keeps the effect reading as sunlight rather than spokes or outlines.
 */
@Composable
private fun SunburstRays(
    rarity: CardRarity,
    modifier: Modifier
) {
    val transition = rememberInfiniteTransition(label = "sunburst-${rarity.name}")
    val rotation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunburstRotation"
    )
    val mythic = rarity == CardRarity.MYTHIC
    val longRay = if (mythic) Color(0xFF8E42E8) else Color(0xFFFFB52E)
    val shortRay = if (mythic) Color(0xFFC77BFF) else Color(0xFFFFD979)
    val coreRay = if (mythic) Color(0xFFF0C7FF) else Color(0xFFFFF0B0)

    Canvas(modifier) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val radius = kotlin.math.hypot(size.width, size.height) * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                0f to coreRay.copy(alpha = 0.30f),
                0.45f to longRay.copy(alpha = 0.12f),
                1f to Color.Transparent
            ),
            radius = radius * 0.24f,
            center = center
        )
        rotate(rotation.value, center) {
            repeat(32) { index ->
                val angle = index * (360f / 32f)
                val isLong = index % 2 == 0
                val beamLength = radius * if (isLong) 1f else 0.72f
                val radians = Math.toRadians(angle.toDouble()).toFloat()
                val startRadius = radius * 0.035f

                fun wedge(halfWidthDegrees: Float): Path {
                    val halfWidth = Math.toRadians(halfWidthDegrees.toDouble()).toFloat()
                    val leftAngle = radians - halfWidth
                    val rightAngle = radians + halfWidth
                    return Path().apply {
                        moveTo(
                            center.x + kotlin.math.cos(leftAngle) * startRadius,
                            center.y + kotlin.math.sin(leftAngle) * startRadius
                        )
                        lineTo(
                            center.x + kotlin.math.cos(radians) * beamLength,
                            center.y + kotlin.math.sin(radians) * beamLength
                        )
                        lineTo(
                            center.x + kotlin.math.cos(rightAngle) * startRadius,
                            center.y + kotlin.math.sin(rightAngle) * startRadius
                        )
                        close()
                    }
                }

                val ray = if (isLong) longRay else shortRay
                drawPath(wedge(if (isLong) 14f else 10f), ray.copy(alpha = 0.07f))
                drawPath(wedge(if (isLong) 9f else 6.5f), ray.copy(alpha = 0.13f))
                drawPath(
                    wedge(if (isLong) 5f else 3.5f),
                    coreRay.copy(alpha = if (index % 4 == 0) 0.22f else 0.13f)
                )
            }
        }
    }
}

private fun CardRarity.badgeColors(): List<Color> = when (this) {
    CardRarity.STANDARD -> listOf(Color(0xFF8D7E8D), Color(0xFFE6A7B9))
    CardRarity.RARE -> listOf(Color(0xFF173B87), Color(0xFF8DC8FF))
    CardRarity.EPIC -> listOf(Color(0xFF482078), Color(0xFF9B5BDB))
    CardRarity.LEGENDARY -> listOf(Color(0xFF80500E), Color(0xFFFFD76A))
    CardRarity.MYTHIC -> listOf(Color(0xFF4E216F), Color(0xFFD56AFF))
}

private fun android.content.Context.cardImageRequest(
    card: CollectibleCard
) = coil.request.ImageRequest.Builder(this)
    .data("file:///android_asset/${card.assetPath}")
    .memoryCacheKey("card-${card.assetPath}-${card.assetSignature}")
    .diskCacheKey("card-${card.assetPath}-${card.assetSignature}")
    .build()
