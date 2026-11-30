package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.CardColor
import com.example.game.CardFace
import com.example.game.CardSide
import com.example.game.CardValue
import com.example.game.GameMode
import com.example.ui.theme.CardDarkBorder
import com.example.ui.theme.CardLightBorder
import com.example.ui.theme.FlipOrange
import com.example.ui.theme.FlipOrangeDark
import com.example.ui.theme.FlipPink
import com.example.ui.theme.FlipPinkDark
import com.example.ui.theme.FlipPurple
import com.example.ui.theme.FlipPurpleDark
import com.example.ui.theme.FlipTeal
import com.example.ui.theme.FlipTealDark
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldStar
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.UnoBlue
import com.example.ui.theme.UnoBlueDark
import com.example.ui.theme.UnoGreen
import com.example.ui.theme.UnoGreenDark
import com.example.ui.theme.UnoRed
import com.example.ui.theme.UnoRedDark
import com.example.ui.theme.UnoYellow
import com.example.ui.theme.UnoYellowDark
import com.example.ui.theme.WildCharcoal
import com.example.ui.theme.WildObsidian

fun cardColorPair(color: CardColor, side: CardSide): Pair<Color, Color> = when (color) {
    CardColor.RED -> UnoRed to UnoRedDark
    CardColor.YELLOW -> UnoYellow to UnoYellowDark
    CardColor.GREEN -> UnoGreen to UnoGreenDark
    CardColor.BLUE -> UnoBlue to UnoBlueDark
    CardColor.PINK -> FlipPink to FlipPinkDark
    CardColor.TEAL -> FlipTeal to FlipTealDark
    CardColor.ORANGE -> FlipOrange to FlipOrangeDark
    CardColor.PURPLE -> FlipPurple to FlipPurpleDark
    CardColor.WILD -> if (side == CardSide.DARK) WildObsidian to Color(0xFF28194E) else WildCharcoal to Color(0xFF141724)
}

fun cardAccentColor(color: CardColor): Color = when (color) {
    CardColor.RED -> UnoRed
    CardColor.YELLOW -> UnoYellow
    CardColor.GREEN -> UnoGreen
    CardColor.BLUE -> UnoBlue
    CardColor.PINK -> FlipPink
    CardColor.TEAL -> FlipTeal
    CardColor.ORANGE -> FlipOrange
    CardColor.PURPLE -> FlipPurple
    CardColor.WILD -> WildCharcoal
}

