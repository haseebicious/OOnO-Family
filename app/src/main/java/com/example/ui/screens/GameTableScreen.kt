package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forward
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.game.CardColor
import com.example.game.CardSide
import com.example.game.ClientGameSnapshot
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.PlayerPublicState
import com.example.game.isCardLegallyPlayable
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.UnoCardBackView
import com.example.ui.components.UnoCardFaceView
import com.example.ui.components.cardAccentColor
import com.example.ui.theme.FlipOrange
import com.example.ui.theme.FlipPink
import com.example.ui.theme.FlipPurple
import com.example.ui.theme.FlipTeal
import com.example.ui.theme.GoldStar
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.TableDarkCenter
import com.example.ui.theme.TableDarkEdge
import com.example.ui.theme.TableLightCenter
import com.example.ui.theme.TableLightEdge
import com.example.ui.theme.UnoBlue
import com.example.ui.theme.UnoGreen
import com.example.ui.theme.UnoRed
import com.example.ui.theme.UnoYellow
import com.example.viewmodel.SessionRole
import com.example.viewmodel.UnoAppUiState
import kotlinx.coroutines.delay

@Composable
fun GameTableScreen(
    uiState: UnoAppUiState,
    onCardClick: (String) -> Unit,
    onDrawClick: () -> Unit,
    onPassClick: () -> Unit,
    onCallUnoClick: () -> Unit,
    onCatchUnoClick: (String) -> Unit,
    onWildColorSelected: (CardColor) -> Unit,
    onDismissWildPicker: () -> Unit,
    onPlayAgain: () -> Unit,
    onReturnToLobby: () -> Unit,
    onLeaveToHome: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit
) {
    var showLeaveDialog by remember { mutableStateOf(false) }
    BackHandler { showLeaveDialog = true }

    val snapshot = uiState.snapshot ?: return
    val isDarkSide = snapshot.activeSide == CardSide.DARK
    val isHost = uiState.sessionRole == SessionRole.WIFI_HOST || uiState.sessionRole == SessionRole.SOLO

    val bgCenter by animateColorAsState(
        targetValue = if (isDarkSide) TableDarkCenter else TableLightCenter,
        animationSpec = tween(650),
        label = "table_center"
    )
    val bgEdge by animateColorAsState(
        targetValue = if (isDarkSide) TableDarkEdge else TableLightEdge,
        animationSpec = tween(650),
        label = "table_edge"
    )

    // Trigger dramatic Flip celebration banner whenever flipCount increments
    var showFlipFlash by remember { mutableStateOf(false) }
    LaunchedEffect(snapshot.flipCount) {
        if (snapshot.flipCount > 0) {
            showFlipFlash = true
            delay(1450L)
            showFlipFlash = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(bgCenter, bgEdge)))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isCompactHeight = maxHeight < 620.dp
            val isWide = maxWidth >= 700.dp
            val centerCardWidth = when {
                isCompactHeight -> 74.dp
                isWide -> 108.dp
                else -> 88.dp
            }
            val handCardWidth = when {
                isCompactHeight -> 72.dp
                isWide -> 96.dp
                else -> 80.dp
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isWide) 24.dp else 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Top Status Bar
                TableTopBar(
                    snapshot = snapshot,
                    soundEnabled = uiState.profile.soundEnabled,
                    onToggleSound = onToggleSound,
                    onOpenRules = onOpenRules,
                    onExitClick = { showLeaveDialog = true }
                )

                // 2. Opponents Strip
                val opponents = remember(snapshot.players, snapshot.myPlayerId) {
                    val myIdx = snapshot.players.indexOfFirst { it.player.id == snapshot.myPlayerId }
                    if (myIdx == -1) snapshot.players
                    else (1 until snapshot.players.size).map { offset ->
                        snapshot.players[(myIdx + offset) % snapshot.players.size]
                    }
                }
                OpponentsRow(
                    opponents = opponents,
                    currentTurnPlayerId = snapshot.currentTurnPlayerId,
                    mode = snapshot.mode,
                    activeSide = snapshot.activeSide,
                    onCatchUno = onCatchUnoClick
                )

                // 3. Center Table Arena (Draw Pile + Discard Pile + Active Color + Event Toast)
                CenterPlayArena(
                    snapshot = snapshot,
                    cardWidth = centerCardWidth,
                    onDrawClick = onDrawClick,
                    modifier = Modifier.weight(1f)
                )

                // 4. Local Player Action Bar & Card Hand Dock
                PlayerHandDock(
                    snapshot = snapshot,
                    cardWidth = handCardWidth,
                    onCardClick = onCardClick,
                    onPassClick = onPassClick,
                    onCallUnoClick = onCallUnoClick
                )
            }
        }

        // Dramatic UNO Flip! World Switch Flash Overlay
        AnimatedVisibility(
            visible = showFlipFlash,
            enter = fadeIn() + scaleIn(initialScale = 0.75f),
            exit = fadeOut() + scaleOut(targetScale = 1.15f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = if (isDarkSide) Color(0xEE180C38) else Color(0xEEFFFFFF),
                border = BorderStroke(3.dp, if (isDarkSide) FlipPink else GoldStar),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDarkSide) FlipTeal else FlipOrange,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = if (isDarkSide) "FLIPPED TO DARK SIDE!" else "FLIPPED TO LIGHT SIDE!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (isDarkSide) FlipTeal else NavyDeep,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isDarkSide) {
                            "Watch out for +5 & Skip Everyone!"
                        } else {
                            "Back to classic sunny colors!"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isDarkSide) Color(0xFFE0D7FF) else NavyDeep.copy(alpha = 0.8f)
                    )
                }
            }
        }

        // Victory Celebration Overlay
        if (snapshot.phase == GamePhase.GAME_OVER) {
            VictoryOverlay(
                snapshot = snapshot,
                isHost = isHost,
                isSolo = uiState.sessionRole == SessionRole.SOLO,
                onPlayAgain = onPlayAgain,
                onReturnToLobby = onReturnToLobby,
                onLeaveToHome = onLeaveToHome
            )
        }
    }

    // Wild Color Picker Dialog
    if (uiState.pendingWildCardId != null) {
        WildColorPickerDialog(
            activeSide = snapshot.activeSide,
            onPick = onWildColorSelected,
            onDismiss = onDismissWildPicker
        )
    }

    // Leave Confirmation Dialog
    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text(stringResource(R.string.game_leave_confirm_title)) },
            text = {
                Text(
                    text = if (uiState.sessionRole == SessionRole.WIFI_HOST) {
                        stringResource(R.string.game_leave_confirm_host)
                    } else {
                        stringResource(R.string.game_leave_confirm_client)
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveDialog = false
                        onLeaveToHome()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UnoRed)
                ) {
                    Text(stringResource(R.string.leave))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) {
                    Text(stringResource(R.string.stay))
                }
            }
        )
    }
}

