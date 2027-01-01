package com.example.multiplayer

import android.content.Context
import com.example.data.AppState
import com.example.data.CalculatorMode
import com.example.data.StateStorage
import com.example.data.StationConfig
import com.example.data.convertWeight
import com.example.data.findFirstAvailableAssignment
import com.example.data.getFreePresetIdsForMode
import com.example.data.roundToDecimals
import com.example.data.rulesForPreset
import com.example.data.uid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates local multiplayer sessions across both Wi-Fi LAN (NSD + TCP sockets)
 * and offline Nearby Connections P2P (Bluetooth + Wi-Fi Direct) with automatic fallback.
 *
 * Host holds the authoritative gym inventory, equipment presets, split order, and station ownership map.
 * Guests control their claimed station and view all teammate stations and plate counts read-only.
 */
class LocalSessionCoordinator(
    private val context: Context,
    private val storage: StateStorage,
    private val getPersonalState: () -> AppState,
    private val applyHostMutation: ((AppState) -> AppState) -> AppState,
    private val onGuestSnapshotReceived: (AppState, assignedStationId: String?) -> Unit,
    private val onRestoreSoloState: () -> Unit,
    private val onCleanHostStations: (Set<String>) -> Unit = {},
    peerIdOverride: String? = null
) {
    private val guestCreatedStationIds = mutableSetOf<String>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val persistentPeerId: String = peerIdOverride ?: loadOrCreatePeerId()
    private val _uiState = MutableStateFlow(
        MultiplayerUiState(
            localPeerId = persistentPeerId,
            displayName = loadSavedDisplayName(),
            nearbyPermissionsGranted = hasNearbyPermissions(context)
        )
    )
    val uiState: StateFlow<MultiplayerUiState> = _uiState.asStateFlow()

    // Discovery deduplication keyed by sessionId
    private val discoveredMap = ConcurrentHashMap<String, DiscoveredSession>()

    // Host-side connected peer registry keyed by transport channel id ("lan:..." or "nb:...")
    private val hostChannelToPeer = ConcurrentHashMap<String, PeerInfo>()
    private val hostMutationLock = Any()
    private val revision = AtomicLong(0L)

    // Guest-side reconnect tracking
    private var lastJoinedSession: DiscoveredSession? = null
    private var pendingClaimAfterConnect: String? = null
    private var guestTimeoutJob: Job? = null
    private var reconnectJob: Job? = null
    private var discoveryPruneJob: Job? = null
    private var heartbeatJob: Job? = null

    private val lan = LanSessionTransport(
        context = context,
        scope = scope,
        onBeaconSeen = { seen -> mergeDiscoveredSession(seen) },
        onBeaconLost = { sid -> removeDiscoveredTransport(sid, TransportKind.WIFI_LAN) },
        onHostClientConnected = { cid ->
            // Wait for Hello before registering peer name
            touchHeartbeatLoop()
        },
        onHostClientMessage = { cid, raw -> handleHostWirePayload("lan:$cid", TransportKind.WIFI_LAN, raw) },
        onHostClientDisconnected = { cid -> handleHostChannelDisconnected("lan:$cid") },
        onClientConnected = { onGuestTransportConnected(TransportKind.WIFI_LAN) },
        onClientMessage = { raw -> handleGuestWirePayload(raw) },
        onClientDisconnected = { reason -> onGuestTransportDisconnected(TransportKind.WIFI_LAN, reason) }
    )

    private val nearby = NearbyP2pTransport(
        context = context,
        onStateChange = { active, err ->
            _uiState.update {
                it.copy(
                    nearbyP2pActive = active,
                    nearbyPermissionsGranted = hasNearbyPermissions(context),
                    errorBanner = if (err != null && !it.lanReady) err else it.errorBanner
                )
            }
        },
        onSessionDiscovered = { seen -> mergeDiscoveredSession(seen) },
        onSessionLost = { sid -> removeDiscoveredTransport(sid, TransportKind.NEARBY_P2P) },
        onHostPeerConnected = { ep -> touchHeartbeatLoop() },
        onHostPeerMessage = { ep, raw -> handleHostWirePayload("nb:$ep", TransportKind.NEARBY_P2P, raw) },
        onHostPeerDisconnected = { ep -> handleHostChannelDisconnected("nb:$ep") },
        onGuestConnected = { onGuestTransportConnected(TransportKind.NEARBY_P2P) },
        onGuestMessage = { raw -> handleGuestWirePayload(raw) },
        onGuestDisconnected = { reason -> onGuestTransportDisconnected(TransportKind.NEARBY_P2P, reason) }
    )

    fun refreshPermissionStatus() {
        val granted = hasNearbyPermissions(context)
        _uiState.update { it.copy(nearbyPermissionsGranted = granted) }
        val cur = _uiState.value
        if (granted) {
            if (cur.role == SessionRole.HOSTING && !cur.nearbyP2pActive) {
                val sid = cur.sessionId ?: return
                val state = getPersonalState()
                nearby.startAdvertising(
                    sessionId = sid,
                    hostName = cur.displayName,
                    sessionTitle = cur.sessionTitle,
                    peerCount = cur.connectedPeers.size.coerceAtLeast(1),
                    openStations = countOpenStations(state, cur.stationOwners)
                )
            } else if (cur.isDiscovering && !cur.nearbyP2pActive) {
                nearby.startDiscovery()
            }
        }
    }

    fun setDisplayName(name: String) {
        val cleaned = name.take(22)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISPLAY_NAME, cleaned)
            .apply()
        val prev = _uiState.value
        val updatedPeers = prev.connectedPeers.map {
            if (it.peerId == persistentPeerId) it.copy(displayName = cleaned.ifBlank { "Lifter" }) else it
        }
        val updatedOwners = prev.stationOwners.mapValues { (_, owner) ->
            if (owner.peerId == persistentPeerId) owner.copy(displayName = cleaned.ifBlank { "Lifter" }) else owner
        }
        _uiState.update {
            it.copy(
                displayName = cleaned,
                connectedPeers = updatedPeers,
                stationOwners = updatedOwners,
                hostName = if (it.role == SessionRole.HOSTING) cleaned.ifBlank { "Host" } else it.hostName
            )
        }
        if (prev.role == SessionRole.HOSTING) {
            updateHostBeaconsAndBroadcast()
        }
    }

    fun startHosting(sessionTitleInput: String? = null) {
        stopAllSessionActivity(restoreSolo = false)
        guestCreatedStationIds.clear()
        val cur = _uiState.value
        val sid = UUID.randomUUID().toString().replace("-", "").take(12)
        val hostDisplay = cur.displayName.trim().ifEmpty { "Host" }
        val title = sessionTitleInput?.trim()?.take(26)?.ifEmpty { null }
            ?: "${hostDisplay.take(14)}'s Gym"

        val state = getPersonalState()
        val hostPeer = PeerInfo(persistentPeerId, hostDisplay, isHost = true, transport = null)
        val firstStationId = state.stations.firstOrNull()?.id
        val initialOwners = if (firstStationId != null) mapOf(firstStationId to hostPeer) else emptyMap()
        val rev = 1L
        revision.set(rev)

        val nearbyOk = hasNearbyPermissions(context)
        if (nearbyOk) {
            nearby.startAdvertising(
                sessionId = sid,
                hostName = hostDisplay,
                sessionTitle = title,
                peerCount = 1,
                openStations = countOpenStations(state, initialOwners)
            )
        }

        _uiState.update {
            it.copy(
                role = SessionRole.HOSTING,
                sessionId = sid,
                sessionTitle = title,
                hostName = hostDisplay,
                activeTransport = if (nearbyOk) TransportKind.NEARBY_P2P else TransportKind.WIFI_LAN,
                isDiscovering = false,
                lanReady = false,
                nearbyPermissionsGranted = nearbyOk,
                connectedPeers = listOf(hostPeer),
                stationOwners = initialOwners,
                discoveredSessions = emptyList(),
                revision = rev,
                statusBanner = buildHostStatusMessage(false, nearbyOk),
                errorBanner = null
            )
        }

        lan.startHosting(
            beacon = LanBeaconPayload(
                sessionId = sid,
                sessionTitle = title,
                hostName = hostDisplay,
                tcpPort = 0,
                peerCount = 1,
                openStationCount = countOpenStations(state, initialOwners)
            ),
            onStarted = { port ->
                _uiState.update { curUi ->
                    if (curUi.role != SessionRole.HOSTING || curUi.sessionId != sid) return@update curUi
                    val lanOk = port > 0
                    curUi.copy(
                        lanReady = lanOk,
                        activeTransport = when {
                            lanOk -> TransportKind.WIFI_LAN
                            curUi.nearbyPermissionsGranted -> TransportKind.NEARBY_P2P
                            else -> null
                        },
                        statusBanner = buildHostStatusMessage(lanOk, curUi.nearbyPermissionsGranted)
                    )
                }
            }
        )
        touchHeartbeatLoop()
    }

    fun startDiscovery() {
        val cur = _uiState.value
        if (cur.role == SessionRole.HOSTING || cur.role == SessionRole.CONNECTED_GUEST) return
        discoveredMap.clear()
        val nearbyOk = hasNearbyPermissions(context)
        _uiState.update {
            it.copy(
                isDiscovering = true,
                discoveredSessions = emptyList(),
                nearbyPermissionsGranted = nearbyOk,
                errorBanner = null,
                statusBanner = if (nearbyOk) {
                    "Scanning Wi-Fi LAN & Nearby peers…"
                } else {
                    "Scanning Wi-Fi LAN… Re-enable Nearby in Settings for offline Bluetooth/P2P"
                }
            )
        }
        lan.startDiscovery()
        if (nearbyOk) {
            nearby.startDiscovery()
        }
        discoveryPruneJob?.cancel()
        discoveryPruneJob = scope.launch {
            while (isActive && _uiState.value.isDiscovering) {
                val cutoff = System.currentTimeMillis() - 6500L
                var changed = false
                discoveredMap.entries.toList().forEach { (sid, sess) ->
                    // UDP beacons refresh continuously; prune stale entries that lack live NSD updates
                    if (sess.lastSeenMs < cutoff && sess.nearbyEndpointId == null) {
                        discoveredMap.remove(sid)
                        changed = true
                    }
                }
                if (changed) emitDiscoveredList()
                delay(2000L)
            }
        }
    }

    fun stopDiscovery() {
        discoveryPruneJob?.cancel()
        discoveryPruneJob = null
        lan.stopDiscovery()
        nearby.stopDiscovery()
        _uiState.update { it.copy(isDiscovering = false) }
    }

    fun joinSession(session: DiscoveredSession, preferredStationId: String? = null) {
        stopDiscovery()
        reconnectJob?.cancel()
        lastJoinedSession = session
        pendingClaimAfterConnect = preferredStationId
        revision.set(0L)

        val preferred = session.preferredTransport
        _uiState.update {
            it.copy(
                role = SessionRole.JOINING,
                sessionId = session.sessionId,
                sessionTitle = session.sessionTitle,
                hostName = session.hostName,
                activeTransport = preferred,
                statusBanner = "Connecting to ${session.hostName} via ${preferred.label}…",
                errorBanner = null
            )
        }

        val lanHost = session.lanHost
        val lanPort = session.lanPort
        val nearbyId = session.nearbyEndpointId
        if (preferred == TransportKind.WIFI_LAN && !lanHost.isNullOrBlank() && lanPort != null && lanPort > 0) {
            lan.connectAsGuest(lanHost, lanPort)
            // Arm fast fallback check if LAN connect stalls before Hello->Welcome completes
            armGuestConnectTimeout(session, attemptedLan = true)
        } else if (!nearbyId.isNullOrBlank()) {
            nearby.connectToHost(nearbyId, _uiState.value.displayName)
            armGuestConnectTimeout(session, attemptedLan = false)
        } else {
            _uiState.update {
                it.copy(
                    role = SessionRole.SOLO,
                    sessionId = null,
                    errorBanner = "No reachable transport for ${session.hostName}."
                )
            }
        }
    }

    fun leaveOrEndSession() {
        val wasGuest = _uiState.value.isGuestSide
        val wasHost = _uiState.value.role == SessionRole.HOSTING
        if (wasHost) {
            val endMsg = MultiplayerWire.encode(
                WireMessage.HostEnded("Host ended the workout session."),
                storage
            )
            lan.broadcastToAllClients(endMsg)
            nearby.broadcastToClients(endMsg)
        }
        stopAllSessionActivity(restoreSolo = wasGuest, drainHostShutdown = wasHost)
    }

    fun kickPeer(peerId: String) {
        if (_uiState.value.role != SessionRole.HOSTING || peerId == persistentPeerId) return
        val matchingChannels = hostChannelToPeer.filterValues { it.peerId == peerId }.keys.toList()
        matchingChannels.forEach { ch ->
            hostChannelToPeer.remove(ch)
        }
        _uiState.update { cur ->
            cur.copy(
                connectedPeers = cur.connectedPeers.filterNot { it.peerId == peerId },
                stationOwners = cur.stationOwners.filterValues { it.peerId != peerId }
            )
        }
        updateHostBeaconsAndBroadcast()
    }

    /**
     * Claim or switch ownership of a station (works on both Host and Guest).
     */
    fun claimStation(stationId: String) {
        val cur = _uiState.value
        when (cur.role) {
            SessionRole.SOLO -> Unit
            SessionRole.HOSTING -> {
                val existing = cur.stationOwners[stationId]
                if (existing != null && existing.peerId != persistentPeerId) return
                val hostPeer = cur.connectedPeers.firstOrNull { it.peerId == persistentPeerId }
                    ?: PeerInfo(persistentPeerId, cur.displayName.ifBlank { "Host" }, isHost = true)
                _uiState.update { state ->
                    state.copy(stationOwners = state.stationOwners + (stationId to hostPeer))
                }
                updateHostBeaconsAndBroadcast()
            }
            SessionRole.CONNECTED_GUEST -> {
                val existing = cur.stationOwners[stationId]
                if (existing != null && existing.peerId != persistentPeerId) return
                sendGuestWire(
                    WireMessage.ClaimStation(
                        peerId = persistentPeerId,
                        displayName = cur.displayName.ifBlank { "Lifter" },
                        stationId = stationId
                    )
                )
            }
            else -> Unit
        }
    }

    fun assignStationOwnerByHost(stationId: String, peerId: String?) {
        val cur = _uiState.value
        if (cur.role != SessionRole.HOSTING) return
        val nextOwners = cur.stationOwners.toMutableMap()
        if (peerId == null) {
            nextOwners.remove(stationId)
        } else {
            val targetPeer = cur.connectedPeers.firstOrNull { it.peerId == peerId } ?: return
            nextOwners[stationId] = targetPeer
        }
        _uiState.update { it.copy(stationOwners = nextOwners) }
        updateHostBeaconsAndBroadcast()
    }

    /**
     * Called by ViewModel after Host mutates its local AppState so connected guests stay synced live.
     */
    fun onHostStateMutated(newState: AppState) {
        val cur = _uiState.value
        if (cur.role != SessionRole.HOSTING) return
        val validIds = newState.stations.map { it.id }.toSet()
        val hostPeer = cur.connectedPeers.firstOrNull { it.peerId == persistentPeerId }
            ?: PeerInfo(persistentPeerId, cur.displayName.ifBlank { "Host" }, isHost = true)
        val filteredOwners = cur.stationOwners.filterKeys { it in validIds }.toMutableMap()
        // If host removed all owned stations, keep host attached to first unowned station if available
        if (filteredOwners.values.none { it.peerId == persistentPeerId }) {
            newState.stations.firstOrNull { it.id !in filteredOwners }?.let { st ->
                filteredOwners[st.id] = hostPeer
            }
        }
        _uiState.update { it.copy(stationOwners = filteredOwners) }
        broadcastHostSnapshot(newState)
    }

    fun sendGuestStationUpdate(updatedStation: StationConfig): Boolean {
        if (_uiState.value.role != SessionRole.CONNECTED_GUEST) return false
        return sendGuestWire(WireMessage.UpdateStation(persistentPeerId, updatedStation))
    }

    fun sendGuestStepStation(stationId: String, direction: Int): Boolean {
        if (_uiState.value.role != SessionRole.CONNECTED_GUEST) return false
        return sendGuestWire(WireMessage.StepStation(persistentPeerId, stationId, direction))
    }

    fun sendGuestChangeMode(
        stationId: String,
        mode: CalculatorMode,
        preferredPresetId: String? = null
    ): Boolean {
        if (_uiState.value.role != SessionRole.CONNECTED_GUEST) return false
        return sendGuestWire(
            WireMessage.ChangeStationMode(
                peerId = persistentPeerId,
                stationId = stationId,
                mode = mode,
                preferredPresetId = preferredPresetId
            )
        )
    }

    fun shutdown() {
        stopAllSessionActivity(restoreSolo = false)
    }

    private fun stopAllSessionActivity(restoreSolo: Boolean, drainHostShutdown: Boolean = false) {
        guestTimeoutJob?.cancel()
        guestTimeoutJob = null
        reconnectJob?.cancel()
        reconnectJob = null
        discoveryPruneJob?.cancel()
        discoveryPruneJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null

        lan.stopDiscovery()
        lan.stopHosting(drainFinalWrites = drainHostShutdown)
        lan.disconnectGuest(silent = true)
        nearby.shutdownAll()

        hostChannelToPeer.clear()
        discoveredMap.clear()
        lastJoinedSession = null
        pendingClaimAfterConnect = null
        revision.set(0L)

        _uiState.update {
            it.copy(
                role = SessionRole.SOLO,
                sessionId = null,
                hostName = null,
                activeTransport = null,
                isDiscovering = false,
                lanReady = false,
                nearbyP2pActive = false,
                connectedPeers = emptyList(),
                stationOwners = emptyMap(),
                discoveredSessions = emptyList(),
                revision = 0L,
                statusBanner = null,
                errorBanner = null
            )
        }
        if (restoreSolo) {
            onRestoreSoloState()
        }
    }

    private fun handleHostWirePayload(channelId: String, transport: TransportKind, raw: String) {
        if (_uiState.value.role != SessionRole.HOSTING) return
        val curState = getPersonalState()
        val msg = MultiplayerWire.decode(raw, storage, curState.unit) ?: return

        synchronized(hostMutationLock) {
            if (_uiState.value.role != SessionRole.HOSTING) return@synchronized
            when (msg) {
                is WireMessage.Hello -> {
                    val peer = PeerInfo(
                        peerId = msg.peerId,
                        displayName = msg.displayName.trim().take(20).ifEmpty { "Lifter" },
                        isHost = false,
                        transport = transport
                    )
                    hostChannelToPeer[channelId] = peer
                    val assignedStation = assignStationForJoiningPeer(peer, msg.preferredStationId)
                    val nextState = getPersonalState()
                    val curUi = _uiState.value
                    val nextPeers = (curUi.connectedPeers.filterNot { it.peerId == peer.peerId } + peer)
                    val nextRev = revision.incrementAndGet()
                    _uiState.update {
                        it.copy(
                            connectedPeers = nextPeers,
                            revision = nextRev
                        )
                    }
                    val welcome = WireMessage.Welcome(
                        peerId = peer.peerId,
                        sessionId = curUi.sessionId ?: "",
                        sessionTitle = curUi.sessionTitle,
                        hostPeerId = persistentPeerId,
                        hostName = curUi.displayName.ifBlank { "Host" },
                        assignedStationId = assignedStation,
                        revision = nextRev,
                        state = nextState,
                        peers = nextPeers,
                        stationOwners = _uiState.value.stationOwners
                    )
                    sendToHostChannel(channelId, MultiplayerWire.encode(welcome, storage))
                    updateHostBeaconsAndBroadcast(nextState)
                }

                is WireMessage.ClaimStation -> {
                    val sender = hostChannelToPeer[channelId] ?: return@synchronized
                    val targetId = msg.stationId
                    if (targetId != null) {
                        val owners = _uiState.value.stationOwners
                        val currentOwner = owners[targetId]
                        if (currentOwner != null && currentOwner.peerId != sender.peerId) {
                            sendReject(channelId, "Station is already occupied by ${currentOwner.displayName}.")
                            return@synchronized
                        }
                        // Free guest's old claimed station(s) so each guest occupies 1 primary station at a time
                        val nextOwners = owners.filterValues { it.peerId != sender.peerId }.toMutableMap()
                        if (getPersonalState().stations.any { it.id == targetId }) {
                            nextOwners[targetId] = sender.copy(displayName = msg.displayName.ifBlank { sender.displayName })
                        }
                        _uiState.update { it.copy(stationOwners = nextOwners) }
                        updateHostBeaconsAndBroadcast()
                    }
                }

                is WireMessage.ReleaseStation -> {
                    val sender = hostChannelToPeer[channelId] ?: return@synchronized
                    val owners = _uiState.value.stationOwners
                    if (owners[msg.stationId]?.peerId == sender.peerId) {
                        _uiState.update { it.copy(stationOwners = owners - msg.stationId) }
                        updateHostBeaconsAndBroadcast()
                    }
                }

                is WireMessage.UpdateStation -> {
                    val sender = hostChannelToPeer[channelId] ?: return@synchronized
                    val owner = _uiState.value.stationOwners[msg.station.id]
                    if (owner?.peerId != sender.peerId) {
                        sendReject(channelId, "Claim a station before editing it.")
                        return@synchronized
                    }
                    var rejectedPresetConflict = false
                    val newState = applyHostMutation { prev ->
                        val existing = prev.stations.firstOrNull { it.id == msg.station.id } ?: return@applyHostMutation prev
                        val freeIds = getFreePresetIdsForMode(prev, msg.station.mode, msg.station.id)
                        val resolvedPresetId = when {
                            msg.station.presetId in freeIds -> msg.station.presetId
                            existing.mode == msg.station.mode && existing.presetId in freeIds -> {
                                rejectedPresetConflict = true
                                existing.presetId
                            }
                            else -> {
                                rejectedPresetConflict = true
                                freeIds.firstOrNull() ?: return@applyHostMutation prev
                            }
                        }
                        val resolvedMode = if (rejectedPresetConflict && msg.station.mode != existing.mode && freeIds.isEmpty()) {
                            existing.mode
                        } else {
                            msg.station.mode
                        }
                        val cleanedLabel = msg.station.label.take(28).ifBlank { existing.label }
                        prev.copy(
                            stations = prev.stations.map { st ->
                                if (st.id == msg.station.id) {
                                    msg.station.copy(
                                        mode = resolvedMode,
                                        label = cleanedLabel,
                                        presetId = resolvedPresetId
                                    )
                                } else {
                                    st
                                }
                            }
                        )
                    }
                    if (rejectedPresetConflict) {
                        sendReject(channelId, "That equipment is already in use by another station.")
                    }
                    updateHostBeaconsAndBroadcast(newState)
                }

                is WireMessage.StepStation -> {
                    val sender = hostChannelToPeer[channelId] ?: return@synchronized
                    val owner = _uiState.value.stationOwners[msg.stationId]
                    if (owner?.peerId != sender.peerId) {
                        sendReject(channelId, "Claim a station before stepping it.")
                        return@synchronized
                    }
                    val newState = applyHostMutation { prev ->
                        val st = prev.stations.firstOrNull { it.id == msg.stationId } ?: return@applyHostMutation prev
                        val rules = prev.rulesForPreset(st.mode, st.presetId)
                        val stepDisplay = convertWeight(rules.increment, rules.incrementUnit, prev.unit)
                        val nextTarget = maxOf(0.0, roundToDecimals(st.target + msg.direction * stepDisplay, 2))
                        prev.copy(
                            stations = prev.stations.map { s ->
                                if (s.id == msg.stationId) {
                                    s.copy(
                                        target = nextTarget,
                                        manualPlateCounts = emptyMap(),
                                        manualPinIndex = null
                                    )
                                } else s
                            }
                        )
                    }
                    updateHostBeaconsAndBroadcast(newState)
                }

                is WireMessage.ChangeStationMode -> {
                    val sender = hostChannelToPeer[channelId] ?: return@synchronized
                    val owner = _uiState.value.stationOwners[msg.stationId]
                    if (owner?.peerId != sender.peerId) {
                        sendReject(channelId, "Claim a station before switching equipment.")
                        return@synchronized
                    }
                    var noFreeInMode = false
                    val newState = applyHostMutation { prev ->
                        val freeIds = getFreePresetIdsForMode(prev, msg.mode, msg.stationId)
                        if (freeIds.isEmpty()) {
                            noFreeInMode = true
                            return@applyHostMutation prev
                        }
                        val pref = prev.modePrefs.getValue(msg.mode)
                        val chosenPresetId = when {
                            msg.preferredPresetId != null && msg.preferredPresetId in freeIds -> msg.preferredPresetId
                            pref.activePresetId in freeIds -> pref.activePresetId
                            else -> freeIds.first()
                        }
                        val rules = prev.rulesForPreset(msg.mode, chosenPresetId)
                        val defaultStack = if (msg.mode == CalculatorMode.STACK) {
                            prev.stacks.firstOrNull { it.id == chosenPresetId }
                        } else null
                        prev.copy(
                            stations = prev.stations.map { s ->
                                if (s.id == msg.stationId) {
                                    s.copy(
                                        mode = msg.mode,
                                        target = pref.lastTarget,
                                        presetId = chosenPresetId,
                                        skipBumpers = rules.skipBumpers,
                                        enabledTypes = rules.enabledTypes.toMap(),
                                        excludeAtOrAbove = rules.excludeAtOrAbove,
                                        excludeUnit = rules.excludeUnit,
                                        allowStackMicro = defaultStack?.allowStackMicro ?: true
                                    )
                                } else s
                            }
                        )
                    }
                    if (noFreeInMode) {
                        sendReject(channelId, "All ${msg.mode.label.lowercase()} equipment is currently in use.")
                    }
                    updateHostBeaconsAndBroadcast(newState)
                }

                is WireMessage.Ping -> {
                    sendToHostChannel(channelId, MultiplayerWire.encode(WireMessage.Pong(msg.sentAtMs), storage))
                }

                else -> Unit
            }
        }
    }

    private fun assignStationForJoiningPeer(peer: PeerInfo, preferredId: String?): String? {
        val currentOwners = _uiState.value.stationOwners
        val currentState = getPersonalState()

        // Reconnecting peer keeps their existing slot if still valid
        currentOwners.entries.firstOrNull { it.value.peerId == peer.peerId }?.key?.let { existingId ->
            if (currentState.stations.any { it.id == existingId }) return existingId
        }

        // Preferred unclaimed station?
        if (preferredId != null &&
            currentState.stations.any { it.id == preferredId } &&
            preferredId !in currentOwners
        ) {
            _uiState.update { it.copy(stationOwners = it.stationOwners + (preferredId to peer)) }
            return preferredId
        }

        // Any open unclaimed station?
        val firstOpen = currentState.stations.firstOrNull { it.id !in currentOwners }?.id
        if (firstOpen != null) {
            _uiState.update { it.copy(stationOwners = it.stationOwners + (firstOpen to peer)) }
            return firstOpen
        }

        // Auto-open a fresh station on free gym gear if equipment exists so the joining lifter gets a station right away
        val nextAssignment = findFirstAvailableAssignment(currentState)
        if (nextAssignment != null) {
            val (mode, presetId) = nextAssignment
            val newStationId = uid("station")
            guestCreatedStationIds.add(newStationId)
            applyHostMutation { prev ->
                val pref = prev.modePrefs.getValue(mode)
                val rules = prev.rulesForPreset(mode, presetId)
                val defaultStack = if (mode == CalculatorMode.STACK) {
                    prev.stacks.firstOrNull { it.id == presetId }
                } else null
                val newSt = StationConfig(
                    id = newStationId,
                    label = "${peer.displayName}'s ${mode.shortLabel}",
                    mode = mode,
                    target = pref.lastTarget,
                    presetId = presetId,
                    skipBumpers = rules.skipBumpers,
                    enabledTypes = rules.enabledTypes.toMap(),
                    excludeAtOrAbove = rules.excludeAtOrAbove,
                    excludeUnit = rules.excludeUnit,
                    allowStackMicro = defaultStack?.allowStackMicro ?: true,
                    includeCollars = false,
                    preferStackPins = true
                )
                prev.copy(stations = prev.stations + newSt)
            }
            _uiState.update { it.copy(stationOwners = it.stationOwners + (newStationId to peer)) }
            return newStationId
        }

        return null
    }

    private fun handleHostChannelDisconnected(channelId: String) {
        val removed = hostChannelToPeer.remove(channelId) ?: return
        val stillConnectedOnOtherChannel = hostChannelToPeer.values.any { it.peerId == removed.peerId }
        if (stillConnectedOnOtherChannel) return
        _uiState.update { cur ->
            cur.copy(
                connectedPeers = cur.connectedPeers.filterNot { it.peerId == removed.peerId },
                stationOwners = cur.stationOwners.filterValues { it.peerId != removed.peerId }
            )
        }
        updateHostBeaconsAndBroadcast()
    }

    private fun onGuestTransportConnected(transport: TransportKind) {
        guestTimeoutJob?.cancel()
        guestTimeoutJob = null
        reconnectJob?.cancel()
        reconnectJob = null
        val cur = _uiState.value
        _uiState.update {
            it.copy(
                activeTransport = transport,
                statusBanner = "Syncing gym sheet via ${transport.label}…"
            )
        }
        sendGuestWire(
            WireMessage.Hello(
                peerId = persistentPeerId,
                displayName = cur.displayName.ifBlank { "Lifter" },
                preferredStationId = pendingClaimAfterConnect
            )
        )
    }

    private fun handleGuestWirePayload(raw: String) {
        val cur = _uiState.value
        if (!cur.isGuestSide) return
        val msg = MultiplayerWire.decode(raw, storage, getPersonalState().unit) ?: return
        when (msg) {
            is WireMessage.Welcome -> {
                revision.set(msg.revision)
                _uiState.update {
                    it.copy(
                        role = SessionRole.CONNECTED_GUEST,
                        sessionId = msg.sessionId,
                        sessionTitle = msg.sessionTitle,
                        hostName = msg.hostName,
                        connectedPeers = msg.peers,
                        stationOwners = msg.stationOwners,
                        revision = msg.revision,
                        statusBanner = "Connected to ${msg.hostName} (${it.activeTransport?.label ?: "Local"})",
                        errorBanner = null
                    )
                }
                onGuestSnapshotReceived(msg.state, msg.assignedStationId ?: itClaimedStationId(msg.stationOwners))
                touchHeartbeatLoop()
            }

            is WireMessage.StateSnapshot -> {
                val prevRev = revision.get()
                if (msg.revision < prevRev) return
                revision.set(msg.revision)
                val claimed = msg.stationOwners.entries.firstOrNull { it.value.peerId == persistentPeerId }?.key
                _uiState.update {
                    it.copy(
                        role = SessionRole.CONNECTED_GUEST,
                        connectedPeers = msg.peers,
                        stationOwners = msg.stationOwners,
                        revision = msg.revision,
                        errorBanner = null
                    )
                }
                onGuestSnapshotReceived(msg.state, claimed)
            }

            is WireMessage.RejectIntent -> {
                _uiState.update { it.copy(errorBanner = msg.reason) }
            }

            is WireMessage.HostEnded -> {
                stopAllSessionActivity(restoreSolo = true)
                _uiState.update { it.copy(errorBanner = msg.reason) }
            }

            else -> Unit
        }
    }

    private fun itClaimedStationId(owners: Map<String, PeerInfo>): String? =
        owners.entries.firstOrNull { it.value.peerId == persistentPeerId }?.key

    private fun onGuestTransportDisconnected(transport: TransportKind, reason: String) {
        val cur = _uiState.value
        if (!cur.isGuestSide) return
        guestTimeoutJob?.cancel()
        guestTimeoutJob = null

        val sess = lastJoinedSession
        // Automatic LAN -> Nearby P2P fallback during initial join or connection drop
        if (transport == TransportKind.WIFI_LAN && sess != null && !sess.nearbyEndpointId.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    role = SessionRole.JOINING,
                    activeTransport = TransportKind.NEARBY_P2P,
                    statusBanner = "Wi-Fi unavailable — switching to Nearby P2P…",
                    errorBanner = null
                )
            }
            sess.nearbyEndpointId?.let { nearby.connectToHost(it, cur.displayName) }
            armGuestConnectTimeout(sess, attemptedLan = false)
            return
        }

        if (cur.role == SessionRole.CONNECTED_GUEST || cur.role == SessionRole.RECONNECTING) {
            _uiState.update {
                it.copy(
                    role = SessionRole.RECONNECTING,
                    statusBanner = "Reconnecting to ${cur.hostName ?: "Host"}…",
                    errorBanner = reason
                )
            }
            scheduleReconnect(sess)
        } else {
            stopAllSessionActivity(restoreSolo = true)
            _uiState.update {
                it.copy(errorBanner = reason)
            }
        }
    }

    private fun armGuestConnectTimeout(session: DiscoveredSession, attemptedLan: Boolean) {
        guestTimeoutJob?.cancel()
        guestTimeoutJob = scope.launch {
            delay(if (attemptedLan) 3800L else 8500L)
            val cur = _uiState.value
            if (cur.role == SessionRole.JOINING) {
                if (attemptedLan && !session.nearbyEndpointId.isNullOrBlank()) {
                    lan.disconnectGuest(silent = true)
                    onGuestTransportDisconnected(TransportKind.WIFI_LAN, "Wi-Fi LAN timed out")
                } else {
                    stopAllSessionActivity(restoreSolo = true)
                    _uiState.update {
                        it.copy(errorBanner = "Could not reach ${session.hostName}. Check that both devices are nearby or on the same network.")
                    }
                }
            }
        }
    }

    private fun scheduleReconnect(session: DiscoveredSession?) {
        if (session == null) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            repeat(3) { attempt ->
                delay(1800L * (attempt + 1))
                val cur = _uiState.value
                if (cur.role != SessionRole.RECONNECTING) return@launch
                val lanHost = session.lanHost
                val lanPort = session.lanPort
                val nearbyId = session.nearbyEndpointId
                if (!lanHost.isNullOrBlank() && lanPort != null && lanPort > 0) {
                    lan.connectAsGuest(lanHost, lanPort)
                    return@launch
                } else if (!nearbyId.isNullOrBlank()) {
                    nearby.connectToHost(nearbyId, cur.displayName)
                    return@launch
                }
            }
        }
    }

    private fun touchHeartbeatLoop() {
        if (heartbeatJob?.isActive == true) return
        heartbeatJob = scope.launch {
            while (isActive) {
                delay(6000L)
                val cur = _uiState.value
                when (cur.role) {
                    SessionRole.HOSTING -> {
                        val ping = MultiplayerWire.encode(WireMessage.Ping(System.currentTimeMillis()), storage)
                        lan.broadcastToAllClients(ping)
                        nearby.broadcastToClients(ping)
                    }
                    SessionRole.CONNECTED_GUEST -> {
                        sendGuestWire(WireMessage.Ping(System.currentTimeMillis()))
                    }
                    else -> break
                }
            }
        }
    }

    private fun updateHostBeaconsAndBroadcast(explicitState: AppState? = null) {
        val state = explicitState ?: getPersonalState()
        val cur = _uiState.value
        if (cur.role != SessionRole.HOSTING) return
        val sid = cur.sessionId ?: return
        val openCount = countOpenStations(state, cur.stationOwners)
        lan.updateHostBeacon(
            LanBeaconPayload(
                sessionId = sid,
                sessionTitle = cur.sessionTitle,
                hostName = cur.displayName.ifBlank { "Host" },
                tcpPort = 0,
                peerCount = cur.connectedPeers.size.coerceAtLeast(1),
                openStationCount = openCount
            )
        )
        broadcastHostSnapshot(state)
    }

    private fun broadcastHostSnapshot(state: AppState) {
        val cur = _uiState.value
        if (cur.role != SessionRole.HOSTING) return
        val nextRev = revision.incrementAndGet()
        _uiState.update { it.copy(revision = nextRev) }
        val snapshot = WireMessage.StateSnapshot(
            sessionId = cur.sessionId ?: "",
            revision = nextRev,
            state = state,
            peers = cur.connectedPeers,
            stationOwners = cur.stationOwners
        )
        val encoded = MultiplayerWire.encode(snapshot, storage)
        lan.broadcastToAllClients(encoded)
        nearby.broadcastToClients(encoded)
    }

    private fun sendToHostChannel(channelId: String, encoded: String) {
        when {
            channelId.startsWith("lan:") -> lan.sendToHostClient(channelId.removePrefix("lan:"), encoded)
            channelId.startsWith("nb:") -> nearby.sendToHostClient(channelId.removePrefix("nb:"), encoded)
        }
    }

    private fun sendReject(channelId: String, reason: String) {
        sendToHostChannel(channelId, MultiplayerWire.encode(WireMessage.RejectIntent(reason), storage))
    }

    private fun sendGuestWire(msg: WireMessage): Boolean {
        val encoded = MultiplayerWire.encode(msg, storage)
        return when (_uiState.value.activeTransport) {
            TransportKind.WIFI_LAN -> lan.sendToHost(encoded)
            TransportKind.NEARBY_P2P -> nearby.sendToHost(encoded)
            null -> false
        }
    }

    private fun mergeDiscoveredSession(seen: DiscoveredSession) {
        discoveredMap.compute(seen.sessionId) { _, existing ->
            if (existing == null) {
                seen.copy(lastSeenMs = System.currentTimeMillis())
            } else {
                existing.copy(
                    sessionTitle = if (seen.sessionTitle != "Workout Session") seen.sessionTitle else existing.sessionTitle,
                    hostName = if (seen.hostName != seen.lanHost && seen.hostName.isNotBlank()) seen.hostName else existing.hostName,
                    peerCount = maxOf(existing.peerCount, seen.peerCount),
                    openStationCount = seen.openStationCount,
                    lanHost = seen.lanHost ?: existing.lanHost,
                    lanPort = seen.lanPort ?: existing.lanPort,
                    nearbyEndpointId = seen.nearbyEndpointId ?: existing.nearbyEndpointId,
                    lastSeenMs = System.currentTimeMillis()
                )
            }
        }
        emitDiscoveredList()
    }

    private fun removeDiscoveredTransport(sessionId: String, transport: TransportKind) {
        val updated = discoveredMap.computeIfPresent(sessionId) { _, existing ->
            val next = when (transport) {
                TransportKind.WIFI_LAN -> existing.copy(lanHost = null, lanPort = null)
                TransportKind.NEARBY_P2P -> existing.copy(nearbyEndpointId = null)
            }
            if (next.availableTransports.isEmpty()) null else next
        }
        if (updated == null || discoveredMap.containsKey(sessionId)) {
            emitDiscoveredList()
        }
    }

    private fun emitDiscoveredList() {
        val list = discoveredMap.values
            .sortedWith(compareByDescending<DiscoveredSession> { TransportKind.WIFI_LAN in it.availableTransports }.thenBy { it.hostName })
        _uiState.update { it.copy(discoveredSessions = list) }
    }

    private fun countOpenStations(state: AppState, owners: Map<String, PeerInfo>): Int =
        state.stations.count { it.id !in owners } + (if (findFirstAvailableAssignment(state) != null) 1 else 0)

    private fun buildHostStatusMessage(lanOk: Boolean, nearbyOk: Boolean): String = when {
        lanOk && nearbyOk -> "Hosting on Wi-Fi LAN & Nearby P2P"
        lanOk -> "Hosting on Wi-Fi LAN (re-enable Nearby in Settings for offline P2P)"
        nearbyOk -> "Hosting on Nearby P2P"
        else -> "Waiting for Wi-Fi or Nearby permission"
    }

    private fun loadOrCreatePeerId(): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_PEER_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "peer_" + UUID.randomUUID().toString().replace("-", "").take(10)
        prefs.edit().putString(KEY_PEER_ID, created).apply()
        return created
    }

    private fun loadSavedDisplayName(): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() } ?: defaultLifterName()
    }

    companion object {
        private const val PREFS_NAME = "clipboard_multiplayer_prefs"
        private const val KEY_PEER_ID = "local_peer_id"
        private const val KEY_DISPLAY_NAME = "display_name"
    }
}
