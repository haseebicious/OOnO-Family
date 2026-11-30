package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.CardSide
import com.example.ui.components.RulesDialog
import com.example.ui.screens.GameTableScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HostLobbyScreen
import com.example.ui.screens.JoinLobbyScreen
import com.example.ui.theme.UnoFamilyTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.UnoAppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UnoFamilyRoot()
        }
    }
}

@Composable
fun UnoFamilyRoot(
    viewModel: UnoAppViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDarkTable = uiState.screen == AppScreen.GAME_TABLE &&
        uiState.snapshot?.activeSide == CardSide.DARK

    UnoFamilyTheme(darkSideActive = isDarkTable) {
        when (uiState.screen) {
            AppScreen.HOME -> HomeScreen(
                uiState = uiState,
                onSelectMode = viewModel::selectMode,
                onHostWifi = viewModel::openHostLobby,
                onJoinWifi = viewModel::openJoinLobby,
                onPlaySolo = viewModel::startSoloVsBots,
                onToggleSound = viewModel::toggleSound,
                onOpenRules = { viewModel.setShowRulesDialog(true) },
                onOpenProfile = { viewModel.setShowProfileDialog(true) },
                onSaveProfile = viewModel::saveProfile,
                onDismissProfile = { viewModel.setShowProfileDialog(false) },
                onDismissError = viewModel::dismissError
            )

            AppScreen.HOST_LOBBY -> HostLobbyScreen(
                uiState = uiState,
                onChangeMode = viewModel::hostChangeMode,
                onToggleStackRule = viewModel::hostToggleStackRule,
                onAddBot = viewModel::hostAddBot,
                onRemovePlayer = viewModel::hostRemovePlayer,
                onStartGame = viewModel::hostStartGame,
                onBack = viewModel::leaveSessionToHome
            )

            AppScreen.JOIN_LOBBY -> JoinLobbyScreen(
                uiState = uiState,
                onRefreshRooms = viewModel::refreshRooms,
                onJoinRoom = viewModel::joinRoom,
                onConnectByIp = viewModel::connectToHostIp,
                onDismissError = viewModel::dismissError,
                onBack = viewModel::leaveSessionToHome
            )

            AppScreen.GAME_TABLE -> GameTableScreen(
                uiState = uiState,
                onCardClick = viewModel::onCardClicked,
                onDrawClick = viewModel::onDrawCardClicked,
                onPassClick = viewModel::onPassTurnClicked,
                onCallUnoClick = viewModel::onCallUnoClicked,
                onCatchUnoClick = viewModel::onCatchUnoClicked,
                onWildColorSelected = viewModel::onWildColorSelected,
                onDismissWildPicker = viewModel::dismissWildPicker,
                onPlayAgain = viewModel::hostPlayAgain,
                onReturnToLobby = viewModel::hostReturnToLobby,
                onLeaveToHome = viewModel::leaveSessionToHome,
                onToggleSound = viewModel::toggleSound,
                onOpenRules = { viewModel.setShowRulesDialog(true) }
            )
        }

        if (uiState.showRulesDialog) {
            RulesDialog(
                initialMode = uiState.snapshot?.mode ?: uiState.selectedMode,
                onDismiss = { viewModel.setShowRulesDialog(false) }
            )
        }
    }
}
