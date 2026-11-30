package com.example.network

import com.example.game.CardColor
import com.example.game.ClientGameSnapshot
import com.example.game.GameMode
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object LanPorts {
    const val DEFAULT_TCP_PORT = 45454
    const val DISCOVERY_UDP_PORT = 45455
    const val NSD_SERVICE_TYPE = "_unofamily._tcp."
}

@JsonClass(generateAdapter = true)
data class RoomBeacon(
    val hostId: String,
    val hostName: String,
    val hostAvatarId: Int,
    val mode: GameMode,
    val playerCount: Int,
    val maxPlayers: Int,
    val tcpPort: Int,
    val inProgress: Boolean
)

data class DiscoveredRoom(
    val hostId: String,
    val hostName: String,
    val hostAvatarId: Int,
    val mode: GameMode,
    val playerCount: Int,
    val maxPlayers: Int,
    val hostAddress: String,
    val tcpPort: Int,
    val inProgress: Boolean,
    val lastSeenMs: Long
)

enum class ClientActionType {
    JOIN,
    PLAY_CARD,
    DRAW_CARD,
    PASS_TURN,
    CALL_UNO,
    CATCH_UNO,
    LEAVE,
    PING
}

@JsonClass(generateAdapter = true)
data class ClientPacket(
    val type: ClientActionType,
    val playerId: String,
    val playerName: String? = null,
    val avatarId: Int? = null,
    val cardId: String? = null,
    val chosenColor: CardColor? = null,
    val targetPlayerId: String? = null
)

enum class ServerMessageType {
    SNAPSHOT,
    ERROR,
    HOST_CLOSED,
    PONG
}

@JsonClass(generateAdapter = true)
data class ServerPacket(
    val type: ServerMessageType,
    val snapshot: ClientGameSnapshot? = null,
    val errorMessage: String? = null
)

object LanJson {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val beaconAdapter = moshi.adapter(RoomBeacon::class.java)
    val clientPacketAdapter = moshi.adapter(ClientPacket::class.java)
    val serverPacketAdapter = moshi.adapter(ServerPacket::class.java)
}
