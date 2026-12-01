package com.example.game

import kotlin.random.Random

data class BotAction(
    val type: Type,
    val cardId: String? = null,
    val chosenColor: CardColor? = null,
    val targetPlayerId: String? = null
) {
    enum class Type {
        PLAY_CARD,
        DRAW_CARD,
        PASS_TURN,
        CALL_UNO,
        CATCH_UNO
    }
}

class UnoGameEngine(
    private val random: Random = Random.Default
) {
    companion object {
        const val MAX_PLAYERS = 6
        const val MIN_PLAYERS = 2
        private const val INITIAL_HAND_SIZE = 7
        private val BOT_PROFILES = listOf(
            "Bot Fox" to 1,
            "Bot Dino" to 2,
            "Bot Owl" to 4,
            "Bot Panda" to 0,
            "Bot Lion" to 6,
            "Bot Bunny" to 5
        )
    }

    private data class InternalPlayer(
        var info: PlayerInfo,
        val hand: MutableList<UnoCard> = mutableListOf(),
        var calledUno: Boolean = false,
        var canBeCaught: Boolean = false
    )

    private var mode: GameMode = GameMode.CLASSIC
    private var rules: GameRules = GameRules(stackDrawCards = true)
    private var phase: GamePhase = GamePhase.LOBBY
    private var activeSide: CardSide = CardSide.LIGHT

    private val players = mutableListOf<InternalPlayer>()
    private val drawPile = mutableListOf<UnoCard>()
    private val discardPile = mutableListOf<UnoCard>()

    private var activeColor: CardColor = CardColor.RED
    private var currentTurnIndex: Int = 0
    private var direction: Int = 1
    private var pendingDrawCount: Int = 0
    private var drawnCardIdToPlay: String? = null
    private var winnerId: String? = null
    private var rankings: List<PlayerRanking> = emptyList()
    private var eventCounter: Long = 0L
    private var lastEvent: LastEvent? = null
    private var flipCount: Int = 0
    private var botCounter: Int = 0

    @Synchronized
    fun resetLobby(hostPlayer: PlayerInfo, initialMode: GameMode, initialRules: GameRules = GameRules()) {
        mode = initialMode
        rules = initialRules
        phase = GamePhase.LOBBY
        activeSide = CardSide.LIGHT
        players.clear()
        players += InternalPlayer(hostPlayer.copy(isHost = true, isBot = false, isConnected = true))
        drawPile.clear()
        discardPile.clear()
        activeColor = CardColor.RED
        currentTurnIndex = 0
        direction = 1
        pendingDrawCount = 0
        drawnCardIdToPlay = null
        winnerId = null
        rankings = emptyList()
        flipCount = 0
        botCounter = 0
        emitEvent("${hostPlayer.name} opened the room!", EventType.INFO)
    }

    @Synchronized
    fun setMode(newMode: GameMode) {
        if (phase != GamePhase.LOBBY) return
        mode = newMode
        val label = if (newMode == GameMode.FLIP) "UNO Flip!" else "Classic UNO"
        emitEvent("Game mode switched to $label", EventType.INFO)
    }

    @Synchronized
    fun setRules(newRules: GameRules) {
        if (phase != GamePhase.LOBBY) return
        rules = newRules
    }

    @Synchronized
    fun getMode(): GameMode = mode

    @Synchronized
    fun getPhase(): GamePhase = phase

    @Synchronized
    fun getPlayerCount(): Int = players.size

    @Synchronized
    fun getCurrentTurnPlayer(): PlayerInfo? =
        if (phase == GamePhase.PLAYING && players.isNotEmpty()) {
            players[currentTurnIndex % players.size].info
        } else null

    @Synchronized
    fun addOrReconnectPlayer(player: PlayerInfo): Boolean {
        val existing = players.firstOrNull { it.info.id == player.id }
        if (existing != null) {
            existing.info = existing.info.copy(
                name = player.name,
                avatarId = player.avatarId,
                isBot = false,
                isConnected = true
            )
            emitEvent("${player.name} reconnected!", EventType.INFO)
            return true
        }
        if (phase != GamePhase.LOBBY || players.size >= MAX_PLAYERS) return false
        players += InternalPlayer(player.copy(isHost = false, isBot = false, isConnected = true))
        emitEvent("${player.name} joined the room!", EventType.INFO)
        return true
    }

    @Synchronized
    fun addBot(): Boolean {
        if (phase != GamePhase.LOBBY || players.size >= MAX_PLAYERS) return false
        val usedNames = players.map { it.info.name }.toSet()
        val chosen = BOT_PROFILES.firstOrNull { it.first !in usedNames }
            ?: ("Bot ${players.size + 1}" to (players.size % 8))
        botCounter++
        val botInfo = PlayerInfo(
            id = "bot_$botCounter",
            name = chosen.first,
            avatarId = chosen.second,
            isBot = true,
            isHost = false,
            isConnected = true
        )
        players += InternalPlayer(botInfo)
        emitEvent("${botInfo.name} joined!", EventType.INFO)
        return true
    }

    @Synchronized
    fun removePlayer(playerId: String): Boolean {
        val idx = players.indexOfFirst { it.info.id == playerId }
        if (idx == -1 || players[idx].info.isHost) return false
        val removed = players[idx]
        if (phase == GamePhase.LOBBY) {
            players.removeAt(idx)
            emitEvent("${removed.info.name} left the room.", EventType.INFO)
            return true
        } else {
            // During active play, let a friendly bot take over so the match continues smoothly
            removed.info = removed.info.copy(isBot = true, isConnected = false)
            emitEvent("${removed.info.name} paused — a Bot is filling in!", EventType.INFO)
            return true
        }
    }

    @Synchronized
    fun returnToLobby() {
        phase = GamePhase.LOBBY
        activeSide = CardSide.LIGHT
        drawPile.clear()
        discardPile.clear()
        pendingDrawCount = 0
        drawnCardIdToPlay = null
        winnerId = null
        rankings = emptyList()
        flipCount = 0
        // Remove disconnected players who dropped mid-game
        players.removeAll { !it.info.isConnected && !it.info.isHost }
        players.forEach {
            it.hand.clear()
            it.calledUno = false
            it.canBeCaught = false
        }
        emitEvent("Back in the room! Ready for another round?", EventType.INFO)
    }

    @Synchronized
    fun startGame(): Boolean {
        if (players.size < MIN_PLAYERS) return false
        activeSide = CardSide.LIGHT
        direction = 1
        pendingDrawCount = 0
        drawnCardIdToPlay = null
        winnerId = null
        rankings = emptyList()
        flipCount = 0

        drawPile.clear()
        discardPile.clear()
        val fullDeck = if (mode == GameMode.FLIP) {
            UnoDeckFactory.createFlipDeck(random)
        } else {
            UnoDeckFactory.createClassicDeck(random)
        }
        drawPile.addAll(fullDeck)

        players.forEach { p ->
            p.hand.clear()
            p.calledUno = false
            p.canBeCaught = false
            repeat(INITIAL_HAND_SIZE) {
                drawFromPile()?.let { p.hand.add(it) }
            }
        }

        // Start with a clean numbered card so the opening turn is simple for kids
        val starterIdx = drawPile.indexOfFirst { card ->
            val f = card.faceFor(CardSide.LIGHT)
            !f.value.isWild() && f.value.drawAmount() == 0 &&
                f.value != CardValue.SKIP && f.value != CardValue.REVERSE && f.value != CardValue.FLIP
        }.takeIf { it >= 0 } ?: 0

        val starterCard = drawPile.removeAt(starterIdx)
        discardPile.add(starterCard)
        val starterFace = starterCard.faceFor(CardSide.LIGHT)
        activeColor = if (starterFace.color == CardColor.WILD) CardColor.RED else starterFace.color

        currentTurnIndex = random.nextInt(players.size)
        phase = GamePhase.PLAYING
        val firstName = players[currentTurnIndex].info.name
        val modeLabel = if (mode == GameMode.FLIP) "UNO Flip!" else "Classic UNO"
        emitEvent("$modeLabel started! $firstName goes first!", EventType.INFO)
        return true
    }

    @Synchronized
    fun canPlayCard(playerId: String, cardId: String): Boolean {
        if (phase != GamePhase.PLAYING) return false
        val currentPlayer = players.getOrNull(currentTurnIndex) ?: return false
        if (currentPlayer.info.id != playerId) return false
        val card = currentPlayer.hand.firstOrNull { it.id == cardId } ?: return false
        val top = discardPile.lastOrNull() ?: return false
        return isCardLegallyPlayable(
            card = card,
            topDiscard = top,
            activeColor = activeColor,
            activeSide = activeSide,
            pendingDrawCount = pendingDrawCount,
            rules = rules,
            drawnCardIdToPlay = drawnCardIdToPlay
        )
    }

    @Synchronized
    fun playCard(playerId: String, cardId: String, chosenColor: CardColor? = null): Boolean {
        if (!canPlayCard(playerId, cardId)) return false
        val player = players[currentTurnIndex]
        val cardIdx = player.hand.indexOfFirst { it.id == cardId }
        if (cardIdx == -1) return false

        val card = player.hand.removeAt(cardIdx)
        val face = card.faceFor(activeSide)

        val validPalette = CardColor.paletteFor(activeSide)
        val resolvedColor = if (face.value.isWild()) {
            chosenColor?.takeIf { it in validPalette } ?: validPalette.first()
        } else {
            face.color
        }

        // Playing a card ends any previous player's catch window
        players.forEach { other ->
            if (other.info.id != playerId) {
                other.canBeCaught = false
            }
        }

        discardPile.add(card)
        drawnCardIdToPlay = null
        activeColor = resolvedColor

        // Check UNO vulnerability when dropping to 1 card
        if (player.hand.size == 1) {
            if (!player.calledUno) {
                player.canBeCaught = true
            }
        } else {
            player.calledUno = false
            player.canBeCaught = false
        }

        // Check Victory!
        if (player.hand.isEmpty()) {
            finishGame(player)
            return true
        }

        // Resolve card effects
        when (face.value) {
            CardValue.FLIP -> {
                val nextSide = if (activeSide == CardSide.LIGHT) CardSide.DARK else CardSide.LIGHT
                activeSide = nextSide
                flipCount++
                // Flip the discard pile over just like physical UNO Flip
                if (discardPile.size > 1) {
                    discardPile.reverse()
                }
                val newTop = discardPile.last()
                val newTopFace = newTop.faceFor(activeSide)
                val newPalette = CardColor.paletteFor(activeSide)
                activeColor = if (newTopFace.color in newPalette) {
                    newTopFace.color
                } else {
                    newPalette[random.nextInt(newPalette.size)]
                }
                pendingDrawCount = 0
                val flipEvent = if (activeSide == CardSide.DARK) EventType.FLIP_TO_DARK else EventType.FLIP_TO_LIGHT
                val sideBanner = if (activeSide == CardSide.DARK) {
                    "${player.info.name} played FLIP! Welcome to the DARK SIDE!"
                } else {
                    "${player.info.name} played FLIP! Back to the LIGHT SIDE!"
                }
                advanceTurn(1)
                emitEvent(
                    message = sideBanner,
                    type = flipEvent,
                    highlightColor = activeColor,
                    actorPlayerId = player.info.id,
                    playedCard = card
                )
            }

            CardValue.SKIP -> {
                val skipped = players[nextIndex(1)]
                advanceTurn(2)
                emitEvent(
                    message = "${player.info.name} skipped ${skipped.info.name}!",
                    type = EventType.SKIP,
                    actorPlayerId = player.info.id,
                    targetPlayerId = skipped.info.id,
                    playedCard = card
                )
            }

            CardValue.SKIP_EVERYONE -> {
                // Current player immediately plays again!
                emitEvent(
                    message = "${player.info.name} skipped EVERYONE! Go again!",
                    type = EventType.SKIP_EVERYONE,
                    actorPlayerId = player.info.id,
                    playedCard = card
                )
            }

            CardValue.REVERSE -> {
                if (players.size == 2) {
                    val skipped = players[nextIndex(1)]
                    advanceTurn(2)
                    emitEvent(
                        message = "${player.info.name} reversed & skipped ${skipped.info.name}!",
                        type = EventType.REVERSE,
                        actorPlayerId = player.info.id,
                        targetPlayerId = skipped.info.id,
                        playedCard = card
                    )
                } else {
                    direction = -direction
                    advanceTurn(1)
                    emitEvent(
                        message = "${player.info.name} reversed direction!",
                        type = EventType.REVERSE,
                        actorPlayerId = player.info.id,
                        playedCard = card
                    )
                }
            }

            CardValue.DRAW_ONE,
            CardValue.DRAW_TWO,
            CardValue.WILD_DRAW_TWO,
            CardValue.WILD_DRAW_FOUR,
            CardValue.DRAW_FIVE -> {
                val amount = face.value.drawAmount()
                if (rules.stackDrawCards) {
                    pendingDrawCount += amount
                    val nextPlayer = players[nextIndex(1)]
                    advanceTurn(1)
                    val colorHint = if (face.value.isWild()) " → ${resolvedColor.displayName()}" else ""
                    emitEvent(
                        message = "${player.info.name} played +$amount$colorHint! Stack is +$pendingDrawCount for ${nextPlayer.info.name}!",
                        type = if (face.value.isWild()) EventType.COLOR_CHANGE else EventType.PLAY,
                        highlightColor = if (face.value.isWild()) resolvedColor else null,
                        actorPlayerId = player.info.id,
                        playedCard = card
                    )
                } else {
                    val victim = players[nextIndex(1)]
                    val drawn = drawCardsFor(victim, amount)
                    advanceTurn(2)
                    val colorHint = if (face.value.isWild()) " → ${resolvedColor.displayName()}" else ""
                    emitEvent(
                        message = "${player.info.name} played +$amount$colorHint! ${victim.info.name} drew $drawn!",
                        type = if (face.value.isWild()) EventType.COLOR_CHANGE else EventType.DRAW,
                        highlightColor = if (face.value.isWild()) resolvedColor else null,
                        actorPlayerId = player.info.id,
                        targetPlayerId = victim.info.id,
                        cardsMoved = drawn,
                        playedCard = card
                    )
                }
            }

            CardValue.WILD_DRAW_COLOR -> {
                val victim = players[nextIndex(1)]
                var drawnCount = 0
                val safetyCap = 12
                while (drawnCount < safetyCap) {
                    val drawn = drawFromPile() ?: break
                    victim.hand.add(drawn)
                    drawnCount++
                    if (drawn.faceFor(activeSide).color == resolvedColor) {
                        break
                    }
                }
                victim.calledUno = false
                victim.canBeCaught = false
                advanceTurn(2)
                emitEvent(
                    message = "${player.info.name} changed color to ${resolvedColor.displayName()}! ${victim.info.name} drew $drawnCount!",
                    type = EventType.WILD_DRAW_COLOR,
                    highlightColor = resolvedColor,
                    actorPlayerId = player.info.id,
                    targetPlayerId = victim.info.id,
                    cardsMoved = drawnCount,
                    playedCard = card
                )
            }

            CardValue.WILD -> {
                advanceTurn(1)
                emitEvent(
                    message = "${player.info.name} changed color to ${resolvedColor.displayName()}!",
                    type = EventType.COLOR_CHANGE,
                    highlightColor = resolvedColor,
                    actorPlayerId = player.info.id,
                    playedCard = card
                )
            }

            else -> {
                advanceTurn(1)
                emitEvent(
                    message = "${player.info.name} played ${face.color.displayName()} ${face.value.shortLabel()}",
                    type = EventType.PLAY,
                    actorPlayerId = player.info.id,
                    playedCard = card
                )
            }
        }
        return true
    }

    @Synchronized
    fun drawCard(playerId: String): Boolean {
        if (phase != GamePhase.PLAYING) return false
        val player = players.getOrNull(currentTurnIndex) ?: return false
        if (player.info.id != playerId) return false
        if (drawnCardIdToPlay != null) return false

        // Absorbing a stacked draw penalty
        if (pendingDrawCount > 0) {
            val count = pendingDrawCount
            pendingDrawCount = 0
            val drawn = drawCardsFor(player, count)
            advanceTurn(1)
            emitEvent(
                message = "${player.info.name} drew $drawn cards!",
                type = EventType.DRAW,
                actorPlayerId = player.info.id,
                targetPlayerId = player.info.id,
                cardsMoved = drawn
            )
            return true
        }

        // Standard single-card draw
        val drawnCard = drawFromPile()
        if (drawnCard == null) {
            advanceTurn(1)
            emitEvent("Deck empty — ${player.info.name} passed.", EventType.INFO)
            return true
        }

        player.hand.add(drawnCard)
        player.calledUno = false
        player.canBeCaught = false

        val top = discardPile.lastOrNull()
        val playableNow = top != null && isCardLegallyPlayable(
            card = drawnCard,
            topDiscard = top,
            activeColor = activeColor,
            activeSide = activeSide,
            pendingDrawCount = 0,
            rules = rules,
            drawnCardIdToPlay = null
        )

        if (playableNow) {
            drawnCardIdToPlay = drawnCard.id
            emitEvent(
                message = "${player.info.name} drew a playable card!",
                type = EventType.DRAW,
                actorPlayerId = player.info.id,
                targetPlayerId = player.info.id,
                cardsMoved = 1
            )
        } else {
            advanceTurn(1)
            emitEvent(
                message = "${player.info.name} drew a card.",
                type = EventType.DRAW,
                actorPlayerId = player.info.id,
                targetPlayerId = player.info.id,
                cardsMoved = 1
            )
        }
        return true
    }

    @Synchronized
    fun passTurn(playerId: String): Boolean {
        if (phase != GamePhase.PLAYING) return false
        val player = players.getOrNull(currentTurnIndex) ?: return false
        if (player.info.id != playerId || drawnCardIdToPlay == null) return false

        drawnCardIdToPlay = null
        advanceTurn(1)
        emitEvent("${player.info.name} kept the card and passed.", EventType.INFO)
        return true
    }

    @Synchronized
    fun callUno(playerId: String): Boolean {
        if (phase != GamePhase.PLAYING) return false
        val player = players.firstOrNull { it.info.id == playerId } ?: return false
        if (player.hand.size !in 1..2 || player.calledUno) return false

        player.calledUno = true
        player.canBeCaught = false
        emitEvent("${player.info.name} shouted UNO!", EventType.UNO_CALL)
        return true
    }

    @Synchronized
    fun catchUno(catcherId: String, targetPlayerId: String): Boolean {
        if (phase != GamePhase.PLAYING || catcherId == targetPlayerId) return false
        val catcher = players.firstOrNull { it.info.id == catcherId } ?: return false
        val target = players.firstOrNull { it.info.id == targetPlayerId } ?: return false
        if (!target.canBeCaught || target.hand.size != 1) return false

        val drawn = drawCardsFor(target, 2)
        emitEvent(
            message = "${catcher.info.name} caught ${target.info.name}! +$drawn penalty cards!",
            type = EventType.CATCH_PENALTY,
            actorPlayerId = catcher.info.id,
            targetPlayerId = target.info.id,
            cardsMoved = drawn
        )
        return true
    }

    /**
     * Picks an intelligent, kid-friendly action for a Bot player on its turn.
     */
    @Synchronized
    fun computeBotAction(botId: String): BotAction? {
        if (phase != GamePhase.PLAYING) return null
        val bot = players.getOrNull(currentTurnIndex) ?: return null
        if (bot.info.id != botId || !bot.info.isBot) return null

        // Occasionally catch a forgetful player (55% chance so it feels fair and fun)
        val vulnerable = players.firstOrNull { it.info.id != botId && it.canBeCaught && it.hand.size == 1 }
        if (vulnerable != null && random.nextFloat() < 0.55f) {
            return BotAction(BotAction.Type.CATCH_UNO, targetPlayerId = vulnerable.info.id)
        }

        // If bot already drew a playable card, play it right away
        val drawnId = drawnCardIdToPlay
        if (drawnId != null) {
            val drawnCard = bot.hand.firstOrNull { it.id == drawnId }
            if (drawnCard != null && canPlayCard(botId, drawnId)) {
                val chosenColor = pickBestColorForHand(bot.hand.filter { it.id != drawnId })
                return BotAction(BotAction.Type.PLAY_CARD, cardId = drawnId, chosenColor = chosenColor)
            }
            return BotAction(BotAction.Type.PASS_TURN)
        }

        val playableCards = bot.hand.filter { canPlayCard(botId, it.id) }
        if (playableCards.isEmpty()) {
            return BotAction(BotAction.Type.DRAW_CARD)
        }

        // If bot is about to play down to 1 card, call UNO 80% of the time (leaving 20% fun chance to catch!)
        if (bot.hand.size == 2 && !bot.calledUno && random.nextFloat() < 0.80f) {
            return BotAction(BotAction.Type.CALL_UNO)
        }

        // Prefer non-wild colored cards first, prioritizing action/high-point cards
        val preferred = playableCards
            .sortedByDescending { card ->
                val face = card.faceFor(activeSide)
                when {
                    face.value.isWild() -> -10 + face.value.points()
                    face.value == CardValue.FLIP -> 45
                    face.value == CardValue.SKIP_EVERYONE -> 60
                    face.value.drawAmount() > 0 -> 50 + face.value.drawAmount()
                    else -> face.value.points()
                }
            }
            .first()

        val chosenColor = if (preferred.faceFor(activeSide).value.isWild()) {
            pickBestColorForHand(bot.hand.filter { it.id != preferred.id })
        } else null

        return BotAction(
            type = BotAction.Type.PLAY_CARD,
            cardId = preferred.id,
            chosenColor = chosenColor
        )
    }

    @Synchronized
    fun snapshotFor(playerId: String): ClientGameSnapshot {
        val viewer = players.firstOrNull { it.info.id == playerId }
        val sortedHand = viewer?.hand
            ?.sortedWith(
                compareBy<UnoCard>(
                    { it.faceFor(activeSide).color.ordinal },
                    { it.faceFor(activeSide).value.ordinal }
                )
            )
            ?: emptyList()

        return ClientGameSnapshot(
            mode = mode,
            phase = phase,
            rules = rules,
            activeSide = activeSide,
            players = players.map { p ->
                PlayerPublicState(
                    player = p.info,
                    cardCount = p.hand.size,
                    calledUno = p.calledUno,
                    canBeCaught = p.canBeCaught
                )
            },
            myPlayerId = playerId,
            myHand = sortedHand,
            topDiscard = discardPile.lastOrNull(),
            recentDiscards = discardPile.takeLast(3),
            activeColor = activeColor,
            drawPileCount = drawPile.size,
            currentTurnPlayerId = players.getOrNull(currentTurnIndex)?.info?.id ?: "",
            direction = direction,
            pendingDrawCount = pendingDrawCount,
            drawnCardIdToPlay = if (players.getOrNull(currentTurnIndex)?.info?.id == playerId) {
                drawnCardIdToPlay
            } else null,
            winnerId = winnerId,
            rankings = rankings,
            lastEvent = lastEvent,
            flipCount = flipCount
        )
    }

    @Synchronized
    fun allPlayerIds(): List<String> = players.map { it.info.id }

    private fun pickBestColorForHand(remaining: List<UnoCard>): CardColor {
        val palette = CardColor.paletteFor(activeSide)
        val counts = remaining
            .map { it.faceFor(activeSide).color }
            .filter { it in palette }
            .groupingBy { it }
            .eachCount()
        return counts.maxByOrNull { it.value }?.key ?: palette[random.nextInt(palette.size)]
    }

    private fun finishGame(winner: InternalPlayer) {
        phase = GamePhase.GAME_OVER
        winnerId = winner.info.id
        pendingDrawCount = 0
        drawnCardIdToPlay = null
        rankings = players
            .sortedWith(
                compareBy<InternalPlayer>(
                    { it.hand.size },
                    { p -> p.hand.sumOf { it.faceFor(activeSide).value.points() } }
                )
            )
            .mapIndexed { idx, p ->
                PlayerRanking(
                    player = p.info,
                    rank = idx + 1,
                    remainingCards = p.hand.size,
                    handPoints = p.hand.sumOf { it.faceFor(activeSide).value.points() }
                )
            }
        emitEvent("${winner.info.name} WINS the game!", EventType.WIN)
    }

    private fun drawCardsFor(player: InternalPlayer, count: Int): Int {
        var drawn = 0
        repeat(count) {
            val card = drawFromPile() ?: return@repeat
            player.hand.add(card)
            drawn++
        }
        if (drawn > 0) {
            player.calledUno = false
            player.canBeCaught = false
        }
        return drawn
    }

    private fun drawFromPile(): UnoCard? {
        if (drawPile.isEmpty()) {
            replenishDrawPile()
        }
        return if (drawPile.isNotEmpty()) drawPile.removeAt(drawPile.lastIndex) else null
    }

    private fun replenishDrawPile() {
        if (discardPile.size <= 1) return
        val top = discardPile.removeAt(discardPile.lastIndex)
        drawPile.addAll(discardPile.shuffled(random))
        discardPile.clear()
        discardPile.add(top)
    }

    private fun nextIndex(steps: Int): Int {
        val size = players.size
        if (size == 0) return 0
        return Math.floorMod(currentTurnIndex + direction * steps, size)
    }

    private fun advanceTurn(steps: Int) {
        currentTurnIndex = nextIndex(steps)
    }

    private fun emitEvent(
        message: String,
        type: EventType,
        highlightColor: CardColor? = null,
        actorPlayerId: String? = null,
        targetPlayerId: String? = null,
        cardsMoved: Int = 0,
        playedCard: UnoCard? = null
    ) {
        eventCounter++
        lastEvent = LastEvent(
            id = eventCounter,
            message = message,
            type = type,
            highlightColor = highlightColor,
            actorPlayerId = actorPlayerId,
            targetPlayerId = targetPlayerId,
            cardsMoved = cardsMoved,
            playedCard = playedCard
        )
    }
}

/**
 * Pure helper shared between Host engine and Client UI for highlighting playable cards.
 */
fun isCardLegallyPlayable(
    card: UnoCard,
    topDiscard: UnoCard?,
    activeColor: CardColor,
    activeSide: CardSide,
    pendingDrawCount: Int,
    rules: GameRules,
    drawnCardIdToPlay: String?
): Boolean {
    if (topDiscard == null) return false
    if (drawnCardIdToPlay != null && card.id != drawnCardIdToPlay) return false

    val face = card.faceFor(activeSide)
    val topFace = topDiscard.faceFor(activeSide)

    if (pendingDrawCount > 0 && rules.stackDrawCards) {
        val topDraw = topFace.value.drawAmount()
        return face.value.isStackableDraw() && face.value.drawAmount() >= topDraw
    }

    if (face.value.isWild()) return true
    if (face.color == activeColor) return true
    if (face.value == topFace.value) return true
    return false
}
