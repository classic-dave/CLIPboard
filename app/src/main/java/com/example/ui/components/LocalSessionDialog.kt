package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AppState
import com.example.multiplayer.DiscoveredSession
import com.example.multiplayer.MultiplayerUiState
import com.example.multiplayer.SessionRole
import com.example.multiplayer.TransportKind
import com.example.multiplayer.requiredNearbyPermissions
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.ClipboardTheme

/**
 * Compact header button next to Settings showing solo / host / guest local session status.
 */
@Composable
fun SessionHeaderPill(
    multiplayer: MultiplayerUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val bgColor = when (multiplayer.role) {
        SessionRole.SOLO -> pal.surfaceSubtle
        SessionRole.HOSTING -> pal.okSoft
        SessionRole.CONNECTED_GUEST -> pal.highlightSoft
        SessionRole.JOINING, SessionRole.RECONNECTING -> pal.highlightSoft
    }
    val borderColor = when (multiplayer.role) {
        SessionRole.SOLO -> pal.borderStrong
        SessionRole.HOSTING -> pal.ok.copy(alpha = 0.65f)
        SessionRole.CONNECTED_GUEST, SessionRole.JOINING, SessionRole.RECONNECTING -> pal.highlight.copy(alpha = 0.65f)
    }
    val dotColor = when (multiplayer.role) {
        SessionRole.SOLO -> pal.textSubtle
        SessionRole.HOSTING -> pal.ok
        SessionRole.CONNECTED_GUEST -> pal.highlight
        SessionRole.JOINING, SessionRole.RECONNECTING -> pal.highlight
    }
    val label = when (multiplayer.role) {
        SessionRole.SOLO -> "Link"
        SessionRole.HOSTING -> "Host · ${multiplayer.connectedPeers.size.coerceAtLeast(1)}"
        SessionRole.CONNECTED_GUEST -> "Live · ${multiplayer.connectedPeers.size.coerceAtLeast(1)}"
        SessionRole.JOINING -> "Joining…"
        SessionRole.RECONNECTING -> "Retry…"
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("header_session_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (multiplayer.role == SessionRole.SOLO) {
                Icon(
                    imageVector = Icons.Rounded.Group,
                    contentDescription = "Link workout session",
                    tint = pal.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = pal.text,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Tactile notice banner displayed on Host-managed tabs when connected as a Guest.
 */
@Composable
fun GuestReadOnlyBanner(
    hostName: String,
    subject: String,
    onOpenSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = pal.highlightSoft,
        border = BorderStroke(1.dp, pal.highlight.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenSession)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = pal.highlight,
                modifier = Modifier.size(17.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Shared view — $subject managed by $hostName",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = pal.text
                )
                Text(
                    text = "Your personal solo setup stays saved safely on this device.",
                    fontFamily = DmSansFamily,
                    fontSize = 11.5.sp,
                    color = pal.textMuted
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocalSessionDialog(
    multiplayer: MultiplayerUiState,
    appState: AppState,
    onDismiss: () -> Unit,
    onSetDisplayName: (String) -> Unit,
    onStartHosting: (String?) -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onJoinSession: (DiscoveredSession) -> Unit,
    onLeaveOrEndSession: () -> Unit,
    onClaimStation: (String) -> Unit,
    onAssignStationOwner: (stationId: String, peerId: String?) -> Unit,
    onKickPeer: (String) -> Unit,
    onPermissionsUpdated: () -> Unit
) {
    val pal = ClipboardTheme.palette
    var sessionTitleDraft by remember(multiplayer.sessionTitle) {
        mutableStateOf(
            if (multiplayer.role == SessionRole.SOLO) {
                val base = multiplayer.displayName.trim().ifEmpty { "Lifter" }
                "${base.take(14)}'s Gym"
            } else {
                multiplayer.sessionTitle
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onPermissionsUpdated()
    }

    DisposableEffect(multiplayer.role) {
        onDispose {
            if (multiplayer.role == SessionRole.SOLO) {
                onStopDiscovery()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ClipboardPaper(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Link workout session",
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = pal.text
                        )
                        Text(
                            text = "All local · Wi-Fi / Hotspot + Nearby P2P fallback",
                            fontFamily = DmSansFamily,
                            fontSize = 12.sp,
                            color = pal.textMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close session sheet",
                            tint = pal.textMuted
                        )
                    }
                }

                PaperDivider()

                // Lifter identity
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Your lifter name",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = pal.text
                    )
                    PaperTextField(
                        value = multiplayer.displayName,
                        onValueChange = onSetDisplayName,
                        placeholder = "e.g., Sam",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("session_display_name_input")
                    )
                }

                // Error / status feedback
                multiplayer.errorBanner?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = pal.dangerSoft,
                        border = BorderStroke(1.dp, pal.danger.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            fontFamily = DmSansFamily,
                            fontSize = 12.5.sp,
                            color = pal.danger,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                when (multiplayer.role) {
                    SessionRole.SOLO -> {
                        SoloSessionLobbyBody(
                            multiplayer = multiplayer,
                            sessionTitleDraft = sessionTitleDraft,
                            onChangeTitleDraft = { sessionTitleDraft = it },
                            onStartHosting = { onStartHosting(sessionTitleDraft) },
                            onStartDiscovery = onStartDiscovery,
                            onStopDiscovery = onStopDiscovery,
                            onRequestNearbyPermissions = {
                                permissionLauncher.launch(requiredNearbyPermissions().toTypedArray())
                            },
                            onJoinSession = onJoinSession
                        )
                    }

                    SessionRole.HOSTING -> {
                        HostSessionManageBody(
                            multiplayer = multiplayer,
                            appState = appState,
                            onRequestNearbyPermissions = {
                                permissionLauncher.launch(requiredNearbyPermissions().toTypedArray())
                            },
                            onAssignStationOwner = onAssignStationOwner,
                            onKickPeer = onKickPeer,
                            onEndSession = {
                                onLeaveOrEndSession()
                                onDismiss()
                            }
                        )
                    }

                    SessionRole.JOINING,
                    SessionRole.CONNECTED_GUEST,
                    SessionRole.RECONNECTING -> {
                        GuestSessionBody(
                            multiplayer = multiplayer,
                            appState = appState,
                            onClaimStation = { stationId ->
                                onClaimStation(stationId)
                                onDismiss()
                            },
                            onLeaveSession = {
                                onLeaveOrEndSession()
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SoloSessionLobbyBody(
    multiplayer: MultiplayerUiState,
    sessionTitleDraft: String,
    onChangeTitleDraft: (String) -> Unit,
    onStartHosting: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onRequestNearbyPermissions: () -> Unit,
    onJoinSession: (DiscoveredSession) -> Unit
) {
    val pal = ClipboardTheme.palette

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RecessedSection(padding = 0.dp, spacing = 10.dp) {
            Text(
                text = "Host with this gym's equipment",
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = pal.text
            )
            Text(
                text = "Your plate rack, bars, stacks, and priority rules stay controlled by you while lifters claim stations.",
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = pal.textMuted
            )
            PaperTextField(
                value = sessionTitleDraft,
                onValueChange = onChangeTitleDraft,
                placeholder = "Session name",
                modifier = Modifier.fillMaxWidth()
            )
            AccentButton(
                text = "Host workout",
                onClick = onStartHosting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("host_session_button")
            )
        }

        PaperDivider()

        // Join Nearby section
        RecessedSection(padding = 0.dp, spacing = 10.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Join a nearby workout",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = pal.text
                    )
                    Text(
                        text = multiplayer.statusBanner
                            ?: "Scans local Wi-Fi / Hotspot automatically, plus Nearby P2P when offline.",
                        fontFamily = DmSansFamily,
                        fontSize = 12.sp,
                        color = pal.textMuted
                    )
                }
                if (multiplayer.isDiscovering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = pal.highlight
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (multiplayer.isDiscovering) {
                    OutlinedPaperButton(
                        text = "Refresh",
                        onClick = onStartDiscovery,
                        leadingIcon = {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = pal.text, modifier = Modifier.size(16.dp))
                        }
                    )
                    OutlinedPaperButton(
                        text = "Stop scan",
                        onClick = onStopDiscovery
                    )
                } else {
                    AccentButton(
                        text = "Find nearby sessions",
                        onClick = onStartDiscovery,
                        modifier = Modifier.testTag("scan_nearby_button")
                    )
                }
                if (!multiplayer.nearbyPermissionsGranted) {
                    OutlinedPaperButton(
                        text = "Enable offline P2P",
                        onClick = onRequestNearbyPermissions,
                        leadingIcon = {
                            Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = pal.text, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }

            AnimatedVisibility(visible = multiplayer.isDiscovering || multiplayer.discoveredSessions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaperDivider()
                    if (multiplayer.discoveredSessions.isEmpty()) {
                        Text(
                            text = "No nearby hosts found yet. Make sure the Host tapped Host workout on the same Wi-Fi/hotspot or within Bluetooth range.",
                            fontFamily = DmSansFamily,
                            fontSize = 12.5.sp,
                            color = pal.textMuted,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        multiplayer.discoveredSessions.forEach { sess ->
                            DiscoveredSessionCard(
                                session = sess,
                                onJoin = { onJoinSession(sess) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoveredSessionCard(
    session: DiscoveredSession,
    onJoin: () -> Unit
) {
    val pal = ClipboardTheme.palette
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = pal.surface,
        border = BorderStroke(1.dp, pal.borderStrong),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onJoin)
            .testTag("join_session_${session.sessionId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = session.sessionTitle,
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = pal.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Host: ${session.hostName} · ${session.peerCount} active · ${session.openStationCount} open",
                    fontFamily = DmSansFamily,
                    fontSize = 12.sp,
                    color = pal.textMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    session.availableTransports.forEach { tr ->
                        TransportBadgeChip(tr)
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            AccentButton(
                text = "Join",
                onClick = onJoin
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HostSessionManageBody(
    multiplayer: MultiplayerUiState,
    appState: AppState,
    onRequestNearbyPermissions: () -> Unit,
    onAssignStationOwner: (stationId: String, peerId: String?) -> Unit,
    onKickPeer: (String) -> Unit,
    onEndSession: () -> Unit
) {
    val pal = ClipboardTheme.palette

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RecessedSection(padding = 0.dp, spacing = 8.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = multiplayer.sessionTitle,
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = pal.text
                    )
                    Text(
                        text = multiplayer.statusBanner ?: "Hosting session",
                        fontFamily = DmSansFamily,
                        fontSize = 12.sp,
                        color = pal.ok
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (multiplayer.lanReady) TransportBadgeChip(TransportKind.WIFI_LAN)
                if (multiplayer.nearbyP2pActive) TransportBadgeChip(TransportKind.NEARBY_P2P)
                if (!multiplayer.nearbyPermissionsGranted) {
                    OutlinedPaperButton(
                        text = "Enable Nearby P2P fallback",
                        onClick = onRequestNearbyPermissions,
                        leadingIcon = {
                            Icon(Icons.Rounded.Bluetooth, contentDescription = null, tint = pal.text, modifier = Modifier.size(16.dp))
                        }
                    )
                }
            }
        }

        PaperDivider()

        // Connected lifters roster
        RecessedSection(padding = 0.dp, spacing = 8.dp) {
            Text(
                text = "Lifters (${multiplayer.connectedPeers.size})",
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = pal.text
            )
            multiplayer.connectedPeers.forEach { peer ->
                val claimed = multiplayer.stationOwners.entries
                    .filter { it.value.peerId == peer.peerId }
                    .mapNotNull { entry -> appState.stations.firstOrNull { it.id == entry.key }?.label }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (peer.isHost) "${peer.displayName} (Host · You)" else peer.displayName,
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = pal.text
                        )
                        Text(
                            text = buildString {
                                append(if (claimed.isEmpty()) "No station claimed" else claimed.joinToString(", "))
                                peer.transport?.let { append(" · ${it.label}") }
                            },
                            fontFamily = DmSansFamily,
                            fontSize = 11.5.sp,
                            color = pal.textMuted
                        )
                    }
                    if (!peer.isHost) {
                        IconButton(onClick = { onKickPeer(peer.peerId) }) {
                            Icon(
                                imageVector = Icons.Rounded.PersonRemove,
                                contentDescription = "Disconnect ${peer.displayName}",
                                tint = pal.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        PaperDivider()

        // Quick Host station ownership control
        RecessedSection(padding = 0.dp, spacing = 8.dp) {
            Text(
                text = "Station assignments",
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = pal.text
            )
            appState.stations.forEach { st ->
                val owner = multiplayer.stationOwners[st.id]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = st.label,
                        fontFamily = DmSansFamily,
                        fontSize = 13.sp,
                        color = pal.text,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (owner == null) {
                        OutlinedPaperButton(
                            text = "Take over",
                            onClick = { onAssignStationOwner(st.id, multiplayer.localPeerId) }
                        )
                    } else if (owner.peerId == multiplayer.localPeerId) {
                        OutlinedPaperButton(
                            text = "Open slot",
                            onClick = { onAssignStationOwner(st.id, null) }
                        )
                    } else {
                        OutlinedPaperButton(
                            text = "Occupied: ${owner.displayName}",
                            onClick = { onAssignStationOwner(st.id, null) }
                        )
                    }
                }
            }
        }

        OutlinedPaperButton(
            text = "End workout session",
            isDanger = true,
            onClick = onEndSession,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("end_session_button")
        )
    }
}

@Composable
private fun GuestSessionBody(
    multiplayer: MultiplayerUiState,
    appState: AppState,
    onClaimStation: (String) -> Unit,
    onLeaveSession: () -> Unit
) {
    val pal = ClipboardTheme.palette
    val myStationId = multiplayer.claimedStationId()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RecessedSection(padding = 0.dp, spacing = 6.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = multiplayer.sessionTitle,
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = pal.text
                    )
                    Text(
                        text = multiplayer.statusBanner ?: "Connected to ${multiplayer.hostName ?: "Host"}",
                        fontFamily = DmSansFamily,
                        fontSize = 12.sp,
                        color = if (multiplayer.role == SessionRole.CONNECTED_GUEST) pal.ok else pal.highlight
                    )
                }
                multiplayer.activeTransport?.let { TransportBadgeChip(it) }
            }
            Text(
                text = "Host controls shared plates & equipment. You control your claimed station; other stations stay read-only.",
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = pal.textMuted
            )
        }

        if (appState.stations.isNotEmpty() && multiplayer.role == SessionRole.CONNECTED_GUEST) {
            PaperDivider()
            RecessedSection(padding = 0.dp, spacing = 8.dp) {
                Text(
                    text = "Stations (${appState.stations.size})",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = pal.text
                )
                appState.stations.forEach { st ->
                    val owner = multiplayer.stationOwners[st.id]
                    val isMine = st.id == myStationId
                    val isOpen = owner == null
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            isMine -> pal.highlightSoft
                            isOpen -> pal.surface
                            else -> pal.surfaceSubtle
                        },
                        border = BorderStroke(
                            if (isMine) 1.5.dp else 1.dp,
                            if (isMine) pal.highlight else pal.borderStrong
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = isOpen || isMine) { onClaimStation(st.id) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = st.label,
                                    fontFamily = DmSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = pal.text
                                )
                                Text(
                                    text = "${st.mode.shortLabel} · ${st.target} ${appState.unit.wire}",
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = pal.textMuted
                                )
                            }
                            Text(
                                text = when {
                                    isMine -> "YOU"
                                    isOpen -> "Tap to claim"
                                    else -> owner?.displayName ?: "Busy"
                                },
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = when {
                                    isMine -> pal.highlight
                                    isOpen -> pal.ok
                                    else -> pal.textMuted
                                }
                            )
                        }
                    }
                }
            }
        }

        OutlinedPaperButton(
            text = "Leave session (restore my setup)",
            isDanger = true,
            onClick = onLeaveSession,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("leave_session_button")
        )
    }
}

@Composable
private fun TransportBadgeChip(transport: TransportKind) {
    val pal = ClipboardTheme.palette
    val icon = if (transport == TransportKind.WIFI_LAN) Icons.Rounded.Wifi else Icons.Rounded.Bluetooth
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = pal.surfaceSubtle,
        border = BorderStroke(1.dp, pal.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = pal.textMuted, modifier = Modifier.size(12.dp))
            Text(
                text = transport.label,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 10.5.sp,
                color = pal.textMuted
            )
        }
    }
}
