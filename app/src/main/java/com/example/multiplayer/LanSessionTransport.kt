package com.example.multiplayer

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

data class LanBeaconPayload(
    val sessionId: String,
    val sessionTitle: String,
    val hostName: String,
    val tcpPort: Int,
    val peerCount: Int,
    val openStationCount: Int
)

/**
 * Local Wi-Fi / Personal Hotspot transport:
 * - Discovery via Android NsdManager (_clipboard._tcp.) + UDP LAN broadcast beacon (for mobile hotspots)
 * - Data sync via length-prefixed UTF-8 frames over raw TCP ServerSocket / Socket
 * Requires only install-time INTERNET/WIFI/MULTICAST permissions (zero runtime permission dialogs).
 */
class LanSessionTransport(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onBeaconSeen: (session: DiscoveredSession) -> Unit,
    private val onBeaconLost: (sessionId: String) -> Unit,
    private val onHostClientConnected: (clientId: String) -> Unit,
    private val onHostClientMessage: (clientId: String, payload: String) -> Unit,
    private val onHostClientDisconnected: (clientId: String) -> Unit,
    private val onClientConnected: () -> Unit,
    private val onClientMessage: (payload: String) -> Unit,
    private val onClientDisconnected: (reason: String) -> Unit
) {
    companion object {
        private const val SERVICE_TYPE = "_clipboard._tcp."
        private const val UDP_BEACON_PORT = 41928
        private const val MAX_FRAME_BYTES = 1024 * 1024
    }

    private val nsdManager: NsdManager? =
        context.applicationContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    @Volatile
    private var serverSocket: ServerSocket? = null
    @Volatile
    private var hostPort: Int = 0
    @Volatile
    private var currentBeacon: LanBeaconPayload? = null

    private var acceptJob: Job? = null
    private var udpAdvertiserJob: Job? = null
    private var nsdRegListener: NsdManager.RegistrationListener? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null
    private var udpListenerJob: Job? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private val hostClients = ConcurrentHashMap<String, ClientConnection>()
    private val serviceToSessionMap = ConcurrentHashMap<String, String>()

    @Volatile
    private var guestConnection: ClientConnection? = null
    private var guestReadJob: Job? = null

    private class ClientConnection(
        val id: String,
        val socket: Socket,
        private val output: DataOutputStream,
        scope: CoroutineScope,
        private val onWriteFailed: () -> Unit
    ) {
        @Volatile
        var readJob: Job? = null
        private val outbound = Channel<String>(Channel.UNLIMITED)
        @Volatile
        private var closed = false

        private val writeJob: Job = scope.launch(Dispatchers.IO) {
            try {
                for (text in outbound) {
                    val bytes = text.toByteArray(StandardCharsets.UTF_8)
                    output.writeInt(bytes.size)
                    output.write(bytes)
                    output.flush()
                }
            } catch (_: Exception) {
                if (!closed) {
                    onWriteFailed()
                }
            }
        }

        fun enqueueFrame(text: String): Boolean {
            if (closed || socket.isClosed) return false
            return outbound.trySend(text).isSuccess
        }

        fun close() {
            if (closed) return
            closed = true
            outbound.close()
            try {
                writeJob.cancel()
            } catch (_: Exception) {
            }
            try {
                readJob?.cancel()
            } catch (_: Exception) {
            }
            try {
                socket.close()
            } catch (_: Exception) {
            }
        }

        fun drainAndCloseLater(scope: CoroutineScope, delayMs: Long = 100L) {
            if (closed) return
            outbound.close()
            scope.launch(Dispatchers.IO) {
                delay(delayMs)
                close()
            }
        }
    }

    fun startHosting(
        beacon: LanBeaconPayload,
        onStarted: ((port: Int) -> Unit)? = null
    ) {
        stopHosting()
        currentBeacon = beacon
        acquireMulticastLock()

        acceptJob = scope.launch(Dispatchers.IO) {
            val ss = try {
                ServerSocket(0).apply { reuseAddress = true }
            } catch (_: Exception) {
                onStarted?.invoke(0)
                return@launch
            }
            serverSocket = ss
            hostPort = ss.localPort
            val activeBeacon = beacon.copy(tcpPort = hostPort)
            currentBeacon = activeBeacon

            registerNsd(beacon.sessionId, hostPort)
            onStarted?.invoke(hostPort)

            udpAdvertiserJob?.cancel()
            udpAdvertiserJob = scope.launch(Dispatchers.IO) {
                val socket = try {
                    DatagramSocket().apply { broadcast = true }
                } catch (_: Exception) {
                    null
                }
                socket?.use { dg ->
                    while (isActive && serverSocket === ss && !ss.isClosed) {
                        val snap = currentBeacon
                        if (snap != null) {
                            val payload = encodeBeaconJson(snap).toByteArray(StandardCharsets.UTF_8)
                            sendToAllBroadcastAddresses(dg, payload)
                        }
                        delay(1400L)
                    }
                }
            }

            var nextClientSeq = 1
            while (isActive && !ss.isClosed) {
                try {
                    val sock = ss.accept()
                    sock.tcpNoDelay = true
                    sock.soTimeout = 0
                    val cid = "lan_${nextClientSeq++}"
                    val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                    val dis = DataInputStream(BufferedInputStream(sock.getInputStream()))
                    lateinit var conn: ClientConnection
                    conn = ClientConnection(
                        id = cid,
                        socket = sock,
                        output = dos,
                        scope = scope,
                        onWriteFailed = {
                            val removed = hostClients.remove(cid, conn)
                            conn.close()
                            if (removed) {
                                onHostClientDisconnected(cid)
                            }
                        }
                    )
                    val rJob = scope.launch(Dispatchers.IO) {
                        try {
                            while (isActive && !sock.isClosed) {
                                val len = dis.readInt()
                                if (len <= 0 || len > MAX_FRAME_BYTES) break
                                val buf = ByteArray(len)
                                dis.readFully(buf)
                                val msg = String(buf, StandardCharsets.UTF_8)
                                onHostClientMessage(cid, msg)
                            }
                        } catch (_: Exception) {
                        } finally {
                            val removed = hostClients.remove(cid, conn)
                            conn.close()
                            if (removed) {
                                onHostClientDisconnected(cid)
                            }
                        }
                    }
                    conn.readJob = rJob
                    hostClients[cid] = conn
                    onHostClientConnected(cid)
                } catch (_: Exception) {
                    if (ss.isClosed) break
                }
            }
        }
    }

    fun updateHostBeacon(beacon: LanBeaconPayload) {
        currentBeacon = beacon.copy(tcpPort = hostPort)
    }

    fun sendToHostClient(clientId: String, message: String): Boolean {
        val client = hostClients[clientId] ?: return false
        val ok = client.enqueueFrame(message)
        if (!ok) {
            val removed = hostClients.remove(clientId, client)
            scope.launch(Dispatchers.IO) { client.close() }
            if (removed) {
                onHostClientDisconnected(clientId)
            }
        }
        return ok
    }

    fun broadcastToAllClients(message: String) {
        hostClients.keys.toList().forEach { cid ->
            sendToHostClient(cid, message)
        }
    }

    fun stopHosting(drainFinalWrites: Boolean = false) {
        currentBeacon = null
        acceptJob?.cancel()
        acceptJob = null
        udpAdvertiserJob?.cancel()
        udpAdvertiserJob = null
        val oldClients = hostClients.values.toList()
        hostClients.clear()
        val oldServer = serverSocket
        serverSocket = null
        hostPort = 0
        nsdRegListener?.let { listener ->
            try {
                nsdManager?.unregisterService(listener)
            } catch (_: Exception) {
            }
        }
        nsdRegListener = null
        releaseMulticastLockIfIdle()
        scope.launch(Dispatchers.IO) {
            if (drainFinalWrites) {
                oldClients.forEach { it.drainAndCloseLater(scope, delayMs = 120L) }
                delay(140L)
            } else {
                oldClients.forEach { it.close() }
            }
            try {
                oldServer?.close()
            } catch (_: Exception) {
            }
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        acquireMulticastLock()
        startNsdDiscovery()

        udpListenerJob = scope.launch(Dispatchers.IO) {
            val dg = try {
                DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(UDP_BEACON_PORT))
                    soTimeout = 1500
                }
            } catch (_: Exception) {
                null
            }
            dg?.use { sock ->
                val buf = ByteArray(4096)
                while (isActive) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        sock.receive(packet)
                        val senderAddr = packet.address?.hostAddress ?: continue
                        val raw = String(packet.data, packet.offset, packet.length, StandardCharsets.UTF_8)
                        val decoded = decodeBeaconJson(raw, senderAddr) ?: continue
                        if (decoded.sessionId == currentBeacon?.sessionId) continue
                        onBeaconSeen(decoded)
                    } catch (_: Exception) {
                        // Receive timeout or socket closed
                    }
                }
            }
        }
    }

    fun stopDiscovery() {
        udpListenerJob?.cancel()
        udpListenerJob = null
        nsdDiscoveryListener?.let { listener ->
            try {
                nsdManager?.stopServiceDiscovery(listener)
            } catch (_: Exception) {
            }
        }
        nsdDiscoveryListener = null
        serviceToSessionMap.clear()
        releaseMulticastLockIfIdle()
    }

    fun connectAsGuest(host: String, port: Int) {
        disconnectGuest(silent = true)
        guestReadJob = scope.launch(Dispatchers.IO) {
            var socket: Socket? = null
            var conn: ClientConnection? = null
            try {
                val sock = Socket()
                sock.connect(InetSocketAddress(host, port), 3500)
                sock.tcpNoDelay = true
                sock.soTimeout = 0
                socket = sock
                val dos = DataOutputStream(BufferedOutputStream(sock.getOutputStream()))
                val dis = DataInputStream(BufferedInputStream(sock.getInputStream()))
                lateinit var created: ClientConnection
                created = ClientConnection(
                    id = "guest_lan",
                    socket = sock,
                    output = dos,
                    scope = scope,
                    onWriteFailed = {
                        if (guestConnection === created) {
                            disconnectGuest(silent = false, reason = "Lost Wi-Fi connection")
                        }
                    }
                )
                conn = created
                guestConnection = created
                onClientConnected()
                while (isActive && !sock.isClosed) {
                    val len = dis.readInt()
                    if (len <= 0 || len > MAX_FRAME_BYTES) break
                    val buf = ByteArray(len)
                    dis.readFully(buf)
                    onClientMessage(String(buf, StandardCharsets.UTF_8))
                }
                if (guestConnection === created) {
                    guestConnection = null
                    onClientDisconnected("Connection closed")
                }
            } catch (e: Exception) {
                if (isActive && (conn == null || guestConnection === conn)) {
                    guestConnection = null
                    onClientDisconnected(e.message ?: "Unable to reach host on Wi-Fi")
                }
            } finally {
                conn?.close()
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun sendToHost(message: String): Boolean {
        val conn = guestConnection ?: return false
        val ok = conn.enqueueFrame(message)
        if (!ok) {
            disconnectGuest(silent = false, reason = "Lost Wi-Fi connection")
        }
        return ok
    }

    fun disconnectGuest(silent: Boolean = false, reason: String = "Disconnected") {
        val oldJob = guestReadJob
        guestReadJob = null
        val oldConn = guestConnection
        guestConnection = null
        oldJob?.cancel()
        if (oldConn != null) {
            scope.launch(Dispatchers.IO) {
                oldConn.close()
            }
        }
        if (!silent && oldConn != null) {
            onClientDisconnected(reason)
        }
    }

    private fun registerNsd(sessionId: String, port: Int) {
        val mgr = nsdManager ?: return
        val serviceName = "WL_${sessionId.take(12)}"
        val serviceInfo = NsdServiceInfo().apply {
            this.serviceName = serviceName
            this.serviceType = SERVICE_TYPE
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {}
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(arg0: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        nsdRegListener = listener
        try {
            mgr.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun startNsdDiscovery() {
        val mgr = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {}
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType != SERVICE_TYPE) return
                val ownName = currentBeacon?.sessionId?.let { "WL_${it.take(12)}" }
                if (ownName != null && service.serviceName == ownName) return
                if (!service.serviceName.startsWith("WL_")) return
                try {
                    mgr.resolveService(
                        service,
                        object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                val hostIp = serviceInfo.host?.hostAddress ?: return
                                val port = serviceInfo.port
                                if (port <= 0) return
                                val sid = serviceInfo.serviceName.removePrefix("WL_")
                                serviceToSessionMap[serviceInfo.serviceName] = sid
                                onBeaconSeen(
                                    DiscoveredSession(
                                        sessionId = sid,
                                        sessionTitle = "Workout Session",
                                        hostName = hostIp,
                                        peerCount = 1,
                                        openStationCount = 1,
                                        lanHost = hostIp,
                                        lanPort = port
                                    )
                                )
                            }
                        }
                    )
                } catch (_: Exception) {
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                val sid = serviceToSessionMap.remove(service.serviceName) ?: return
                onBeaconLost(sid)
            }

            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                try {
                    mgr.stopServiceDiscovery(this)
                } catch (_: Exception) {
                }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                try {
                    mgr.stopServiceDiscovery(this)
                } catch (_: Exception) {
                }
            }
        }
        nsdDiscoveryListener = listener
        try {
            mgr.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        } catch (_: Exception) {
        }
    }

    private fun encodeBeaconJson(b: LanBeaconPayload): String = JSONObject().apply {
        put("app", "clipboard")
        put("v", 1)
        put("sid", b.sessionId)
        put("title", b.sessionTitle)
        put("host", b.hostName)
        put("port", b.tcpPort)
        put("peers", b.peerCount)
        put("open", b.openStationCount)
    }.toString()

    private fun decodeBeaconJson(raw: String, senderIp: String): DiscoveredSession? {
        return try {
            val o = JSONObject(raw)
            if (o.optString("app") != "clipboard") return null
            val sid = o.optString("sid", "").takeIf { it.isNotBlank() } ?: return null
            val port = o.optInt("port", 0)
            if (port <= 0) return null
            DiscoveredSession(
                sessionId = sid,
                sessionTitle = o.optString("title", "Gym Session"),
                hostName = o.optString("host", senderIp),
                peerCount = o.optInt("peers", 1).coerceAtLeast(1),
                openStationCount = o.optInt("open", 0).coerceAtLeast(0),
                lanHost = senderIp,
                lanPort = port
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun sendToAllBroadcastAddresses(dg: DatagramSocket, payload: ByteArray) {
        val sentAddresses = hashSetOf<String>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (ifaceAddr in iface.interfaceAddresses) {
                    val bcast = ifaceAddr.broadcast ?: continue
                    val addrStr = bcast.hostAddress ?: continue
                    if (sentAddresses.add(addrStr)) {
                        try {
                            dg.send(DatagramPacket(payload, payload.size, bcast, UDP_BEACON_PORT))
                        } catch (_: Exception) {
                        }
                    }
                    // On Android tethering/hotspot subnets, ensure subnet x.x.x.255 is also tried
                    val localAddr = ifaceAddr.address
                    if (localAddr is Inet4Address) {
                        val bytes = localAddr.address.copyOf()
                        bytes[3] = 0xFF.toByte()
                        val subBcast = InetAddress.getByAddress(bytes)
                        val subStr = subBcast.hostAddress ?: continue
                        if (sentAddresses.add(subStr)) {
                            try {
                                dg.send(DatagramPacket(payload, payload.size, subBcast, UDP_BEACON_PORT))
                            } catch (_: Exception) {
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        if ("255.255.255.255" !in sentAddresses) {
            try {
                val globalBcast = InetAddress.getByName("255.255.255.255")
                dg.send(DatagramPacket(payload, payload.size, globalBcast, UDP_BEACON_PORT))
            } catch (_: Exception) {
            }
        }
    }

    private fun acquireMulticastLock() {
        if (multicastLock?.isHeld == true) return
        try {
            multicastLock = wifiManager?.createMulticastLock("ClipboardLanLock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseMulticastLockIfIdle() {
        if (serverSocket != null || udpListenerJob != null || nsdDiscoveryListener != null) return
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (_: Exception) {
        }
    }
}
