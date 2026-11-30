package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FlipOrange
import com.example.ui.theme.FlipPink
import com.example.ui.theme.FlipPurple
import com.example.ui.theme.FlipTeal
import com.example.ui.theme.GoldStar
import com.example.ui.theme.UnoBlue
import com.example.ui.theme.UnoGreen
import com.example.ui.theme.UnoRed
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val startX: Float,
    val startY: Float,
    val speed: Float,
    val swayAmp: Float,
    val sizeDp: Float,
    val color: Color,
    val rotSpeed: Float
)

@Composable
fun ConfettiOverlay(modifier: Modifier = Modifier) {
    val palette = listOf(UnoRed, GoldStar, UnoGreen, UnoBlue, FlipPink, FlipTeal, FlipOrange, FlipPurple)
    val pieces = remember {
        val rng = Random(42)
        List(55) {
            ConfettiPiece(
                startX = rng.nextFloat(),
                startY = rng.nextFloat(),
                speed = 0.6f + rng.nextFloat() * 0.9f,
                swayAmp = 14f + rng.nextFloat() * 24f,
                sizeDp = 7f + rng.nextFloat() * 8f,
                color = palette[rng.nextInt(palette.size)],
                rotSpeed = (rng.nextFloat() - 0.5f) * 360f
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_progress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        for (p in pieces) {
            val yFrac = (p.startY + progress * p.speed) % 1f
            val y = yFrac * size.height
            val x = p.startX * size.width + sin(progress * 6.283f * p.speed + p.startX * 10f) * p.swayAmp
            val px = p.sizeDp.dp.toPx()
            rotate(degrees = progress * p.rotSpeed, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = 0.9f),
                    topLeft = Offset(x - px / 2f, y - px * 0.35f),
                    size = Size(px, px * 0.65f)
                )
            }
        }
    }
}
