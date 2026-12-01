package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forward
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Style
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.game.EventType
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.LastEvent
import com.example.game.PlayerPublicState
import com.example.game.isCardLegallyPlayable
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CardFlightOverlay
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.TableAnchorCoords
import com.example.ui.components.UnoCardBackView
import com.example.ui.components.UnoCardFaceView
import com.example.ui.components.cardAccentColor
import com.example.ui.theme.FlipOrange
import com.example.ui.theme.FlipPink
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

/**
 * Super-vivid highlight color used for active-color & Wild color-change callouts
 * so kids and adults instantly spot the current color across the table.
 */
private fun superHighlightColor(color: CardColor): Color = when (color) {
    CardColor.YELLOW -> Color(0xFFFFEB3B)
    CardColor.RED -> Color(0xFFFF3D3D)
    CardColor.GREEN -> Color(0xFF34D058)
    CardColor.BLUE -> Color(0xFF29B6F6)
    CardColor.PINK -> Color(0xFFFF2E9F)
    CardColor.TEAL -> Color(0xFF1DE9B6)
    CardColor.ORANGE -> Color(0xFFFF9100)
    CardColor.PURPLE -> Color(0xFFA277FF)
    CardColor.WILD -> GoldStar
}

private fun contrastTextFor(color: CardColor): Color = when (color) {
    CardColor.YELLOW, CardColor.TEAL, CardColor.WILD -> NavyDeep
    else -> Color.White
}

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
    val haptic = LocalHapticFeedback.current
    val anchors = remember { TableAnchorCoords() }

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

    val opponents = remember(snapshot.players, snapshot.myPlayerId) {
        val myIdx = snapshot.players.indexOfFirst { it.player.id == snapshot.myPlayerId }
        if (myIdx == -1) snapshot.players
        else (1 until snapshot.players.size).map { offset ->
            snapshot.players[(myIdx + offset) % snapshot.players.size]
        }
    }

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

    // Track newly drawn cards in the local player's hand for a brief "NEW" badge & auto-scroll!
    var previousHandIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var newlyAddedCardIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val currentHandIds = remember(snapshot.myHand) { snapshot.myHand.map { it.id }.toSet() }

    LaunchedEffect(currentHandIds) {
        if (previousHandIds.isNotEmpty()) {
            val added = currentHandIds - previousHandIds
            if (added.isNotEmpty() && added.size < currentHandIds.size) {
                newlyAddedCardIds = added
                previousHandIds = currentHandIds
                delay(1800L)
                newlyAddedCardIds = emptySet()
            } else {
                previousHandIds = currentHandIds
            }
        } else {
            previousHandIds = currentHandIds
        }
    }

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
            .onGloballyPositioned { coords ->
                anchors.rootOrigin = coords.positionInRoot()
            }
            .background(Brush.radialGradient(listOf(bgCenter, bgEdge)))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val isShortLandscape = maxHeight < 520.dp
            val isWide = maxWidth >= 680.dp

            val flightCardWidth = when {
                isShortLandscape -> (maxHeight * 0.19f).coerceIn(54.dp, 70.dp)
                isWide -> 92.dp
                else -> 76.dp
            }

            if (isShortLandscape) {
                val centerCardWidth = (maxHeight * 0.21f).coerceIn(56.dp, 78.dp)
                val handCardWidth = (maxHeight * 0.18f).coerceIn(52.dp, 68.dp)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CompactLandscapeTopBar(
                        snapshot = snapshot,
                        opponents = opponents,
                        anchors = anchors,
                        soundEnabled = uiState.profile.soundEnabled,
                        onCatchUno = onCatchUnoClick,
                        onToggleSound = onToggleSound,
                        onOpenRules = onOpenRules,
                        onExitClick = { showLeaveDialog = true }
                    )

                    CenterPlayArena(
                        snapshot = snapshot,
                        cardWidth = centerCardWidth,
                        hasPlayableCard = hasPlayableCard,
                        isShortLandscape = true,
                        anchors = anchors,
                        onDrawClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDrawClick()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    CompactLandscapeHandRow(
                        snapshot = snapshot,
                        cardWidth = handCardWidth,
                        hasPlayableCard = hasPlayableCard,
                        newlyAddedCardIds = newlyAddedCardIds,
                        anchors = anchors,
                        onCardClick = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCardClick(id)
                        },
                        onPassClick = onPassClick,
                        onCallUnoClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCallUnoClick()
                        }
                    )
                }
            } else {
                val centerCardWidth = when {
                    isWide -> (maxHeight * 0.145f).coerceIn(90.dp, 114.dp)
                    else -> (maxHeight * 0.125f).coerceIn(76.dp, 96.dp)
                }
                val handCardWidth = when {
                    isWide -> (maxHeight * 0.125f).coerceIn(82.dp, 102.dp)
                    else -> (maxWidth * 0.195f).coerceIn(68.dp, 86.dp)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isWide) 24.dp else 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    TableTopBar(
                        snapshot = snapshot,
                        isWide = isWide,
                        soundEnabled = uiState.profile.soundEnabled,
                        onToggleSound = onToggleSound,
                        onOpenRules = onOpenRules,
                        onExitClick = { showLeaveDialog = true }
                    )

                    OpponentsRow(
                        opponents = opponents,
                        currentTurnPlayerId = snapshot.currentTurnPlayerId,
                        mode = snapshot.mode,
                        activeSide = snapshot.activeSide,
                        isWide = isWide,
                        anchors = anchors,
                        onCatchUno = onCatchUnoClick
                    )

                    CenterPlayArena(
                        snapshot = snapshot,
                        cardWidth = centerCardWidth,
                        hasPlayableCard = hasPlayableCard,
                        isShortLandscape = false,
                        anchors = anchors,
                        onDrawClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDrawClick()
                        },
                        modifier = Modifier.weight(1f)
                    )

                    PlayerHandDock(
                        snapshot = snapshot,
                        cardWidth = handCardWidth,
                        hasPlayableCard = hasPlayableCard,
                        newlyAddedCardIds = newlyAddedCardIds,
                        anchors = anchors,
                        onCardClick = { id ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCardClick(id)
                        },
                        onPassClick = onPassClick,
                        onCallUnoClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCallUnoClick()
                        }
                    )
                }
            }

            // Flying Cards Animation Layer (Draw +1/+2/+4/+5 & Played Cards!)
            CardFlightOverlay(
                snapshot = snapshot,
                anchors = anchors,
                flightCardWidth = flightCardWidth
            )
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
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDarkSide) FlipTeal else FlipOrange,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = if (isDarkSide) "FLIPPED TO DARK SIDE!" else "FLIPPED TO LIGHT SIDE!",
                        style = MaterialTheme.typography.headlineMedium,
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
private fun CompactLandscapeTopBar(
    snapshot: ClientGameSnapshot,
    opponents: List<PlayerPublicState>,
    anchors: TableAnchorCoords,
    soundEnabled: Boolean,
    onCatchUno: (String) -> Unit,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit,
    onExitClick: () -> Unit
) {
    val isDarkSide = snapshot.activeSide == CardSide.DARK
    val activeRingColor = if (isDarkSide) FlipTeal else GoldStar
    val listState = rememberLazyListState()

    LaunchedEffect(snapshot.currentTurnPlayerId, opponents.size) {
        val idx = opponents.indexOfFirst { it.player.id == snapshot.currentTurnPlayerId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isDarkSide) FlipPink else UnoRed,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (snapshot.mode == GameMode.FLIP) {
                        if (isDarkSide) "FLIP DARK" else "FLIP"
                    } else "UNO",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = if (snapshot.direction >= 0) Icons.Rounded.Refresh else Icons.Rounded.Replay,
                    contentDescription = if (snapshot.direction >= 0) "Clockwise" else "Reverse",
                    tint = GoldStar,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(opponents, key = { it.player.id }) { opponent ->
                val isTheirTurn = opponent.player.id == snapshot.currentTurnPlayerId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isTheirTurn) Color.White.copy(alpha = 0.26f) else Color.Black.copy(alpha = 0.24f),
                    border = BorderStroke(
                        width = if (isTheirTurn) 2.dp else 1.dp,
                        color = if (isTheirTurn) activeRingColor else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier.onGloballyPositioned { coords ->
                        anchors.opponentCenters[opponent.player.id] = anchors.centerOf(coords)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvatarBadge(
                            avatarId = opponent.player.avatarId,
                            size = 28.dp,
                            ringColor = if (isTheirTurn) activeRingColor else Color.White,
                            ringWidth = if (isTheirTurn) 2.dp else 1.dp
                        )
                        Text(
                            text = opponent.player.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 84.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (opponent.cardCount == 1) GoldStar else Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (opponent.cardCount == 1 && opponent.calledUno) "UNO!" else "${opponent.cardCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (opponent.cardCount == 1) NavyDeep else Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (opponent.canBeCaught) {
                            Surface(
                                onClick = { onCatchUno(opponent.player.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = UnoRed,
                                modifier = Modifier.testTag("catch_uno_${opponent.player.id}")
                            ) {
                                Text(
                                    text = "+2!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallTableIconButton(
                onClick = onOpenRules,
                testTag = "game_rules_button"
            ) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "How to play", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            SmallTableIconButton(
                onClick = onToggleSound,
                testTag = "game_sound_toggle"
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = "Toggle sound",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            SmallTableIconButton(
                onClick = onExitClick,
                testTag = "game_exit_button"
            ) {
                Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = "Leave game", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SmallTableIconButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(36.dp)
                .testTag(testTag),
            content = content
        )
    }
}

@Composable
private fun TableTopBar(
    snapshot: ClientGameSnapshot,
    isWide: Boolean,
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
                        text = if (isWide) {
                            if (snapshot.direction >= 0) "Clockwise" else "Reverse"
                        } else {
                            if (snapshot.direction >= 0) "→" else "←"
                        },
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
                        .size(42.dp)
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
                        .size(42.dp)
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
                        .size(42.dp)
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
    isWide: Boolean,
    anchors: TableAnchorCoords,
    onCatchUno: (String) -> Unit
) {
    val isDark = activeSide == CardSide.DARK
    val activeRingColor = if (isDark) FlipTeal else GoldStar

    if (!isWide && opponents.size in 2..3) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            opponents.forEach { opponent ->
                val isTheirTurn = opponent.player.id == currentTurnPlayerId
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isTheirTurn) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.22f),
                    border = BorderStroke(
                        width = if (isTheirTurn) 2.5.dp else 1.dp,
                        color = if (isTheirTurn) activeRingColor else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onGloballyPositioned { coords ->
                            anchors.opponentCenters[opponent.player.id] = anchors.centerOf(coords)
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AvatarBadge(
                                avatarId = opponent.player.avatarId,
                                size = 30.dp,
                                ringColor = if (isTheirTurn) activeRingColor else Color.White,
                                ringWidth = if (isTheirTurn) 2.5.dp else 1.5.dp
                            )
                            Text(
                                text = opponent.player.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                Surface(shape = RoundedCornerShape(8.dp), color = GoldStar) {
                                    Text(
                                        text = "UNO!",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (opponent.canBeCaught) {
                            Surface(
                                onClick = { onCatchUno(opponent.player.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = UnoRed,
                                modifier = Modifier.testTag("catch_uno_${opponent.player.id}")
                            ) {
                                Text(
                                    text = stringResource(R.string.game_catch_uno),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val listState = rememberLazyListState()
    LaunchedEffect(currentTurnPlayerId, opponents.size) {
        val idx = opponents.indexOfFirst { it.player.id == currentTurnPlayerId }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
    }

    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(opponents, key = { it.player.id }) { opponent ->
            val isTheirTurn = opponent.player.id == currentTurnPlayerId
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
                ),
                modifier = Modifier.onGloballyPositioned { coords ->
                    anchors.opponentCenters[opponent.player.id] = anchors.centerOf(coords)
                }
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
                                Surface(shape = RoundedCornerShape(8.dp), color = GoldStar) {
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
private fun EventCalloutBanner(
    event: LastEvent,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val highlight = event.highlightColor
    val isColorChange = highlight != null && (
        event.type == EventType.COLOR_CHANGE ||
            event.type == EventType.WILD_DRAW_COLOR ||
            event.type == EventType.FLIP_TO_DARK ||
            event.type == EventType.FLIP_TO_LIGHT
        )

    val pulseTransition = rememberInfiniteTransition(label = "color_banner_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isColorChange) 1.04f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "banner_scale"
    )

    if (isColorChange && highlight != null) {
        val superColor = superHighlightColor(highlight)
        val badgeTextColor = contrastTextFor(highlight)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = superColor.copy(alpha = 0.24f),
            border = BorderStroke(3.dp, superColor),
            shadowElevation = 10.dp,
            modifier = modifier
                .scale(pulseScale)
                .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = superColor, spotColor = superColor)
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (compact) 12.dp else 14.dp,
                    vertical = if (compact) 6.dp else 8.dp
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = superColor,
                    modifier = Modifier.size(if (compact) 18.dp else 22.dp)
                )
                Text(
                    text = event.message,
                    style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = if (compact) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = superColor,
                    border = BorderStroke(2.dp, Color.White),
                    shadowElevation = 4.dp
                ) {
                    Text(
                        text = highlight.displayName().uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = badgeTextColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Black.copy(alpha = 0.36f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = modifier
        ) {
            Text(
                text = event.message,
                style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = if (compact) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun CenterPlayArena(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    hasPlayableCard: Boolean,
    isShortLandscape: Boolean,
    anchors: TableAnchorCoords,
    onDrawClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shouldHighlightDraw = snapshot.isMyTurn &&
        snapshot.drawnCardIdToPlay == null &&
        (!hasPlayableCard || snapshot.pendingDrawCount > 0)

    val topIsWild = snapshot.topDiscard?.faceFor(snapshot.activeSide)?.value?.isWild() == true
    val activeSuperColor = superHighlightColor(snapshot.activeColor)
    val activeTextColor = contrastTextFor(snapshot.activeColor)

    // Subtle bouncy pop on the Discard Pile whenever a new card lands
    val discardPop = remember { Animatable(1f) }
    LaunchedEffect(snapshot.topDiscard?.id, snapshot.activeSide) {
        if (snapshot.topDiscard != null) {
            discardPop.snapTo(1.13f)
            discardPop.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            )
        }
    }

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
    val wildHaloPulse by orbitTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wild_halo_pulse"
    )

    if (isShortLandscape) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .size(cardWidth * 2.85f, cardWidth * 1.75f)
                        .rotate(orbitAngle * 0.08f)
                ) {
                    drawOval(
                        color = activeSuperColor.copy(alpha = if (topIsWild) 0.75f else 0.45f),
                        style = Stroke(
                            width = (if (topIsWild) 4.dp else 3.dp).toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f), 0f)
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    DrawPileColumn(
                        snapshot = snapshot,
                        cardWidth = cardWidth,
                        shouldHighlightDraw = shouldHighlightDraw,
                        drawPulse = drawPulse,
                        compact = true,
                        anchors = anchors,
                        onDrawClick = onDrawClick
                    )

                    DiscardPileColumn(
                        snapshot = snapshot,
                        cardWidth = cardWidth,
                        topIsWild = topIsWild,
                        activeSuperColor = activeSuperColor,
                        activeTextColor = activeTextColor,
                        wildHaloPulse = wildHaloPulse,
                        discardPopScale = discardPop.value,
                        compact = true,
                        anchors = anchors
                    )
                }
            }

            Column(
                modifier = Modifier.widthIn(min = 160.dp, max = 270.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                snapshot.lastEvent?.let { ev ->
                    EventCalloutBanner(
                        event = ev,
                        compact = true
                    )
                }

                ActiveColorPill(
                    color = snapshot.activeColor,
                    superColor = activeSuperColor,
                    textColor = activeTextColor,
                    emphasized = topIsWild
                )
            }
        }
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        snapshot.lastEvent?.let { ev ->
            EventCalloutBanner(
                event = ev,
                compact = false,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(contentAlignment = Alignment.Center) {
            Canvas(
                modifier = Modifier
                    .size(cardWidth * 3.05f, cardWidth * 1.98f)
                    .rotate(orbitAngle * 0.08f)
            ) {
                drawOval(
                    color = activeSuperColor.copy(alpha = if (topIsWild) 0.85f else 0.48f),
                    style = Stroke(
                        width = (if (topIsWild) 4.5.dp else 3.dp).toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(24f, 16f), 0f)
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                DrawPileColumn(
                    snapshot = snapshot,
                    cardWidth = cardWidth,
                    shouldHighlightDraw = shouldHighlightDraw,
                    drawPulse = drawPulse,
                    compact = false,
                    anchors = anchors,
                    onDrawClick = onDrawClick
                )

                DiscardPileColumn(
                    snapshot = snapshot,
                    cardWidth = cardWidth,
                    topIsWild = topIsWild,
                    activeSuperColor = activeSuperColor,
                    activeTextColor = activeTextColor,
                    wildHaloPulse = wildHaloPulse,
                    discardPopScale = discardPop.value,
                    compact = false,
                    anchors = anchors
                )
            }
        }
    }
}

@Composable
private fun DrawPileColumn(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    shouldHighlightDraw: Boolean,
    drawPulse: Float,
    compact: Boolean,
    anchors: TableAnchorCoords,
    onDrawClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    anchors.drawPileCenter = anchors.centerOf(coords)
                }
                .scale(if (shouldHighlightDraw) drawPulse else 1f)
                .testTag("draw_pile_button")
        ) {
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
        Spacer(modifier = Modifier.height(if (compact) 4.dp else 8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (snapshot.pendingDrawCount > 0 && snapshot.isMyTurn) {
                UnoRed
            } else if (shouldHighlightDraw) {
                GoldStar
            } else {
                Color.Black.copy(alpha = 0.35f)
            }
        ) {
            Text(
                text = when {
                    snapshot.pendingDrawCount > 0 && snapshot.isMyTurn -> "Draw +${snapshot.pendingDrawCount}"
                    shouldHighlightDraw -> "Tap Draw (${snapshot.drawPileCount})"
                    else -> "Draw Pile (${snapshot.drawPileCount})"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (shouldHighlightDraw && snapshot.pendingDrawCount == 0) NavyDeep else Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun DiscardPileColumn(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    topIsWild: Boolean,
    activeSuperColor: Color,
    activeTextColor: Color,
    wildHaloPulse: Float,
    discardPopScale: Float,
    compact: Boolean,
    anchors: TableAnchorCoords
) {
    val cardHeight = cardWidth * 1.46f
    val cardCorner = cardWidth * 0.14f

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .onGloballyPositioned { coords ->
                    anchors.discardPileCenter = anchors.centerOf(coords)
                }
                .scale(discardPopScale)
        ) {
            if (topIsWild) {
                Box(
                    modifier = Modifier
                        .size(width = cardWidth + 14.dp, height = cardHeight + 14.dp)
                        .scale(wildHaloPulse)
                        .clip(RoundedCornerShape(cardCorner + 5.dp))
                        .background(activeSuperColor.copy(alpha = 0.32f))
                        .border(
                            width = 4.dp,
                            color = activeSuperColor,
                            shape = RoundedCornerShape(cardCorner + 5.dp)
                        )
                )
            }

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
        if (!compact) {
            Spacer(modifier = Modifier.height(8.dp))
            ActiveColorPill(
                color = snapshot.activeColor,
                superColor = activeSuperColor,
                textColor = activeTextColor,
                emphasized = topIsWild
            )
        }
    }
}

@Composable
private fun ActiveColorPill(
    color: CardColor,
    superColor: Color,
    textColor: Color,
    emphasized: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (emphasized) superColor else cardAccentColor(color),
        border = BorderStroke(if (emphasized) 3.dp else 2.dp, Color.White),
        shadowElevation = if (emphasized) 8.dp else 4.dp,
        modifier = if (emphasized) {
            Modifier.shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = superColor, spotColor = superColor)
        } else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(textColor)
                    .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
            )
            Text(
                text = if (emphasized) "MATCH ${color.displayName().uppercase()}" else color.displayName(),
                style = MaterialTheme.typography.labelMedium,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Dedicated, unmistakable counter showing how many cards are in YOUR OWN HAND
 * with a joyful scale bounce whenever cards are drawn or played.
 */
@Composable
private fun MyHandCountPill(
    cardCount: Int,
    calledUno: Boolean,
    isDarkSide: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(cardCount) {
        popScale.snapTo(1.22f)
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        )
    }

    val isUno = cardCount == 1
    val bgColor = when {
        isUno -> GoldStar
        isDarkSide -> Color(0xFF392873)
        else -> Color(0xFF0E3C2F)
    }
    val borderColor = when {
        isUno -> Color.White
        isDarkSide -> FlipTeal
        else -> Color.White.copy(alpha = 0.55f)
    }
    val textColor = if (isUno) NavyDeep else Color.White

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isUno) 2.5.dp else 1.5.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = modifier
            .scale(popScale.value)
            .testTag("my_hand_count_badge")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 9.dp else 11.dp,
                vertical = if (compact) 4.dp else 6.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Style,
                contentDescription = "Your hand card count",
                tint = if (isUno) UnoRed else GoldStar,
                modifier = Modifier.size(if (compact) 16.dp else 18.dp)
            )
            Text(
                text = when {
                    isUno && calledUno -> "My Cards: 1 · UNO!"
                    else -> "My Cards: $cardCount"
                },
                style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                color = textColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CompactLandscapeHandRow(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    hasPlayableCard: Boolean,
    newlyAddedCardIds: Set<String>,
    anchors: TableAnchorCoords,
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

    val turnHint = buildTurnHint(snapshot, hasPlayableCard, canPass, currentTurnName)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(min = 136.dp, max = 172.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (snapshot.isMyTurn) {
                    if (isDark) FlipTeal else GoldStar
                } else {
                    Color.Black.copy(alpha = 0.34f)
                },
                shadowElevation = if (snapshot.isMyTurn) 4.dp else 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    myState?.let {
                        AvatarBadge(avatarId = it.player.avatarId, size = 24.dp, ringWidth = 1.5.dp)
                    }
                    Column {
                        Text(
                            text = if (snapshot.isMyTurn) "Your Turn!" else "$currentTurnName's turn",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (snapshot.isMyTurn) NavyDeep else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (snapshot.isMyTurn) {
                            Text(
                                text = turnHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Clear My Cards Counter in Horizontal Mode
            MyHandCountPill(
                cardCount = snapshot.myHand.size,
                calledUno = myState?.calledUno == true,
                isDarkSide = isDark,
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (canPass) {
                Button(
                    onClick = onPassClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pass_turn_button")
                ) {
                    Icon(Icons.Rounded.Forward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.game_pass_turn), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }

            if (canCallUno) {
                Button(
                    onClick = onCallUnoClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = UnoRed, contentColor = GoldStar),
                    border = BorderStroke(2.dp, GoldStar),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_uno_button")
                ) {
                    Text(
                        text = stringResource(R.string.game_call_uno),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        HandCardsContainer(
            snapshot = snapshot,
            cardWidth = cardWidth,
            compact = true,
            newlyAddedCardIds = newlyAddedCardIds,
            anchors = anchors,
            onCardClick = onCardClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlayerHandDock(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    hasPlayableCard: Boolean,
    newlyAddedCardIds: Set<String>,
    anchors: TableAnchorCoords,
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
    val turnHint = buildTurnHint(snapshot, hasPlayableCard, canPass, currentTurnName)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                shadowElevation = if (snapshot.isMyTurn) 6.dp else 0.dp,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
                    Column {
                        Text(
                            text = if (snapshot.isMyTurn) {
                                stringResource(R.string.game_your_turn)
                            } else {
                                "$currentTurnName's turn…"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (snapshot.isMyTurn) NavyDeep else Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (snapshot.isMyTurn) {
                            Text(
                                text = turnHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Always-visible unmistakable My Cards badge!
                MyHandCountPill(
                    cardCount = snapshot.myHand.size,
                    calledUno = myState?.calledUno == true,
                    isDarkSide = isDark,
                    compact = false
                )

                if (canPass) {
                    Button(
                        onClick = onPassClick,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("pass_turn_button")
                    ) {
                        Icon(Icons.Rounded.Forward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.game_pass_turn), maxLines = 1)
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
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("call_uno_button")
                    ) {
                        Text(
                            text = stringResource(R.string.game_call_uno),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        HandCardsContainer(
            snapshot = snapshot,
            cardWidth = cardWidth,
            compact = false,
            newlyAddedCardIds = newlyAddedCardIds,
            anchors = anchors,
            onCardClick = onCardClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun HandCardsContainer(
    snapshot: ClientGameSnapshot,
    cardWidth: Dp,
    compact: Boolean,
    newlyAddedCardIds: Set<String>,
    anchors: TableAnchorCoords,
    onCardClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = snapshot.activeSide == CardSide.DARK
    val listState = rememberLazyListState()
    val cardSpacing = when {
        snapshot.myHand.size <= 5 -> 6.dp
        snapshot.myHand.size <= 7 -> 0.dp
        else -> (-8).dp
    }

    // Smoothly scroll to newly drawn card(s) so kids immediately see what arrived in their hand!
    LaunchedEffect(newlyAddedCardIds, snapshot.drawnCardIdToPlay) {
        val focusId = snapshot.drawnCardIdToPlay ?: newlyAddedCardIds.firstOrNull()
        if (focusId != null) {
            val idx = snapshot.myHand.indexOfFirst { it.id == focusId }
            if (idx >= 0) {
                listState.animateScrollToItem(idx)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 18.dp else 24.dp),
        color = Color.Black.copy(alpha = 0.22f),
        border = BorderStroke(
            width = if (snapshot.isMyTurn) 2.dp else 1.dp,
            color = if (snapshot.isMyTurn) {
                (if (isDark) FlipTeal else GoldStar).copy(alpha = 0.85f)
            } else {
                Color.White.copy(alpha = 0.14f)
            }
        ),
        modifier = modifier.onGloballyPositioned { coords ->
            anchors.myHandCenter = anchors.centerOf(coords)
        }
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = if (compact) 6.dp else 10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(cardSpacing, Alignment.CenterHorizontally)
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
                val isNew = card.id in newlyAddedCardIds
                val liftOffset by animateDpAsState(
                    targetValue = when {
                        playable -> if (compact) (-8).dp else (-12).dp
                        isNew -> (-6).dp
                        else -> 0.dp
                    },
                    animationSpec = spring(dampingRatio = 0.65f),
                    label = "card_lift"
                )

                Box(
                    modifier = Modifier
                        .padding(top = if (compact) 8.dp else 14.dp, bottom = 2.dp)
                        .offset(y = liftOffset)
                ) {
                    UnoCardFaceView(
                        face = card.faceFor(snapshot.activeSide),
                        side = snapshot.activeSide,
                        width = cardWidth,
                        highlighted = playable || isNew,
                        dimmed = snapshot.isMyTurn && !playable && !isNew,
                        onClick = if (playable) {
                            { onCardClick(card.id) }
                        } else null,
                        modifier = Modifier.testTag("hand_card_${card.id}")
                    )

                    if (isNew) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GoldStar,
                            border = BorderStroke(1.5.dp, NavyDeep),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-8).dp)
                        ) {
                            Text(
                                text = "NEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildTurnHint(
    snapshot: ClientGameSnapshot,
    hasPlayableCard: Boolean,
    canPass: Boolean,
    currentTurnName: String
): String = when {
    !snapshot.isMyTurn -> "$currentTurnName's turn…"
    canPass -> "Play drawn card or Pass"
    snapshot.pendingDrawCount > 0 && hasPlayableCard -> "Stack +${snapshot.pendingDrawCount} or Tap Draw!"
    snapshot.pendingDrawCount > 0 -> "Tap Draw Pile for +${snapshot.pendingDrawCount}!"
    !hasPlayableCard -> "No match — Tap Draw Pile!"
    else -> "Tap a glowing card!"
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
    val accent = superHighlightColor(color)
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
                color = contrastTextFor(color),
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
                .fillMaxWidth(0.92f)
                .widthIn(max = 520.dp)
                .padding(horizontal = 8.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = "Winner trophy",
                    tint = UnoYellow,
                    modifier = Modifier.size(50.dp)
                )

                if (winner != null) {
                    AvatarBadge(
                        avatarId = winner.player.avatarId,
                        size = 68.dp,
                        ringColor = GoldStar,
                        ringWidth = 4.dp
                    )
                    Text(
                        text = "${winner.player.name} Wins!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    snapshot.rankings.forEach { entry ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (entry.rank == 1) Color(0xFFFFF8E1) else Color(0xFFF5F7FB),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${entry.rank}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (entry.rank == 1) FlipOrange else NavyDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(34.dp)
                                )
                                AvatarBadge(avatarId = entry.player.avatarId, size = 32.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = entry.player.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (entry.remainingCards == 0) {
                                        "WINNER!"
                                    } else {
                                        "${entry.remainingCards} left"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (entry.remainingCards == 0) UnoGreen else Color(0xFF5A647E),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (isHost) {
                    // Responsive action buttons: stack cleanly on portrait phones, side-by-side on landscape & tablets!
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stackVertically = !isSolo && maxWidth < 360.dp

                        if (stackVertically) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onPlayAgain,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = UnoGreen),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("play_again_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.game_play_again),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Button(
                                    onClick = onReturnToLobby,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("back_to_lobby_button")
                                ) {
                                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.game_back_lobby),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = onPlayAgain,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = UnoGreen),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("play_again_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.game_play_again),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                if (!isSolo) {
                                    Button(
                                        onClick = onReturnToLobby,
                                        shape = RoundedCornerShape(18.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .testTag("back_to_lobby_button")
                                    ) {
                                        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.game_back_lobby),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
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
