package com.example.game

import com.squareup.moshi.JsonClass

enum class GameMode {
    CLASSIC,
    FLIP
}

enum class CardSide {
    LIGHT,
    DARK
}

enum class CardColor {
    // Classic & Flip Light Side colors
    RED,
    YELLOW,
    GREEN,
    BLUE,

    // Flip Dark Side colors
    PINK,
    TEAL,
    ORANGE,
    PURPLE,

    // Wild (before color is chosen)
    WILD;

    companion object {
        val LIGHT_COLORS = listOf(RED, YELLOW, GREEN, BLUE)
        val DARK_COLORS = listOf(PINK, TEAL, ORANGE, PURPLE)

        fun paletteFor(side: CardSide): List<CardColor> =
            if (side == CardSide.LIGHT) LIGHT_COLORS else DARK_COLORS
    }

    fun displayName(): String = when (this) {
        RED -> "Red"
        YELLOW -> "Yellow"
        GREEN -> "Green"
        BLUE -> "Blue"
        PINK -> "Pink"
        TEAL -> "Teal"
        ORANGE -> "Orange"
        PURPLE -> "Purple"
        WILD -> "Wild"
    }
}

enum class CardValue {
    ZERO,
    ONE,
    TWO,
    THREE,
    FOUR,
    FIVE,
    SIX,
    SEVEN,
    EIGHT,
    NINE,
    SKIP,
    REVERSE,
    DRAW_ONE,
    DRAW_TWO,
    DRAW_FIVE,
    FLIP,
    SKIP_EVERYONE,
    WILD,
    WILD_DRAW_TWO,
    WILD_DRAW_FOUR,
    WILD_DRAW_COLOR;

    fun isWild(): Boolean =
        this == WILD || this == WILD_DRAW_TWO || this == WILD_DRAW_FOUR || this == WILD_DRAW_COLOR

    fun drawAmount(): Int = when (this) {
        DRAW_ONE -> 1
        DRAW_TWO, WILD_DRAW_TWO -> 2
        WILD_DRAW_FOUR -> 4
        DRAW_FIVE -> 5
        else -> 0
    }

    fun isStackableDraw(): Boolean = drawAmount() > 0

    fun points(): Int = when (this) {
        ZERO -> 0
        ONE -> 1
        TWO -> 2
        THREE -> 3
        FOUR -> 4
        FIVE -> 5
        SIX -> 6
        SEVEN -> 7
        EIGHT -> 8
        NINE -> 9
        DRAW_ONE -> 10
        SKIP, REVERSE, DRAW_TWO, FLIP, DRAW_FIVE -> 20
        SKIP_EVERYONE -> 30
        WILD -> 40
        WILD_DRAW_FOUR, WILD_DRAW_TWO -> 50
        WILD_DRAW_COLOR -> 60
    }

    fun shortLabel(): String = when (this) {
        ZERO -> "0"
        ONE -> "1"
        TWO -> "2"
        THREE -> "3"
        FOUR -> "4"
        FIVE -> "5"
        SIX -> "6"
        SEVEN -> "7"
        EIGHT -> "8"
        NINE -> "9"
        SKIP -> "SKIP"
        REVERSE -> "REV"
        DRAW_ONE -> "+1"
        DRAW_TWO -> "+2"
        DRAW_FIVE -> "+5"
        FLIP -> "FLIP"
        SKIP_EVERYONE -> "ALL"
        WILD -> "WILD"
        WILD_DRAW_TWO -> "+2"
        WILD_DRAW_FOUR -> "+4"
        WILD_DRAW_COLOR -> "+COL"
    }
}

@JsonClass(generateAdapter = true)
data class CardFace(
    val color: CardColor,
    val value: CardValue
)

@JsonClass(generateAdapter = true)
data class UnoCard(
    val id: String,
    val lightFace: CardFace,
    val darkFace: CardFace? = null
) {
    fun faceFor(side: CardSide): CardFace =
        if (side == CardSide.DARK && darkFace != null) darkFace else lightFace
}

@JsonClass(generateAdapter = true)
data class PlayerInfo(
    val id: String,
    val name: String,
    val avatarId: Int,
    val isBot: Boolean = false,
    val isHost: Boolean = false,
    val isConnected: Boolean = true
)

@JsonClass(generateAdapter = true)
data class PlayerPublicState(
    val player: PlayerInfo,
    val cardCount: Int,
    val calledUno: Boolean = false,
    val canBeCaught: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PlayerRanking(
    val player: PlayerInfo,
    val rank: Int,
    val remainingCards: Int,
    val handPoints: Int
)

@JsonClass(generateAdapter = true)
data class GameRules(
    val stackDrawCards: Boolean = true
)

enum class GamePhase {
    LOBBY,
    PLAYING,
    GAME_OVER
}

enum class EventType {
    INFO,
    PLAY,
    COLOR_CHANGE,
    DRAW,
    SKIP,
    REVERSE,
    FLIP_TO_DARK,
    FLIP_TO_LIGHT,
    SKIP_EVERYONE,
    WILD_DRAW_COLOR,
    UNO_CALL,
    CATCH_PENALTY,
    WIN
}

@JsonClass(generateAdapter = true)
data class LastEvent(
    val id: Long,
    val message: String,
    val type: EventType,
    val highlightColor: CardColor? = null,
    val actorPlayerId: String? = null,
    val targetPlayerId: String? = null,
    val cardsMoved: Int = 0,
    val playedCard: UnoCard? = null
)

@JsonClass(generateAdapter = true)
data class ClientGameSnapshot(
    val mode: GameMode = GameMode.CLASSIC,
    val phase: GamePhase = GamePhase.LOBBY,
    val rules: GameRules = GameRules(),
    val activeSide: CardSide = CardSide.LIGHT,
    val players: List<PlayerPublicState> = emptyList(),
    val myPlayerId: String = "",
    val myHand: List<UnoCard> = emptyList(),
    val topDiscard: UnoCard? = null,
    val recentDiscards: List<UnoCard> = emptyList(),
    val activeColor: CardColor = CardColor.RED,
    val drawPileCount: Int = 0,
    val currentTurnPlayerId: String = "",
    val direction: Int = 1,
    val pendingDrawCount: Int = 0,
    val drawnCardIdToPlay: String? = null,
    val winnerId: String? = null,
    val rankings: List<PlayerRanking> = emptyList(),
    val lastEvent: LastEvent? = null,
    val flipCount: Int = 0
) {
    val isMyTurn: Boolean
        get() = phase == GamePhase.PLAYING && currentTurnPlayerId == myPlayerId

    val myPublicState: PlayerPublicState?
        get() = players.firstOrNull { it.player.id == myPlayerId }
}
