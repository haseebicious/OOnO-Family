package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.FlipOrange
import com.example.ui.theme.FlipPink
import com.example.ui.theme.FlipPurple
import com.example.ui.theme.FlipTeal
import com.example.ui.theme.UnoBlue
import com.example.ui.theme.UnoGreen
import com.example.ui.theme.UnoRed
import com.example.ui.theme.UnoYellow

data class AvatarMeta(
    val id: Int,
    val label: String,
    val bgStart: Color,
    val bgEnd: Color
)

object AvatarCatalog {
    val all = listOf(
        AvatarMeta(0, "Panda", Color(0xFF42A5F5), Color(0xFF1565C0)),
        AvatarMeta(1, "Fox", Color(0xFFFF9800), Color(0xFFE65100)),
        AvatarMeta(2, "Dino", Color(0xFF66BB6A), Color(0xFF2E7D32)),
        AvatarMeta(3, "Cat", Color(0xFFEC407A), Color(0xFFAD1457)),
        AvatarMeta(4, "Owl", Color(0xFFAB47BC), Color(0xFF6A1B9A)),
        AvatarMeta(5, "Bunny", Color(0xFF26C6DA), Color(0xFF00838F)),
        AvatarMeta(6, "Lion", Color(0xFFFFCA28), Color(0xFFFF8F00)),
        AvatarMeta(7, "Rocket", Color(0xFF5C6BC0), Color(0xFF283593))
    )

    fun byId(id: Int): AvatarMeta = all[Math.floorMod(id, all.size)]
}

@Composable
fun AvatarBadge(
    avatarId: Int,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
    ringColor: Color = Color.White,
    ringWidth: Dp = 2.5.dp
) {
    val meta = AvatarCatalog.byId(avatarId)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(meta.bgStart, meta.bgEnd)))
            .border(ringWidth, ringColor, CircleShape)
            .semantics { contentDescription = "${meta.label} avatar" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.78f)) {
            when (meta.id) {
                0 -> drawPanda()
                1 -> drawFox()
                2 -> drawDino()
                3 -> drawCat()
                4 -> drawOwl()
                5 -> drawBunny()
                6 -> drawLion()
                else -> drawRocket()
            }
        }
    }
}

private fun DrawScope.drawPanda() {
    val w = size.width
    val h = size.height
    val dark = Color(0xFF23273A)
    // Ears
    drawCircle(dark, radius = w * 0.16f, center = Offset(w * 0.24f, h * 0.26f))
    drawCircle(dark, radius = w * 0.16f, center = Offset(w * 0.76f, h * 0.26f))
    // Head
    drawCircle(Color.White, radius = w * 0.36f, center = Offset(w * 0.5f, h * 0.54f))
    // Eye patches
    drawOval(dark, topLeft = Offset(w * 0.25f, h * 0.40f), size = Size(w * 0.19f, h * 0.22f))
    drawOval(dark, topLeft = Offset(w * 0.56f, h * 0.40f), size = Size(w * 0.19f, h * 0.22f))
    // Eyes
    drawCircle(Color.White, radius = w * 0.045f, center = Offset(w * 0.35f, h * 0.49f))
    drawCircle(Color.White, radius = w * 0.045f, center = Offset(w * 0.65f, h * 0.49f))
    // Nose & cheeks
    drawOval(dark, topLeft = Offset(w * 0.44f, h * 0.58f), size = Size(w * 0.12f, h * 0.08f))
    drawCircle(Color(0xFFFF8A80), radius = w * 0.055f, center = Offset(w * 0.26f, h * 0.64f))
    drawCircle(Color(0xFFFF8A80), radius = w * 0.055f, center = Offset(w * 0.74f, h * 0.64f))
}

