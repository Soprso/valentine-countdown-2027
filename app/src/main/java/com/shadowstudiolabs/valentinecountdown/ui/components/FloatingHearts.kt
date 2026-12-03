package com.shadowstudiolabs.valentinecountdown.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.random.Random

/**
 * Gentle floating heart particles that drift upward slowly.
 * Designed to be subtle and non-distracting — they do not cover the countdown.
 */
@Composable
fun FloatingHearts(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hearts")
    val hearts = List(HEART_COUNT) { i ->
        HeartParticle(
            startX = Random.nextFloat(),
            startY = 1.05f + i * 0.04f,
            speed = 0.6f + Random.nextFloat() * 0.4f,
            size = 8f + Random.nextFloat() * 8f,
            alpha = 0.08f + Random.nextFloat() * 0.10f,
            swayPhase = Random.nextFloat() * 2f * Math.PI.toFloat()
        )
    }

    // Precompute animated state for each heart so values are available inside Canvas
    val animatedHearts = hearts.map { heart ->
        val progress by transition.animateFloat(
            initialValue = heart.startY,
            targetValue = -0.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = (heart.speed * 18_000).toInt(), easing = { it }),
                repeatMode = RepeatMode.Restart
            ),
            label = "heart_${heart.startX.toInt()}"
        )
        heart to progress
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        animatedHearts.forEach { (heart, progress) ->
            val sway = (progress - heart.startY) * heart.swayPhase
            val x = heart.startX + sway * 0.03f
            val y = progress

            drawHeart(
                x = x * size.width,
                y = y * size.height,
                size = heart.size,
                alpha = heart.alpha
            )
        }
    }
}

private data class HeartParticle(
    val startX: Float,
    val startY: Float,
    val speed: Float,
    val size: Float,
    val alpha: Float,
    val swayPhase: Float
)

private fun DrawScope.drawHeart(x: Float, y: Float, size: Float, alpha: Float) {
    val color = Color(0xFFE8B4B8).copy(alpha = alpha)
    val path = Path().apply {
        val half = size / 2f
        moveTo(x + half, y + half * 0.3f)
        cubicTo(
            x + half * 0.1f, y - half * 0.4f,
            x - half * 0.7f, y + half * 0.2f,
            x + half, y + half
        )
        cubicTo(
            x + half * 1.7f, y + half * 0.2f,
            x + half * 1.9f, y - half * 0.4f,
            x + half, y + half * 0.3f
        )
        close()
    }
    drawPath(path, color)
}

private const val HEART_COUNT = 8
