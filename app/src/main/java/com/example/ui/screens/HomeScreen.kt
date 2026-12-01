package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.GameMode
import com.example.ui.components.AvatarBadge
import com.example.ui.components.AvatarCatalog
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
fun HomeScreen(
    uiState: UnoAppUiState,
    onSelectMode: (GameMode) -> Unit,
    onHostWifi: () -> Unit,
    onJoinWifi: () -> Unit,
    onPlaySolo: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenProfile: () -> Unit,
    onSaveProfile: (String, Int) -> Unit,
    onDismissProfile: () -> Unit,
    onDismissError: () -> Unit
) {
    Scaffold(
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            WarmCream,
                            Color(0xFFFFF3E0),
                            Color(0xFFEAF4FF)
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 640.dp
                val isShortLandscape = isWide && maxHeight < 520.dp
                val bannerHeight = when {
                    isShortLandscape -> 102.dp
                    isWide -> 158.dp
                    else -> 144.dp
                }
                val actionCardHeight = if (isShortLandscape) 72.dp else 88.dp

                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = if (isWide) 28.dp else 18.dp,
                            vertical = if (isShortLandscape) 10.dp else 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (isShortLandscape) 12.dp else 18.dp)
                ) {
                    // Responsive Header Bar (never wraps "Family" vertically on phones!)
                    HomeHeaderBar(
                        profile = uiState.profile,
                        isWide = isWide,
                        isShortLandscape = isShortLandscape,
                        onOpenProfile = onOpenProfile,
                        onToggleSound = onToggleSound,
                        onOpenRules = onOpenRules
                    )

                    if (uiState.errorBanner != null) {
                        ErrorBannerCard(
                            message = uiState.errorBanner,
                            onDismiss = onDismissError
                        )
                    }

                    // Mode Choice Section
                    Column(verticalArrangement = Arrangement.spacedBy(if (isShortLandscape) 8.dp else 12.dp)) {
                        if (!isShortLandscape) {
                            Text(
                                text = stringResource(R.string.choose_game_mode),
                                style = MaterialTheme.typography.headlineMedium,
                                color = InkDark,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(if (isShortLandscape) 14.dp else 20.dp)
                            ) {
                                GameModeCard(
                                    mode = GameMode.CLASSIC,
                                    selected = uiState.selectedMode == GameMode.CLASSIC,
                                    bannerHeight = bannerHeight,
                                    compact = isShortLandscape,
                                    onClick = { onSelectMode(GameMode.CLASSIC) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_classic_card")
                                )
                                GameModeCard(
                                    mode = GameMode.FLIP,
                                    selected = uiState.selectedMode == GameMode.FLIP,
                                    bannerHeight = bannerHeight,
                                    compact = isShortLandscape,
                                    onClick = { onSelectMode(GameMode.FLIP) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_flip_card")
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                GameModeCard(
                                    mode = GameMode.CLASSIC,
                                    selected = uiState.selectedMode == GameMode.CLASSIC,
                                    bannerHeight = bannerHeight,
                                    compact = false,
                                    onClick = { onSelectMode(GameMode.CLASSIC) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mode_classic_card")
                                )
                                GameModeCard(
                                    mode = GameMode.FLIP,
                                    selected = uiState.selectedMode == GameMode.FLIP,
                                    bannerHeight = bannerHeight,
                                    compact = false,
                                    onClick = { onSelectMode(GameMode.FLIP) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mode_flip_card")
                                )
                            }
                        }
                    }

                    // Action Buttons (Host Wi-Fi, Join Wi-Fi, Play Solo vs Bots)
                    val modeAccent = if (uiState.selectedMode == GameMode.FLIP) FlipPurple else UnoRed
                    val secondaryAccent = if (uiState.selectedMode == GameMode.FLIP) FlipTeal else UnoBlue

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(if (isShortLandscape) 12.dp else 16.dp)
                        ) {
                            PlayActionCard(
                                title = stringResource(R.string.play_wifi_host),
                                subtitle = "Create a room on home Wi-Fi",
                                icon = Icons.Rounded.WifiTethering,
                                containerColor = modeAccent,
                                contentColor = Color.White,
                                height = actionCardHeight,
                                compact = isShortLandscape,
                                onClick = onHostWifi,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("host_wifi_button")
                            )
                            PlayActionCard(
                                title = stringResource(R.string.play_wifi_join),
                                subtitle = "Join a family tablet nearby",
                                icon = Icons.Rounded.Search,
                                containerColor = secondaryAccent,
                                contentColor = if (uiState.selectedMode == GameMode.FLIP) NavyDeep else Color.White,
                                height = actionCardHeight,
                                compact = isShortLandscape,
                                onClick = onJoinWifi,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_wifi_button")
                            )
                            PlayActionCard(
                                title = stringResource(R.string.play_solo_bots),
                                subtitle = "Practice right now with bots",
                                icon = Icons.Rounded.SmartToy,
                                containerColor = UnoGreen,
                                contentColor = Color.White,
                                height = actionCardHeight,
                                compact = isShortLandscape,
                                onClick = onPlaySolo,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("play_solo_button")
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PlayActionCard(
                                title = stringResource(R.string.play_wifi_host),
                                subtitle = "Create a room on home Wi-Fi",
                                icon = Icons.Rounded.WifiTethering,
                                containerColor = modeAccent,
                                contentColor = Color.White,
                                height = actionCardHeight,
                                compact = false,
                                onClick = onHostWifi,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("host_wifi_button")
                            )
                            PlayActionCard(
                                title = stringResource(R.string.play_wifi_join),
                                subtitle = "Join a family tablet nearby",
                                icon = Icons.Rounded.Search,
                                containerColor = secondaryAccent,
                                contentColor = if (uiState.selectedMode == GameMode.FLIP) NavyDeep else Color.White,
                                height = actionCardHeight,
                                compact = false,
                                onClick = onJoinWifi,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_wifi_button")
                            )
                            PlayActionCard(
                                title = stringResource(R.string.play_solo_bots),
                                subtitle = "Practice right now with friendly bots",
                                icon = Icons.Rounded.SmartToy,
                                containerColor = UnoGreen,
                                contentColor = Color.White,
                                height = actionCardHeight,
                                compact = false,
                                onClick = onPlaySolo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("play_solo_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }

    if (uiState.showProfileDialog) {
        EditProfileDialog(
            currentName = uiState.profile.name,
            currentAvatarId = uiState.profile.avatarId,
            onSave = onSaveProfile,
            onDismiss = onDismissProfile
        )
    }
}

@Composable
private fun HomeHeaderBar(
    profile: PlayerProfile,
    isWide: Boolean,
    isShortLandscape: Boolean,
    onOpenProfile: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenRules: () -> Unit
) {
    if (isWide) {
        // Wide Tablet / Horizontal Phone single-row header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                BrandLogoRow(compact = isShortLandscape)
                if (!isShortLandscape) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileChip(
                    profile = profile,
                    compact = isShortLandscape,
                    onClick = onOpenProfile
                )

                FilledTonalButton(
                    onClick = onOpenRules,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(
                        horizontal = if (isShortLandscape) 12.dp else 14.dp,
                        vertical = if (isShortLandscape) 8.dp else 10.dp
                    ),
                    modifier = Modifier.testTag("home_rules_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.rules_button),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                SoundCircleButton(
                    soundEnabled = profile.soundEnabled,
                    onClick = onToggleSound
                )
            }
        }
    } else {
        // Portrait Phone 2-row header: Brand + icons on Row 1, Profile bar + subtitle on Row 2
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandLogoRow(compact = false)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp
                    ) {
                        IconButton(
                            onClick = onOpenRules,
                            modifier = Modifier.testTag("home_rules_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = "How to Play",
                                tint = NavyDeep
                            )
                        }
                    }

                    SoundCircleButton(
                        soundEnabled = profile.soundEnabled,
                        onClick = onToggleSound
                    )
                }
            }

            // Friendly Player Profile Card + Subtitle on Portrait
            Surface(
                onClick = onOpenProfile,
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 3.dp,
                border = BorderStroke(1.5.dp, Color(0xFFDCE3F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_profile_chip")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarBadge(avatarId = profile.avatarId, size = 42.dp, ringWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = InkDark,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = UnoBlue.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit profile",
                                tint = UnoBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.edit_profile),
                                style = MaterialTheme.typography.labelMedium,
                                color = UnoBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandLogoRow(compact: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = UnoRed,
            shadowElevation = 4.dp
        ) {
            Text(
                text = "UNO",
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                color = GoldStar,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(
                    horizontal = if (compact) 10.dp else 12.dp,
                    vertical = if (compact) 3.dp else 4.dp
                )
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Family",
            style = if (compact) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displayMedium,
            color = NavyDeep,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun ProfileChip(
    profile: PlayerProfile,
    compact: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        shadowElevation = 3.dp,
        border = BorderStroke(1.5.dp, Color(0xFFDCE3F0)),
        modifier = Modifier.testTag("edit_profile_chip")
    ) {
        Row(
            modifier = Modifier.padding(
                start = 6.dp,
                end = 12.dp,
                top = if (compact) 4.dp else 5.dp,
                bottom = if (compact) 4.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBadge(
                avatarId = profile.avatarId,
                size = if (compact) 32.dp else 38.dp,
                ringWidth = 2.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleMedium,
                color = InkDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Edit profile",
                tint = UnoBlue,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SoundCircleButton(
    soundEnabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag("home_sound_toggle")
        ) {
            Icon(
                imageVector = if (soundEnabled) {
                    Icons.AutoMirrored.Rounded.VolumeUp
                } else {
                    Icons.AutoMirrored.Rounded.VolumeOff
                },
                contentDescription = if (soundEnabled) "Mute sound" else "Unmute sound",
                tint = if (soundEnabled) UnoBlue else InkMuted
            )
        }
    }
}

@Composable
private fun GameModeCard(
    mode: GameMode,
    selected: Boolean,
    bannerHeight: Dp,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isFlip = mode == GameMode.FLIP
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.015f else 0.985f,
        animationSpec = spring(dampingRatio = 0.65f),
        label = "mode_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected && isFlip -> FlipTeal
            selected && !isFlip -> UnoRed
            else -> Color.White.copy(alpha = 0.7f)
        },
        label = "mode_border"
    )
    val elevation by animateDpAsState(
        targetValue = if (selected) 10.dp else 3.dp,
        label = "mode_elevation"
    )

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(if (compact) 22.dp else 28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = BorderStroke(if (selected) 3.5.dp else 2.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (isFlip) Color(0xFF1D133B) else Color.White
        ),
        modifier = modifier.scale(scale)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bannerHeight)
            ) {
                Image(
                    painter = painterResource(
                        id = if (isFlip) {
                            R.drawable.img_mode_flip_1796033286198
                        } else {
                            R.drawable.img_mode_classic_1796033285758
                        }
                    ),
                    contentDescription = if (isFlip) "UNO Flip artwork" else "Classic UNO artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.15f), Color.Transparent, Color.Black.copy(alpha = 0.35f))
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (isFlip) FlipPurple else UnoRed,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(if (compact) 10.dp else 14.dp)
                ) {
                    Text(
                        text = if (isFlip) "2-SIDED · LIGHT & DARK" else "CLASSIC · 108 CARDS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = if (isFlip) FlipTeal else GoldStar,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(if (compact) 10.dp else 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = NavyDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Selected",
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(
                    horizontal = if (compact) 14.dp else 20.dp,
                    vertical = if (compact) 10.dp else 14.dp
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(
                        if (isFlip) R.string.mode_flip_title else R.string.mode_classic_title
                    ),
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                    color = if (isFlip) Color.White else InkDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(
                        if (isFlip) R.string.mode_flip_desc else R.string.mode_classic_desc
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isFlip) Color(0xFFD5CEF2) else InkMuted,
                    maxLines = if (compact) 2 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PlayActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    height: Dp,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(if (compact) 20.dp else 24.dp),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 6.dp,
        modifier = modifier.height(height)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 12.dp else 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 42.dp else 52.dp)
                    .clip(RoundedCornerShape(if (compact) 13.dp else 16.dp))
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(if (compact) 24.dp else 30.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    color = contentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ErrorBannerCard(
    message: String,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFFEBEE),
        border = BorderStroke(1.5.dp, UnoRed),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF9C1616),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onDismiss) {
                Text("OK", color = UnoRed, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    currentName: String,
    currentAvatarId: Int,
    onSave: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember { mutableStateOf(currentName) }
    var selectedAvatar by remember { mutableIntStateOf(currentAvatarId) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.your_player_badge),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 16) nameInput = it },
                    label = { Text(stringResource(R.string.player_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                Text(
                    text = stringResource(R.string.pick_avatar_label),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AvatarCatalog.all.forEach { avatar ->
                        val isPicked = avatar.id == selectedAvatar
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isPicked) UnoBlue.copy(alpha = 0.14f) else Color.Transparent
                                )
                                .border(
                                    width = if (isPicked) 2.5.dp else 0.dp,
                                    color = if (isPicked) UnoBlue else Color.Transparent,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { selectedAvatar = avatar.id }
                                .padding(8.dp)
                                .testTag("avatar_option_${avatar.id}")
                        ) {
                            AvatarBadge(
                                avatarId = avatar.id,
                                size = 50.dp,
                                ringColor = if (isPicked) GoldStar else Color.White,
                                ringWidth = if (isPicked) 3.dp else 2.dp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = avatar.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(nameInput, selectedAvatar) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = UnoBlue),
                        modifier = Modifier.testTag("save_profile_button")
                    ) {
                        Text(stringResource(R.string.save_profile))
                    }
                }
            }
        }
    }
}