private fun DrawScope.drawFox() {
    val w = size.width
    val h = size.height
    val fur = Color(0xFFFF7043)
    val dark = Color(0xFF262335)
    // Pointy ears
    val leftEar = Path().apply {
        moveTo(w * 0.18f, h * 0.48f)
        lineTo(w * 0.22f, h * 0.15f)
        lineTo(w * 0.44f, h * 0.34f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(w * 0.82f, h * 0.48f)
        lineTo(w * 0.78f, h * 0.15f)
        lineTo(w * 0.56f, h * 0.34f)
        close()
    }
    drawPath(leftEar, fur)
    drawPath(rightEar, fur)
    // Face
    val face = Path().apply {
        moveTo(w * 0.16f, h * 0.46f)
        quadraticTo(w * 0.5f, h * 0.22f, w * 0.84f, h * 0.46f)
        lineTo(w * 0.5f, h * 0.86f)
        close()
    }
    drawPath(face, fur)
    // White cheeks
    val snout = Path().apply {
        moveTo(w * 0.24f, h * 0.56f)
        lineTo(w * 0.5f, h * 0.86f)
        lineTo(w * 0.76f, h * 0.56f)
        quadraticTo(w * 0.5f, h * 0.64f, w * 0.24f, h * 0.56f)
        close()
    }
    drawPath(snout, Color.White)
    drawCircle(dark, radius = w * 0.05f, center = Offset(w * 0.37f, h * 0.50f))
    drawCircle(dark, radius = w * 0.05f, center = Offset(w * 0.63f, h * 0.50f))
    drawCircle(dark, radius = w * 0.06f, center = Offset(w * 0.5f, h * 0.76f))
}

private fun DrawScope.drawDino() {
    val w = size.width
    val h = size.height
    val green = Color(0xFF9CCC65)
    val spike = UnoYellow
    val dark = Color(0xFF1F2B1D)
    // Spikes
    drawCircle(spike, radius = w * 0.08f, center = Offset(w * 0.36f, h * 0.22f))
    drawCircle(spike, radius = w * 0.09f, center = Offset(w * 0.50f, h * 0.18f))
    drawCircle(spike, radius = w * 0.08f, center = Offset(w * 0.64f, h * 0.22f))
    // Head
    drawRoundRect(
        color = green,
        topLeft = Offset(w * 0.18f, h * 0.25f),
        size = Size(w * 0.64f, h * 0.58f),
        cornerRadius = CornerRadius(w * 0.26f, w * 0.26f)
    )
    // Belly/Jaw
    drawOval(Color(0xFFDCEDC8), topLeft = Offset(w * 0.28f, h * 0.62f), size = Size(w * 0.44f, h * 0.20f))
    // Eyes
    drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.36f, h * 0.46f))
    drawCircle(Color.White, radius = w * 0.09f, center = Offset(w * 0.64f, h * 0.46f))
    drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.37f, h * 0.46f))
    drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.65f, h * 0.46f))
    // Smile
    drawArc(
        color = dark,
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(w * 0.36f, h * 0.56f),
        size = Size(w * 0.28f, h * 0.16f),
        style = Stroke(width = w * 0.045f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawCat() {
    val w = size.width
    val h = size.height
    val cream = Color(0xFFFFF3E0)
    val dark = Color(0xFF3E2723)
    val leftEar = Path().apply {
        moveTo(w * 0.22f, h * 0.45f)
        lineTo(w * 0.20f, h * 0.16f)
        lineTo(w * 0.44f, h * 0.32f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(w * 0.78f, h * 0.45f)
        lineTo(w * 0.80f, h * 0.16f)
        lineTo(w * 0.56f, h * 0.32f)
        close()
    }
    drawPath(leftEar, cream)
    drawPath(rightEar, cream)
    drawCircle(cream, radius = w * 0.34f, center = Offset(w * 0.5f, h * 0.56f))
    drawCircle(dark, radius = w * 0.05f, center = Offset(w * 0.37f, h * 0.52f))
    drawCircle(dark, radius = w * 0.05f, center = Offset(w * 0.63f, h * 0.52f))
    // Pink nose
    drawCircle(FlipPink, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.61f))
    // Whiskers
    val sw = w * 0.03f
    drawLine(dark, Offset(w * 0.16f, h * 0.58f), Offset(w * 0.32f, h * 0.60f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(dark, Offset(w * 0.17f, h * 0.67f), Offset(w * 0.32f, h * 0.65f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(dark, Offset(w * 0.84f, h * 0.58f), Offset(w * 0.68f, h * 0.60f), strokeWidth = sw, cap = StrokeCap.Round)
    drawLine(dark, Offset(w * 0.83f, h * 0.67f), Offset(w * 0.68f, h * 0.65f), strokeWidth = sw, cap = StrokeCap.Round)
}

private fun DrawScope.drawOwl() {
    val w = size.width
    val h = size.height
    val body = Color(0xFFD1C4E9)
    val dark = Color(0xFF281A45)
    drawOval(body, topLeft = Offset(w * 0.18f, h * 0.22f), size = Size(w * 0.64f, h * 0.64f))
    // Big spectacles
    drawCircle(Color.White, radius = w * 0.17f, center = Offset(w * 0.36f, h * 0.48f))
    drawCircle(Color.White, radius = w * 0.17f, center = Offset(w * 0.64f, h * 0.48f))
    drawCircle(dark, radius = w * 0.08f, center = Offset(w * 0.37f, h * 0.48f))
    drawCircle(dark, radius = w * 0.08f, center = Offset(w * 0.63f, h * 0.48f))
    drawCircle(Color.White, radius = w * 0.03f, center = Offset(w * 0.39f, h * 0.45f))
    drawCircle(Color.White, radius = w * 0.03f, center = Offset(w * 0.65f, h * 0.45f))
    // Beak
    val beak = Path().apply {
        moveTo(w * 0.43f, h * 0.58f)
        lineTo(w * 0.57f, h * 0.58f)
        lineTo(w * 0.50f, h * 0.72f)
        close()
    }
    drawPath(beak, FlipOrange)
}

private fun DrawScope.drawBunny() {
    val w = size.width
    val h = size.height
    val white = Color.White
    val pink = Color(0xFFFF80AB)
    val dark = Color(0xFF263238)
    // Tall ears
    drawOval(white, topLeft = Offset(w * 0.24f, h * 0.06f), size = Size(w * 0.20f, h * 0.48f))
    drawOval(white, topLeft = Offset(w * 0.56f, h * 0.06f), size = Size(w * 0.20f, h * 0.48f))
    drawOval(pink, topLeft = Offset(w * 0.29f, h * 0.13f), size = Size(w * 0.10f, h * 0.32f))
    drawOval(pink, topLeft = Offset(w * 0.61f, h * 0.13f), size = Size(w * 0.10f, h * 0.32f))
    // Head
    drawCircle(white, radius = w * 0.32f, center = Offset(w * 0.5f, h * 0.62f))
    drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.38f, h * 0.58f))
    drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.62f, h * 0.58f))
    drawCircle(pink, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.67f))
}

private fun DrawScope.drawLion() {
    val w = size.width
    val h = size.height
    val mane = Color(0xFFD84315)
    val face = Color(0xFFFFE082)
    val dark = Color(0xFF3E2723)
    // Mane petals
    for (i in 0 until 10) {
        val angle = (i * 36.0) * Math.PI / 180.0
        val cx = w * 0.5f + (w * 0.31f * kotlin.math.cos(angle)).toFloat()
        val cy = h * 0.52f + (h * 0.31f * kotlin.math.sin(angle)).toFloat()
        drawCircle(mane, radius = w * 0.14f, center = Offset(cx, cy))
    }
    drawCircle(face, radius = w * 0.30f, center = Offset(w * 0.5f, h * 0.52f))
    drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.39f, h * 0.48f))
    drawCircle(dark, radius = w * 0.045f, center = Offset(w * 0.61f, h * 0.48f))
    drawOval(dark, topLeft = Offset(w * 0.44f, h * 0.56f), size = Size(w * 0.12f, h * 0.08f))
}

