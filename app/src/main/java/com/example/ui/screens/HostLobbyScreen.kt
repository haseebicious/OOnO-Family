package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameMode
import com.example.game.PlayerPublicState
import com.example.game.UnoGameEngine
import com.example.ui.components.AvatarBadge
import com.example.ui.theme.FlipPurple
import com.example.ui.theme.FlipTeal
import com.example.ui.theme.GoldStar
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.UnoBlue
import com.example.ui.theme.UnoGreen
import com.example.ui.theme.UnoRed
import com.example.ui.theme.WarmCream
import com.example.viewmodel.UnoAppUiState

@Composable
fun HostLobbyScreen(
    uiState: UnoAppUiState,
    onChangeMode: (GameMode) -> Unit,
    onToggleStackRule: (Boolean) -> Unit,
    onAddBot: () -> Unit,
    onRemovePlayer: (String) -> Unit,
    onStartGame: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val snapshot = uiState.snapshot
    val players = snapshot?.players.orEmpty()
    val mode = snapshot?.mode ?: uiState.selectedMode
    val stackEnabled = snapshot?.rules?.stackDrawCards ?: true
    val canStart = players.size >= UnoGameEngine.MIN_PLAYERS
    val canAddBot = players.size < UnoGameEngine.MAX_PLAYERS

    Scaffold(containerColor = Color.Transparent) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (mode == GameMode.FLIP) {
                            listOf(Color(0xFF191138), Color(0xFF281959))
                        } else {
                            listOf(WarmCream, Color(0xFFEAF4FF))
                        }
                    )
                )
                .padding(innerPadding)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 720.dp
                val isDarkBg = mode == GameMode.FLIP
                val headerTextColor = if (isDarkBg) Color.White else NavyDeep

                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (isWide) 32.dp else 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDarkBg) Color.White.copy(alpha = 0.14f) else Color.White,
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("host_lobby_back")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Home",
                                    tint = headerTextColor
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.lobby_host_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = headerTextColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Ask everyone to connect to the same home Wi-Fi and tap Join!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDarkBg) Color(0xFFCFC7EE) else InkMuted
                            )
                        }
                    }

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RoomSettingsPanel(
                                mode = mode,
                                stackEnabled = stackEnabled,
                                ipAddress = uiState.hostIpAddress,
                                port = uiState.hostPort,
                                onChangeMode = onChangeMode,
                                onToggleStackRule = onToggleStackRule,
                                modifier = Modifier.weight(0.95f)
                            )
                            PlayersRosterPanel(
                                players = players,
                                canAddBot = canAddBot,
                                onAddBot = onAddBot,
                                onRemovePlayer = onRemovePlayer,
                                modifier = Modifier.weight(1.05f)
                            )
                        }
                    } else {
                        RoomSettingsPanel(
                            mode = mode,
                            stackEnabled = stackEnabled,
                            ipAddress = uiState.hostIpAddress,
                            port = uiState.hostPort,
                            onChangeMode = onChangeMode,
                            onToggleStackRule = onToggleStackRule,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PlayersRosterPanel(
                            players = players,
                            canAddBot = canAddBot,
                            onAddBot = onAddBot,
                            onRemovePlayer = onRemovePlayer,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Big Start Game Button
                    Button(
                        onClick = onStartGame,
                        enabled = canStart,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mode == GameMode.FLIP) FlipTeal else UnoGreen,
                            contentColor = if (mode == GameMode.FLIP) NavyDeep else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .testTag("start_game_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (canStart) {
                                stringResource(R.string.lobby_start_game)
                            } else {
                                stringResource(R.string.lobby_need_players)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoomSettingsPanel(
    mode: GameMode,
    stackEnabled: Boolean,
    ipAddress: String,
    port: Int,
    onChangeMode: (GameMode) -> Unit,
    onToggleStackRule: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "wifi_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Wi-Fi Broadcast Status Box
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFEAF6FF),
                border = BorderStroke(1.5.dp, UnoBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(UnoBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.WifiTethering,
                            contentDescription = "Broadcasting on Wi-Fi",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.lobby_your_wifi_ip),
                            style = MaterialTheme.typography.labelMedium,
                            color = UnoBlue
                        )
                        Text(
                            text = ipAddress,
                            style = MaterialTheme.typography.headlineMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Auto-discoverable on Wi-Fi · Port $port",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                }
            }

            // Mode Switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Game Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkDark,
                    fontWeight = FontWeight.Bold
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == GameMode.CLASSIC,
                        onClick = { onChangeMode(GameMode.CLASSIC) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("lobby_mode_classic")
                    ) {
                        Text("Classic UNO")
                    }
                    SegmentedButton(
                        selected = mode == GameMode.FLIP,
                        onClick = { onChangeMode(GameMode.FLIP) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("lobby_mode_flip")
                    ) {
                        Text("UNO Flip!")
                    }
                }
            }

            // Stack Draw Rule Toggle
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFF6F8FC),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.lobby_stack_draw_rule),
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkDark,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Pass bigger draw stacks to the next player!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = stackEnabled,
                        onCheckedChange = onToggleStackRule,
                        modifier = Modifier.testTag("stack_rule_switch")
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayersRosterPanel(
    players: List<PlayerPublicState>,
    canAddBot: Boolean,
    onAddBot: () -> Unit,
    onRemovePlayer: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Players (${players.size}/${UnoGameEngine.MAX_PLAYERS})",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDark,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalButton(
                    onClick = onAddBot,
                    enabled = canAddBot,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("add_bot_button")
                ) {
                    Icon(Icons.Rounded.SmartToy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.lobby_add_bot))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                players.forEach { entry ->
                    val info = entry.player
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFF6F8FC),
                        border = BorderStroke(
                            1.dp,
                            if (info.isHost) GoldStar else Color(0xFFE0E6F2)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarBadge(avatarId = info.avatarId, size = 44.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = info.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkDark,
                                    fontWeight = FontWeight.Bold
                                )
                                val badgeText = when {
                                    info.isHost -> "Host Tablet"
                                    info.isBot -> "Friendly Bot"
                                    else -> "Joined on Wi-Fi"
                                }
                                val badgeColor = when {
                                    info.isHost -> UnoRed
                                    info.isBot -> FlipPurple
                                    else -> UnoGreen
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeColor
                                )
                            }
                            if (!info.isHost) {
                                IconButton(
                                    onClick = { onRemovePlayer(info.id) },
                                    modifier = Modifier.testTag("remove_player_${info.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove ${info.name}",
                                        tint = InkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
