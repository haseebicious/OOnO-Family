package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ClientGameSnapshot
import com.example.game.GameMode
import com.example.network.DiscoveredRoom
import com.example.ui.components.AvatarBadge
import com.example.ui.theme.FlipPurple
import com.example.ui.theme.FlipTeal
import com.example.ui.theme.InkDark
import com.example.ui.theme.InkMuted
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.UnoBlue
import com.example.ui.theme.UnoGreen
import com.example.ui.theme.UnoRed
import com.example.ui.theme.WarmCream
import com.example.viewmodel.UnoAppUiState

@Composable
fun JoinLobbyScreen(
    uiState: UnoAppUiState,
    onRefreshRooms: () -> Unit,
    onJoinRoom: (DiscoveredRoom) -> Unit,
    onConnectByIp: (String) -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var manualIp by remember { mutableStateOf("") }

    Scaffold(containerColor = Color.Transparent) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(WarmCream, Color(0xFFEAF4FF))))
                .padding(innerPadding)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 680.dp

                Column(
                    modifier = Modifier
                        .widthIn(max = 920.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (isWide) 32.dp else 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("join_lobby_back")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to Home",
                                    tint = NavyDeep
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.isConnectedToHost) {
                                    "Joined Family Room!"
                                } else {
                                    stringResource(R.string.lobby_join_title)
                                },
                                style = MaterialTheme.typography.headlineLarge,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.isConnectedToHost) {
                                    stringResource(R.string.lobby_waiting_host)
                                } else {
                                    stringResource(R.string.lobby_scanning)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )
                        }
                        if (!uiState.isConnectedToHost) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 2.dp
                            ) {
                                IconButton(
                                    onClick = onRefreshRooms,
                                    modifier = Modifier.testTag("refresh_rooms_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Refresh nearby games",
                                        tint = UnoBlue
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.errorBanner != null) {
                        ErrorBannerCard(
                            message = uiState.errorBanner,
                            onDismiss = onDismissError
                        )
                    }

                    val snap = uiState.snapshot
                    if (uiState.isConnectedToHost && snap != null) {
                        WaitingForHostCard(snapshot = snap)
                    } else if (uiState.isConnectingToHost) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = Color.White,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                CircularProgressIndicator(color = UnoBlue)
                                Text(
                                    text = "Connecting to family room…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkDark
                                )
                            }
                        }
                    } else {
                        // Discovered Rooms List
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = Color.White,
                            shadowElevation = 5.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Wifi, contentDescription = null, tint = UnoBlue)
                                    Text(
                                        text = "Nearby Home Wi-Fi Games",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = InkDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (uiState.discoveredRooms.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color(0xFFF5F8FD),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(32.dp),
                                                strokeWidth = 3.dp,
                                                color = UnoBlue
                                            )
                                            Text(
                                                text = stringResource(R.string.lobby_no_rooms),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = InkMuted
                                            )
                                        }
                                    }
                                } else {
                                    uiState.discoveredRooms.forEach { room ->
                                        DiscoveredRoomCard(
                                            room = room,
                                            onJoin = { onJoinRoom(room) }
                                        )
                                    }
                                }
                            }
                        }

                        // Manual IP Entry Card (Reliable Fallback)
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = Color.White,
                            shadowElevation = 4.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.lobby_manual_ip_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Look at the Room Wi-Fi Address shown on the Host's tablet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = manualIp,
                                        onValueChange = { manualIp = it },
                                        placeholder = { Text(stringResource(R.string.lobby_manual_ip_hint)) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("manual_ip_input")
                                    )
                                    Button(
                                        onClick = { onConnectByIp(manualIp) },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                                        modifier = Modifier
                                            .height(56.dp)
                                            .testTag("manual_ip_connect_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.lobby_connect),
                                            style = MaterialTheme.typography.labelLarge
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
}

@Composable
private fun DiscoveredRoomCard(
    room: DiscoveredRoom,
    onJoin: () -> Unit
) {
    val isFlip = room.mode == GameMode.FLIP
    Surface(
        onClick = onJoin,
        shape = RoundedCornerShape(20.dp),
        color = if (isFlip) Color(0xFFF3EEFF) else Color(0xFFFFF6F0),
        border = BorderStroke(2.dp, if (isFlip) FlipPurple.copy(alpha = 0.5f) else UnoRed.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("discovered_room_${room.hostId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBadge(avatarId = room.hostAvatarId, size = 52.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${room.hostName}'s Room",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkDark,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isFlip) FlipPurple else UnoRed
                    ) {
                        Text(
                            text = if (isFlip) "UNO Flip!" else "Classic UNO",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${room.playerCount}/${room.maxPlayers} players · ${room.hostAddress}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                }
            }
            Button(
                onClick = onJoin,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFlip) FlipPurple else UnoGreen
                )
            ) {
                Text("Join")
            }
        }
    }
}

@Composable
private fun WaitingForHostCard(snapshot: ClientGameSnapshot) {
    val isFlip = snapshot.mode == GameMode.FLIP
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isFlip) FlipPurple else UnoRed
                ) {
                    Text(
                        text = if (isFlip) "UNO Flip!" else "Classic UNO",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = if (isFlip) FlipTeal else UnoBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Ready!",
                        style = MaterialTheme.typography.titleMedium,
                        color = UnoGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = "Players in Room (${snapshot.players.size})",
                style = MaterialTheme.typography.titleLarge,
                color = InkDark,
                fontWeight = FontWeight.Bold
            )

            snapshot.players.forEach { p ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF6F8FC),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AvatarBadge(avatarId = p.player.avatarId, size = 42.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = p.player.name + if (p.player.id == snapshot.myPlayerId) " (You)" else "",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkDark,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (p.player.isHost) {
                            Text(
                                text = "Host",
                                style = MaterialTheme.typography.labelMedium,
                                color = UnoRed
                            )
                        } else if (p.player.isBot) {
                            Text(
                                text = "Bot",
                                style = MaterialTheme.typography.labelMedium,
                                color = FlipPurple
                            )
                        }
                    }
                }
            }
        }
    }
}