private fun DrawScope.drawRocket() {
    val w = size.width
    val h = size.height
    // Flame
    val flame = Path().apply {
        moveTo(w * 0.38f, h * 0.72f)
        lineTo(w * 0.50f, h * 0.94f)
        lineTo(w * 0.62f, h * 0.72f)
        close()
    }
    drawPath(flame, UnoYellow)
    // Fins
    val leftFin = Path().apply {
        moveTo(w * 0.34f, h * 0.54f)
        lineTo(w * 0.18f, h * 0.78f)
        lineTo(w * 0.36f, h * 0.72f)
        close()
    }
    val rightFin = Path().apply {
        moveTo(w * 0.66f, h * 0.54f)
        lineTo(w * 0.82f, h * 0.78f)
        lineTo(w * 0.64f, h * 0.72f)
        close()
    }
    drawPath(leftFin, UnoRed)
    drawPath(rightFin, UnoRed)
    // Body
    val body = Path().apply {
        moveTo(w * 0.50f, h * 0.12f)
        quadraticTo(w * 0.72f, h * 0.34f, w * 0.66f, h * 0.74f)
        lineTo(w * 0.34f, h * 0.74f)
        quadraticTo(w * 0.28f, h * 0.34f, w * 0.50f, h * 0.12f)
        close()
    }
    drawPath(body, Color.White)
    // Window
    drawCircle(FlipTeal, radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.44f))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = w * 0.035f, center = Offset(w * 0.47f, h * 0.41f))
}
