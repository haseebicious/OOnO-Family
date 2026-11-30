package com.example.game

import com.example.network.ClientActionType
import com.example.network.ClientPacket
import com.example.network.LanJson
import com.example.network.ServerMessageType
import com.example.network.ServerPacket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class UnoGameEngineTest {

    @Test
    fun classicDeckHasOfficial108Cards() {
        val deck = UnoDeckFactory.createClassicDeck(Random(1))
        assertEquals(108, deck.size)
        assertTrue(deck.all { it.darkFace == null })
    }

    @Test
    fun flipDeckHasOfficial112DoubleSidedCards() {
        val deck = UnoDeckFactory.createFlipDeck(Random(2))
        assertEquals(112, deck.size)
        assertTrue(deck.all { it.darkFace != null })
        assertTrue(deck.any { it.lightFace.value == CardValue.FLIP })
        assertTrue(deck.any { it.darkFace?.value == CardValue.DRAW_FIVE })
        assertTrue(deck.any { it.darkFace?.value == CardValue.SKIP_EVERYONE })
        assertTrue(deck.any { it.darkFace?.value == CardValue.WILD_DRAW_COLOR })
    }

    @Test
    fun fullClassicBotMatchCompletesCleanly() {
        val engine = UnoGameEngine(Random(7))
        val host = PlayerInfo("p1", "Maya", 0, isBot = true, isHost = true)
        engine.resetLobby(host, GameMode.CLASSIC, GameRules(stackDrawCards = true))
        engine.addBot()
        engine.addBot()
        engine.addBot()
        assertTrue(engine.startGame())

        var turns = 0
        while (engine.getPhase() == GamePhase.PLAYING && turns < 600) {
            val current = engine.getCurrentTurnPlayer()!!
            val snap = engine.snapshotFor(current.id)
            if (current.isBot) {
                val action = engine.computeBotAction(current.id)
                assertNotNull(action)
                when (action!!.type) {
                    BotAction.Type.PLAY_CARD -> engine.playCard(current.id, action.cardId!!, action.chosenColor)
                    BotAction.Type.DRAW_CARD -> engine.drawCard(current.id)
                    BotAction.Type.PASS_TURN -> engine.passTurn(current.id)
                    BotAction.Type.CALL_UNO -> engine.callUno(current.id)
                    BotAction.Type.CATCH_UNO -> engine.catchUno(current.id, action.targetPlayerId!!)
                }
            } else {
                // Host is human in resetLobby, play first legal card or draw
                val playable = snap.myHand.firstOrNull { engine.canPlayCard(current.id, it.id) }
                if (playable != null) {
                    val face = playable.faceFor(snap.activeSide)
                    val color = if (face.value.isWild()) CardColor.paletteFor(snap.activeSide).first() else null
                    assertTrue(engine.playCard(current.id, playable.id, color))
                } else if (snap.drawnCardIdToPlay != null) {
                    assertTrue(engine.passTurn(current.id))
                } else {
                    assertTrue(engine.drawCard(current.id))
                }
            }
            turns++
        }

        assertEquals(GamePhase.GAME_OVER, engine.getPhase())
        val finalSnap = engine.snapshotFor("p1")
        assertNotNull(finalSnap.winnerId)
        assertEquals(4, finalSnap.rankings.size)
        assertEquals(0, finalSnap.rankings.first().remainingCards)
    }

    @Test
    fun fullFlipMatchFlipsSidesAndCompletesCleanly() {
        val engine = UnoGameEngine(Random(19))
        val host = PlayerInfo("p1", "Leo", 1, isBot = false, isHost = true)
        engine.resetLobby(host, GameMode.FLIP, GameRules(stackDrawCards = true))
        engine.addBot()
        engine.addBot()
        assertTrue(engine.startGame())

        var sawDarkSide = false
        var turns = 0
        while (engine.getPhase() == GamePhase.PLAYING && turns < 800) {
            val current = engine.getCurrentTurnPlayer()!!
            val snap = engine.snapshotFor(current.id)
            if (snap.activeSide == CardSide.DARK) sawDarkSide = true

            if (current.isBot) {
                val action = engine.computeBotAction(current.id)!!
                when (action.type) {
                    BotAction.Type.PLAY_CARD -> engine.playCard(current.id, action.cardId!!, action.chosenColor)
                    BotAction.Type.DRAW_CARD -> engine.drawCard(current.id)
                    BotAction.Type.PASS_TURN -> engine.passTurn(current.id)
                    BotAction.Type.CALL_UNO -> engine.callUno(current.id)
                    BotAction.Type.CATCH_UNO -> engine.catchUno(current.id, action.targetPlayerId!!)
                }
            } else {
                val playable = snap.myHand.firstOrNull { engine.canPlayCard(current.id, it.id) }
                if (playable != null) {
                    val face = playable.faceFor(snap.activeSide)
                    val color = if (face.value.isWild()) CardColor.paletteFor(snap.activeSide).first() else null
                    assertTrue(engine.playCard(current.id, playable.id, color))
                } else if (snap.drawnCardIdToPlay != null) {
                    assertTrue(engine.passTurn(current.id))
                } else {
                    assertTrue(engine.drawCard(current.id))
                }
            }
            turns++
        }

        assertEquals(GamePhase.GAME_OVER, engine.getPhase())
        assertTrue("Expected UNO Flip match to flip to Dark Side at least once", sawDarkSide)
    }

    @Test
    fun lanProtocolRoundTripsSnapshotAndActions() {
        val engine = UnoGameEngine(Random(3))
        engine.resetLobby(PlayerInfo("host", "Mom", 0, isHost = true), GameMode.FLIP)
        engine.addOrReconnectPlayer(PlayerInfo("kid1", "Zoe", 3))
        engine.startGame()

        val snap = engine.snapshotFor("kid1")
        val packet = ServerPacket(ServerMessageType.SNAPSHOT, snapshot = snap)
        val json = LanJson.serverPacketAdapter.toJson(packet)
        val decoded = LanJson.serverPacketAdapter.fromJson(json)

        assertNotNull(decoded)
        assertEquals(ServerMessageType.SNAPSHOT, decoded!!.type)
        assertEquals(GameMode.FLIP, decoded.snapshot!!.mode)
        assertEquals(7, decoded.snapshot!!.myHand.size)

        val clientMsg = ClientPacket(
            type = ClientActionType.PLAY_CARD,
            playerId = "kid1",
            cardId = snap.myHand.first().id,
            chosenColor = CardColor.TEAL
        )
        val decodedClient = LanJson.clientPacketAdapter.fromJson(
            LanJson.clientPacketAdapter.toJson(clientMsg)
        )
        assertEquals(clientMsg, decodedClient)
    }
}
