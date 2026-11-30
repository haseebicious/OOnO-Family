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
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Persistent TCP client running on joining family tablets.
 */
class LanClientConnection(
    private val scope: CoroutineScope,
    private val onSnapshot: (ClientGameSnapshot) -> Unit,
    private val onConnected: () -> Unit,
    private val onDisconnected: (String) -> Unit
) {
    private var socket: Socket? = null
    private var writer: BufferedWriter? = null
    private var readJob: Job? = null

    fun connect(
        hostIp: String,
        port: Int,
        joinPacket: ClientPacket
    ) {
        disconnect(silent = true)

        readJob = scope.launch(Dispatchers.IO) {
            var intentionalClose = false
            try {
                val tcpSocket = Socket()
                tcpSocket.tcpNoDelay = true
                tcpSocket.connect(InetSocketAddress(hostIp.trim(), port), 5000)
                socket = tcpSocket
                val out = BufferedWriter(OutputStreamWriter(tcpSocket.getOutputStream(), Charsets.UTF_8))
                writer = out
                val reader = BufferedReader(InputStreamReader(tcpSocket.getInputStream(), Charsets.UTF_8))

                // Immediately send JOIN packet
                val joinLine = LanJson.clientPacketAdapter.toJson(joinPacket)
                synchronized(out) {
                    out.write(joinLine)
                    out.newLine()
                    out.flush()
                }
                onConnected()

                while (isActive && !tcpSocket.isClosed) {
                    val line = reader.readLine() ?: break
                    val packet = runCatching { LanJson.serverPacketAdapter.fromJson(line) }.getOrNull()
                        ?: continue
                    when (packet.type) {
                        ServerMessageType.SNAPSHOT -> {
                            packet.snapshot?.let { onSnapshot(it) }
                        }
                        ServerMessageType.HOST_CLOSED -> {
                            intentionalClose = true
                            onDisconnected(packet.errorMessage ?: "The host closed the room.")
                            break
                        }
                        ServerMessageType.ERROR -> {
                            onDisconnected(packet.errorMessage ?: "Unable to join room.")
                            intentionalClose = true
                            break
                        }
                        ServerMessageType.PONG -> Unit
                    }
                }
            } catch (_: Exception) {
                if (!intentionalClose) {
                    onDisconnected("Could not connect to $hostIp. Check that both tablets are on the same Wi-Fi!")
                }
            } finally {
                if (!intentionalClose && isActive) {
                    onDisconnected("Disconnected from the Wi-Fi room.")
                }
                runCatching { socket?.close() }
                socket = null
                writer = null
            }
        }
    }

    fun send(packet: ClientPacket) {
        val currentWriter = writer ?: return
        val line = LanJson.clientPacketAdapter.toJson(packet)
        scope.launch(Dispatchers.IO) {
            runCatching {
                synchronized(currentWriter) {
                    currentWriter.write(line)
                    currentWriter.newLine()
                    currentWriter.flush()
                }
            }
        }
    }

    fun disconnect(silent: Boolean = false) {
        readJob?.cancel()
        readJob = null
        runCatching { socket?.close() }
        socket = null
        writer = null
        if (!silent) {
            onDisconnected("Left the room.")
        }
    }
}
