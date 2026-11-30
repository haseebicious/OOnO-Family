package com.example.network

import com.example.game.ClientGameSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

/**
 * Embedded TCP Host server running on the hosting family tablet.
 * Streams newline-delimited JSON ServerPackets to connected tablets and forwards ClientPackets.
 */
class LanHostServer(
    private val scope: CoroutineScope,
    private val onClientPacket: (ClientPacket) -> Unit,
    private val onClientDisconnected: (String) -> Unit
) {
    private class ClientSession(
        val socket: Socket,
        val writer: BufferedWriter,
        @Volatile var playerId: String? = null
    ) {
        @Synchronized
        fun sendLine(line: String): Boolean = runCatching {
            writer.write(line)
            writer.newLine()
            writer.flush()
            true
        }.getOrDefault(false)

        fun close() {
            runCatching { socket.close() }
        }
    }

    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private val sessionsByPlayerId = ConcurrentHashMap<String, ClientSession>()
    private val allSessions = ConcurrentHashMap.newKeySet<ClientSession>()

    @Volatile
    var boundPort: Int = LanPorts.DEFAULT_TCP_PORT
        private set

    fun start(preferredPort: Int = LanPorts.DEFAULT_TCP_PORT): Int {
        stop()
        val socket = runCatching { ServerSocket(preferredPort) }
            .getOrElse { ServerSocket(0) }
        serverSocket = socket
        boundPort = socket.localPort

        acceptJob = scope.launch(Dispatchers.IO) {
            while (isActive && !socket.isClosed) {
                try {
                    val clientSocket = socket.accept()
                    clientSocket.tcpNoDelay = true
                    handleClientSocket(clientSocket)
                } catch (_: Exception) {
                    if (socket.isClosed) break
                }
            }
        }
        return boundPort
    }

    private fun handleClientSocket(socket: Socket) {
        val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
        val session = ClientSession(socket, writer)
        allSessions.add(session)

        scope.launch(Dispatchers.IO) {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                while (isActive && !socket.isClosed) {
                    val line = reader.readLine() ?: break
                    val packet = runCatching { LanJson.clientPacketAdapter.fromJson(line) }.getOrNull()
                        ?: continue

                    if (packet.type == ClientActionType.PING) {
                        val pong = LanJson.serverPacketAdapter.toJson(ServerPacket(ServerMessageType.PONG))
                        session.sendLine(pong)
                        continue
                    }

                    if (packet.type == ClientActionType.JOIN) {
                        session.playerId = packet.playerId
                        sessionsByPlayerId[packet.playerId] = session
                    }

                    onClientPacket(packet)

                    if (packet.type == ClientActionType.LEAVE) {
                        break
                    }
                }
            } catch (_: Exception) {
                // Client disconnected
            } finally {
                allSessions.remove(session)
                val pid = session.playerId
                if (pid != null && sessionsByPlayerId[pid] === session) {
                    sessionsByPlayerId.remove(pid)
                    onClientDisconnected(pid)
                }
                session.close()
            }
        }
    }

    fun sendSnapshotToPlayer(playerId: String, snapshot: ClientGameSnapshot) {
        val session = sessionsByPlayerId[playerId] ?: return
        val json = LanJson.serverPacketAdapter.toJson(
            ServerPacket(type = ServerMessageType.SNAPSHOT, snapshot = snapshot)
        )
        scope.launch(Dispatchers.IO) {
            if (!session.sendLine(json)) {
                sessionsByPlayerId.remove(playerId, session)
                session.close()
                onClientDisconnected(playerId)
            }
        }
    }

    fun sendErrorToPlayer(playerId: String, message: String) {
        val session = sessionsByPlayerId[playerId] ?: return
        val json = LanJson.serverPacketAdapter.toJson(
            ServerPacket(type = ServerMessageType.ERROR, errorMessage = message)
        )
        scope.launch(Dispatchers.IO) {
            session.sendLine(json)
        }
    }

    fun stop() {
        val closeJson = LanJson.serverPacketAdapter.toJson(
            ServerPacket(type = ServerMessageType.HOST_CLOSED, errorMessage = "Host closed the room.")
        )
        allSessions.forEach { session ->
            runCatching { session.sendLine(closeJson) }
            session.close()
        }
        allSessions.clear()
        sessionsByPlayerId.clear()
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }
}
