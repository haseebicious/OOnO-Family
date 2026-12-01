package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsManager
import com.example.data.PlayerPrefsRepository
import com.example.data.PlayerProfile
import com.example.game.BotAction
import com.example.game.CardColor
import com.example.game.ClientGameSnapshot
import com.example.game.EventType
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameRules
import com.example.game.PlayerInfo
import com.example.game.UnoGameEngine
import com.example.network.ClientActionType
import com.example.network.ClientPacket
import com.example.network.DiscoveredRoom
import com.example.network.LanClientConnection
import com.example.network.LanDiscoveryManager
import com.example.network.LanHostServer
import com.example.network.LanPorts
import com.example.network.RoomBeacon
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    HOST_LOBBY,
    JOIN_LOBBY,
    GAME_TABLE
}

enum class SessionRole {
    NONE,
    SOLO,
    WIFI_HOST,
    WIFI_CLIENT
}

data class UnoAppUiState(
    val screen: AppScreen = AppScreen.HOME,
    val selectedMode: GameMode = GameMode.CLASSIC,
    val sessionRole: SessionRole = SessionRole.NONE,
    val profile: PlayerProfile = PlayerProfile("p_local", "Player", 0, true),
    val hostIpAddress: String = "",
    val hostPort: Int = LanPorts.DEFAULT_TCP_PORT,
    val discoveredRooms: List<DiscoveredRoom> = emptyList(),
    val isConnectingToHost: Boolean = false,
    val isConnectedToHost: Boolean = false,
    val snapshot: ClientGameSnapshot? = null,
    val pendingWildCardId: String? = null,
    val errorBanner: String? = null,
    val showRulesDialog: Boolean = false,
    val showProfileDialog: Boolean = false
)

class UnoAppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PlayerPrefsRepository(application)
    private val soundManager = SoundEffectsManager(viewModelScope)
    private val discoveryManager = LanDiscoveryManager(application, viewModelScope)
    private val engine = UnoGameEngine()

    private var hostServer: LanHostServer? = null
    private var clientConnection: LanClientConnection? = null
    private var botRunnerJob: Job? = null
    private var lastHandledEventId: Long = -1L

    private val _uiState = MutableStateFlow(UnoAppUiState())
    val uiState: StateFlow<UnoAppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsRepo.ensurePlayerIdInitialized()
            prefsRepo.profileFlow.collect { profile ->
                soundManager.isEnabled = profile.soundEnabled
                _uiState.update { it.copy(profile = profile) }
            }
        }
        viewModelScope.launch {
            discoveryManager.discoveredRooms.collect { rooms ->
                _uiState.update { it.copy(discoveredRooms = rooms) }
            }
        }
    }

    fun selectMode(mode: GameMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun setShowRulesDialog(show: Boolean) {
        _uiState.update { it.copy(showRulesDialog = show) }
    }

    fun setShowProfileDialog(show: Boolean) {
        _uiState.update { it.copy(showProfileDialog = show) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun saveProfile(name: String, avatarId: Int) {
        viewModelScope.launch {
            prefsRepo.updateProfile(name, avatarId)
            _uiState.update { it.copy(showProfileDialog = false) }
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.profile.soundEnabled
        soundManager.isEnabled = next
        viewModelScope.launch {
            prefsRepo.setSoundEnabled(next)
        }
    }

    // -------------------------------------------------------------------------
    // Solo vs Bots Mode
    // -------------------------------------------------------------------------
    fun startSoloVsBots() {
        cleanupSession()
        val state = _uiState.value
        val hostPlayer = PlayerInfo(
            id = state.profile.playerId,
            name = state.profile.name,
            avatarId = state.profile.avatarId,
            isBot = false,
            isHost = true,
            isConnected = true
        )
        engine.resetLobby(hostPlayer, state.selectedMode, GameRules(stackDrawCards = true))
        repeat(3) { engine.addBot() }
        engine.startGame()

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME_TABLE,
                sessionRole = SessionRole.SOLO,
                errorBanner = null,
                pendingWildCardId = null
            )
        }
        publishHostSnapshots()
        scheduleBotCheck()
    }

    // -------------------------------------------------------------------------
    // Host Wi-Fi Room
    // -------------------------------------------------------------------------
    fun openHostLobby() {
        cleanupSession()
        val state = _uiState.value
        val hostPlayer = PlayerInfo(
            id = state.profile.playerId,
            name = state.profile.name,
            avatarId = state.profile.avatarId,
            isBot = false,
            isHost = true,
            isConnected = true
        )
        engine.resetLobby(hostPlayer, state.selectedMode, GameRules(stackDrawCards = true))

        val server = LanHostServer(
            scope = viewModelScope,
            onClientPacket = { packet -> handleIncomingClientPacket(packet) },
            onClientDisconnected = { disconnectedPlayerId ->
                if (engine.removePlayer(disconnectedPlayerId)) {
                    publishHostSnapshots()
                    scheduleBotCheck()
                }
            }
        )
        val boundPort = runCatching { server.start(LanPorts.DEFAULT_TCP_PORT) }.getOrElse {
            _uiState.update {
                it.copy(errorBanner = "Could not start Wi-Fi room. Please check your Wi-Fi connection.")
            }
            return
        }
        hostServer = server

        val ipAddress = LanDiscoveryManager.getLocalWifiIpAddress()
        discoveryManager.startAdvertising {
            RoomBeacon(
                hostId = state.profile.playerId,
                hostName = _uiState.value.profile.name,
                hostAvatarId = _uiState.value.profile.avatarId,
                mode = engine.getMode(),
                playerCount = engine.getPlayerCount(),
                maxPlayers = UnoGameEngine.MAX_PLAYERS,
                tcpPort = boundPort,
                inProgress = engine.getPhase() != GamePhase.LOBBY
            )
        }

        _uiState.update {
            it.copy(
                screen = AppScreen.HOST_LOBBY,
                sessionRole = SessionRole.WIFI_HOST,
                hostIpAddress = ipAddress,
                hostPort = boundPort,
                errorBanner = null,
                pendingWildCardId = null
            )
        }
        publishHostSnapshots()
    }

    fun hostChangeMode(mode: GameMode) {
        if (!isLocalHost()) return
        engine.setMode(mode)
        _uiState.update { it.copy(selectedMode = mode) }
        publishHostSnapshots()
    }

    fun hostToggleStackRule(enabled: Boolean) {
        if (!isLocalHost()) return
        engine.setRules(GameRules(stackDrawCards = enabled))
        publishHostSnapshots()
    }

    fun hostAddBot() {
        if (!isLocalHost()) return
        if (engine.addBot()) {
            publishHostSnapshots()
        }
    }

    fun hostRemovePlayer(playerId: String) {
        if (!isLocalHost()) return
        if (engine.removePlayer(playerId)) {
            publishHostSnapshots()
        }
    }

    fun hostStartGame() {
        if (!isLocalHost()) return
        if (engine.startGame()) {
            _uiState.update {
                it.copy(
                    screen = AppScreen.GAME_TABLE,
                    pendingWildCardId = null,
                    errorBanner = null
                )
            }
            publishHostSnapshots()
            scheduleBotCheck()
        }
    }

    fun hostPlayAgain() {
        if (!isLocalHost()) return
        if (engine.startGame()) {
            _uiState.update { it.copy(pendingWildCardId = null) }
            publishHostSnapshots()
            scheduleBotCheck()
        }
    }

    fun hostReturnToLobby() {
        if (!isLocalHost()) return
        botRunnerJob?.cancel()
        engine.returnToLobby()
        val nextScreen = if (_uiState.value.sessionRole == SessionRole.SOLO) {
            AppScreen.HOME
        } else {
            AppScreen.HOST_LOBBY
        }
        if (nextScreen == AppScreen.HOME) {
            leaveSessionToHome()
        } else {
            _uiState.update { it.copy(screen = AppScreen.HOST_LOBBY, pendingWildCardId = null) }
            publishHostSnapshots()
        }
    }

    // -------------------------------------------------------------------------
    // Join Wi-Fi Room
    // -------------------------------------------------------------------------
    fun openJoinLobby() {
        cleanupSession()
        discoveryManager.startDiscovering()
        _uiState.update {
            it.copy(
                screen = AppScreen.JOIN_LOBBY,
                sessionRole = SessionRole.WIFI_CLIENT,
                isConnectingToHost = false,
                isConnectedToHost = false,
                snapshot = null,
                errorBanner = null,
                pendingWildCardId = null
            )
        }
    }

    fun refreshRooms() {
        discoveryManager.startDiscovering()
    }

    fun joinRoom(room: DiscoveredRoom) {
        connectToHostIp(room.hostAddress, room.tcpPort)
    }

    fun connectToHostIp(ipInput: String, port: Int = LanPorts.DEFAULT_TCP_PORT) {
        val trimmed = ipInput.trim()
        if (trimmed.isBlank()) {
            _uiState.update { it.copy(errorBanner = "Please enter the Host's Wi-Fi IP address.") }
            return
        }

        // Allow optional IP:port input
        val parts = trimmed.split(":")
        val hostIp = parts[0].trim()
        val parsedPort = parts.getOrNull(1)?.toIntOrNull() ?: port

        val profile = _uiState.value.profile
        clientConnection?.disconnect(silent = true)

        _uiState.update {
            it.copy(
                isConnectingToHost = true,
                isConnectedToHost = false,
                errorBanner = null
            )
        }

        val connection = LanClientConnection(
            scope = viewModelScope,
            onSnapshot = { snapshot ->
                handleClientSnapshot(snapshot)
            },
            onConnected = {
                _uiState.update {
                    it.copy(isConnectingToHost = false, isConnectedToHost = true, errorBanner = null)
                }
            },
            onDisconnected = { reason ->
                _uiState.update { current ->
                    if (current.screen == AppScreen.HOME) {
                        current
                    } else {
                        current.copy(
                            screen = AppScreen.JOIN_LOBBY,
                            isConnectingToHost = false,
                            isConnectedToHost = false,
                            snapshot = null,
                            pendingWildCardId = null,
                            errorBanner = reason
                        )
                    }
                }
            }
        )
        clientConnection = connection
        connection.connect(
            hostIp = hostIp,
            port = parsedPort,
            joinPacket = ClientPacket(
                type = ClientActionType.JOIN,
                playerId = profile.playerId,
                playerName = profile.name,
                avatarId = profile.avatarId
            )
        )
    }

    // -------------------------------------------------------------------------
    // Gameplay Actions (Unified for Solo, Wi-Fi Host, and Wi-Fi Client)
    // -------------------------------------------------------------------------
    fun onCardClicked(cardId: String) {
        val snap = _uiState.value.snapshot ?: return
        if (!snap.isMyTurn) return
        val card = snap.myHand.firstOrNull { it.id == cardId } ?: return
        val face = card.faceFor(snap.activeSide)
        if (face.value.isWild()) {
            _uiState.update { it.copy(pendingWildCardId = cardId) }
        } else {
            submitPlayCard(cardId, null)
        }
    }

    fun onWildColorSelected(color: CardColor) {
        val cardId = _uiState.value.pendingWildCardId ?: return
        _uiState.update { it.copy(pendingWildCardId = null) }
        submitPlayCard(cardId, color)
    }

    fun dismissWildPicker() {
        _uiState.update { it.copy(pendingWildCardId = null) }
    }

    private fun submitPlayCard(cardId: String, chosenColor: CardColor?) {
        val myId = _uiState.value.profile.playerId
        if (isLocalHost()) {
            if (engine.playCard(myId, cardId, chosenColor)) {
                publishHostSnapshots()
                scheduleBotCheck()
            }
        } else {
            clientConnection?.send(
                ClientPacket(
                    type = ClientActionType.PLAY_CARD,
                    playerId = myId,
                    cardId = cardId,
                    chosenColor = chosenColor
                )
            )
        }
    }

    fun onDrawCardClicked() {
        val myId = _uiState.value.profile.playerId
        if (isLocalHost()) {
            if (engine.drawCard(myId)) {
                publishHostSnapshots()
                scheduleBotCheck()
            }
        } else {
            clientConnection?.send(
                ClientPacket(type = ClientActionType.DRAW_CARD, playerId = myId)
            )
        }
    }

    fun onPassTurnClicked() {
        val myId = _uiState.value.profile.playerId
        if (isLocalHost()) {
            if (engine.passTurn(myId)) {
                publishHostSnapshots()
                scheduleBotCheck()
            }
        } else {
            clientConnection?.send(
                ClientPacket(type = ClientActionType.PASS_TURN, playerId = myId)
            )
        }
    }

    fun onCallUnoClicked() {
        val myId = _uiState.value.profile.playerId
        if (isLocalHost()) {
            if (engine.callUno(myId)) {
                publishHostSnapshots()
            }
        } else {
            clientConnection?.send(
                ClientPacket(type = ClientActionType.CALL_UNO, playerId = myId)
            )
        }
    }

    fun onCatchUnoClicked(targetPlayerId: String) {
        val myId = _uiState.value.profile.playerId
        if (isLocalHost()) {
            if (engine.catchUno(myId, targetPlayerId)) {
                publishHostSnapshots()
            }
        } else {
            clientConnection?.send(
                ClientPacket(
                    type = ClientActionType.CATCH_UNO,
                    playerId = myId,
                    targetPlayerId = targetPlayerId
                )
            )
        }
    }

    fun leaveSessionToHome() {
        val myId = _uiState.value.profile.playerId
        if (_uiState.value.sessionRole == SessionRole.WIFI_CLIENT) {
            clientConnection?.send(ClientPacket(type = ClientActionType.LEAVE, playerId = myId))
        }
        cleanupSession()
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                sessionRole = SessionRole.NONE,
                isConnectingToHost = false,
                isConnectedToHost = false,
                snapshot = null,
                pendingWildCardId = null,
                errorBanner = null
            )
        }
    }

    // -------------------------------------------------------------------------
    // Internal Host & Client Synchronization
    // -------------------------------------------------------------------------
    private fun handleIncomingClientPacket(packet: ClientPacket) {
        if (!isLocalHost()) return
        when (packet.type) {
            ClientActionType.JOIN -> {
                val player = PlayerInfo(
                    id = packet.playerId,
                    name = (packet.playerName ?: "Player").take(16),
                    avatarId = (packet.avatarId ?: 0).coerceIn(0, 7),
                    isBot = false,
                    isHost = false,
                    isConnected = true
                )
                val accepted = engine.addOrReconnectPlayer(player)
                if (accepted) {
                    publishHostSnapshots()
                    scheduleBotCheck()
                } else {
                    hostServer?.sendErrorToPlayer(
                        packet.playerId,
                        "This room is full or already playing a game."
                    )
                }
            }

            ClientActionType.PLAY_CARD -> {
                val cardId = packet.cardId ?: return
                if (engine.playCard(packet.playerId, cardId, packet.chosenColor)) {
                    publishHostSnapshots()
                    scheduleBotCheck()
                }
            }

            ClientActionType.DRAW_CARD -> {
                if (engine.drawCard(packet.playerId)) {
                    publishHostSnapshots()
                    scheduleBotCheck()
                }
            }

            ClientActionType.PASS_TURN -> {
                if (engine.passTurn(packet.playerId)) {
                    publishHostSnapshots()
                    scheduleBotCheck()
                }
            }

            ClientActionType.CALL_UNO -> {
                if (engine.callUno(packet.playerId)) {
                    publishHostSnapshots()
                }
            }

            ClientActionType.CATCH_UNO -> {
                val target = packet.targetPlayerId ?: return
                if (engine.catchUno(packet.playerId, target)) {
                    publishHostSnapshots()
                }
            }

            ClientActionType.LEAVE -> {
                if (engine.removePlayer(packet.playerId)) {
                    publishHostSnapshots()
                    scheduleBotCheck()
                }
            }

            ClientActionType.PING -> Unit
        }
    }

    private fun handleClientSnapshot(snapshot: ClientGameSnapshot) {
        triggerEventSound(snapshot)
        _uiState.update { current ->
            val targetScreen = when (snapshot.phase) {
                GamePhase.LOBBY -> AppScreen.JOIN_LOBBY
                GamePhase.PLAYING, GamePhase.GAME_OVER -> AppScreen.GAME_TABLE
            }
            current.copy(
                screen = targetScreen,
                selectedMode = snapshot.mode,
                isConnectingToHost = false,
                isConnectedToHost = true,
                snapshot = snapshot,
                pendingWildCardId = if (snapshot.isMyTurn) current.pendingWildCardId else null
            )
        }
    }

    private fun publishHostSnapshots() {
        val myId = _uiState.value.profile.playerId
        val localSnapshot = engine.snapshotFor(myId)
        triggerEventSound(localSnapshot)
        _uiState.update { it.copy(snapshot = localSnapshot) }

        val server = hostServer ?: return
        for (pid in engine.allPlayerIds()) {
            if (pid != myId && !pid.startsWith("bot_")) {
                server.sendSnapshotToPlayer(pid, engine.snapshotFor(pid))
            }
        }
    }

    private fun scheduleBotCheck() {
        botRunnerJob?.cancel()
        if (!isLocalHost()) return
        if (engine.getPhase() != GamePhase.PLAYING) return

        val currentTurn = engine.getCurrentTurnPlayer() ?: return
        if (!currentTurn.isBot) return

        botRunnerJob = viewModelScope.launch {
            delay(1050L)
            if (engine.getPhase() != GamePhase.PLAYING) return@launch
            val stillTurn = engine.getCurrentTurnPlayer() ?: return@launch
            if (!stillTurn.isBot) return@launch

            val action = engine.computeBotAction(stillTurn.id) ?: return@launch
            val changed = when (action.type) {
                BotAction.Type.PLAY_CARD -> {
                    action.cardId?.let { engine.playCard(stillTurn.id, it, action.chosenColor) } ?: false
                }
                BotAction.Type.DRAW_CARD -> engine.drawCard(stillTurn.id)
                BotAction.Type.PASS_TURN -> engine.passTurn(stillTurn.id)
                BotAction.Type.CALL_UNO -> engine.callUno(stillTurn.id)
                BotAction.Type.CATCH_UNO -> {
                    action.targetPlayerId?.let { engine.catchUno(stillTurn.id, it) } ?: false
                }
            }
            if (changed) {
                publishHostSnapshots()
                scheduleBotCheck()
            }
        }
    }

    private fun triggerEventSound(snapshot: ClientGameSnapshot) {
        val ev = snapshot.lastEvent ?: return
        if (ev.id == lastHandledEventId) return
        lastHandledEventId = ev.id
        when (ev.type) {
            EventType.PLAY -> soundManager.playCard()
            EventType.DRAW -> soundManager.playDraw()
            EventType.COLOR_CHANGE, EventType.SKIP, EventType.REVERSE, EventType.SKIP_EVERYONE, EventType.WILD_DRAW_COLOR ->
                soundManager.playSpecial()
            EventType.FLIP_TO_DARK -> soundManager.playFlip(toDark = true)
            EventType.FLIP_TO_LIGHT -> soundManager.playFlip(toDark = false)
            EventType.UNO_CALL -> soundManager.playUnoShout()
            EventType.CATCH_PENALTY -> soundManager.playPenalty()
            EventType.WIN -> soundManager.playWinFanfare()
            EventType.INFO -> Unit
        }
    }

    private fun isLocalHost(): Boolean =
        _uiState.value.sessionRole == SessionRole.SOLO ||
            _uiState.value.sessionRole == SessionRole.WIFI_HOST

    private fun cleanupSession() {
        botRunnerJob?.cancel()
        botRunnerJob = null
        discoveryManager.stopAll()
        hostServer?.stop()
        hostServer = null
        clientConnection?.disconnect(silent = true)
        clientConnection = null
        lastHandledEventId = -1L
    }

    override fun onCleared() {
        cleanupSession()
        super.onCleared()
    }
}
