package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.CardFace
import com.example.game.CardSide
import com.example.game.ClientGameSnapshot
import com.example.game.GameMode
import com.example.ui.theme.GoldStar
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.UnoRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Tracks root-relative screen coordinates of key tabletop zones so flying cards
 * glide accurately from Draw Pile -> Hand/Opponent and Hand/Opponent -> Discard Pile
 * across portrait phones, horizontal phones, and tablets.
 */
@Stable
class TableAnchorCoords {
    var rootOrigin: Offset = Offset.Zero
    var drawPileCenter: Offset? = null
    var discardPileCenter: Offset? = null
    var myHandCenter: Offset? = null
    val opponentCenters: MutableMap<String, Offset> = mutableMapOf()

    fun centerOf(coords: LayoutCoordinates): Offset {
        val pos = coords.positionInRoot()
        return Offset(
            x = pos.x + coords.size.width / 2f,
            y = pos.y + coords.size.height / 2f
        ) - rootOrigin
    }

    fun playerAnchor(playerId: String, myPlayerId: String): Offset? =
        if (playerId == myPlayerId) myHandCenter else opponentCenters[playerId]
}

private data class ActiveCardFlight(
    val key: String,
    val start: Offset,
    val end: Offset,
    val face: CardFace?, // null = card back (draw animation)
    val mode: GameMode,
    val side: CardSide,
    val cardWidth: Dp,
    val arcHeightPx: Float,
    val startRotation: Float,
    val endRotation: Float,
    val durationMs: Int,
    val delayMs: Long
)

private data class FloatingCountPop(
    val key: String,
    val position: Offset,
    val text: String,
    val isPenalty: Boolean
)

