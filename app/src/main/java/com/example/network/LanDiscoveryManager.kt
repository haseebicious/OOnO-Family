package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap

/**
 * Dual-channel Home Wi-Fi discovery:
 * 1) UDP LAN Broadcast beacons on port 45455 (works reliably on home Wi-Fi routers)
 * 2) Android NsdManager mDNS registration/discovery as a secondary channel
 */
class LanDiscoveryManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _discoveredRooms = MutableStateFlow<List<DiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<DiscoveredRoom>> = _discoveredRooms.asStateFlow()

    private val roomsMap = ConcurrentHashMap<String, DiscoveredRoom>()
    private var broadcastJob: Job? = null
    private var listenJob: Job? = null
    private var pruneJob: Job? = null

    private var nsdManager: NsdManager? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    fun startAdvertising(beaconProvider: () -> RoomBeacon) {
        stopAdvertising()

        // 1. UDP Broadcast beacon loop
        broadcastJob = scope.launch(Dispatchers.IO) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply { broadcast = true }
                while (isActive) {
                    runCatching {
                        val beacon = beaconProvider()
                        val bytes = LanJson.beaconAdapter.toJson(beacon).toByteArray(Charsets.UTF_8)
                        val targets = collectBroadcastAddresses()
                        for (addr in targets) {
                            runCatching {
                                val packet = DatagramPacket(bytes, bytes.size, addr, LanPorts.DISCOVERY_UDP_PORT)
                                socket.send(packet)
                            }
                        }
                    }
                    delay(1200L)
                }
            } catch (_: Exception) {
                // Socket closed or network unavailable
            } finally {
                runCatching { socket?.close() }
            }
        }

        // 2. NSD registration (best-effort)
        runCatching {
            val beacon = beaconProvider()
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            nsdManager = manager
            val serviceInfo = NsdServiceInfo().apply {
                serviceName = "UnoFamily_${beacon.hostName.take(12)}"
                serviceType = LanPorts.NSD_SERVICE_TYPE
                port = beacon.tcpPort
            }
            val listener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {}
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                override fun onServiceUnregistered(info: NsdServiceInfo) {}
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            }
            registrationListener = listener
            manager?.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun stopAdvertising() {
        broadcastJob?.cancel()
        broadcastJob = null
        val listener = registrationListener
        registrationListener = null
        if (listener != null) {
            runCatching { nsdManager?.unregisterService(listener) }
        }
    }

    fun startDiscovering() {
        stopDiscovering()
        roomsMap.clear()
        _discoveredRooms.value = emptyList()

        acquireMulticastLock()

        // 1. UDP Broadcast listener
        listenJob = scope.launch(Dispatchers.IO) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(LanPorts.DISCOVERY_UDP_PORT))
                    soTimeout = 2000
                }
                val buf = ByteArray(2048)
                while (isActive) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        socket.receive(packet)
                        val json = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val beacon = LanJson.beaconAdapter.fromJson(json) ?: continue
                        val hostIp = packet.address?.hostAddress ?: continue
                        if (!beacon.inProgress) {
                            val room = DiscoveredRoom(
                                hostId = beacon.hostId,
                                hostName = beacon.hostName,
                                hostAvatarId = beacon.hostAvatarId,
                                mode = beacon.mode,
                                playerCount = beacon.playerCount,
                                maxPlayers = beacon.maxPlayers,
                                hostAddress = hostIp,
                                tcpPort = beacon.tcpPort,
                                inProgress = beacon.inProgress,
                                lastSeenMs = System.currentTimeMillis()
                            )
                            roomsMap[beacon.hostId] = room
                            publishRooms()
                        } else {
                            if (roomsMap.remove(beacon.hostId) != null) {
                                publishRooms()
                            }
                        }
                    } catch (_: java.net.SocketTimeoutException) {
                        // Normal polling wakeup
                    } catch (_: Exception) {
                        // Malformed packet or transient network blip
                    }
                }
            } catch (_: Exception) {
                // Port bind failed; manual IP entry still available
            } finally {
                runCatching { socket?.close() }
            }
        }

        // 2. Stale room pruner
        pruneJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(2000L)
                val now = System.currentTimeMillis()
                var removedAny = false
                val iter = roomsMap.entries.iterator()
                while (iter.hasNext()) {
                    val entry = iter.next()
                    if (now - entry.value.lastSeenMs > 5500L) {
                        iter.remove()
                        removedAny = true
                    }
                }
                if (removedAny) publishRooms()
            }
        }

        // 3. NSD secondary discovery (best-effort for routers that pass mDNS)
        runCatching {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            nsdManager = manager
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onServiceFound(service: NsdServiceInfo) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        manager?.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val hostIp = serviceInfo.host?.hostAddress ?: return
                                val name = serviceInfo.serviceName.removePrefix("UnoFamily_").ifBlank { "Family Room" }
                                val syntheticKey = "nsd_$hostIp:${serviceInfo.port}"
                                // Only add if UDP hasn't already provided richer metadata for this IP
                                val alreadyHasIp = roomsMap.values.any { it.hostAddress == hostIp }
                                if (!alreadyHasIp) {
                                    roomsMap[syntheticKey] = DiscoveredRoom(
                                        hostId = syntheticKey,
                                        hostName = name,
                                        hostAvatarId = 0,
                                        mode = com.example.game.GameMode.CLASSIC,
                                        playerCount = 1,
                                        maxPlayers = 6,
                                        hostAddress = hostIp,
                                        tcpPort = serviceInfo.port,
                                        inProgress = false,
                                        lastSeenMs = System.currentTimeMillis()
                                    )
                                    publishRooms()
                                }
                            }
                        })
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            discoveryListener = listener
            manager?.discoverServices(LanPorts.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun stopDiscovering() {
        listenJob?.cancel()
        listenJob = null
        pruneJob?.cancel()
        pruneJob = null
        val listener = discoveryListener
        discoveryListener = null
        if (listener != null) {
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        releaseMulticastLock()
    }

    fun stopAll() {
        stopAdvertising()
        stopDiscovering()
    }

    private fun publishRooms() {
        _discoveredRooms.value = roomsMap.values.sortedBy { it.hostName.lowercase() }
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                multicastLock = wifi?.createMulticastLock("UnoFamilyDiscovery")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    private fun collectBroadcastAddresses(): List<InetAddress> {
        val result = linkedSetOf<InetAddress>()
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (interfaceAddress in iface.interfaceAddresses) {
                    val broadcast = interfaceAddress.broadcast
                    if (broadcast is Inet4Address) {
                        result.add(broadcast)
                    }
                }
            }
        }
        runCatching { result.add(InetAddress.getByName("255.255.255.255")) }
        return result.toList()
    }

    companion object {
        fun getLocalWifiIpAddress(): String {
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces()
                var fallback: String? = null
                while (interfaces != null && interfaces.hasMoreElements()) {
                    val iface = interfaces.nextElement()
                    if (!iface.isUp || iface.isLoopback) continue
                    val name = iface.name.lowercase()
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val ip = addr.hostAddress ?: continue
                            if (name.startsWith("wlan") || name.startsWith("eth") || name.startsWith("ap")) {
                                return ip
                            }
                            if (fallback == null) fallback = ip
                        }
                    }
                }
                if (fallback != null) return fallback
            }
            return "Not on Wi-Fi"
        }
    }
}