@Composable
fun UnoCardFaceView(
    face: CardFace,
    side: CardSide,
    width: Dp = 84.dp,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    dimmed: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val height = width * 1.46f
    val cornerRadius = width * 0.14f
    val borderColor = if (side == CardSide.DARK) {
        if (highlighted) FlipTeal else CardDarkBorder
    } else {
        if (highlighted) GoldStar else CardLightBorder
    }
    val borderWidth = if (highlighted) 3.5.dp else 3.dp
    val (topColor, bottomColor) = cardColorPair(face.color, side)
    val shape = RoundedCornerShape(cornerRadius)
    val contentDesc = "${face.color.displayName()} ${face.value.shortLabel()} card"

    val clickableMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(if (highlighted) 10.dp else 5.dp, shape)
            .clip(shape)
            .background(if (side == CardSide.DARK) CardDarkBorder else CardLightBorder)
            .then(clickableMod)
            .alpha(if (dimmed) 0.55f else 1f)
            .border(borderWidth, borderColor, shape)
            .padding(width * 0.055f)
            .semantics { contentDescription = contentDesc }
    ) {
        val innerShape = RoundedCornerShape(cornerRadius * 0.72f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
        ) {
            // Tilted oval backdrop + glossy sheen
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ovalColor = if (side == CardSide.DARK) {
                    Color.Black.copy(alpha = 0.28f)
                } else {
                    Color.White.copy(alpha = 0.24f)
                }
                rotate(degrees = 26f, pivot = center) {
                    drawOval(
                        color = ovalColor,
                        topLeft = Offset(size.width * 0.10f, size.height * 0.14f),
                        size = Size(size.width * 0.80f, size.height * 0.72f)
                    )
                    if (side == CardSide.DARK) {
                        drawOval(
                            color = Color.White.copy(alpha = 0.32f),
                            topLeft = Offset(size.width * 0.10f, size.height * 0.14f),
                            size = Size(size.width * 0.80f, size.height * 0.72f),
                            style = Stroke(width = size.width * 0.03f)
                        )
                    }
                }
                // Subtle top glossy gleam
                drawOval(
                    color = Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(-size.width * 0.1f, -size.height * 0.25f),
                    size = Size(size.width * 1.2f, size.height * 0.52f)
                )
            }

            // Corner Indices
            val cornerText = face.value.shortLabel()
            val cornerSizeSp = (width.value * 0.18f).coerceIn(10f, 20f).sp
            val isSixOrNine = face.value == CardValue.SIX || face.value == CardValue.NINE
            val indexColor = if (face.color == CardColor.YELLOW) NavyDeep else Color.White

            Text(
                text = cornerText,
                color = indexColor,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = cornerSizeSp,
                textDecoration = if (isSixOrNine) TextDecoration.Underline else TextDecoration.None,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = width * 0.08f, top = width * 0.04f)
            )
            Text(
                text = cornerText,
                color = indexColor,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = cornerSizeSp,
                textDecoration = if (isSixOrNine) TextDecoration.Underline else TextDecoration.None,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = width * 0.08f, bottom = width * 0.04f)
            )

            // Center Artwork
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when (face.value) {
                    CardValue.ZERO, CardValue.ONE, CardValue.TWO, CardValue.THREE,
                    CardValue.FOUR, CardValue.FIVE, CardValue.SIX, CardValue.SEVEN,
                    CardValue.EIGHT, CardValue.NINE -> {
                        val centerFontSp = (width.value * 0.48f).coerceIn(22f, 52f).sp
                        Text(
                            text = face.value.shortLabel(),
                            color = if (face.color == CardColor.YELLOW) NavyDeep else Color.White,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = centerFontSp,
                            textDecoration = if (isSixOrNine) TextDecoration.Underline else TextDecoration.None
                        )
                    }

                    CardValue.SKIP -> {
                        Canvas(modifier = Modifier.size(width * 0.52f)) {
                            val strokeW = size.width * 0.16f
                            val iconColor = if (face.color == CardColor.YELLOW) NavyDeep else Color.White
                            drawCircle(
                                color = iconColor,
                                radius = size.minDimension * 0.42f,
                                style = Stroke(width = strokeW)
                            )
                            drawLine(
                                color = iconColor,
                                start = Offset(size.width * 0.22f, size.height * 0.22f),
                                end = Offset(size.width * 0.78f, size.height * 0.78f),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    CardValue.SKIP_EVERYONE -> {
                        Canvas(modifier = Modifier.size(width * 0.56f)) {
                            val strokeW = size.width * 0.11f
                            drawCircle(
                                color = Color.White,
                                radius = size.minDimension * 0.44f,
                                style = Stroke(width = strokeW)
                            )
                            drawCircle(
                                color = GoldStar,
                                radius = size.minDimension * 0.26f,
                                style = Stroke(width = strokeW)
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(size.width * 0.20f, size.height * 0.20f),
                                end = Offset(size.width * 0.80f, size.height * 0.80f),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    CardValue.REVERSE -> {
                        Canvas(modifier = Modifier.size(width * 0.54f)) {
                            val iconColor = if (face.color == CardColor.YELLOW) NavyDeep else Color.White
                            drawReverseArrows(iconColor)
                        }
                    }

                    CardValue.FLIP -> {
                        Canvas(modifier = Modifier.size(width * 0.58f)) {
                            val iconColor = if (face.color == CardColor.YELLOW) NavyDeep else Color.White
                            drawFlipEmblem(iconColor, side)
                        }
                    }

                    CardValue.DRAW_ONE, CardValue.DRAW_TWO, CardValue.DRAW_FIVE -> {
                        val label = face.value.shortLabel()
                        Text(
                            text = label,
                            color = if (face.color == CardColor.YELLOW) NavyDeep else Color.White,
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (width.value * 0.36f).coerceIn(18f, 40f).sp
                        )
                    }

                    CardValue.WILD -> {
                        Canvas(modifier = Modifier.size(width * 0.56f)) {
                            drawWildQuad(side)
                        }
                    }

                    CardValue.WILD_DRAW_TWO, CardValue.WILD_DRAW_FOUR, CardValue.WILD_DRAW_COLOR -> {
                        Box(contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.size(width * 0.58f)) {
                                drawWildQuad(side)
                            }
                            val badgeLabel = when (face.value) {
                                CardValue.WILD_DRAW_TWO -> "+2"
                                CardValue.WILD_DRAW_FOUR -> "+4"
                                else -> "+?"
                            }
                            Text(
                                text = badgeLabel,
                                color = Color.White,
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = (width.value * 0.28f).coerceIn(14f, 30f).sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UnoCardBackView(
    mode: GameMode,
    side: CardSide,
    width: Dp = 84.dp,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    onClick: (() -> Unit)? = null
) {
    val height = width * 1.46f
    val cornerRadius = width * 0.14f
    val shape = RoundedCornerShape(cornerRadius)
    val isDarkFlip = mode == GameMode.FLIP && side == CardSide.DARK
    val borderColor = if (isDarkFlip) FlipTeal else Color.White
    val bgBrush = when {
        isDarkFlip -> Brush.linearGradient(listOf(Color(0xFF1E1042), Color(0xFF4A148C)))
        mode == GameMode.FLIP -> Brush.linearGradient(listOf(Color(0xFF1565C0), Color(0xFF00ACC1)))
        else -> Brush.linearGradient(listOf(Color(0xFF1E2238), Color(0xFF0E1120)))
    }

    val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .shadow(6.dp, shape)
            .clip(shape)
            .background(borderColor)
            .then(clickableMod)
            .padding(width * 0.055f)
            .semantics { contentDescription = "Draw pile card" },
        contentAlignment = Alignment.Center
    ) {
        val innerShape = RoundedCornerShape(cornerRadius * 0.72f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(innerShape)
                .background(bgBrush),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                rotate(degrees = 26f, pivot = center) {
                    drawOval(
                        color = if (isDarkFlip) FlipPink.copy(alpha = 0.85f) else UnoRed,
                        topLeft = Offset(size.width * 0.10f, size.height * 0.16f),
                        size = Size(size.width * 0.80f, size.height * 0.68f)
                    )
                }
            }
            Text(
                text = badgeText ?: if (mode == GameMode.FLIP) "FLIP" else "UNO",
                color = GoldStar,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (width.value * 0.24f).coerceIn(11f, 26f).sp
            )
        }
    }
}

private fun DrawScope.drawReverseArrows(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * 0.14f, cap = StrokeCap.Round)
    drawArc(
        color = color,
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.12f, h * 0.12f),
        size = Size(w * 0.76f, h * 0.76f),
        style = stroke
    )
    drawArc(
        color = color,
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(w * 0.12f, h * 0.12f),
        size = Size(w * 0.76f, h * 0.76f),
        style = stroke
    )
    // Arrowheads
    val topHead = Path().apply {
        moveTo(w * 0.88f, h * 0.36f)
        lineTo(w * 0.68f, h * 0.22f)
        lineTo(w * 0.84f, h * 0.14f)
        close()
    }
    val bottomHead = Path().apply {
        moveTo(w * 0.12f, h * 0.64f)
        lineTo(w * 0.32f, h * 0.78f)
        lineTo(w * 0.16f, h * 0.86f)
        close()
    }
    drawPath(topHead, color)
    drawPath(bottomHead, color)
}

private fun DrawScope.drawFlipEmblem(color: Color, side: CardSide) {
    val w = size.width
    val h = size.height
    val accent = if (side == CardSide.DARK) GoldStar else FlipPurple
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.08f, h * 0.10f),
        size = Size(w * 0.50f, h * 0.64f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.42f, h * 0.26f),
        size = Size(w * 0.50f, h * 0.64f),
        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
    )
    // Inner swirl dot
    drawCircle(
        color = if (side == CardSide.DARK) Color(0xFF1A1038) else FlipTeal,
        radius = w * 0.12f,
        center = Offset(w * 0.67f, h * 0.58f)
    )
}

private fun DrawScope.drawWildQuad(side: CardSide) {
    val colors = if (side == CardSide.DARK) {
        listOf(FlipPink, FlipTeal, FlipOrange, FlipPurple)
    } else {
        listOf(UnoRed, UnoBlue, UnoYellow, UnoGreen)
    }
    val pad = size.width * 0.04f
    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
    val topLeft = Offset(pad, pad)
    for (i in 0 until 4) {
        drawArc(
            color = colors[i],
            startAngle = i * 90f,
            sweepAngle = 90f,
            useCenter = true,
            topLeft = topLeft,
            size = arcSize
        )
    }
    drawCircle(
        color = Color.White,
        radius = size.minDimension * 0.46f,
        style = Stroke(width = size.width * 0.06f)
    )
}