@Composable
fun CardFlightOverlay(
    snapshot: ClientGameSnapshot,
    anchors: TableAnchorCoords,
    flightCardWidth: Dp,
    modifier: Modifier = Modifier
) {
    val activeFlights = remember { mutableStateListOf<ActiveCardFlight>() }
    val activePops = remember { mutableStateListOf<FloatingCountPop>() }
    val density = LocalDensity.current

    LaunchedEffect(snapshot.lastEvent?.id) {
        val ev = snapshot.lastEvent ?: return@LaunchedEffect
        val drawStart = anchors.drawPileCenter
        val discardEnd = anchors.discardPileCenter

        // 1. Played card flight: Actor -> Discard Pile
        val played = ev.playedCard
        val actorId = ev.actorPlayerId
        if (played != null && actorId != null && discardEnd != null) {
            val from = anchors.playerAnchor(actorId, snapshot.myPlayerId)
            if (from != null) {
                val flight = ActiveCardFlight(
                    key = "play_${ev.id}",
                    start = from,
                    end = discardEnd,
                    face = played.faceFor(snapshot.activeSide),
                    mode = snapshot.mode,
                    side = snapshot.activeSide,
                    cardWidth = flightCardWidth,
                    arcHeightPx = with(density) { 42.dp.toPx() },
                    startRotation = if (actorId == snapshot.myPlayerId) -10f else 12f,
                    endRotation = 0f,
                    durationMs = 340,
                    delayMs = 0L
                )
                activeFlights += flight
            }
        }

        // 2. Drawn cards flight: Draw Pile -> Target Player (staggered +1, +2, +4, +5!)
        val targetId = ev.targetPlayerId
        if (ev.cardsMoved > 0 && targetId != null && drawStart != null) {
            val to = anchors.playerAnchor(targetId, snapshot.myPlayerId)
            if (to != null) {
                val visualCards = ev.cardsMoved.coerceIn(1, 6)
                val baseDelay = if (played != null) 180L else 0L
                val isToMe = targetId == snapshot.myPlayerId
                val arcPx = with(density) { (if (isToMe) 48.dp else 36.dp).toPx() }
                val spreadPx = with(density) { 14.dp.toPx() }

                for (i in 0 until visualCards) {
                    val fanOffsetX = (i - (visualCards - 1) / 2f) * spreadPx
                    val flight = ActiveCardFlight(
                        key = "draw_${ev.id}_$i",
                        start = drawStart,
                        end = Offset(to.x + fanOffsetX, to.y),
                        face = null,
                        mode = snapshot.mode,
                        side = snapshot.activeSide,
                        cardWidth = flightCardWidth * (if (isToMe) 0.94f else 0.78f),
                        arcHeightPx = arcPx,
                        startRotation = -14f + i * 5f,
                        endRotation = (i - (visualCards - 1) / 2f) * 6f,
                        durationMs = 460,
                        delayMs = baseDelay + i * 95L
                    )
                    activeFlights += flight
                }

                // Pop floating "+1" / "+2" / "+4" / "+5" badge at the receiving player
                activePops += FloatingCountPop(
                    key = "pop_${ev.id}",
                    position = Offset(to.x, to.y - with(density) { 26.dp.toPx() }),
                    text = "+${ev.cardsMoved} ${if (ev.cardsMoved == 1) "CARD" else "CARDS"}",
                    isPenalty = ev.cardsMoved >= 2
                )
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        activeFlights.forEach { flight ->
            FlyingCardItem(
                flight = flight,
                onFinished = { activeFlights.removeAll { it.key == flight.key } }
            )
        }
        activePops.forEach { pop ->
            FloatingCountPopItem(
                pop = pop,
                onFinished = { activePops.removeAll { it.key == pop.key } }
            )
        }
    }
}

@Composable
private fun FlyingCardItem(
    flight: ActiveCardFlight,
    onFinished: () -> Unit
) {
    val progress = remember(flight.key) { Animatable(0f) }
    val density = LocalDensity.current

    LaunchedEffect(flight.key) {
        if (flight.delayMs > 0) delay(flight.delayMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = flight.durationMs, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    val t = progress.value
    if (t <= 0.001f) return

    val widthPx = with(density) { flight.cardWidth.toPx() }
    val heightPx = widthPx * 1.46f

    // Smooth parabolic arc interpolation
    val x = flight.start.x + (flight.end.x - flight.start.x) * t
    val linearY = flight.start.y + (flight.end.y - flight.start.y) * t
    val arcLift = sin(t * PI).toFloat() * flight.arcHeightPx
    val y = linearY - arcLift

    val rotation = flight.startRotation + (flight.endRotation - flight.startRotation) * t
    val scale = 0.88f + 0.24f * sin(t * PI).toFloat()
    val alpha = if (t > 0.86f) ((1f - t) / 0.14f).coerceIn(0f, 1f) else 1f

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (x - widthPx / 2f).roundToInt(),
                    y = (y - heightPx / 2f).roundToInt()
                )
            }
            .scale(scale)
            .rotate(rotation)
            .alpha(alpha)
    ) {
        if (flight.face != null) {
            UnoCardFaceView(
                face = flight.face,
                side = flight.side,
                width = flight.cardWidth,
                highlighted = true
            )
        } else {
            UnoCardBackView(
                mode = flight.mode,
                side = flight.side,
                width = flight.cardWidth
            )
        }
    }
}

@Composable
private fun FloatingCountPopItem(
    pop: FloatingCountPop,
    onFinished: () -> Unit
) {
    val progress = remember(pop.key) { Animatable(0f) }
    val density = LocalDensity.current

    LaunchedEffect(pop.key) {
        launch {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1050, easing = FastOutSlowInEasing)
            )
            onFinished()
        }
    }

    val t = progress.value
    val risePx = with(density) { 46.dp.toPx() } * t
    val scale = when {
        t < 0.2f -> 0.6f + (t / 0.2f) * 0.55f
        t < 0.4f -> 1.15f - ((t - 0.2f) / 0.2f) * 0.15f
        else -> 1f
    }
    val alpha = if (t > 0.7f) ((1f - t) / 0.3f).coerceIn(0f, 1f) else 1f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (pop.isPenalty) UnoRed else GoldStar,
        border = BorderStroke(2.5.dp, Color.White),
        shadowElevation = 10.dp,
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (pop.position.x - with(density) { 46.dp.toPx() }).roundToInt(),
                    y = (pop.position.y - risePx).roundToInt()
                )
            }
            .scale(scale)
            .alpha(alpha)
    ) {
        Text(
            text = pop.text,
            style = MaterialTheme.typography.titleMedium,
            color = if (pop.isPenalty) Color.White else NavyDeep,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}
