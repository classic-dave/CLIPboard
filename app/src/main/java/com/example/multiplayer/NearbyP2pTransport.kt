package com.example.multiplayer

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

/**
 * Offline Peer-to-Peer fallback using Google Play Services Nearby Connections (Bluetooth + Wi-Fi Direct).
 * Works completely without router Wi-Fi or cellular data.
 */
class NearbyP2pTransport(
    private val context: Context,
    private val onStateChange: (active: Boolean, statusNote: String?) -> Unit,
    private val onSessionDiscovered: (DiscoveredSession) -> Unit,
    private val onSessionLost: (sessionId: String) -> Unit,
    private val onHostPeerConnected: (endpointId: String) -> Unit,
    private val onHostPeerMessage: (endpointId: String, payload: String) -> Unit,
    private val onHostPeerDisconnected: (endpointId: String) -> Unit,
    private val onGuestConnected: () -> Unit,
    private val onGuestMessage: (payload: String) -> Unit,
    private val onGuestDisconnected: (reason: String) -> Unit
) {
    companion object {
        private const val SERVICE_ID = "com.aistudio.clipboard.rbrray.nearby"
        private const val EP_PREFIX = "CB1|"
    }

    private val client: ConnectionsClient by lazy {
        Nearby.getConnectionsClient(context.applicationContext)
    }

    @Volatile
    private var isAdvertising = false
    @Volatile
    private var isDiscovering = false
    @Volatile
    private var isHostRole = false
    @Volatile
    private var connectedHostEndpointId: String? = null
    @Volatile
    private var pendingGuestName: String = "Lifter"

    private val endpointToSessionId = ConcurrentHashMap<String, String>()
    private val connectedGuestEndpoints = ConcurrentHashMap.newKeySet<String>()

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val raw = payload.asBytes()?.toString(StandardCharsets.UTF_8) ?: return
            if (isHostRole) {
                onHostPeerMessage(endpointId, raw)
            } else if (endpointId == connectedHostEndpointId) {
                onGuestMessage(raw)
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) = Unit
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            if (!hasNearbyPermissions(context)) {
                client.rejectConnection(endpointId)
                return
            }
            // Local gym workout session: auto-accept peers discovered for our Clipboard service ID
            client.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            val ok = result.status.statusCode == ConnectionsStatusCodes.STATUS_OK
            if (isHostRole) {
                if (ok) {
                    connectedGuestEndpoints.add(endpointId)
                    onHostPeerConnected(endpointId)
                }
            } else {
                if (ok) {
                    connectedHostEndpointId = endpointId
                    stopDiscovery()
                    onGuestConnected()
                } else {
                    if (connectedHostEndpointId == endpointId || connectedHostEndpointId == null) {
                        connectedHostEndpointId = null
                        onGuestDisconnected("Nearby P2P handshake failed")
                    }
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            if (isHostRole) {
                if (connectedGuestEndpoints.remove(endpointId)) {
                    onHostPeerDisconnected(endpointId)
                }
            } else if (connectedHostEndpointId == endpointId) {
                connectedHostEndpointId = null
                onGuestDisconnected("Lost Nearby P2P connection")
            }
        }
    }

    private val discoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            val parsed = decodeEndpointName(info.endpointName, endpointId) ?: return
            endpointToSessionId[endpointId] = parsed.sessionId
            onSessionDiscovered(parsed)
        }

        override fun onEndpointLost(endpointId: String) {
            val sid = endpointToSessionId.remove(endpointId) ?: return
            onSessionLost(sid)
        }
    }

    fun startAdvertising(
        sessionId: String,
        hostName: String,
        sessionTitle: String,
        peerCount: Int,
        openStations: Int
    ) {
        if (!hasNearbyPermissions(context)) {
            isAdvertising = false
            onStateChange(false, null)
            return
        }
        isHostRole = true
        stopAdvertising()
        val encodedName = encodeEndpointName(sessionId, peerCount, openStations, hostName, sessionTitle)
        val options = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_STAR).build()
        client.startAdvertising(encodedName, SERVICE_ID, connectionLifecycleCallback, options)
            .addOnSuccessListener {
                isAdvertising = true
                onStateChange(true, null)
            }
            .addOnFailureListener { err ->
                isAdvertising = false
                onStateChange(false, err.localizedMessage)
            }
    }

    fun stopAdvertising() {
        if (isAdvertising) {
            try {
                client.stopAdvertising()
            } catch (_: Exception) {
            }
            isAdvertising = false
        }
    }

    fun stopHost() {
        isHostRole = false
        stopAdvertising()
        connectedGuestEndpoints.toList().forEach { ep ->
            try {
                client.disconnectFromEndpoint(ep)
            } catch (_: Exception) {
            }
        }
        connectedGuestEndpoints.clear()
        onStateChange(false, null)
    }

    fun startDiscovery() {
        if (!hasNearbyPermissions(context)) {
            isDiscovering = false
            onStateChange(false, null)
            return
        }
        isHostRole = false
        stopDiscovery()
        val options = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_STAR).build()
        client.startDiscovery(SERVICE_ID, discoveryCallback, options)
            .addOnSuccessListener {
                isDiscovering = true
                onStateChange(true, null)
            }
            .addOnFailureListener { err ->
                isDiscovering = false
                onStateChange(false, err.localizedMessage)
            }
    }

    fun stopDiscovery() {
        if (isDiscovering) {
            try {
                client.stopDiscovery()
            } catch (_: Exception) {
            }
            isDiscovering = false
        }
        endpointToSessionId.clear()
    }

    fun connectToHost(endpointId: String, guestName: String) {
        if (!hasNearbyPermissions(context)) {
            onGuestDisconnected("Grant Nearby devices permission to join offline")
            return
        }
        isHostRole = false
        pendingGuestName = guestName.ifBlank { "Lifter" }
        connectedHostEndpointId = null
        client.requestConnection(pendingGuestName, endpointId, connectionLifecycleCallback)
            .addOnFailureListener { err ->
                onGuestDisconnected(err.localizedMessage ?: "Nearby P2P connection failed")
            }
    }

    fun sendToHostClient(endpointId: String, message: String): Boolean {
        if (endpointId !in connectedGuestEndpoints) return false
        return try {
            client.sendPayload(endpointId, Payload.fromBytes(message.toByteArray(StandardCharsets.UTF_8)))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun broadcastToClients(message: String) {
        val list = connectedGuestEndpoints.toList()
        if (list.isEmpty()) return
        val bytes = message.toByteArray(StandardCharsets.UTF_8)
        list.forEach { ep ->
            try {
                client.sendPayload(ep, Payload.fromBytes(bytes))
            } catch (_: Exception) {
            }
        }
    }

    fun sendToHost(message: String): Boolean {
        val ep = connectedHostEndpointId ?: return false
        return try {
            client.sendPayload(ep, Payload.fromBytes(message.toByteArray(StandardCharsets.UTF_8)))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun disconnectGuest() {
        connectedHostEndpointId?.let { ep ->
            try {
                client.disconnectFromEndpoint(ep)
            } catch (_: Exception) {
            }
        }
        connectedHostEndpointId = null
    }

    fun shutdownAll() {
        try {
            client.stopAllEndpoints()
        } catch (_: Exception) {
        }
        stopDiscovery()
        stopAdvertising()
        connectedGuestEndpoints.clear()
        connectedHostEndpointId = null
        isHostRole = false
        onStateChange(false, null)
    }

    private fun encodeEndpointName(
        sessionId: String,
        peers: Int,
        open: Int,
        hostName: String,
        title: String
    ): String {
        val safeHost = hostName.replace("|", " ").trim().take(20).ifEmpty { "Host" }
        val safeTitle = title.replace("|", " ").trim().take(24).ifEmpty { "Gym Session" }
        return "$EP_PREFIX${sessionId.take(16)}|$peers|$open|$safeHost|$safeTitle"
    }

    private fun decodeEndpointName(raw: String, endpointId: String): DiscoveredSession? {
        if (!raw.startsWith(EP_PREFIX)) return null
        val parts = raw.removePrefix(EP_PREFIX).split("|")
        if (parts.size < 5) return null
        val sid = parts[0].takeIf { it.isNotBlank() } ?: return null
        val peers = parts[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
        val open = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: 0
        val host = parts[3].ifBlank { "Host" }
        val title = parts[4].ifBlank { "Gym Session" }
        return DiscoveredSession(
            sessionId = sid,
            sessionTitle = title,
            hostName = host,
            peerCount = peers,
            openStationCount = open,
            nearbyEndpointId = endpointId
        )
    }
}