@Composable
private fun TableTopBar(
    snapshot: ClientGameSnapshot,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit,
    onExitClick: () -> Unit
) {
    val isDarkSide = snapshot.activeSide == CardSide.DARK
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDarkSide) FlipPink else UnoRed,
                shadowElevation = 3.dp
            ) {
                Text(
                    text = if (snapshot.mode == GameMode.FLIP) "UNO Flip!" else "Classic UNO",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            if (snapshot.mode == GameMode.FLIP) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDarkSide) FlipTeal else GoldStar
                ) {
                    Text(
                        text = stringResource(
                            if (isDarkSide) R.string.game_dark_side else R.string.game_light_side
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Direction Indicator Pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (snapshot.direction >= 0) Icons.Rounded.Refresh else Icons.Rounded.Replay,
                        contentDescription = "Turn direction",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (snapshot.direction >= 0) "CW" else "CCW",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                IconButton(
                    onClick = onOpenRules,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("game_rules_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "How to play",
                        tint = Color.White
                    )
                }
            }
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("game_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = "Toggle sound",
                        tint = Color.White
                    )
                }
            }
            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                IconButton(
                    onClick = onExitClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("game_exit_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = "Leave game",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun OpponentsRow(
    opponents: List<PlayerPublicState>,
    currentTurnPlayerId: String,
    mode: GameMode,
    activeSide: CardSide,
    onCatchUno: (String) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(opponents, key = { it.player.id }) { opponent ->
            val isTheirTurn = opponent.player.id == currentTurnPlayerId
            val isDark = activeSide == CardSide.DARK
            val activeRingColor = if (isDark) FlipTeal else GoldStar

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isTheirTurn) {
                    Color.White.copy(alpha = 0.24f)
                } else {
                    Color.Black.copy(alpha = 0.22f)
                },
                border = BorderStroke(
                    width = if (isTheirTurn) 2.5.dp else 1.dp,
                    color = if (isTheirTurn) activeRingColor else Color.White.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AvatarBadge(
                        avatarId = opponent.player.avatarId,
                        size = 40.dp,
                        ringColor = if (isTheirTurn) activeRingColor else Color.White,
                        ringWidth = if (isTheirTurn) 3.dp else 1.5.dp
                    )
                    Column {
                        Text(
                            text = opponent.player.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${opponent.cardCount} cards",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (opponent.cardCount == 1 && opponent.calledUno) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GoldStar
                                ) {
                                    Text(
                                        text = "UNO!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Catch Button when an opponent forgot to shout UNO!
                    if (opponent.canBeCaught) {
                        Button(
                            onClick = { onCatchUno(opponent.player.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = UnoRed),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("catch_uno_${opponent.player.id}")
                        ) {
                            Text(
                                text = stringResource(R.string.game_catch_uno),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else if (opponent.cardCount > 0) {
                        // Mini stacked card indicator
                        Box(modifier = Modifier.width(26.dp).height(34.dp)) {
                            val shown = opponent.cardCount.coerceAtMost(3)
                            for (i in 0 until shown) {
                                UnoCardBackView(
                                    mode = mode,
                                    side = activeSide,
                                    width = 18.dp,
                                    badgeText = "",
                                    modifier = Modifier.offset(x = (i * 4).dp, y = (i * 2).dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterPlayArena(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    onDrawClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = snapshot.activeSide == CardSide.DARK
    val hasPlayableCard = remember(snapshot) {
        snapshot.myHand.any { card ->
            isCardLegallyPlayable(
                card = card,
                topDiscard = snapshot.topDiscard,
                activeColor = snapshot.activeColor,
                activeSide = snapshot.activeSide,
                pendingDrawCount = snapshot.pendingDrawCount,
                rules = snapshot.rules,
                drawnCardIdToPlay = snapshot.drawnCardIdToPlay
            )
        }
    }
    val shouldHighlightDraw = snapshot.isMyTurn &&
        snapshot.drawnCardIdToPlay == null &&
        (!hasPlayableCard || snapshot.pendingDrawCount > 0)

    val orbitTransition = rememberInfiniteTransition(label = "orbit")
    val orbitAngle by orbitTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (snapshot.direction >= 0) 360f else -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )
    val drawPulse by orbitTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "draw_pulse"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Event Toast Banner
        snapshot.lastEvent?.let { ev ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier.padding(bottom = 10.dp)
            ) {
                Text(
                    text = ev.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        Box(contentAlignment = Alignment.Center) {
            // Subtle Rotating Orbit Ring indicating direction & active color
            val ringColor = cardAccentColor(snapshot.activeColor)
            Canvas(
                modifier = Modifier
                    .size(cardWidth * 2.95f, cardWidth * 1.95f)
                    .rotate(orbitAngle * 0.08f)
            ) {
                drawOval(
                    color = ringColor.copy(alpha = 0.45f),
                    style = Stroke(
                        width = 3.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 16f), 0f)
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                // Draw Pile
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .scale(if (shouldHighlightDraw) drawPulse else 1f)
                            .testTag("draw_pile_button")
                    ) {
                        // Stacked deck illusion
                        UnoCardBackView(
                            mode = snapshot.mode,
                            side = snapshot.activeSide,
                            width = cardWidth,
                            modifier = Modifier.offset(x = (-4).dp, y = 4.dp)
                        )
                        UnoCardBackView(
                            mode = snapshot.mode,
                            side = snapshot.activeSide,
                            width = cardWidth,
                            badgeText = if (snapshot.pendingDrawCount > 0) {
                                "+${snapshot.pendingDrawCount}"
                            } else null,
                            onClick = if (snapshot.isMyTurn && snapshot.drawnCardIdToPlay == null) {
                                onDrawClick
                            } else null,
                            modifier = Modifier.border(
                                width = if (shouldHighlightDraw) 3.5.dp else 0.dp,
                                color = if (shouldHighlightDraw) {
                                    if (snapshot.pendingDrawCount > 0) UnoRed else GoldStar
                                } else Color.Transparent,
                                shape = RoundedCornerShape(cardWidth * 0.14f)
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (snapshot.pendingDrawCount > 0 && snapshot.isMyTurn) {
                            UnoRed
                        } else {
                            Color.Black.copy(alpha = 0.35f)
                        }
                    ) {
                        Text(
                            text = if (snapshot.pendingDrawCount > 0 && snapshot.isMyTurn) {
                                "Tap to Draw +${snapshot.pendingDrawCount}"
                            } else {
                                "Deck (${snapshot.drawPileCount})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                // Discard Pile + Active Color Orb
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        val discards = snapshot.recentDiscards
                        val angles = listOf(-9f, 7f, 0f)
                        discards.forEachIndexed { idx, card ->
                            val angle = angles.getOrElse(idx + (3 - discards.size)) { 0f }
                            UnoCardFaceView(
                                face = card.faceFor(snapshot.activeSide),
                                side = snapshot.activeSide,
                                width = cardWidth,
                                modifier = Modifier.rotate(angle)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    // Active Color Badge
                    val activeAccent = cardAccentColor(snapshot.activeColor)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = activeAccent,
                        border = BorderStroke(2.dp, Color.White),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = snapshot.activeColor.displayName(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (snapshot.activeColor == CardColor.YELLOW) NavyDeep else Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerHandDock(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    onCardClick: (String) -> Unit,
    onPassClick: () -> Unit,
    onCallUnoClick: () -> Unit
) {
    val isDark = snapshot.activeSide == CardSide.DARK
    val currentTurnName = snapshot.players
        .firstOrNull { it.player.id == snapshot.currentTurnPlayerId }
        ?.player?.name ?: "Player"
    val myState = snapshot.myPublicState
    val canCallUno = snapshot.phase == GamePhase.PLAYING &&
        snapshot.myHand.size in 1..2 &&
        myState?.calledUno == false
    val canPass = snapshot.isMyTurn && snapshot.drawnCardIdToPlay != null

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Turn Indicator & Contextual Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (snapshot.isMyTurn) {
                    if (isDark) FlipTeal else GoldStar
                } else {
                    Color.Black.copy(alpha = 0.30f)
                },
                shadowElevation = if (snapshot.isMyTurn) 6.dp else 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    myState?.let {
                        AvatarBadge(
                            avatarId = it.player.avatarId,
                            size = 28.dp,
                            ringWidth = 1.5.dp
                        )
                    }
                    Text(
                        text = if (snapshot.isMyTurn) {
                            if (canPass) "Play drawn card or Pass" else stringResource(R.string.game_your_turn)
                        } else {
                            "$currentTurnName's turn…"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (snapshot.isMyTurn) NavyDeep else Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (canPass) {
                    Button(
                        onClick = onPassClick,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                        modifier = Modifier.testTag("pass_turn_button")
                    ) {
                        Icon(Icons.Rounded.Forward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.game_pass_turn))
                    }
                }

                if (canCallUno) {
                    Button(
                        onClick = onCallUnoClick,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = UnoRed,
                            contentColor = GoldStar
                        ),
                        border = BorderStroke(2.5.dp, GoldStar),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                        modifier = Modifier.testTag("call_uno_button")
                    ) {
                        Text(
                            text = stringResource(R.string.game_call_uno),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Scrollable Hand of Cards
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Black.copy(alpha = 0.22f),
            border = BorderStroke(
                width = if (snapshot.isMyTurn) 2.dp else 1.dp,
                color = if (snapshot.isMyTurn) {
                    (if (isDark) FlipTeal else GoldStar).copy(alpha = 0.8f)
                } else {
                    Color.White.copy(alpha = 0.14f)
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy((-14).dp, Alignment.CenterHorizontally)
            ) {
                items(snapshot.myHand, key = { it.id }) { card ->
                    val playable = snapshot.isMyTurn && isCardLegallyPlayable(
                        card = card,
                        topDiscard = snapshot.topDiscard,
                        activeColor = snapshot.activeColor,
                        activeSide = snapshot.activeSide,
                        pendingDrawCount = snapshot.pendingDrawCount,
                        rules = snapshot.rules,
                        drawnCardIdToPlay = snapshot.drawnCardIdToPlay
                    )
                    val liftOffset by animateDpAsState(
                        targetValue = if (playable) (-12).dp else 0.dp,
                        animationSpec = spring(dampingRatio = 0.65f),
                        label = "card_lift"
                    )

                    UnoCardFaceView(
                        face = card.faceFor(snapshot.activeSide),
                        side = snapshot.activeSide,
                        width = cardWidth,
                        highlighted = playable,
                        dimmed = snapshot.isMyTurn && !playable,
                        onClick = if (playable) {
                            { onCardClick(card.id) }
                        } else null,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .offset(y = liftOffset)
                            .testTag("hand_card_${card.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun WildColorPickerDialog(
    activeSide: CardSide,
    onPick: (CardColor) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = CardColor.paletteFor(activeSide)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (activeSide == CardSide.DARK) Color(0xFF1F163E) else Color.White,
            border = BorderStroke(2.dp, if (activeSide == CardSide.DARK) FlipTeal else GoldStar),
            shadowElevation = 14.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.game_pick_color),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (activeSide == CardSide.DARK) Color.White else NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorChoiceTile(palette[0], onPick, Modifier.weight(1f))
                        ColorChoiceTile(palette[1], onPick, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ColorChoiceTile(palette[2], onPick, Modifier.weight(1f))
                        ColorChoiceTile(palette[3], onPick, Modifier.weight(1f))
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = if (activeSide == CardSide.DARK) Color(0xFFD5CEF2) else NavyDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorChoiceTile(
    color: CardColor,
    onPick: (CardColor) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = cardAccentColor(color)
    Surface(
        onClick = { onPick(color) },
        shape = RoundedCornerShape(20.dp),
        color = accent,
        border = BorderStroke(3.dp, Color.White),
        shadowElevation = 6.dp,
        modifier = modifier
            .height(78.dp)
            .testTag("wild_color_${color.name.lowercase()}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = color.displayName(),
                style = MaterialTheme.typography.titleLarge,
                color = if (color == CardColor.YELLOW) NavyDeep else Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun VictoryOverlay(
    snapshot: ClientGameSnapshot,
    isHost: Boolean,
    isSolo: Boolean,
    onPlayAgain: () -> Unit,
    onReturnToLobby: () -> Unit,
    onLeaveToHome: () -> Unit
) {
    val winner = snapshot.rankings.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        ConfettiOverlay()

        Surface(
            shape = RoundedCornerShape(32.dp),
            color = Color.White,
            border = BorderStroke(4.dp, GoldStar),
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Winner trophy",
                    tint = UnoYellow,
                    modifier = Modifier.size(56.dp)
                )

                if (winner != null) {
                    AvatarBadge(
                        avatarId = winner.player.avatarId,
                        size = 76.dp,
                        ringColor = GoldStar,
                        ringWidth = 4.dp
                    )
                    Text(
                        text = "${winner.player.name} Wins!",
                        style = MaterialTheme.typography.displayMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                // Standings List
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.rankings.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (entry.rank == 1) Color(0xFFFFF8E1) else Color(0xFFF5F7FB),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${entry.rank}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (entry.rank == 1) FlipOrange else NavyDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(34.dp)
                                )
                                AvatarBadge(avatarId = entry.player.avatarId, size = 34.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = entry.player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (entry.remainingCards == 0) {
                                        "WINNER!"
                                    } else {
                                        "${entry.remainingCards} cards left"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (entry.remainingCards == 0) UnoGreen else Color(0xFF5A647E)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (isHost) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onPlayAgain,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = UnoGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("play_again_button")
                        ) {
                            Text(
                                text = stringResource(R.string.game_play_again),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!isSolo) {
                            Button(
                                onClick = onReturnToLobby,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .testTag("back_to_lobby_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.game_back_lobby))
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Waiting for the host to start another round…",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF5A647E),
                        textAlign = TextAlign.Center
                    )
                }

                TextButton(
                    onClick = onLeaveToHome,
                    modifier = Modifier.testTag("victory_home_button")
                ) {
                    Text(stringResource(R.string.game_back_home), color = NavyDeep)
                }
            }
        }
    }
}
