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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight Home-only rose petal layer. Geometry is remembered, while one
 * Canvas renders all petals, avoiding one composable per animated petal.
 */
@Composable
fun FallingRosePetals(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "rose-petals")
    val petals = remember {
        List(PETAL_COUNT) { index ->
            RosePetal(
                startX = Random.nextFloat(),
                startY = -0.18f - index * 0.10f,
                duration = 11_000 + Random.nextInt(4_500),
                size = 20f + Random.nextFloat() * 12f,
                alpha = 0.26f + Random.nextFloat() * 0.12f,
                rotationSpeed = (Random.nextFloat() - 0.5f) * 0.8f,
                swayPhase = Random.nextFloat() * 2f * PI.toFloat(),
                swayAmplitude = 0.018f + Random.nextFloat() * 0.035f,
                color = listOf(
                    Color(0xFF9E2438),
                    Color(0xFFC43D55),
                    Color(0xFFE47787)
                ).random()
            )
        }
    }

    val animatedPetals = petals.map { petal ->
        val progress by transition.animateFloat(
            initialValue = petal.startY,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(petal.duration, easing = { it }),
                repeatMode = RepeatMode.Restart
            ),
            label = "petal"
        )
        petal to progress
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        animatedPetals.forEach { (petal, progress) ->
            val normalized = (progress - petal.startY) / (1.12f - petal.startY)
            val sway = sin(normalized * 2f * PI.toFloat() + petal.swayPhase).toFloat() *
                petal.swayAmplitude
            drawRosePetal(
                center = Offset(
                    (petal.startX + sway) * size.width,
                    progress * size.height
                ),
                petal = petal,
                rotation = normalized * petal.rotationSpeed * PI.toFloat()
            )
        }
    }
}

private data class RosePetal(
    val startX: Float,
    val startY: Float,
    val duration: Int,
    val size: Float,
    val alpha: Float,
    val rotationSpeed: Float,
    val swayPhase: Float,
    val swayAmplitude: Float,
    val color: Color
)

private const val PETAL_COUNT = 9

private fun DrawScope.drawRosePetal(
    center: Offset,
    petal: RosePetal,
    rotation: Float
) {
    rotate(
        degrees = rotation * 180f / PI.toFloat(),
        pivot = center
    ) {
        val width = petal.size * 0.42f
        val height = petal.size * 0.88f
        val path = Path().apply {
            // Deliberately elongated, pointed and asymmetrical rose-petal silhouette.
            moveTo(center.x - width * 0.08f, center.y - height)
            cubicTo(
                center.x + width * 0.65f, center.y - height * 0.72f,
                center.x + width, center.y - height * 0.10f,
                center.x + width * 0.42f, center.y + height * 0.52f
            )
            cubicTo(
                center.x + width * 0.12f, center.y + height * 0.88f,
                center.x - width * 0.76f, center.y + height * 0.64f,
                center.x - width * 0.86f, center.y - height * 0.02f
            )
            cubicTo(
                center.x - width * 0.92f, center.y - height * 0.55f,
                center.x - width * 0.42f, center.y - height * 0.86f,
                center.x - width * 0.08f, center.y - height
            )
            close()
        }
        drawPath(path, petal.color.copy(alpha = petal.alpha))
        drawPath(
            path = path,
            color = Color(0xFF5E1021).copy(alpha = petal.alpha * 0.65f),
            style = Stroke(width = 1.1f)
        )
        drawLine(
            color = Color(0xFFFFC5CC).copy(alpha = petal.alpha * 0.35f),
            start = Offset(center.x - width * 0.04f, center.y - height * 0.72f),
            end = Offset(center.x + width * 0.32f, center.y - height * 0.12f),
            strokeWidth = 1.2f
        )
    }
}
