package com.example.multiplayer

enum class SessionRole {
    SOLO,
    HOSTING,
    JOINING,
    CONNECTED_GUEST,
    RECONNECTING
}

enum class TransportKind(val label: String) {
    WIFI_LAN("Wi-Fi LAN"),
    NEARBY_P2P("Nearby P2P")
}

enum class StationAccessLevel {
    FULL_LOCAL,
    OWNED_BY_ME,
    OPEN_TO_CLAIM,
    OCCUPIED_READ_ONLY
}

data class PeerInfo(
    val peerId: String,
    val displayName: String,
    val isHost: Boolean,
    val transport: TransportKind? = null
)

data class DiscoveredSession(
    val sessionId: String,
    val sessionTitle: String,
    val hostName: String,
    val peerCount: Int,
    val openStationCount: Int,
    val lanHost: String? = null,
    val lanPort: Int? = null,
    val nearbyEndpointId: String? = null,
    val lastSeenMs: Long = 0L
) {
    val availableTransports: Set<TransportKind>
        get() = buildSet {
            if (!lanHost.isNullOrBlank() && (lanPort ?: 0) > 0) add(TransportKind.WIFI_LAN)
            if (!nearbyEndpointId.isNullOrBlank()) add(TransportKind.NEARBY_P2P)
        }

    val preferredTransport: TransportKind
        get() = if (TransportKind.WIFI_LAN in availableTransports) {
            TransportKind.WIFI_LAN
        } else {
            TransportKind.NEARBY_P2P
        }
}

data class MultiplayerUiState(
    val role: SessionRole = SessionRole.SOLO,
    val localPeerId: String = "",
    val displayName: String = "Lifter",
    val sessionId: String? = null,
    val sessionTitle: String = "Gym Session",
    val hostName: String? = null,
    val activeTransport: TransportKind? = null,
    val isDiscovering: Boolean = false,
    val lanReady: Boolean = false,
    val nearbyP2pActive: Boolean = false,
    val nearbyPermissionsGranted: Boolean = false,
    val connectedPeers: List<PeerInfo> = emptyList(),
    val stationOwners: Map<String, PeerInfo> = emptyMap(),
    val discoveredSessions: List<DiscoveredSession> = emptyList(),
    val revision: Long = 0L,
    val statusBanner: String? = null,
    val errorBanner: String? = null
) {
    val isSessionActive: Boolean
        get() = role != SessionRole.SOLO

    val isGuestSide: Boolean
        get() = role == SessionRole.JOINING || role == SessionRole.CONNECTED_GUEST || role == SessionRole.RECONNECTING

    fun accessForStation(stationId: String): StationAccessLevel {
        if (role == SessionRole.SOLO) return StationAccessLevel.FULL_LOCAL
        if (role == SessionRole.HOSTING) {
            val owner = stationOwners[stationId]
            return if (owner == null || owner.peerId == localPeerId) {
                StationAccessLevel.OWNED_BY_ME
            } else {
                StationAccessLevel.OCCUPIED_READ_ONLY
            }
        }
        val owner = stationOwners[stationId]
        return when {
            owner == null -> StationAccessLevel.OPEN_TO_CLAIM
            owner.peerId == localPeerId -> StationAccessLevel.OWNED_BY_ME
            else -> StationAccessLevel.OCCUPIED_READ_ONLY
        }
    }

    fun claimedStationId(): String? =
        stationOwners.entries.firstOrNull { it.value.peerId == localPeerId }?.key
}
